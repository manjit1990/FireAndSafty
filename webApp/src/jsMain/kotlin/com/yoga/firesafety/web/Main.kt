package com.yoga.firesafety.web

import androidx.compose.material3.Text
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.yoga.firesafety.shared.config.initKoin
import com.yoga.firesafety.shared.data.local.DriverFactory
import com.yoga.firesafety.shared.db.FireSafetyDatabase
import com.yoga.firesafety.shared.data.repository.SessionRepositoryImpl
import com.yoga.firesafety.shared.presentation.BrandedSplashScreen
import com.yoga.firesafety.shared.presentation.MainApp
import com.yoga.firesafety.shared.presentation.theme.FireSafetyTheme
import com.yoga.firesafety.shared.util.DeviceIdProvider
import com.yoga.firesafety.shared.util.NotificationService
import com.yoga.firesafety.shared.util.WebDeviceIdProvider
import com.yoga.firesafety.shared.util.WebNotificationService
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.FirebaseOptions
import dev.gitlive.firebase.apps
import dev.gitlive.firebase.initialize
import kotlinx.browser.document
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import org.koin.dsl.module

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val appReady = mutableStateOf(false)
    val startupError = mutableStateOf<String?>(null)

    ComposeViewport("ComposeViewport") {
        FireSafetyTheme {
            when {
                startupError.value != null -> Text("Unable to start Fire Safety Portal: ${startupError.value}")
                appReady.value -> MainApp()
                else -> BrandedSplashScreen()
            }
        }
    }

    CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
        try {
            if (Firebase.apps().none { it.name == "[DEFAULT]" }) {
                Firebase.initialize(
                    context = null,
                    options = FirebaseOptions(
                        applicationId = FirebaseWebConfig.applicationId,
                        apiKey = FirebaseWebConfig.apiKey,
                        storageBucket = FirebaseWebConfig.storageBucket,
                        projectId = FirebaseWebConfig.projectId,
                        gcmSenderId = FirebaseWebConfig.senderId,
                        authDomain = "${FirebaseWebConfig.projectId}.firebaseapp.com",
                    ),
                )
            }

            val driverFactory = DriverFactory()
            val driver = driverFactory.createDriver()
            FireSafetyDatabase.Schema.create(driver).await()
            val database = FireSafetyDatabase(driver)
            SessionRepositoryImpl(database).getSession()
            println("FireSafety browser database schema initialized")

            initKoin {
                modules(module {
                    single<DriverFactory> { driverFactory }
                    single<FireSafetyDatabase> {
                        println("Koin using the initialized browser database")
                        database
                    }
                    single<DeviceIdProvider> { WebDeviceIdProvider() }
                    single<NotificationService> { WebNotificationService() }
                })
            }

            appReady.value = true
        } catch (error: Throwable) {
            val message = error.message ?: error.toString()
            println("FireSafety web startup failed: $message")
            startupError.value = message
        }
    }
}
