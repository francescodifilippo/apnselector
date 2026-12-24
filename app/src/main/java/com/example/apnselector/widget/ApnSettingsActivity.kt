package com.example.apnselector.widget

import android.app.Activity
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.widget.Toast
import com.example.apnselector.util.WidgetUpdateHelper

class ApnSettingsActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        val apnIntent = Intent(Settings.ACTION_APN_SETTINGS).apply {
            val id = runCatching { SubscriptionManager.getDefaultDataSubscriptionId() }.getOrDefault(-1)
            if (id >= 0) putExtra("sub_id", id)
        }
        try {
            startActivityForResult(apnIntent, 1)
            com.example.apnselector.util.SettingsMonitor.start(applicationContext)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "APN settings unavailable on this device", Toast.LENGTH_LONG).show()
            finish()
        } catch (_: SecurityException) {
            Toast.makeText(this, "APN settings restricted by Android", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    @Deprecated("Activity result used to refresh widgets upon return from system settings")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        com.example.apnselector.util.SettingsMonitor.stop()
        com.example.apnselector.util.RefreshWorker.afterSettings(this)
        finish()
    }

    companion object {
        fun pendingIntent(context: Context, id: Int, collection: Boolean = false): PendingIntent {
            // Collections need a mutable template; always target our explicit private activity.
            val mutability = if (!collection) PendingIntent.FLAG_IMMUTABLE
                else if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            return PendingIntent.getActivity(context, id,
                Intent(context, ApnSettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or mutability)
        }
    }
}
