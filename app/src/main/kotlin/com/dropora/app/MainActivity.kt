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
import com.dropora.app.ui.screens.ForgotPasswordScreen
import com.dropora.app.ui.screens.LoginScreen
import com.dropora.app.ui.screens.SignUpScreen
import com.dropora.app.ui.screens.SplashScreen
import com.dropora.app.ui.screens.WelcomeScreen
import com.dropora.app.ui.theme.DroporaTheme
import com.dropora.app.ui.viewmodel.DroporaViewModel

private enum class LaunchStage {
    SPLASH,
    WELCOME,
    LOGIN,
    SIGN_UP,
    FORGOT_PASSWORD,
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
            var resetEmailDraft by rememberSaveable { mutableStateOf("") }
            var loginInfoBanner by rememberSaveable { mutableStateOf<String?>(null) }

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
                            targetState == LaunchStage.MAIN ||
                                targetState == LaunchStage.SIGN_UP ||
                                targetState == LaunchStage.FORGOT_PASSWORD -> {
                                (fadeIn(tween(360)) + slideInHorizontally(tween(360)) { it / 6 })
                                    .togetherWith(
                                        fadeOut(tween(260)) + slideOutHorizontally(tween(260)) { -it / 6 }
                                    )
                            }
                            (initialState == LaunchStage.SIGN_UP || initialState == LaunchStage.FORGOT_PASSWORD) &&
                                targetState == LaunchStage.LOGIN -> {
                                (fadeIn(tween(340)) + slideInHorizontally(tween(340)) { -it / 6 })
                                    .togetherWith(
                                        fadeOut(tween(260)) + slideOutHorizontally(tween(260)) { it / 6 }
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
                                initialRole = uiState.settings.role,
                                infoBanner = loginInfoBanner,
                                onBack = { stage = LaunchStage.WELCOME },
                                onVerifyPassword = viewModel::verifyStoredPassword,
                                onSignIn = { email, displayName, rememberMe, role ->
                                    loginInfoBanner = null
                                    viewModel.signIn(
                                        email = email,
                                        displayName = displayName,
                                        rememberMe = rememberMe,
                                        role = role
                                    )
                                    stage = LaunchStage.MAIN
                                },
                                onSignInWithPassword = { email, password, rememberMe, role ->
                                    loginInfoBanner = null
                                    viewModel.signInWithCloud(
                                        email = email,
                                        password = password,
                                        rememberMe = rememberMe,
                                        role = role
                                    )
                                    stage = LaunchStage.MAIN
                                },
                                onContinueAsGuest = { role ->
                                    loginInfoBanner = null
                                    viewModel.signInAsGuest(role = role)
                                    stage = LaunchStage.MAIN
                                },
                                onOpenSignUp = {
                                    loginInfoBanner = null
                                    stage = LaunchStage.SIGN_UP
                                },
                                onOpenForgotPassword = { typedEmail ->
                                    loginInfoBanner = null
                                    resetEmailDraft = typedEmail.ifBlank { uiState.settings.userEmail }
                                    stage = LaunchStage.FORGOT_PASSWORD
                                }
                            )
                        }
                        LaunchStage.SIGN_UP -> {
                            SignUpScreen(
                                themeMode = uiState.settings.themeMode,
                                onBackToLogin = { stage = LaunchStage.LOGIN },
                                onAccountCreated = { fullName, email, phone, password, role ->
                                    loginInfoBanner = null
                                    viewModel.registerAccount(
                                        fullName = fullName,
                                        email = email,
                                        phone = phone,
                                        password = password,
                                        role = role
                                    )
                                    stage = LaunchStage.MAIN
                                }
                            )
                        }
                        LaunchStage.FORGOT_PASSWORD -> {
                            ForgotPasswordScreen(
                                themeMode = uiState.settings.themeMode,
                                initialEmail = resetEmailDraft,
                                onBackToLogin = { stage = LaunchStage.LOGIN },
                                onPasswordResetSuccess = { email, newPassword ->
                                    viewModel.resetPassword(email, newPassword)
                                    loginInfoBanner = "Password updated for $email. Sign in with your new password."
                                    stage = LaunchStage.LOGIN
                                }
                            )
                        }
                        LaunchStage.MAIN -> {
                            DroporaApp(
                                viewModel = viewModel,
                                onOpenWelcome = { stage = LaunchStage.WELCOME },
                                onSignOut = {
                                    viewModel.signOut()
                                    loginInfoBanner = null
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
