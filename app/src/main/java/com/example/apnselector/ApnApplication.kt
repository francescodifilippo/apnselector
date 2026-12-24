package com.example.apnselector

import android.app.Application
import android.content.*
import com.example.apnselector.util.RefreshWorker
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Handler
import android.os.Looper
import com.example.apnselector.util.WidgetUpdateHelper

class ApnApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(ConnectivityManager::class.java) ?: return
        val handler = Handler(Looper.getMainLooper())
        val update = Runnable { WidgetUpdateHelper.requestBroadcast(this) }
        fun changed() {
            if (com.example.apnselector.util.CellularApnProbe.suppressNetworkEvents()) return
            com.example.apnselector.util.SettingsMonitor.networkChanged()
            handler.removeCallbacks(update)
            handler.postDelayed(update, 500)
            RefreshWorker.followUp(this)
        }
        RefreshWorker.schedule(this)
        runCatching {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) = changed()
            }
            if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, IntentFilter(Intent.ACTION_SCREEN_ON), Context.RECEIVER_NOT_EXPORTED)
            else registerReceiver(receiver, IntentFilter(Intent.ACTION_SCREEN_ON))
            manager.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = changed()
                override fun onLost(network: Network) = changed()
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = changed()
                override fun onLinkPropertiesChanged(network: Network, props: android.net.LinkProperties) = changed()
            })
        }
        // Passive callback, no request to establish a mobile data connection.
        // Works while the app process is alive; widget periodic update remains the fallback.
        runCatching {
            manager.registerNetworkCallback(NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build(), object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = changed()
                override fun onLost(network: Network) = changed()
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = changed()
            })
        }
    }
}
