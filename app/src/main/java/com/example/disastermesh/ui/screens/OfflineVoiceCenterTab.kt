package com.example.disastermesh.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.disastermesh.model.CallState
import com.example.disastermesh.model.RuntimeState
import com.example.disastermesh.ui.components.StatusPill
import com.example.disastermesh.ui.theme.CyberGlassBorder
import com.example.disastermesh.ui.theme.CyberNavyElevated
import com.example.disastermesh.ui.theme.CyberNavySurface
import com.example.disastermesh.ui.theme.MedicalOrange
import com.example.disastermesh.ui.theme.MeshSkyContainer
import com.example.disastermesh.ui.theme.NeonCyan
import com.example.disastermesh.ui.theme.SafeBadgeBg
import com.example.disastermesh.ui.theme.SafeBadgeBorder
import com.example.disastermesh.ui.theme.SafeBadgeText
import com.example.disastermesh.ui.theme.SafeEmerald
import com.example.disastermesh.ui.theme.SosCrimson
import com.example.disastermesh.ui.theme.SunlightInk
import com.example.disastermesh.ui.theme.SunlightMuted
import com.example.disastermesh.ui.theme.SuppliesAmber
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun OfflineVoiceCenterTab(
    state: RuntimeState,
    onDiscoverWifiDirect: () -> Unit,
    onConnectWifiDirect: (String) -> Unit,
    onDisconnectWifiDirect: () -> Unit,
    onStartVoiceCall: (String, String) -> Unit,
    onAcceptCall: () -> Unit,
    onRejectCall: () -> Unit,
    onEndCall: () -> Unit,
    onToggleMute: () -> Unit,
    onSelectWalkieChannel: (String) -> Unit,
    onStartWalkiePtt: () -> Unit,
    onStopWalkiePtt: () -> Unit,
    onStartRecordVoiceMsg: () -> Boolean,
    onStopAndSaveVoiceMsg: () -> Unit,
    onPlayVoiceMsg: (String) -> Unit,
    onSendVoiceMsg: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isRecordingMsg by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Active or Incoming Voice Call Banner
        if (state.activeCall.state != CallState.IDLE) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (state.activeCall.state == CallState.CONNECTED) SafeBadgeBg else MeshSkyContainer,
                    border = BorderStroke(1.dp, if (state.activeCall.state == CallState.CONNECTED) SafeEmerald else NeonCyan),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${state.activeCall.state.label}: ${state.activeCall.peerName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = SunlightInk
                        )
                        Text(
                            text = "Quality: ${state.activeCall.qualityLabel} • Duration: ${state.activeCall.durationSeconds}s",
                            style = MaterialTheme.typography.bodySmall,
                            color = SunlightMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (state.activeCall.state == CallState.INCOMING_RINGING) {
                                Button(
                                    onClick = onAcceptCall,
                                    colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald)
                                ) { Text("Accept") }
                                Button(
                                    onClick = onRejectCall,
                                    colors = ButtonDefaults.buttonColors(containerColor = SosCrimson)
                                ) { Text("Reject") }
                            } else {
                                OutlinedButton(onClick = onToggleMute) {
                                    Icon(
                                        imageVector = if (state.activeCall.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                        contentDescription = null
                                    )
                                    Spacer(Modifier.size(4.dp))
                                    Text(if (state.activeCall.isMuted) "Unmute" else "Mute")
                                }
                                Button(
                                    onClick = onEndCall,
                                    colors = ButtonDefaults.buttonColors(containerColor = SosCrimson)
                                ) {
                                    Icon(Icons.Rounded.CallEnd, contentDescription = null)
                                    Spacer(Modifier.size(4.dp))
                                    Text("End Call")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Wi-Fi Direct Discovery & Direct Offline Voice Calling
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "WI-FI DIRECT P2P VOICE",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                        StatusPill(
                            text = if (state.wifiDirectConnectedPeer != null) "Connected" else if (state.wifiDirectEnabled) "Ready" else "Wi-Fi P2P Off",
                            containerColor = if (state.wifiDirectConnectedPeer != null) SafeBadgeBg else MeshSkyContainer,
                            contentColor = if (state.wifiDirectConnectedPeer != null) SafeBadgeText else NeonCyan,
                            borderColor = if (state.wifiDirectConnectedPeer != null) SafeBadgeBorder else NeonCyan
                        )
                    }
                    Text(
                        text = "Hardware: Wi-Fi Direct=${state.deviceCapabilities.hasWifiDirect} • Wi-Fi Aware=${state.deviceCapabilities.hasWifiAware}. Direct voice calls & walkie-talkie require a connected Wi-Fi Direct peer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SunlightMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onDiscoverWifiDirect,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Rounded.WifiFind, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Scan Peers")
                        }
                        if (state.wifiDirectConnectedPeer != null) {
                            OutlinedButton(onClick = onDisconnectWifiDirect) {
                                Text("Disconnect")
                            }
                        }
                    }

                    if (state.wifiDirectPeers.isEmpty()) {
                        Text(
                            text = "No Wi-Fi Direct peers discovered yet. Tap Scan Peers with Wi-Fi enabled on both phones.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SuppliesAmber
                        )
                    } else {
                        state.wifiDirectPeers.forEach { peer ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CyberNavyElevated,
                                border = BorderStroke(1.dp, CyberGlassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(peer.deviceName, fontWeight = FontWeight.Bold, color = SunlightInk)
                                        Text("${peer.deviceAddress} • ${peer.statusText}", style = MaterialTheme.typography.bodySmall, color = SunlightMuted)
                                    }
                                    if (peer.isConnected) {
                                        Button(
                                            onClick = { onStartVoiceCall(peer.deviceName, peer.deviceAddress) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald)
                                        ) {
                                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Call")
                                        }
                                    } else {
                                        OutlinedButton(onClick = { onConnectWifiDirect(peer.deviceAddress) }) {
                                            Text("Connect")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Offline Walkie-Talkie (Push-To-Talk)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Radio, contentDescription = null, tint = MedicalOrange)
                        Text(
                            text = "OFFLINE WALKIE-TALKIE (PTT)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MedicalOrange
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("CH-1 EMERGENCY", "CH-2 RESCUE", "CH-3 MEDICAL").forEach { ch ->
                            val selected = state.walkieTalkie.activeChannel == ch
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MeshSkyContainer else CyberNavyElevated,
                                border = BorderStroke(1.dp, if (selected) NeonCyan else CyberGlassBorder),
                                modifier = Modifier.clickable { onSelectWalkieChannel(ch) }
                            ) {
                                Text(
                                    text = ch,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) NeonCyan else SunlightMuted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = state.walkieTalkie.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = SunlightMuted
                    )
                    Button(
                        onClick = {
                            if (state.walkieTalkie.isTransmitting) onStopWalkiePtt() else onStartWalkiePtt()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.walkieTalkie.isTransmitting) SosCrimson else MedicalOrange
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (state.walkieTalkie.isTransmitting) Icons.Rounded.Stop else Icons.Rounded.GraphicEq,
                            contentDescription = null
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(if (state.walkieTalkie.isTransmitting) "STOP TRANSMITTING" else "TAP TO PUSH-TO-TALK (${state.walkieTalkie.activeChannel})")
                    }
                }
            }
        }

        // 4. Offline Voice Messages (Store-and-Forward)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "OFFLINE VOICE MESSAGES (STORE & FORWARD)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan
                    )
                    Button(
                        onClick = {
                            if (!isRecordingMsg) {
                                val ok = onStartRecordVoiceMsg()
                                if (ok) isRecordingMsg = true else onShowMessage("Microphone permission required to record audio.")
                            } else {
                                isRecordingMsg = false
                                onStopAndSaveVoiceMsg()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecordingMsg) SosCrimson else NeonCyan,
                            contentColor = if (isRecordingMsg) Color.White else Color.Black
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(if (isRecordingMsg) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text(if (isRecordingMsg) "Stop & Save Voice Note" else "Record Offline Voice Message")
                    }
                }
            }
        }

        items(state.voiceMessages, key = { it.id }) { vm ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CyberNavyElevated,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${if (vm.isMine) "You" else vm.senderFingerprint} • ${vm.durationSec}s audio",
                            fontWeight = FontWeight.Bold,
                            color = SunlightInk
                        )
                        Text(
                            text = "Status: ${vm.deliveryStatus.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SunlightMuted
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onPlayVoiceMsg(vm.id) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(if (vm.isPlaying) "Playing" else "Play")
                        }
                        if (vm.isMine) {
                            OutlinedButton(onClick = { onSendVoiceMsg(vm.id) }) {
                                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GroupsAndTopologyTab(
    state: RuntimeState,
    onCreateGroup: (String, String) -> Unit,
    onToggleJoinGroup: (String) -> Unit,
    onToggleGroupConsent: (String) -> Unit,
    onSendGroupAnnouncement: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var newGroupName by remember { mutableStateOf("") }
    var announcementText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Live Mesh Network Topology Visualization
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "LIVE MESH NETWORK TOPOLOGY",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan
                    )
                    Text(
                        text = "Displays actual discovered BLE (${state.peers.size}) & Wi-Fi Direct (${state.wifiDirectPeers.size}) nodes. Battery-aware relay active (${state.batteryPercent}%).",
                        style = MaterialTheme.typography.bodySmall,
                        color = SunlightMuted
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = size.minDimension * 0.36f
                            drawCircle(
                                color = NeonCyan.copy(alpha = 0.15f),
                                radius = radius,
                                center = center
                            )
                            // Local device node
                            drawCircle(color = NeonCyan, radius = 16f, center = center)

                            val allNodes = state.peers.map { "${it.label} (${it.distanceMeters}m)" } +
                                state.wifiDirectPeers.map { "P2P:${it.deviceName}" }

                            allNodes.forEachIndexed { idx, _ ->
                                val angle = (2.0 * Math.PI * idx / allNodes.size.coerceAtLeast(1))
                                val nx = center.x + (radius * cos(angle)).toFloat()
                                val ny = center.y + (radius * sin(angle)).toFloat()
                                val nodePos = Offset(nx, ny)
                                drawLine(
                                    color = SafeEmerald,
                                    start = center,
                                    end = nodePos,
                                    strokeWidth = 3f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                )
                                drawCircle(color = SafeEmerald, radius = 11f, center = nodePos)
                            }
                        }
                        if (state.peers.isEmpty() && state.wifiDirectPeers.isEmpty()) {
                            Text(
                                text = "Local Node Only (${state.localFingerprint.take(9)}) • Scanning for peers",
                                style = MaterialTheme.typography.labelSmall,
                                color = SunlightMuted,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }

        // 2. Create Emergency Group
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = NeonCyan)
                        Text("EMERGENCY GROUPS", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NeonCyan)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newGroupName,
                            onValueChange = { newGroupName = it },
                            placeholder = { Text("New group name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            if (newGroupName.isNotBlank()) {
                                onCreateGroup(newGroupName, "")
                                newGroupName = ""
                            }
                        }) { Text("Create") }
                    }
                }
            }
        }

        items(state.emergencyGroups, key = { it.id }) { group ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CyberNavySurface,
                border = BorderStroke(1.dp, if (group.isJoined) SafeEmerald else CyberGlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(group.name, fontWeight = FontWeight.Bold, color = SunlightInk)
                            Text("${group.channelCode} • ${group.memberCount} members", style = MaterialTheme.typography.bodySmall, color = SunlightMuted)
                        }
                        OutlinedButton(onClick = { onToggleJoinGroup(group.id) }) {
                            Text(if (group.isJoined) "Joined" else "Join")
                        }
                    }
                    if (group.lastAnnouncement.isNotBlank()) {
                        Text("Latest: ${group.lastAnnouncement}", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Share Location (Consent)", style = MaterialTheme.typography.bodySmall, color = SunlightMuted)
                        Switch(checked = group.shareLocationConsent, onCheckedChange = { onToggleGroupConsent(group.id) })
                    }
                    if (group.isJoined) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = announcementText,
                                onValueChange = { announcementText = it },
                                placeholder = { Text("Broadcast group announcement...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                if (announcementText.isNotBlank()) {
                                    onSendGroupAnnouncement(group.id, announcementText)
                                    announcementText = ""
                                }
                            }) { Text("Send") }
                        }
                    }
                }
            }
        }
    }
}
