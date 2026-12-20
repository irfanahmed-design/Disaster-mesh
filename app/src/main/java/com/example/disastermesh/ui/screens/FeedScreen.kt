package com.example.disastermesh.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.disastermesh.data.CircleCrypto
import com.example.disastermesh.model.FeedFilter
import com.example.disastermesh.model.PacketView
import com.example.disastermesh.model.RuntimeState
import com.example.disastermesh.model.TriageLevel
import com.example.disastermesh.ui.components.StatusPill
import com.example.disastermesh.ui.components.SunlightCard
import com.example.disastermesh.ui.components.TelemetryTile
import com.example.disastermesh.ui.theme.CircleBadgeBg
import com.example.disastermesh.ui.theme.CircleBadgeBorder
import com.example.disastermesh.ui.theme.CircleBadgeText
import com.example.disastermesh.ui.theme.MeshSkyBorder
import com.example.disastermesh.ui.theme.MeshSkyContainer
import com.example.disastermesh.ui.theme.MeshSkyInk
import com.example.disastermesh.ui.theme.MeshSkyPrimary
import com.example.disastermesh.ui.theme.SafeBadgeBg
import com.example.disastermesh.ui.theme.SafeBadgeBorder
import com.example.disastermesh.ui.theme.SafeBadgeText
import com.example.disastermesh.ui.theme.SosCrimson
import com.example.disastermesh.ui.theme.SunlightDivider
import com.example.disastermesh.ui.theme.SunlightInk
import com.example.disastermesh.ui.theme.SunlightMuted
import com.example.disastermesh.ui.theme.SunlightOutline
import com.example.disastermesh.ui.theme.SunlightSurface
import com.example.disastermesh.ui.theme.SuppliesAmber

/**
 * Live mesh traffic feed with telemetry header, filter pills, and expandable packet cards.
 */
@Composable
fun FeedScreen(
    state: RuntimeState,
    onSelectFilter: (FeedFilter) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedId by remember { mutableStateOf(state.packets.firstOrNull()?.id) }

    val filteredPackets = remember(state.packets, state.feedFilter) {
        state.packets.filter { packet ->
            when (state.feedFilter) {
                FeedFilter.ALL -> true
                FeedFilter.SOS_MED -> packet.triageLevel == TriageLevel.CRITICAL_SOS ||
                    packet.triageLevel == TriageLevel.HIGH_MEDICAL
                FeedFilter.CIRCLE -> packet.isEncrypted
                FeedFilter.MINE -> packet.isMine
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryTile(state.stats.stored, "Stored", SunlightInk, Modifier.weight(1f))
                TelemetryTile(state.stats.waitingToRelay, "Relay", MeshSkyPrimary, Modifier.weight(1f))
                TelemetryTile(state.stats.duplicates, "Dupes", SunlightInk, Modifier.weight(1f))
                TelemetryTile(state.stats.rejected, "Dropped", SuppliesAmber, Modifier.weight(1f))
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FeedFilter.entries.forEach { filter ->
                        val selected = state.feedFilter == filter
                        Surface(
                            modifier = Modifier.clickable { onSelectFilter(filter) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MeshSkyContainer else SunlightSurface,
                            border = BorderStroke(
                                1.25.dp,
                                if (selected) MeshSkyBorder else SunlightOutline
                            )
                        ) {
                            Text(
                                text = filter.label,
                                color = if (selected) MeshSkyInk else SunlightInk,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                TextButton(onClick = onClearHistory) {
                    Text(
                        text = "Clear stored",
                        color = SosCrimson,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        if (filteredPackets.isEmpty()) {
            item {
                SunlightCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("No packets in this filter", style = MaterialTheme.typography.titleSmall, color = SunlightInk)
                        Text(
                            text = "Broadcast a preset from SOS or simulate an incoming neighbor alert.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SunlightMuted
                        )
                    }
                }
            }
        } else {
            items(filteredPackets, key = { it.id }) { packet ->
                PacketCard(
                    packet = packet,
                    circlePhrase = state.circlePhrase,
                    isExpanded = expandedId == packet.id,
                    onToggle = {
                        expandedId = if (expandedId == packet.id) null else packet.id
                    }
                )
            }
        }
    }
}

@Composable
private fun PacketCard(
    packet: PacketView,
    circlePhrase: String,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    val context = LocalContext.current
    val decryptedText = remember(packet.id, packet.encryptedPayload, circlePhrase) {
        if (packet.isEncrypted && packet.encryptedPayload != null) {
            CircleCrypto.decryptOrNull(packet.encryptedPayload, circlePhrase)
        } else {
            null
        }
    }
    val canDecrypt = packet.isEncrypted && decryptedText != null
    val displayText = decryptedText ?: packet.plainText

    SunlightCard(onClick = onToggle) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val palette = packet.triageLevel.palette
                    StatusPill(
                        text = packet.triageLevel.label,
                        containerColor = palette.container,
                        contentColor = palette.content,
                        borderColor = palette.border
                    )
                    if (packet.isEncrypted) {
                        StatusPill(
                            text = if (canDecrypt) "Decrypted" else "Locked Circle",
                            containerColor = if (canDecrypt) SafeBadgeBg else CircleBadgeBg,
                            contentColor = if (canDecrypt) SafeBadgeText else CircleBadgeText,
                            borderColor = if (canDecrypt) SafeBadgeBorder else CircleBadgeBorder
                        )
                    }
                    if (packet.isMine) {
                        Text(
                            text = "• You",
                            style = MaterialTheme.typography.labelMedium,
                            color = MeshSkyPrimary
                        )
                    }
                }
                Text(
                    text = packet.ageText,
                    style = MaterialTheme.typography.bodySmall,
                    color = SunlightMuted
                )
            }

            Text(
                text = displayText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (packet.isEncrypted && !canDecrypt) FontWeight.Normal else FontWeight.SemiBold,
                fontStyle = if (packet.isEncrypted && !canDecrypt) FontStyle.Italic else FontStyle.Normal,
                color = if (packet.isEncrypted && !canDecrypt) SunlightMuted else SunlightInk
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "From ${packet.senderFingerprint}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = SunlightMuted
                )
                Text(
                    text = "Hop ${packet.hop} • ${packet.hopsLeft} hops left",
                    style = MaterialTheme.typography.bodySmall,
                    color = SunlightMuted
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = SunlightDivider, thickness = 1.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (packet.isSignatureVerified) "✓ Ed25519 signature verified" else "Unverified",
                            style = MaterialTheme.typography.bodySmall,
                            color = SunlightMuted
                        )
                        Text(
                            text = "${packet.byteLength} bytes",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = SunlightMuted
                        )
                    }
                    packet.coordinates?.let { coords ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "GPS: $coords",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = SunlightMuted
                            )
                            Text(
                                text = "Open in Maps",
                                style = MaterialTheme.typography.labelMedium,
                                color = MeshSkyPrimary,
                                modifier = Modifier.clickable {
                                    val uri = Uri.parse("geo:$coords?q=$coords(Disaster+Mesh+Alert)")
                                    val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    runCatching { context.startActivity(intent) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
