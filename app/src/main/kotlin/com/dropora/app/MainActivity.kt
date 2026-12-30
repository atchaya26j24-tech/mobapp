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
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dropora.app.data.DroporaRepository
import com.dropora.app.ui.DroporaApp
import com.dropora.app.ui.screens.SplashScreen
import com.dropora.app.ui.theme.DroporaTheme
import com.dropora.app.ui.viewmodel.DroporaViewModel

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
            var showSplash by rememberSaveable { mutableStateOf(true) }

            DroporaTheme(themeMode = uiState.settings.themeMode) {
                AnimatedContent(
                    targetState = showSplash,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(420)) + scaleIn(initialScale = 0.98f, animationSpec = tween(420)))
                            .togetherWith(
                                fadeOut(animationSpec = tween(360)) + scaleOut(targetScale = 1.04f, animationSpec = tween(360))
                            )
                    },
                    label = "splashToApp"
                ) { isSplashVisible ->
                    if (isSplashVisible) {
                        SplashScreen(
                            themeMode = uiState.settings.themeMode,
                            onFinished = { showSplash = false }
                        )
                    } else {
                        DroporaApp(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
