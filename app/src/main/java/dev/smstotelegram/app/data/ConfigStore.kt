package dev.smstotelegram.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.smstotelegram.app.security.CryptoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.configDataStore by preferencesDataStore("configuration")

data class AppConfig(
    val enabled: Boolean = false,
    val botToken: String = "",
    val chatId: String = "",
    val revision: Int = 0,
) {
    val isComplete: Boolean get() = botToken.isNotBlank() && ChatIdValidator.isValid(chatId)
}

object ChatIdValidator {
    private val numeric = Regex("-?[1-9]\\d*")
    private val username = Regex("@[A-Za-z][A-Za-z0-9_]{4,31}")
    fun isValid(value: String): Boolean = numeric.matches(value.trim()) || username.matches(value.trim())
}

class ConfigStore(
    context: Context,
    private val crypto: CryptoManager,
) {
    private val dataStore = context.configDataStore

    val config: Flow<AppConfig> = dataStore.data.map { preferences ->
        AppConfig(
            enabled = preferences[Keys.ENABLED] ?: false,
            botToken = runCatching { crypto.decrypt(preferences[Keys.TOKEN] ?: "") }.getOrDefault(""),
            chatId = preferences[Keys.CHAT_ID] ?: "",
            revision = preferences[Keys.REVISION] ?: 0,
        )
    }

    suspend fun current(): AppConfig = config.first()

    suspend fun save(botToken: String, chatId: String, enabled: Boolean) {
        dataStore.edit { preferences ->
            val oldToken = runCatching { crypto.decrypt(preferences[Keys.TOKEN] ?: "") }.getOrDefault("")
            val oldChatId = preferences[Keys.CHAT_ID] ?: ""
            val trimmedToken = botToken.trim()
            val trimmedChatId = chatId.trim()
            val changed = oldToken != trimmedToken || oldChatId != trimmedChatId
            preferences[Keys.TOKEN] = crypto.encrypt(trimmedToken)
            preferences[Keys.CHAT_ID] = trimmedChatId
            preferences[Keys.ENABLED] = enabled
            if (changed) preferences[Keys.REVISION] = (preferences[Keys.REVISION] ?: 0) + 1
        }
    }

    suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.ENABLED] = enabled }
    }

    private object Keys {
        val ENABLED = booleanPreferencesKey("enabled")
        val TOKEN = stringPreferencesKey("bot_token_encrypted")
        val CHAT_ID = stringPreferencesKey("chat_id")
        val REVISION = intPreferencesKey("config_revision")
    }
}
