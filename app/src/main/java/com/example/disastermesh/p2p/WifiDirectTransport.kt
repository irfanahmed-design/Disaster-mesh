package com.example.disastermesh.p2p

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.NetworkInfo
import android.net.wifi.WpsInfo
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.disastermesh.model.WifiDirectPeer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

data class WifiDirectStatus(
    val isSupported: Boolean = false,
    val isEnabled: Boolean = false,
    val isDiscovering: Boolean = false,
    val isConnected: Boolean = false,
    val isGroupOwner: Boolean = false,
    val groupOwnerAddress: String? = null,
    val connectedPeerLabel: String? = null
)

sealed class P2pControlEvent {
    data class IncomingCall(val fromName: String, val fromAddress: String) : P2pControlEvent()
    data object CallAccepted : P2pControlEvent()
    data object CallRejected : P2pControlEvent()
    data object CallEnded : P2pControlEvent()
    data class WalkieTransmitStarted(val sender: String, val channel: String) : P2pControlEvent()
    data object WalkieTransmitStopped : P2pControlEvent()
    data class TextReceived(val sender: String, val text: String) : P2pControlEvent()
    data class VoiceFileReceived(val sender: String, val file: File, val durationSec: Int) : P2pControlEvent()
    data class ConnectionDropped(val reason: String) : P2pControlEvent()
}

/**
 * Real Android Wi-Fi Direct (WifiP2pManager) peer discovery + TCP control/file channel.
 * Never fabricates peers or connections; reports actual OS WifiP2pManager state.
 */
class WifiDirectTransport(
    private val context: Context,
    private val localNodeLabel: String,
    private val onEvent: (P2pControlEvent) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val manager = context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private var channel: WifiP2pManager.Channel? = null

    private val _status = MutableStateFlow(
        WifiDirectStatus(isSupported = context.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT) && manager != null)
    )
    val status: StateFlow<WifiDirectStatus> = _status.asStateFlow()

    private val _peers = MutableStateFlow<List<WifiDirectPeer>>(emptyList())
    val peers: StateFlow<List<WifiDirectPeer>> = _peers.asStateFlow()

    private var serverSocket: ServerSocket? = null
    private var activeClientSocket: Socket? = null
    private var controlJob: Job? = null
    private val registered = AtomicBoolean(false)

    @Volatile
    var remotePeerIp: InetAddress? = null
        private set

    private val receiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                    val state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
                    val enabled = state == WifiP2pManager.WIFI_P2P_STATE_ENABLED
                    _status.value = _status.value.copy(isEnabled = enabled)
                }
                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                    if (hasWifiDirectPermission()) {
                        manager?.requestPeers(channel) { peerList ->
                            val mapped = peerList.deviceList.map { dev ->
                                WifiDirectPeer(
                                    deviceAddress = dev.deviceAddress,
                                    deviceName = dev.deviceName.ifBlank { dev.deviceAddress },
                                    statusText = statusLabel(dev.status),
                                    isConnected = dev.status == WifiP2pDevice.CONNECTED
                                )
                            }
                            _peers.value = mapped
                        }
                    }
                }
                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                    @Suppress("DEPRECATION")
                    val netInfo = intent.getParcelableExtra<NetworkInfo>(WifiP2pManager.EXTRA_NETWORK_INFO)
                    if (netInfo?.isConnected == true) {
                        manager?.requestConnectionInfo(channel) { info ->
                            handleConnectionInfo(info)
                        }
                    } else {
                        val wasConnected = _status.value.isConnected
                        closeSockets()
                        _status.value = _status.value.copy(
                            isConnected = false,
                            isGroupOwner = false,
                            groupOwnerAddress = null,
                            connectedPeerLabel = null
                        )
                        if (wasConnected) {
                            onEvent(P2pControlEvent.ConnectionDropped("Wi-Fi Direct link disconnected"))
                        }
                    }
                }
            }
        }
    }

    fun start() {
        val mgr = manager ?: return
        if (!_status.value.isSupported) return
        if (channel == null) {
            channel = mgr.initialize(context.applicationContext, Looper.getMainLooper(), null)
        }
        if (registered.compareAndSet(false, true)) {
            val filter = IntentFilter().apply {
                addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
        }
    }

    fun hasWifiDirectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.NEARBY_WIFI_DEVICES) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun discoverPeers(onResult: (Boolean, String) -> Unit) {
        val mgr = manager
        val ch = channel
        if (mgr == null || ch == null || !_status.value.isSupported) {
            onResult(false, "Wi-Fi Direct hardware not supported on this device.")
            return
        }
        if (!hasWifiDirectPermission()) {
            onResult(false, "Nearby Wi-Fi / Location permission is required for Wi-Fi Direct discovery.")
            return
        }
        mgr.discoverPeers(ch, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                _status.value = _status.value.copy(isDiscovering = true)
                onResult(true, "Scanning for nearby Wi-Fi Direct devices...")
            }

            override fun onFailure(reason: Int) {
                _status.value = _status.value.copy(isDiscovering = false)
                val reasonText = when (reason) {
                    WifiP2pManager.P2P_UNSUPPORTED -> "P2P unsupported"
                    WifiP2pManager.BUSY -> "Wi-Fi Direct busy, retry shortly"
                    else -> "Wi-Fi off or unavailable (code $reason)"
                }
                onResult(false, "Wi-Fi Direct discovery failed: $reasonText")
            }
        })
    }

    @SuppressLint("MissingPermission")
    fun connectToPeer(deviceAddress: String, onResult: (Boolean, String) -> Unit) {
        val mgr = manager
        val ch = channel
        if (mgr == null || ch == null || !hasWifiDirectPermission()) {
            onResult(false, "Wi-Fi Direct unavailable or missing permission.")
            return
        }
        val config = WifiP2pConfig().apply {
            this.deviceAddress = deviceAddress
            wps.setup = WpsInfo.PBC
        }
        mgr.connect(ch, config, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                onResult(true, "Connection request sent to $deviceAddress")
            }

            override fun onFailure(reason: Int) {
                onResult(false, "Connection failed (code $reason)")
            }
        })
    }

    fun disconnect() {
        val ch = channel ?: return
        manager?.removeGroup(ch, null)
        closeSockets()
        _status.value = _status.value.copy(
            isConnected = false,
            isGroupOwner = false,
            groupOwnerAddress = null,
            connectedPeerLabel = null
        )
    }

    private fun handleConnectionInfo(info: WifiP2pInfo) {
        val ownerAddr = info.groupOwnerAddress ?: return
        _status.value = _status.value.copy(
            isConnected = info.groupFormed,
            isGroupOwner = info.isGroupOwner,
            groupOwnerAddress = ownerAddr.hostAddress,
            connectedPeerLabel = _peers.value.firstOrNull { it.isConnected }?.deviceName ?: ownerAddr.hostAddress
        )
        if (!info.groupFormed) return

        controlJob?.cancel()
        controlJob = scope.launch {
            if (info.isGroupOwner) {
                runServerLoop()
            } else {
                remotePeerIp = ownerAddr
                runClientLoop(ownerAddr)
            }
        }
    }

    private fun runServerLoop() {
        runCatching {
            serverSocket?.close()
            val ss = ServerSocket(CONTROL_PORT)
            serverSocket = ss
            val client = ss.accept()
            activeClientSocket = client
            remotePeerIp = client.inetAddress
            readControlLoop(client)
        }.onFailure {
            if (_status.value.isConnected) {
                onEvent(P2pControlEvent.ConnectionDropped("P2P server closed: ${it.message}"))
            }
        }
    }

    private fun runClientLoop(ownerAddr: InetAddress) {
        runCatching {
            val sock = Socket()
            sock.connect(InetSocketAddress(ownerAddr, CONTROL_PORT), 6000)
            activeClientSocket = sock
            readControlLoop(sock)
        }.onFailure {
            onEvent(P2pControlEvent.ConnectionDropped("P2P client connect failed: ${it.message}"))
        }
    }

    private fun readControlLoop(socket: Socket) {
        val input = DataInputStream(socket.getInputStream())
        while (!socket.isClosed) {
            val type = input.readUTF()
            val meta = input.readUTF()
            val byteLen = input.readInt()
            val payload = if (byteLen > 0) ByteArray(byteLen).also { input.readFully(it) } else ByteArray(0)
            when (type) {
                "CALL_INVITE" -> onEvent(P2pControlEvent.IncomingCall(meta, socket.inetAddress.hostAddress ?: ""))
                "CALL_ACCEPT" -> onEvent(P2pControlEvent.CallAccepted)
                "CALL_REJECT" -> onEvent(P2pControlEvent.CallRejected)
                "CALL_END" -> onEvent(P2pControlEvent.CallEnded)
                "WALKIE_START" -> onEvent(P2pControlEvent.WalkieTransmitStarted(localNodeLabel, meta))
                "WALKIE_STOP" -> onEvent(P2pControlEvent.WalkieTransmitStopped)
                "TEXT_MSG" -> onEvent(P2pControlEvent.TextReceived(meta, String(payload, Charsets.UTF_8)))
                "VOICE_FILE" -> {
                    val dir = File(context.filesDir, "voice_msgs").apply { mkdirs() }
                    val outFile = File(dir, "rx_${System.currentTimeMillis()}.pcm")
                    outFile.writeBytes(payload)
                    val durSec = meta.toIntOrNull() ?: 1
                    onEvent(P2pControlEvent.VoiceFileReceived("P2P Peer", outFile, durSec))
                }
            }
        }
    }

    fun sendControl(type: String, meta: String = "", payload: ByteArray = ByteArray(0)): Boolean {
        val sock = activeClientSocket ?: return false
        if (sock.isClosed) return false
        return runCatching {
            scope.launch {
                synchronized(sock) {
                    val out = DataOutputStream(sock.getOutputStream())
                    out.writeUTF(type)
                    out.writeUTF(meta)
                    out.writeInt(payload.size)
                    if (payload.isNotEmpty()) out.write(payload)
                    out.flush()
                }
            }
            true
        }.getOrDefault(false)
    }

    fun stop() {
        closeSockets()
        if (registered.compareAndSet(true, false)) {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    private fun closeSockets() {
        controlJob?.cancel()
        runCatching { activeClientSocket?.close() }
        runCatching { serverSocket?.close() }
        activeClientSocket = null
        serverSocket = null
        remotePeerIp = null
    }

    private fun statusLabel(code: Int): String = when (code) {
        WifiP2pDevice.CONNECTED -> "Connected"
        WifiP2pDevice.INVITED -> "Invited"
        WifiP2pDevice.FAILED -> "Failed"
        WifiP2pDevice.AVAILABLE -> "Available"
        WifiP2pDevice.UNAVAILABLE -> "Unavailable"
        else -> "Unknown"
    }

    companion object {
        const val CONTROL_PORT = 8988
        const val AUDIO_UDP_PORT = 8989
    }
}
