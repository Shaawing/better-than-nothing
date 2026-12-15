package com.shaawing.betterthannothing

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.shaawing.betterthannothing.data.LogKind
import com.shaawing.betterthannothing.reminder.ReminderNotifier
import com.shaawing.betterthannothing.ui.BtnRoot
import com.shaawing.betterthannothing.widget.QuickLogIntent
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    /** A pending "open this kind's quick-log sheet" request (widget / notification); the UI consumes it. */
    private val quickLogRequest = MutableStateFlow<LogKind?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Transparent system bars; the theme sets icon colours to match what's behind them.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // Only on a fresh launch: after rotation/process death the original intent is redelivered.
        if (savedInstanceState == null) handleQuickLogIntent(intent)
        setContent { BtnRoot(quickLogRequest) } // BtnRoot applies the user's chosen theme
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleQuickLogIntent(intent)
    }

    private fun handleQuickLogIntent(intent: Intent?) {
        val kind = QuickLogIntent.parse(intent) ?: return
        intent?.removeExtra(QuickLogIntent.EXTRA_KIND) // consumed
        quickLogRequest.value = kind
        ReminderNotifier.dismiss(this) // came from the reminder's Food/Weight/Workout action (or the widget)
    }
}
