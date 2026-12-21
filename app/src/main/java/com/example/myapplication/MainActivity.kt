package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import com.example.myapplication.ui.CalculatorScreen
import com.example.myapplication.ui.theme.CalculatorTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.isNavigationBarContrastEnforced = false

        val viewModel = ViewModelProvider(this)[CalculatorViewModel::class.java]

        setContent {
            val systemDark = isSystemInDarkTheme()
            val darkTheme = viewModel.darkTheme ?: systemDark
            CalculatorTheme(darkTheme = darkTheme) {
                CalculatorScreen(
                    state = viewModel.state,
                    darkTheme = darkTheme,
                    onKey = viewModel::onKey,
                    onHistoryEntry = viewModel::onHistoryEntry,
                    onClearHistory = viewModel::onClearHistory,
                    onToggleTheme = { viewModel.onToggleTheme(darkTheme) }
                )
            }
        }
    }
}
