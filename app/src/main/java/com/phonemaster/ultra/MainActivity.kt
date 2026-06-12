package com.phonemaster.ultra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.phonemaster.ultra.ui.navigation.PhoneMasterNavHost
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import com.phonemaster.ultra.ui.screens.auth.AuthViewModel
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PhoneMasterTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = PhoneMasterTheme.colors.background
                ) {
                    PhoneMasterNavHost()
                }
            }
        }
    }
}
