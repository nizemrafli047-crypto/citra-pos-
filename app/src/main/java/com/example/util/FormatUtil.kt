package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private val ID_LOCALE: Locale = Locale.Builder().setLanguage("id").setRegion("ID").build()

fun fmtRp(value: Long): String {
    val nf = NumberFormat.getNumberInstance(ID_LOCALE)
    nf.isGroupingUsed = true
    return "Rp ${nf.format(value)}"
}

fun fmtRpShort(value: Long): String {
    val a = abs(value.toDouble())
    return when {
        a >= 1_000_000_000.0 -> String.format(ID_LOCALE, "Rp %.1fM", value / 1_000_000_000.0)
        a >= 1_000_000.0 -> String.format(ID_LOCALE, "Rp %.1fjt", value / 1_000_000.0)
        a >= 1_000.0 -> "Rp ${(value / 1_000.0).roundToInt()}rb"
        else -> fmtRp(value)
    }
}

fun formatNumberInput(raw: String): String {
    val digits = raw.filter { it.isDigit() }.trimStart('0')
    if (digits.isEmpty()) return ""
    val v = digits.toLongOrNull()?.coerceAtMost(999_999_999_999L) ?: return ""
    return NumberFormat.getNumberInstance(ID_LOCALE).format(v)
}

fun parseRupiah(raw: String): Long {
    val digits = raw.filter { it.isDigit() }
    if (digits.isEmpty()) return 0L
    return digits.toLongOrNull()?.coerceAtMost(999_999_999_999L) ?: 0L
}

fun nowIso(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date())
}

fun isoFromMillis(ms: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(ms))
}

fun parseIsoMillis(iso: String?): Long {
    if (iso.isNullOrBlank()) return 0L
    val formats = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd"
    )
    for (pattern in formats) {
        try {
            val sdf = SimpleDateFormat(pattern, Locale.US)
            if (pattern.endsWith("'Z'")) sdf.timeZone = TimeZone.getTimeZone("UTC")
            val d = sdf.parse(iso)
            if (d != null) return d.time
        } catch (_: Exception) {
        }
    }
    return 0L
}

fun dstr(ms: Long = System.currentTimeMillis()): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date(ms))
}

fun mstr(ms: Long = System.currentTimeMillis()): String = dstr(ms).take(7)

fun fmtDT(iso: String?): String {
    val ms = parseIsoMillis(iso)
    if (ms <= 0L) return "-"
    val sdf = SimpleDateFormat("dd MMM yyyy HH:mm", ID_LOCALE)
    return sdf.format(Date(ms))
}

fun fmtD(iso: String?): String {
    val ms = parseIsoMillis(iso)
    if (ms <= 0L) return "-"
    val sdf = SimpleDateFormat("dd MMM yyyy", ID_LOCALE)
    return sdf.format(Date(ms))
}

fun fmtDMillis(ms: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy", ID_LOCALE)
    return sdf.format(Date(ms))
}

fun fmtTopDate(): String {
    val sdf = SimpleDateFormat("EEEE, d MMMM yyyy", ID_LOCALE)
    return sdf.format(Date())
}

fun monthName(ym: String): String {
    return try {
        val parts = ym.split("-")
        val cal = Calendar.getInstance()
        cal.set(parts[0].toInt(), parts[1].toInt() - 1, 1, 0, 0, 0)
        SimpleDateFormat("MMMM yyyy", ID_LOCALE).format(cal.time)
    } catch (_: Exception) {
        ym
    }
}

fun sha256(input: String): String {
    val md = MessageDigest.getInstance("SHA-256")
    return md.digest(input.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
}

fun uid(prefix: String): String {
    val ts = java.lang.Long.toString(System.currentTimeMillis(), 36)
    val rnd = java.lang.Integer.toString((Math.random() * 46656).toInt(), 36)
    return "${prefix}_${ts}_${rnd}".replace(Regex("[^a-zA-Z0-9_-]"), "")
}

fun csvCell(value: Any?): String {
    var v = value?.toString().orEmpty()
    if (v.isNotEmpty() && v[0] in listOf('=', '+', '-', '@', '\t', '\r')) {
        v = "'$v"
    }
    return "\"${v.replace("\"", "\"\"")}\""
}

fun waPhone(raw: String?): String {
    var d = raw.orEmpty().filter { it.isDigit() }
    if (d.isEmpty()) return ""
    if (d.startsWith("0")) d = "62" + d.drop(1)
    if (!d.startsWith("62") && d.length < 11) d = "62$d"
    return d
}

fun pctDelta(cur: Long, prev: Long): Pair<String, Boolean?> {
    if (prev == 0L) return if (cur > 0L) "baru" to true else "—" to null
    val d = ((cur - prev).toDouble() / abs(prev.toDouble()) * 100.0).roundToInt()
    val txt = (if (d >= 0) "▲ +$d%" else "▼ $d%") + " vs sebelumnya"
    return txt to (d >= 0)
}

fun dateRangeFor(period: com.example.data.PeriodFilter, customFrom: String, customTo: String): Pair<Long, Long> {
    val now = Calendar.getInstance()
    val endOfToday = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
    }.timeInMillis
    return when (period) {
        com.example.data.PeriodFilter.TODAY -> {
            val start = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            start to endOfToday
        }
        com.example.data.PeriodFilter.WEEK -> {
            val start = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -6)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            start to endOfToday
        }
        com.example.data.PeriodFilter.MONTH -> {
            val start = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            start to endOfToday
        }
        com.example.data.PeriodFilter.LAST_MONTH -> {
            val startCal = Calendar.getInstance().apply {
                add(Calendar.MONTH, -1)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val endCal = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.DAY_OF_YEAR, -1)
                set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
            }
            startCal.timeInMillis to endCal.timeInMillis
        }
        com.example.data.PeriodFilter.CUSTOM -> {
            val f = parseIsoMillis(customFrom).takeIf { it > 0L } ?: 0L
            val tRaw = parseIsoMillis(customTo).takeIf { it > 0L } ?: endOfToday
            val t = Calendar.getInstance().apply {
                timeInMillis = tRaw
                set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
            }.timeInMillis
            f to t
        }
        com.example.data.PeriodFilter.ALL -> {
            val min = Calendar.getInstance().apply { set(2020, 0, 1, 0, 0, 0) }.timeInMillis
            min to max(endOfToday, now.timeInMillis + 86_400_000L)
        }
    }
}

fun playBeep() {
    try {
        val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
        tg.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ tg.release() }, 200)
    } catch (_: Exception) {
    }
}

fun compressUriToDataUrl(context: Context, uri: Uri, maxDim: Int = 360, quality: Int = 65): String? {
    return try {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        val src = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return null
        val longest = max(src.width, src.height).coerceAtLeast(1)
        val scale = (maxDim.toFloat() / longest).coerceAtMost(1f)
        val targetW = (src.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (src.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = if (scale < 1f) Bitmap.createScaledBitmap(src, targetW, targetH, true) else src
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        val bytes = out.toByteArray()
        if (bytes.size > 280_000) {
            out.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, 45, out)
        }
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        "data:image/jpeg;base64,$b64"
    } catch (_: Exception) {
        null
    }
}

fun decodeDataUrlBitmap(dataUrl: String?): Bitmap? {
    if (dataUrl.isNullOrBlank()) return null
    return try {
        val idx = dataUrl.indexOf("base64,")
        val pure = if (idx >= 0) dataUrl.substring(idx + 7) else dataUrl
        val bytes = Base64.decode(pure, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}
