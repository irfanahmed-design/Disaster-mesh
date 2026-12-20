package com.example.disastermesh.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NightShelter
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.disastermesh.model.EmergencyProfile
import com.example.disastermesh.model.HubSection
import com.example.disastermesh.model.RescueStatus
import com.example.disastermesh.model.RuntimeState
import com.example.disastermesh.model.TriageLevel
import com.example.disastermesh.model.UserRole
import com.example.disastermesh.ui.components.StatusPill
import com.example.disastermesh.ui.theme.CyberGlassBorder
import com.example.disastermesh.ui.theme.CyberNavyElevated
import com.example.disastermesh.ui.theme.CyberNavySurface
import com.example.disastermesh.ui.theme.ElectricBlue
import com.example.disastermesh.ui.theme.MedicalOrange
import com.example.disastermesh.ui.theme.MeshSkyContainer
import com.example.disastermesh.ui.theme.MeshSkyInk
import com.example.disastermesh.ui.theme.NeonCyan
import com.example.disastermesh.ui.theme.SafeBadgeBg
import com.example.disastermesh.ui.theme.SafeBadgeBorder
import com.example.disastermesh.ui.theme.SafeBadgeText
import com.example.disastermesh.ui.theme.SafeEmerald
import com.example.disastermesh.ui.theme.SosBadgeBg
import com.example.disastermesh.ui.theme.SosBadgeBorder
import com.example.disastermesh.ui.theme.SosBadgeText
import com.example.disastermesh.ui.theme.SosCrimson
import com.example.disastermesh.ui.theme.SunlightInk
import com.example.disastermesh.ui.theme.SunlightMuted
import com.example.disastermesh.ui.theme.SuppliesAmber
import java.security.MessageDigest

@Composable
fun EcosystemHubScreen(
    state: RuntimeState,
    onSelectSection: (HubSection) -> Unit,
    onUpdateProfile: (EmergencyProfile) -> Unit,
    onToggleShelterCheckIn: (String) -> Unit,
    onAdvanceRescueStatus: (String) -> Unit,
    onAddResourceRequest: (String, String) -> Unit,
    onFamilyCheckIn: (String) -> Unit,
    onToggleHighContrast: (Boolean) -> Unit,
    onToggleLargeUi: (Boolean) -> Unit,
    onToggleDutyCycle: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenAi: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (state.activeHubSection != HubSection.OVERVIEW) {
            Surface(
                color = CyberNavySurface,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSelectSection(HubSection.OVERVIEW) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Hub",
                            tint = NeonCyan
                        )
                    }
                    Text(
                        text = state.activeHubSection.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = SunlightInk
                    )
                }
            }
        }

        vewhen (state.activeHubSection) {
            HubSection.OVERVIEW -> HubOverviewGrid(state, onSelectSection)
            HubSection.EMERGENCY_ID -> EmergencyIdView(state, onUpdateProfile, onShowMessage)
            HubSection.SENI -> SeniDashboardContent(state, onOpenMap)
            HubSection.COMMAND_CENTER -> CommandCenterView(state, onSelectSection)
            HubSection.RESCUE -> RescueCoordinationView(state, onAdvanceRescueStatus)
            HubSection.FAMILY -> FamilySafetyView(state, onFamilyCheckIn)
            HubSection.SHELTERS -> ShelterFinderView(state, onToggleShelterCheckIn, onOpenMap)
            HubSection.RESOURCES -> ResourceSharingView(state, onAddResourceRequest, onShowMessage)
            HubSection.DISASTER_INTEL -> DisasterIntelView(state)
            HubSection.KNOWLEDGE -> OfflineKnowledgeView(onOpenAi)
            HubSection.SETTINGS -> SettingsAccessibilityView(
                state = state,
                onToggleHighContrast = onToggleHighContrast,
                onToggleLargeUi = onToggleLargeUi,
                onToggleDutyCycle = onToggleDutyCycle
            )
            HubSection.BLUEPRINT -> ArchitectureGuideScreen(localFingerprint = state.localFingerprint)
        }
    }
}

private data class HubTile(
    val section: HubSection,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun HubOverviewGrid(
    state: RuntimeState,
    onSelectSection: (HubSection) -> Unit
) {
    val tiles = listOf(
        HubTile(HubSection.EMERGENCY_ID, "Digital ID & QR", "${state.emergencyProfile.role.badge} • ${state.emergencyProfile.bloodGroup}", Icons.Rounded.Badge, NeonCyan),
        HubTile(HubSection.COMMAND_CENTER, "Command Center", if (state.emergencyProfile.role.isCommandAuthorized) "Authorized Live View" else "Role-Protected", Icons.Rounded.AdminPanelSettings, SosCrimson),
        HubTile(HubSection.RESCUE, "Rescue Ops", "${state.rescueRequests.size} Active Requests", Icons.Rounded.HealthAndSafety, MedicalOrange),
        HubTile(HubSection.SHELTERS, "Shelter Finder", "${state.shelters.sumOf { it.availableBeds }} Beds (Demo)", Icons.Rounded.NightShelter, SafeEmerald),
        HubTile(HubSection.FAMILY, "Family Safety", "${state.familyMembers.size} Circle Members", Icons.Rounded.FamilyRestroom, ElectricBlue),
        HubTile(HubSection.RESOURCES, "Resource Share", "${state.resources.size} Supplies/Requests", Icons.Rounded.Inventory2, SuppliesAmber),
        HubTile(HubSection.DISASTER_INTEL, "Risk Monitor", "${state.riskZones.size} Monitored Zones", Icons.Rounded.WarningAmber, MedicalOrange),
        HubTile(HubSection.SENI, "SENI Intelligence", "5-Engine Mesh AI", Icons.Rounded.Hub, NeonCyan),
        HubTile(HubSection.KNOWLEDGE, "Knowledge Base", "Offline Survival Guides", Icons.Rounded.MenuBook, SafeEmerald),
        HubTile(HubSection.SETTINGS, "Settings & Mode", "Contrast, Battery, Role", Icons.Rounded.Settings, SunlightMuted),
        HubTile(HubSection.BLUEPRINT, "Architecture", "BLE GATT & Roadmap", Icons.Rounded.Architecture, ElectricBlue)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "DISASTER MESH ECOSYSTEM",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeonCyan
                    )
                    Text(
                        text = "WHEN NETWORKS FAIL, HUMAN CONNECTION MUST CONTINUE.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SunlightMuted
                    )
                }
            }
        }

        items(tiles.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { tile ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CyberNavySurface,
                        border = BorderStroke(1.dp, CyberGlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectSection(tile.section) }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = tile.icon,
                                contentDescription = null,
                                tint = tile.accent,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = tile.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SunlightInk
                            )
                            Text(
                                text = tile.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = SunlightMuted
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun EmergencyIdView(
    state: RuntimeState,
    onUpdateProfile: (EmergencyProfile) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var profile by remember(state.emergencyProfile) { mutableStateOf(state.emergencyProfile) }
    val qrPayload = "DMID|${state.localFingerprint}|${profile.fullName}|${profile.role.badge}|${profile.bloodGroup}|${profile.emergencyContactPhone}"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "DIGITAL EMERGENCY ID",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeonCyan
                    )
                    DeterministicQrCanvas(payload = qrPayload, modifier = Modifier.size(150.dp))
                    Text(
                        text = "Node Key: ${state.localFingerprint}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SunlightMuted
                    )
                    StatusPill(
                        text = "${profile.role.label} • Blood ${profile.bloodGroup}",
                        containerColor = MeshSkyContainer,
                        contentColor = MeshSkyInk,
                        borderColor = NeonCyan.copy(alpha = 0.4f)
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Role & Access Level", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SunlightInk)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UserRole.entries.take(3).forEach { role ->
                            RoleChip(role, profile.role == role, Modifier.weight(1f)) {
                                profile = profile.copy(role = role)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UserRole.entries.drop(3).forEach { role ->
                            RoleChip(role, profile.role == role, Modifier.weight(1f)) {
                                profile = profile.copy(role = role)
                            }
                        }
                    }

                    ProfileField("Full Name", profile.fullName) { profile = profile.copy(fullName = it) }
                    ProfileField("Blood Group (Optional)", profile.bloodGroup) { profile = profile.copy(bloodGroup = it) }
                    ProfileField("Emergency Contact Name", profile.emergencyContactName) { profile = profile.copy(emergencyContactName = it) }
                    ProfileField("Emergency Contact Phone", profile.emergencyContactPhone) { profile = profile.copy(emergencyContactPhone = it) }
                    ProfileField("Medical Conditions / Allergies", profile.medicalNotes) { profile = profile.copy(medicalNotes = it) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Share Location with Family Circle", style = MaterialTheme.typography.bodySmall, color = SunlightInk)
                        Switch(
                            checked = profile.shareLocationWithCircle,
                            onCheckedChange = { profile = profile.copy(shareLocationWithCircle = it) }
                        )
                    }

                    Button(
                        onClick = {
                            onUpdateProfile(profile)
                            onShowMessage("Digital Emergency ID saved locally.")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Emergency ID", color = Color(0xFF031522), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleChip(role: UserRole, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MeshSkyContainer else CyberNavyElevated,
        border = BorderStroke(1.dp, if (selected) NeonCyan else CyberGlassBorder),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = role.badge,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) NeonCyan else SunlightMuted,
            modifier = Modifier.padding(vertical = 8.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun ProfileField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NeonCyan,
            unfocusedBorderColor = CyberGlassBorder,
            focusedTextColor = SunlightInk,
            unfocusedTextColor = SunlightInk
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun DeterministicQrCanvas(payload: String, modifier: Modifier = Modifier) {
    val hash = remember(payload) {
        MessageDigest.getInstance("SHA-256").digest(payload.toByteArray())
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.padding(10.dp).fillMaxSize()) {
            val grid = 15
            val cell = size.width / grid
            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    val inTopLeft = r < 5 && c < 5
                    val inTopRight = r < 5 && c >= grid - 5
                    val inBotLeft = r >= grid - 5 && c < 5
                    val isFinder = inTopLeft || inTopRight || inBotLeft
                    val finderFilled = isFinder && (
                        (r % 4 == 0 || c % 4 == 0) ||
                            (r in listOf(2, grid - 3) && c in listOf(2, grid - 3))
                        )
                    val bitIdx = (r * grid + c) % (hash.size * 8)
                    val dataFilled = !isFinder && ((hash[bitIdx / 8].toInt() shr (bitIdx % 8)) and 1) == 1
                    if (finderFilled || dataFilled) {
                        drawRect(
                            color = Color(0xFF060B14),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandCenterView(
    state: RuntimeState,
    onSelectSection: (HubSection) -> Unit
) {
    if (!state.emergencyProfile.role.isCommandAuthorized) {
        Box(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, SosBadgeBorder)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, null, tint = SosCrimson, modifier = Modifier.size(40.dp))
                    Text("Role-Protected Command Center", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SunlightInk)
                    Text(
                        text = "Current role is ${state.emergencyProfile.role.label}. Switch to Rescue Team, Medical Team, or Administrator in Digital Emergency ID to unlock Command Center.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SunlightMuted
                    )
                    Button(
                        onClick = { onSelectSection(HubSection.EMERGENCY_ID) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                    ) {
                        Text("Open Digital Emergency ID", color = Color(0xFF031522), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("COMMAND ANALYTICS (LIVE + DEMO)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = NeonCyan)
                        StatusPill(state.emergencyProfile.role.badge, SafeBadgeBg, SafeBadgeText, SafeBadgeBorder)
                    }
                    Text(
                        text = "Live Mesh Packets: ${state.packets.size} • Critical/Medical: ${state.criticalIncomingCount} • BLE Peers: ${state.peers.size} • Pending Rescue (Demo): ${state.rescueRequests.count { it.status != RescueStatus.RESOLVED }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SunlightInk
                    )
                }
            }
        }

        items(state.rescueRequests) { req ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(req.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SunlightInk)
                        StatusPill(req.status.label, MeshSkyContainer, MeshSkyInk, NeonCyan.copy(alpha = 0.4f))
                    }
                    Text("${req.area} • ${req.assignedTeam ?: "Unassigned"} • ${req.updatedText}", style = MaterialTheme.typography.bodySmall, color = SunlightMuted)
                }
            }
        }
    }
}

@Composable
private fun RescueCoordinationView(
    state: RuntimeState,
    onAdvanceRescueStatus: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Workflow: NEW → VERIFICATION → ASSIGNED → IN PROGRESS → RESOLVED (Sample Demo Data + Live Mesh SOS)",
                style = MaterialTheme.typography.labelSmall,
                color = SunlightMuted
            )
        }
        items(state.rescueRequests) { req ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(req.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SunlightInk, modifier = Modifier.weight(1f))
                        StatusPill(req.priority.label, req.priority.palette.container, req.priority.palette.content, req.priority.palette.border)
                    }
                    Text("Area: ${req.area} • Team: ${req.assignedTeam ?: "Pending Assignment"}", style = MaterialTheme.typography.bodySmall, color = SunlightMuted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        StatusPill("Stage: ${req.status.label}", SafeBadgeBg, SafeBadgeText, SafeBadgeBorder)
                        if (req.status != RescueStatus.RESOLVED) {
                            Button(
                                onClick = { onAdvanceRescueStatus(req.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                            ) {
                                Text("Advance Stage", color = Color(0xFF031522), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FamilySafetyView(
    state: RuntimeState,
    onFamilyCheckIn: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onFamilyCheckIn("SAFE") },
                    colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald),
                    modifier = Modifier.weight(1f)
                ) { Text("Check-In SAFE", fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { onFamilyCheckIn("NEED HELP") },
                    colors = ButtonDefaults.buttonColors(containerColor = SosCrimson),
                    modifier = Modifier.weight(1f)
                ) { Text("Need Help", fontWeight = FontWeight.Bold) }
            }
        }
        items(state.familyMembers) { member ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${member.name} (${member.relation})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SunlightInk)
                        Text("${member.lastSeenText} • ${member.lastCoords ?: "Location private"}", style = MaterialTheme.typography.bodySmall, color = SunlightMuted)
                    }
                    val isSafe = member.status == "SAFE"
                    StatusPill(
                        text = member.status,
                        containerColor = if (isSafe) SafeBadgeBg else SosBadgeBg,
                        contentColor = if (isSafe) SafeBadgeText else SosBadgeText,
                        borderColor = if (isSafe) SafeBadgeBorder else SosBadgeBorder
                    )
                }
            }
        }
    }
}

@Composable
private fun ShelterFinderView(
    state: RuntimeState,
    onToggleShelterCheckIn: (String) -> Unit,
    onOpenMap: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Sample Demo Shelters • Check timestamps", style = MaterialTheme.typography.labelSmall, color = SunlightMuted)
                StatusPill("View on Map", MeshSkyContainer, MeshSkyInk, NeonCyan.copy(alpha = 0.4f), modifier = Modifier.clickable(onClick = onOpenMap))
            }
        }
        items(state.shelters) { s ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SunlightInk, modifier = Modifier.weight(1f))
                        StatusPill(
                            text = if (s.isVerified) "Verified" else "Old/Unverified",
                            containerColor = if (s.isVerified) SafeBadgeBg else SosBadgeBg,
                            contentColor = if (s.isVerified) SafeBadgeText else SosBadgeText,
                            borderColor = if (s.isVerified) SafeBadgeBorder else SosBadgeBorder
                        )
                    }
                    Text("${s.area} • ${s.availableBeds}/${s.totalBeds} beds • Updated ${s.lastUpdatedText}", style = MaterialTheme.typography.bodySmall, color = SunlightMuted)
                    Text(
                        text = listOfNotNull(
                            if (s.hasWater) "Drinking Water" else null,
                            if (s.hasFood) "Food" else null,
                            if (s.hasMedical) "Medical Aid" else null,
                            if (s.isAccessible) "Wheelchair Accessible" else null
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                    Button(
                        onClick = { onToggleShelterCheckIn(s.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = if (s.checkedIn) SafeEmerald else CyberNavyElevated),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (s.checkedIn) "Checked In (Tap to Check Out)" else "QR Check-In to Shelter", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResourceSharingView(
    state: RuntimeState,
    onAddResourceRequest: (String, String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var itemName by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Request Essential Supplies", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SunlightInk)
                    ProfileField("Supply (e.g., Clean Water, Insulin, Tarp)", itemName) { itemName = it }
                    ProfileField("Quantity", qty) { qty = it }
                    Button(
                        onClick = {
                            if (itemName.isNotBlank()) {
                                onAddResourceRequest(itemName.trim(), qty.ifBlank { "1 unit" })
                                itemName = ""
                                qty = ""
                                onShowMessage("Resource request added and queued.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Submit Resource Request", color = Color(0xFF031522), fontWeight = FontWeight.Bold) }
                }
            }
        }
        items(state.resources) { res ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(res.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SunlightInk)
                        Text("${res.quantity} • ${res.location}", style = MaterialTheme.typography.bodySmall, color = SunlightMuted)
                    }
                    StatusPill(
                        text = res.status,
                        containerColor = if (res.isRequest) SosBadgeBg else SafeBadgeBg,
                        contentColor = if (res.isRequest) SosBadgeText else SafeBadgeText,
                        borderColor = if (res.isRequest) SosBadgeBorder else SafeBadgeBorder
                    )
                }
            }
        }
    }
}

@Composable
private fun DisasterIntelView(state: RuntimeState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Sample Risk Intelligence • Official alerts, model estimates, and community reports are strictly distinguished.",
                style = MaterialTheme.typography.labelSmall,
                color = SunlightMuted
            )
        }
        items(state.riskZones) { zone ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, zone.riskLevel.color.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${zone.areaName} • ${zone.hazardType}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SunlightInk, modifier = Modifier.weight(1f))
                        StatusPill(zone.riskLevel.label, zone.riskLevel.color.copy(alpha = 0.2f), zone.riskLevel.color, zone.riskLevel.color)
                    }
                    Text(zone.summary, style = MaterialTheme.typography.bodySmall, color = SunlightInk)
                    Text("${zone.sourceLabel} • ${zone.updatedText}", style = MaterialTheme.typography.labelSmall, color = SunlightMuted)
                }
            }
        }
    }
}

@Composable
private fun OfflineKnowledgeView(onOpenAi: () -> Unit) {
    val guides = listOf(
        "Flood & Flash Flood Survival" to "Move to high ground, avoid moving water, turn off mains electricity, boil drinking water.",
        "Earthquake Drop-Cover-Hold" to "Stay under sturdy furniture; if trapped, tap pipes rhythmically and conserve oxygen.",
        "Severe Bleeding & Shock" to "Apply firm direct pressure with clean cloth; elevate/keep warm; request HIGH MEDICAL SOS.",
        "Cyclone & Storm Surge" to "Evacuate coastal low-lying zones early; never go outside during the calm eye of the storm."
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = onOpenAi,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ask Interactive Offline AI Assistant", color = Color(0xFF031522), fontWeight = FontWeight.Bold)
            }
        }
        items(guides) { (title, body) ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NeonCyan)
                    Text(body, style = MaterialTheme.typography.bodySmall, color = SunlightInk)
                }
            }
        }
    }
}

@Composable
private fun SettingsAccessibilityView(
    state: RuntimeState,
    onToggleHighContrast: (Boolean) -> Unit,
    onToggleLargeUi: (Boolean) -> Unit,
    onToggleDutyCycle: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Accessibility & Power Modes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NeonCyan)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("High-Contrast Sunlight Mode", style = MaterialTheme.typography.bodyMedium, color = SunlightInk)
                            Text("Light high-contrast palette for bright outdoor glare", style = MaterialTheme.typography.labelSmall, color = SunlightMuted)
                        }
                        Switch(checked = state.highContrastMode, onCheckedChange = onToggleHighContrast)
                    }
                    HorizontalDivider(color = CyberGlassBorder)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Elderly / Large Emergency Controls", style = MaterialTheme.typography.bodyMedium, color = SunlightInk)
                            Text("Enlarged touch targets for high-stress use", style = MaterialTheme.typography.labelSmall, color = SunlightMuted)
                        }
                        Switch(checked = state.largeAccessibilityUi, onCheckedChange = onToggleLargeUi)
                    }
                    HorizontalDivider(color = CyberGlassBorder)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Low-Battery Eco Mesh Mode", style = MaterialTheme.typography.bodyMedium, color = SunlightInk)
                            Text("Periodic BLE duty-cycle to extend emergency standby", style = MaterialTheme.typography.labelSmall, color = SunlightMuted)
                        }
                        Switch(checked = state.ecoMode, onCheckedChange = { onToggleDutyCycle() })
                    }
                }
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Future Hardware & Smart-City Roadmap", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SuppliesAmber)
                    Text(
                        text = "• Wi-Fi Direct / Nearby Connections high-bandwidth relay\n• Satellite SOS & Smartwatch BLE companion\n• IoT flood-level & smoke sensor ingestion\n• Drone rescue telemetry & Digital Twin sync\n(Marked as future integration modules; not simulated as live hardware.)",
                        style = MaterialTheme.typography.bodySmall,
                        color = SunlightMuted
                    )
                }
            }
        }
    }
}
