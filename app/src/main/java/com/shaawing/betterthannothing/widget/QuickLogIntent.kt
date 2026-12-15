package com.shaawing.betterthannothing.widget

import android.content.Context
import android.content.Intent
import com.shaawing.betterthannothing.MainActivity
import com.shaawing.betterthannothing.data.LogKind

/**
 * Shared contract for "open the app on Today with this kind's quick-log sheet open".
 * Used by the home-screen widget and the reminder notification.
 */
object QuickLogIntent {
    const val EXTRA_KIND = "com.shaawing.betterthannothing.QUICK_LOG"

    fun open(context: Context, kind: LogKind): Intent =
        Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_KIND, kind.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    /** The kind requested by [intent], or null if it carries no (valid) request. */
    fun parse(intent: Intent?): LogKind? = kindFromName(intent?.getStringExtra(EXTRA_KIND))

    fun kindFromName(name: String?): LogKind? = LogKind.entries.firstOrNull { it.name == name }
}
