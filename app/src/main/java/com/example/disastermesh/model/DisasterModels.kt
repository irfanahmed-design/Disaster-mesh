package com.example.disastermesh.model

import androidx.compose.ui.graphics.Color
import com.example.disastermesh.ui.theme.MedicalBadgeBg
import com.example.disastermesh.ui.theme.MedicalBadgeBorder
import com.example.disastermesh.ui.theme.MedicalBadgeText
import com.example.disastermesh.ui.theme.MeshSkyBorder
import com.example.disastermesh.ui.theme.MeshSkyContainer
import com.example.disastermesh.ui.theme.MeshSkyInk
import com.example.disastermesh.ui.theme.RiskCriticalColor
import com.example.disastermesh.ui.theme.RiskHighColor
import com.example.disastermesh.ui.theme.RiskLowColor
import com.example.disastermesh.ui.theme.RiskMediumColor
import com.example.disastermesh.ui.theme.SafeBadgeBg
import com.example.disastermesh.ui.theme.SafeBadgeBorder
import com.example.disastermesh.ui.theme.SafeBadgeText
import com.example.disastermesh.ui.theme.SosBadgeBg
import com.example.disastermesh.ui.theme.SosBadgeBorder
import com.example.disastermesh.ui.theme.SosBadgeText
import com.example.disastermesh.ui.theme.SuppliesBadgeBg
import com.example.disastermesh.ui.theme.SuppliesBadgeBorder
import com.example.disastermesh.ui.theme.SuppliesBadgeText

/**
 * High-contrast color triple for triage pills and preset cards.
 */
data class TriagePalette(
    val container: Color,
    val content: Color,
    val border: Color
)

/**
 * Priority tiers for Disaster Mesh broadcasts.
 */
enum class TriageLevel(
    val label: String,
    val priority: Int,
    val palette: TriagePalette
) {
    CRITICAL_SOS(
        label = "CRITICAL SOS",
        priority = 3,
        palette = TriagePalette(SosBadgeBg, SosBadgeText, SosBadgeBorder)
    ),
    HIGH_MEDICAL(
        label = "HIGH MEDICAL",
        priority = 2,
        palette = TriagePalette(MedicalBadgeBg, MedicalBadgeText, MedicalBadgeBorder)
    ),
    SUPPLIES(
        label = "SUPPLIES",
        priority = 1,
        palette = TriagePalette(SuppliesBadgeBg, SuppliesBadgeText, SuppliesBadgeBorder)
    ),
    SAFE(
        label = "I AM SAFE",
        priority = 0,
        palette = TriagePalette(SafeBadgeBg, SafeBadgeText, SafeBadgeBorder)
    );

    companion object {
        fun fromPriority(priority: Int): TriageLevel =
            entries.firstOrNull { it.priority == priority } ?: SAFE
    }
}

/**
 * Preset check-in card definition shown on the SOS & Triage screen.
 */
data class QuickActionCheckIn(
    val id: String,
    val title: String,
    val subtitle: String,
    val defaultMessage: String,
    val triageLevel: TriageLevel,
    val accentPalette: TriagePalette = triageLevel.palette
)

/**
 * Standard Disaster Mesh triage presets.
 */
object DisasterCheckInPresets {
    val items: List<QuickActionCheckIn> = listOf(
        QuickActionCheckIn(
            id = "safe",
            title = "I AM SAFE",
            subtitle = "All clear at location",
            defaultMessage = "STATUS SAFE: Sheltering in place, no immediate medical assistance required.",
            triageLevel = TriageLevel.SAFE
        ),
        QuickActionCheckIn(
            id = "medical",
            title = "HIGH MEDICAL",
            subtitle = "Trauma / paramedic",
            defaultMessage = "MEDICAL ALERT: Severe trauma/illness. Need tourniquet, sterile bandages, and paramedic assistance.",
            triageLevel = TriageLevel.HIGH_MEDICAL
        ),
        QuickActionCheckIn(
            id = "supplies",
            title = "WATER & POWER",
            subtitle = "Potable water / rations",
            defaultMessage = "Need clean potable water, food rations, or power bank sharing",
            triageLevel = TriageLevel.SUPPLIES
        ),
        QuickActionCheckIn(
            id = "shelter",
            title = "SHELTER / ROOF",
            subtitle = "Low battery (<15%)",
            defaultMessage = "ASSISTANCE: Roof compromised / device battery critically low (<15%). Need dry tarp or shared power bank.",
            triageLevel = TriageLevel.SUPPLIES,
            accentPalette = TriagePalette(MeshSkyContainer, MeshSkyInk, MeshSkyBorder)
        )
    )

    const val CRITICAL_SOS_MESSAGE: String =
        "EMERGENCY: Trapped under debris/blocked exit. Structural damage. Need emergency extrication."
}

enum class MeshTab(val label: String) {
    SOS("SOS"),
    MAP("Map"),
    AI("AI Agent"),
    MESH("Mesh"),
    HUB("Hub")
}

enum class HubSection(val title: String) {
    OVERVIEW("Ecosystem Hub"),
    EMERGENCY_ID("Digital Emergency ID"),
    SENI("SENI Intelligence"),
    COMMAND_CENTER("Command Center"),
    RESCUE("Rescue Coordination"),
    FAMILY("Family Reunification"),
    SHELTERS("Smart Shelter Finder"),
    RESOURCES("Resource Sharing"),
    DISASTER_INTEL("Disaster Risk Monitor"),
    KNOWLEDGE("Offline Knowledge Base"),
    BLACK_BOX("Emergency Black Box"),
    HARDWARE("Hardware & IoT Sensors"),
    IMPLEMENTATION_STATUS("Implementation Status"),
    SETTINGS("Settings & Accessibility"),
    BLUEPRINT("Architecture & Roadmap")
}

enum class FeedFilter(val label: String) {
    ALL("All"),
    SOS_MED("SOS / Med"),
    CIRCLE("Circle"),
    MINE("Mine")
}

enum class UserRole(val label: String, val badge: String, val isCommandAuthorized: Boolean) {
    NORMAL_USER("Normal User", "CITIZEN", false),
    VOLUNTEER("Volunteer", "VOLUNTEER", false),
    RESCUE_TEAM("Rescue Team", "RESCUE", true),
    MEDICAL_TEAM("Medical Team", "MEDICAL", true),
    ADMIN("Administrator", "COMMAND", true)
}

enum class AiLanguage(val label: String, val code: String) {
    ENGLISH("English", "en"),
    TELUGU("తెలుగు", "te"),
    HINDI("हिन्दी", "hi")
}

enum class AiMode(val label: String) {
    OFFLINE("Offline AI"),
    HYBRID("Hybrid AI"),
    ONLINE("Online AI")
}

enum class AiAssistantRole(val label: String) {
    SURVIVAL_ASSISTANT("Survival Assistant"),
    NETWORK_ASSISTANT("Network Assistant"),
    RESCUE_BRAIN("AI Rescue Brain")
}

enum class DeliveryStatus(val label: String) {
    QUEUED("Queued"),
    SENT("Sent"),
    RELAYED("Relayed"),
    DELIVERED("Delivered"),
    ACKED("Acknowledged")
}

enum class FeatureStatus(val label: String) {
    FULLY_IMPLEMENTED("FULLY IMPLEMENTED"),
    PARTIALLY_IMPLEMENTED("PARTIALLY IMPLEMENTED"),
    DEMO_SIMULATION("DEMO SIMULATION"),
    FUTURE_INTEGRATION("FUTURE INTEGRATION")
}

enum class CallState(val label: String) {
    IDLE("Idle"),
    OUTGOING_RINGING("Calling..."),
    INCOMING_RINGING("Incoming Call"),
    CONNECTED("Connected"),
    RECONNECTING("Reconnecting..."),
    ENDED("Ended")
}

enum class SosCategory(val label: String, val triage: TriageLevel) {
    TRAPPED("Trapped / Collapse", TriageLevel.CRITICAL_SOS),
    MEDICAL("Medical Emergency", TriageLevel.HIGH_MEDICAL),
    FLOOD("Rising Floodwater", TriageLevel.CRITICAL_SOS),
    FIRE("Fire / Smoke", TriageLevel.CRITICAL_SOS),
    SUPPLIES("Water / Food / Power", TriageLevel.SUPPLIES)
}

enum class RiskLevel(val label: String, val color: Color) {
    LOW("LOW", RiskLowColor),
    MEDIUM("MEDIUM", RiskMediumColor),
    HIGH("HIGH", RiskHighColor),
    CRITICAL("CRITICAL", RiskCriticalColor)
}

enum class RescueStatus(val label: String) {
    PENDING("Pending"),
    ASSIGNED("Assigned"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved")
}

enum class MapMarkerType(val label: String) {
    SOS_ALERT("SOS Alert"),
    BLE_PEER("BLE Peer"),
    SHELTER("Shelter"),
    HOSPITAL("Hospital"),
    HAZARD("Hazard Zone"),
    BLOCKED_ROAD("Blocked Road"),
    RESCUE_TEAM("Rescue Team")
}

data class EmergencyProfile(
    val fullName: String = "Citizen Responder",
    val role: UserRole = UserRole.NORMAL_USER,
    val bloodGroup: String = "O+",
    val medicalNotes: String = "",
    val emergencyContactName: String = "",
    val emergencyContactPhone: String = "",
    val shareLocationWithCircle: Boolean = true,
    val shareMedicalOnSos: Boolean = false
)

data class AiCitation(
    val title: String,
    val section: String,
    val confidencePercent: Int
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val steps: List<String> = emptyList(),
    val citations: List<AiCitation> = emptyList(),
    val detectedTriage: TriageLevel? = null,
    val suggestedBroadcast: String? = null,
    val followUps: List<String> = emptyList(),
    val language: AiLanguage = AiLanguage.ENGLISH,
    val timestampMs: Long = System.currentTimeMillis()
)

data class MapMarker(
    val id: String,
    val title: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double,
    val type: MapMarkerType,
    val isLiveMeshData: Boolean = false,
    val isVerified: Boolean = false,
    val lastUpdatedText: String = "Sample data",
    val extraInfo: String = ""
)

data class RescueRequestItem(
    val id: String,
    val title: String,
    val area: String,
    val priority: TriageLevel,
    val status: RescueStatus,
    val assignedTeam: String?,
    val coordinates: String?,
    val isLiveFromMesh: Boolean = false,
    val updatedText: String
)

data class ShelterInfo(
    val id: String,
    val name: String,
    val area: String,
    val latitude: Double,
    val longitude: Double,
    val availableBeds: Int,
    val totalBeds: Int,
    val hasWater: Boolean,
    val hasFood: Boolean,
    val hasMedical: Boolean,
    val isAccessible: Boolean,
    val isVerified: Boolean,
    val lastUpdatedText: String,
    val checkedIn: Boolean = false
)

data class ResourceItem(
    val id: String,
    val name: String,
    val category: String,
    val quantity: String,
    val status: String,
    val isRequest: Boolean,
    val location: String
)

data class FamilyMember(
    val id: String,
    val name: String,
    val relation: String,
    val status: String,
    val lastSeenText: String,
    val lastCoords: String?
)

data class DisasterRiskZone(
    val id: String,
    val areaName: String,
    val hazardType: String,
    val riskLevel: RiskLevel,
    val sourceLabel: String,
    val summary: String,
    val updatedText: String
)

data class PacketView(
    val id: String,
    val triageLevel: TriageLevel,
    val senderFingerprint: String,
    val isMine: Boolean,
    val isEncrypted: Boolean,
    val encryptedPayload: String?,
    val plainText: String,
    val hop: Int,
    val hopsLeft: Int,
    val ageText: String,
    val byteLength: Int,
    val coordinates: String?,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isSignatureVerified: Boolean = true,
    val deliveryStatus: DeliveryStatus = DeliveryStatus.QUEUED,
    val ackCount: Int = 0
)

data class WifiDirectPeer(
    val deviceAddress: String,
    val deviceName: String,
    val statusText: String,
    val isConnected: Boolean = false,
    val isGroupOwner: Boolean = false,
    val supportsVoice: Boolean = true
)

data class ActiveCallInfo(
    val peerName: String = "",
    val peerAddress: String = "",
    val state: CallState = CallState.IDLE,
    val durationSeconds: Int = 0,
    val qualityLabel: String = "Standby",
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = true
)

data class WalkieTalkieState(
    val activeChannel: String = "CH-1 EMERGENCY",
    val isTransmitting: Boolean = false,
    val isReceiving: Boolean = false,
    val isGroupMode: Boolean = true,
    val targetPeerName: String? = null,
    val statusMessage: String = "Ready (Requires connected Wi-Fi Direct peer)"
)

data class VoiceMessageItem(
    val id: String,
    val senderFingerprint: String,
    val isMine: Boolean,
    val durationSec: Int,
    val filePath: String,
    val timestampMs: Long,
    val deliveryStatus: DeliveryStatus = DeliveryStatus.QUEUED,
    val isPlaying: Boolean = false
)

data class EmergencyGroup(
    val id: String,
    val name: String,
    val channelCode: String,
    val memberCount: Int,
    val isJoined: Boolean,
    val shareLocationConsent: Boolean = false,
    val lastAnnouncement: String = ""
)

data class BlackBoxEvent(
    val id: Long,
    val timestampMs: Long,
    val category: String,
    val summary: String,
    val details: String,
    val isEncrypted: Boolean = true,
    val synced: Boolean = false
)

data class PendingAiRequest(
    val id: String,
    val query: String,
    val language: AiLanguage,
    val createdAtMs: Long,
    val synced: Boolean = false
)

data class DeviceCapabilityReport(
    val totalRamMb: Long = 0,
    val availableStorageMb: Long = 0,
    val hasWifiDirect: Boolean = false,
    val hasWifiAware: Boolean = false,
    val hasBle: Boolean = false,
    val hasCodedPhy: Boolean = false,
    val hasMicrophone: Boolean = false,
    val isOnline: Boolean = false,
    val canRunLocalLlm: Boolean = false,
    val recommendation: String = ""
)

data class ImplementationStatusItem(
    val module: String,
    val feature: String,
    val status: FeatureStatus,
    val notes: String
)

data class FutureHardwareAdapterInfo(
    val id: String,
    val name: String,
    val category: String,
    val protocol: String,
    val status: FeatureStatus,
    val description: String
)

data class PeerView(
    val address: String,
    val fingerprint: String,
    val label: String,
    val rssiDbm: Int,
    val distanceMeters: Int,
    val seenText: String,
    val radarXFraction: Float,
    val radarYFraction: Float,
    val lastSeenMs: Long = System.currentTimeMillis()
)

data class RouterStats(
    val stored: Int = 0,
    val waitingToRelay: Int = 0,
    val duplicates: Int = 0,
    val rejected: Int = 0
)

data class ArchSection(
    val id: String,
    val title: String,
    val badge: String,
    val summary: String,
    val details: String
)

data class RuntimeState(
    val localFingerprint: String = "",
    val isBluetoothOn: Boolean = false,
    val hasBlePermissions: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val isBleSupported: Boolean = true,
    val isAdvertising: Boolean = false,
    val isScanning: Boolean = false,
    val isCodedPhySupported: Boolean = false,
    val isGpsEnabled: Boolean = false,
    val isGpsFixed: Boolean = false,
    val gpsCoords: String? = null,
    val gpsLat: Double? = null,
    val gpsLon: Double? = null,
    val gpsAccuracyMeters: Float? = null,
    val gpsProvider: String? = null,
    val sosActive: Boolean = false,
    val ecoMode: Boolean = true,
    val foregroundServiceEnabled: Boolean = false,
    val highContrastMode: Boolean = false,
    val largeAccessibilityUi: Boolean = false,
    val batteryPercent: Int = 100,
    val circlePhrase: String = "",
    val selectedTab: MeshTab = MeshTab.SOS,
    val activeHubSection: HubSection = HubSection.OVERVIEW,
    val feedFilter: FeedFilter = FeedFilter.ALL,
    val aiLanguage: AiLanguage = AiLanguage.ENGLISH,
    val aiMessages: List<AiChatMessage> = emptyList(),
    val emergencyProfile: EmergencyProfile = EmergencyProfile(),
    val packets: List<PacketView> = emptyList(),
    val peers: List<PeerView> = emptyList(),
    val customMarkers: List<MapMarker> = emptyList(),
    val shelters: List<ShelterInfo> = emptyList(),
    val resources: List<ResourceItem> = emptyList(),
    val rescueRequests: List<RescueRequestItem> = emptyList(),
    val familyMembers: List<FamilyMember> = emptyList(),
    val riskZones: List<DisasterRiskZone> = emptyList(),
    val stats: RouterStats = RouterStats(),
    // Next-Gen Ecosystem State
    val aiMode: AiMode = AiMode.HYBRID,
    val aiRole: AiAssistantRole = AiAssistantRole.SURVIVAL_ASSISTANT,
    val isOnline: Boolean = false,
    val pendingAiRequests: List<PendingAiRequest> = emptyList(),
    val deviceCapabilities: DeviceCapabilityReport = DeviceCapabilityReport(),
    val lowBatteryEmergencyMode: Boolean = false,
    val autoLowBatteryTriggered: Boolean = false,
    val wifiDirectEnabled: Boolean = false,
    val wifiDirectDiscovering: Boolean = false,
    val wifiDirectConnectedPeer: String? = null,
    val wifiDirectPeers: List<WifiDirectPeer> = emptyList(),
    val activeCall: ActiveCallInfo = ActiveCallInfo(),
    val walkieTalkie: WalkieTalkieState = WalkieTalkieState(),
    val voiceMessages: List<VoiceMessageItem> = emptyList(),
    val emergencyGroups: List<EmergencyGroup> = emptyList(),
    val blackBoxEvents: List<BlackBoxEvent> = emptyList(),
    val futureHardwareAdapters: List<FutureHardwareAdapterInfo> = emptyList(),
    val implementationStatusList: List<ImplementationStatusItem> = emptyList()
) {
    val criticalIncomingCount: Int
        get() = packets.count {
            it.triageLevel == TriageLevel.CRITICAL_SOS || it.triageLevel == TriageLevel.HIGH_MEDICAL
        }
}
