package com.example.krations.core.di

import androidx.room3.Room
import androidx.room3.RoomDatabase
import com.example.krations.core.data.ConnectivityMonitor
import com.example.krations.core.database.AppDatabase
import com.tweener.alarmee.configuration.AlarmeeIosPlatformConfiguration
import com.tweener.alarmee.configuration.AlarmeePlatformConfiguration
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

actual val platformModule: Module = module {
    single<RoomDatabase.Builder<AppDatabase>> {
        Room.databaseBuilder<AppDatabase>(
            name = documentDirectory() + "/krations.db",
        )
    }
    single<ConnectivityMonitor> {
        object : ConnectivityMonitor {
            override val isOnline: StateFlow<Boolean> = MutableStateFlow(true)
        }
    }
    single<AlarmeePlatformConfiguration> { AlarmeeIosPlatformConfiguration }
}

@OptIn(ExperimentalForeignApi::class)
private fun documentDirectory(): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return requireNotNull(url?.path)
}