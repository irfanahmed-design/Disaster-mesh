package com.example.disastermesh.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.disastermesh.model.PeerView
import com.example.disastermesh.model.RuntimeState
import com.example.disastermesh.ui.components.StatusPill
import com.example.disastermesh.ui.components.SunlightCard
import com.example.disastermesh.ui.theme.MeshSkyBorder
import com.example.disastermesh.ui.theme.MeshSkyContainer
import com.example.disastermesh.ui.theme.MeshSkyInk
import com.example.disastermesh.ui.theme.MeshSkyPrimary
import com.example.disastermesh.ui.theme.SafeBadgeBg
import com.example.disastermesh.ui.theme.SafeBadgeBorder
import com.example.disastermesh.ui.theme.SafeBadgeText
import com.example.disastermesh.ui.theme.SafeEmerald
import com.example.disastermesh.ui.theme.SosActiveSurface
import com.example.disastermesh.ui.theme.SosCrimson
import com.example.disastermesh.ui.theme.SunlightInk
import com.example.disastermesh.ui.theme.SunlightMuted
import com.example.disastermesh.ui.theme.SunlightOutline
import com.example.disastermesh.ui.theme.SunlightSurface
import com.example.disastermesh.ui.theme.SuppliesAmber

/**
 * Nearby BLE peers screen with live Compose Canvas mesh radar and duty-cycle toggles.
 */
@Composable
fun NearbyScreen(
    state: RuntimeState,
    onRequestPermissions: () -> Unit,
    onToggleDutyCycle: () -> Unit,
    onToggleForegroundService: (Boolean) -> Unit,
    onSimulateIncomingSos: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val radioHealthy = state.isBluetoothOn && state.hasBlePermissions

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SunlightCard(
                containerColor = if (radioHealthy) SunlightSurface else SosActiveSurface,
                borderColor = if (radioHealthy) SunlightOutline else SosCrimson
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = when {
                                !state.isBleSupported -> "BLE hardware unavailable"
                                !state.hasBlePermissions -> "Bluetooth permission needed"
                                !state.isBluetoothOn -> "Bluetooth is off"
                                else -> "Mesh radio ready"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (radioHealthy) SunlightInk else Color.White
                        )
                        Text(
                            text = when {
                                !state.isBleSupported -> "This device cannot run BLE mesh"
                                !state.hasBlePermissions -> "Allow Bluetooth & location permissions to join the mesh"
                                !state.isBluetoothOn -> "Turn Bluetooth on to discover nearby Disaster Mesh phones"
                                else -> buildString {
                                    append("${state.peers.size} neighbours in range")
                                    if (state.isAdvertising) append(" • Adv ON")
                                    if (state.isScanning) append(" • Scan ON")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (radioHealthy) SunlightMuted else Color(0xFFFEE2E2)
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (!state.hasBlePermissions) {
                                onRequestPermissions()
                            } else if (!state.isBluetoothOn) {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (radioHealthy) MeshSkyContainer else Color.White,
                            contentColor = if (radioHealthy) MeshSkyInk else SosCrimson
                        )
                    ) {
                        Text(
                            text = when {
                                !state.hasBlePermissions -> "Allow"
                                !state.isBluetoothOn -> "Enable"
                                else -> "Active"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        item {
            SunlightCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "NEARBY PHONES RADAR",
                                style = MaterialTheme.typography.labelMedium,
                                color = SunlightMuted
                            )
                            if (state.isCodedPhySupported) {
                                StatusPill(
                                    text = "LONG RANGE PHY",
                                    containerColor = SafeBadgeBg,
                                    contentColor = SafeBadgeText,
                                    borderColor = SafeBadgeBorder
                                )
                            }
                        }
                        Text(
                            text = if (state.ecoMode) "10s/20s ECO" else "100% CONT",
                            style = MaterialTheme.typography.labelMedium,
                            color = MeshSkyPrimary
                        )
                    }

                    MeshRadarCanvas(
                        isActive = state.isBluetoothOn,
                        peers = state.peers
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SunlightCard(
                    modifier = Modifier.weight(1f),
                    onClick = onToggleDutyCycle
                ) {
                    Text("Scan Duty Cycle", style = MaterialTheme.typography.bodySmall, color = SunlightMuted)
                    Text(
                        text = if (state.ecoMode) "10s/20s ECO" else "100% CONT",
                        style = MaterialTheme.typography.titleSmall,
                        color = MeshSkyPrimary
                    )
                    Text("Tap to switch", style = MaterialTheme.typography.bodySmall, color = SunlightMuted)
                }

                SunlightCard(
                    modifier = Modifier.weight(1f),
                    onClick = { onToggleForegroundService(!state.foregroundServiceEnabled) }
                ) {
                    Text("Background Mesh", style = MaterialTheme.typography.bodySmall, color = SunlightMuted)
                    Text(
                        text = if (state.foregroundServiceEnabled) "Service ON" else "Paused",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (state.foregroundServiceEnabled) SafeEmerald else SuppliesAmber
                    )
                    Text("Foreground lock", style = MaterialTheme.typography.bodySmall, color = SunlightMuted)
                }
            }
        }

        item {
            SunlightCard(onClick = onSimulateIncomingSos) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Add local test packet (for single-phone testing)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = SunlightInk
                    )
                    Text(
                        text = "+ Feed",
                        style = MaterialTheme.typography.labelLarge,
                        color = MeshSkyPrimary
                    )
                }
            }
        }

        if (state.peers.isEmpty()) {
            item {
                SunlightCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "No other Disaster Mesh phones heard yet",
                            style = MaterialTheme.typography.titleSmall,
                            color = SunlightInk
                        )
                        Text(
                            text = "In battery-saver mode the phone listens 10s out of every 30s. Keep another phone running Disaster Mesh within BLE range.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SunlightMuted
                        )
                    }
                }
            }
        } else {
            items(state.peers, key = { it.address }) { peer ->
                PeerCard(peer = peer)
            }
        }
    }
}

@Composable
private fun MeshRadarCanvas(
    isActive: Boolean,
    peers: List<PeerView>
) {
    val transition = rememberInfiniteTransition(label = "radarSweep")
    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart),
        label = "sweepAngle"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(185.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(180.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f - 8f
            val ringStroke = Stroke(width = 2.5f)
            val dashStroke = Stroke(
                width = 2.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            )

            drawCircle(color = SunlightOutline.copy(alpha = 0.55f), radius = maxR, center = center, style = dashStroke)
            drawCircle(color = SunlightOutline.copy(alpha = 0.65f), radius = maxR * 0.66f, center = center, style = ringStroke)
            drawCircle(color = SunlightOutline.copy(alpha = 0.8f), radius = maxR * 0.33f, center = center, style = ringStroke)

            if (isActive) {
                drawArc(
                    color = MeshSkyBorder.copy(alpha = 0.22f),
                    startAngle = sweepAngle,
                    sweepAngle = 55f,
                    useCenter = true,
                    topLeft = Offset(center.x - maxR, center.y - maxR),
                    size = Size(maxR * 2f, maxR * 2f)
                )

                peers.forEach { peer ->
                    val px = size.width * peer.radarXFraction
                    val py = size.height * peer.radarYFraction
                    val peerOffset = Offset(px, py)
                    drawLine(
                        color = MeshSkyPrimary.copy(alpha = 0.65f),
                        start = center,
                        end = peerOffset,
                        strokeWidth = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                    drawCircle(color = SafeEmerald, radius = 11f, center = peerOffset)
                }
            }

            drawCircle(color = MeshSkyPrimary, radius = 14f, center = center)
        }
    }
}

@Composable
private fun PeerCard(peer: PeerView) {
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
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(SafeEmerald, CircleShape)
                    )
                    Text(
                        text = peer.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = SunlightInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${peer.fingerprint} • ${peer.distanceMeters} m • seen ${peer.seenText}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = SunlightMuted
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${peer.rssiDbm} dBm",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = SunlightInk
                )
                Text(
                    text = "IN RANGE",
                    style = MaterialTheme.typography.labelMedium,
                    color = SafeEmerald
                )
            }
        }
    }
}
