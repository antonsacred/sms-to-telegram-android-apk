package dev.smstotelegram.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import dev.smstotelegram.app.ui.MainViewModel
import dev.smstotelegram.app.ui.SmsToTelegramApp
import dev.smstotelegram.app.ui.SmsToTelegramTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory((application as SmsToTelegramApplication).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmsToTelegramTheme { SmsToTelegramApp(viewModel) }
        }
    }
}
