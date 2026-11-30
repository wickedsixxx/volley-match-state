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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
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
import com.volleymatchstate.ui.MenuScreen
import com.volleymatchstate.ui.ScoreScreen
import com.volleymatchstate.ui.SettingsScreen
import com.volleymatchstate.ui.SetupScreen

private enum class Screen { MENU, SCOREBOARD, SETUP, HISTORY, SETTINGS }

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // The app is always dark, so the system bar icons must always be light.
        val barStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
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

    @Composable
    private fun App(viewModel: MainViewModel) {
        // The last entry is visible; the main menu is always at the bottom.
        var stack by rememberSaveable { mutableStateOf(listOf(Screen.MENU)) }
        var keepScreenOn by remember { mutableStateOf(AppPreferences.keepScreenOn(this)) }
        val state = viewModel.matchState

        fun open(screen: Screen) {
            stack = ArrayList(stack + screen)
        }

        fun back() {
            if (stack.size > 1) stack = ArrayList(stack.dropLast(1))
        }

        fun showScoreboard() {
            stack = arrayListOf(Screen.MENU, Screen.SCOREBOARD)
        }

        LaunchedEffect(keepScreenOn) { applyKeepScreenOn(keepScreenOn) }
        BackHandler(enabled = stack.size > 1) { back() }

        val nameA = stringResource(R.string.team_a)
        val nameB = stringResource(R.string.team_b)
        val screen = stack.last()

        if (screen == Screen.SCOREBOARD && state != null) {
            ScoreScreen(
                state = state,
                canUndo = viewModel.data.ongoing?.events?.isNotEmpty() == true,
                onEvent = viewModel::send,
                onUndo = viewModel::undo,
                onClose = {
                    viewModel.closeMatch()
                    back()
                },
                onMenu = ::back,
                onHistory = { open(Screen.HISTORY) },
                onSettings = { open(Screen.SETTINGS) },
            )
            return
        }

        // Text pages stay readable on wide screens.
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 720.dp)) {
                when (screen) {
                    Screen.SETUP -> SetupScreen(
                        initial = viewModel.data.lastConfig,
                        onStart = { match, typed ->
                            viewModel.startMatch(match, typed)
                            showScoreboard()
                        },
                        hasOngoingMatch = state != null,
                        onBack = ::back,
                    )

                    Screen.HISTORY -> HistoryScreen(
                        records = viewModel.data.records,
                        onDelete = viewModel::deleteRecord,
                        onBack = ::back,
                    )

                    Screen.SETTINGS -> SettingsScreen(
                        language = AppLanguage.current(this@MainActivity),
                        onLanguage = ::changeLanguage,
                        keepScreenOn = keepScreenOn,
                        onKeepScreenOn = {
                            AppPreferences.setKeepScreenOn(this@MainActivity, it)
                            keepScreenOn = it
                        },
                        onBack = ::back,
                    )

                    Screen.MENU, Screen.SCOREBOARD -> MenuScreen(
                        ongoing = state,
                        onScoreboard = {
                            viewModel.openScoreboard(nameA, nameB)
                            showScoreboard()
                        },
                        onNewMatch = { open(Screen.SETUP) },
                        onHistory = { open(Screen.HISTORY) },
                        onSettings = { open(Screen.SETTINGS) },
                    )
                }
            }
        }
    }

    private fun applyKeepScreenOn(isOn: Boolean) {
        val flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        if (isOn) window.addFlags(flag) else window.clearFlags(flag)
    }
}
