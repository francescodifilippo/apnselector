package com.example.apnselector

import android.app.Application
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
            handler.removeCallbacks(update)
            handler.postDelayed(update, 500)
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
