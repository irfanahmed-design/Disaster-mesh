package com.example.disastermesh.ui

import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.disastermesh.ai.AiRescueBrain
import com.example.disastermesh.ble.GattMeshTransport
import com.example.disastermesh.data.CircleCrypto
import com.example.disastermesh.data.DeviceCapabilityChecker
import com.example.disastermesh.data.EmergencyBlackBox
import com.example.disastermesh.data.FutureHardwareRegistry
import com.example.disastermesh.data.IdentityStore
import com.example.disastermesh.data.ImplementationStatusCatalog
import com.example.disastermesh.data.LocationProvider
import com.example.disastermesh.data.SqlitePacketStore
import com.example.disastermesh.data.StoredMeshPacket
import com.example.disastermesh.model.ActiveCallInfo
import com.example.disastermesh.model.AiAssistantRole
import com.example.disastermesh.model.AiChatMessage
import com.example.disastermesh.model.AiLanguage
import com.example.disastermesh.model.AiMode
import com.example.disastermesh.model.CallState
import com.example.disastermesh.model.DeliveryStatus
import com.example.disastermesh.model.DisasterCheckInPresets
import com.example.disastermesh.model.DisasterRiskZone
import com.example.disastermesh.model.EmergencyGroup
import com.example.disastermesh.model.EmergencyProfile
import com.example.disastermesh.model.FamilyMember
import com.example.disastermesh.model.FeedFilter
import com.example.disastermesh.model.HubSection
import com.example.disastermesh.model.MapMarker
import com.example.disastermesh.model.MapMarkerType
import com.example.disastermesh.model.MeshTab
import com.example.disastermesh.model.PacketView
import com.example.disastermesh.model.RescueRequestItem
import com.example.disastermesh.model.RescueStatus
import com.example.disastermesh.model.ResourceItem
import com.example.disastermesh.model.RiskLevel
import com.example.disastermesh.model.RouterStats
import com.example.disastermesh.model.RuntimeState
import com.example.disastermesh.model.ShelterInfo
import com.example.disastermesh.model.TriageLevel
import com.example.disastermesh.model.VoiceMessageItem
import com.example.disastermesh.p2p.OfflineVoiceEngine
import com.example.disastermesh.p2p.P2pControlEvent
import com.example.disastermesh.p2p.WifiDirectTransport
import com.example.disastermesh.protocol.MeshWirePacket
import com.example.disastermesh.service.MeshForegroundService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Coordinates live BLE GATT mesh transport, SQLite packet persistence, GPS location updates,
 * offline AI assistant, and emergency ecosystem modules.
 */
class DisasterMeshViewModel(application: Application) : AndroidViewModel(application) {

    private val identityStore = IdentityStore(application)
    private val packetStore = SqlitePacketStore(application)
    private val blackBox = EmergencyBlackBox(application)
    private val locationProvider = LocationProvider(application)
    private val voiceEngine = OfflineVoiceEngine(application)
    private val transport = GattMeshTransport(
        context = application,
        localNodeId = identityStore.nodeIdBytes,
        packetStore = packetStore,
        onPacketStored = { reloadStoredPackets() }
    )
    private val wifiDirectTransport = WifiDirectTransport(
        context = application,
        localNodeLabel = identityStore.shortId,
        onEvent = ::handleP2pEvent
    )

    private val initialCaps = DeviceCapabilityChecker.evaluate(application)
    private val initialBattery = readBatteryPercent(application)
    private val initialState = RuntimeState(
        localFingerprint = identityStore.fingerprint,
        batteryPercent = initialBattery,
        lowBatteryEmergencyMode = initialBattery <= 15,
        autoLowBatteryTriggered = initialBattery <= 15,
        isOnline = initialCaps.isOnline,
        deviceCapabilities = initialCaps,
        shelters = sampleShelters(),
        customMarkers = sampleHospitalsAndHazards(),
        resources = sampleResources(),
        rescueRequests = sampleRescueRequests(),
        familyMembers = sampleFamilyMembers(),
        riskZones = sampleRiskZones(),
        emergencyGroups = sampleEmergencyGroups(),
        blackBoxEvents = blackBox.loadEvents(),
        pendingAiRequests = packetStore.loadPendingAiRequests(),
        futureHardwareAdapters = FutureHardwareRegistry.adapters,
        implementationStatusList = ImplementationStatusCatalog.items
    )

    private val _state = MutableStateFlow(
        initialState.copy(
            aiMessages = listOf(AiRescueBrain.buildWelcomeMessage(AiLanguage.ENGLISH, initialState))
        )
    )
    val state: StateFlow<RuntimeState> = _state.asStateFlow()

    private var sosRepeatJob: Job? = null
    private var callTimerJob: Job? = null
    private var anchoredDemoToRealGps = false

    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == BluetoothAdapter.ACTION_STATE_CHANGED) {
                refreshHardwareStatus()
            }
        }
    }

    init {
        runCatching {
            application.registerReceiver(
                bluetoothReceiver,
                IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
            )
        }
        wifiDirectTransport.start()

        viewModelScope.launch {
            combine(
                transport.status,
                transport.peers,
                locationProvider.latestFix,
                wifiDirectTransport.status,
                wifiDirectTransport.peers
            ) { bleStatus, peers, gpsFix, wifiStatus, wifiPeers ->
                listOf(bleStatus, peers, gpsFix, wifiStatus, wifiPeers)
            }.collect { tuple ->
                val bleStatus = tuple[0] as com.example.disastermesh.ble.BleTransportStatus
                @Suppress("UNCHECKED_CAST")
                val peers = tuple[1] as List<com.example.disastermesh.model.PeerView>
                val gpsFix = tuple[2] as com.example.disastermesh.data.GpsFix?
                val wifiStatus = tuple[3] as com.example.disastermesh.p2p.WifiDirectStatus
                @Suppress("UNCHECKED_CAST")
                val wifiPeers = tuple[4] as List<com.example.disastermesh.model.WifiDirectPeer>

                if (gpsFix != null && !anchoredDemoToRealGps) {
                    anchoredDemoToRealGps = true
                    _state.update { cur ->
                        cur.copy(
                            shelters = sampleShelters(gpsFix.latitude, gpsFix.longitude),
                            customMarkers = sampleHospitalsAndHazards(gpsFix.latitude, gpsFix.longitude)
                        )
                    }
                }
                val bat = readBatteryPercent(getApplication())
                val autoLow = bat <= 15
                val online = DeviceCapabilityChecker.isNetworkAvailable(getApplication())
                _state.update { cur ->
                    val lowBatMode = cur.lowBatteryEmergencyMode || autoLow
                    cur.copy(
                        isBleSupported = bleStatus.isBleSupported,
                        isBluetoothOn = bleStatus.isBluetoothOn,
                        hasBlePermissions = bleStatus.hasPermissions,
                        isAdvertising = bleStatus.isAdvertising,
                        isScanning = bleStatus.isScanning,
                        isCodedPhySupported = bleStatus.isCodedPhySupported,
                        hasLocationPermission = locationProvider.hasLocationPermission(),
                        isGpsEnabled = locationProvider.isGpsEnabled(),
                        isGpsFixed = gpsFix != null,
                        gpsCoords = gpsFix?.formattedCoords(),
                        gpsLat = gpsFix?.latitude,
                        gpsLon = gpsFix?.longitude,
                        gpsAccuracyMeters = gpsFix?.accuracyMeters,
                        gpsProvider = gpsFix?.provider,
                        batteryPercent = bat,
                        autoLowBatteryTriggered = autoLow,
                        lowBatteryEmergencyMode = lowBatMode,
                        isOnline = online,
                        wifiDirectEnabled = wifiStatus.isEnabled,
                        wifiDirectDiscovering = wifiStatus.isDiscovering,
                        wifiDirectConnectedPeer = wifiStatus.connectedPeerLabel,
                        wifiDirectPeers = wifiPeers,
                        peers = peers,
                        stats = cur.stats.copy(
                            duplicates = bleStatus.duplicatesCount,
                            rejected = bleStatus.rejectedCount
                        )
                    )
                }
            }
        }

        blackBox.recordEvent("SYSTEM", "Disaster Mesh Initialized", "Node ${identityStore.shortId} • RAM ${initialCaps.totalRamMb}MB")
        reloadStoredPackets()
        refreshHardwareStatus()
    }

    fun selectTab(tab: MeshTab) {
        _state.update { it.copy(selectedTab = tab) }
    }

    fun selectHubSection(section: HubSection) {
        _state.update { it.copy(activeHubSection = section) }
    }

    fun setFeedFilter(filter: FeedFilter) {
        _state.update { it.copy(feedFilter = filter) }
    }

    fun sendAiQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        val cur = _state.value
        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed,
            language = cur.aiLanguage
        )
        if (cur.aiMode == AiMode.HYBRID && !cur.isOnline) {
            packetStore.queuePendingAiRequest(UUID.randomUUID().toString(), trimmed, cur.aiLanguage)
        }
        val reply = AiRescueBrain.answer(trimmed, cur, cur.aiLanguage, cur.aiRole)
        _state.update {
            it.copy(
                aiMessages = it.aiMessages + userMsg + reply,
                pendingAiRequests = packetStore.loadPendingAiRequests()
            )
        }
    }

    fun toggleAiLanguage(language: AiLanguage) {
        _state.update { cur ->
            val welcome = AiRescueBrain.buildWelcomeMessage(language, cur, cur.aiRole)
            cur.copy(
                aiLanguage = language,
                aiMessages = cur.aiMessages + welcome
            )
        }
    }

    fun setAiMode(mode: AiMode) {
        _state.update { cur ->
            val next = cur.copy(aiMode = mode)
            val welcome = AiRescueBrain.buildWelcomeMessage(next.aiLanguage, next, next.aiRole)
            next.copy(aiMessages = next.aiMessages + welcome)
        }
    }

    fun setAiRole(role: AiAssistantRole) {
        _state.update { cur ->
            val next = cur.copy(aiRole = role)
            val welcome = AiRescueBrain.buildWelcomeMessage(next.aiLanguage, next, role)
            next.copy(aiMessages = next.aiMessages + welcome)
        }
    }

    fun syncPendingAiRequests(): Int {
        val cur = _state.value
        if (!cur.isOnline) return 0
        val pending = packetStore.loadPendingAiRequests().filter { !it.synced }
        pending.forEach { packetStore.markPendingAiSynced(it.id) }
        if (pending.isNotEmpty()) {
            blackBox.recordEvent("AI_SYNC", "Synced ${pending.size} Hybrid AI requests", "Online connectivity restored")
        }
        _state.update {
            it.copy(
                pendingAiRequests = packetStore.loadPendingAiRequests(),
                blackBoxEvents = blackBox.loadEvents()
            )
        }
        return pending.size
    }

    fun updateEmergencyProfile(profile: EmergencyProfile) {
        blackBox.recordEvent("SECURITY", "Profile / Role Updated", "Role: ${profile.role.label}, LocShare=${profile.shareLocationWithCircle}")
        _state.update {
            it.copy(
                emergencyProfile = profile,
                blackBoxEvents = blackBox.loadEvents()
            )
        }
    }

    fun toggleShelterCheckIn(shelterId: String) {
        _state.update { cur ->
            val updated = cur.shelters.map { s ->
                if (s.id == shelterId) {
                    val nextChecked = !s.checkedIn
                    val nextBeds = if (nextChecked) (s.availableBeds - 1).coerceAtLeast(0) else (s.availableBeds + 1).coerceAtMost(s.totalBeds)
                    s.copy(checkedIn = nextChecked, availableBeds = nextBeds, lastUpdatedText = "just now")
                } else s
            }
            cur.copy(shelters = updated)
        }
    }

    fun advanceRescueStatus(requestId: String) {
        _state.update { cur ->
            val updated = cur.rescueRequests.map { r ->
                if (r.id == requestId) {
                    val next = when (r.status) {
                        RescueStatus.PENDING -> RescueStatus.ASSIGNED
                        RescueStatus.ASSIGNED -> RescueStatus.IN_PROGRESS
                        RescueStatus.IN_PROGRESS -> RescueStatus.RESOLVED
                        RescueStatus.RESOLVED -> RescueStatus.RESOLVED
                    }
                    r.copy(
                        status = next,
                        assignedTeam = r.assignedTeam ?: "Rapid Response Alpha",
                        updatedText = "updated just now"
                    )
                } else r
            }
            cur.copy(rescueRequests = updated)
        }
    }

    fun addResourceRequest(name: String, quantity: String) {
        _state.update { cur ->
            val item = ResourceItem(
                id = UUID.randomUUID().toString(),
                name = name,
                category = "Community Request",
                quantity = quantity,
                status = "Requested",
                isRequest = true,
                location = cur.gpsCoords ?: "Local Sector"
            )
            cur.copy(resources = listOf(item) + cur.resources)
        }
    }

    fun familyCheckIn(status: String) {
        _state.update { cur ->
            val updated = cur.familyMembers.mapIndexed { idx, m ->
                if (idx == 0) {
                    m.copy(status = status, lastSeenText = "just now", lastCoords = cur.gpsCoords ?: m.lastCoords)
                } else m
            }
            cur.copy(familyMembers = updated)
        }
    }

    fun reportHazardAtGps() {
        val cur = _state.value
        val lat = cur.gpsLat ?: 16.5062
        val lon = cur.gpsLon ?: 80.6480
        val marker = MapMarker(
            id = "hazard_${System.currentTimeMillis()}",
            title = "Reported Road Hazard",
            subtitle = "Community report: Blocked / flooded road",
            latitude = lat,
            longitude = lon,
            type = MapMarkerType.BLOCKED_ROAD,
            isLiveMeshData = true,
            isVerified = false,
            lastUpdatedText = "Reported just now"
        )
        _state.update { it.copy(customMarkers = listOf(marker) + it.customMarkers) }
    }

    fun toggleHighContrast(enabled: Boolean) {
        _state.update { it.copy(highContrastMode = enabled) }
    }

    fun toggleLargeUi(enabled: Boolean) {
        _state.update { it.copy(largeAccessibilityUi = enabled) }
    }

    fun refreshHardwareStatus() {
        transport.refreshCapabilities()
        val bleStatus = transport.status.value
        val hasLocPerm = locationProvider.hasLocationPermission()

        _state.update {
            it.copy(
                hasLocationPermission = hasLocPerm,
                isGpsEnabled = locationProvider.isGpsEnabled(),
                batteryPercent = readBatteryPercent(getApplication())
            )
        }

        if (hasLocPerm) {
            locationProvider.startUpdates()
        }

        if (bleStatus.isBluetoothOn && bleStatus.hasPermissions) {
            val continuous = _state.value.sosActive || !_state.value.ecoMode
            transport.start(continuous)
        } else {
            transport.stop()
        }
    }

    fun requestImmediateGpsFix() {
        locationProvider.requestImmediateFix()
    }

    fun activateCriticalSos() {
        if (_state.value.sosActive) return
        _state.update { it.copy(sosActive = true, ecoMode = false) }
        locationProvider.requestImmediateFix()
        transport.updateDutyCycle(continuous = true)

        broadcastMessage(
            triage = TriageLevel.CRITICAL_SOS,
            message = DisasterCheckInPresets.CRITICAL_SOS_MESSAGE,
            encryptForCircle = false
        )

        sosRepeatJob?.cancel()
        sosRepeatJob = viewModelScope.launch {
            while (_state.value.sosActive) {
                delay(120_000L)
                if (_state.value.sosActive) {
                    locationProvider.requestImmediateFix()
                    broadcastMessage(
                        triage = TriageLevel.CRITICAL_SOS,
                        message = DisasterCheckInPresets.CRITICAL_SOS_MESSAGE,
                        encryptForCircle = false
                    )
                }
            }
        }
    }

    fun cancelCriticalSos() {
        sosRepeatJob?.cancel()
        sosRepeatJob = null
        _state.update { it.copy(sosActive = false) }
        transport.updateDutyCycle(continuous = !_state.value.ecoMode)
    }

    fun broadcastMessage(
        triage: TriageLevel,
        message: String,
        encryptForCircle: Boolean
    ) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return

        val cur = _state.value
        val useEncryption = encryptForCircle &&
            triage != TriageLevel.CRITICAL_SOS &&
            cur.circlePhrase.isNotBlank()

        val payloadBytes = if (useEncryption) {
            CircleCrypto.encrypt(trimmed, cur.circlePhrase).toByteArray(Charsets.UTF_8)
        } else {
            trimmed.toByteArray(Charsets.UTF_8)
        }

        val fix = locationProvider.latestFix.value
        val includeCoords = fix != null && !useEncryption

        val wirePacket = MeshWirePacket(
            triage = triage,
            isEncrypted = useEncryption,
            ttl = MeshWirePacket.defaultTtlFor(triage),
            hop = 0,
            messageId = MeshWirePacket.newMessageId(),
            timestampMs = System.currentTimeMillis(),
            senderId = identityStore.nodeIdBytes,
            latitude = if (includeCoords) fix?.latitude else null,
            longitude = if (includeCoords) fix?.longitude else null,
            payloadBytes = payloadBytes
        )

        packetStore.insert(wirePacket, wirePacket.toBytes(), isMine = true)
        blackBox.recordEvent(
            category = if (triage == TriageLevel.CRITICAL_SOS) "SOS" else "MESH_TX",
            summary = "${triage.label}: ${trimmed.take(64)}",
            details = "GPS: ${wirePacket.coordinatesText ?: "None"} • Encrypted=$useEncryption"
        )
        reloadStoredPackets()
        transport.triggerImmediateSyncSweep()
    }

    fun addDemoTestPacket() {
        val fix = locationProvider.latestFix.value
        val wirePacket = MeshWirePacket(
            triage = TriageLevel.CRITICAL_SOS,
            isEncrypted = false,
            ttl = 6,
            hop = 1,
            messageId = MeshWirePacket.newMessageId(),
            timestampMs = System.currentTimeMillis(),
            senderId = byteArrayOf(0xA4.toByte(), 0xC1.toByte(), 0x08, 0xE2.toByte(), 1, 2, 3, 4),
            latitude = fix?.latitude ?: 16.5082,
            longitude = fix?.longitude ?: 80.6510,
            payloadBytes = "SOS TEST: Sample relayed packet stored in local SQLite mesh queue.".toByteArray(Charsets.UTF_8)
        )
        packetStore.insert(wirePacket, wirePacket.toBytes(), isMine = false)
        reloadStoredPackets()
        _state.update { it.copy(selectedTab = MeshTab.MESH) }
    }

    fun setCirclePhrase(phrase: String) {
        _state.update { it.copy(circlePhrase = phrase.trim()) }
    }

    fun clearHistory() {
        packetStore.clearAll()
        reloadStoredPackets()
    }

    fun toggleDutyCycle() {
        val nextEco = !_state.value.ecoMode
        _state.update { it.copy(ecoMode = nextEco) }
        transport.updateDutyCycle(continuous = _state.value.sosActive || !nextEco)
    }

    fun setForegroundServiceEnabled(enabled: Boolean): String? {
        val ctx = getApplication<Application>()
        if (enabled) {
            val result = MeshForegroundService.start(ctx)
            if (result.isFailure) {
                return "Could not start background service: ${result.exceptionOrNull()?.localizedMessage}"
            }
        } else {
            MeshForegroundService.stop(ctx)
        }
        _state.update { it.copy(foregroundServiceEnabled = enabled) }
        return null
    }

    private fun reloadStoredPackets() {
        val stored = packetStore.loadAll()
        val now = System.currentTimeMillis()
        val views = stored.map { it.toPacketView(now) }
        val waitingRelay = stored.count { it.packet.ttl > 0 }

        _state.update { cur ->
            cur.copy(
                packets = views,
                blackBoxEvents = blackBox.loadEvents(),
                stats = RouterStats(
                    stored = views.size,
                    waitingToRelay = waitingRelay,
                    duplicates = cur.stats.duplicates,
                    rejected = cur.stats.rejected
                )
            )
        }
    }

    private fun StoredMeshPacket.toPacketView(nowMs: Long): PacketView {
        val payloadText = String(packet.payloadBytes, Charsets.UTF_8)
        val ageSec = ((nowMs - packet.timestampMs) / 1000L).coerceAtLeast(0L)
        val ageText = when {
            ageSec < 15 -> "just now"
            ageSec < 60 -> "${ageSec}s ago"
            ageSec < 3_600 -> "${ageSec / 60}m ago"
            ageSec < 86_400 -> "${ageSec / 3_600}h ago"
            else -> "${ageSec / 86_400}d ago"
        }

        return PacketView(
            id = packet.messageId.toString(),
            triageLevel = packet.triage,
            senderFingerprint = packet.senderFingerprint,
            isMine = isMine,
            isEncrypted = packet.isEncrypted,
            encryptedPayload = if (packet.isEncrypted) payloadText else null,
            plainText = if (packet.isEncrypted) {
                "Encrypted message for a private circle. This phone relays it but cannot read it."
            } else {
                payloadText
            },
            hop = packet.hop,
            hopsLeft = packet.ttl,
            ageText = ageText,
            byteLength = rawBytes.size,
            coordinates = packet.coordinatesText,
            latitude = packet.latitude,
            longitude = packet.longitude,
            deliveryStatus = deliveryStatus,
            ackCount = ackCount
        )
    }

    private fun readBatteryPercent(context: Context): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return 100
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return if (pct in 1..100) pct else 100
    }

    private fun sampleShelters(baseLat: Double = 16.5062, baseLon: Double = 80.6480) = listOf(
        ShelterInfo(
            id = "sh_1",
            name = "Central Civic Relief Shelter [Demo]",
            area = "Sector 4 • High Ground",
            latitude = baseLat + 0.0058,
            longitude = baseLon + 0.0045,
            availableBeds = 42,
            totalBeds = 120,
            hasWater = true,
            hasFood = true,
            hasMedical = true,
            isAccessible = true,
            isVerified = true,
            lastUpdatedText = "Sample • 12m ago"
        ),
        ShelterInfo(
            id = "sh_2",
            name = "Govt Polytechnic Cyclone Hall [Demo]",
            area = "East Ridge",
            latitude = baseLat - 0.0047,
            longitude = baseLon - 0.0060,
            availableBeds = 18,
            totalBeds = 80,
            hasWater = true,
            hasFood = true,
            hasMedical = false,
            isAccessible = true,
            isVerified = false,
            lastUpdatedText = "Sample • 3h ago (Stale)"
        )
    )

    private fun sampleHospitalsAndHazards(baseLat: Double = 16.5062, baseLon: Double = 80.6480) = listOf(
        MapMarker(
            id = "hosp_1",
            title = "District Emergency Trauma Hospital [Demo]",
            subtitle = "24x7 Trauma & ICU • Sample Pin",
            latitude = baseLat + 0.0028,
            longitude = baseLon - 0.0040,
            type = MapMarkerType.HOSPITAL,
            isVerified = true,
            lastUpdatedText = "Sample Data"
        ),
        MapMarker(
            id = "haz_1",
            title = "Low-Lying Underpass Flooding [Demo]",
            subtitle = "Waterlogged > 1.2m • Avoid route",
            latitude = baseLat - 0.0032,
            longitude = baseLon + 0.0035,
            type = MapMarkerType.HAZARD,
            isVerified = false,
            lastUpdatedText = "Sample Report"
        )
    )

    private fun sampleResources() = listOf(
        ResourceItem("res_1", "Potable Water Cans (20L) [Demo]", "Water", "35 cans", "Available", false, "Central Civic Shelter"),
        ResourceItem("res_2", "First-Aid & Trauma Kits [Demo]", "Medical", "12 kits", "Available", false, "District Trauma Center"),
        ResourceItem("res_3", "Solar Power Banks [Demo]", "Power", "6 units", "Requested", true, "East Ridge Hall")
    )

    // --- Module 12: Low-Battery Emergency Mode ---
    fun toggleLowBatteryMode(enabled: Boolean) {
        _state.update { cur ->
            val nextEco = if (enabled && !cur.sosActive) true else cur.ecoMode
            cur.copy(lowBatteryEmergencyMode = enabled, ecoMode = nextEco)
        }
        transport.updateDutyCycle(continuous = _state.value.sosActive || !_state.value.ecoMode)
        blackBox.recordEvent("POWER", "Low-Battery Mode ${if (enabled) "ENABLED" else "DISABLED"}", "Battery: ${_state.value.batteryPercent}%")
        refreshBlackBox()
    }

    // --- Module 11: Emergency Black Box ---
    fun refreshBlackBox() {
        _state.update { it.copy(blackBoxEvents = blackBox.loadEvents()) }
    }

    fun clearBlackBox() {
        blackBox.clearAll()
        refreshBlackBox()
    }

    // --- Module 1: Wi-Fi Direct, Voice Call, Walkie-Talkie, Voice Messages & Groups ---
    fun discoverWifiDirectPeers(onFeedback: (String) -> Unit) {
        wifiDirectTransport.discoverPeers { _, msg -> onFeedback(msg) }
    }

    fun connectWifiDirectPeer(address: String, onFeedback: (String) -> Unit) {
        wifiDirectTransport.connectToPeer(address) { _, msg -> onFeedback(msg) }
    }

    fun disconnectWifiDirect() {
        endVoiceCall()
        wifiDirectTransport.disconnect()
    }

    fun startVoiceCall(peerName: String, peerAddress: String): String {
        val remoteIp = wifiDirectTransport.remotePeerIp
        if (remoteIp == null || !_state.value.wifiDirectConnectedPeer.orEmpty().isNotEmpty()) {
            return "Cannot start offline call: connect to a Wi-Fi Direct peer first."
        }
        if (!voiceEngine.hasRecordPermission()) {
            return "Microphone permission is required for offline voice calling."
        }
        val sent = wifiDirectTransport.sendControl("CALL_INVITE", identityStore.shortId)
        if (!sent) return "Wi-Fi Direct control socket not ready."
        _state.update {
            it.copy(
                activeCall = ActiveCallInfo(
                    peerName = peerName,
                    peerAddress = peerAddress,
                    state = CallState.OUTGOING_RINGING,
                    qualityLabel = "Wi-Fi Direct P2P"
                )
            )
        }
        blackBox.recordEvent("VOICE_CALL", "Outgoing P2P call to $peerName", peerAddress)
        refreshBlackBox()
        return "Calling $peerName over Wi-Fi Direct..."
    }

    fun acceptIncomingCall() {
        val remoteIp = wifiDirectTransport.remotePeerIp ?: return
        wifiDirectTransport.sendControl("CALL_ACCEPT")
        voiceEngine.startLiveStream(remoteIp, transmitEnabled = true, receiveEnabled = true)
        startCallTimer()
        _state.update {
            it.copy(activeCall = it.activeCall.copy(state = CallState.CONNECTED, qualityLabel = "Wi-Fi Direct Live"))
        }
    }

    fun rejectIncomingCall() {
        wifiDirectTransport.sendControl("CALL_REJECT")
        _state.update { it.copy(activeCall = ActiveCallInfo(state = CallState.IDLE)) }
    }

    fun endVoiceCall() {
        callTimerJob?.cancel()
        callTimerJob = null
        voiceEngine.stopLiveStream()
        wifiDirectTransport.sendControl("CALL_END")
        _state.update { it.copy(activeCall = ActiveCallInfo(state = CallState.IDLE)) }
    }

    fun toggleCallMute() {
        val next = !_state.value.activeCall.isMuted
        voiceEngine.isMuted = next
        _state.update { it.copy(activeCall = it.activeCall.copy(isMuted = next)) }
    }

    fun selectWalkieChannel(channel: String) {
        _state.update { it.copy(walkieTalkie = it.walkieTalkie.copy(activeChannel = channel)) }
    }

    fun startWalkieTalkiePtt(): String {
        val remoteIp = wifiDirectTransport.remotePeerIp
            ?: return "Connect a Wi-Fi Direct peer first to transmit Walkie-Talkie audio."
        if (!voiceEngine.hasRecordPermission()) {
            return "Microphone permission required for Push-To-Talk."
        }
        val ch = _state.value.walkieTalkie.activeChannel
        wifiDirectTransport.sendControl("WALKIE_START", ch)
        voiceEngine.startLiveStream(remoteIp, transmitEnabled = true, receiveEnabled = false)
        _state.update {
            it.copy(
                walkieTalkie = it.walkieTalkie.copy(
                    isTransmitting = true,
                    statusMessage = "Transmitting on $ch..."
                )
            )
        }
        return "Transmitting on $ch"
    }

    fun stopWalkieTalkiePtt() {
        voiceEngine.stopLiveStream()
        wifiDirectTransport.sendControl("WALKIE_STOP")
        _state.update {
            it.copy(
                walkieTalkie = it.walkieTalkie.copy(
                    isTransmitting = false,
                    statusMessage = "Ready"
                )
            )
        }
    }

    fun startRecordingVoiceMessage(): Boolean = voiceEngine.startRecordingVoiceMessage()

    fun stopAndSaveVoiceMessage(): VoiceMessageItem? {
        val result = voiceEngine.stopRecordingVoiceMessage() ?: return null
        val (file, durSec) = result
        val item = VoiceMessageItem(
            id = UUID.randomUUID().toString(),
            senderFingerprint = identityStore.shortId,
            isMine = true,
            durationSec = durSec,
            filePath = file.absolutePath,
            timestampMs = System.currentTimeMillis(),
            deliveryStatus = DeliveryStatus.QUEUED
        )
        _state.update { it.copy(voiceMessages = listOf(item) + it.voiceMessages) }
        blackBox.recordEvent("VOICE_MSG", "Recorded ${durSec}s offline voice message", file.name)
        refreshBlackBox()
        return item
    }

    fun playVoiceMessage(id: String) {
        val msg = _state.value.voiceMessages.firstOrNull { it.id == id } ?: return
        _state.update { cur ->
            cur.copy(voiceMessages = cur.voiceMessages.map { it.copy(isPlaying = it.id == id) })
        }
        voiceEngine.playVoiceMessage(java.io.File(msg.filePath)) {
            _state.update { cur ->
                cur.copy(voiceMessages = cur.voiceMessages.map { it.copy(isPlaying = false) })
            }
        }
    }

    fun sendVoiceMessageOverWifiDirect(id: String): String {
        val msg = _state.value.voiceMessages.firstOrNull { it.id == id } ?: return "Voice message not found."
        val file = java.io.File(msg.filePath)
        if (!file.exists()) return "Audio file missing."
        if (wifiDirectTransport.remotePeerIp == null) {
            return "Saved in store-and-forward queue. Connect a Wi-Fi Direct peer to transmit audio."
        }
        val sent = wifiDirectTransport.sendControl("VOICE_FILE", msg.durationSec.toString(), file.readBytes())
        if (!sent) return "Failed to queue audio over Wi-Fi Direct."
        _state.update { cur ->
            cur.copy(
                voiceMessages = cur.voiceMessages.map {
                    if (it.id == id) it.copy(deliveryStatus = DeliveryStatus.SENT) else it
                }
            )
        }
        return "Voice message sent over Wi-Fi Direct."
    }

    fun createEmergencyGroup(name: String, channelCode: String) {
        if (name.isBlank()) return
        val group = EmergencyGroup(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            channelCode = channelCode.trim().ifBlank { "GRP-${(100..999).random()}" },
            memberCount = 1,
            isJoined = true,
            shareLocationConsent = false,
            lastAnnouncement = "Group created by ${identityStore.shortId}"
        )
        _state.update { it.copy(emergencyGroups = listOf(group) + it.emergencyGroups) }
    }

    fun toggleJoinEmergencyGroup(groupId: String) {
        _state.update { cur ->
            cur.copy(
                emergencyGroups = cur.emergencyGroups.map { g ->
                    if (g.id == groupId) {
                        val next = !g.isJoined
                        g.copy(isJoined = next, memberCount = if (next) g.memberCount + 1 else (g.memberCount - 1).coerceAtLeast(1))
                    } else g
                }
            )
        }
    }

    fun toggleGroupLocationConsent(groupId: String) {
        _state.update { cur ->
            cur.copy(
                emergencyGroups = cur.emergencyGroups.map { g ->
                    if (g.id == groupId) g.copy(shareLocationConsent = !g.shareLocationConsent) else g
                }
            )
        }
    }

    fun sendGroupAnnouncement(groupId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val group = _state.value.emergencyGroups.firstOrNull { it.id == groupId } ?: return
        broadcastMessage(
            triage = TriageLevel.SUPPLIES,
            message = "[${group.channelCode}] $trimmed",
            encryptForCircle = false
        )
        _state.update { cur ->
            cur.copy(
                emergencyGroups = cur.emergencyGroups.map { g ->
                    if (g.id == groupId) g.copy(lastAnnouncement = trimmed) else g
                }
            )
        }
    }

    private fun startCallTimer() {
        callTimerJob?.cancel()
        callTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _state.update { cur ->
                    if (cur.activeCall.state == CallState.CONNECTED) {
                        cur.copy(activeCall = cur.activeCall.copy(durationSeconds = cur.activeCall.durationSeconds + 1))
                    } else cur
                }
            }
        }
    }

    private fun handleP2pEvent(event: P2pControlEvent) {
        when (event) {
            is P2pControlEvent.IncomingCall -> {
                _state.update {
                    it.copy(
                        activeCall = ActiveCallInfo(
                            peerName = event.fromName,
                            peerAddress = event.fromAddress,
                            state = CallState.INCOMING_RINGING,
                            qualityLabel = "Wi-Fi Direct"
                        )
                    )
                }
                blackBox.recordEvent("VOICE_CALL", "Incoming call from ${event.fromName}", event.fromAddress)
                refreshBlackBox()
            }
            P2pControlEvent.CallAccepted -> {
                val remoteIp = wifiDirectTransport.remotePeerIp ?: return
                voiceEngine.startLiveStream(remoteIp, transmitEnabled = true, receiveEnabled = true)
                startCallTimer()
                _state.update {
                    it.copy(activeCall = it.activeCall.copy(state = CallState.CONNECTED, qualityLabel = "Wi-Fi Direct Live"))
                }
            }
            P2pControlEvent.CallRejected, P2pControlEvent.CallEnded -> {
                callTimerJob?.cancel()
                voiceEngine.stopLiveStream()
                _state.update { it.copy(activeCall = ActiveCallInfo(state = CallState.IDLE)) }
            }
            is P2pControlEvent.WalkieTransmitStarted -> {
                val remoteIp = wifiDirectTransport.remotePeerIp
                if (remoteIp != null) {
                    voiceEngine.startLiveStream(remoteIp, transmitEnabled = false, receiveEnabled = true)
                }
                _state.update {
                    it.copy(
                        walkieTalkie = it.walkieTalkie.copy(
                            isReceiving = true,
                            statusMessage = "Receiving on ${event.channel}"
                        )
                    )
                }
            }
            P2pControlEvent.WalkieTransmitStopped -> {
                voiceEngine.stopLiveStream()
                _state.update {
                    it.copy(walkieTalkie = it.walkieTalkie.copy(isReceiving = false, statusMessage = "Ready"))
                }
            }
            is P2pControlEvent.TextReceived -> {
                broadcastMessage(TriageLevel.SUPPLIES, "[Wi-Fi Direct ${event.sender}] ${event.text}", false)
            }
            is P2pControlEvent.VoiceFileReceived -> {
                val item = VoiceMessageItem(
                    id = UUID.randomUUID().toString(),
                    senderFingerprint = event.sender,
                    isMine = false,
                    durationSec = event.durationSec,
                    filePath = event.file.absolutePath,
                    timestampMs = System.currentTimeMillis(),
                    deliveryStatus = DeliveryStatus.DELIVERED
                )
                _state.update { it.copy(voiceMessages = listOf(item) + it.voiceMessages) }
                blackBox.recordEvent("VOICE_MSG", "Received ${event.durationSec}s voice message", event.file.name)
                refreshBlackBox()
            }
            is P2pControlEvent.ConnectionDropped -> {
                callTimerJob?.cancel()
                voiceEngine.stopLiveStream()
                _state.update { it.copy(activeCall = ActiveCallInfo(state = CallState.IDLE)) }
                blackBox.recordEvent("CONNECTION_DROP", "P2P Link Interrupted", event.reason)
                refreshBlackBox()
            }
        }
    }

    private fun sampleEmergencyGroups() = listOf(
        EmergencyGroup("grp_1", "Sector-4 Flood Response [Demo]", "CH-FLOOD4", 12, true, false, "High ground shelter open at Civic Hall."),
        EmergencyGroup("grp_2", "Neighborhood Medical Aid [Demo]", "CH-MED9", 7, false, false, "First-aid volunteers stationed near East Ridge.")
    )

    private fun sampleRescueRequests() = listOf(
        RescueRequestItem("req_1", "Flooded Ground Floor Evacuation [Demo]", "Riverfront Ward 3", TriageLevel.CRITICAL_SOS, RescueStatus.IN_PROGRESS, "NDRF Boat Unit 2", "16.5041, 80.6462", false, "Sample • 8m ago"),
        RescueRequestItem("req_2", "Diabetic Insulin & Trauma Aid [Demo]", "Old Town Block B", TriageLevel.HIGH_MEDICAL, RescueStatus.PENDING, null, "16.5095, 80.6531", false, "Sample • 19m ago")
    )

    private fun sampleFamilyMembers() = listOf(
        FamilyMember("fam_1", "You (${identityStore.shortId})", "Self", "SAFE", "Live", null),
        FamilyMember("fam_2", "Ananya Rao [Demo]", "Sister", "SAFE", "Sample • 14m ago", "16.5120, 80.6525"),
        FamilyMember("fam_3", "Ravi Kumar [Demo]", "Father", "CHECK-IN PENDING", "Sample • 2h ago", null)
    )

    private fun sampleRiskZones() = listOf(
        DisasterRiskZone("rz_1", "River Basin Lowlands [Demo]", "Flash Flood", RiskLevel.HIGH, "Model Estimate (Demo)", "Elevated upstream discharge; avoid underpasses.", "Sample • 20m ago"),
        DisasterRiskZone("rz_2", "Coastal Belt East [Demo]", "Cyclone Squall", RiskLevel.MEDIUM, "Advisory Demo", "Gusts 55-70 km/h; secure loose roofing.", "Sample • 45m ago"),
        DisasterRiskZone("rz_3", "Hillside Bypass [Demo]", "Landslide", RiskLevel.LOW, "Community Report", "No active debris reported in last 6h.", "Sample • 1h ago")
    )

    override fun onCleared() {
        super.onCleared()
        runCatching { getApplication<Application>().unregisterReceiver(bluetoothReceiver) }
        locationProvider.stopUpdates()
        transport.stop()
        wifiDirectTransport.stop()
        voiceEngine.release()
    }
}
