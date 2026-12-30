package com.dropora.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dropora.app.data.DroporaRepository
import com.dropora.app.ui.DroporaApp
import com.dropora.app.ui.screens.LoginScreen
import com.dropora.app.ui.screens.SplashScreen
import com.dropora.app.ui.screens.WelcomeScreen
import com.dropora.app.ui.theme.DroporaTheme
import com.dropora.app.ui.viewmodel.DroporaViewModel

private enum class LaunchStage {
    SPLASH,
    WELCOME,
    LOGIN,
    MAIN
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = DroporaRepository(applicationContext)
        val viewModel = ViewModelProvider(
            this,
            DroporaViewModel.Factory(repository)
        )[DroporaViewModel::class.java]

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var stage by rememberSaveable { mutableStateOf(LaunchStage.SPLASH) }

            DroporaTheme(themeMode = uiState.settings.themeMode) {
                AnimatedContent(
                    targetState = stage,
                    transitionSpec = {
                        when {
                            initialState == LaunchStage.SPLASH -> {
                                (fadeIn(tween(420)) + scaleIn(initialScale = 0.98f, animationSpec = tween(420)))
                                    .togetherWith(
                                        fadeOut(tween(340)) + scaleOut(targetScale = 1.04f, animationSpec = tween(340))
                                    )
                            }
                            targetState == LaunchStage.MAIN || targetState == LaunchStage.LOGIN -> {
                                (fadeIn(tween(380)) + slideInHorizontally(tween(380)) { it / 6 })
                                    .togetherWith(
                                        fadeOut(tween(280)) + slideOutHorizontally(tween(280)) { -it / 6 }
                                    )
                            }
                            else -> {
                                fadeIn(tween(340)).togetherWith(fadeOut(tween(280)))
                            }
                        }
                    },
                    label = "launchStageTransition"
                ) { currentStage ->
                    when (currentStage) {
                        LaunchStage.SPLASH -> {
                            SplashScreen(
                                themeMode = uiState.settings.themeMode,
                                onFinished = {
                                    stage = when {
                                        !uiState.settings.hasSeenWelcome -> LaunchStage.WELCOME
                                        !uiState.settings.isLoggedIn -> LaunchStage.LOGIN
                                        else -> LaunchStage.MAIN
                                    }
                                }
                            )
                        }
                        LaunchStage.WELCOME -> {
                            WelcomeScreen(
                                themeMode = uiState.settings.themeMode,
                                onGetStarted = {
                                    viewModel.completeWelcome()
                                    stage = if (uiState.settings.isLoggedIn) {
                                        LaunchStage.MAIN
                                    } else {
                                        LaunchStage.LOGIN
                                    }
                                }
                            )
                        }
                        LaunchStage.LOGIN -> {
                            LoginScreen(
                                themeMode = uiState.settings.themeMode,
                                initialEmail = uiState.settings.userEmail,
                                initialRememberMe = uiState.settings.rememberMe,
                                onBack = { stage = LaunchStage.WELCOME },
                                onSignIn = { email, displayName, rememberMe ->
                                    viewModel.signIn(
                                        email = email,
                                        displayName = displayName,
                                        rememberMe = rememberMe
                                    )
                                    stage = LaunchStage.MAIN
                                },
                                onContinueAsGuest = {
                                    viewModel.signInAsGuest()
                                    stage = LaunchStage.MAIN
                                }
                            )
                        }
                        LaunchStage.MAIN -> {
                            DroporaApp(
                                viewModel = viewModel,
                                onOpenWelcome = { stage = LaunchStage.WELCOME },
                                onSignOut = {
                                    viewModel.signOut()
                                    stage = LaunchStage.LOGIN
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
