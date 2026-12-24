package com.example.apnselector.util

import android.content.Context
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.work.*
import com.example.apnselector.widget.ApnSingleWidgetProvider
import java.util.concurrent.TimeUnit

class RefreshWorker(c: Context, params: WorkerParameters): Worker(c,params) {
    override fun doWork(): Result {
        WidgetUpdateHelper.refreshNow(applicationContext, inputData.getBoolean("force", false))
        return Result.success()
    }
    companion object {
        fun schedule(c: Context) {
            val ids = AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c,ApnSingleWidgetProvider::class.java))
            if(ids.isEmpty()) return
            WorkManager.getInstance(c).enqueueUniquePeriodicWork("apn-refresh", ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<RefreshWorker>(15,TimeUnit.MINUTES).build())
        }
        fun cancel(c: Context) { WorkManager.getInstance(c).cancelUniqueWork("apn-refresh"); WorkManager.getInstance(c).cancelUniqueWork("apn-followup"); WorkManager.getInstance(c).cancelUniqueWork("apn-settings-refresh"); WorkManager.getInstance(c).cancelUniqueWork("apn-cached-retry"); SettingsMonitor.stop() }
        fun retryCached(c: Context) {
            WorkManager.getInstance(c).enqueueUniqueWork("apn-cached-retry", ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<RefreshWorker>().setInitialDelay(60, TimeUnit.SECONDS).build())
        }
        fun afterSettings(c: Context) {
            WorkManager.getInstance(c).enqueueUniqueWork("apn-settings-refresh", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<RefreshWorker>().setInputData(workDataOf("force" to true)).build())
        }
        fun followUp(c: Context) {
            WorkManager.getInstance(c).enqueueUniqueWork("apn-followup",ExistingWorkPolicy.REPLACE,OneTimeWorkRequestBuilder<RefreshWorker>().setInitialDelay(3,TimeUnit.SECONDS).build())
        }
    }
}
