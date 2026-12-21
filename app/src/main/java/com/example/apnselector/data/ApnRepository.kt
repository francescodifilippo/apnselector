package com.example.apnselector.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager

enum class ReadState { OK, EMPTY, DENIED, UNAVAILABLE, ERROR }

data class ApnProbe(val uri: String, val state: ReadState, val detail: String)
data class ConnectionApn(val names: List<String>, val detail: String, val visibleNetworks: Int)
data class ApnSnapshot(
    val rows: List<ApnInfo>,
    val listProbe: ApnProbe,
    val preferred: ApnInfo?,
    val connection: ConnectionApn,
    val probes: List<ApnProbe>,
    val subId: Int
) {
    val connectedLabel: String?
        get() = connection.names.singleOrNull()
    val listMessage: String
        get() = when (listProbe.state) {
            ReadState.OK -> "Configured APNs"
            ReadState.EMPTY -> "No configured APNs returned"
            ReadState.DENIED -> "Configured APNs: access restricted by Android"
            ReadState.UNAVAILABLE -> "Configured APNs: provider unavailable"
            ReadState.ERROR -> "Configured APNs: read error"
        }
    val connectionMessage: String
        get() = when {
            connectedLabel != null -> "Connected APN: " + connectedLabel
            connection.names.size > 1 -> "Connected APNs: " + connection.names.joinToString(", ")
            connection.visibleNetworks > 0 -> "Connected APN not exposed by Android"
            else -> connection.detail
        }
}

object ApnRepository {
    private const val BASE = "content://telephony/carriers"
    private const val SIM = "$BASE/sim_apn_list"
    private const val PREFERRED = "$BASE/preferapn"
    private val projection = arrayOf("_id", "name", "apn", "type")

    private data class Query(val rows: List<ApnInfo>, val probe: ApnProbe)

    private fun query(context: Context, uri: String, selection: String? = null,
                      args: Array<String>? = null): Query {
        fun failed(state: ReadState, detail: String) =
            Query(emptyList(), ApnProbe(uri, state, detail))
        return try {
            val cursor = context.contentResolver.query(
                Uri.parse(uri), projection, selection, args, null
            ) ?: return failed(ReadState.UNAVAILABLE, "Null cursor")
            cursor.use {
                val id = it.getColumnIndexOrThrow("_id")
                val name = it.getColumnIndexOrThrow("name")
                val apn = it.getColumnIndexOrThrow("apn")
                val type = it.getColumnIndexOrThrow("type")
                val rows = mutableListOf<ApnInfo>()
                while (it.moveToNext()) {
                    rows += ApnInfo(it.getInt(id), it.getString(name).orEmpty(),
                        it.getString(apn).orEmpty(), it.getString(type).orEmpty(), false)
                }
                Query(rows, ApnProbe(uri, if (rows.isEmpty()) ReadState.EMPTY else ReadState.OK,
                    "${rows.size} row(s)"))
            }
        } catch (_: SecurityException) {
            failed(ReadState.DENIED, "SecurityException: privileged APN access required")
        } catch (_: IllegalArgumentException) {
            failed(ReadState.UNAVAILABLE, "IllegalArgumentException: URI or columns unsupported")
        } catch (e: Exception) {
            failed(ReadState.ERROR, e.javaClass.simpleName)
        }
    }

    @Suppress("DEPRECATION")
    private fun connected(context: Context): ConnectionApn {
        val manager = context.getSystemService(ConnectivityManager::class.java)
            ?: return ConnectionApn(emptyList(), "Connectivity service unavailable", 0)
        return try {
            val mobile = manager.allNetworks.mapNotNull { network ->
                val caps = manager.getNetworkCapabilities(network) ?: return@mapNotNull null
                if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
                    !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)) {
                    return@mapNotNull null
                }
                val info = manager.getNetworkInfo(network) ?: if (network == manager.activeNetwork) manager.activeNetworkInfo else null
                if (info != null && !info.isConnected) return@mapNotNull null
                // The legacy cellular NetworkInfo may contain the APN supplied by telephony.
                // Never substitute the carrier name, network type, SSID, or a guessed APN.
                val name = info?.extraInfo?.trim()?.takeIf {
                    it.isNotBlank() && !it.equals("unknown", true) &&
                        !it.equals("<unknown ssid>", true) && !it.equals("null", true)
                }
                Pair(network, name)
            }
            val default = manager.activeNetwork
            val active = mobile.firstOrNull { it.first == default }
            val names = if (active != null) listOfNotNull(active.second)
                else mobile.mapNotNull { it.second }.distinct()
            // If not all visible connections disclose a name, do not infer a single APN.
            val complete = active != null || mobile.all { it.second != null }
            ConnectionApn(if (complete) names else emptyList(),
                when {
                    mobile.isEmpty() -> "No visible mobile Internet connection"
                    !complete || names.isEmpty() -> "NetworkInfo.extraInfo unavailable"
                    active != null -> "Default cellular network: NetworkInfo.extraInfo"
                    else -> "Visible cellular network(s): NetworkInfo.extraInfo"
                }, mobile.size)
        } catch (_: SecurityException) {
            ConnectionApn(emptyList(), "Network access denied", 0)
        } catch (e: Exception) {
            ConnectionApn(emptyList(), "Network read error: " + e.javaClass.simpleName, 0)
        }
    }

    fun snapshot(context: Context, diagnostics: Boolean = false): ApnSnapshot {
        val subId = runCatching { SubscriptionManager.getDefaultDataSubscriptionId() }.getOrDefault(-1)
        val probes = mutableListOf<ApnProbe>()
        fun read(uri: String, selection: String? = null, args: Array<String>? = null): Query =
            query(context, uri, selection, args).also { probes += it.probe }

        // Match the subscription-specific SIM URI used by Android Settings.
        val primary = if (subId >= 0) read("$SIM/$subId", "user_visible!=0")
            else read(SIM, "user_visible!=0")
        val base = if (diagnostics || (primary.probe.state == ReadState.UNAVAILABLE && subId >= 0))
            read(SIM, "user_visible!=0") else null
        // Do not switch to a different subscription's list merely because this one is empty.
        var list = if (primary.probe.state == ReadState.UNAVAILABLE && base != null) base else primary
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            list.probe.state == ReadState.UNAVAILABLE) {
            val tm = context.getSystemService(TelephonyManager::class.java)
            val operator = runCatching {
                if (subId >= 0) tm?.createForSubscriptionId(subId)?.simOperator else tm?.simOperator
            }.getOrNull()
            if (!operator.isNullOrBlank()) {
                list = read(BASE, "numeric=? AND user_visible!=0", arrayOf(operator))
            }
        } else if (diagnostics) {
            // Probe the old URI without dumping the complete global carrier catalogue.
            read(BASE, "1=0")
        }
        val preferredQuery = if (subId >= 0) read("$PREFERRED/subId/$subId") else read(PREFERRED)
        if (diagnostics && subId >= 0) read(PREFERRED)
        val preferred = preferredQuery.rows.singleOrNull()
        val connection = connected(context)
        val name = connection.names.singleOrNull()
        val candidates = if (name == null) emptyList() else list.rows.filter {
            it.apn.equals(name, ignoreCase = true) &&
                (it.type.isBlank() || it.type.split(",").any { type ->
                    type.trim().equals("default", true) || type.trim() == "*"
                })
        }
        // Multiple profiles may share an APN string. Do not mark an arbitrary row active.
        val active = candidates.singleOrNull()
        val rows = list.rows.map { it.copy(isActive = active != null && it.id == active.id) }
            .sortedWith(compareByDescending<ApnInfo> { it.isActive }.thenBy { it.name.lowercase() })
        return ApnSnapshot(rows, list.probe, preferred, connection, probes, subId)
    }

    fun hasPhonePermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED
}
