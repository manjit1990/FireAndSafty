package com.learningapp.firesafetyservicemanagement

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.yoga.firesafety.shared.presentation.MainApp
import com.yoga.firesafety.shared.presentation.MainViewModel
import com.yoga.firesafety.shared.presentation.AuthState
import com.yoga.firesafety.shared.presentation.theme.FireSafetyTheme
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        runCatching {
            val splashScreen = installSplashScreen()
            splashScreen.setKeepOnScreenCondition {
                viewModel.authState.value is AuthState.Loading
            }
        }

        super.onCreate(savedInstanceState)

        runCatching { enableEdgeToEdge() }

        setContent {
            FireSafetyTheme {
                MainApp(viewModel)
            }
        }
    }
}
