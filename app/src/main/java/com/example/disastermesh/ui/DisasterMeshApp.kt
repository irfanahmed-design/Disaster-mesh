package com.example.disastermesh.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.disastermesh.model.HubSection
import com.example.disastermesh.model.MeshTab
import com.example.disastermesh.ui.components.StatusPill
import com.example.disastermesh.ui.screens.AiAssistantScreen
import com.example.disastermesh.ui.screens.EcosystemHubScreen
import com.example.disastermesh.ui.screens.EmergencyMapScreen
import com.example.disastermesh.ui.screens.MeshCenterScreen
import com.example.disastermesh.ui.screens.SosTriageScreen
import com.example.disastermesh.ui.theme.CyberGlassBorder
import com.example.disastermesh.ui.theme.CyberNavyBg
import com.example.disastermesh.ui.theme.CyberNavySurface
import com.example.disastermesh.ui.theme.MeshSkyBorder
import com.example.disastermesh.ui.theme.MeshSkyContainer
import com.example.disastermesh.ui.theme.MeshSkyInk
import com.example.disastermesh.ui.theme.NeonCyan
import com.example.disastermesh.ui.theme.SosBadgeBg
import com.example.disastermesh.ui.theme.SosBadgeBorder
import com.example.disastermesh.ui.theme.SosBadgeText
import com.example.disastermesh.ui.theme.SosCrimson
import com.example.disastermesh.ui.theme.SunlightInk
import com.example.disastermesh.ui.theme.SunlightMuted
import kotlinx.coroutines.launch

/**
 * Root scaffold hosting the futuristic Disaster Mesh top bar, 5-tab navigation, and active screen.
 */
@Composable
fun DisasterMeshApp(
    viewModel: DisasterMeshViewModel,
    onRequestBlePermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val showSnackbar: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = if (state.highContrastMode) MaterialTheme.colorScheme.background else CyberNavyBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(color = if (state.highContrastMode) MaterialTheme.colorScheme.surface else CyberNavySurface) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(38.dp),
                                shape = RoundedCornerShape(11.dp),
                                color = MeshSkyContainer,
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Sensors,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "DISASTER MESH",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (state.highContrastMode) MaterialTheme.colorScheme.onSurface else SunlightInk
                                    )
                                    if (state.sosActive) {
                                        StatusPill(
                                            text = "SOS LIVE",
                                            containerColor = SosCrimson,
                                            contentColor = Color.White,
                                            borderColor = SosCrimson
                                        )
                                    }
                                }
                                Text(
                                    text = "${if (state.isBluetoothOn) state.peers.size else 0} peers • ${state.emergencyProfile.role.badge} • ${state.batteryPercent}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (state.highContrastMode) MaterialTheme.colorScheme.onSurfaceVariant else SunlightMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val radioOk = state.isBluetoothOn && state.hasBlePermissions
                        StatusPill(
                            text = if (radioOk) "Radio Ready" else "BLE Off",
                            containerColor = if (radioOk) MeshSkyContainer else SosBadgeBg,
                            contentColor = if (radioOk) MeshSkyInk else SosBadgeText,
                            borderColor = if (radioOk) MeshSkyBorder else SosBadgeBorder
                        )
                    }
                    HorizontalDivider(color = CyberGlassBorder, thickness = 1.dp)
                }
            }
        },
        bottomBar = {
            Surface(color = if (state.highContrastMode) MaterialTheme.colorScheme.surface else CyberNavySurface) {
                Column {
                    HorizontalDivider(color = CyberGlassBorder, thickness = 1.dp)
                    NavigationBar(
                        containerColor = if (state.highContrastMode) MaterialTheme.colorScheme.surface else CyberNavySurface,
                        tonalElevation = 0.dp
                    ) {
                        MeshTab.entries.forEach { tab ->
                            val selected = state.selectedTab == tab
                            val icon = when (tab) {
                                MeshTab.SOS -> Icons.Rounded.Warning
                                MeshTab.MAP -> Icons.Rounded.Map
                                MeshTab.AI -> Icons.Rounded.AutoAwesome
                                MeshTab.MESH -> Icons.Rounded.Hub
                                MeshTab.HUB -> Icons.Rounded.GridView
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = MeshSkyContainer,
                                    unselectedIconColor = SunlightMuted,
                                    unselectedTextColor = SunlightMuted
                                ),
                                icon = {
                                    if (tab == MeshTab.MESH && state.criticalIncomingCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = SosCrimson) {
                                                    Text(
                                                        text = state.criticalIncomingCount.toString(),
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(imageVector = icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(imageVector = icon, contentDescription = tab.label)
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (state.selectedTab) {
            MeshTab.SOS -> SosTriageScreen(
                state = state,
                onRequestLocationPermission = onRequestBlePermissions,
                onRefreshGps = viewModel::requestImmediateGpsFix,
                onActivateSos = {
                    viewModel.activateCriticalSos()
                    showSnackbar("CRITICAL SOS activated. Broadcasting on BLE Mesh.")
                },
                onCancelSos = {
                    viewModel.cancelCriticalSos()
                    showSnackbar("SOS beacon deactivated.")
                },
                onBroadcastPreset = { preset ->
                    viewModel.broadcastMessage(preset.triageLevel, preset.defaultMessage, encryptForCircle = false)
                    showSnackbar("Queued ${preset.title} packet for BLE relay.")
                },
                onBroadcastCustom = { triage, msg, encrypt ->
                    viewModel.broadcastMessage(triage, msg, encrypt)
                    showSnackbar("Queued ${triage.label} packet for BLE relay.")
                },
                onSaveCirclePhrase = { phrase ->
                    viewModel.setCirclePhrase(phrase)
                    showSnackbar("Private Family Circle passphrase updated.")
                },
                modifier = contentModifier
            )

            MeshTab.MAP -> EmergencyMapScreen(
                state = state,
                onRefreshGps = viewModel::requestImmediateGpsFix,
                onReportHazardAtGps = viewModel::reportHazardAtGps,
                onShowMessage = showSnackbar,
                modifier = contentModifier
            )

            MeshTab.AI -> AiAssistantScreen(
                state = state,
                onSendQuery = viewModel::sendAiQuery,
                onToggleLanguage = viewModel::toggleAiLanguage,
                onBroadcastSuggestion = { triage, msg ->
                    viewModel.broadcastMessage(triage, msg, encryptForCircle = false)
                    showSnackbar("Broadcasted ${triage.label} alert via BLE Mesh.")
                },
                onShowMessage = showSnackbar,
                modifier = contentModifier
            )

            MeshTab.MESH -> MeshCenterScreen(
                state = state,
                onSelectFilter = viewModel::setFeedFilter,
                onClearHistory = viewModel::clearHistory,
                onToggleDutyCycle = viewModel::toggleDutyCycle,
                onToggleForegroundService = { enabled ->
                    val err = viewModel.setForegroundServiceEnabled(enabled)
                    if (err != null) {
                        showSnackbar(err)
                    } else {
                        showSnackbar(
                            if (enabled) "Background mesh relay service started."
                            else "Background mesh relay service stopped."
                        )
                    }
                },
                onRequestBlePermissions = onRequestBlePermissions,
                onSimulateIncomingSos = {
                    viewModel.addDemoTestPacket()
                    showSnackbar("Sample relayed SOS packet added to Mesh Feed.")
                },
                onOpenMap = { viewModel.selectTab(MeshTab.MAP) },
                modifier = contentModifier
            )

            MeshTab.HUB -> EcosystemHubScreen(
                state = state,
                onSelectSection = viewModel::selectHubSection,
                onUpdateProfile = viewModel::updateEmergencyProfile,
                onToggleShelterCheckIn = viewModel::toggleShelterCheckIn,
                onAdvanceRescueStatus = viewModel::advanceRescueStatus,
                onAddResourceRequest = viewModel::addResourceRequest,
                onFamilyCheckIn = { status ->
                    viewModel.familyCheckIn(status)
                    showSnackbar("Family check-in updated: $status")
                },
                onToggleHighContrast = viewModel::toggleHighContrast,
                onToggleLargeUi = viewModel::toggleLargeUi,
                onToggleDutyCycle = viewModel::toggleDutyCycle,
                onOpenMap = { viewModel.selectTab(MeshTab.MAP) },
                onOpenAi = { viewModel.selectTab(MeshTab.AI) },
                onShowMessage = showSnackbar,
                modifier = contentModifier
            )
        }
    }
}
