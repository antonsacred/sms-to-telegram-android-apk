package dev.smstotelegram.app

import android.content.Context
import androidx.room.Room
import dev.smstotelegram.app.data.ConfigStore
import dev.smstotelegram.app.data.EventRepository
import dev.smstotelegram.app.data.db.AppDatabase
import dev.smstotelegram.app.delivery.DeliveryCoordinator
import dev.smstotelegram.app.security.CryptoManager
import dev.smstotelegram.app.telegram.TelegramClient

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val crypto = CryptoManager()
    val configStore = ConfigStore(appContext, crypto)
    val database: AppDatabase = Room.databaseBuilder(appContext, AppDatabase::class.java, "events.db").build()
    val eventRepository = EventRepository(database, database.appDao(), crypto)
    val telegramClient = TelegramClient()
    val delivery = DeliveryCoordinator(appContext, configStore, eventRepository, telegramClient)
}
