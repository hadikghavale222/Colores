package com.example.colores

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import kotlin.math.abs
import kotlin.math.roundToInt

class ColorPickerViewModel : ViewModel() {

    // ── Core HSV state ───────────────────────────────────────────────────────
    var hue        by mutableStateOf(220f)   // 0–360
    var saturation by mutableStateOf(0.75f)  // 0–1
    var value      by mutableStateOf(0.85f)  // 0–1
    var alpha      by mutableStateOf(1f)      // 0–1

    // ── Format tab ──────────────────────────────────────────────────────────
    var selectedFormat by mutableStateOf(ColorFormat.HEX)

    // ── History ──────────────────────────────────────────────────────────────
    val history = mutableStateListOf<Color>()

    // ── Derived: current color ───────────────────────────────────────────────
    val currentColor: Color
        get() = hsvToColor(hue, saturation, value, alpha)

    // ── Derived: formatted strings ───────────────────────────────────────────
    val hexString: String
        get() {
            val c = hsvToColor(hue, saturation, value, 1f)
            val r = (c.red   * 255).roundToInt()
            val g = (c.green * 255).roundToInt()
            val b = (c.blue  * 255).roundToInt()
            return if (alpha < 1f) {
                val a = (alpha * 255).roundToInt()
                "#%02X%02X%02X%02X".format(r, g, b, a)
            } else {
                "#%02X%02X%02X".format(r, g, b)
            }
        }

    val rgbString: String
        get() {
            val c = hsvToColor(hue, saturation, value, 1f)
            val r = (c.red   * 255).roundToInt()
            val g = (c.green * 255).roundToInt()
            val b = (c.blue  * 255).roundToInt()
            return if (alpha < 1f) "rgba($r, $g, $b, ${"%.2f".format(alpha)})"
            else "rgb($r, $g, $b)"
        }

    val hslString: String
        get() {
            val (h, s, l) = rgbToHsl(hsvToColor(hue, saturation, value, 1f))
            return if (alpha < 1f)
                "hsla(${h.roundToInt()}, ${(s * 100).roundToInt()}%, ${(l * 100).roundToInt()}%, ${"%.2f".format(alpha)})"
            else
                "hsl(${h.roundToInt()}, ${(s * 100).roundToInt()}%, ${(l * 100).roundToInt()}%)"
        }

    val hsvString: String
        get() = "hsv(${hue.roundToInt()}, ${(saturation * 100).roundToInt()}%, ${(value * 100).roundToInt()}%)"

    val displayString: String
        get() = when (selectedFormat) {
            ColorFormat.HEX -> hexString
            ColorFormat.RGB -> rgbString
            ColorFormat.HSL -> hslString
            ColorFormat.HSV -> hsvString
        }

    // ── Derived: harmonies ───────────────────────────────────────────────────
    val complementary: Color
        get() = hsvToColor((hue + 180f) % 360f, saturation, value, alpha)

    val triadicA: Color
        get() = hsvToColor((hue + 120f) % 360f, saturation, value, alpha)

    val triadicB: Color
        get() = hsvToColor((hue + 240f) % 360f, saturation, value, alpha)

    val analogousA: Color
        get() = hsvToColor((hue + 30f) % 360f, saturation, value, alpha)

    val analogousB: Color
        get() = hsvToColor((hue - 30f + 360f) % 360f, saturation, value, alpha)

    val splitCompA: Color
        get() = hsvToColor((hue + 150f) % 360f, saturation, value, alpha)

    val splitCompB: Color
        get() = hsvToColor((hue + 210f) % 360f, saturation, value, alpha)

    // ── Derived: shades (9 steps: darkest → lightest) ───────────────────────
    val shades: List<Color>
        get() = (0 until 9).map { i ->
            val v = 0.1f + i * (0.9f / 8f)
            hsvToColor(hue, saturation, v, alpha)
        }

    // ── Actions ──────────────────────────────────────────────────────────────
    fun setHsv(h: Float, s: Float, v: Float) {
        hue        = h.coerceIn(0f, 360f)
        saturation = s.coerceIn(0f, 1f)
        value      = v.coerceIn(0f, 1f)
    }

    fun setFromColor(color: Color) {
        val (h, s, v) = colorToHsv(color)
        hue        = h
        saturation = s
        value      = v
        alpha      = color.alpha
    }

    fun saveToHistory() {
        val c = currentColor
        if (history.firstOrNull() == c) return
        history.add(0, c)
        if (history.size > 12) history.removeAt(history.lastIndex)
    }

    // ── Color math ───────────────────────────────────────────────────────────
    fun hsvToColor(h: Float, s: Float, v: Float, a: Float = 1f): Color {
        val hh = (h % 360f + 360f) % 360f
        val i = (hh / 60f).toInt()
        val ff = hh / 60f - i
        val p = v * (1f - s)
        val q = v * (1f - s * ff)
        val t = v * (1f - s * (1f - ff))
        val (r, g, b) = when (i) {
            0 -> Triple(v, t, p)
            1 -> Triple(q, v, p)
            2 -> Triple(p, v, t)
            3 -> Triple(p, q, v)
            4 -> Triple(t, p, v)
            else -> Triple(v, p, q)
        }
        return Color(r, g, b, a)
    }

    private fun colorToHsv(color: Color): Triple<Float, Float, Float> {
        val r = color.red; val g = color.green; val b = color.blue
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        val v = max
        val s = if (max == 0f) 0f else delta / max
        val h = if (delta == 0f) 0f else when (max) {
            r -> 60f * (((g - b) / delta) % 6f)
            g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }
        return Triple((h + 360f) % 360f, s, v)
    }

    private fun rgbToHsl(color: Color): Triple<Float, Float, Float> {
        val r = color.red; val g = color.green; val b = color.blue
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val l = (max + min) / 2f
        val delta = max - min
        val s = if (delta == 0f) 0f else delta / (1f - abs(2f * l - 1f))
        val h = if (delta == 0f) 0f else when (max) {
            r -> 60f * (((g - b) / delta) % 6f)
            g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }
        return Triple((h + 360f) % 360f, s, l)
    }

    // ── Luminance helper (for contrast) ─────────────────────────────────────
    fun luminance(color: Color): Float {
        fun linearize(c: Float) = if (c <= 0.03928f) c / 12.92f else ((c + 0.055f) / 1.055f)
        val r = linearize(color.red)
        val g = linearize(color.green)
        val b = linearize(color.blue)
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    fun contrastColor(bg: Color): Color =
        if (luminance(bg) > 0.4f) Color(0xFF111111) else Color(0xFFFFFFFF)
}

enum class ColorFormat { HEX, RGB, HSL, HSV }
