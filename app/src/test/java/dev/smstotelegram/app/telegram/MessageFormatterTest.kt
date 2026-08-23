package dev.smstotelegram.app.telegram

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageFormatterTest {
    @Test fun `formats sender and body`() {
        val result = MessageFormatter.sms("+48123456789", "Hello")
        assertEquals("From: +48123456789\n\nHello", result.text)
        assertFalse(result.truncated)
    }

    @Test fun `truncates by Unicode code points and preserves Telegram limit`() {
        val result = MessageFormatter.truncate("😀".repeat(5_000))
        assertTrue(result.truncated)
        assertEquals(MessageFormatter.TELEGRAM_LIMIT, result.text.codePointCount(0, result.text.length))
        assertTrue(result.text.endsWith("… [truncated]"))
    }

    @Test fun `does not truncate exact limit`() {
        val result = MessageFormatter.truncate("a".repeat(MessageFormatter.TELEGRAM_LIMIT))
        assertFalse(result.truncated)
    }
}
