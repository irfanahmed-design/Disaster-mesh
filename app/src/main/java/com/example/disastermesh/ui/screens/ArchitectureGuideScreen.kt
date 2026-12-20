package com.example.disastermesh.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.disastermesh.model.ArchSection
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
import com.example.disastermesh.ui.theme.SunlightDivider
import com.example.disastermesh.ui.theme.SunlightElevated
import com.example.disastermesh.ui.theme.SunlightInk
import com.example.disastermesh.ui.theme.SunlightMuted
import com.example.disastermesh.ui.theme.SunlightOutlineStrong

private val BLUEPRINT_SECTIONS = listOf(
    ArchSection(
        id = "wire",
        title = "1. Binary Wire Packet (signed)",
        badge = "368B MAX",
        summary = "Compact format: 128 bytes overhead, at most 368 bytes in total",
        details = "Every packet carries a 16-byte packet ID, triage byte, TTL/hop counters, optional GPS fix, Ed25519 signature (64B), and UTF-8 body up to 240B (or AEAD ciphertext)."
    ),
    ArchSection(
        id = "routing",
        title = "2. Store-and-forward routing",
        badge = "EPIDEMIC",
        summary = "Epidemic flooding with a summary vector, no broadcast storms",
        details = "Peers exchange inventory digests on connect and only push missing packets. Deduplication filter suppresses echo loops across multiple physical paths."
    ),
    ArchSection(
        id = "ble",
        title = "3. BLE transport (GATT)",
        badge = "DUAL ROLE",
        summary = "Every phone is both peripheral and central",
        details = "Advertises service UUID and opens short-lived GATT sessions with nearby Disaster Mesh nodes to sync packets without cellular towers or Wi-Fi."
    ),
    ArchSection(
        id = "battery",
        title = "4. Background survival & battery",
        badge = "ECO 10/20s",
        summary = "Foreground service plus renewed wake lock",
        details = "Eco mode listens 10s out of every 30s to conserve battery for days. Triggering Critical SOS shifts to 100% continuous scan and fast advertising."
    ),
    ArchSection(
        id = "security",
        title = "5. Security model & known limits",
        badge = "Ed25519 + AEAD",
        summary = "Public SOS authenticity + optional Circle-encrypted privacy",
        details = "SOS broadcasts are readable by everyone so strangers can help, while Circle messages use KDF-derived encryption keys from an in-person secret phrase."
    )
)

/**
 * Architecture blueprint & local identity key fingerprint screen.
 */
@Composable
fun ArchitectureGuideScreen(
    localFingerprint: String,
    modifier: Modifier = Modifier
) {
    var expandedId by remember { mutableStateOf("wire") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SunlightCard(
                containerColor = SunlightElevated,
                borderColor = SunlightOutlineStrong
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        text = "ARCHITECTURE BLUEPRINT",
                        containerColor = MeshSkyContainer,
                        contentColor = MeshSkyInk,
                        borderColor = MeshSkyBorder
                    )
                    Text(
                        text = "Offline-First BLE Mesh Spec",
                        style = MaterialTheme.typography.titleMedium,
                        color = SunlightInk
                    )
                    Text(
                        text = "Engineering specification for offline-first, battery-preserving, peer-to-peer BLE mesh during complete infrastructure collapse.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SunlightMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Header + Sig (128B)",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = SunlightMuted
                        )
                        Text(
                            text = "Payload (≤240B)",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = SunlightMuted
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        border = BorderStroke(1.dp, SunlightOutlineStrong)
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(0.35f)
                                    .fillMaxHeight()
                                    .background(MeshSkyPrimary)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(0.65f)
                                    .fillMaxHeight()
                                    .background(SafeEmerald)
                            )
                        }
                    }
                }
            }
        }

        items(BLUEPRINT_SECTIONS, key = { it.id }) { section ->
            val isOpen = expandedId == section.id
            SunlightCard(
                onClick = { expandedId = if (isOpen) "" else section.id }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = section.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = SunlightInk,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        StatusPill(
                            text = section.badge,
                            containerColor = MeshSkyContainer,
                            contentColor = MeshSkyInk,
                            borderColor = MeshSkyBorder
                        )
                    }
                    Text(
                        text = section.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = SunlightMuted
                    )
                    AnimatedVisibility(visible = isOpen) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizontalDivider(color = SunlightDivider, thickness = 1.dp)
                            Text(
                                text = section.details,
                                style = MaterialTheme.typography.bodySmall,
                                color = SunlightInk
                            )
                        }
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
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Local Identity Key Fingerprint",
                            style = MaterialTheme.typography.bodySmall,
                            color = SunlightMuted
                        )
                        Text(
                            text = localFingerprint,
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = FontFamily.Monospace,
                            color = SunlightInk
                        )
                    }
                    StatusPill(
                        text = "Ed25519",
                        containerColor = SafeBadgeBg,
                        contentColor = SafeBadgeText,
                        borderColor = SafeBadgeBorder
                    )
                }
            }
        }
    }
}
