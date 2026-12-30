package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ChatMessage
import com.example.ui.components.CosmicGlassCard
import com.example.ui.components.CosmicOrb
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.formatTimestamp
import com.example.ui.components.rememberTtsSpeaker
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicError
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.SpaceGlass
import com.example.ui.theme.SpaceGlassBorder
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.SpaceSurfaceElevated
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarMist
import com.example.ui.theme.StarMuted
import com.example.ui.theme.StarWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    messages: List<ChatMessage>,
    genState: TextGenState,
    onSend: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val speakText = rememberTtsSpeaker()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val isBusy = genState is TextGenState.Loading || genState is TextGenState.Streaming
    val streamingText = (genState as? TextGenState.Streaming)?.text

    LaunchedEffect(messages.size, streamingText?.length) {
        val total = messages.size + (if (isBusy) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (messages.isEmpty() && !isBusy) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.widthIn(max = 460.dp)
                ) {
                    CosmicOrb(size = 128.dp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "سلام! من آرشام AI هستم",
                        style = MaterialTheme.typography.headlineSmall,
                        color = StarWhite,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "هر سوالی در ذهن داری بپرس؛ از نجوم و برنامه‌نویسی تا شعر، داستان و ایده‌پردازی!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StarMist,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    val suggestions = listOf(
                        "راز سیاه‌چاله‌ها را ساده توضیح بده",
                        "یک داستان کوتاه علمی‌تخیلی بنویس",
                        "برنامه مطالعه روزانه حرفه‌ای بده",
                        "یک کد پایتون برای ماشین‌حساب بنویس"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggestions.forEach { prompt ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SpaceGlass,
                                border = BorderStroke(1.dp, SpaceGlassBorder),
                                modifier = Modifier.clickable { onSend(prompt) }
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CosmicCyan,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id.ifEmpty { "${it.role}_${it.createdAt}_${it.content.hashCode()}" } }) { msg ->
                    ChatBubble(
                        message = msg,
                        onCopy = { copyTextToClipboard(context, msg.content) },
                        onSpeak = { speakText(msg.content) }
                    )
                }
                if (genState is TextGenState.Loading) {
                    item(key = "loading_bubble") {
                        AiTypingBubble()
                    }
                } else if (genState is TextGenState.Streaming) {
                    item(key = "streaming_bubble") {
                        ChatBubble(
                            message = ChatMessage(role = "model", content = genState.text),
                            isStreaming = true,
                            onCopy = { copyTextToClipboard(context, genState.text) },
                            onSpeak = { speakText(genState.text) }
                        )
                    }
                }
            }
        }

        if (genState is TextGenState.Error) {
            CosmicGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                backgroundColor = CosmicError.copy(alpha = 0.16f),
                borderColor = CosmicError.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = genState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = CosmicError,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismissError) {
                        Icon(Icons.Default.Close, contentDescription = "بستن خطا", tint = CosmicError)
                    }
                }
            }
        }

        // Bottom composer bar
        Surface(
            color = SpaceSurface.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, SpaceGlassBorder),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("سوال خود را از آرشام بپرسید...", color = StarMuted) },
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                        focusedTextColor = StarWhite,
                        unfocusedTextColor = StarWhite,
                        cursorColor = CosmicCyan
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field")
                )
                Spacer(modifier = Modifier.width(6.dp))
                val canSend = inputText.isNotBlank() && !isBusy
                Box(
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (canSend) {
                                Brush.linearGradient(listOf(CosmicCyan, NebulaViolet))
                            } else {
                                Brush.linearGradient(listOf(SpaceSurfaceElevated, SpaceSurfaceElevated))
                            }
                        )
                        .clickable(enabled = canSend) {
                            val toSend = inputText
                            inputText = ""
                            onSend(toSend)
                        }
                        .testTag("chat_send_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = CosmicCyan,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "ارسال پیام",
                            tint = if (canSend) SpaceVoid else StarMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    isStreaming: Boolean = false,
    onCopy: () -> Unit,
    onSpeak: () -> Unit
) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.Start else Arrangement.End
    ) {
        if (isUser) {
            Box(
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 6.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(CosmicCyan.copy(alpha = 0.25f), NebulaViolet.copy(alpha = 0.30f))
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = StarWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatTimestamp(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = StarMist.copy(alpha = 0.7f)
                    )
                }
            }
        } else {
            CosmicGlassCard(
                modifier = Modifier.widthIn(max = 330.dp),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp),
                backgroundColor = SpaceSurface.copy(alpha = 0.85f),
                borderColor = CosmicCyan.copy(alpha = 0.28f)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = CosmicCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isStreaming) "آرشام AI در حال نوشتن..." else "آرشام AI",
                            style = MaterialTheme.typography.labelSmall,
                            color = CosmicCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = StarWhite
                    )
                    if (!isStreaming) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatTimestamp(message.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = StarMuted
                            )
                            Row {
                                IconButton(onClick = onSpeak) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "پخش صوتی پاسخ",
                                        tint = StarMist,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = onCopy) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = "کپی متن پاسخ",
                                        tint = StarMist,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiTypingBubble() {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        CosmicGlassCard(
            backgroundColor = SpaceSurface.copy(alpha = 0.85f),
            borderColor = NebulaViolet.copy(alpha = 0.4f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = CosmicCyan,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "آرشام در حال اندیشیدن در کهکشان...",
                    style = MaterialTheme.typography.bodySmall,
                    color = StarMist
                )
            }
        }
    }
}
