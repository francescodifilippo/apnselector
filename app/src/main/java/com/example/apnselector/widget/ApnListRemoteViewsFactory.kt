package com.example.apnselector.widget

import android.content.Context
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.apnselector.R
import com.example.apnselector.data.ApnInfo
import com.example.apnselector.data.ApnRepository

class ApnListRemoteViewsFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {
    private var rows: List<ApnInfo> = emptyList()
    override fun onCreate() {}
    override fun onDataSetChanged() { rows = ApnRepository.snapshot(context).rows }
    override fun onDestroy() { rows = emptyList() }
    override fun getCount() = rows.size
    override fun getViewAt(position: Int): RemoteViews =
        rows.getOrNull(position)?.let { ApnListWidgetProvider.row(context, it) }
            ?: RemoteViews(context.packageName, R.layout.widget_apn_list_item)
    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount() = 1
    override fun getItemId(position: Int) = rows.getOrNull(position)?.id?.toLong() ?: position.toLong()
    override fun hasStableIds() = true
}
