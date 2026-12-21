package com.example.apnselector.util

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.apnselector.data.ApnRepository
import com.example.apnselector.widget.ApnListWidgetProvider
import com.example.apnselector.widget.ApnSingleWidgetProvider
import java.util.concurrent.Executors

object WidgetUpdateHelper {
    private val worker = Executors.newSingleThreadExecutor()

    fun refresh(context: Context, pending: BroadcastReceiver.PendingResult? = null) {
        val app = context.applicationContext
        worker.execute {
            try {
                val manager = AppWidgetManager.getInstance(app)
                val lists = manager.getAppWidgetIds(ComponentName(app, ApnListWidgetProvider::class.java))
                val singles = manager.getAppWidgetIds(ComponentName(app, ApnSingleWidgetProvider::class.java))
                if (lists.isEmpty() && singles.isEmpty()) return@execute
                val snapshot = ApnRepository.snapshot(app)
                lists.forEach { id -> runCatching { ApnListWidgetProvider.updateWidget(app, manager, id, snapshot) }.onFailure { android.util.Log.w("ApnWidget", "List update failed", it) } }
                singles.forEach { id -> runCatching { ApnSingleWidgetProvider.updateWidget(app, manager, id, snapshot) }.onFailure { android.util.Log.w("ApnWidget", "Single update failed", it) } }
            } catch (e: Exception) {
                android.util.Log.w("ApnWidget", "Refresh failed", e)
            } finally { pending?.finish() }
        }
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
