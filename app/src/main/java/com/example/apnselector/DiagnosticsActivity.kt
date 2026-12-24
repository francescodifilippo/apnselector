package com.example.apnselector
import android.os.Bundle
import android.content.Intent
import android.widget.Button
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.apnselector.widget.ApnSettingsActivity
import com.example.apnselector.util.WidgetUpdateHelper

class DiagnosticsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
        }
        root.addView(Button(this).apply {
            text = "APN"
            setOnClickListener { startActivity(Intent(this@DiagnosticsActivity, ApnSettingsActivity::class.java)) }
        })
        root.addView(Button(this).apply {
            text = if (java.util.Locale.getDefault().language == "it") "Informativa privacy" else "Privacy policy"
            setOnClickListener {
                val url = android.net.Uri.parse("https://francescodifilippo.github.io/netblem/privacy/")
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, url))
                } catch (_: android.content.ActivityNotFoundException) {
                    android.app.AlertDialog.Builder(this@DiagnosticsActivity)
                        .setMessage(url.toString()).setPositiveButton(android.R.string.ok, null).show()
                }
            }
        })
        root.addView(Button(this).apply {
            text = "APN colors"
            setOnClickListener { startActivity(Intent(this@DiagnosticsActivity, ColorsActivity::class.java)) }
        })
        root.addView(Button(this).apply {
            text = "Test Cellular APN"
            setOnClickListener { CellularApnTest(this@DiagnosticsActivity).show() }
        })
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }
    override fun onResume() {
        super.onResume()
        WidgetUpdateHelper.requestBroadcast(this)
    }
}
