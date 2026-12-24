package com.example.apnselector

import android.os.Bundle
import android.content.Intent
import android.widget.*
import android.view.Gravity
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.example.apnselector.data.WidgetState
import com.example.apnselector.data.ColorContrast
import com.example.apnselector.util.WidgetUpdateHelper

class ColorsActivity : AppCompatActivity() {
    private var selected: String? = null
    private lateinit var root: LinearLayout
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun label(s: String, size: Float = 16f) = TextView(this).apply { text=s; textSize=size; setPadding(0,dp(8),0,dp(8)) }
    private fun button(s: String, action: () -> Unit) = MaterialButton(this).apply { text=s; setOnClickListener { action() } }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selected = WidgetState.prefs(this).getString("last",null)
        val scroll = ScrollView(this)
        root = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(20),dp(12),dp(20),dp(20)) }
        scroll.addView(root)
        setContentView(scroll)
        ViewCompat.setOnApplyWindowInsetsListener(scroll) { v,i ->
            val bars=i.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom); i
        }
        render()
    }
    private fun key() = selected?.let { "color:"+it } ?: "fallback"
    private fun persist(color: Int) {
        WidgetState.prefs(this).edit().putInt(key(),color).apply()
        WidgetUpdateHelper.requestBroadcast(this)
    }
    private fun save(color: Int) {
        WidgetState.prefs(this).edit().putInt(key(),color).apply()
        WidgetUpdateHelper.requestBroadcast(this)
        render()
    }
    private fun render() {
        root.removeAllViews()
        root.addView(label("Netblem · APN colors",24f))
        val color=WidgetState.color(this,selected)
        val card=MaterialCardView(this).apply { radius=dp(16).toFloat(); setCardBackgroundColor(color) }
        val preview=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER; setPadding(dp(12),dp(12),dp(12),dp(12)) }
        for (s in listOf("APN",selected ?: "Unknown APN")) preview.addView(label(s).apply { gravity=Gravity.CENTER; setTextColor(ColorContrast.foreground(color)) })
        card.addView(preview); root.addView(card)
        root.addView(label("APN"))
        for (name in listOf<String?>(null)+WidgetState.known(this)) {
            root.addView(button((if (name==selected) "✓ " else "")+(name ?: "Unknown APN")) { selected=name; render() })
        }
        root.addView(button("Add APN") {
            val input=EditText(this).apply { isSingleLine=true; hint="APN" }
            MaterialAlertDialogBuilder(this).setTitle("Add APN").setView(input).setPositiveButton("Add") { _,_ ->
                val name=input.text.toString().trim()
                if(name.isNotEmpty()) { WidgetState.remember(this,name); selected=name; render() }
            }.setNegativeButton(android.R.string.cancel,null).show()
        })
        root.addView(label("Palette"))
        for (group in WidgetState.palette.chunked(4)) {
            val row=LinearLayout(this)
            for (value in group) row.addView(button(if(value==color) "✓" else " ") { save(value) }.apply {
                backgroundTintList=android.content.res.ColorStateList.valueOf(value)
                setTextColor(ColorContrast.foreground(value))
                contentDescription=String.format("#%06X",value and 0xffffff)
            },LinearLayout.LayoutParams(0,dp(52),1f))
            root.addView(row)
        }
        root.addView(label("Custom color"))
        val wheel=ColorWheel(this,color)
        root.addView(wheel,LinearLayout.LayoutParams(-1,dp(240)))
        val brightness=SeekBar(this).apply { max=100; progress=(wheel.brightness*100).toInt(); contentDescription="Brightness" }
        root.addView(label("Brightness"))
        root.addView(brightness)
        fun previewColor(value:Int) {
            card.setCardBackgroundColor(value)
            for(i in 0 until preview.childCount) (preview.getChildAt(i) as TextView).setTextColor(ColorContrast.foreground(value))
        }
        wheel.changed={ value, done -> previewColor(value); if(done) persist(value) }
        brightness.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar:SeekBar?,p:Int,fromUser:Boolean) { if(fromUser) { wheel.brightness=p/100f; previewColor(wheel.color()) } }
            override fun onStartTrackingTouch(bar:SeekBar?) {}
            override fun onStopTrackingTouch(bar:SeekBar?) { persist(wheel.color()) }
        })
        root.addView(button("Reset selected color") {
            WidgetState.prefs(this).edit().remove(key()).apply()
            WidgetUpdateHelper.requestBroadcast(this); render()
        })
        root.addView(button("Privacy policy") { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://francescodifilippo.github.io/Netblem/privacy/"))) })
    }
}
