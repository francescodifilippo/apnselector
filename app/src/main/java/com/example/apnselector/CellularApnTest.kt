package com.example.apnselector

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.ScrollView
import android.widget.TextView
import com.example.apnselector.data.ApnRepository

@Suppress("DEPRECATION")
class CellularApnTest(private val activity: DiagnosticsActivity) {
    private val cm = activity.getSystemService(ConnectivityManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val started = SystemClock.elapsedRealtime()
    private val report = StringBuilder()
    private lateinit var output: TextView
    private var registered = false
    private var finished = false
    private fun log(message: String) {
        report.append(SystemClock.elapsedRealtime() - started).append(" ms | ").append(message).append('\n')
        output.text = report.toString()
    }
    private fun inspect(network: Network) {
        val info = runCatching { cm.getNetworkInfo(network) }
        log("T3 extraInfo=" + info.fold({ it?.extraInfo ?: "unavailable" }, { it.javaClass.simpleName }))
        val snapshot = ApnRepository.connected(activity)
        log("T1 repeat: " + snapshot.names + " | " + snapshot.detail)
    }
    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (finished) return
            log("T2 cellular network available")
            inspect(network)
        }
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            if (finished) return
            log("T4 capabilities changed; internet=" + caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            inspect(network)
        }
        override fun onLost(network: Network) {
            if (!finished) log("T4 cellular network lost")
        }
        override fun onUnavailable() {
            if (!finished) { log("T2 unavailable or timed out"); finish() }
        }
    }
    private val timeout = Runnable { finish() }
    private fun finish() {
        if (finished) return
        finished = true
        handler.removeCallbacks(timeout)
        if (registered) {
            val result = runCatching { cm.unregisterNetworkCallback(callback) }
            log("T2 release: " + result.fold({ "OK" }, { it.javaClass.simpleName }))
            registered = false
        }
        log("Test finished")
    }
    fun show() {
        output = TextView(activity).apply { setTextIsSelectable(true); setPadding(24,24,24,24) }
        val scroll = ScrollView(activity).apply { addView(output) }
        val dialog = AlertDialog.Builder(activity).setTitle("Cellular APN test")
            .setView(scroll).setPositiveButton("Close", null)
            .setNeutralButton("Copy report", null).create()
        dialog.setOnDismissListener { finish() }
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
            val clipboard = activity.getSystemService(ClipboardManager::class.java)
            clipboard.setPrimaryClip(ClipData.newPlainText("Netblem APN test", report.toString()))
        }
        log("Netblem 1.6.1 | Android " + android.os.Build.VERSION.SDK_INT)
        log("Wi-Fi default=" + (cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true))
        val snapshot = ApnRepository.connected(activity)
        log("T1 baseline: " + snapshot.names + " | " + snapshot.detail + " | networks=" + snapshot.visibleNetworks)
        try {
            val request = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
            log("T2 requesting cellular Internet for at most 15 seconds; no app traffic")
            cm.requestNetwork(request, callback, handler, 15000)
            registered = true
            handler.postDelayed(timeout, 15000)
        } catch (e: Exception) {
            log("T2 error: " + e.javaClass.simpleName)
            finish()
        }
    }
}
