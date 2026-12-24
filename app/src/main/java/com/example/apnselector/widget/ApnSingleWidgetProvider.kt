package com.example.apnselector.widget
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import android.view.View
import com.example.apnselector.data.WidgetState
import com.example.apnselector.util.RefreshWorker
import com.example.apnselector.R
import com.example.apnselector.data.ConnectionApn
import com.example.apnselector.util.WidgetUpdateHelper

class ApnSingleWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        RefreshWorker.schedule(context)
        WidgetUpdateHelper.refresh(context, goAsync())
    }
    override fun onDisabled(context: Context) { RefreshWorker.cancel(context) }
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: android.os.Bundle) {
        WidgetUpdateHelper.refresh(context, goAsync())
    }
    companion object {
        fun updateWidget(context: Context, manager: AppWidgetManager, id: Int, connection: ConnectionApn) {
            val views = RemoteViews(context.packageName, R.layout.widget_apn_single)
            val state = WidgetState.read(context,connection)
            val fg = com.example.apnselector.data.ColorContrast.foreground(state.color)
            views.setInt(R.id.widget_single_root,"setBackgroundColor",state.color)
            views.setTextViewText(R.id.single_apn_name, (state.name ?: "—") + if(state.cached) " ·" else "")
            views.setTextColor(R.id.single_apn_name,fg)
            views.setTextColor(R.id.apn_title,fg)
            views.setInt(R.id.wifi_icon,"setColorFilter",fg)
            views.setTextColor(R.id.warning_icon,fg)
            views.setViewVisibility(R.id.wifi_icon,if(state.wifi) View.VISIBLE else View.INVISIBLE)
            views.setTextViewText(R.id.warning_icon,if(state.security == 0) "?" else "⚠")
            views.setViewVisibility(R.id.warning_icon,if(state.wifi && state.security != 3) View.VISIBLE else View.INVISIBLE)
            views.setContentDescription(R.id.warning_icon,when(state.security){1->"Open Wi-Fi";2->"Weak Wi-Fi security";else->"Wi-Fi security unknown"})
            views.setContentDescription(R.id.single_apn_name,if(state.cached) "Last known APN: "+state.name else state.name ?: "APN unavailable")
            views.setOnClickPendingIntent(R.id.widget_single_root, ApnSettingsActivity.pendingIntent(context, id))
            views.setInt(R.id.widget_settings,"setColorFilter",fg)
            views.setOnClickPendingIntent(R.id.widget_settings, android.app.PendingIntent.getActivity(context,id,
                android.content.Intent(context,com.example.apnselector.ColorsActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE))
            manager.updateAppWidget(id, views)
        }
    }
}
