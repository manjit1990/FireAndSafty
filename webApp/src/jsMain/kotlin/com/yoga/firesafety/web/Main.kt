package com.yoga.firesafety.web

import androidx.compose.material3.Text
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.yoga.firesafety.shared.data.repository.FirebaseWorkOrderRepository
import com.yoga.firesafety.shared.data.repository.TimesheetRepositoryImpl
import com.yoga.firesafety.shared.config.initKoin
import com.yoga.firesafety.shared.data.local.DriverFactory
import com.yoga.firesafety.shared.db.FireSafetyDatabase
import com.yoga.firesafety.shared.domain.model.checkIfCompletionOverdue
import com.yoga.firesafety.shared.domain.model.checkIfOverdue
import com.yoga.firesafety.shared.domain.repository.SessionRepository
import com.yoga.firesafety.shared.domain.repository.TimesheetRepository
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
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import dev.gitlive.firebase.firestore.firestoreSettings
import dev.gitlive.firebase.firestore.persistentCacheSettings
import dev.gitlive.firebase.initialize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import kotlin.time.Clock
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

    val webScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val notificationService = WebNotificationService()

    webScope.launch {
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
                        authDomain = FirebaseWebConfig.authDomain,
                    ),
                )
            }

            // IndexedDB gives the browser client a durable Firestore cache and
            // offline write queue, matching the native SDK behavior.
            runCatching {
                Firebase.firestore.settings = firestoreSettings {
                    cacheSettings = persistentCacheSettings { }
                }
            }.onFailure { error ->
                // Some browsers (private browsing, storage disabled, or quota
                // exhausted) cannot open IndexedDB. Firestore still works with
                // its in-memory cache and SQLite remains the durable fallback.
                println("Persistent Firestore cache unavailable; using in-memory cache: ${error.message}")
            }

            val driverFactory = DriverFactory()
            val driver = driverFactory.createDriver()
            FireSafetyDatabase.Schema.create(driver).await()
            val database = FireSafetyDatabase(driver)
            println("FireSafety browser database schema initialized")
            WebTimesheetMigration.importLegacyEntries(database)

            initKoin {
                modules(module {
                    single<DriverFactory> { driverFactory }
                    single<FireSafetyDatabase> {
                        println("Koin using the initialized browser database")
                        database
                    }
                    single<SessionRepository> { WebSessionRepository() }
                    single<TimesheetRepository> { TimesheetRepositoryImpl(get()) }
                    single<DeviceIdProvider> { WebDeviceIdProvider() }
                    single<NotificationService> { notificationService }
                })
            }

            notificationService.init()
            webScope.launch { monitorOverdueWorkOrders(notificationService) }
            appReady.value = true
        } catch (error: Throwable) {
            val message = error.message ?: error.toString()
            println("FireSafety web startup failed: $message")
            startupError.value = message
        }
    }
}

@OptIn(kotlin.time.ExperimentalTime::class)
private suspend fun monitorOverdueWorkOrders(notificationService: NotificationService) {
    val repository = FirebaseWorkOrderRepository()
    Firebase.auth.authStateChanged.collectLatest { signedInUser ->
        if (signedInUser == null) return@collectLatest

        while (Firebase.auth.currentUser?.uid == signedInUser.uid) {
            runCatching {
                val orders = repository.getWorkOrders().first()
                val now = Clock.System.now()
                notificationService.showOverdueNotification(
                    startCount = orders.count { it.checkIfOverdue(now) },
                    completionCount = orders.count { it.checkIfCompletionOverdue(now) }
                )
            }
            delay(5 * 60 * 1000L)
        }
    }
}
