package dev.smstotelegram.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatIdValidatorTest {
    @Test fun `accepts numeric chat identifiers`() {
        assertTrue(ChatIdValidator.isValid("123456"))
        assertTrue(ChatIdValidator.isValid("-1001234567890"))
    }

    @Test fun `accepts channel username`() {
        assertTrue(ChatIdValidator.isValid("@my_channel"))
    }

    @Test fun `rejects ambiguous destinations`() {
        assertFalse(ChatIdValidator.isValid(""))
        assertFalse(ChatIdValidator.isValid("telegram-user"))
        assertFalse(ChatIdValidator.isValid("0"))
        assertFalse(ChatIdValidator.isValid("@abc"))
    }
}
