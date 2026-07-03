package ai.maidmatch.`object`

import java.text.Normalizer
import java.util.Locale

object ChatHardBlockFilter {

    // -----------------------------
    // WORD TERMS (match whole words only)
    // -----------------------------
    private val wordTerms = setOf(
        "email", "mail",
        "phone", "contact", "call", "sms", "text", "message", "dm", "pm", "exchange",
        "address", "location",

        // social apps
        "whatsapp", "wechat", "line", "telegram", "signal", "viber", "kakao", "skype", "facetime",
        "instagram", "facebook", "messenger", "tiktok", "snapchat", "threads", "twitter",

        // meeting hints
        "lobby", "mall", "station", "exit"
    )

    // -----------------------------
    // PARTIAL TERMS (substring allowed)
    // -----------------------------
    private val partialTerms = setOf(
        "@",
        "http", "https", "www", "url", "link",

        // domains
        ".com", ".net", ".org", ".hk", ".cn", ".tw", ".io", ".me",

        // short links
        "bit.ly", "tinyurl", "linktr.ee", "t.co",

        // email providers
        "gmail", "yahoo", "hotmail", "outlook", "icloud", "protonmail", "live", "msn",
        "qq", "163", "126",

        // phone country
        "+852", "852", "+62", "+63", "+853","853"
    )

    // -----------------------------
    // Precompiled regex
    // -----------------------------
    private val separatorRegex =
        Regex("[\\s\\-._()\\[\\]{}<>/\\\\]")

    private val zeroWidthRegex =
        Regex("[\\u200B-\\u200D\\uFEFF]")

    private val wordExtractRegex =
        Regex("""\b\p{L}+\b""")

    // -----------------------------
    // MAIN CHECK FUNCTION
    // -----------------------------
    fun shouldBlock(rawMessage: String): Boolean {

        if (rawMessage.isBlank()) return false

        val normalized = normalize(rawMessage)
        val rawLower = rawMessage.lowercase(Locale.ROOT)
        val normalizedLower = normalized.lowercase(Locale.ROOT)

        // 🔥 PHONE NUMBER RULE
        if (normalized.count { it.isDigit() } >= 7) return true

        // 🔥 PARTIAL MATCH (emails, links, domains)
        for (term in partialTerms) {
            if (rawLower.contains(term) || normalizedLower.contains(term)) {
                return true
            }
        }

        // 🔥 WHOLE WORD MATCH (social words)
        val words = wordExtractRegex.findAll(rawLower)
            .map { it.value }
            .toSet()

        for (term in wordTerms) {
            if (term in words) return true
        }

        return false
    }

    // -----------------------------
    // NORMALIZATION (ANTI-OBFUSCATION)
    // -----------------------------
    private fun normalize(input: String): String {

        var text = Normalizer.normalize(input, Normalizer.Form.NFKC)
            .lowercase(Locale.ROOT)

        // Replace obfuscations
        text = text
            .replace("(at)", "@")
            .replace("[at]", "@")
            .replace("＠", "@")
            .replace("(dot)", ".")
            .replace("[dot]", ".")
            .replace("點", ".")
            .replace("点", ".")

        // Remove zero-width characters
        text = zeroWidthRegex.replace(text, "")

        // Remove separators (w h a t s a p p → whatsapp)
        text = separatorRegex.replace(text, "")

        return text
    }

    // -----------------------------
    // LOCALIZED MESSAGE
    // -----------------------------
    fun getBlockedMessage(locale: Locale?): String {
        val tag = locale?.toLanguageTag()?.lowercase(Locale.ROOT) ?: "en"

        return when {
            tag.startsWith("zh-hk") || tag.startsWith("zh-hant") ->
                "基於安全及政策原因，不允許分享聯絡資料（電話／電郵／社交平台）或安排平台外見面。"

            tag.startsWith("zh-cn") || tag.startsWith("zh-hans") ->
                "出于安全及政策原因，不允许分享联系方式（电话/邮箱/社交平台）或安排平台外见面。"

            tag.startsWith("id") ->
                "Demi keamanan dan kebijakan, berbagi detail kontak (telepon/email/media sosial) atau mengatur pertemuan di luar platform tidak diperbolehkan."

            else ->
                "For safety and policy reasons, sharing contact details (phone/email/social) or arranging off-platform meetings isn’t allowed."
        }
    }
}
