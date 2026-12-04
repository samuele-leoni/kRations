package com.example.krations.core.di

import android.app.NotificationManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.room3.Room
import androidx.room3.RoomDatabase
import com.example.krations.alerts.domain.CRITICAL_CHANNEL_ID
import com.example.krations.alerts.domain.EXPIRATION_CHANNEL_ID
import com.example.krations.alerts.domain.LOW_STOCK_CHANNEL_ID
import com.example.krations.alerts.domain.SHOPPING_REMINDER_CHANNEL_ID
import com.example.krations.core.data.ConnectivityMonitor
import com.example.krations.core.database.AppDatabase
import com.tweener.alarmee.channel.AlarmeeNotificationChannel
import com.tweener.alarmee.configuration.AlarmeeAndroidPlatformConfiguration
import com.tweener.alarmee.configuration.AlarmeePlatformConfiguration
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

actual val platformModule: Module = module {
    single<ConnectivityMonitor> { AndroidConnectivityMonitor(androidContext()) }

    single<RoomDatabase.Builder<AppDatabase>> {
        val context = androidContext()
        val dbFile = context.getDatabasePath("krations.db")
        Room.databaseBuilder<AppDatabase>(
            context = context,
            name = dbFile.absolutePath,
        )
    }

    single<AlarmeePlatformConfiguration> {
        AlarmeeAndroidPlatformConfiguration(
            notificationIconResId = android.R.drawable.ic_dialog_info,
            notificationChannels = listOf(
                AlarmeeNotificationChannel(
                    id = EXPIRATION_CHANNEL_ID,
                    name = "Expiration reminders",
                    importance = NotificationManager.IMPORTANCE_DEFAULT,
                ),
                AlarmeeNotificationChannel(
                    id = LOW_STOCK_CHANNEL_ID,
                    name = "Low stock reminders",
                    importance = NotificationManager.IMPORTANCE_DEFAULT,
                ),
                AlarmeeNotificationChannel(
                    id = CRITICAL_CHANNEL_ID,
                    name = "Critical reminders",
                    importance = NotificationManager.IMPORTANCE_HIGH,
                ),
                AlarmeeNotificationChannel(
                    id = SHOPPING_REMINDER_CHANNEL_ID,
                    name = "Shopping reminders",
                    importance = NotificationManager.IMPORTANCE_DEFAULT,
                ),
            ),
        )
    }
}

private class AndroidConnectivityMonitor(context: Context) : ConnectivityMonitor {
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
    private val mutableIsOnline = MutableStateFlow(isValidated(connectivityManager.activeNetwork))

    override val isOnline: StateFlow<Boolean> = mutableIsOnline

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            // a network that just came up may not be validated yet, but forcing the state to offline
            // here drops the reconnect trigger: the answer comes from the network capabilities
            mutableIsOnline.value = isValidated(network)
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            mutableIsOnline.value =
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }

        override fun onLost(network: Network) {
            mutableIsOnline.value = isValidated(connectivityManager.activeNetwork)
        }
    }

    init {
        connectivityManager.registerDefaultNetworkCallback(callback)
    }

    private fun isValidated(network: Network?): Boolean {
        val capabilities = network?.let(connectivityManager::getNetworkCapabilities) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}