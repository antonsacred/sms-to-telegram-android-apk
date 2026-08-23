package dev.smstotelegram.app.delivery

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.smstotelegram.app.SmsToTelegramApplication

class TelegramDeliveryWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val eventId = inputData.getLong(EVENT_ID, -1)
        if (eventId <= 0) return Result.failure()
        val container = (applicationContext as SmsToTelegramApplication).container
        container.delivery.sendPending(eventId)
        return Result.success() // Deliberately never retry: v1 is best-effort.
    }

    companion object { const val EVENT_ID = "event_id" }
}
