package com.example.apnselector.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.SystemClock
import com.example.apnselector.data.ApnRepository
import com.example.apnselector.data.ConnectionApn
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

internal class ProbeGate(private val interval: Long = 60_000L) {
    private var last: Long? = null
    fun allow(now: Long, force: Boolean): Boolean {
        val previous = last
        if (!force && previous != null && now - previous < interval) return false
        last = now
        return true
    }
}

object CellularApnProbe {
    private val gate = ProbeGate()
    @Volatile private var suppressUntil = 0L
    private var recent: ConnectionApn? = null
    private var recentAt = 0L
    fun suppressNetworkEvents() = SystemClock.elapsedRealtime() < suppressUntil

    // Called only on background threads; serialization prevents overlapping widget requests.
    @Synchronized fun resolve(context: Context, force: Boolean): ConnectionApn {
        val ordinary = ApnRepository.connected(context)
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return ordinary
        val wifi = runCatching { cm.getNetworkCapabilities(cm.activeNetwork)
            ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true }.getOrDefault(false)
        if (!wifi || ordinary.names.isNotEmpty()) {
            recent = null
            return ordinary
        }
        val now = SystemClock.elapsedRealtime()
        if (!gate.allow(now, force)) {
            return recent?.takeIf { now - recentAt < 60_000L } ?: ordinary
        }
        recent = null
        val result = AtomicReference<ConnectionApn?>(null)
        val done = CountDownLatch(1)
        val callback = object : ConnectivityManager.NetworkCallback() {
            private fun inspect() {
                val value = ApnRepository.connected(context)
                if (value.names.size == 1 && result.compareAndSet(null, value)) done.countDown()
            }
            override fun onAvailable(network: Network) = inspect()
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = inspect()
            override fun onUnavailable() { done.countDown() }
        }
        var registered = false
        suppressUntil = now + 8_000L
        try {
            val request = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
            cm.requestNetwork(request, callback, 5000)
            registered = true
            done.await(5, TimeUnit.SECONDS)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } catch (e: Exception) {
            android.util.Log.w("Netblem", "Cellular probe: " + e.javaClass.simpleName)
        } finally {
            if (registered) runCatching { cm.unregisterNetworkCallback(callback) }
            suppressUntil = SystemClock.elapsedRealtime() + 3000L
        }
        return result.get()?.also {
            recent = it
            recentAt = SystemClock.elapsedRealtime()
        } ?: ordinary
    }
}
