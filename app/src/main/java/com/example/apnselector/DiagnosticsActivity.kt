package com.example.apnselector

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.apnselector.data.ApnRepository
import com.example.apnselector.util.WidgetUpdateHelper
import com.example.apnselector.widget.ApnSettingsActivity
import java.util.concurrent.Executors

class DiagnosticsActivity : AppCompatActivity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var report: TextView
    private lateinit var permit: Button
    private lateinit var copy: Button
    private var generation = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }
        val scroll = ScrollView(this).apply { addView(root); isFillViewport = true }
        setContentView(scroll)
        ViewCompat.setOnApplyWindowInsetsListener(scroll) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        root.addView(TextView(this).apply { text = "APN Selector"; textSize = 26f })
        root.addView(TextView(this).apply {
            text = "APN access diagnostics\nWidgets open the system APN settings. They never change APNs."
            textSize = 15f
        })
        fun button(label: String, action: () -> Unit): Button =
            Button(this).apply { text = label; setOnClickListener { action() }; root.addView(this) }

        button("Open APN settings") { startActivity(Intent(this, ApnSettingsActivity::class.java)) }
        permit = button("Grant phone permission") {
            requestPermissions(arrayOf(Manifest.permission.READ_PHONE_STATE), 1)
        }
        button("App permissions") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + packageName)))
        }
        button("Refresh diagnostics and widgets") { refresh() }
        copy = button("Copy diagnostics") {
            getSystemService(ClipboardManager::class.java)?.setPrimaryClip(
                ClipData.newPlainText("APN diagnostics", report.text))
        }.apply { isEnabled = false }
        report = TextView(this).apply {
            text = "Reading…"
            textSize = 15f
            setTextIsSelectable(true)
        }
        root.addView(report)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        if (code == 1) refresh()
    }

    private fun refresh() {
        val token = ++generation
        permit.visibility = if (ApnRepository.hasPhonePermission(this)) View.GONE else View.VISIBLE
        report.text = "Reading…"
        copy.isEnabled = false
        worker.execute {
            val result = runCatching {
                val snapshot = ApnRepository.snapshot(applicationContext, diagnostics = true)
                buildString {
                    appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                    appendLine("Target SDK: ${applicationInfo.targetSdkVersion}")
                    appendLine("Default data subscription: ${if (snapshot.subId >= 0) snapshot.subId else "unavailable"}")
                    appendLine()
                    listOf("READ_PHONE_STATE", "ACCESS_NETWORK_STATE", "WRITE_APN_SETTINGS",
                        "READ_PRECISE_PHONE_STATE").forEach { name ->
                        val granted = checkSelfPermission("android.permission." + name) ==
                            android.content.pm.PackageManager.PERMISSION_GRANTED
                        appendLine("$name: " + if (granted) "granted" else "not granted")
                    }
                    appendLine()
                    appendLine(snapshot.connectionMessage)
                    appendLine(snapshot.connection.detail)
                    appendLine("Visible cellular Internet networks: ${snapshot.connection.visibleNetworks}")
                    appendLine("Preferred APN: " +
                        (snapshot.preferred?.apn?.takeIf { it.isNotBlank() } ?: "not available"))
                    appendLine(snapshot.listMessage)
                    snapshot.rows.forEach {
                        appendLine((if (it.isActive) "✓ " else "• ") +
                            it.name.ifBlank { it.apn } + " / " + it.apn)
                    }
                    appendLine()
                    appendLine("Telephony provider probes (read-only)")
                    snapshot.probes.forEach {
                        appendLine(it.uri)
                        appendLine("  ${it.state}: ${it.detail}")
                    }
                    appendLine()
                    append("Android restricts APN database access to privileged apps or carriers. " +
                        "Phone permission alone does not grant that access. " +
                        "Connected APN uses legacy cellular network metadata when provided by the system.")
                }
            }.getOrElse { "Diagnostic error: " + it.javaClass.simpleName }
            runOnUiThread {
                if (!isDestroyed && token == generation) {
                    report.text = result
                    copy.isEnabled = true
                }
            }
        }
        WidgetUpdateHelper.requestBroadcast(this)
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }
}
