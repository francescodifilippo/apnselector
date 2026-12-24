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
            setOnClickListener { showColors() }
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
    private fun showColors() {
        val state = com.example.apnselector.data.WidgetState
        val names = state.known(this)
        val options = listOf("Unknown APN","Add APN") + names
        android.app.AlertDialog.Builder(this).setTitle("APN colors").setItems(options.toTypedArray()) { _, i ->
            if(i == 1) {
                val input = android.widget.EditText(this)
                android.app.AlertDialog.Builder(this).setTitle("APN").setView(input).setPositiveButton("Add") { _, _ ->
                    val name = input.text.toString().trim()
                    if(name.isNotEmpty()) { state.remember(this,name); chooseColor(name) }
                }.setNegativeButton(android.R.string.cancel,null).show()
            } else chooseColor(if(i == 0) null else names[i-2])
        }.show()
    }
    private fun chooseColor(name: String?) {
        val state = com.example.apnselector.data.WidgetState
        val labels = arrayOf("Blue","Teal","Purple","Slate","Orange","Charcoal","Green")
        android.app.AlertDialog.Builder(this).setTitle(name ?: "Unknown APN").setItems(labels) { _, i ->
            state.prefs(this).edit().putInt(if(name == null) "fallback" else "color:"+name,state.palette[i]).apply()
            WidgetUpdateHelper.requestBroadcast(this)
        }.show()
    }
    override fun onResume() {
        super.onResume()
        WidgetUpdateHelper.requestBroadcast(this)
    }
}
