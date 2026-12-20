package com.example

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.PreferencesRepository
import com.example.core.firebase.configureAppCheck
import com.example.core.viewmodel.NavinViewModel
import com.example.ui.NavinApp
import com.example.ui.theme.NavinAppTheme

private const val CRASH_PREFS = "navin_crash_diagnostics"
private const val KEY_LAST_CRASH = "last_crash_summary"

class MainActivity : ComponentActivity() {

    private val viewModel: NavinViewModel by viewModels {
        NavinViewModel.Factory(PreferencesRepository(applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installCrashRecorder(applicationContext)
        super.onCreate(savedInstanceState)
        runCatching { configureAppCheck(this, intent) }
            .onFailure { Log.e("MainActivity", "AppCheck setup failed safely", it) }
        enableEdgeToEdge()
        val previousCrash = consumeLastCrash(applicationContext)
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            var crashText by remember { mutableStateOf(previousCrash) }
            NavinAppTheme(
                themeMode = state.themeMode,
                language = state.language,
                fontScaleMultiplier = state.fontScale.multiplier
            ) {
                NavinApp(viewModel = viewModel)
                crashText?.let { summary ->
                    val clipboard = LocalClipboardManager.current
                    AlertDialog(
                        onDismissRequest = { crashText = null },
                        title = { Text("Previous Crash Details") },
                        text = { Text(summary) },
                        confirmButton = {
                            TextButton(onClick = {
                                clipboard.setText(AnnotatedString(summary))
                                crashText = null
                            }) {
                                Text("Copy & Close")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { crashText = null }) {
                                Text("Close")
                            }
                        }
                    )
                }
            }
        }
    }

    companion object {
        @Volatile
        private var handlerInstalled = false

        private fun installCrashRecorder(context: Context) {
            if (handlerInstalled) return
            handlerInstalled = true
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            val prefs = context.getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    val cause = throwable.cause ?: throwable
                    val topFrame = cause.stackTrace.firstOrNull()?.toString().orEmpty()
                    val summary = buildString {
                        append(throwable.javaClass.name)
                        if (!throwable.message.isNullOrBlank()) append(": ${throwable.message}")
                        if (cause !== throwable) {
                            append("\nCaused by: ${cause.javaClass.simpleName}: ${cause.message}")
                        }
                        if (topFrame.isNotBlank()) append("\nAt: $topFrame")
                    }.take(900)
                    prefs.edit().putString(KEY_LAST_CRASH, summary).commit()
                }
                previous?.uncaughtException(thread, throwable)
            }
        }

        private fun consumeLastCrash(context: Context): String? {
            val prefs = context.getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
            val saved = prefs.getString(KEY_LAST_CRASH, null)?.takeIf { it.isNotBlank() }
            if (saved != null) {
                prefs.edit().remove(KEY_LAST_CRASH).apply()
            }
            return saved
        }
    }
}
