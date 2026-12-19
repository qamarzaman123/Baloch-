package com.example.model

enum class ListeningState {
    IDLE,
    STANDBY_WAKE_WORD,
    ACTIVE_COMMAND,
    PROCESSING
}

enum class RecognitionLanguage(
    val code: String,
    val label: String,
    val shortLabel: String
) {
    ROMAN_URDU_EN(code = "en-PK", label = "Roman Urdu / English", shortLabel = "Roman Urdu"),
    URDU_PK(code = "ur-PK", label = "اردو (Pakistan)", shortLabel = "اردو"),
    ENGLISH_US(code = "en-US", label = "English (US)", shortLabel = "English");

    companion object {
        fun fromCode(code: String?): RecognitionLanguage =
            entries.firstOrNull { it.code == code } ?: ROMAN_URDU_EN
    }
}

sealed interface VoiceCommand {
    data object WakeWord : VoiceCommand

    data class OpenApp(
        val appName: String,
        val rawText: String
    ) : VoiceCommand

    data class WhatsAppMessage(
        val contactName: String,
        val message: String,
        val rawText: String
    ) : VoiceCommand

    data class WhatsAppCall(
        val contactName: String,
        val isVideo: Boolean = false,
        val rawText: String
    ) : VoiceCommand

    data class PhoneCall(
        val contactName: String,
        val rawText: String
    ) : VoiceCommand

    data class Unknown(
        val rawText: String
    ) : VoiceCommand
}

sealed class PendingAutomation(
    val expiresAtMs: Long,
    val contactName: String
) {
    class SendWhatsAppMessage(
        contactName: String,
        val message: String,
        expiresAtMs: Long
    ) : PendingAutomation(expiresAtMs, contactName)

    class ClickWhatsAppCall(
        contactName: String,
        val isVideo: Boolean,
        expiresAtMs: Long
    ) : PendingAutomation(expiresAtMs, contactName)

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean = nowMs > expiresAtMs
}

data class ActionResult(
    val success: Boolean,
    val summary: String,
    val category: String,
    val needsSetupHint: Boolean = false
)

data class CommandEvent(
    val spokenText: String,
    val actionText: String,
    val category: String,
    val success: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)

data class PermissionSnapshot(
    val recordAudio: Boolean = false,
    val readContacts: Boolean = false,
    val callPhone: Boolean = false,
    val postNotifications: Boolean = true,
    val accessibilityEnabled: Boolean = false
) {
    val allGranted: Boolean
        get() = recordAudio && readContacts && callPhone && postNotifications && accessibilityEnabled

    val grantedCount: Int
        get() = listOf(
            recordAudio,
            readContacts,
            callPhone,
            postNotifications,
            accessibilityEnabled
        ).count { it }

    val totalCount: Int = 5
}
