package com.example.ui

import android.app.Application
import android.content.Context
import android.location.Location
import android.location.LocationManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GoonjAudioEngine
import com.example.audio.PlaybackState
import com.example.audio.RecordingState
import com.example.data.BadgeItem
import com.example.data.DiscoverFilter
import com.example.data.ExpiryOption
import com.example.data.GoonjDatabase
import com.example.data.GoonjRepository
import com.example.data.MainTab
import com.example.data.NotificationEntity
import com.example.data.PinCategory
import com.example.data.UnlockToastState
import com.example.data.VoicePinEntity
import com.example.data.VoicePinUiModel
import com.example.data.VoiceReplyEntity
import com.example.firebase.AuthAttemptResult
import com.example.firebase.FirestoreModerationLog
import com.example.firebase.GoonjFirestoreRepository
import com.example.firebase.GoogleAuthHelper
import com.example.firebase.ModerationResult
import com.example.firebase.ModerationService
import com.example.map.GeoPoint
import com.example.map.GeoUtils
import com.example.map.TileCacheManager
import com.example.p2p.DiscoveredPeer
import com.example.p2p.NearbyP2pManager
import com.example.p2p.P2pUiState
import com.example.ui.components.LegalDocType
import com.example.ui.components.ModerationUiState
import com.example.ui.theme.GoonjCyan
import com.example.ui.theme.GoonjGold
import com.example.ui.theme.GoonjOrange
import com.example.ui.theme.GoonjPurple
import com.example.ui.theme.GoonjTeal
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

private sealed interface PendingAuthAction {
    data object OpenDrop : PendingAuthAction
    data class OpenReply(val pinId: String) : PendingAuthAction
}

class GoonjViewModel(application: Application) : AndroidViewModel(application) {
    private val db = GoonjDatabase.getInstance(application)
    private val repository = GoonjRepository(application, db.goonjDao())
    private val firestoreRepository = GoonjFirestoreRepository(application)
    private val moderationService = ModerationService()
    val audioEngine = GoonjAudioEngine(application)
    val tileCacheManager = TileCacheManager(application)

    private val _currentUser = MutableStateFlow<FirebaseUser?>(GoogleAuthHelper.getCurrentUser())
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val _showAuthSheet = MutableStateFlow(false)
    val showAuthSheet: StateFlow<Boolean> = _showAuthSheet.asStateFlow()

    private val _authReasonLabel = MutableStateFlow<String?>(null)
    val authReasonLabel: StateFlow<String?> = _authReasonLabel.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _moderationState = MutableStateFlow<ModerationUiState>(ModerationUiState.Idle)
    val moderationState: StateFlow<ModerationUiState> = _moderationState.asStateFlow()

    private val _moderationLogs = MutableStateFlow<List<FirestoreModerationLog>>(emptyList())
    val moderationLogs: StateFlow<List<FirestoreModerationLog>> = _moderationLogs.asStateFlow()

    private val _activeLegalDoc = MutableStateFlow<LegalDocType?>(null)
    val activeLegalDoc: StateFlow<LegalDocType?> = _activeLegalDoc.asStateFlow()

    private val _lastCleanupDeletedCount = MutableStateFlow(repository.getLastCleanupDeletedCount())
    val lastCleanupDeletedCount: StateFlow<Int> = _lastCleanupDeletedCount.asStateFlow()

    private val _currentTab = MutableStateFlow(MainTab.MAP)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _userLocation = MutableStateFlow(GeoUtils.KORAMANGALA_DEFAULT)
    val userLocation: StateFlow<GeoPoint> = _userLocation.asStateFlow()

    val p2pManager = NearbyP2pManager(
        context = application,
        localLocationProvider = { _userLocation.value },
        localPinsProvider = { _pinModels.value.map { it.entity } },
        onPinReceived = { incomingPin ->
            repository.insertPin(incomingPin)
            repository.insertNotification(
                NotificationEntity(
                    id = "notif_p2p_${UUID.randomUUID().toString().take(6)}",
                    pinId = incomingPin.id,
                    title = "P2P वॉयस नोट प्राप्त हुआ!",
                    message = "\"${incomingPin.title}\" सीधे नज़दीकी डिवाइस से आपके फोन पर सेव हुआ।",
                    timestampMs = System.currentTimeMillis(),
                    isRead = false,
                )
            )
        },
    )
    val p2pState: StateFlow<P2pUiState> = p2pManager.state

    private val _neighborhoodLabel = MutableStateFlow("Koramangala")
    val neighborhoodLabel: StateFlow<String> = _neighborhoodLabel.asStateFlow()

    private val _liveRadarEnabled = MutableStateFlow(repository.isLiveRadarEnabled())
    val liveRadarEnabled: StateFlow<Boolean> = _liveRadarEnabled.asStateFlow()

    private val _demoWalkEnabled = MutableStateFlow(repository.isDemoWalkEnabled())
    val demoWalkEnabled: StateFlow<Boolean> = _demoWalkEnabled.asStateFlow()

    private val _themeMode = MutableStateFlow(repository.getThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _userHandle = MutableStateFlow(repository.getUserHandle())
    val userHandle: StateFlow<String> = _userHandle.asStateFlow()

    private val _selectedPinId = MutableStateFlow<String?>(null)
    val selectedPinId: StateFlow<String?> = _selectedPinId.asStateFlow()

    private val _discoverFilter = MutableStateFlow(DiscoverFilter.ALL)
    val discoverFilter: StateFlow<DiscoverFilter> = _discoverFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _showDropSheet = MutableStateFlow(false)
    val showDropSheet: StateFlow<Boolean> = _showDropSheet.asStateFlow()

    private val _replyTargetPinId = MutableStateFlow<String?>(null)
    val replyTargetPinId: StateFlow<String?> = _replyTargetPinId.asStateFlow()

    private val _showNotificationsSheet = MutableStateFlow(false)
    val showNotificationsSheet: StateFlow<Boolean> = _showNotificationsSheet.asStateFlow()

    private val _unlockToast = MutableStateFlow<UnlockToastState?>(null)
    val unlockToast: StateFlow<UnlockToastState?> = _unlockToast.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    private val _hasLocationPermission = MutableStateFlow(false)
    val hasLocationPermission: StateFlow<Boolean> = _hasLocationPermission.asStateFlow()

    private val _recenterSignal = MutableStateFlow(0)
    val recenterSignal: StateFlow<Int> = _recenterSignal.asStateFlow()

    val playbackState: StateFlow<PlaybackState> = audioEngine.playbackState
    val recordingState: StateFlow<RecordingState> = audioEngine.recordingState

    val notifications: StateFlow<List<NotificationEntity>> = repository.notifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pinModels: StateFlow<List<VoicePinUiModel>> = combine(
        repository.pins,
        repository.replies,
        _userLocation,
    ) { pins, replies, location ->
        val now = System.currentTimeMillis()
        val repliesByPin = replies.groupBy { it.pinId }
        pins.mapNotNull { pin ->
            // Skip expired local notes immediately
            if (pin.expiresAtMs != null && pin.expiresAtMs <= now) return@mapNotNull null
            val distance = GeoUtils.distanceMeters(
                location,
                GeoPoint(pin.latitude, pin.longitude),
            )
            // Enforce strict 5 km discovery radius (user's own drops remain visible)
            if (distance > GeoUtils.MAX_DISCOVERY_RADIUS_METERS && !pin.isDroppedByUser) {
                return@mapNotNull null
            }
            VoicePinUiModel(
                entity = pin,
                distanceMeters = distance,
                replies = repliesByPin[pin.id].orEmpty(),
            )
        }.sortedBy { it.distanceMeters }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pinModels: StateFlow<List<VoicePinUiModel>> = _pinModels

    val selectedPin: StateFlow<VoicePinUiModel?> = combine(
        _pinModels,
        _selectedPinId,
    ) { pins, selectedId ->
        if (selectedId == null) null else pins.firstOrNull { it.entity.id == selectedId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val filteredDiscoverPins: StateFlow<List<VoicePinUiModel>> = combine(
        _pinModels,
        _discoverFilter,
        _searchQuery,
    ) { pins, filter, query ->
        val q = query.trim().lowercase()
        pins.filter { model ->
            val matchesFilter = when (filter) {
                DiscoverFilter.ALL -> true
                DiscoverFilter.TRENDING -> model.entity.isTrending || model.replies.size >= 2
                DiscoverFilter.LOCAL_ALERTS -> model.entity.category == PinCategory.LOCAL_ALERT
                DiscoverFilter.HIDDEN_OFFERS -> model.entity.category == PinCategory.HIDDEN_OFFER
                DiscoverFilter.MUSIC -> model.entity.category == PinCategory.MUSIC
                DiscoverFilter.STORIES -> model.entity.category == PinCategory.STORY || model.entity.category == PinCategory.SECRET
            }
            val matchesQuery = q.isEmpty() ||
                model.entity.title.lowercase().contains(q) ||
                model.entity.authorHandle.lowercase().contains(q) ||
                model.entity.transcriptHint.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chainPins: StateFlow<List<VoicePinUiModel>> = _pinModels
        .combine(_selectedPinId) { pins, _ ->
            pins.sortedWith(
                compareByDescending<VoicePinUiModel> { it.userParticipated }
                    .thenByDescending { it.replies.size }
                    .thenBy { it.distanceMeters }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationsCount: StateFlow<Int> = notifications
        .combine(_currentTab) { list, _ -> list.count { !it.isRead } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val badges: StateFlow<List<BadgeItem>> = _pinModels
        .combine(_userHandle) { pins, _ ->
            val droppedCount = pins.count { it.entity.isDroppedByUser }
            val unlockedCount = pins.count { it.isAccessible }
            val replyCount = pins.sumOf { p -> p.replies.count { it.isDroppedByUser } }
            val offersClaimed = pins.count { it.entity.isCouponClaimed }
            listOf(
                BadgeItem("radar_pioneer", "First Echo", "Unlocked your first Goonj nearby", unlockedCount >= 1, GoonjTeal),
                BadgeItem("voice_dropper", "Voice Creator", "Dropped your first local note", droppedCount >= 1, GoonjOrange),
                BadgeItem("deal_hunter", "Golden Ear", "Claimed a hidden cafe offer", offersClaimed >= 1, GoonjGold),
                BadgeItem("chain_weaver", "Chain Weaver", "Replied to a voice chain", replyCount >= 1, GoonjPurple),
                BadgeItem("night_walker", "Block Explorer", "Unlocked 4+ nearby spots", unlockedCount >= 4, GoonjCyan),
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var walkJob: Job? = null
    private var toastJob: Job? = null
    private var cloudSyncJob: Job? = null
    private var moderationLogsJob: Job? = null
    private var pendingAuthAction: PendingAuthAction? = null
    private var knownUnlockedIds = mutableSetOf<String>()

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        _currentUser.value = user
        if (user != null) {
            onUserAuthenticated(user)
        } else {
            stopCloudListeners()
            _moderationLogs.value = emptyList()
        }
    }

    init {
        runCatching { Firebase.auth.addAuthStateListener(authStateListener) }
        viewModelScope.launch {
            repository.ensureSeeded(GeoUtils.KORAMANGALA_DEFAULT)
            val cleaned = repository.cleanupExpiredLocalData()
            _lastCleanupDeletedCount.value = cleaned
            delay(400L)
            _pinModels.value.filter { it.isAccessible }.forEach { knownUnlockedIds.add(it.entity.id) }
            // Pre-select the closest unlocked pin on first open so the radar card shines immediately
            if (_selectedPinId.value == null) {
                _selectedPinId.value = _pinModels.value.firstOrNull { it.isAccessible }?.entity?.id
                    ?: _pinModels.value.firstOrNull()?.entity?.id
            }
        }
        // Periodic automatic cleanup sweep for expired/old local notes every 15 minutes
        viewModelScope.launch {
            while (true) {
                delay(15L * 60L * 1000L)
                val deleted = repository.cleanupExpiredLocalData()
                if (deleted > 0) _lastCleanupDeletedCount.value = deleted
            }
        }
    }

    fun openLegalDoc(docType: LegalDocType) {
        _activeLegalDoc.value = docType
    }

    fun closeLegalDoc() {
        _activeLegalDoc.value = null
    }

    fun startP2pDiscovery() {
        p2pManager.startDiscovery()
    }

    fun stopP2pDiscovery() {
        p2pManager.stopDiscovery()
    }

    fun connectP2pPeer(peer: DiscoveredPeer) {
        p2pManager.connectAndTransfer(peer)
    }

    fun cleanupLocalDataNow() {
        viewModelScope.launch {
            val deleted = repository.cleanupExpiredLocalData()
            _lastCleanupDeletedCount.value = deleted
            _statusBannerMessage.value = if (deleted > 0) {
                "$deleted पुराने/एक्सपायर लोकल आइटम डिलीट किए गए"
            } else {
                "कोई पुराना/एक्सपायर डेटा नहीं मिला — डिवाइस साफ़ है"
            }
            clearStatusLater()
        }
    }

    private fun onUserAuthenticated(user: FirebaseUser) {
        val handleFromName = user.displayName
            ?.trim()
            ?.lowercase()
            ?.replace(Regex("[^a-z0-9]+"), ".")
            ?.trim('.')
            ?.take(20)
            ?.takeIf { it.isNotBlank() }
        if (handleFromName != null && _userHandle.value == "@meera.sonar") {
            updateUserHandle("@$handleFromName")
        }
        startCloudListeners(user)
    }

    private fun startCloudListeners(user: FirebaseUser) {
        stopCloudListeners()
        // Only observe moderation safety logs & user profile — audio notes stay strictly local on device.
        viewModelScope.launch {
            firestoreRepository.ensureUserProfile(user, _userHandle.value)
        }
        moderationLogsJob = viewModelScope.launch {
            firestoreRepository.observeModerationLogs(user.uid).collect { logs ->
                _moderationLogs.value = logs
            }
        }
    }

    private fun stopCloudListeners() {
        cloudSyncJob?.cancel()
        cloudSyncJob = null
        moderationLogsJob?.cancel()
        moderationLogsJob = null
    }

    fun tryAutoSignIn(context: Context) {
        if (_currentUser.value != null) return
        viewModelScope.launch {
            when (val result = GoogleAuthHelper.attemptAutoSignIn(context)) {
                is AuthAttemptResult.Success -> {
                    _currentUser.value = result.user
                    onUserAuthenticated(result.user)
                }
                else -> Unit
            }
        }
    }

    fun openAuthSheet(reason: String? = null) {
        _authReasonLabel.value = reason
        _authError.value = null
        _showAuthSheet.value = true
    }

    fun dismissAuthSheet() {
        _showAuthSheet.value = false
        _authError.value = null
        _authLoading.value = false
        pendingAuthAction = null
    }

    fun performGoogleSignIn(context: Context) {
        if (_authLoading.value) return
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            when (val result = GoogleAuthHelper.signInInteractive(context)) {
                is AuthAttemptResult.Success -> {
                    _currentUser.value = result.user
                    _showAuthSheet.value = false
                    _authLoading.value = false
                    _statusBannerMessage.value = "स्वागत है, ${result.user.displayName ?: "Explorer"}!"
                    clearStatusLater()
                    onUserAuthenticated(result.user)
                    val action = pendingAuthAction
                    pendingAuthAction = null
                    when (action) {
                        PendingAuthAction.OpenDrop -> {
                            audioEngine.resetRecording()
                            _moderationState.value = ModerationUiState.Idle
                            _showDropSheet.value = true
                        }
                        is PendingAuthAction.OpenReply -> {
                            audioEngine.resetRecording()
                            _moderationState.value = ModerationUiState.Idle
                            _replyTargetPinId.value = action.pinId
                        }
                        null -> Unit
                    }
                }
                AuthAttemptResult.Cancelled -> {
                    _authLoading.value = false
                }
                AuthAttemptResult.NoCredential -> {
                    _authLoading.value = false
                    _authError.value = "डिवाइस पर कोई Google अकाउंट नहीं मिला। कृपया पहले Google अकाउंट जोड़ें।"
                }
                is AuthAttemptResult.Error -> {
                    _authLoading.value = false
                    _authError.value = result.message
                }
            }
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            stopCloudListeners()
            GoogleAuthHelper.signOut(context)
            _currentUser.value = null
            _moderationLogs.value = emptyList()
            _statusBannerMessage.value = "Google अकाउंट से साइन आउट हो गया"
            clearStatusLater()
        }
    }

    fun selectTab(tab: MainTab) {
        _currentTab.value = tab
    }

    fun selectPin(pinId: String?) {
        _selectedPinId.value = pinId
    }

    fun focusPinOnMap(pinId: String) {
        _selectedPinId.value = pinId
        _currentTab.value = MainTab.MAP
        _showNotificationsSheet.value = false
    }

    fun setDiscoverFilter(filter: DiscoverFilter) {
        _discoverFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleLiveRadar(enabled: Boolean) {
        _liveRadarEnabled.value = enabled
        repository.setLiveRadarEnabled(enabled)
        _statusBannerMessage.value = if (enabled) "Live Radar alerts enabled" else "Live Radar paused"
        clearStatusLater()
    }

    fun toggleDemoWalk(enabled: Boolean) {
        _demoWalkEnabled.value = enabled
        repository.setDemoWalkEnabled(enabled)
        if (enabled) {
            _currentTab.value = MainTab.MAP
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        repository.setThemeMode(mode)
    }

    fun toggleQuickDarkLight(currentlyDark: Boolean) {
        val next = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(next)
    }

    fun openDropSheet() {
        if (_currentUser.value == null) {
            pendingAuthAction = PendingAuthAction.OpenDrop
            openAuthSheet("नई वॉयस स्टोरी रिकॉर्ड और पोस्ट करने के लिए कृपया Google से साइन इन करें।")
            return
        }
        audioEngine.resetRecording()
        _moderationState.value = ModerationUiState.Idle
        _showDropSheet.value = true
    }

    fun closeDropSheet() {
        audioEngine.resetRecording()
        _moderationState.value = ModerationUiState.Idle
        _showDropSheet.value = false
    }

    fun openReplySheet(pinId: String) {
        if (_currentUser.value == null) {
            pendingAuthAction = PendingAuthAction.OpenReply(pinId)
            openAuthSheet("इस वॉयस चेन में रिप्लाई जोड़ने के लिए कृपया Google से साइन इन करें।")
            return
        }
        audioEngine.resetRecording()
        _moderationState.value = ModerationUiState.Idle
        _replyTargetPinId.value = pinId
    }

    fun closeReplySheet() {
        audioEngine.resetRecording()
        _moderationState.value = ModerationUiState.Idle
        _replyTargetPinId.value = null
    }

    fun openNotificationsSheet() {
        _showNotificationsSheet.value = true
    }

    fun closeNotificationsSheet() {
        _showNotificationsSheet.value = false
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead()
        }
    }

    fun dismissUnlockToast() {
        _unlockToast.value = null
    }

    fun triggerRecenter() {
        _recenterSignal.value++
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _hasLocationPermission.value = granted
        if (!granted) {
            _neighborhoodLabel.value = "Koramangala"
            return
        }
        tryFetchRealGpsLocation()
    }

    @Suppress("MissingPermission")
    private fun tryFetchRealGpsLocation() {
        val ctx = getApplication<Application>()
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            if (loc != null && (best == null || loc.accuracy < best.accuracy)) {
                best = loc
            }
        }
        if (best != null && !_demoWalkEnabled.value) {
            val gpsPoint = GeoPoint(best.latitude, best.longitude)
            _userLocation.value = gpsPoint
            _neighborhoodLabel.value = "Nearby Radar"
            viewModelScope.launch {
                repository.reAnchorSeedPinsIfUntouched(gpsPoint)
                checkProximityUnlocks(gpsPoint)
            }
            _recenterSignal.value++
        }
    }

    fun walkToLocation(target: GeoPoint) {
        walkJob?.cancel()
        val start = _userLocation.value
        walkJob = viewModelScope.launch {
            val steps = 22
            for (i in 1..steps) {
                val fraction = i.toDouble() / steps.toDouble()
                val eased = 1.0 - (1.0 - fraction) * (1.0 - fraction)
                val nextPoint = GeoUtils.lerp(start, target, eased)
                _userLocation.value = nextPoint
                checkProximityUnlocks(nextPoint)
                delay(45L)
            }
            _userLocation.value = target
            checkProximityUnlocks(target)
        }
    }

    fun walkToPin(pin: VoicePinUiModel) {
        if (!_demoWalkEnabled.value) {
            _demoWalkEnabled.value = true
            repository.setDemoWalkEnabled(true)
        }
        _currentTab.value = MainTab.MAP
        _selectedPinId.value = pin.entity.id
        // Stop ~5m shy of the exact pin so the icon stays clearly distinct
        val target = GeoUtils.offsetMeters(
            GeoPoint(pin.entity.latitude, pin.entity.longitude),
            northMeters = -3.0,
            eastMeters = -3.0,
        )
        walkToLocation(target)
    }

    private suspend fun checkProximityUnlocks(location: GeoPoint) {
        val currentPins = _pinModels.value
        for (model in currentPins) {
            val dist = GeoUtils.distanceMeters(
                location,
                GeoPoint(model.entity.latitude, model.entity.longitude),
            )
            if (dist <= VoicePinUiModel.UNLOCK_RADIUS_METERS && !model.entity.isUnlockedByProximity) {
                repository.markPinProximityUnlocked(model.entity.id)
                if (!knownUnlockedIds.contains(model.entity.id)) {
                    knownUnlockedIds.add(model.entity.id)
                    if (_liveRadarEnabled.value) {
                        val metersInt = dist.roundToInt().coerceAtLeast(1)
                        showUnlockToast(
                            UnlockToastState(
                                pinId = model.entity.id,
                                title = model.entity.title,
                                distanceMeters = metersInt,
                                category = model.entity.category,
                            )
                        )
                        repository.insertNotification(
                            NotificationEntity(
                                id = "notif_${UUID.randomUUID()}",
                                pinId = model.entity.id,
                                title = "New Goonj unlocked ${metersInt}m away!",
                                message = "${model.entity.title} by ${model.entity.authorHandle} is now open to listen.",
                                timestampMs = System.currentTimeMillis(),
                                isRead = false,
                            )
                        )
                    }
                }
            }
        }
    }

    private fun showUnlockToast(toast: UnlockToastState) {
        toastJob?.cancel()
        _unlockToast.value = toast
        toastJob = viewModelScope.launch {
            delay(4800L)
            if (_unlockToast.value?.pinId == toast.pinId) {
                _unlockToast.value = null
            }
        }
    }

    fun dropVoiceNote(
        title: String,
        category: PinCategory,
        expiryOption: ExpiryOption,
        friendPinCode: String?,
        couponCode: String?,
        couponDescription: String?,
    ) {
        val user = _currentUser.value
        if (user == null) {
            pendingAuthAction = PendingAuthAction.OpenDrop
            _showDropSheet.value = false
            openAuthSheet("पोस्ट करने के लिए Google से साइन इन करें।")
            return
        }

        val rec = audioEngine.recordingState.value
        val now = System.currentTimeMillis()
        val loc = _userLocation.value
        val id = "user_pin_${UUID.randomUUID().toString().take(8)}"
        val cleanTitle = title.trim().ifEmpty { "${category.shortName} near ${_neighborhoodLabel.value}" }
        val cleanPin = friendPinCode?.filter { it.isDigit() }?.takeIf { it.length == 4 }
        val waveBars = rec.liveAmplitudes.ifEmpty { VoicePinEntity.defaultWaveform() }
        val waveCsv = waveBars.joinToString(",") { String.format(java.util.Locale.US, "%.2f", it) }
        val extraText = listOfNotNull(
            couponCode?.takeIf { category == PinCategory.HIDDEN_OFFER && it.isNotBlank() },
            couponDescription?.takeIf { category == PinCategory.HIDDEN_OFFER && it.isNotBlank() },
        ).joinToString(" - ")

        viewModelScope.launch {
            _moderationState.value = ModerationUiState.Scanning
            when (val modResult = moderationService.moderateSubmission(
                contentTypeLabel = "VOICE_PIN (${category.displayName})",
                title = cleanTitle,
                extraText = extraText,
                audioFilePath = rec.filePath,
                isSynthFallback = rec.isSynthFallback,
            )) {
                is ModerationResult.Blocked -> {
                    val deleted = deleteAudioFileSafely(rec.filePath)
                    audioEngine.resetRecording()
                    _moderationState.value = ModerationUiState.Blocked(modResult.verdict, deleted)
                    firestoreRepository.logBlockedModeration(
                        uid = user.uid,
                        logId = "mod_${UUID.randomUUID().toString().take(10)}",
                        contentType = "VOICE_PIN",
                        verdict = modResult.verdict,
                        localAudioDeleted = deleted,
                    )
                    repository.insertNotification(
                        NotificationEntity(
                            id = "notif_mod_${UUID.randomUUID().toString().take(6)}",
                            pinId = null,
                            title = "AI मॉडरेशन: कंटेंट ब्लॉक किया गया",
                            message = modResult.verdict.reasonHi,
                            timestampMs = now,
                            isRead = false,
                        )
                    )
                    return@launch
                }
                is ModerationResult.Error -> {
                    _moderationState.value = ModerationUiState.Error(modResult.message)
                    return@launch
                }
                is ModerationResult.Approved -> {
                    val newPin = VoicePinEntity(
                        id = id,
                        title = cleanTitle,
                        transcriptHint = when {
                            !cleanPin.isNullOrBlank() -> "Locked for a friend with a 4-digit secret PIN."
                            rec.isSynthFallback -> "Studio synth voice echo dropped right at your radar coordinates."
                            else -> "Fresh live voice note verified by AI moderation."
                        },
                        authorHandle = _userHandle.value,
                        categoryName = category.name,
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        createdAtMs = now,
                        expiresAtMs = expiryOption.durationMs?.let { now + it },
                        durationSec = rec.elapsedSec.coerceIn(1, 30),
                        audioFilePath = rec.filePath,
                        waveformCsv = waveCsv,
                        couponCode = if (category == PinCategory.HIDDEN_OFFER) couponCode?.trim()?.uppercase()?.ifEmpty { "LOCAL15" } else null,
                        couponDescription = if (category == PinCategory.HIDDEN_OFFER) couponDescription?.trim()?.ifEmpty { "15% Off Nearby Special" } else null,
                        isCouponClaimed = false,
                        lockPinCode = cleanPin,
                        isPinUnlocked = true,
                        isUnlockedByProximity = true,
                        isSeeded = false,
                        isDroppedByUser = true,
                        isTrending = false,
                        likesCount = 1,
                        isLikedByUser = true,
                    )
                    repository.insertPin(newPin)
                    knownUnlockedIds.add(id)
                    repository.insertNotification(
                        NotificationEntity(
                            id = "notif_drop_${UUID.randomUUID().toString().take(6)}",
                            pinId = id,
                            title = "Goonj Saved Locally!",
                            message = "\"$cleanTitle\" सुरक्षित रूप से सिर्फ आपके डिवाइस पर सेव हुआ (5 km P2P शेयरिंग के लिए तैयार)।",
                            timestampMs = now,
                            isRead = false,
                        )
                    )
                    _selectedPinId.value = id
                    _showDropSheet.value = false
                    _moderationState.value = ModerationUiState.Idle
                    _currentTab.value = MainTab.MAP
                    audioEngine.resetRecording()
                    _recenterSignal.value++
                    _statusBannerMessage.value = "सत्यापित! \"$cleanTitle\" सिर्फ आपके डिवाइस पर सेव हो गया।"
                    clearStatusLater()
                }
            }
        }
    }

    fun appendVoiceReply(pinId: String, summary: String) {
        val user = _currentUser.value
        if (user == null) {
            pendingAuthAction = PendingAuthAction.OpenReply(pinId)
            _replyTargetPinId.value = null
            openAuthSheet("रिप्लाई जोड़ने के लिए Google से साइन इन करें।")
            return
        }

        val rec = audioEngine.recordingState.value
        val now = System.currentTimeMillis()
        val waveBars = rec.liveAmplitudes.ifEmpty { VoicePinEntity.defaultWaveform().take(16) }
        val waveCsv = waveBars.joinToString(",") { String.format(java.util.Locale.US, "%.2f", it) }
        val cleanSummary = summary.trim().ifEmpty {
            if (rec.isSynthFallback) "Left a quick studio echo in this chain." else "Voice reply recorded on location."
        }

        viewModelScope.launch {
            _moderationState.value = ModerationUiState.Scanning
            when (val modResult = moderationService.moderateSubmission(
                contentTypeLabel = "VOICE_REPLY",
                title = "Voice reply",
                extraText = cleanSummary,
                audioFilePath = rec.filePath,
                isSynthFallback = rec.isSynthFallback,
            )) {
                is ModerationResult.Blocked -> {
                    val deleted = deleteAudioFileSafely(rec.filePath)
                    audioEngine.resetRecording()
                    _moderationState.value = ModerationUiState.Blocked(modResult.verdict, deleted)
                    firestoreRepository.logBlockedModeration(
                        uid = user.uid,
                        logId = "mod_${UUID.randomUUID().toString().take(10)}",
                        contentType = "VOICE_REPLY",
                        verdict = modResult.verdict,
                        localAudioDeleted = deleted,
                    )
                    return@launch
                }
                is ModerationResult.Error -> {
                    _moderationState.value = ModerationUiState.Error(modResult.message)
                    return@launch
                }
                is ModerationResult.Approved -> {
                    val reply = VoiceReplyEntity(
                        id = "user_reply_${UUID.randomUUID().toString().take(8)}",
                        pinId = pinId,
                        authorHandle = _userHandle.value,
                        noteSummary = cleanSummary,
                        createdAtMs = now,
                        durationSec = rec.elapsedSec.coerceIn(1, 15),
                        audioFilePath = rec.filePath,
                        waveformCsv = waveCsv,
                        isDroppedByUser = true,
                    )
                    repository.insertReply(reply)
                    _replyTargetPinId.value = null
                    _moderationState.value = ModerationUiState.Idle
                    audioEngine.resetRecording()
                    _statusBannerMessage.value = "सत्यापित रिप्लाई डिवाइस पर सेव हो गया!"
                    clearStatusLater()
                }
            }
        }
    }

    private suspend fun deleteAudioFileSafely(path: String?): Boolean = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext false
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete() else false
        }.getOrDefault(false)
    }

    fun unlockSecretPin(pinId: String, enteredPin: String): Boolean {
        val target = _pinModels.value.firstOrNull { it.entity.id == pinId } ?: return false
        return if (target.entity.lockPinCode == enteredPin.trim()) {
            viewModelScope.launch {
                repository.markSecretPinUnlocked(pinId)
            }
            _statusBannerMessage.value = "Secret note unlocked!"
            clearStatusLater()
            true
        } else {
            false
        }
    }

    fun claimOfferCoupon(pinId: String) {
        viewModelScope.launch {
            repository.markCouponClaimed(pinId)
            _currentUser.value?.uid?.let { uid ->
                val target = _pinModels.value.firstOrNull { it.entity.id == pinId }
                if (target?.entity?.isDroppedByUser == true) {
                    firestoreRepository.updatePinLikeAndCoupon(uid, pinId, couponClaimed = true)
                }
            }
            _statusBannerMessage.value = "Offer saved to your Profile vault!"
            clearStatusLater()
        }
    }

    fun toggleLike(pin: VoicePinUiModel) {
        val nextLiked = !pin.entity.isLikedByUser
        val nextCount = (pin.entity.likesCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
        viewModelScope.launch {
            repository.updateLike(pin.entity.id, nextLiked, nextCount)
            _currentUser.value?.uid?.let { uid ->
                if (pin.entity.isDroppedByUser) {
                    firestoreRepository.updatePinLikeAndCoupon(uid, pin.entity.id, likesCount = nextCount)
                }
            }
        }
    }

    fun deleteUserPin(pinId: String) {
        viewModelScope.launch {
            if (_selectedPinId.value == pinId) _selectedPinId.value = null
            repository.deletePin(pinId)
            _currentUser.value?.uid?.let { uid ->
                firestoreRepository.deleteVoicePin(uid, pinId)
            }
            _statusBannerMessage.value = "Voice note removed"
            clearStatusLater()
        }
    }

    fun updateUserHandle(newHandle: String) {
        if (newHandle.isBlank()) return
        repository.setUserHandle(newHandle)
        _userHandle.value = repository.getUserHandle()
    }

    fun togglePlayAudio(audioId: String, filePath: String?, durationSec: Int, category: PinCategory) {
        audioEngine.togglePlay(audioId, filePath, durationSec, category)
    }

    fun seekAudio(audioId: String, fraction: Float) {
        audioEngine.seekTo(audioId, fraction)
    }

    fun clearStatusMessage() {
        _statusBannerMessage.value = null
    }

    private fun clearStatusLater() {
        viewModelScope.launch {
            delay(2800L)
            _statusBannerMessage.value = null
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopCloudListeners()
        p2pManager.release()
        runCatching { Firebase.auth.removeAuthStateListener(authStateListener) }
        audioEngine.release()
    }
}
