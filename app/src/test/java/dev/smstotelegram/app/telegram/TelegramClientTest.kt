package dev.smstotelegram.app.telegram

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TelegramClientTest {
    private lateinit var server: MockWebServer
    private lateinit var client: TelegramClient

    @Before fun setUp() {
        server = MockWebServer()
        server.start()
        client = TelegramClient(OkHttpClient(), server.url("/").toString().removeSuffix("/"))
    }

    @After fun tearDown() = server.shutdown()

    @Test fun `sends form request and maps success`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("{\"ok\":true,\"result\":{}}"))
        assertEquals(TelegramResult.Success, client.send("123:secret", "-10042", "Hello"))
        val request = server.takeRequest()
        assertEquals("/bot123:secret/sendMessage", request.path)
        assertTrue(request.body.readUtf8().contains("chat_id=-10042"))
    }

    @Test fun `maps invalid destination without leaking token`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(400).setBody("{\"ok\":false,\"description\":\"Bad Request: chat not found\"}"))
        val result = client.send("123:very-secret", "42", "Hello") as TelegramResult.Failure
        assertEquals(TelegramFailure.INVALID_DESTINATION, result.type)
        assertFalse(result.detail.contains("very-secret"))
    }

    private fun assertFalse(value: Boolean) = org.junit.Assert.assertFalse(value)
}
