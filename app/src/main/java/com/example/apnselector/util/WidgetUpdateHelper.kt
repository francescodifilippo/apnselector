package com.example.apnselector.util

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.apnselector.data.ApnRepository
import com.example.apnselector.widget.ApnSingleWidgetProvider
import java.util.concurrent.Executors

object WidgetUpdateHelper {
    private val cachedRetry = CachedRetryGate()
    private val worker = Executors.newSingleThreadExecutor()

    fun refresh(context: Context, pending: BroadcastReceiver.PendingResult? = null) {
        val app = context.applicationContext
        worker.execute {
            try { refreshNow(app) } finally { pending?.finish() }
        }
    }

    @Synchronized fun refreshNow(app: Context, force: Boolean = false) {
            try {
                val manager = AppWidgetManager.getInstance(app)
                val singles = manager.getAppWidgetIds(ComponentName(app, ApnSingleWidgetProvider::class.java))
                if (singles.isEmpty()) return
                val snapshot = CellularApnProbe.resolve(app, force)
                val state = com.example.apnselector.data.WidgetState.read(app, snapshot)
                if (cachedRetry.transition(state.cached)) RefreshWorker.retryCached(app)
                singles.forEach { id -> runCatching { ApnSingleWidgetProvider.updateWidget(app, manager, id, snapshot) }.onFailure { android.util.Log.w("ApnWidget", "Single update failed", it) } }
            } catch (e: Exception) {
                android.util.Log.w("ApnWidget", "Refresh failed", e)
            }
    }

    fun monitorRefresh(context: Context, valid: () -> Boolean) {
        worker.execute { if (valid()) refreshNow(context.applicationContext, true) }
    }

    fun requestBroadcast(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, ApnSingleWidgetProvider::class.java)
        // Explicit broadcast keeps the process alive while the async receiver updates both sizes.
        val ids = manager.getAppWidgetIds(component)
        context.sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
            setComponent(component)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,
                if (ids.isEmpty()) intArrayOf(AppWidgetManager.INVALID_APPWIDGET_ID) else ids)
        })
    }
}
