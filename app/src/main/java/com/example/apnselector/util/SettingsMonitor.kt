package com.example.apnselector.util

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock

internal class CachedRetryGate {
    private var cached = false
    fun transition(next: Boolean): Boolean {
        val changed = next && !cached
        cached = next
        return changed
    }
}

internal class MonitorWindow(private val duration: Long = 60_000L) {
    private var end = 0L
    fun start(now: Long) { end = now + duration }
    fun stop() { end = 0L }
    fun active(now: Long) = now < end
}

object SettingsMonitor {
    private val handler = Handler(Looper.getMainLooper())
    private val window = MonitorWindow()
    @Volatile private var generation = 0
    @Volatile private var deadline = 0L
    private var context: Context? = null
    private var last = 0L
    private val tick = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            if (!window.active(now)) { stop(); return }
            val app = context ?: return
            val token = generation
            last = now
            WidgetUpdateHelper.monitorRefresh(app) {
                token == generation && SystemClock.elapsedRealtime() < deadline
            }
            handler.postDelayed(this, 5000)
        }
    }
    fun start(app: Context) {
        handler.removeCallbacks(tick)
        generation++
        context = app.applicationContext
        val now = SystemClock.elapsedRealtime()
        window.start(now)
        deadline = now + 60_000L
        handler.postDelayed(tick, 5000)
    }
    fun stop() {
        generation++
        deadline = 0
        window.stop()
        handler.removeCallbacks(tick)
        context = null
    }
    fun networkChanged() {
        handler.post {
            val now = SystemClock.elapsedRealtime()
            if (window.active(now) && now - last >= 5000) {
                handler.removeCallbacks(tick)
                handler.post(tick)
            }
        }
    }
}
