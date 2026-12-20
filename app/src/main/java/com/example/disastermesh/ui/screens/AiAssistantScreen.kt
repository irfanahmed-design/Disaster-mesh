package com.example.disastermesh.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.disastermesh.model.AiChatMessage
import com.example.disastermesh.model.AiLanguage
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
import java.util.Locale

@Composable
fun AiAssistantScreen(
    state: RuntimeState,
    onSendQuery: (String) -> Unit,
    onToggleLanguage: (AiLanguage) -> Unit,
    onBroadcastSuggestion: (TriageLevel, String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            }
        }
        engine
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onSendQuery(spoken)
            }
        }
    }

    LaunchedEffect(state.aiMessages.size) {
        if (state.aiMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.aiMessages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Offline AI Agent Header Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CyberNavySurface,
            border = BorderStroke(1.dp, CyberGlassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MeshSkyContainer,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "DISASTER MESH AI",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = SunlightInk
                        )
                        Text(
                            text = "Offline On-Device Engine • Local KB",
                            style = MaterialTheme.typography.bodySmall,
                            color = SafeEmerald
                        )
                    }
                }

                // Language switcher (EN / తెలుగు)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CyberNavyElevated,
                    border = BorderStroke(1.dp, CyberGlassBorder),
                    modifier = Modifier.clickable {
                        val next = if (state.aiLanguage == AiLanguage.ENGLISH) {
                            AiLanguage.TELUGU
                        } else {
                            AiLanguage.ENGLISH
                        }
                        onToggleLanguage(next)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = state.aiLanguage.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SunlightInk
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Conversation Stream
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(state.aiMessages, key = { it.id }) { msg ->
                if (msg.isUser) {
                    UserQueryBubble(text = msg.text)
                } else {
                    PerplexityStyleAiCard(
                        message = msg,
                        onFollowUpClick = onSendQuery,
                        onBroadcastClick = onBroadcastSuggestion,
                        onSpeakClick = {
                            if (ttsReady) {
                                val locale = if (msg.language == AiLanguage.TELUGU) {
                                    Locale("te", "IN")
                                } else {
                                    Locale.US
                                }
                                tts.language = locale
                                val spokenText = buildString {
                                    append(msg.text)
                                    if (msg.steps.isNotEmpty()) {
                                        append(". Steps: ")
                                        append(msg.steps.joinToString(". "))
                                    }
                                }
                                tts.speak(spokenText, TextToSpeech.QUEUE_FLUSH, null, msg.id)
                            } else {
                                onShowMessage("Text-to-Speech engine is initializing.")
                            }
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Input Bar with Voice & Send
        Surface(
            shape = RoundedCornerShape(18.dp),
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
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE,
                                if (state.aiLanguage == AiLanguage.TELUGU) "te-IN" else "en-US"
                            )
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask Disaster Mesh AI...")
                        }
                        runCatching { speechLauncher.launch(intent) }.onFailure {
                            onShowMessage("Voice recognition not available on this device.")
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Voice Query",
                        tint = NeonCyan
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = if (state.aiLanguage == AiLanguage.TELUGU) {
                                "అత్యవసర సహాయం అడగండి..."
                            } else {
                                "Ask offline AI (flood, CPR, GPS status)..."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SunlightMuted
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = SunlightInk,
                        unfocusedTextColor = SunlightInk,
                        cursorColor = NeonCyan
                    ),
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = CircleShape,
                    color = if (inputText.isNotBlank()) NeonCyan else CyberNavyElevated,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(enabled = inputText.isNotBlank()) {
                            val q = inputText.trim()
                            inputText = ""
                            onSendQuery(q)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send",
                            tint = if (inputText.isNotBlank()) Color(0xFF031522) else SunlightMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserQueryBubble(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp),
            color = MeshSkyContainer,
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(0.85f)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MeshSkyInk,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
private fun PerplexityStyleAiCard(
    message: AiChatMessage,
    onFollowUpClick: (String) -> Unit,
    onBroadcastClick: (TriageLevel, String) -> Unit,
    onSpeakClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CyberNavySurface,
        border = BorderStroke(1.dp, CyberGlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card Header: Sources + TTS button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "VERIFIED OFFLINE SYNTHESIS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeonCyan
                    )
                }

                IconButton(
                    onClick = onSpeakClick,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Read aloud",
                        tint = SunlightMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Sources Row (Perplexity-style citations)
            if (message.citations.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    message.citations.forEach { cite ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CyberNavyElevated,
                            border = BorderStroke(1.dp, CyberGlassBorder)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = cite.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SunlightInk
                                )
                                Text(
                                    text = "${cite.section} • ${cite.confidencePercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SunlightMuted
                                )
                            }
                        }
                    }
                }
            }

            // Main Answer
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = SunlightInk
            )

            // Action Checklist
            if (message.steps.isNotEmpty()) {
                HorizontalDivider(color = CyberGlassBorder)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    message.steps.forEachIndexed { idx, step ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = SafeEmerald,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(15.dp)
                            )
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodySmall,
                                color = SunlightInk
                            )
                        }
                    }
                }
            }

            // Detected Triage -> One-tap Mesh Broadcast
            if (message.detectedTriage != null && !message.suggestedBroadcast.isNullOrBlank()) {
                val triage = message.detectedTriage
                val btnColor = when (triage) {
                    TriageLevel.CRITICAL_SOS -> SosCrimson
                    TriageLevel.HIGH_MEDICAL -> MedicalOrange
                    else -> SafeEmerald
                }
                Button(
                    onClick = { onBroadcastClick(triage, message.suggestedBroadcast) },
                    colors = ButtonDefaults.buttonColors(containerColor = btnColor),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Broadcast ${triage.label} on Mesh",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Follow-up Chips
            if (message.followUps.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    message.followUps.forEach { followUp ->
                        StatusPill(
                            text = followUp,
                            containerColor = SafeBadgeBg,
                            contentColor = SafeBadgeText,
                            borderColor = SafeBadgeBorder,
                            modifier = Modifier.clickable { onFollowUpClick(followUp) }
                        )
                    }
                }
            }
        }
    }
}
