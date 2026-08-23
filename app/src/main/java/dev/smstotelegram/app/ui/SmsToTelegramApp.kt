package dev.smstotelegram.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private enum class Destination(val route: String, val label: String) {
    HOME("home", "Home"), EVENTS("events", "Events")
}

@Composable
fun SmsToTelegramApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val current = backStack?.destination?.route ?: Destination.HOME.route
    val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var batteryExempt by remember { mutableStateOf(context.isBatteryExempt()) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.updatePermission(granted)
        if (granted) viewModel.setEnabled(true)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.updatePermission(context.hasSmsPermission())
                batteryExempt = context.isBatteryExempt()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        viewModel.updatePermission(context.hasSmsPermission())
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = current == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(Destination.HOME.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                if (destination == Destination.HOME) Icons.Outlined.Home else Icons.AutoMirrored.Outlined.ReceiptLong,
                                contentDescription = null,
                            )
                        },
                        label = { Text(destination.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(navController, startDestination = Destination.HOME.route) {
            composable(Destination.HOME.route) {
                DashboardScreen(
                    state = dashboard,
                    batteryExempt = batteryExempt,
                    contentPadding = padding,
                    onTokenChanged = viewModel::editToken,
                    onChatIdChanged = viewModel::editChatId,
                    onSave = viewModel::saveConfiguration,
                    onEnabledChanged = { enabled ->
                        if (enabled && !dashboard.permissionGranted) {
                            permissionLauncher.launch(Manifest.permission.RECEIVE_SMS)
                        } else {
                            viewModel.setEnabled(enabled)
                        }
                    },
                    onGrantPermission = { permissionLauncher.launch(Manifest.permission.RECEIVE_SMS) },
                    onBatterySettings = {
                        context.startActivity(
                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    },
                    onTest = viewModel::sendTest,
                )
            }
            composable(Destination.EVENTS.route) {
                EventsScreen(events, padding, viewModel::clearEvents)
            }
        }
    }
}

private fun Context.hasSmsPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED

private fun Context.isBatteryExempt(): Boolean =
    (getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(packageName)
