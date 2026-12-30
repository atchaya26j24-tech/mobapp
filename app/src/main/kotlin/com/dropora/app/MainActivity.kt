package com.dropora.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dropora.app.data.DroporaRepository
import com.dropora.app.ui.DroporaApp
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
            DroporaTheme(themeMode = uiState.settings.themeMode) {
                DroporaApp(viewModel = viewModel)
            }
        }
    }
}
