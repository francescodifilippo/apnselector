package com.example.apnselector.data

import android.content.Context
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.os.Build

object WidgetState {
    const val DEFAULT = 0xff1565c0.toInt()
    const val OPEN = 0xffc62828.toInt()
    const val WEAK = 0xfffbc02d.toInt()
    val palette = listOf(DEFAULT, 0xff008577.toInt(), 0xff6a1b9a.toInt(), 0xff455a64.toInt(), 0xffef6c00.toInt(), 0xff37474f.toInt(), 0xff2e7d32.toInt())
    fun prefs(c: Context) = c.getSharedPreferences("apn_widget", Context.MODE_PRIVATE)
    @Synchronized fun remember(c: Context, name: String) {
        val p = prefs(c)
        p.edit().putStringSet("known", p.getStringSet("known", emptySet()).orEmpty() + name).apply()
    }
    fun known(c: Context) = prefs(c).getStringSet("known", emptySet()).orEmpty().sorted()
    fun color(c: Context, name: String?) = prefs(c).getInt(if (name == null) "fallback" else "color:"+name, prefs(c).getInt("fallback", DEFAULT))
    data class State(val name: String?, val cached: Boolean, val wifi: Boolean, val security: Int, val color: Int)
    // 0 unknown, 1 open, 2 weak, 3 protected (protocol generation may be unavailable).
    fun security(type: Int): Int = when(type) {
        0 -> 1
        1 -> 2
        2,3,4,5,6,7,8,9,10,11,12,13 -> 3
        else -> 0
    }
    fun read(c: Context, connection: ConnectionApn): State {
        val cm = c.getSystemService(ConnectivityManager::class.java)
        val caps = runCatching { cm?.getNetworkCapabilities(cm.activeNetwork) }.getOrNull()
        val wifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val current = connection.names.singleOrNull()
        val p = prefs(c)
        if (current != null) {
            remember(c,current)
            p.edit().putString("last",current).apply()
        }
        val name = current ?: if (wifi) p.getString("last",null) else null
        val sec = if (wifi && Build.VERSION.SDK_INT >= 31) {
            runCatching { security((caps?.transportInfo as? WifiInfo)?.currentSecurityType ?: -1) }.getOrDefault(0)
        } else 0
        return State(name,current == null && name != null,wifi,sec,when(sec){1->OPEN;2->WEAK;else->color(c,name)})
    }
}
