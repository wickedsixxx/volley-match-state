package com.volleymatchstate

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.volleymatchstate.ui.HistoryScreen
import com.volleymatchstate.ui.MainViewModel
import com.volleymatchstate.ui.ScoreScreen
import com.volleymatchstate.ui.SetupScreen

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is always dark, so the system bar icons must always be light.
        val barStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.safeDrawingPadding()) {
                        App(viewModel())
                    }
                }
            }
        }
    }

    private fun changeLanguage(language: AppLanguage) {
        if (language == AppLanguage.current(this)) return
        AppLanguage.store(this, language)
        recreate()
    }

    @androidx.compose.runtime.Composable
    private fun App(viewModel: MainViewModel) {
        var showHistory by rememberSaveable { mutableStateOf(false) }
        val state = viewModel.matchState

        when {
            showHistory -> {
                BackHandler { showHistory = false }
                HistoryScreen(
                    records = viewModel.data.records,
                    onDelete = viewModel::deleteRecord,
                    onBack = { showHistory = false },
                )
            }

            state != null -> ScoreScreen(
                state = state,
                canUndo = viewModel.data.ongoing?.events?.isNotEmpty() == true,
                onEvent = viewModel::send,
                onUndo = viewModel::undo,
                onClose = viewModel::closeMatch,
                onHistory = { showHistory = true },
            )

            else -> SetupScreen(
                initial = viewModel.data.lastConfig,
                onStart = viewModel::startMatch,
                onHistory = { showHistory = true },
                language = AppLanguage.current(this),
                onLanguage = ::changeLanguage,
            )
        }
    }
}
