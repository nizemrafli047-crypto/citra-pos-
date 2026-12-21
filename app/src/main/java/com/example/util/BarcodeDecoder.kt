package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

/**
 * Pure Kotlin EAN-13 / EAN-8 / UPC-A 1D barcode decoder ported from the HTML jsDecode logic.
 * Works on both CameraX luminance planes and Bitmaps from the photo picker.
 */
object BarcodeDecoder {
    private val L_CODE = mapOf(
        "0001101" to 0, "0011001" to 1, "0010011" to 2, "0111101" to 3, "0100011" to 4,
        "0110001" to 5, "0101111" to 6, "0111011" to 7, "0110111" to 8, "0001011" to 9
    )
    private val G_CODE = mapOf(
        "0100111" to 0, "0110011" to 1, "0011011" to 2, "0100001" to 3, "0011101" to 4,
        "0111001" to 5, "0000101" to 6, "0010001" to 7, "0001001" to 8, "0101111" to 9
    )
    private val R_CODE = mapOf(
        "1110010" to 0, "1100110" to 1, "1101100" to 2, "1000010" to 3, "1011100" to 4,
        "1001110" to 5, "1010000" to 6, "1000100" to 7, "1001000" to 8, "1110100" to 9
    )
    private val PARITY = mapOf(
        "LLLLLL" to 0, "LLGLGG" to 1, "LLGGLG" to 2, "LLGGGL" to 3, "LGLLGG" to 4,
        "LGGLLG" to 5, "LGGGLL" to 6, "LGLGLG" to 7, "LGLGGL" to 8, "LGGLGL" to 9
    )

    fun decodeLuma(luma: ByteArray, width: Int, height: Int, rowStride: Int): String? {
        if (width < 80 || height < 20) return null
        val yFracs = floatArrayOf(0.5f, 0.4f, 0.6f, 0.3f, 0.7f)
        for (frac in yFracs) {
            val y = (height * frac).toInt().coerceIn(0, height - 1)
            val rowOffset = y * rowStride
            if (rowOffset + width > luma.size) continue
            val line = IntArray(width) { i -> luma[rowOffset + i].toInt() and 0xFF }
            decodeScanline(line)?.let { return it }
            decodeScanline(line.reversedArray())?.let { return it }
        }
        return null
    }

    fun decodeBitmap(bitmap: Bitmap): String? {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 60 || h < 20) return null
        val pixels = IntArray(w)
        val yFracs = floatArrayOf(0.5f, 0.35f, 0.65f, 0.25f, 0.75f, 0.45f, 0.55f)
        for (frac in yFracs) {
            val y = (h * frac).toInt().coerceIn(0, h - 1)
            bitmap.getPixels(pixels, 0, w, 0, y, w, 1)
            val line = IntArray(w) { i ->
                val c = pixels[i]
                ((Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000)
            }
            decodeScanline(line)?.let { return it }
            decodeScanline(line.reversedArray())?.let { return it }
        }
        return null
    }

    private fun decodeScanline(line: IntArray): String? {
        var minV = 255
        var maxV = 0
        for (v in line) {
            if (v < minV) minV = v
            if (v > maxV) maxV = v
        }
        if (maxV - minV < 38) return null
        val thresh = (minV + maxV) / 2
        val bits = BooleanArray(line.size) { line[it] < thresh } // true = dark bar

        val runs = mutableListOf<Int>()
        var cur = bits[0]
        var count = 1
        var firstDark = if (cur) 0 else 1
        for (i in 1 until bits.size) {
            if (bits[i] == cur) {
                count++
            } else {
                runs.add(count)
                cur = bits[i]
                count = 1
            }
        }
        runs.add(count)
        if (runs.size < 35) return null

        // Scan start guard (1,1,1) aligned to dark bar
        var i = firstDark
        while (i + 58 < runs.size) {
            val s0 = runs[i]
            val s1 = runs[i + 1]
            val s2 = runs[i + 2]
            val unit = (s0 + s1 + s2) / 3.0
            if (unit >= 0.8 && abs(s0 - unit) < unit * 0.55 && abs(s1 - unit) < unit * 0.55 && abs(s2 - unit) < unit * 0.55) {
                // Try EAN-13 (59 runs)
                decodeEan13(runs, i, unit)?.let { return it }
            }
            if (i + 42 < runs.size && unit >= 0.8 && abs(s0 - unit) < unit * 0.55 && abs(s1 - unit) < unit * 0.55 && abs(s2 - unit) < unit * 0.55) {
                // Try EAN-8 (43 runs)
                decodeEan8(runs, i, unit)?.let { return it }
            }
            i += 2
        }
        return null
    }

    private fun decodeDigitBits(runs: List<Int>, start: Int, unit: Double): String? {
        val sb = StringBuilder()
        var isBar = start % 2 == 0 // approximated via caller pattern
        for (k in 0 until 4) {
            val w = (runs[start + k] / unit).let { v ->
                when {
                    v < 1.5 -> 1
                    v < 2.5 -> 2
                    v < 3.5 -> 3
                    v < 4.7 -> 4
                    else -> return null
                }
            }
            val ch = if (k % 2 == 0) '0' else '1' // caller adjusts polarity
            repeat(w) { sb.append(ch) }
        }
        isBar = !isBar
        return if (sb.length == 7) sb.toString() else null
    }

    private fun decodeEan13(runs: List<Int>, start: Int, unit: Double): String? {
        if (start + 59 > runs.size) return null
        val leftDigits = IntArray(6)
        val parityStr = StringBuilder()
        for (d in 0 until 6) {
            val raw = decodeDigitBits(runs, start + 3 + d * 4, unit) ?: return null
            val bits = raw // left side starts with space ('0'), bar ('1')
            val l = L_CODE[bits]
            val g = G_CODE[bits]
            when {
                l != null -> { leftDigits[d] = l; parityStr.append('L') }
                g != null -> { leftDigits[d] = g; parityStr.append('G') }
                else -> return null
            }
        }
        val first = PARITY[parityStr.toString()] ?: return null
        val rightDigits = IntArray(6)
        for (d in 0 until 6) {
            val raw = decodeDigitBits(runs, start + 32 + d * 4, unit) ?: return null
            // right side starts with bar ('1'), invert
            val bits = raw.map { if (it == '0') '1' else '0' }.joinToString("")
            val r = R_CODE[bits] ?: return null
            rightDigits[d] = r
        }
        val code = buildString {
            append(first)
            leftDigits.forEach { append(it) }
            rightDigits.forEach { append(it) }
        }
        return if (verifyEanChecksum(code)) code else null
    }

    private fun decodeEan8(runs: List<Int>, start: Int, unit: Double): String? {
        if (start + 43 > runs.size) return null
        val sb = StringBuilder()
        for (d in 0 until 4) {
            val raw = decodeDigitBits(runs, start + 3 + d * 4, unit) ?: return null
            val l = L_CODE[raw] ?: return null
            sb.append(l)
        }
        for (d in 0 until 4) {
            val raw = decodeDigitBits(runs, start + 24 + d * 4, unit) ?: return null
            val bits = raw.map { if (it == '0') '1' else '0' }.joinToString("")
            val r = R_CODE[bits] ?: return null
            sb.append(r)
        }
        val code = sb.toString()
        return if (verifyEanChecksum(code)) code else null
    }

    private fun verifyEanChecksum(code: String): Boolean {
        if (code.length != 13 && code.length != 8) return false
        var sum = 0
        val len = code.length
        for (i in 0 until len - 1) {
            val digit = code[i] - '0'
            val weight = if ((len - 2 - i) % 2 == 0) 3 else 1
            sum += digit * weight
        }
        val check = (10 - (sum % 10)) % 10
        return check == (code.last() - '0')
    }
}
