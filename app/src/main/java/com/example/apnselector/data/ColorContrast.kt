package com.example.apnselector.data
import kotlin.math.pow
object ColorContrast {
    fun foreground(color: Int): Int {
        fun linear(shift: Int): Double {
            val x = ((color ushr shift) and 255) / 255.0
            return if (x <= 0.04045) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
        }
        val l = 0.2126 * linear(16) + 0.7152 * linear(8) + 0.0722 * linear(0)
        return if ((l + 0.05) / 0.05 >= 1.05 / (l + 0.05)) 0xff000000.toInt() else 0xffffffff.toInt()
    }
    fun parse(hex: String): Int? {
        val s = hex.trim().removePrefix("#")
        return if (s.matches(Regex("[0-9a-fA-F]{6}"))) (s.toLong(16) or 0xff000000L).toInt() else null
    }
}
