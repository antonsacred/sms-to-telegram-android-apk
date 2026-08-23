package dev.smstotelegram.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.smstotelegram.app.AppContainer
import dev.smstotelegram.app.data.AppConfig
import dev.smstotelegram.app.data.ChatIdValidator
import dev.smstotelegram.app.data.EventRecord
import dev.smstotelegram.app.data.Statistics
import dev.smstotelegram.app.telegram.TelegramResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardState(
    val config: AppConfig = AppConfig(),
    val botTokenDraft: String = "",
    val chatIdDraft: String = "",
    val permissionGranted: Boolean = false,
    val statistics: Statistics = Statistics(),
    val saveMessage: String? = null,
    val testMessage: String? = null,
    val testing: Boolean = false,
)

class MainViewModel(private val container: AppContainer) : ViewModel() {
    private data class Inputs(
        val tokenDraft: String? = null,
        val chatDraft: String? = null,
        val saveMessage: String? = null,
        val testMessage: String? = null,
        val testing: Boolean = false,
    )

    private val inputs = MutableStateFlow(Inputs())
    private val permission = MutableStateFlow(false)

    val dashboard: StateFlow<DashboardState> = combine(
        container.configStore.config,
        container.eventRepository.statistics,
        inputs,
        permission,
    ) { config, statistics, currentInputs, permissionGranted ->
        DashboardState(
            config = config,
            statistics = statistics,
            botTokenDraft = currentInputs.tokenDraft ?: config.botToken,
            chatIdDraft = currentInputs.chatDraft ?: config.chatId,
            permissionGranted = permissionGranted,
            saveMessage = currentInputs.saveMessage,
            testMessage = currentInputs.testMessage,
            testing = currentInputs.testing,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardState())

    val events: StateFlow<List<EventRecord>> = container.eventRepository.events
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun editToken(value: String) = inputs.update { it.copy(tokenDraft = value, saveMessage = null) }
    fun editChatId(value: String) = inputs.update { it.copy(chatDraft = value, saveMessage = null) }

    fun saveConfiguration() {
        val token = dashboard.value.botTokenDraft.trim()
        val chat = dashboard.value.chatIdDraft.trim()
        if (token.isBlank()) {
            inputs.update { it.copy(saveMessage = "Bot token is required") }
            return
        }
        if (!ChatIdValidator.isValid(chat)) {
            inputs.update { it.copy(saveMessage = "Use a numeric chat ID or an @channel username") }
            return
        }
        viewModelScope.launch {
            container.configStore.save(token, chat, dashboard.value.config.enabled)
            inputs.update { it.copy(tokenDraft = null, chatDraft = null, saveMessage = "Configuration saved") }
        }
    }

    fun updatePermission(granted: Boolean) {
        permission.value = granted
        if (!granted && dashboard.value.config.enabled) {
            viewModelScope.launch { container.configStore.setEnabled(false) }
        }
    }

    fun setEnabled(enabled: Boolean) {
        val state = dashboard.value
        if (enabled && !state.config.isComplete) {
            inputs.update { it.copy(saveMessage = "Save a valid token and chat ID before enabling") }
            return
        }
        if (enabled && !state.permissionGranted) {
            inputs.update { it.copy(saveMessage = "SMS permission is required") }
            return
        }
        viewModelScope.launch { container.configStore.setEnabled(enabled) }
    }

    fun sendTest() {
        if (inputs.value.testing) return
        inputs.update { it.copy(testing = true, testMessage = null) }
        viewModelScope.launch {
            val message = when (val result = container.delivery.sendTest()) {
                TelegramResult.Success -> "Test message delivered"
                is TelegramResult.Failure -> result.detail
            }
            inputs.update { it.copy(testing = false, testMessage = message) }
        }
    }

    fun clearEvents() = viewModelScope.launch { container.eventRepository.clearEvents() }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MainViewModel(container) as T
    }
}
