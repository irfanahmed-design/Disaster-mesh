package com.example.disastermesh.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.example.disastermesh.model.DisasterCheckInPresets
import com.example.disastermesh.model.QuickActionCheckIn
import com.example.disastermesh.model.RuntimeState
import com.example.disastermesh.model.TriageLevel
import com.example.disastermesh.ui.components.StatusPill
import com.example.disastermesh.ui.components.SunlightCard
import com.example.disastermesh.ui.theme.MeshSkyBorder
import com.example.disastermesh.ui.theme.MeshSkyContainer
import com.example.disastermesh.ui.theme.MeshSkyInk
import com.example.disastermesh.ui.theme.MeshSkyPrimary
import com.example.disastermesh.ui.theme.NeutralBadgeBg
import com.example.disastermesh.ui.theme.NeutralBadgeBorder
import com.example.disastermesh.ui.theme.NeutralBadgeText
import com.example.disastermesh.ui.theme.SafeBadgeBg
import com.example.disastermesh.ui.theme.SafeBadgeBorder
import com.example.disastermesh.ui.theme.SafeBadgeText
import com.example.disastermesh.ui.theme.SafeEmerald
import com.example.disastermesh.ui.theme.SosActiveSurface
import com.example.disastermesh.ui.theme.SosBadgeBg
import com.example.disastermesh.ui.theme.SosBadgeBorder
import com.example.disastermesh.ui.theme.SosBadgeText
import com.example.disastermesh.ui.theme.SosCrimson
import com.example.disastermesh.ui.theme.SunlightElevated
import com.example.disastermesh.ui.theme.SunlightInk
import com.example.disastermesh.ui.theme.SunlightMuted
import com.example.disastermesh.ui.theme.SunlightOutlineStrong
import com.example.disastermesh.ui.theme.SunlightSurface
import com.example.disastermesh.ui.theme.SuppliesAmber

/**
 * SOS & Triage home screen in Sunlight High-Contrast styling.
 */
@Composable
fun SosTriageScreen(
    state: RuntimeState,
    onRequestLocationPermission: () -> Unit,
    onRefreshGps: () -> Unit,
    onActivateSos: () -> Unit,
    onCancelSos: () -> Unit,
    onBroadcastPreset: (QuickActionCheckIn) -> Unit,
    onBroadcastCustom: (TriageLevel, String, Boolean) -> Unit,
    onSaveCirclePhrase: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingPreset by remember { mutableStateOf<QuickActionCheckIn?>(null) }
    var showSosConfirm by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var showCircleDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GpsStatusCard(
                hasPermission = state.hasLocationPermission,
                isGpsEnabled = state.isGpsEnabled,
                isFixed = state.isGpsFixed,
                coords = state.gpsCoords,
                accuracyMeters = state.gpsAccuracyMeters,
                onClick = {
                    when {
                        !state.hasLocationPermission -> onRequestLocationPermission()
                        !state.isGpsEnabled -> runCatching {
                            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                        }
                        else -> onRefreshGps()
                    }
                }
            )
        }

        item {
            HeroSosCard(
                sosActive = state.sosActive,
                onClickAction = {
                    if (state.sosActive) onCancelSos() else showSosConfirm = true
                }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "QUICK TRIAGE CHECK-IN",
                    style = MaterialTheme.typography.labelMedium,
                    color = SunlightMuted
                )
                Text(
                    text = "Low battery impact",
                    style = MaterialTheme.typography.bodySmall,
                    color = SunlightMuted
                )
            }
        }

        item {
            val presets = DisasterCheckInPresets.items
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                presets.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { preset ->
                            PresetGridCard(
                                preset = preset,
                                onClick = { pendingPreset = preset },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            SunlightCard(
                containerColor = SunlightElevated,
                borderColor = SunlightOutlineStrong,
                onClick = { showCustomDialog = true }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Custom Mesh Alert",
                            style = MaterialTheme.typography.titleSmall,
                            color = SunlightInk
                        )
                        Text(
                            text = "Write up to 200 bytes • choose triage priority",
                            style = MaterialTheme.typography.bodySmall,
                            color = SunlightMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MeshSkyPrimary
                    ) {
                        Text(
                            text = "Compose",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        item {
            SunlightCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = SunlightInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Private Family Circle",
                                style = MaterialTheme.typography.titleSmall,
                                color = SunlightInk
                            )
                            val hasPhrase = state.circlePhrase.isNotBlank()
                            StatusPill(
                                text = if (hasPhrase) "Encrypted Active" else "Not Set",
                                containerColor = if (hasPhrase) SafeBadgeBg else NeutralBadgeBg,
                                contentColor = if (hasPhrase) SafeBadgeText else NeutralBadgeText,
                                borderColor = if (hasPhrase) SafeBadgeBorder else NeutralBadgeBorder
                            )
                        }
                        Text(
                            text = if (state.circlePhrase.isNotBlank()) {
                                "Phrase configured • decrypting circle packets"
                            } else {
                                "Agree a secret phrase in person for private messages"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SunlightMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = { showCircleDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.25.dp, MeshSkyBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MeshSkyContainer,
                            contentColor = MeshSkyInk
                        )
                    ) {
                        Text(
                            text = if (state.circlePhrase.isNotBlank()) "Change" else "Set Key",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Disaster Survival Rule: Short text check-ins use very little battery. SOS mode scans continuously and drains faster, so keep it for real emergencies.",
                style = MaterialTheme.typography.bodySmall,
                color = SunlightMuted,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }

    if (showSosConfirm) {
        AlertDialog(
            onDismissRequest = { showSosConfirm = false },
            containerColor = SunlightSurface,
            title = {
                Text("Activate Critical SOS Beacon?", color = SunlightInk, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        text = "CRITICAL SOS",
                        containerColor = SosBadgeBg,
                        contentColor = SosBadgeText,
                        borderColor = SosBadgeBorder
                    )
                    Text(
                        text = DisasterCheckInPresets.CRITICAL_SOS_MESSAGE,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SunlightInk
                    )
                    Text(
                        text = "Switches BLE to 100% continuous scanning & fast advertising, repeating every 2 minutes with your latest position.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SunlightMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSosConfirm = false
                        onActivateSos()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SosCrimson)
                ) {
                    Text("Broadcast SOS Now", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSosConfirm = false }) {
                    Text("CANCEL", color = SunlightMuted, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    pendingPreset?.let { preset ->
        AlertDialog(
            onDismissRequest = { pendingPreset = null },
            containerColor = SunlightSurface,
            title = {
                Text("Broadcast ${preset.title}?", color = SunlightInk, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        text = preset.title,
                        containerColor = preset.accentPalette.container,
                        contentColor = preset.accentPalette.content,
                        borderColor = preset.accentPalette.border
                    )
                    Text(
                        text = preset.defaultMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SunlightInk
                    )
                    Text(
                        text = if (state.circlePhrase.isNotBlank()) {
                            "Will send Circle-encrypted using your active family phrase."
                        } else {
                            "Will broadcast signed via Ed25519 to all nearby Disaster Mesh phones."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SunlightMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBroadcastPreset(preset)
                        pendingPreset = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MeshSkyPrimary)
                ) {
                    Text("Broadcast Now", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPreset = null }) {
                    Text("CANCEL", color = SunlightMuted, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showCustomDialog) {
        CustomAlertComposerDialog(
            hasCirclePhrase = state.circlePhrase.isNotBlank(),
            onDismiss = { showCustomDialog = false },
            onBroadcast = { triage, msg, encrypted ->
                onBroadcastCustom(triage, msg, encrypted)
                showCustomDialog = false
            }
        )
    }

    if (showCircleDialog) {
        CirclePhraseDialog(
            currentPhrase = state.circlePhrase,
            onDismiss = { showCircleDialog = false },
            onSave = { phrase ->
                onSaveCirclePhrase(phrase)
                showCircleDialog = false
            }
        )
    }
}

@Composable
private fun GpsStatusCard(
    hasPermission: Boolean,
    isGpsEnabled: Boolean,
    isFixed: Boolean,
    coords: String?,
    accuracyMeters: Float?,
    onClick: () -> Unit
) {
    SunlightCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(
                            color = when {
                                !hasPermission || !isGpsEnabled -> SosCrimson
                                isFixed -> SafeEmerald
                                else -> SuppliesAmber
                            },
                            shape = CircleShape
                        )
                )
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = null,
                    tint = SunlightInk,
                    modifier = Modifier.size(16.dp)
                )
                val labelText = when {
                    !hasPermission -> "Location permission needed for GPS SOS"
                    !isGpsEnabled -> "GPS is off — tap to turn on Location"
                    isFixed && coords != null -> {
                        val acc = accuracyMeters?.roundToInt()?.let { " (±${it}m)" } ?: ""
                        "GPS locked: $coords$acc"
                    }
                    else -> "Acquiring GPS sky fix… (SOS still sends)"
                }
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = SunlightInk
                )
            }
            Text(
                text = when {
                    !hasPermission -> "Allow"
                    !isGpsEnabled -> "Enable"
                    else -> "Refresh"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MeshSkyPrimary
            )
        }
    }
}

@Composable
private fun HeroSosCard(
    sosActive: Boolean,
    onClickAction: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "sosPulse")
    val pulseScale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Restart),
        label = "pulseScale"
    )
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Restart),
        label = "pulseAlpha"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (sosActive) SosActiveSurface else SunlightSurface,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (sosActive) SosCrimson else SunlightOutlineStrong
        ),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    text = if (sosActive) "EMERGENCY BEACON ACTIVE" else "DISASTER READY",
                    containerColor = if (sosActive) SosCrimson else SosBadgeBg,
                    contentColor = if (sosActive) Color.White else SosBadgeText,
                    borderColor = SosCrimson
                )
                Text(
                    text = if (sosActive) "Broadcasting Critical SOS" else "Emergency SOS Beacon",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (sosActive) Color.White else SunlightInk
                )
                Text(
                    text = if (sosActive) {
                        "Broadcasting critical alert over Bluetooth. Continuous scanning and fast advertising are on."
                    } else {
                        "Use only for immediate life hazards. Repeats signed SOS across nearby mesh phones."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (sosActive) Color(0xFFFEE2E2) else SunlightMuted
                )
            }

            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center
            ) {
                if (sosActive) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .scale(pulseScale)
                            .alpha(pulseAlpha)
                            .background(SosCrimson, CircleShape)
                    )
                }
                Surface(
                    modifier = Modifier
                        .size(68.dp)
                        .clickable(onClick = onClickAction),
                    shape = RoundedCornerShape(16.dp),
                    color = if (sosActive) Color.White else SosCrimson,
                    shadowElevation = 4.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = "SOS",
                            tint = if (sosActive) SosCrimson else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (sosActive) "STOP" else "SOS",
                            color = if (sosActive) SosCrimson else Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetGridCard(
    preset: QuickActionCheckIn,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SunlightCard(
        modifier = modifier,
        borderColor = preset.accentPalette.border,
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusPill(
                text = preset.title,
                containerColor = preset.accentPalette.container,
                contentColor = preset.accentPalette.content,
                borderColor = preset.accentPalette.border
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SunlightMuted,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun CustomAlertComposerDialog(
    hasCirclePhrase: Boolean,
    onDismiss: () -> Unit,
    onBroadcast: (TriageLevel, String, Boolean) -> Unit
) {
    var selectedTriage by remember { mutableStateOf(TriageLevel.SUPPLIES) }
    var text by remember { mutableStateOf("") }
    var encrypt by remember { mutableStateOf(hasCirclePhrase) }
    val byteCount = text.toByteArray(Charsets.UTF_8).size

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SunlightSurface,
        title = {
            Text("Compose Disaster Mesh Message", color = SunlightInk, style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(TriageLevel.SAFE, TriageLevel.SUPPLIES, TriageLevel.HIGH_MEDICAL).forEach { lvl ->
                        val selected = selectedTriage == lvl
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTriage = lvl },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MeshSkyContainer else SunlightSurface,
                            border = BorderStroke(
                                1.25.dp,
                                if (selected) MeshSkyBorder else SunlightOutlineStrong
                            )
                        ) {
                            Text(
                                text = lvl.label,
                                color = if (selected) MeshSkyInk else SunlightInk,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { candidate ->
                        if (candidate.toByteArray(Charsets.UTF_8).size <= 200) {
                            text = candidate
                        }
                    },
                    placeholder = { Text("e.g. 3 people shelter in basement...") },
                    minLines = 3,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Signed with Ed25519", style = MaterialTheme.typography.bodySmall, color = SunlightMuted)
                    Text("$byteCount / 200 bytes", style = MaterialTheme.typography.bodySmall, color = SunlightMuted)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Circle-encrypted", style = MaterialTheme.typography.titleSmall, color = SunlightInk)
                        Text(
                            text = if (hasCirclePhrase) "Using active family phrase" else "Set a phrase first to encrypt",
                            style = MaterialTheme.typography.bodySmall,
                            color = SunlightMuted
                        )
                    }
                    Switch(
                        checked = encrypt && hasCirclePhrase,
                        onCheckedChange = { if (hasCirclePhrase) encrypt = it },
                        enabled = hasCirclePhrase
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onBroadcast(selectedTriage, text, encrypt) },
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MeshSkyPrimary)
            ) {
                Text("Broadcast Now", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = SunlightMuted, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun CirclePhraseDialog(
    currentPhrase: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var phrase by remember { mutableStateOf(currentPhrase) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SunlightSurface,
        title = {
            Text("Private Family Circle", color = SunlightInk, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Agree a secret phrase with family in person to send private messages over the mesh. SOS is always readable by everyone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SunlightMuted
                )
                OutlinedTextField(
                    value = phrase,
                    onValueChange = { phrase = it },
                    placeholder = { Text("Enter shared phrase (e.g. family2026)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(phrase) },
                colors = ButtonDefaults.buttonColors(containerColor = MeshSkyPrimary)
            ) {
                Text("Save Key", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (currentPhrase.isNotBlank()) {
                    TextButton(onClick = { onSave("") }) {
                        Text("Remove", color = SosCrimson, fontWeight = FontWeight.Bold)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = SunlightMuted, fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}
