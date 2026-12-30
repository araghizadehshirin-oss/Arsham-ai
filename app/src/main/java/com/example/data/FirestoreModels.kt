package com.example.data

import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val nationalId: String = "",
    val phoneNumber: String = "",
    val privacyAccepted: Boolean = false,
    val totalMessages: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val mode: String = "chat",
    val content: String = "",
    val meta: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

object MessageModes {
    const val CHAT = "chat"
    const val IMAGE = "image"
    const val VIDEO_SCRIPT = "video_script"
    const val MUSIC_LYRICS = "music_lyrics"

    fun persianLabel(mode: String): String = when (mode) {
        CHAT -> "چت هوشمند"
        IMAGE -> "ساخت تصویر"
        VIDEO_SCRIPT -> "سناریوی ویدیو"
        MUSIC_LYRICS -> "آهنگ و ترانه"
        else -> "نامشخص"
    }
}

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = FirebaseAuth.getInstance().currentUser
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

object ValidationUtils {
    private val phoneRegex = Regex("^\\+?[0-9]{10,15}$")
    private val nationalIdRegex = Regex("^[0-9]{10}$")

    /** Convert Persian (۰-۹) and Arabic (٠-٩) digits to ASCII digits (0-9). */
    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append((ch - '۰').toString())
                in '٠'..'٩' -> sb.append((ch - '٠').toString())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun cleanPhone(raw: String): String {
        return normalizeDigits(raw).trim().replace(" ", "").replace("-", "")
    }

    fun cleanNationalId(raw: String): String {
        return normalizeDigits(raw).trim().replace(" ", "").replace("-", "")
    }

    fun isValidIranianNationalId(code: String): Boolean {
        if (!nationalIdRegex.matches(code)) return false
        if (code.all { it == code[0] }) return false
        val check = code[9].digitToInt()
        val sum = (0..8).sumOf { i -> code[i].digitToInt() * (10 - i) }
        val remainder = sum % 11
        return if (remainder < 2) check == remainder else check == (11 - remainder)
    }

    fun isValidPhone(phone: String): Boolean = phoneRegex.matches(phone)
}
