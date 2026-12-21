package com.example.apnselector.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.apnselector.R
import com.example.apnselector.data.ApnInfo
import com.example.apnselector.data.ApnSnapshot
import com.example.apnselector.util.WidgetUpdateHelper

class ApnListWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetUpdateHelper.refresh(context, goAsync())
    }

    companion object {
        @Suppress("DEPRECATION")
        fun updateWidget(context: Context, manager: AppWidgetManager, id: Int, snapshot: ApnSnapshot) {
            val views = RemoteViews(context.packageName, R.layout.widget_apn_list)
            val click = ApnSettingsActivity.pendingIntent(context, id)
            views.setOnClickPendingIntent(R.id.widget_title, click)
            views.setOnClickPendingIntent(R.id.widget_status, click)
            views.setOnClickPendingIntent(R.id.empty_view, click)
            views.setTextViewText(R.id.widget_status, snapshot.connectionMessage)
            val empty = buildString {
                append(snapshot.listMessage)
                snapshot.preferred?.let { append("\nPreferred: "); append(it.apn.ifBlank { it.name }) }
                append("\nTap to open APN settings")
            }
            views.setTextViewText(R.id.empty_view, empty)
            val rows = snapshot.rows
            views.setViewVisibility(R.id.apn_list_view, if (rows.isEmpty()) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.empty_view, if (rows.isEmpty()) View.VISIBLE else View.GONE)
            if (rows.isNotEmpty()) {
                views.setTextViewText(R.id.widget_status,
                    snapshot.connectionMessage + if (rows.none { it.isActive }) " • No unique match" else "")
                views.setPendingIntentTemplate(R.id.apn_list_view,
                    ApnSettingsActivity.pendingIntent(context, id, collection = true))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val items = RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(true)
                        .setViewTypeCount(1)
                    rows.forEach { items.addItem(it.id.toLong(), row(context, it)) }
                    views.setRemoteAdapter(R.id.apn_list_view, items.build())
                } else {
                    val service = Intent(context, ApnListRemoteViewsService::class.java).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                        data = Uri.parse("apnselector://widget/" + id)
                    }
                    views.setRemoteAdapter(R.id.apn_list_view, service)
                }
            }
            manager.updateAppWidget(id, views)
            if (rows.isNotEmpty() && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                manager.notifyAppWidgetViewDataChanged(id, R.id.apn_list_view)
            }
        }

        fun row(context: Context, apn: ApnInfo): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_apn_list_item)
            views.setTextViewText(R.id.item_name, (if (apn.isActive) "✓ " else "") +
                apn.name.ifBlank { apn.apn })
            views.setTextViewText(R.id.item_apn, apn.apn)
            views.setViewVisibility(R.id.item_icon, if (apn.isActive) View.VISIBLE else View.INVISIBLE)
            views.setImageViewResource(R.id.item_icon, R.drawable.ic_check)
            views.setInt(R.id.item_name, "setTextColor",
                context.getColor(if (apn.isActive) R.color.apn_active else R.color.widget_text))
            views.setOnClickFillInIntent(R.id.item_root, Intent())
            return views
        }
    }
}
