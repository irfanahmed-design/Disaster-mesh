package com.example.disastermesh.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.AdvertisingSet
import android.bluetooth.le.AdvertisingSetCallback
import android.bluetooth.le.AdvertisingSetParameters
import android.bluetooth.le.BluetoothLeAdvertiser
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import com.example.disastermesh.data.SqlitePacketStore
import com.example.disastermesh.model.PeerView
import com.example.disastermesh.protocol.MeshWirePacket
import com.example.disastermesh.protocol.PacketFragmenter
import com.example.disastermesh.protocol.PacketReassembler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

data class BleTransportStatus(
    val isBleSupported: Boolean = false,
    val isBluetoothOn: Boolean = false,
    val hasPermissions: Boolean = false,
    val isAdvertising: Boolean = false,
    val isScanning: Boolean = false,
    val isCodedPhySupported: Boolean = false,
    val duplicatesCount: Int = 0,
    val rejectedCount: Int = 0
)

/**
 * Dual-role BLE GATT mesh transport using high-power advertising, optional BLE 5 Coded PHY,
 * duty-cycled scanning, and chunked inventory-based store-and-forward sync.
 */
class GattMeshTransport(
    private val context: Context,
    private val localNodeId: ByteArray,
    private val packetStore: SqlitePacketStore,
    private val onPacketStored: () -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? get() = btManager?.adapter

    private val reassembler = PacketReassembler()
    private val peerMap = ConcurrentHashMap<String, PeerView>()
    private val lastSyncAttemptMs = ConcurrentHashMap<String, Long>()

    private val _peers = MutableStateFlow<List<PeerView>>(emptyList())
    val peers: StateFlow<List<PeerView>> = _peers.asStateFlow()

    private val _status = MutableStateFlow(BleTransportStatus())
    val status: StateFlow<BleTransportStatus> = _status.asStateFlow()

    private var gattServer: BluetoothGattServer? = null
    private var advertiser: BluetoothLeAdvertiser? = null
    private var scanner: BluetoothLeScanner? = null
    private var codedAdvCallback: AdvertisingSetCallback? = null
    private var scanLoopJob: Job? = null

    @Volatile
    private var running = false
    @Volatile
    private var continuousMode = false
    @Volatile
    private var syncing = false
    @Volatile
    private var activeAdvertiseCallback: AdvertiseCallback? = null

    private val legacyAdvertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
            updateStatus { it.copy(isAdvertising = true) }
        }

        override fun onStartFailure(errorCode: Int) {
            updateStatus { it.copy(isAdvertising = false) }
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            handleScanResult(result)
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            results.forEach(::handleScanResult)
        }

        override fun onScanFailed(errorCode: Int) {
            updateStatus { it.copy(isScanning = false) }
        }
    }

    private val serverCallback = object : BluetoothGattServerCallback() {
        @SuppressLint("MissingPermission")
        override fun onCharacteristicReadRequest(
            device: BluetoothDevice,
            requestId: Int,
            offset: Int,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (characteristic.uuid == INVENTORY_UUID) {
                val inv = packetStore.encodeInventoryBytes()
                val slice = if (offset < inv.size) inv.copyOfRange(offset, inv.size) else ByteArray(0)
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, slice)
            } else {
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, 0, null)
            }
        }

        @SuppressLint("MissingPermission")
        override fun onCharacteristicWriteRequest(
            device: BluetoothDevice,
            requestId: Int,
            characteristic: BluetoothGattCharacteristic,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray?
        ) {
            if (characteristic.uuid == INBOX_UUID && value != null) {
                val fullBytes = reassembler.onChunk(device.address, value)
                if (fullBytes != null) {
                    processIncomingPacket(fullBytes)
                }
                if (responseNeeded) {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, null)
                }
            } else if (responseNeeded) {
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, 0, null)
            }
        }
    }

    fun refreshCapabilities() {
        val bt = adapter
        val hasBle = context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        val codedPhy = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && (bt?.isLeCodedPhySupported == true)
        updateStatus {
            it.copy(
                isBleSupported = hasBle && bt != null,
                isBluetoothOn = bt?.isEnabled == true,
                hasPermissions = hasRequiredPermissions(),
                isCodedPhySupported = codedPhy
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun start(continuous: Boolean) {
        continuousMode = continuous
        refreshCapabilities()
        val bt = adapter ?: return
        if (!bt.isEnabled || !hasRequiredPermissions()) return

        if (!running) {
            running = true
            startGattServer()
            startAdvertising(continuous)
            startScanLoop()
        } else {
            restartAdvertisingAndScan(continuous)
        }
    }

    fun updateDutyCycle(continuous: Boolean) {
        if (continuousMode == continuous && running) return
        continuousMode = continuous
        if (running) {
            restartAdvertisingAndScan(continuous)
        }
    }

    fun triggerImmediateSyncSweep() {
        if (!running || !hasRequiredPermissions() || adapter?.isEnabled != true) return
        lastSyncAttemptMs.clear()
        val bt = adapter ?: return
        val newestPeer = _peers.value.firstOrNull() ?: return
        runCatching {
            val device = bt.getRemoteDevice(newestPeer.address)
            syncWithPeer(device)
        }
    }

    @SuppressLint("MissingPermission")
    fun stop() {
        running = false
        scanLoopJob?.cancel()
        scanLoopJob = null
        stopScanningInternal()
        stopAdvertisingInternal()
        runCatching { gattServer?.close() }
        gattServer = null
        updateStatus { it.copy(isAdvertising = false, isScanning = false) }
    }

    private fun restartAdvertisingAndScan(continuous: Boolean) {
        stopAdvertisingInternal()
        startAdvertising(continuous)
        scanLoopJob?.cancel()
        stopScanningInternal()
        startScanLoop()
    }

    @SuppressLint("MissingPermission")
    private fun startGattServer() {
        if (!hasRequiredPermissions()) return
        val mgr = btManager ?: return
        if (gattServer != null) return

        val server = mgr.openGattServer(context, serverCallback) ?: return
        val service = BluetoothGattService(SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)

        val inventoryChar = BluetoothGattCharacteristic(
            INVENTORY_UUID,
            BluetoothGattCharacteristic.PROPERTY_READ,
            BluetoothGattCharacteristic.PERMISSION_READ
        )
        val inboxChar = BluetoothGattCharacteristic(
            INBOX_UUID,
            BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE,
            BluetoothGattCharacteristic.PERMISSION_WRITE
        )

        service.addCharacteristic(inventoryChar)
        service.addCharacteristic(inboxChar)
        server.addService(service)
        gattServer = server
    }

    @SuppressLint("MissingPermission")
    private fun startAdvertising(highSpeed: Boolean) {
        if (!hasRequiredPermissions()) return
        val bt = adapter ?: return
        val adv = bt.bluetoothLeAdvertiser ?: return
        advertiser = adv

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(
                if (highSpeed) AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY
                else AdvertiseSettings.ADVERTISE_MODE_BALANCED
            )
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(true)
            .setTimeout(0)
            .build()

        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .setIncludeTxPowerLevel(true)
            .addServiceUuid(ParcelUuid(SERVICE_UUID))
            .build()

        val scanResp = AdvertiseData.Builder()
            .addServiceData(ParcelUuid(SERVICE_UUID), localNodeId.copyOf(4))
            .build()

        activeAdvertiseCallback = legacyAdvertiseCallback
        runCatching { adv.startAdvertising(settings, data, scanResp, legacyAdvertiseCallback) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bt.isLeCodedPhySupported) {
            val extParams = AdvertisingSetParameters.Builder()
                .setLegacyMode(false)
                .setConnectable(true)
                .setInterval(
                    if (highSpeed) AdvertisingSetParameters.INTERVAL_LOW
                    else AdvertisingSetParameters.INTERVAL_MEDIUM
                )
                .setTxPowerLevel(AdvertisingSetParameters.TX_POWER_HIGH)
                .setPrimaryPhy(BluetoothDevice.PHY_LE_CODED)
                .setSecondaryPhy(BluetoothDevice.PHY_LE_CODED)
                .build()
            val extData = AdvertiseData.Builder()
                .addServiceUuid(ParcelUuid(SERVICE_UUID))
                .addServiceData(ParcelUuid(SERVICE_UUID), localNodeId.copyOf(4))
                .build()
            val cb = object : AdvertisingSetCallback() {
                override fun onAdvertisingSetStarted(set: AdvertisingSet?, txPower: Int, status: Int) = Unit
            }
            codedAdvCallback = cb
            runCatching { adv.startAdvertisingSet(extParams, extData, null, null, null, cb) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopAdvertisingInternal() {
        val adv = advertiser ?: return
        activeAdvertiseCallback?.let { cb ->
            runCatching { adv.stopAdvertising(cb) }
        }
        activeAdvertiseCallback = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            codedAdvCallback?.let { cb ->
                runCatching { adv.stopAdvertisingSet(cb) }
            }
            codedAdvCallback = null
        }
    }

    private fun startScanLoop() {
        scanLoopJob?.cancel()
        scanLoopJob = scope.launch {
            while (running) {
                val bt = adapter
                if (bt == null || !bt.isEnabled || !hasRequiredPermissions()) {
                    updateStatus { it.copy(isScanning = false, isBluetoothOn = bt?.isEnabled == true) }
                    delay(5_000L)
                    continue
                }

                startScanningInternal()
                if (continuousMode) {
                    delay(12_000L)
                    pruneStalePeers()
                } else {
                    delay(10_000L)
                    stopScanningInternal()
                    pruneStalePeers()
                    delay(20_000L)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startScanningInternal() {
        if (!hasRequiredPermissions()) return
        val bt = adapter ?: return
        val sc = bt.bluetoothLeScanner ?: return
        scanner = sc

        val filter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(SERVICE_UUID))
            .build()

        val settingsBuilder = ScanSettings.Builder()
            .setScanMode(
                if (continuousMode) ScanSettings.SCAN_MODE_LOW_LATENCY
                else ScanSettings.SCAN_MODE_BALANCED
            )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bt.isLeCodedPhySupported) {
            settingsBuilder
                .setLegacy(false)
                .setPhy(ScanSettings.PHY_LE_ALL_SUPPORTED)
        }

        runCatching {
            sc.startScan(listOf(filter), settingsBuilder.build(), scanCallback)
            updateStatus { it.copy(isScanning = true) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopScanningInternal() {
        val sc = scanner ?: return
        if (hasRequiredPermissions()) {
            runCatching { sc.stopScan(scanCallback) }
        }
        updateStatus { it.copy(isScanning = false) }
    }

    @SuppressLint("MissingPermission")
    private fun handleScanResult(result: ScanResult) {
        val device = result.device ?: return
        val addr = device.address ?: return
        val rssi = result.rssi
        val now = System.currentTimeMillis()

        val svcData = result.scanRecord?.getServiceData(ParcelUuid(SERVICE_UUID))
        val fp = if (svcData != null && svcData.size >= 4) {
            svcData.take(4).joinToString("") { "%02X".format(it) }.chunked(4).joinToString("·")
        } else {
            addr.replace(":", "").takeLast(8).chunked(4).joinToString("·")
        }

        val distance = estimateDistanceMeters(rssi)
        val angle = (abs(addr.hashCode()) % 360) * Math.PI / 180.0
        val radiusFrac = (distance / 60f).coerceIn(0.14f, 0.42f)
        val rx = (0.5 + radiusFrac * cos(angle)).toFloat().coerceIn(0.12f, 0.88f)
        val ry = (0.5 + radiusFrac * sin(angle)).toFloat().coerceIn(0.12f, 0.88f)

        val devName = runCatching { device.name }.getOrNull()
        val label = if (!devName.isNullOrBlank()) devName else "Mesh Node $fp"

        peerMap[addr] = PeerView(
            address = addr,
            fingerprint = fp,
            label = label,
            rssiDbm = rssi,
            distanceMeters = distance,
            seenText = "just now",
            radarXFraction = rx,
            radarYFraction = ry,
            lastSeenMs = now
        )
        publishPeers()

        val lastSync = lastSyncAttemptMs[addr] ?: 0L
        val cooldownMs = if (continuousMode) 8_000L else 18_000L
        if (!syncing && now - lastSync >= cooldownMs) {
            lastSyncAttemptMs[addr] = now
            syncWithPeer(device)
        }
    }

    private fun pruneStalePeers() {
        val now = System.currentTimeMillis()
        peerMap.entries.removeAll { now - it.value.lastSeenMs > 90_000L }
        peerMap.replaceAll { _, peer ->
            val ageSec = ((now - peer.lastSeenMs) / 1000L).coerceAtLeast(0L)
            val seen = if (ageSec < 10) "just now" else if (ageSec < 60) "${ageSec}s ago" else "${ageSec / 60}m ago"
            peer.copy(seenText = seen)
        }
        publishPeers()
    }

    private fun publishPeers() {
        _peers.value = peerMap.values.sortedByDescending { it.rssiDbm }
    }

    @SuppressLint("MissingPermission")
    private fun syncWithPeer(device: BluetoothDevice) {
        if (!hasRequiredPermissions()) return
        syncing = true

        device.connectGatt(
            context,
            false,
            object : BluetoothGattCallback() {
                private var negotiatedMtu = 23
                private var inboxChar: BluetoothGattCharacteristic? = null
                private val pendingChunks = ArrayDeque<ByteArray>()

                override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                    if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                        gatt.requestMtu(247)
                    } else {
                        closeGatt(gatt)
                    }
                }

                override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
                    if (status == BluetoothGatt.GATT_SUCCESS) {
                        negotiatedMtu = mtu
                    }
                    gatt.discoverServices()
                }

                override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        closeGatt(gatt)
                        return
                    }
                    val service = gatt.getService(SERVICE_UUID)
                    val invChar = service?.getCharacteristic(INVENTORY_UUID)
                    inboxChar = service?.getCharacteristic(INBOX_UUID)
                    if (invChar == null || inboxChar == null) {
                        closeGatt(gatt)
                        return
                    }
                    gatt.readCharacteristic(invChar)
                }

                @Deprecated("Deprecated in API 33")
                override fun onCharacteristicRead(
                    gatt: BluetoothGatt,
                    characteristic: BluetoothGattCharacteristic,
                    status: Int
                ) {
                    @Suppress("DEPRECATION")
                    onInventoryRead(gatt, characteristic.value ?: ByteArray(0), status)
                }

                override fun onCharacteristicRead(
                    gatt: BluetoothGatt,
                    characteristic: BluetoothGattCharacteristic,
                    value: ByteArray,
                    status: Int
                ) {
                    onInventoryRead(gatt, value, status)
                }

                private fun onInventoryRead(gatt: BluetoothGatt, remoteInv: ByteArray, status: Int) {
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        closeGatt(gatt)
                        return
                    }
                    val missing = packetStore.packetsMissingFrom(remoteInv)
                    if (missing.isEmpty()) {
                        closeGatt(gatt)
                        return
                    }
                    missing.forEach { stored ->
                        PacketFragmenter.fragment(stored.rawBytes, negotiatedMtu)
                            .forEach { pendingChunks.addLast(it) }
                        packetStore.updateDeliveryStatus(
                            stored.packet.messageId,
                            com.example.disastermesh.model.DeliveryStatus.SENT
                        )
                    }
                    sendNextChunk(gatt)
                }

                override fun onCharacteristicWrite(
                    gatt: BluetoothGatt,
                    characteristic: BluetoothGattCharacteristic,
                    status: Int
                ) {
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        closeGatt(gatt)
                        return
                    }
                    sendNextChunk(gatt)
                }

                private fun sendNextChunk(gatt: BluetoothGatt) {
                    val next = pendingChunks.removeFirstOrNull()
                    val char = inboxChar
                    if (next == null || char == null) {
                        closeGatt(gatt)
                        return
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        gatt.writeCharacteristic(
                            char,
                            next,
                            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        char.value = next
                        @Suppress("DEPRECATION")
                        char.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                        @Suppress("DEPRECATION")
                        gatt.writeCharacteristic(char)
                    }
                }

                private fun closeGatt(gatt: BluetoothGatt) {
                    runCatching { gatt.disconnect() }
                    runCatching { gatt.close() }
                    syncing = false
                }
            },
            BluetoothDevice.TRANSPORT_LE
        )
    }

    private fun processIncomingPacket(rawBytes: ByteArray) {
        val decoded = MeshWirePacket.decodeOrNull(rawBytes)
        if (decoded == null) {
            updateStatus { it.copy(rejectedCount = it.rejectedCount + 1) }
            return
        }
        if (decoded.senderId.contentEquals(localNodeId)) {
            return
        }
        if (packetStore.contains(decoded.messageId)) {
            updateStatus { it.copy(duplicatesCount = it.duplicatesCount + 1) }
            return
        }
        val ageMs = System.currentTimeMillis() - decoded.timestampMs
        if (ageMs < -86_400_000L || ageMs > MeshWirePacket.relayHorizonMs(decoded.triage)) {
            updateStatus { it.copy(rejectedCount = it.rejectedCount + 1) }
            return
        }

        val relayed = decoded.relayedCopy() ?: decoded.copy(ttl = 0, hop = decoded.hop + 1)
        val inserted = packetStore.insert(relayed, relayed.toBytes(), isMine = false)
        if (inserted) {
            if (!decoded.isAckPacket) {
                val ack = MeshWirePacket.createAck(decoded.messageId, localNodeId)
                packetStore.insert(ack, ack.toBytes(), isMine = true)
            }
            onPacketStored()
        }
    }

    private fun estimateDistanceMeters(rssi: Int): Int {
        val txPowerAtOneMeter = -59.0
        val pathLossExponent = 2.2
        val meters = 10.0.pow((txPowerAtOneMeter - rssi) / (10.0 * pathLossExponent))
        return meters.roundToInt().coerceIn(1, 150)
    }

    private fun hasRequiredPermissions(): Boolean {
        val required = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        return required.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun updateStatus(transform: (BleTransportStatus) -> BleTransportStatus) {
        _status.value = transform(_status.value)
    }

    companion object {
        val SERVICE_UUID: UUID = UUID.fromString("6d1e0001-d15a-4a77-9c0e-5d15a57e4d01")
        val INVENTORY_UUID: UUID = UUID.fromString("6d1e0002-d15a-4a77-9c0e-5d15a57e4d01")
        val INBOX_UUID: UUID = UUID.fromString("6d1e0003-d15a-4a77-9c0e-5d15a57e4d01")
    }
}
