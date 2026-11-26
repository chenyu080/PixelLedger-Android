package com.pocketledger.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketledger.app.data.ThemeMode
import com.pocketledger.app.ui.LedgerApp
import com.pocketledger.app.ui.LedgerViewModel
import com.pocketledger.app.ui.theme.PocketLedgerTheme

class MainActivity : ComponentActivity() {

    private var quickAddSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleQuickAddIntent(intent)
        enableEdgeToEdge()

        setContent {
            val viewModel: LedgerViewModel = viewModel()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            LaunchedEffect(isDark) {
                if (isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                }
            }

            PocketLedgerTheme(darkTheme = isDark) {
                LedgerApp(
                    viewModel = viewModel,
                    quickAddSignal = quickAddSignal.intValue
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleQuickAddIntent(intent)
    }

    private fun handleQuickAddIntent(intent: Intent?) {
        if (intent == null) return
        val shouldOpen = intent.action == ACTION_QUICK_ADD ||
            intent.getBooleanExtra(EXTRA_OPEN_EDITOR, false)
        if (shouldOpen) {
            quickAddSignal.intValue += 1
            intent.removeExtra(EXTRA_OPEN_EDITOR)
            if (intent.action == ACTION_QUICK_ADD) {
                intent.action = null
            }
        }
    }

    companion object {
        const val ACTION_QUICK_ADD = "com.pocketledger.app.ACTION_QUICK_ADD"
        const val EXTRA_OPEN_EDITOR = "extra_open_editor"
    }
}
