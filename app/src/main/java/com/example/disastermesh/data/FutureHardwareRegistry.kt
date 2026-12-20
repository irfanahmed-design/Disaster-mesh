package com.example.disastermesh.data

import com.example.disastermesh.model.FeatureStatus
import com.example.disastermesh.model.FutureHardwareAdapterInfo
import com.example.disastermesh.model.ImplementationStatusItem

/**
 * Module 13: Extensible hardware integration contract for future sensors, drones, and satellite links.
 * All adapters are explicitly marked FUTURE INTEGRATION until physical hardware testing is completed.
 */
interface HardwareSensorAdapter {
    val info: FutureHardwareAdapterInfo
    fun isConnected(): Boolean = false
}

object FutureHardwareRegistry {

    val adapters: List<FutureHardwareAdapterInfo> = listOf(
        FutureHardwareAdapterInfo(
            id = "hw_smartwatch",
            name = "Wearable SOS & Heart-Rate Beacon",
            category = "Wearables",
            protocol = "BLE GATT Heart-Rate + SOS Trigger",
            status = FeatureStatus.FUTURE_INTEGRATION,
            description = "Schema ready for smartwatch fall-detection & pulse telemetry; requires paired WearOS/BLE watch."
        ),
        FutureHardwareAdapterInfo(
            id = "hw_water_level",
            name = "Ultrasonic Flood Water-Level Sensor",
            category = "IoT Hydro Sensors",
            protocol = "LoRaWAN / BLE Bridge",
            status = FeatureStatus.FUTURE_INTEGRATION,
            description = "Receives river/underpass water depth alerts via field gateway; requires physical IoT node."
        ),
        FutureHardwareAdapterInfo(
            id = "hw_rainfall",
            name = "Tipping-Bucket Rainfall Gauge",
            category = "Weather IoT",
            protocol = "MQTT / LoRa Mesh",
            status = FeatureStatus.FUTURE_INTEGRATION,
            description = "Ingests mm/hr precipitation spikes for flash-flood risk scoring; requires field sensor."
        ),
        FutureHardwareAdapterInfo(
            id = "hw_drone_thermal",
            name = "SAR Drone & Thermal Camera Relay",
            category = "Aerial Robotics",
            protocol = "MAVLink / Wi-Fi Direct Telemetry",
            status = FeatureStatus.FUTURE_INTEGRATION,
            description = "Extensible endpoint for aerial mesh relay & thermal survivor coordinates."
        ),
        FutureHardwareAdapterInfo(
            id = "hw_satellite",
            name = "Direct-to-Satellite SOS Bridge",
            category = "Satellite Comms",
            protocol = "NTN / Iridium / Android Satellite API",
            status = FeatureStatus.FUTURE_INTEGRATION,
            description = "Fallback gateway when zero terrestrial mesh peers exist; requires satellite-capable hardware."
        )
    )
}

/**
 * Module 17: Honest, auditable implementation status matrix for every module in Disaster Mesh.
 */
object ImplementationStatusCatalog {
    val items: List<ImplementationStatusItem> = listOf(
        ImplementationStatusItem("Module 1", "BLE GATT Store-and-Forward Mesh + ACK", FeatureStatus.FULLY_IMPLEMENTED, "Real BLE advertising, scanning, Coded PHY, SQLite queue & ACK packets."),
        ImplementationStatusItem("Module 1", "Wi-Fi Direct P2P Discovery & Socket Link", FeatureStatus.PARTIALLY_IMPLEMENTED, "Real WifiP2pManager discovery & TCP/UDP socket engine; requires 2 physical Android devices to verify live audio."),
        ImplementationStatusItem("Module 1", "Offline Voice Call / Walkie-Talkie / Voice Msg", FeatureStatus.PARTIALLY_IMPLEMENTED, "Real AudioRecord/AudioTrack PCM & file recorder wired to Wi-Fi Direct sockets; live P2P audio requires 2 devices."),
        ImplementationStatusItem("Module 1", "Wi-Fi Aware (NAN)", FeatureStatus.PARTIALLY_IMPLEMENTED, "Hardware capability detected via PackageManager; transport uses BLE + Wi-Fi Direct."),
        ImplementationStatusItem("Module 2–5", "AI Rescue Brain & Personal Survival Assistant", FeatureStatus.FULLY_IMPLEMENTED, "100% on-device multi-turn KB (EN/TE/HI), Network Assistant, Online/Offline/Hybrid mode & pending sync queue."),
        ImplementationStatusItem("Module 6", "One-Tap SOS, GPS, Triage & Priority", FeatureStatus.FULLY_IMPLEMENTED, "Real GPS LocationManager + 120s SOS repeat broadcast + AI category builder."),
        ImplementationStatusItem("Module 7–9", "Digital Twin, Shelters, Resources & Family", FeatureStatus.DEMO_SIMULATION, "Live mesh packets/peers are real; baseline shelters/hospitals/risk zones are labeled [Demo] samples."),
        ImplementationStatusItem("Module 10", "Offline OSM Map & Evacuation Routing", FeatureStatus.PARTIALLY_IMPLEMENTED, "Real OSM tile disk cache + GPS + hazard markers; route line is straight-line bearing (no turn-by-turn road graph)."),
        ImplementationStatusItem("Module 11", "Emergency Black Box (AES-256-GCM)", FeatureStatus.FULLY_IMPLEMENTED, "AndroidKeyStore AES-GCM encrypted SQLite event & audit log."),
        ImplementationStatusItem("Module 12", "Low-Battery Emergency Mode", FeatureStatus.FULLY_IMPLEMENTED, "Auto/manual trigger ≤15%: Eco BLE duty cycle, reduced animations & battery-efficient HUD."),
        ImplementationStatusItem("Module 13", "Wearables, IoT, Drones & Satellite", FeatureStatus.FUTURE_INTEGRATION, "Adapter interfaces & registry defined; no hardware claimed active without testing."),
        ImplementationStatusItem("Module 14", "Security, Role Controls & Circle Crypto", FeatureStatus.FULLY_IMPLEMENTED, "AES-GCM private circle encryption, SHA-256 packet integrity, role-based command gating & Black Box audit logs.")
    )
}
