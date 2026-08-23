package dev.smstotelegram.app.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmsPayloadAssemblerTest {
    @Test fun `combines multipart payload in order`() {
        val sms = SmsPayloadAssembler.assemble(
            listOf(SmsSegment("Bank", "Your code "), SmsSegment("Bank", "is 1234")),
        )
        assertEquals("Bank", sms?.sender)
        assertEquals("Your code is 1234", sms?.body)
    }

    @Test fun `handles missing sender and no segments`() {
        assertEquals("Unknown sender", SmsPayloadAssembler.assemble(listOf(SmsSegment(null, "Hi")))?.sender)
        assertNull(SmsPayloadAssembler.assemble(emptyList()))
    }
}
