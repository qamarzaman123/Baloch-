package com.example.engine

import com.example.model.VoiceCommand

/**
 * Deterministic voice command parser supporting Roman Urdu, Urdu script, and English.
 * Handles wake word detection ("Hello Boss") and single-breath wake+command utterances.
 */
object VoiceCommandParser {

    private val wakeWordPatterns = listOf(
        Regex("""^\s*(?:hello|hey|hi|ok|okay|salam|salaam|assalam(?:\s*o\s*alaikum)?|assalamu\s*alaikum|ya)\s+boss[\s,!.:;]*""", RegexOption.IGNORE_CASE),
        Regex("""^\s*boss\s+(?:suno|sunain|listen)[\s,!.:;]*""", RegexOption.IGNORE_CASE),
        Regex("""^\s*(?:ہیلو|ہائے|سلام|اوکے|اے)\s*باس[\s,!.:،۔]*"""),
        Regex("""^\s*باس\s*(?:سنو|سنیں)?[\s,!.:،۔]*""")
    )

    private val inlineWakeCheck = listOf(
        "hello boss",
        "hey boss",
        "hi boss",
        "ok boss",
        "salam boss",
        "salaam boss",
        "halo boss",
        "helo boss",
        "boss suno",
        "ہیلو باس",
        "سلام باس",
        "باس سنو"
    )

    // WhatsApp message patterns (checked BEFORE WhatsApp Call & OpenApp)
    private val waMessagePatterns = listOf(
        // "Rehan ko WhatsApp par message karo, aaj me nahi aaunga"
        Regex(
            """^(.+?)\s+ko\s+(?:whats\s*app|what's\s*app|watsap|wsap)\s+(?:par|pe|per|mein|me|py)?\s*(?:message|msg|sms|likho|likh\s*do|bhejo|send)?\s*(?:karo|kar\s*do|bhejo|bhej\s*do|likho|likh\s*do|send\s*karo|type\s*karo)?[\s,:;\-]*?(?:ke|kay|k|saying|that)?[\s,:;\-]+(.+)$""",
            RegexOption.IGNORE_CASE
        ),
        // "WhatsApp par Rehan ko message karo aaj me nahi aaunga"
        Regex(
            """^(?:whats\s*app|what's\s*app|watsap|wsap)\s+(?:par|pe|per|mein|me|py)\s+(.+?)\s+ko\s+(?:message|msg|sms)\s*(?:karo|kar\s*do|bhejo|bhej\s*do|likho|likh\s*do|send\s*karo)?[\s,:;\-]*?(?:ke|kay|k|saying|that)?[\s,:;\-]+(.+)$""",
            RegexOption.IGNORE_CASE
        ),
        // "Rehan ko message karo WhatsApp par, aaj me nahi aaunga"
        Regex(
            """^(.+?)\s+ko\s+(?:message|msg|sms)\s*(?:karo|kar\s*do|bhejo|bhej\s*do)\s+(?:whats\s*app|what's\s*app|watsap|wsap)\s*(?:par|pe|per|mein|me|py)?[\s,:;\-]*?(?:ke|kay|k|saying|that)?[\s,:;\-]+(.+)$""",
            RegexOption.IGNORE_CASE
        ),
        // "send whatsapp message to Rehan saying I am late"
        Regex(
            """^(?:send\s+(?:a\s+)?)?(?:whats\s*app|what's\s*app|watsap)\s+(?:message|msg|text)\s+to\s+(.+?)\s+(?:saying|that|text|message)?[\s,:;\-]+(.+)$""",
            RegexOption.IGNORE_CASE
        ),
        // "message Rehan on whatsapp I am late"
        Regex(
            """^(?:send\s+(?:a\s+)?)?(?:message|msg|text)\s+to\s+(.+?)\s+on\s+(?:whats\s*app|what's\s*app|watsap)[\s,:;\-]*(?:saying|that)?[\s,:;\-]*(.+)$""",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            """^(?:message|msg|text)\s+(.+?)\s+on\s+(?:whats\s*app|what's\s*app|watsap)[\s,:;\-]*(?:saying|that)?[\s,:;\-]+(.+)$""",
            RegexOption.IGNORE_CASE
        ),
        // Urdu: "ریحان کو واٹس ایپ پر میسج کرو آج میں نہیں آؤں گا"
        Regex(
            """^(.+?)\s+کو\s+(?:واٹس\s*ایپ|واٹسایپ)\s*(?:پر|پہ|میں)?\s*(?:میسج|پیغام)\s*(?:کرو|بھیجو|لکھو|کر\s*دو|بھیج\s*دو)[\s,:;،۔\-]*(?:کہ)?[\s,:;،۔\-]*(.+)$"""
        ),
        // Urdu: "واٹس ایپ پر ریحان کو میسج کرو ..."
        Regex(
            """^(?:واٹس\s*ایپ|واٹسایپ)\s*(?:پر|پہ|میں)\s+(.+?)\s+کو\s*(?:میسج|پیغام)\s*(?:کرو|بھیجو|لکھو|کر\s*دو|بھیج\s*دو)[\s,:;،۔\-]*(?:کہ)?[\s,:;،۔\-]*(.+)$"""
        )
    )

    // Simple WhatsApp message fallback (when there's a comma or no "ke")
    private val waSimpleMessageRegex = Regex(
        """^(.+?)\s+ko\s+(?:whats\s*app|what's\s*app|watsap)\s+(?:par|pe|per|mein|me|py)?\s*(?:message|msg|likho|bhejo)\s*(?:karo|kar\s*do|bhejo|bhej\s*do)?\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )

    // WhatsApp Call patterns (checked BEFORE normal PhoneCall)
    private val waCallPatterns = listOf(
        // "Ammi ko WhatsApp call karo" / "Ammi ko WhatsApp video call karo"
        Regex(
            """^(.+?)\s+ko\s+(?:whats\s*app|what's\s*app|watsap|wsap)\s*(?:par|pe|per|py)?\s*(video\s+)?(?:call|kol|cal)\s*(?:karo|kar\s*do|lagao|laga\s*do|milao|mila\s*do)?$""",
            RegexOption.IGNORE_CASE
        ),
        // "WhatsApp par Ammi ko call karo"
        Regex(
            """^(?:whats\s*app|what's\s*app|watsap|wsap)\s+(?:par|pe|per|py)\s+(.+?)\s+ko\s+(video\s+)?(?:call|kol|cal)\s*(?:karo|kar\s*do|lagao|laga\s*do|milao|mila\s*do)?$""",
            RegexOption.IGNORE_CASE
        ),
        // "WhatsApp call Ammi" / "WhatsApp video call Ammi"
        Regex(
            """^(?:whats\s*app|what's\s*app|watsap)\s+(video\s+)?(?:call|kol|cal)\s+(?:to\s+)?(.+?)$""",
            RegexOption.IGNORE_CASE
        ),
        // "call Ammi on WhatsApp" / "video call Ammi on WhatsApp"
        Regex(
            """^(video\s+)?(?:call|kol|cal)\s+(?:to\s+)?(.+?)\s+on\s+(?:whats\s*app|what's\s*app|watsap)$""",
            RegexOption.IGNORE_CASE
        ),
        // Urdu: "امی کو واٹس ایپ کال کرو" / "امی کو واٹس ایپ ویڈیو کال کرو"
        Regex(
            """^(.+?)\s+کو\s+(?:واٹس\s*ایپ|واٹسایپ)\s*(?:پر|پہ)?\s*(ویڈیو\s*)?کال\s*(?:کرو|لگاؤ|ملاؤ|کر\s*دو|لگا\s*دو)?$"""
        )
    )

    // Standard Phone Call patterns
    private val phoneCallPatterns = listOf(
        // "Rehan ko call karo" / "Rehan ko phone lagao"
        Regex(
            """^(.+?)\s+ko\s+(?:call|kol|cal|phone|fon|number)\s*(?:karo|kar\s*do|lagao|laga\s*do|milao|mila\s*do|dial\s*karo)$""",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            """^(.+?)\s+ko\s+(?:call|kol|phone)$""",
            RegexOption.IGNORE_CASE
        ),
        // "call lagao Rehan ko"
        Regex(
            """^(?:call|phone)\s+(?:lagao|karo|milao)\s+(.+?)\s*(?:ko)?$""",
            RegexOption.IGNORE_CASE
        ),
        // English: "call Rehan" / "dial 03001234567" / "phone Ammi"
        Regex(
            """^(?:call|phone|dial)\s+(?:to\s+)?(.+)$""",
            RegexOption.IGNORE_CASE
        ),
        // Urdu: "ریحان کو کال کرو"
        Regex(
            """^(.+?)\s+کو\s+(?:کال|فون)\s*(?:کرو|لگاؤ|ملاؤ|کر\s*دو|لگا\s*دو)?$"""
        )
    )

    // Open App patterns
    private val openAppPatterns = listOf(
        // "WhatsApp kholo" / "TikTok khol do" / "YouTube chalao" / "Facebook open karo"
        Regex(
            """^(.+?)\s+(?:kholo|khol\s*do|kholen|khol|khul\s*do|open\s*karo|open\s*kar\s*do|chalao|chala\s*do|start\s*karo|launch\s*karo)$""",
            RegexOption.IGNORE_CASE
        ),
        // "open WhatsApp" / "launch TikTok" / "kholo YouTube"
        Regex(
            """^(?:open|launch|start|kholo|chalao)\s+(?:the\s+|app\s+)?(.+?)(?:\s+app)?$""",
            RegexOption.IGNORE_CASE
        ),
        // Urdu: "واٹس ایپ کھولو" / "یوٹیوب کھولو" / "ٹک ٹاک چلاؤ"
        Regex(
            """^(.+?)\s+(?:کھولو|کھولیں|کھول\s*دو|چلاؤ|چلا\s*دو|اوپن\s*کرو)$"""
        ),
        Regex(
            """^(?:کھولو|اوپن\s*کرو)\s+(.+)$"""
        )
    )

    fun containsWakeWord(rawText: String): Boolean {
        val normalized = normalize(rawText).lowercase()
        if (normalized.isBlank()) return false
        return inlineWakeCheck.any { normalized.contains(it) } ||
            wakeWordPatterns.any { it.containsMatchIn(normalized) }
    }

    fun stripWakeWord(rawText: String): String {
        var text = normalize(rawText)
        for (pattern in wakeWordPatterns) {
            val match = pattern.find(text)
            if (match != null) {
                text = text.removeRange(match.range).trim()
                break
            }
        }
        return text.trimStart(',', '.', '!', ':', ';', '-', '،', '۔', ' ')
    }

    fun parse(rawText: String, stripWakePrefix: Boolean = true): VoiceCommand {
        val cleaned = normalize(rawText)
        if (cleaned.isBlank()) return VoiceCommand.Unknown(rawText)

        val hadWakeWord = containsWakeWord(cleaned)
        val body = if (stripWakePrefix && hadWakeWord) {
            stripWakeWord(cleaned)
        } else {
            cleaned
        }

        if (hadWakeWord && body.isBlank()) {
            return VoiceCommand.WakeWord
        }

        // 1. WhatsApp Message
        for (pattern in waMessagePatterns) {
            val match = pattern.find(body)
            if (match != null && match.groupValues.size >= 3) {
                val contact = cleanName(match.groupValues[1])
                val message = cleanMessage(match.groupValues[2])
                if (contact.isNotBlank() && message.isNotBlank()) {
                    return VoiceCommand.WhatsAppMessage(contact, message, cleaned)
                }
            }
        }
        waSimpleMessageRegex.find(body)?.let { match ->
            val contact = cleanName(match.groupValues[1])
            val message = cleanMessage(match.groupValues[2])
            if (contact.isNotBlank() && message.isNotBlank()) {
                return VoiceCommand.WhatsAppMessage(contact, message, cleaned)
            }
        }

        // 2. WhatsApp Call
        for ((index, pattern) in waCallPatterns.withIndex()) {
            val match = pattern.find(body)
            if (match != null) {
                val (contactRaw, videoRaw) = when (index) {
                    0, 1, 4 -> match.groupValues[1] to match.groupValues[2]
                    2, 3 -> match.groupValues[2] to match.groupValues[1]
                    else -> "" to ""
                }
                val contact = cleanName(contactRaw)
                if (contact.isNotBlank()) {
                    return VoiceCommand.WhatsAppCall(
                        contactName = contact,
                        isVideo = videoRaw.isNotBlank(),
                        rawText = cleaned
                    )
                }
            }
        }

        // 3. Phone Call
        for (pattern in phoneCallPatterns) {
            val match = pattern.find(body)
            if (match != null) {
                val contact = cleanName(match.groupValues[1])
                if (contact.isNotBlank() && !isAppKeywordOnly(contact)) {
                    return VoiceCommand.PhoneCall(contact, cleaned)
                }
            }
        }

        // 4. Open App
        for (pattern in openAppPatterns) {
            val match = pattern.find(body)
            if (match != null) {
                val rawApp = cleanName(match.groupValues[1])
                val canonical = AppLauncher.matchCanonicalAppName(rawApp)
                val app = canonical ?: rawApp
                    .removeSuffix(" app")
                    .removeSuffix(" ایپ")
                    .trim()
                if (app.isNotBlank()) {
                    return VoiceCommand.OpenApp(app, cleaned)
                }
            }
        }

        // Exact short app name uttered alone after wake word (e.g., "WhatsApp", "YouTube")
        if (hadWakeWord || body.split(" ").size <= 2) {
            val knownApp = AppLauncher.matchCanonicalAppName(body)
            if (knownApp != null) {
                return VoiceCommand.OpenApp(knownApp, cleaned)
            }
        }

        return VoiceCommand.Unknown(cleaned)
    }

    private fun isAppKeywordOnly(value: String): Boolean {
        val lower = value.lowercase().trim()
        return lower == "whatsapp" || lower == "whats app" || lower == "app"
    }

    private fun normalize(text: String): String =
        text.trim()
            .replace("’", "'")
            .replace(Regex("""\s+"""), " ")

    private fun cleanName(raw: String): String =
        raw.trim()
            .trim(',', '.', '!', '?', ':', ';', '-', '،', '۔', '"', '\'')
            .replace(Regex("""^(?:ko|to|meri|mere|mera|please|plz|zara|bhai|yaar)\s+""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+(?:ko|please|plz|zara)$""", RegexOption.IGNORE_CASE), "")
            .trim()

    private fun cleanMessage(raw: String): String =
        raw.trim()
            .trim(',', '،', '۔', '"', '\'')
            .replace(Regex("""^(?:ke|kay|that|saying)\s+""", RegexOption.IGNORE_CASE), "")
            .trim()
}
