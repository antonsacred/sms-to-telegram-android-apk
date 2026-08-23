package dev.smstotelegram.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import dev.smstotelegram.app.SmsToTelegramApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val sms = SmsPayloadAssembler.assemble(
            Telephony.Sms.Intents.getMessagesFromIntent(intent).map { SmsSegment(it.originatingAddress, it.messageBody.orEmpty()) },
        ) ?: return
        val pendingResult = goAsync()
        val app = context.applicationContext as SmsToTelegramApplication
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                app.container.delivery.acceptSms(sms.sender, sms.body)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
