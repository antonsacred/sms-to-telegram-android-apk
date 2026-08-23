package dev.smstotelegram.app.telegram

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

enum class TelegramFailure { INVALID_CREDENTIALS, INVALID_DESTINATION, RATE_LIMITED, SERVER, NETWORK, UNKNOWN }

sealed interface TelegramResult {
    data object Success : TelegramResult
    data class Failure(val type: TelegramFailure, val detail: String) : TelegramResult
}

class TelegramClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .build(),
    private val apiBaseUrl: String = "https://api.telegram.org",
) {
    suspend fun send(token: String, chatId: String, text: String): TelegramResult = withContext(Dispatchers.IO) {
        val url = runCatching {
            "$apiBaseUrl/bot${token.trim()}/sendMessage".toHttpUrl()
        }.getOrElse { return@withContext TelegramResult.Failure(TelegramFailure.INVALID_CREDENTIALS, "Invalid bot token") }
        val request = Request.Builder()
            .url(url)
            .post(
                FormBody.Builder()
                    .add("chat_id", chatId.trim())
                    .add("text", text)
                    .build(),
            )
            .header("User-Agent", "SmsToTelegram/1")
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val responseBody = response.body?.string().orEmpty()
                if (response.isSuccessful && OK_PATTERN.containsMatchIn(responseBody)) {
                    TelegramResult.Success
                } else {
                    val description = DESCRIPTION_PATTERN.find(responseBody)?.groupValues?.get(1)
                        ?.replace("\\n", " ")?.replace("\\\"", "\"")
                        ?.take(240)
                    val detail = description ?: "Telegram returned HTTP ${response.code}"
                    TelegramResult.Failure(classify(response.code, detail), detail)
                }
            }
        } catch (_: IOException) {
            TelegramResult.Failure(TelegramFailure.NETWORK, "Network request failed")
        } catch (_: Exception) {
            TelegramResult.Failure(TelegramFailure.UNKNOWN, "Unexpected Telegram error")
        }
    }

    private fun classify(code: Int, detail: String): TelegramFailure = when {
        code == 401 || detail.contains("token", ignoreCase = true) -> TelegramFailure.INVALID_CREDENTIALS
        code == 429 -> TelegramFailure.RATE_LIMITED
        code >= 500 -> TelegramFailure.SERVER
        code == 400 || code == 403 -> TelegramFailure.INVALID_DESTINATION
        else -> TelegramFailure.UNKNOWN
    }

    private companion object {
        val OK_PATTERN = Regex("\\\"ok\\\"\\s*:\\s*true")
        val DESCRIPTION_PATTERN = Regex("\\\"description\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"])*)\\\"")
    }
}
