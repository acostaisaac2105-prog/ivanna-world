package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.IvannaAppShell
import com.example.ui.components.CosmicUniverseBackground
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IvannaWorldTheme
import com.example.ui.theme.LuminousBlue
import com.example.ui.viewmodel.IvannaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            val viewModel: IvannaViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val audioState by viewModel.audioState.collectAsStateWithLifecycle()

            val accentColor = remember(uiState.appSettings.themeAccentHex) {
                runCatching {
                    Color(android.graphics.Color.parseColor(uiState.appSettings.themeAccentHex))
                }.getOrDefault(ElectricBlue)
            }

            IvannaWorldTheme(
                accentColor = accentColor,
                starIntensity = uiState.appSettings.starIntensity,
                reduceAnimations = uiState.userPreferences.reduceAnimations
            ) {
                when {
                    uiState.isCheckingSession -> {
                        CosmicUniverseBackground {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = LuminousBlue)
                            }
                        }
                    }

                    uiState.showWelcomeCover && uiState.session == null -> {
                        WelcomeScreen(
                            appTitle = uiState.appSettings.appTitle,
                            subtitle = uiState.appSettings.welcomeSubtitle,
                            onEnterClick = viewModel::dismissWelcomeCover
                        )
                    }

                    uiState.session == null -> {
                        AuthScreen(
                            isBackendConfigured = uiState.isBackendConfigured,
                            isLoading = uiState.authLoading,
                            errorMessage = uiState.authError,
                            recoveryMessage = uiState.recoveryMessage,
                            onSignIn = viewModel::signIn,
                            onRecoverPassword = viewModel::recoverPassword,
                            onClearMessages = viewModel::clearAuthMessages
                        )
                    }

                    else -> {
                        IvannaAppShell(
                            uiState = uiState,
                            audioState = audioState,
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }
}
