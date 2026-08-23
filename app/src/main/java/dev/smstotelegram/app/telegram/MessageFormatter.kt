package dev.smstotelegram.app.telegram

data class FormattedMessage(val text: String, val truncated: Boolean)

object MessageFormatter {
    const val TELEGRAM_LIMIT = 4_096
    private const val TRUNCATION_SUFFIX = "… [truncated]"

    fun sms(sender: String, body: String): FormattedMessage = truncate("From: $sender\n\n$body")

    fun test(timestamp: String): FormattedMessage = truncate("SMS to Telegram test — $timestamp")

    fun truncate(text: String): FormattedMessage {
        if (text.codePointCount(0, text.length) <= TELEGRAM_LIMIT) return FormattedMessage(text, false)
        val suffixLength = TRUNCATION_SUFFIX.codePointCount(0, TRUNCATION_SUFFIX.length)
        val end = text.offsetByCodePoints(0, TELEGRAM_LIMIT - suffixLength)
        return FormattedMessage(text.substring(0, end) + TRUNCATION_SUFFIX, true)
    }
}
