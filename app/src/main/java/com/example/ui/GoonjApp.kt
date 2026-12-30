package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.MainTab
import com.example.ui.components.BottomNavBar
import com.example.ui.components.DropVoiceSheet
import com.example.ui.components.GoogleSignInSheet
import com.example.ui.components.LegalDocType
import com.example.ui.components.LegalDocsSheet
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.RadarToast
import com.example.ui.components.ReplySheet
import com.example.ui.components.TopRadarBar
import com.example.ui.screens.ChainsScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RadarMapScreen
import com.example.ui.theme.GoonjTheme

@Composable
fun GoonjApp(
    viewModel: GoonjViewModel = viewModel(),
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

    GoonjTheme(themeMode = themeMode) {
        val c = GoonjTheme.colors
        val context = LocalContext.current

        val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
        val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()
        val neighborhood by viewModel.neighborhoodLabel.collectAsStateWithLifecycle()
        val liveRadarEnabled by viewModel.liveRadarEnabled.collectAsStateWithLifecycle()
        val demoWalkEnabled by viewModel.demoWalkEnabled.collectAsStateWithLifecycle()
        val userHandle by viewModel.userHandle.collectAsStateWithLifecycle()
        val pins by viewModel.pinModels.collectAsStateWithLifecycle()
        val selectedPin by viewModel.selectedPin.collectAsStateWithLifecycle()
        val discoverPins by viewModel.filteredDiscoverPins.collectAsStateWithLifecycle()
        val discoverFilter by viewModel.discoverFilter.collectAsStateWithLifecycle()
        val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
        val chainPins by viewModel.chainPins.collectAsStateWithLifecycle()
        val notifications by viewModel.notifications.collectAsStateWithLifecycle()
        val unreadCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
        val badges by viewModel.badges.collectAsStateWithLifecycle()
        val showDropSheet by viewModel.showDropSheet.collectAsStateWithLifecycle()
        val replyTargetPinId by viewModel.replyTargetPinId.collectAsStateWithLifecycle()
        val showNotificationsSheet by viewModel.showNotificationsSheet.collectAsStateWithLifecycle()
        val unlockToast by viewModel.unlockToast.collectAsStateWithLifecycle()
        val statusBanner by viewModel.statusBannerMessage.collectAsStateWithLifecycle()
        val recenterSignal by viewModel.recenterSignal.collectAsStateWithLifecycle()
        val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
        val recordingState by viewModel.recordingState.collectAsStateWithLifecycle()
        val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
        val showAuthSheet by viewModel.showAuthSheet.collectAsStateWithLifecycle()
        val authReasonLabel by viewModel.authReasonLabel.collectAsStateWithLifecycle()
        val authLoading by viewModel.authLoading.collectAsStateWithLifecycle()
        val authError by viewModel.authError.collectAsStateWithLifecycle()
        val moderationState by viewModel.moderationState.collectAsStateWithLifecycle()
        val moderationLogs by viewModel.moderationLogs.collectAsStateWithLifecycle()
        val p2pState by viewModel.p2pState.collectAsStateWithLifecycle()
        val lastCleanupDeletedCount by viewModel.lastCleanupDeletedCount.collectAsStateWithLifecycle()
        val activeLegalDoc by viewModel.activeLegalDoc.collectAsStateWithLifecycle()

        val locationLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { perms ->
            val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            viewModel.onLocationPermissionResult(granted)
        }

        LaunchedEffect(Unit) {
            viewModel.tryAutoSignIn(context)
            val fineGranted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val coarseGranted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (fineGranted || coarseGranted) {
                viewModel.onLocationPermissionResult(true)
            } else {
                locationLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    )
                )
            }
        }

        BackHandler(enabled = currentTab != MainTab.MAP) {
            viewModel.selectTab(MainTab.MAP)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.bg),
        ) {
            Crossfade(
                targetState = currentTab,
                label = "main_tab_crossfade",
                modifier = Modifier.fillMaxSize(),
            ) { tab ->
                when (tab) {
                    MainTab.MAP -> RadarMapScreen(
                        pins = pins,
                        selectedPin = selectedPin,
                        userLocation = userLocation,
                        liveRadarEnabled = liveRadarEnabled,
                        demoWalkEnabled = demoWalkEnabled,
                        playbackState = playbackState,
                        recenterSignal = recenterSignal,
                        tileCacheManager = viewModel.tileCacheManager,
                        onSelectPin = viewModel::selectPin,
                        onWalkToPoint = viewModel::walkToLocation,
                        onWalkToPin = viewModel::walkToPin,
                        onPlayToggle = { p ->
                            viewModel.togglePlayAudio(
                                audioId = p.entity.id,
                                filePath = p.entity.audioFilePath,
                                durationSec = p.entity.durationSec,
                                category = p.entity.category,
                            )
                        },
                        onSeek = viewModel::seekAudio,
                        onAddReply = viewModel::openReplySheet,
                        onOpenChain = { viewModel.selectTab(MainTab.CHAINS) },
                        onClaimCoupon = viewModel::claimOfferCoupon,
                        onUnlockSecretPin = viewModel::unlockSecretPin,
                        onToggleLike = viewModel::toggleLike,
                    )

                    MainTab.DISCOVER -> DiscoverScreen(
                        pins = discoverPins,
                        activeFilter = discoverFilter,
                        searchQuery = searchQuery,
                        neighborhood = neighborhood,
                        playbackState = playbackState,
                        onSelectFilter = viewModel::setDiscoverFilter,
                        onSearchChange = viewModel::setSearchQuery,
                        onPlayToggle = { p ->
                            viewModel.togglePlayAudio(
                                audioId = p.entity.id,
                                filePath = p.entity.audioFilePath,
                                durationSec = p.entity.durationSec,
                                category = p.entity.category,
                            )
                        },
                        onViewOnMap = viewModel::focusPinOnMap,
                        onWalkHere = viewModel::walkToPin,
                    )

                    MainTab.CHAINS -> ChainsScreen(
                        chains = chainPins,
                        playbackState = playbackState,
                        onPlayAudio = viewModel::togglePlayAudio,
                        onSeekAudio = viewModel::seekAudio,
                        onAddReply = viewModel::openReplySheet,
                        onWalkToPin = viewModel::walkToPin,
                    )

                    MainTab.PROFILE -> ProfileScreen(
                        userHandle = userHandle,
                        neighborhood = neighborhood,
                        allPins = pins,
                        badges = badges,
                        currentUser = currentUser,
                        moderationLogs = moderationLogs,
                        p2pState = p2pState,
                        p2pRequiredPermissions = viewModel.p2pManager.requiredRuntimePermissions(),
                        lastCleanupDeletedCount = lastCleanupDeletedCount,
                        themeMode = themeMode,
                        liveRadarEnabled = liveRadarEnabled,
                        demoWalkEnabled = demoWalkEnabled,
                        onSignInClick = { viewModel.openAuthSheet() },
                        onSignOutClick = { viewModel.signOut(context) },
                        onStartP2pDiscovery = viewModel::startP2pDiscovery,
                        onStopP2pDiscovery = viewModel::stopP2pDiscovery,
                        onConnectP2pPeer = viewModel::connectP2pPeer,
                        onCleanupLocalData = viewModel::cleanupLocalDataNow,
                        onOpenPrivacyPolicy = { viewModel.openLegalDoc(LegalDocType.PRIVACY_POLICY) },
                        onOpenTerms = { viewModel.openLegalDoc(LegalDocType.TERMS_AND_CONDITIONS) },
                        onSelectThemeMode = viewModel::setThemeMode,
                        onToggleLiveRadar = viewModel::toggleLiveRadar,
                        onToggleDemoWalk = viewModel::toggleDemoWalk,
                        onOpenPinOnMap = viewModel::focusPinOnMap,
                        onDeletePin = viewModel::deleteUserPin,
                    )
                }
            }

            TopRadarBar(
                neighborhood = neighborhood,
                liveRadarEnabled = liveRadarEnabled,
                demoWalkEnabled = demoWalkEnabled,
                unreadCount = unreadCount,
                onToggleLiveRadar = viewModel::toggleLiveRadar,
                onToggleDemoWalk = viewModel::toggleDemoWalk,
                onToggleTheme = { viewModel.toggleQuickDarkLight(c.isDark) },
                onOpenNotifications = viewModel::openNotificationsSheet,
                modifier = Modifier.align(Alignment.TopCenter),
            )

            RadarToast(
                toast = unlockToast,
                onListenClick = viewModel::focusPinOnMap,
                onDismiss = viewModel::dismissUnlockToast,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 96.dp),
            )

            AnimatedVisibility(
                visible = statusBanner != null && unlockToast == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 100.dp),
            ) {
                if (statusBanner != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(c.statusPillBg)
                            .border(1.dp, c.teal.copy(alpha = 0.6f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = statusBanner.orEmpty(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFFF1F5F9),
                        )
                    }
                }
            }

            BottomNavBar(
                currentTab = currentTab,
                onSelectTab = viewModel::selectTab,
                onDropVoiceClick = viewModel::openDropSheet,
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            if (showDropSheet) {
                DropVoiceSheet(
                    recordingState = recordingState,
                    moderationState = moderationState,
                    neighborhood = neighborhood,
                    onStartRecord = { synth -> viewModel.audioEngine.startRecording(maxSec = 30, useSynthFallback = synth) },
                    onStopRecord = { viewModel.audioEngine.stopRecording() },
                    onDropHere = { title, cat, expiry, pinCode, code, desc ->
                        viewModel.dropVoiceNote(
                            title = title,
                            category = cat,
                            expiryOption = expiry,
                            friendPinCode = pinCode,
                            couponCode = code,
                            couponDescription = desc,
                        )
                    },
                    onDismiss = viewModel::closeDropSheet,
                )
            }

            val replyTarget = replyTargetPinId?.let { id -> pins.firstOrNull { it.entity.id == id } }
            if (replyTarget != null) {
                ReplySheet(
                    targetPin = replyTarget,
                    recordingState = recordingState,
                    moderationState = moderationState,
                    onStartRecord = { synth -> viewModel.audioEngine.startRecording(maxSec = 15, useSynthFallback = synth) },
                    onStopRecord = { viewModel.audioEngine.stopRecording() },
                    onSubmitReply = { summary -> viewModel.appendVoiceReply(replyTarget.entity.id, summary) },
                    onDismiss = viewModel::closeReplySheet,
                )
            }

            if (showAuthSheet) {
                GoogleSignInSheet(
                    isLoading = authLoading,
                    errorMessage = authError,
                    reasonLabel = authReasonLabel,
                    onGoogleSignInClick = { viewModel.performGoogleSignIn(context) },
                    onOpenPrivacy = { viewModel.openLegalDoc(LegalDocType.PRIVACY_POLICY) },
                    onOpenTerms = { viewModel.openLegalDoc(LegalDocType.TERMS_AND_CONDITIONS) },
                    onDismiss = viewModel::dismissAuthSheet,
                )
            }

            activeLegalDoc?.let { docType ->
                LegalDocsSheet(
                    docType = docType,
                    onDismiss = viewModel::closeLegalDoc,
                )
            }

            if (showNotificationsSheet) {
                NotificationsSheet(
                    notifications = notifications,
                    onMarkAllRead = viewModel::markAllNotificationsRead,
                    onOpenPin = viewModel::focusPinOnMap,
                    onDismiss = viewModel::closeNotificationsSheet,
                )
            }
        }
    }
}
