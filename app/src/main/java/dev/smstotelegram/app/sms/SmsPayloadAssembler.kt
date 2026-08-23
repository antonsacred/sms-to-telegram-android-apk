package dev.smstotelegram.app.sms

data class SmsSegment(val sender: String?, val body: String)
data class IncomingSms(val sender: String, val body: String)

object SmsPayloadAssembler {
    fun assemble(segments: List<SmsSegment>): IncomingSms? {
        if (segments.isEmpty()) return null
        return IncomingSms(
            sender = segments.firstNotNullOfOrNull { it.sender?.takeIf(String::isNotBlank) } ?: "Unknown sender",
            body = segments.joinToString(separator = "") { it.body },
        )
    }
}
