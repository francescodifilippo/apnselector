package com.example.apnselector.widget
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.example.apnselector.R
import com.example.apnselector.data.ConnectionApn
import com.example.apnselector.util.WidgetUpdateHelper

class ApnSingleWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetUpdateHelper.refresh(context, goAsync())
    }
    companion object {
        fun updateWidget(context: Context, manager: AppWidgetManager, id: Int, connection: ConnectionApn) {
            val views = RemoteViews(context.packageName, R.layout.widget_apn_single)
            views.setTextViewText(R.id.single_apn_name, connection.names.singleOrNull() ?: "—")
            views.setOnClickPendingIntent(R.id.widget_single_root, ApnSettingsActivity.pendingIntent(context, id))
            manager.updateAppWidget(id, views)
        }
    }
}
