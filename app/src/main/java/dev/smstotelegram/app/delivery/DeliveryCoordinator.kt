package dev.smstotelegram.app.delivery

import android.content.Context
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dev.smstotelegram.app.data.ConfigStore
import dev.smstotelegram.app.data.EventRepository
import dev.smstotelegram.app.data.db.EventStatus
import dev.smstotelegram.app.telegram.MessageFormatter
import dev.smstotelegram.app.telegram.TelegramClient
import dev.smstotelegram.app.telegram.TelegramResult
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class DeliveryCoordinator(
    private val context: Context,
    private val configStore: ConfigStore,
    private val events: EventRepository,
    private val telegram: TelegramClient,
) {
    suspend fun acceptSms(sender: String, body: String) {
        val config = configStore.current()
        if (!config.enabled || !config.isComplete) return
        val eventId = events.addSms(sender.ifBlank { "Unknown sender" }, body, config.revision)
        val request = OneTimeWorkRequestBuilder<TelegramDeliveryWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInputData(Data.Builder().putLong(TelegramDeliveryWorker.EVENT_ID, eventId).build())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("telegram-event-$eventId", ExistingWorkPolicy.KEEP, request)
    }

    suspend fun sendPending(eventId: Long) {
        val event = events.event(eventId) ?: return
        if (event.status != EventStatus.PENDING) return
        val config = configStore.current()
        if (!config.enabled || !config.isComplete || config.revision != event.configRevision) {
            events.complete(event.id, EventStatus.FAILED, "Configuration changed or forwarding was disabled")
            return
        }
        val formatted = MessageFormatter.sms(event.sender ?: "Unknown sender", event.body)
        when (val result = telegram.send(config.botToken, config.chatId, formatted.text)) {
            TelegramResult.Success -> events.complete(event.id, EventStatus.SENT, "Delivered", formatted.truncated)
            is TelegramResult.Failure -> events.complete(event.id, EventStatus.FAILED, result.detail, formatted.truncated)
        }
    }

    suspend fun sendTest(): TelegramResult {
        val config = configStore.current()
        if (!config.isComplete) return TelegramResult.Failure(
            dev.smstotelegram.app.telegram.TelegramFailure.INVALID_DESTINATION,
            "Save a valid bot token and chat ID first",
        )
        val timestamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z")
            .withZone(ZoneId.systemDefault()).format(Instant.now())
        val formatted = MessageFormatter.test(timestamp)
        val eventId = events.addTest(formatted.text, config.revision)
        return when (val result = telegram.send(config.botToken, config.chatId, formatted.text)) {
            TelegramResult.Success -> {
                events.complete(eventId, EventStatus.SENT, "Test delivered", formatted.truncated)
                result
            }
            is TelegramResult.Failure -> {
                events.complete(eventId, EventStatus.FAILED, result.detail, formatted.truncated)
                result
            }
        }
    }
}
