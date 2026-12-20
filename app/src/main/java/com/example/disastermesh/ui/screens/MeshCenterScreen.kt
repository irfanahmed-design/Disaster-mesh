package com.example.disastermesh.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.disastermesh.model.FeedFilter
import com.example.disastermesh.model.RuntimeState
import com.example.disastermesh.model.TriageLevel
import com.example.disastermesh.ui.components.StatusPill
import com.example.disastermesh.ui.theme.CyberGlassBorder
import com.example.disastermesh.ui.theme.CyberNavyElevated
import com.example.disastermesh.ui.theme.CyberNavySurface
import com.example.disastermesh.ui.theme.MedicalOrange
import com.example.disastermesh.ui.theme.MeshSkyContainer
import com.example.disastermesh.ui.theme.MeshSkyInk
import com.example.disastermesh.ui.theme.NeonCyan
import com.example.disastermesh.ui.theme.SafeBadgeBg
import com.example.disastermesh.ui.theme.SafeBadgeBorder
import com.example.disastermesh.ui.theme.SafeBadgeText
import com.example.disastermesh.ui.theme.SafeEmerald
import com.example.disastermesh.ui.theme.SosCrimson
import com.example.disastermesh.ui.theme.SunlightInk
import com.example.disastermesh.ui.theme.SunlightMuted
import com.example.disastermesh.ui.theme.SuppliesAmber

@Composable
fun MeshCenterScreen(
    state: RuntimeState,
    onSelectFilter: (FeedFilter) -> Unit,
    onClearHistory: () -> Unit,
    onToggleDutyCycle: () -> Unit,
    onToggleForegroundService: (Boolean) -> Unit,
    onRequestBlePermissions: () -> Unit,
    onSimulateIncomingSos: () -> Unit,
    onOpenMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 = Feed, 1 = Nearby, 2 = SENI

    Column(modifier = modifier.fillMaxSize()) {
        // Segmented Sub-Tab Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Mesh Feed", "Nearby (${state.peers.size})", "SENI AI").forEachIndexed { idx, label ->
                val selected = subTab == idx
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MeshSkyContainer else CyberNavySurface,
                    border = BorderStroke(1.dp, if (selected) NeonCyan else CyberGlassBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { subTab = idx }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) NeonCyan else SunlightMuted,
                        modifier = Modifier.padding(vertical = 10.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }

        when (subTab) {
            0 -> FeedScreen(
                state = state,
                onSelectFilter = onSelectFilter,
                onClearHistory = onClearHistory,
                modifier = Modifier.weight(1f)
            )
            1 -> NearbyScreen(
                state = state,
                onRequestPermissions = onRequestBlePermissions,
                onToggleDutyCycle = onToggleDutyCycle,
                onToggleForegroundService = onToggleForegroundService,
                onSimulateIncomingSos = onSimulateIncomingSos,
                modifier = Modifier.weight(1f)
            )
            2 -> SeniDashboardContent(
                state = state,
                onOpenMap = onOpenMap,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun SeniDashboardContent(
    state: RuntimeState,
    onOpenMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val criticalCount = state.packets.count { it.triageLevel == TriageLevel.CRITICAL_SOS }
    val medicalCount = state.packets.count { it.triageLevel == TriageLevel.HIGH_MEDICAL }
    val geoTaggedCount = state.packets.count { it.coordinates != null }
    val radioOk = state.isBluetoothOn && state.hasBlePermissions

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SENI • SMART NETWORK INTELLIGENCE",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeonCyan
                        )
                        StatusPill(
                            text = "LIVE METRICS",
                            containerColor = SafeBadgeBg,
                            contentColor = SafeBadgeText,
                            borderColor = SafeBadgeBorder
                        )
                    }
                    Text(
                        text = "Five-engine on-device intelligence coordinating priority routing, BLE connectivity, deduplication, geo-clustering, and resource matching.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SunlightMuted
                    )
                }
            }
        }

        item {
            SeniEngineCard(
                icon = Icons.Rounded.PriorityHigh,
                accent = SosCrimson,
                title = "1. Smart Priority Engine",
                metric = "$criticalCount Critical SOS • $medicalCount Medical",
                progress = ((criticalCount + medicalCount).coerceAtMost(10) / 10f).coerceAtLeast(0.15f),
                detail = "Ranks CRITICAL SOS (TTL=7, 72h horizon) and HIGH MEDICAL packets ahead of routine check-ins in SQLite and BLE GATT sync sweeps."
            )
        }

        item {
            SeniEngineCard(
                icon = Icons.Rounded.WifiTethering,
                accent = NeonCyan,
                title = "2. Connectivity Intelligence",
                metric = if (radioOk) "${state.peers.size} Active BLE Peers" else "Radio Standby / Off",
                progress = if (radioOk) (state.peers.size.coerceAtLeast(1).coerceAtMost(8) / 8f) else 0.1f,
                detail = "Coded PHY: ${if (state.isCodedPhySupported) "Supported" else "Standard 1M"} • Mode: ${if (state.ecoMode) "Eco Duty-Cycle" else "Continuous Scan"}."
            )
        }

        item {
            SeniEngineCard(
                icon = Icons.Rounded.Memory,
                accent = SuppliesAmber,
                title = "3. Message Intelligence",
                metric = "${state.stats.stored} Stored • ${state.stats.duplicates} Dupes Blocked",
                progress = (state.stats.waitingToRelay.coerceAtLeast(1).coerceAtMost(20) / 20f),
                detail = "SHA-256 integrity tags verified; ${state.stats.rejected} malformed packets rejected; ${state.stats.waitingToRelay} packets eligible for relay."
            )
        }

        item {
            SeniEngineCard(
                icon = Icons.Rounded.LocationOn,
                accent = SafeEmerald,
                title = "4. Location Intelligence",
                metric = "$geoTaggedCount Geo-Tagged Mesh Reports",
                progress = if (state.isGpsFixed) 0.9f else 0.35f,
                detail = "GPS Fix: ${state.gpsCoords ?: "Searching"} • Maps active SOS coordinates and nearby shelters.",
                onActionLabel = "Open Map",
                onAction = onOpenMap
            )
        }

        item {
            SeniEngineCard(
                icon = Icons.Rounded.BatteryChargingFull,
                accent = MedicalOrange,
                title = "5. Resource Intelligence",
                metric = "${state.shelters.sumOf { it.availableBeds }} Beds • ${state.resources.size} Resource Entries",
                progress = 0.72f,
                detail = "Matches verified shelter capacity, water/food supplies, and device battery (${state.batteryPercent}%) across local nodes."
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SeniEngineCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    metric: String,
    progress: Float,
    detail: String,
    onActionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CyberNavySurface,
        border = BorderStroke(1.dp, CyberGlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.16f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.padding(7.dp)
                        )
                    }
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SunlightInk
                        )
                        Text(
                            text = metric,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                    }
                }
                if (onActionLabel != null && onAction != null) {
                    StatusPill(
                        text = onActionLabel,
                        containerColor = MeshSkyContainer,
                        contentColor = MeshSkyInk,
                        borderColor = NeonCyan.copy(alpha = 0.5f),
                        modifier = Modifier.clickable(onClick = onAction)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = accent,
                trackColor = CyberNavyElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )

            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = SunlightMuted
            )
        }
    }
}
