package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.PreferencesRepository
import com.example.core.firebase.configureAppCheck
import com.example.core.viewmodel.NavinViewModel
import com.example.ui.NavinApp
import com.example.ui.theme.NavinAppTheme

class MainActivity : ComponentActivity() {

    private val viewModel: NavinViewModel by viewModels {
        NavinViewModel.Factory(PreferencesRepository(applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            NavinAppTheme(
                themeMode = state.themeMode,
                language = state.language,
                fontScaleMultiplier = state.fontScale.multiplier
            ) {
                NavinApp(viewModel = viewModel)
            }
        }
    }
}
