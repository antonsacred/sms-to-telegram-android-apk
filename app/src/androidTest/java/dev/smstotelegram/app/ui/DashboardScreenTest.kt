package dev.smstotelegram.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.PaddingValues
import org.junit.Rule
import org.junit.Test

class DashboardScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun showsConfigurationAndDeviceChecks() {
        compose.setContent {
            SmsToTelegramTheme {
                DashboardScreen(
                    state = DashboardState(),
                    batteryExempt = false,
                    contentPadding = PaddingValues(0.dp),
                    onTokenChanged = {}, onChatIdChanged = {}, onSave = {}, onEnabledChanged = {},
                    onGrantPermission = {}, onBatterySettings = {}, onTest = {},
                )
            }
        }
        compose.onNodeWithText("Telegram configuration").assertIsDisplayed()
        compose.onNodeWithText("SMS permission").assertIsDisplayed()
    }
}
