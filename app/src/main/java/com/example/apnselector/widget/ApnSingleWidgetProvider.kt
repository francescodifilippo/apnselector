package com.example.apnselector.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.example.apnselector.R
import com.example.apnselector.data.ApnSnapshot
import com.example.apnselector.util.WidgetUpdateHelper

class ApnSingleWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetUpdateHelper.refresh(context, goAsync())
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetPrefsHelper.deleteWidgetConfig(context, it) }
    }

    companion object {
        fun updateWidget(context: Context, manager: AppWidgetManager, id: Int, snapshot: ApnSnapshot) {
            val views = RemoteViews(context.packageName, R.layout.widget_apn_single)
            val actual = snapshot.connectedLabel
            val label = actual ?: when {
                snapshot.connection.names.size > 1 -> "Multiple APNs"
                snapshot.preferred != null -> snapshot.preferred.apn.ifBlank { snapshot.preferred.name }
                snapshot.connection.visibleNetworks > 0 -> "APN hidden"
                else -> if (snapshot.connection.detail == "No visible mobile Internet connection") "No mobile data" else "APN unknown"
            }
            val status = when {
                actual != null -> "Connected"
                snapshot.connection.names.size > 1 -> "Ambiguous"
                snapshot.preferred != null -> "Preferred only"
                snapshot.connection.visibleNetworks > 0 -> "Not exposed"
                else -> "Not detected"
            }
            views.setTextViewText(R.id.single_apn_name, label)
            views.setTextViewText(R.id.single_status, status)
            views.setOnClickPendingIntent(R.id.widget_single_root, ApnSettingsActivity.pendingIntent(context, id))
            manager.updateAppWidget(id, views)
        }
    }
}
