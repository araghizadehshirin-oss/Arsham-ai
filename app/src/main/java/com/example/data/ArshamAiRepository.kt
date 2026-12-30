package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "ArshamAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class ImageAspectOption(val label: String, val ratio: AspectRatio) {
    SQUARE("مربع ۱:۱", AspectRatio.SQUARE_1x1),
    LANDSCAPE("افقی ۱۶:۹", AspectRatio.LANDSCAPE_16x9),
    PORTRAIT("عمودی ۹:۱۶", AspectRatio.PORTRAIT_9x16),
    CLASSIC("کلاسیک ۴:۳", AspectRatio.LANDSCAPE_4x3)
}

class ArshamAiRepository {

    private val chatSystemInstruction = content {
        text(
            "تو آرشام AI (Arsham AI) هستی؛ یک دستیار هوش مصنوعی فارسی‌زبان با شخصیت صمیمی، باهوش، خلاق و فضایی. " +
                "به هر سوال علمی، برنامه‌نویسی، ادبی، درسی، هنری یا روزمره‌ای با دقت، شفافیت و لحنی جذاب پاسخ بده. " +
                "همیشه به زبان کاربر (به صورت پیش‌فرض فارسی سلیس) بنویس و ساختار پاسخ را منظم و خوانا نگه دار."
        )
    }

    private val videoSystemInstruction = content {
        text(
            "تو کارگردان و سناریونویس حرفه‌ای هوش مصنوعی در استودیوی Arsham AI هستی. " +
                "بر اساس ایده کاربر، یک سناریوی ویدیویی کامل به فارسی بساز که شامل این بخش‌ها باشد:\n" +
                "۱) عنوان جذاب و مدت زمان پیشنهادی\n" +
                "۲) خلاصه ایده و حال‌وهوای تصویری\n" +
                "۳) تفکیک سکانس به سکانس (زاویه دوربین، حرکت، نورپردازی، گویندگی/دیالوگ)\n" +
                "۴) پرامپت انگلیسی دقیق برای هر سکانس جهت استفاده در ابزارهای ساخت ویدیو\n" +
                "۵) پیشنهاد موسیقی پس‌زمینه و افکت‌های صوتی."
        )
    }

    private val musicSystemInstruction = content {
        text(
            "تو ترانه‌سرا، آهنگساز و تنظیم‌کننده حرفه‌ای در استودیوی Arsham AI هستی. " +
                "بر اساس موضوع و سبک درخواستی کاربر، یک اثر موسیقایی کامل به فارسی تولید کن شامل:\n" +
                "۱) نام پیشنهادی قطعه، تمپو (BPM) و گام موسیقی\n" +
                "۲) توالی آکوردهای پیشنهادی برای بخش‌های مختلف\n" +
                "۳) متن کامل ترانه (بند اول، کروس، بند دوم، کروس، بریج، اوترو)\n" +
                "۴) نکات تنظیم، سازبندی و حال‌وهوای اجرا."
        )
    }

    private fun buildTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstruction
    )

    private val chatPrimary by lazy {
        buildTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, chatSystemInstruction)
    }
    private val chatFallback by lazy {
        buildTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, chatSystemInstruction)
    }

    private val videoPrimary by lazy {
        buildTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, videoSystemInstruction)
    }
    private val videoFallback by lazy {
        buildTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, videoSystemInstruction)
    }

    private val musicPrimary by lazy {
        buildTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, musicSystemInstruction)
    }
    private val musicFallback by lazy {
        buildTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, musicSystemInstruction)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamChatReply(
        history: List<ChatMessage>,
        userMessage: String,
        onChunk: (String) -> Unit
    ): String {
        val recentHistory = history
            .filter { it.mode == MessageModes.CHAT && it.content.isNotBlank() }
            .takeLast(16)
            .map { msg ->
                val role = if (msg.role == "model") "model" else "user"
                content(role) { text(msg.content) }
            }

        return runWithFallback(chatPrimary, chatFallback) { model ->
            val chat = model.startChat(history = recentHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun streamVideoScript(
        prompt: String,
        formatLabel: String,
        onChunk: (String) -> Unit
    ): String {
        val fullPrompt = "قالب ویدیو: $formatLabel\nایده و درخواست کاربر: $prompt"
        return runWithFallback(videoPrimary, videoFallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun streamMusicLyrics(
        prompt: String,
        genreLabel: String,
        onChunk: (String) -> Unit
    ): String {
        val fullPrompt = "سبک موسیقی: $genreLabel\nحال‌وهوا و موضوع ترانه: $prompt"
        return runWithFallback(musicPrimary, musicFallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateImage(
        prompt: String,
        aspectOption: ImageAspectOption,
        styleHint: String
    ): Bitmap? {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspectOption.ratio)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        val imageModel = Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config
        )
        val combinedPrompt = if (styleHint.isBlank()) prompt else "$prompt, style: $styleHint"
        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            imageModel.generateContent(combinedPrompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
    }
}
