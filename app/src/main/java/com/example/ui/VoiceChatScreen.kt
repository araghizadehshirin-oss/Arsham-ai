package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.components.CosmicGlassCard
import com.example.ui.components.CosmicOrb
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicError
import com.example.ui.theme.CosmicSuccess
import com.example.ui.theme.NebulaMagenta
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.SpaceGlassBorder
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarMist
import com.example.ui.theme.StarMuted
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StarlightGold
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private const val TAG = "VoiceChatScreen"

private enum class VoicePhase(val label: String) {
    IDLE("برای شروع گفتگو روی گوی فضایی ضربه بزنید"),
    LISTENING("در حال شنیدن صدای شما..."),
    THINKING("آرشام در حال اندیشیدن..."),
    SPEAKING("آرشام در حال پاسخ صوتی...")
}

private fun cleanForSpeech(markdown: String): String {
    return markdown
        .replace(Regex("```[\\s\\S]*?```"), " ")
        .replace(Regex("[*_`#~>]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .take(1800)
}

@Composable
fun VoiceChatScreen(
    genState: TextGenState,
    onSendVoiceTurn: (transcript: String, languageTag: String, onReplyReady: (String) -> Unit) -> Unit,
    onResetVoiceState: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var phase by remember { mutableStateOf(VoicePhase.IDLE) }
    var continuousMode by remember { mutableStateOf(false) }
    var isMutedTts by remember { mutableStateOf(false) }
    var languageTag by remember { mutableStateOf("fa-IR") }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var userTranscript by remember { mutableStateOf("") }
    var lastAiReply by remember { mutableStateOf("") }
    var statusError by remember { mutableStateOf<String?>(null) }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val isRecognitionAvailable = remember {
        SpeechRecognizer.isRecognitionAvailable(context)
    }

    // Track current refs safely inside callbacks
    val continuousRef = remember { arrayOf(false) }
    continuousRef[0] = continuousMode
    val mutedRef = remember { arrayOf(false) }
    mutedRef[0] = isMutedTts
    val langRef = remember { arrayOf("fa-IR") }
    langRef[0] = languageTag

    var startListeningAction by remember { mutableStateOf<() -> Unit>({}) }

    // Text-to-Speech engine for two-way voice replies
    val ttsEngine = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val locale = Locale.forLanguageTag(langRef[0])
                val res = instance?.setLanguage(locale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    instance?.setLanguage(Locale.getDefault())
                }
                instance?.setSpeechRate(1.0f)
                instance?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post { phase = VoicePhase.SPEAKING }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            if (continuousRef[0]) {
                                phase = VoicePhase.IDLE
                                mainHandler.postDelayed({
                                    if (continuousRef[0]) startListeningAction()
                                }, 350L)
                            } else {
                                phase = VoicePhase.IDLE
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post { phase = VoicePhase.IDLE }
                    }
                })
            } else {
                Log.w(TAG, "TTS init failed: $status")
            }
        }
        instance
    }

    // SpeechRecognizer instance
    val speechRecognizer = remember {
        if (isRecognitionAvailable) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    val speakReply: (String) -> Unit = { rawText ->
        lastAiReply = rawText
        if (mutedRef[0]) {
            if (continuousRef[0]) {
                mainHandler.postDelayed({
                    if (continuousRef[0]) startListeningAction()
                }, 400L)
            } else {
                phase = VoicePhase.IDLE
            }
        } else {
            val targetLocale = Locale.forLanguageTag(langRef[0])
            val langResult = ttsEngine.setLanguage(targetLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                ttsEngine.setLanguage(Locale.getDefault())
            }
            val speakable = cleanForSpeech(rawText)
            if (speakable.isNotEmpty()) {
                phase = VoicePhase.SPEAKING
                val params = Bundle()
                ttsEngine.speak(speakable, TextToSpeech.QUEUE_FLUSH, params, "arsham_voice_${System.currentTimeMillis()}")
            } else {
                phase = VoicePhase.IDLE
            }
        }
    }

    val stopAll: () -> Unit = {
        continuousMode = false
        continuousRef[0] = false
        rmsLevel = 0f
        phase = VoicePhase.IDLE
        try {
            speechRecognizer?.cancel()
        } catch (_: Exception) {
        }
        try {
            ttsEngine.stop()
        } catch (_: Exception) {
        }
    }

    val beginListening: () -> Unit = {
        if (!hasAudioPermission) {
            statusError = "برای چت صوتی نیاز به اجازه دسترسی به میکروفون است."
        } else if (speechRecognizer == null) {
            statusError = "سرویس تشخیص گفتار روی این دستگاه نصب یا فعال نیست."
        } else {
            statusError = null
            try {
                ttsEngine.stop()
            } catch (_: Exception) {
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langRef[0])
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            try {
                speechRecognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        phase = VoicePhase.LISTENING
                        userTranscript = ""
                        statusError = null
                    }

                    override fun onBeginningOfSpeech() {
                        phase = VoicePhase.LISTENING
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        rmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        rmsLevel = 0f
                    }

                    override fun onError(error: Int) {
                        rmsLevel = 0f
                        val isNoMatch = error == SpeechRecognizer.ERROR_NO_MATCH ||
                            error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                        if (isNoMatch && continuousRef[0]) {
                            mainHandler.postDelayed({
                                if (continuousRef[0]) startListeningAction()
                            }, 300L)
                            return
                        }
                        statusError = when (error) {
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "اجازه استفاده از میکروفون داده نشده است."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "خطای شبکه در تشخیص گفتار. اتصال اینترنت را بررسی کنید."
                            SpeechRecognizer.ERROR_AUDIO -> "خطا در دریافت صدا از میکروفون."
                            SpeechRecognizer.ERROR_NO_MATCH -> "صدایی تشخیص داده نشد. دوباره تلاش کنید."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "پاسخ صوتی دریافت نشد."
                            else -> "تشخیص گفتار متوقف شد (کد $error)."
                        }
                        phase = VoicePhase.IDLE
                        if (!isNoMatch) {
                            continuousMode = false
                            continuousRef[0] = false
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        rmsLevel = 0f
                        val spoken = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                            .trim()
                        if (spoken.isNotEmpty()) {
                            userTranscript = spoken
                            phase = VoicePhase.THINKING
                            onSendVoiceTurn(spoken, langRef[0]) { reply ->
                                speakReply(reply)
                            }
                        } else if (continuousRef[0]) {
                            mainHandler.postDelayed({
                                if (continuousRef[0]) startListeningAction()
                            }, 300L)
                        } else {
                            phase = VoicePhase.IDLE
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) userTranscript = partial
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
                speechRecognizer.startListening(intent)
                phase = VoicePhase.LISTENING
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start listening", e)
                statusError = e.localizedMessage ?: "امکان فعال‌سازی میکروفون وجود ندارد."
                phase = VoicePhase.IDLE
            }
        }
    }
    startListeningAction = beginListening

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            continuousMode = true
            continuousRef[0] = true
            beginListening()
        } else {
            statusError = "برای شروع مکالمه صوتی، دسترسی میکروفون لازم است."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mainHandler.removeCallbacksAndMessages(null)
            try {
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            }
            try {
                ttsEngine.stop()
                ttsEngine.shutdown()
            } catch (_: Exception) {
            }
            onResetVoiceState()
        }
    }

    // Sync AI error state visibly
    val activeError = statusError ?: (genState as? TextGenState.Error)?.message
    val displayAiText = when (genState) {
        is TextGenState.Streaming -> genState.text
        is TextGenState.Success -> genState.text
        else -> lastAiReply
    }

    LaunchedEffect(genState) {
        if (genState is TextGenState.Error && phase == VoicePhase.THINKING) {
            phase = VoicePhase.IDLE
        }
    }

    val effectivePhase = when {
        genState is TextGenState.Loading || genState is TextGenState.Streaming -> VoicePhase.THINKING
        else -> phase
    }

    val toggleConversation: () -> Unit = {
        if (continuousMode || phase != VoicePhase.IDLE) {
            stopAll()
        } else if (!hasAudioPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            continuousMode = true
            continuousRef[0] = true
            beginListening()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header Badge & Language Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = CosmicCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CosmicCyan.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, tint = CosmicCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("گفتگوی صوتی زنده", style = MaterialTheme.typography.labelMedium, color = CosmicCyan)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = languageTag == "fa-IR",
                    onClick = { languageTag = "fa-IR" },
                    label = { Text("فارسی") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NebulaViolet.copy(alpha = 0.30f),
                        selectedLabelColor = StarWhite,
                        labelColor = StarMist
                    )
                )
                FilterChip(
                    selected = languageTag == "en-US",
                    onClick = { languageTag = "en-US" },
                    label = { Text("EN") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NebulaViolet.copy(alpha = 0.30f),
                        selectedLabelColor = StarWhite,
                        labelColor = StarMist
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Main Cosmic Graphical Voice Visualizer
        CosmicVoiceOrbVisualizer(
            phase = effectivePhase,
            rmsLevel = rmsLevel,
            onClick = toggleConversation,
            modifier = Modifier
                .size(270.dp)
                .testTag("voice_cosmic_orb")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Live Phase Status
        Text(
            text = effectivePhase.label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = when (effectivePhase) {
                VoicePhase.LISTENING -> CosmicCyan
                VoicePhase.THINKING -> StarlightGold
                VoicePhase.SPEAKING -> NebulaMagenta
                VoicePhase.IDLE -> StarMist
            },
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Dynamic Cosmic Waveform Bars
        CosmicWaveformBars(
            phase = effectivePhase,
            rmsLevel = rmsLevel,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 24.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Primary Voice Controls Row (all >= 48.dp touch targets)
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mute / Unmute AI Voice
            Surface(
                shape = CircleShape,
                color = SpaceSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, if (isMutedTts) CosmicError.copy(alpha = 0.5f) else SpaceGlassBorder),
                modifier = Modifier.size(56.dp)
            ) {
                IconButton(
                    onClick = {
                        isMutedTts = !isMutedTts
                        if (isMutedTts) {
                            try {
                                ttsEngine.stop()
                            } catch (_: Exception) {
                            }
                        }
                    },
                    modifier = Modifier.testTag("voice_mute_button")
                ) {
                    Icon(
                        imageVector = if (isMutedTts) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isMutedTts) "فعال کردن صدای آرشام" else "بی‌صدا کردن آرشام",
                        tint = if (isMutedTts) CosmicError else CosmicCyan
                    )
                }
            }

            // Main Start/Stop Two-Way Voice Button
            val isActive = continuousMode || effectivePhase != VoicePhase.IDLE
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(
                        if (isActive) {
                            Brush.linearGradient(listOf(CosmicError, NebulaMagenta))
                        } else {
                            Brush.linearGradient(listOf(CosmicCyan, NebulaViolet))
                        }
                    )
                    .clickable(onClick = toggleConversation)
                    .testTag("voice_toggle_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isActive) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = if (isActive) "پایان مکالمه صوتی" else "شروع مکالمه صوتی دو طرفه",
                    tint = SpaceVoid,
                    modifier = Modifier.size(34.dp)
                )
            }

            // Single-turn Push-to-Speak
            Surface(
                shape = CircleShape,
                color = SpaceSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, SpaceGlassBorder),
                modifier = Modifier.size(56.dp)
            ) {
                IconButton(
                    onClick = {
                        if (!hasAudioPermission) {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else if (phase == VoicePhase.LISTENING) {
                            try {
                                speechRecognizer?.stopListening()
                            } catch (_: Exception) {
                            }
                        } else {
                            continuousMode = false
                            continuousRef[0] = false
                            beginListening()
                        }
                    },
                    modifier = Modifier.testTag("voice_single_turn_button")
                ) {
                    Icon(
                        imageVector = if (phase == VoicePhase.LISTENING) Icons.Default.MicOff else Icons.Default.GraphicEq,
                        contentDescription = "تک نوبت صحبت",
                        tint = StarWhite
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Error card (if any)
        if (!activeError.isNullOrBlank()) {
            CosmicGlassCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = CosmicError.copy(alpha = 0.14f),
                borderColor = CosmicError.copy(alpha = 0.55f)
            ) {
                Text(
                    text = activeError,
                    style = MaterialTheme.typography.bodySmall,
                    color = CosmicError,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // User live transcript card
        if (userTranscript.isNotBlank()) {
            CosmicGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = CosmicCyan.copy(alpha = 0.35f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("شما گفتید:", style = MaterialTheme.typography.labelSmall, color = CosmicCyan)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(userTranscript, style = MaterialTheme.typography.bodyMedium, color = StarWhite)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // AI reply card
        if (displayAiText.isNotBlank()) {
            CosmicGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = NebulaViolet.copy(alpha = 0.45f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (genState is TextGenState.Streaming) "آرشام AI (در حال پاسخ...):" else "پاسخ آرشام AI:",
                        style = MaterialTheme.typography.labelSmall,
                        color = NebulaViolet
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(displayAiText, style = MaterialTheme.typography.bodyMedium, color = StarWhite)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (userTranscript.isBlank() && displayAiText.isBlank() && activeError.isNullOrBlank()) {
            CosmicGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "با لمس دکمه میکروفون، مکالمه پیوسته و دو طرفه آغاز می‌شود؛ پس از پایان پاسخ صوتی آرشام، میکروفون دوباره به‌صورت خودکار برای سوال بعدی شما فعال می‌گردد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StarMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
    }
}

@Composable
private fun CosmicVoiceOrbVisualizer(
    phase: VoicePhase,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "cosmicVoice")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )
    val fastSpin by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fastSpin"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val primaryGlow = when (phase) {
        VoicePhase.LISTENING -> CosmicCyan
        VoicePhase.THINKING -> StarlightGold
        VoicePhase.SPEAKING -> NebulaMagenta
        VoicePhase.IDLE -> NebulaViolet
    }
    val secondaryGlow = when (phase) {
        VoicePhase.LISTENING -> CosmicSuccess
        VoicePhase.THINKING -> CosmicCyan
        VoicePhase.SPEAKING -> CosmicCyan
        VoicePhase.IDLE -> CosmicCyan
    }

    val boost = when (phase) {
        VoicePhase.LISTENING -> 0.10f + rmsLevel * 0.25f
        VoicePhase.SPEAKING -> 0.12f + pulse * 0.14f
        VoicePhase.THINKING -> 0.08f + pulse * 0.08f
        VoicePhase.IDLE -> pulse * 0.06f
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension / 2f

            // Outer radial nebula aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.36f + boost * 0.4f),
                        secondaryGlow.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * (0.95f + boost * 0.12f)
                ),
                radius = baseRadius,
                center = center
            )

            // Reactive energy rings
            drawCircle(
                color = primaryGlow.copy(alpha = 0.28f + boost * 0.5f),
                radius = baseRadius * (0.64f + boost * 0.52f),
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = secondaryGlow.copy(alpha = 0.22f + pulse * 0.25f),
                radius = baseRadius * (0.76f + pulse * 0.08f),
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Rotating dashed outer orbital ring
            rotate(degrees = orbitAngle, pivot = center) {
                drawCircle(
                    color = primaryGlow.copy(alpha = 0.6f),
                    radius = baseRadius * 0.86f,
                    center = center,
                    style = Stroke(
                        width = 1.8.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
                    )
                )
                // Orbiting satellite star
                drawCircle(
                    color = StarWhite,
                    radius = 4.dp.toPx(),
                    center = Offset(center.x + baseRadius * 0.86f, center.y)
                )
                drawCircle(
                    color = primaryGlow,
                    radius = 7.dp.toPx(),
                    center = Offset(center.x + baseRadius * 0.86f, center.y),
                    alpha = 0.45f
                )
            }

            // Counter-rotating glowing energy arcs
            rotate(degrees = if (phase == VoicePhase.THINKING) fastSpin * 2f else fastSpin, pivot = center) {
                val arcSize = Size(baseRadius * 1.44f, baseRadius * 1.44f)
                val topLeft = Offset(center.x - arcSize.width / 2f, center.y - arcSize.height / 2f)
                drawArc(
                    color = secondaryGlow.copy(alpha = 0.85f),
                    startAngle = 0f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = primaryGlow.copy(alpha = 0.85f),
                    startAngle = 180f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Core Glowing Cosmic Orb Image scaled subtly with voice energy
        CosmicOrb(
            size = (138 + boost * 42f).dp,
            contentDescription = "گوی صوتی فضایی آرشام"
        )
    }
}

@Composable
private fun CosmicWaveformBars(
    phase: VoicePhase,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "waveBars")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    val barColorStart = when (phase) {
        VoicePhase.LISTENING -> CosmicCyan
        VoicePhase.THINKING -> StarlightGold
        VoicePhase.SPEAKING -> NebulaMagenta
        VoicePhase.IDLE -> NebulaViolet
    }
    val barColorEnd = when (phase) {
        VoicePhase.LISTENING -> CosmicSuccess
        VoicePhase.THINKING -> CosmicCyan
        VoicePhase.SPEAKING -> CosmicCyan
        VoicePhase.IDLE -> CosmicCyan
    }

    Canvas(modifier = modifier) {
        val barCount = 28
        val spacing = 4.dp.toPx()
        val totalSpacing = spacing * (barCount - 1)
        val barWidth = ((size.width - totalSpacing) / barCount).coerceAtLeast(2f)
        val centerY = size.height / 2f
        val maxBarHeight = size.height * 0.92f

        for (i in 0 until barCount) {
            val distFromCenter = abs(i - (barCount - 1) / 2f) / (barCount / 2f)
            val envelope = 1f - distFromCenter * 0.65f
            val wave = (sin(wavePhase * 1.8f + i * 0.55f) + 1f) / 2f
            val amp = when (phase) {
                VoicePhase.LISTENING -> (0.20f + rmsLevel * 0.78f * wave) * envelope
                VoicePhase.SPEAKING -> (0.24f + 0.70f * wave) * envelope
                VoicePhase.THINKING -> (0.18f + 0.42f * wave) * envelope
                VoicePhase.IDLE -> (0.12f + 0.14f * wave) * envelope
            }
            val barHeight = (maxBarHeight * amp).coerceAtLeast(6f)
            val x = i * (barWidth + spacing)
            val top = centerY - barHeight / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(barColorStart, barColorEnd)),
                topLeft = Offset(x, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                alpha = if (phase == VoicePhase.IDLE) 0.55f else 0.95f
            )
        }
    }
}
