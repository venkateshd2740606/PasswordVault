package com.passwordvault.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.passwordvault.domain.repository.PreferencesRepository
import com.passwordvault.domain.model.ThemeMode
import com.passwordvault.presentation.navigation.PasswordVaultNavHost
import com.passwordvault.presentation.ui.theme.PasswordVaultTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var prefsRepo: PreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeMode by prefsRepo.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val accent by prefsRepo.accentColor.collectAsState(initial = 0xFF1B8A6B)

            PasswordVaultTheme(themeMode = themeMode, accentColorArgb = accent) {
                PasswordVaultNavHost()
            }
        }
    }
}
