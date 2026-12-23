// GlassGuard.kt

package com.mochyy.mochymusic.ui.component

import android.content.Context
import android.os.Handler
import android.os.Looper

/**
 * Keeps the Kaca (glass) bar style from being a crash loop.
 *
 * Before the glass bar is drawn for the first time in a session, a marker is written to a small preferences file. If the
 * app dies while drawing it (a driver refusing the blur is a native crash, so nothing in Kotlin can catch it), the
 * marker is still there on the next start: the style is then put back to Solid once and the person is told, instead of
 * the app dying again every time it opens. A session that draws the bar and keeps running for a few seconds clears the
 * marker again, so this never changes the setting on a phone where the glass works.
 */
internal object GlassGuard {

    private const val File = "glass_guard"
    private const val Attempt = "render_in_progress"
    private const val StableAfterMillis = 12_000L

    private var armed = false

    private fun prefs(context: Context) = context.getSharedPreferences(File, Context.MODE_PRIVATE)

    /** called once per start, before anything is drawn: true when the last session died with the glass bar on screen */
    fun checkAtStart(context: Context): Boolean {
        val prefs = prefs(context)
        if (!prefs.getBoolean(Attempt, false)) return false
        prefs.edit().putBoolean(Attempt, false).commit()
        return true
    }

    /** called while the glass bar is being drawn; arms the marker once and clears it once the bar has stayed up */
    fun rendering(context: Context) {
        if (armed) return
        armed = true
        prefs(context).edit().putBoolean(Attempt, true).commit()
        Handler(Looper.getMainLooper()).postDelayed({
            runCatching { prefs(context).edit().putBoolean(Attempt, false).commit() }
        }, StableAfterMillis)
    }
}
