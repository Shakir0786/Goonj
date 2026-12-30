package com.example.p2p

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.VoicePinEntity
import com.example.map.GeoPoint
import com.example.map.GeoUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

private const val TAG = "NearbyP2pManager"
private const val P2P_SOCKET_PORT = 8988
private const val MAX_TRANSFER_AUDIO_BYTES = 2 * 1024 * 1024 // 2 MB cap for quick direct P2P transfer

enum class P2pTransport {
    WIFI_DIRECT,
    BLUETOOTH,
}

data class DiscoveredPeer(
    val address: String,
    val name: String,
    val transport: P2pTransport,
    val isConnected: Boolean = false,
)

data class P2pUiState(
    val isWifiDirectSupported: Boolean = false,
    val isBluetoothSupported: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val isDiscovering: Boolean = false,
    val isTransferring: Boolean = false,
    val peers: List<DiscoveredPeer> = emptyList(),
    val statusMessage: String = "ऑन-डिवाइस P2P तैयार है (अधिकतम 5 km दायरा)",
    val sentCount: Int = 0,
    val receivedCount: Int = 0,
)

/**
 * Direct device-to-device peer discovery and voice note transfer using
 * Android Wi-Fi Direct (WifiP2pManager) and Bluetooth (BluetoothAdapter).
 *
 * No centralized server or Cloud Storage is used.
 * Incoming notes are validated against the strict 5 km discovery radius and expiry time.
 */
class NearbyP2pManager(
    context: Context,
    private val localLocationProvider: () -> GeoPoint,
    private val localPinsProvider: () -> List<VoicePinEntity>,
    private val onPinReceived: suspend (VoicePinEntity) -> Unit,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val wifiP2pManager: WifiP2pManager? =
        appContext.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private var wifiChannel: WifiP2pManager.Channel? = null

    private val bluetoothAdapter: BluetoothAdapter? =
        (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private val _state = MutableStateFlow(
        P2pUiState(
            isWifiDirectSupported = wifiP2pManager != null,
            isBluetoothSupported = bluetoothAdapter != null,
            isBluetoothEnabled = runCatching { bluetoothAdapter?.isEnabled == true }.getOrDefault(false),
        )
    )
    val state: StateFlow<P2pUiState> = _state.asStateFlow()

    private var receiversRegistered = false
    private var serverJob: Job? = null
    private val discoveredMap = LinkedHashMap<String, DiscoveredPeer>()

    private val wifiP2pReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                    val ch = wifiChannel ?: return
                    if (!hasWifiDirectPermissions()) return
                    wifiP2pManager?.requestPeers(ch) { peerList ->
                        val devices: Collection<WifiP2pDevice> = peerList.deviceList.orEmpty()
                        devices.forEach { d ->
                            discoveredMap["wifi:${d.deviceAddress}"] = DiscoveredPeer(
                                address = d.deviceAddress,
                                name = d.deviceName.ifBlank { "Wi-Fi Direct डिवाइस" },
                                transport = P2pTransport.WIFI_DIRECT,
                                isConnected = d.status == WifiP2pDevice.CONNECTED,
                            )
                        }
                        publishPeers()
                    }
                }

                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                    val ch = wifiChannel ?: return
                    if (!hasWifiDirectPermissions()) return
                    wifiP2pManager?.requestConnectionInfo(ch) { info ->
                        if (info != null && info.groupFormed) {
                            if (info.isGroupOwner) {
                                startP2pSocketServer()
                            } else {
                                val host = info.groupOwnerAddress?.hostAddress
                                if (!host.isNullOrBlank()) {
                                    sendLocalNotesToPeer(host)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private val bluetoothReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (device != null && hasBluetoothPermissions()) {
                        val safeName = runCatching { device.name }.getOrNull()
                            ?.takeIf { it.isNotBlank() } ?: "Bluetooth डिवाइस"
                        discoveredMap["bt:${device.address}"] = DiscoveredPeer(
                            address = device.address,
                            name = safeName,
                            transport = P2pTransport.BLUETOOTH,
                        )
                        publishPeers()
                    }
                }

                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _state.update {
                        it.copy(
                            isDiscovering = false,
                            statusMessage = if (discoveredMap.isEmpty()) {
                                "5 km दायरे में अभी कोई नज़दीकी P2P डिवाइस नहीं मिला"
                            } else {
                                "${discoveredMap.size} नज़दीकी डिवाइस मिले — ट्रांसफर के लिए टैप करें"
                            },
                        )
                    }
                }
            }
        }
    }

    fun requiredRuntimePermissions(): Array<String> {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms.add(Manifest.permission.BLUETOOTH_SCAN)
            perms.add(Manifest.permission.BLUETOOTH_CONNECT)
            perms.add(Manifest.permission.BLUETOOTH_ADVERTISE)
        }
        return perms.toTypedArray()
    }

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun hasWifiDirectPermissions(): Boolean {
        val wifiOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.NEARBY_WIFI_DEVICES) == PackageManager.PERMISSION_GRANTED
        } else true
        return wifiOk && hasLocationPermission()
    }

    fun hasBluetoothPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            hasLocationPermission()
        }
    }

    fun registerIfNeeded() {
        if (receiversRegistered) return
        runCatching {
            if (wifiP2pManager != null && wifiChannel == null) {
                wifiChannel = wifiP2pManager.initialize(appContext, appContext.mainLooper, null)
            }
            val wifiFilter = IntentFilter().apply {
                addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            }
            val btFilter = IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(wifiP2pReceiver, wifiFilter, Context.RECEIVER_NOT_EXPORTED)
                appContext.registerReceiver(bluetoothReceiver, btFilter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                appContext.registerReceiver(wifiP2pReceiver, wifiFilter)
                appContext.registerReceiver(bluetoothReceiver, btFilter)
            }
            receiversRegistered = true
        }.onFailure { e ->
            Log.w(TAG, "Unable to register P2P receivers", e)
        }
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery() {
        registerIfNeeded()
        discoveredMap.clear()
        val wifiOk = hasWifiDirectPermissions()
        val btOk = hasBluetoothPermissions()
        val btEnabled = runCatching { bluetoothAdapter?.isEnabled == true }.getOrDefault(false)

        if (!wifiOk && !btOk) {
            _state.update {
                it.copy(
                    isDiscovering = false,
                    isBluetoothEnabled = btEnabled,
                    statusMessage = "नज़दीकी डिवाइस खोजने के लिए Location, Wi-Fi Direct और Bluetooth परमिशन दें",
                )
            }
            return
        }

        _state.update {
            it.copy(
                isDiscovering = true,
                isBluetoothEnabled = btEnabled,
                peers = emptyList(),
                statusMessage = "Bluetooth और Wi-Fi Direct से 5 km दायरे में डिवाइस खोजे जा रहे हैं...",
            )
        }

        // Start Wi-Fi Direct discovery if available
        val ch = wifiChannel
        if (wifiP2pManager != null && ch != null && wifiOk) {
            wifiP2pManager.discoverPeers(ch, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    Log.d(TAG, "Wi-Fi Direct discovery started")
                }

                override fun onFailure(reason: Int) {
                    Log.w(TAG, "Wi-Fi Direct discovery failed with code $reason")
                }
            })
        }

        // Start Bluetooth discovery if available and enabled
        val bt = bluetoothAdapter
        if (bt != null && btOk && btEnabled) {
            runCatching {
                if (bt.isDiscovering) bt.cancelDiscovery()
                bt.startDiscovery()
            }.onFailure { e ->
                Log.w(TAG, "Bluetooth discovery error", e)
            }
        } else if (wifiP2pManager == null) {
            _state.update {
                it.copy(
                    isDiscovering = false,
                    statusMessage = if (!btEnabled) "कृपया Bluetooth चालू करें" else "इस डिवाइस पर P2P हार्डवेयर उपलब्ध नहीं है",
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        val ch = wifiChannel
        val wifi = wifiP2pManager
        if (wifi != null && ch != null && hasWifiDirectPermissions()) {
            runCatching { wifi.stopPeerDiscovery(ch, null) }
        }
        val bt = bluetoothAdapter
        if (bt != null && hasBluetoothPermissions()) {
            runCatching {
                if (bt.isDiscovering) bt.cancelDiscovery()
            }
        }
        _state.update {
            it.copy(
                isDiscovering = false,
                statusMessage = "खोज रोकी गई (${discoveredMap.size} डिवाइस सूचीबद्ध)",
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun connectAndTransfer(peer: DiscoveredPeer) {
        if (peer.transport == P2pTransport.WIFI_DIRECT) {
            val ch = wifiChannel
            if (wifiP2pManager == null || ch == null || !hasWifiDirectPermissions()) {
                _state.update { it.copy(statusMessage = "Wi-Fi Direct परमिशन उपलब्ध नहीं है") }
                return
            }
            val config = WifiP2pConfig().apply {
                deviceAddress = peer.address
            }
            _state.update { it.copy(isTransferring = true, statusMessage = "${peer.name} से जुड़ रहे हैं...") }
            wifiP2pManager.connect(ch, config, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    _state.update { it.copy(statusMessage = "${peer.name} से कनेक्शन अनुरोध भेजा गया") }
                }

                override fun onFailure(reason: Int) {
                    _state.update {
                        it.copy(
                            isTransferring = false,
                            statusMessage = "Wi-Fi Direct कनेक्शन असफल (कोड $reason)",
                        )
                    }
                }
            })
        } else {
            _state.update {
                it.copy(
                    statusMessage = "${peer.name} Bluetooth पर मिला — सीधी ऑडियो ट्रांसफर के लिए Wi-Fi Direct या पेयरिंग चालू रखें",
                )
            }
        }
    }

    private fun startP2pSocketServer() {
        if (serverJob?.isActive == true) return
        serverJob = scope.launch {
            runCatching {
                ServerSocket(P2P_SOCKET_PORT).use { serverSocket ->
                    serverSocket.soTimeout = 30_000
                    val client = serverSocket.accept()
                    client.use { socket ->
                        receivePayloadFromSocket(socket)
                    }
                }
            }.onFailure { e ->
                Log.w(TAG, "P2P socket server ended: ${e.message}")
            }
        }
    }

    private fun sendLocalNotesToPeer(groupOwnerHost: String) {
        scope.launch {
            _state.update { it.copy(isTransferring = true, statusMessage = "नोट्स सीधे P2P से भेजे जा रहे हैं...") }
            val result = runCatching {
                val userLoc = localLocationProvider()
                val now = System.currentTimeMillis()
                val eligiblePins = localPinsProvider().filter { pin ->
                    val notExpired = pin.expiresAtMs == null || pin.expiresAtMs > now
                    val within5Km = GeoUtils.isWithinDiscoveryRadius(userLoc, GeoPoint(pin.latitude, pin.longitude))
                    notExpired && within5Km && !pin.isSeeded
                }
                val jsonArray = JSONArray()
                eligiblePins.forEach { pin ->
                    val obj = JSONObject().apply {
                        put("id", pin.id)
                        put("title", pin.title)
                        put("transcriptHint", pin.transcriptHint)
                        put("authorHandle", pin.authorHandle)
                        put("categoryName", pin.categoryName)
                        put("latitude", pin.latitude)
                        put("longitude", pin.longitude)
                        put("createdAtMs", pin.createdAtMs)
                        if (pin.expiresAtMs != null) put("expiresAtMs", pin.expiresAtMs)
                        put("durationSec", pin.durationSec)
                        put("waveformCsv", pin.waveformCsv)
                        if (!pin.audioFilePath.isNullOrBlank()) {
                            val file = File(pin.audioFilePath)
                            if (file.exists() && file.length() in 1L..MAX_TRANSFER_AUDIO_BYTES) {
                                put("audioBase64", Base64.encodeToString(file.readBytes(), Base64.NO_WRAP))
                            }
                        }
                    }
                    jsonArray.put(obj)
                }

                Socket().use { socket ->
                    socket.connect(InetSocketAddress(groupOwnerHost, P2P_SOCKET_PORT), 5_000)
                    BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8)).use { writer ->
                        writer.write(jsonArray.toString())
                        writer.newLine()
                        writer.flush()
                    }
                }
                eligiblePins.size
            }
            result.onSuccess { sent ->
                _state.update {
                    it.copy(
                        isTransferring = false,
                        sentCount = it.sentCount + sent,
                        statusMessage = "$sent वॉयस नोट्स सीधे P2P से भेजे गए",
                    )
                }
            }.onFailure { e ->
                _state.update {
                    it.copy(
                        isTransferring = false,
                        statusMessage = "P2P ट्रांसफर में त्रुटि: ${e.localizedMessage ?: "कनेक्शन टूटा"}",
                    )
                }
            }
        }
    }

    private suspend fun receivePayloadFromSocket(socket: Socket) {
        val raw = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8)).readLine() ?: return
        val jsonArray = JSONArray(raw)
        val userLoc = localLocationProvider()
        val now = System.currentTimeMillis()
        val audioDir = File(appContext.filesDir, "goonj_audio").apply { mkdirs() }
        var accepted = 0

        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.optJSONObject(i) ?: continue
            val lat = obj.optDouble("latitude", Double.NaN)
            val lng = obj.optDouble("longitude", Double.NaN)
            if (lat.isNaN() || lng.isNaN()) continue

            // Enforce strict 5 km discovery radius on incoming P2P notes
            if (!GeoUtils.isWithinDiscoveryRadius(userLoc, GeoPoint(lat, lng))) continue

            val expiresAtMs = if (obj.has("expiresAtMs")) obj.optLong("expiresAtMs") else null
            if (expiresAtMs != null && expiresAtMs <= now) continue

            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
            var savedAudioPath: String? = null
            val b64 = obj.optString("audioBase64", "")
            if (b64.isNotBlank()) {
                val bytes = runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull()
                if (bytes != null && bytes.size <= MAX_TRANSFER_AUDIO_BYTES) {
                    val outFile = File(audioDir, "p2p_${id}.m4a")
                    outFile.writeBytes(bytes)
                    savedAudioPath = outFile.absolutePath
                }
            }

            val pin = VoicePinEntity(
                id = id,
                title = obj.optString("title", "Nearby P2P Note").take(80),
                transcriptHint = obj.optString("transcriptHint", "Received directly via P2P").take(300),
                authorHandle = obj.optString("authorHandle", "@nearby").take(40),
                categoryName = obj.optString("categoryName", "STORY"),
                latitude = lat,
                longitude = lng,
                createdAtMs = obj.optLong("createdAtMs", now),
                expiresAtMs = expiresAtMs,
                durationSec = obj.optInt("durationSec", 5).coerceIn(1, 30),
                audioFilePath = savedAudioPath,
                waveformCsv = obj.optString("waveformCsv", ""),
                couponCode = null,
                couponDescription = null,
                isCouponClaimed = false,
                lockPinCode = null,
                isPinUnlocked = true,
                isUnlockedByProximity = false,
                isSeeded = false,
                isDroppedByUser = false,
                isTrending = false,
                likesCount = 0,
                isLikedByUser = false,
            )
            onPinReceived(pin)
            accepted++
        }

        _state.update {
            it.copy(
                receivedCount = it.receivedCount + accepted,
                statusMessage = "$accepted नए वॉयस नोट्स सीधे नज़दीकी डिवाइस से प्राप्त हुए!",
            )
        }
    }

    private fun publishPeers() {
        _state.update {
            it.copy(
                peers = discoveredMap.values.toList(),
                statusMessage = if (discoveredMap.isEmpty()) {
                    "5 km दायरे में नज़दीकी डिवाइस खोजे जा रहे हैं..."
                } else {
                    "${discoveredMap.size} नज़दीकी डिवाइस मिले — ट्रांसफर के लिए टैप करें"
                },
            )
        }
    }

    fun release() {
        stopDiscovery()
        serverJob?.cancel()
        if (receiversRegistered) {
            runCatching { appContext.unregisterReceiver(wifiP2pReceiver) }
            runCatching { appContext.unregisterReceiver(bluetoothReceiver) }
            receiversRegistered = false
        }
        scope.cancel()
    }
}
