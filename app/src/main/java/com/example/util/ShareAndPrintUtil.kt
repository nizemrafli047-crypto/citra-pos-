package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import com.example.data.MonthlyReport
import com.example.data.PosTransaction
import com.example.data.Product
import com.example.data.Receivable
import com.example.data.StoreProfile
import com.example.data.parsedItems
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder

object ShareAndPrintUtil {

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun openWhatsApp(context: Context, phoneRaw: String, message: String) {
        val phone = waPhone(phoneRaw)
        val encoded = URLEncoder.encode(message, "UTF-8")
        val url = if (phone.isNotBlank()) "https://wa.me/$phone?text=$encoded" else "https://wa.me/?text=$encoded"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(share, "Bagikan Pesan").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun shareFileBytes(context: Context, fileName: String, mimeType: String, bytes: ByteArray) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Simpan / Bagikan $fileName").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // ---- WhatsApp Templates ----

    fun waProductMsg(store: StoreProfile, p: Product): String = buildString {
        appendLine("🏁 *${store.name}*")
        appendLine("*${p.name}*")
        appendLine("SKU: ${p.sku} • Kategori: ${p.cat}")
        appendLine("Harga: *${fmtRp(p.sellPrice)}*")
        if (p.wholesalePrice > 0L) appendLine("Grosir (min ${p.wholesaleMin}): ${fmtRp(p.wholesalePrice)}")
        appendLine("Stok tersedia: ${p.stock} ${if (p.rack.isNotBlank()) "(Rak ${p.rack})" else ""}")
        append("Order via WA: ${store.phone}")
    }

    fun waCatalogMsg(store: StoreProfile, products: List<Product>): String = buildString {
        appendLine("🏁 *KATALOG ${store.name}*")
        appendLine("─────────────────")
        products.take(30).forEachIndexed { idx, p ->
            appendLine("${idx + 1}. ${p.name} — *${fmtRp(p.sellPrice)}* (stok ${p.stock})")
        }
        if (products.size > 30) appendLine("...dan ${products.size - 30} produk lainnya.")
        appendLine("─────────────────")
        append("Hubungi: ${store.phone}")
    }

    fun waKulakanMsg(store: StoreProfile, critical: List<Product>, threshold: Long): String = buildString {
        appendLine("📋 *DAFTAR KULAKAN ${store.name}*")
        appendLine("Tanggal: ${fmtDMillis(System.currentTimeMillis())}")
        appendLine("Batas kritis: ≤ $threshold")
        appendLine("─────────────────")
        var totalEst = 0L
        critical.forEachIndexed { i, p ->
            val need = (threshold * 2 - p.stock).coerceAtLeast(1L)
            val est = need * p.buyPrice
            totalEst += est
            appendLine("${i + 1}. ${p.name} (${p.sku}) • sisa ${p.stock} → pesan $need pcs (${fmtRp(est)})")
        }
        appendLine("─────────────────")
        append("*Total Estimasi: ${fmtRp(totalEst)}*")
    }

    fun waTxReceiptMsg(store: StoreProfile, tx: PosTransaction): String = buildString {
        appendLine("🧾 *STRUK ${store.name}*")
        appendLine(store.address)
        appendLine("No: ${tx.txCode} • ${fmtDT(tx.datetimeIso)}")
        appendLine("Kasir: ${tx.cashier}${if (tx.customerName.isNotBlank()) " • Plg: ${tx.customerName}" else ""}")
        appendLine("─────────────────")
        tx.parsedItems().forEach { it ->
            appendLine("${it.name}\n  ${it.qty} x ${fmtRp(it.price)} = ${fmtRp(it.price * it.qty)}")
        }
        appendLine("─────────────────")
        appendLine("Subtotal: ${fmtRp(tx.subtotal)}")
        if (tx.discount > 0L) appendLine("Diskon: -${fmtRp(tx.discount)}")
        if (tx.tax > 0L) appendLine("PPN (${tx.taxRate}%): ${fmtRp(tx.tax)}")
        appendLine("*TOTAL: ${fmtRp(tx.total)}*")
        val methLabel = when (tx.method) {
            "qris" -> "QRIS"
            "credit" -> "Kredit/Bon"
            else -> "Tunai"
        }
        appendLine("Bayar ($methLabel): ${fmtRp(tx.pay)}")
        if (tx.change > 0L) appendLine("Kembali: ${fmtRp(tx.change)}")
        appendLine()
        append(store.footer)
    }

    fun waReceivableReminderMsg(store: StoreProfile, r: Receivable): String = buildString {
        appendLine("Halo *${r.customerName}* 👋")
        appendLine("Pengingat ramah dari *${store.name}* terkait catatan piutang:")
        appendLine("• Ref: ${r.txId.ifBlank { "-" }}")
        appendLine("• Tanggal: ${fmtD(r.datetimeIso)}")
        appendLine("• Nominal: *${fmtRp(r.amount)}*")
        if (r.note.isNotBlank()) appendLine("• Catatan: ${r.note}")
        appendLine()
        append("Terima kasih atas kerja samanya 🙏\n${store.phone}")
    }

    fun waMonthlyReportMsg(store: StoreProfile, r: MonthlyReport): String = buildString {
        appendLine("📈 *LAPORAN ${store.name}*")
        appendLine("Periode: ${r.label}")
        appendLine("─────────────────")
        appendLine("Omzet: *${fmtRp(r.omzet)}*")
        appendLine("HPP: ${fmtRp(r.hpp)}")
        appendLine("Laba Kotor: ${fmtRp(r.gross)}")
        appendLine("Beban Opex: ${fmtRp(r.opex)}")
        appendLine("*Laba Bersih: ${fmtRp(r.net)}*")
        appendLine("Transaksi: ${r.trx} (${r.items} item)")
        appendLine("Setoran: ${fmtRp(r.deposit)} • Selisih: ${fmtRp(r.selisih)}")
        appendLine("Piutang Aktif: ${fmtRp(r.outstanding)}")
        appendLine("Nilai Stok (Modal): ${fmtRp(r.stockValue)}")
    }

    // ---- 720x980 Racing Product Poster Generator ----

    fun shareProductPoster(context: Context, store: StoreProfile, p: Product) {
        val w = 720
        val h = 980
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), Color.parseColor("#0A0E17"), Color.parseColor("#1A2133"), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Diagonal racing stripe
        val stripe = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#24FF6B00") }
        canvas.save()
        canvas.rotate(-14f, w / 2f, h / 2f)
        canvas.drawRect(-100f, 80f, w + 100f, 150f, stripe)
        stripe.color = Color.parseColor("#1F00E5FF")
        canvas.drawRect(-100f, 162f, w + 100f, 182f, stripe)
        canvas.restore()

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF6B00")
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(store.name.uppercase(), 48f, 82f, textPaint)

        textPaint.color = Color.parseColor("#00E5FF")
        textPaint.textSize = 22f
        canvas.drawText(p.cat.uppercase(), 48f, 118f, textPaint)

        // Image / Hero box
        val cardRect = RectF(48f, 150f, w - 48f, 560f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#141A28") }
        canvas.drawRoundRect(cardRect, 28f, 28f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#2A3348")
        }
        canvas.drawRoundRect(cardRect, 28f, 28f, borderPaint)

        val prodBmp = decodeDataUrlBitmap(p.image)
        if (prodBmp != null) {
            val dest = RectF(72f, 174f, w - 72f, 536f)
            canvas.drawBitmap(prodBmp, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            val initPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FF8C1A")
                textSize = 150f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val letter = p.name.firstOrNull()?.uppercase() ?: "C"
            canvas.drawText(letter, w / 2f, 405f, initPaint)
        }

        // Product title & prices
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8ECF4")
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val words = p.name.split(" ")
        var line = ""
        var y = 635f
        words.forEach { word ->
            val test = if (line.isEmpty()) word else "$line $word"
            if (namePaint.measureText(test) > w - 96f) {
                canvas.drawText(line, 48f, y, namePaint)
                line = word
                y += 50f
            } else {
                line = test
            }
        }
        if (line.isNotEmpty()) canvas.drawText(line, 48f, y, namePaint)

        val priceRect = RectF(48f, y + 36f, w - 48f, y + 132f)
        val priceBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(48f, 0f, w - 48f, 0f, Color.parseColor("#FF6B00"), Color.parseColor("#E05500"), Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(priceRect, 20f, 20f, priceBg)

        val pricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(fmtRp(p.sellPrice), w / 2f, y + 102f, pricePaint)

        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8B95A8")
            textSize = 24f
        }
        var metaY = y + 180f
        if (p.wholesalePrice > 0L) {
            metaPaint.color = Color.parseColor("#00E5FF")
            canvas.drawText("Grosir (min ${p.wholesaleMin}): ${fmtRp(p.wholesalePrice)}", 48f, metaY, metaPaint)
            metaY += 36f
        }
        metaPaint.color = Color.parseColor("#00E676")
        canvas.drawText("Stok: ${p.stock}  •  SKU: ${p.sku}", 48f, metaY, metaPaint)

        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8B95A8")
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("${store.address}  •  WA ${store.phone}", w / 2f, h - 42f, footPaint)

        val dir = File(context.cacheDir, "posters").apply { mkdirs() }
        val file = File(dir, "poster_${p.sku.replace(Regex("[^a-zA-Z0-9_-]"), "")}.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, waProductMsg(store, p))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Poster Produk").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // ---- PrintManager HTML Printing ----

    fun printReceipt(context: Context, store: StoreProfile, tx: PosTransaction) {
        val widthMm = when (tx.printFormat) {
            "r80" -> "80mm"
            "rA5" -> "148mm"
            "rA4" -> "210mm"
            "rF4" -> "215mm"
            else -> "58mm"
        }
        val itemsHtml = tx.parsedItems().joinToString("") { item ->
            "<tr><td>${item.name}<br><small>${item.qty} x ${fmtRp(item.price)}</small></td><td style='text-align:right;vertical-align:bottom'>${fmtRp(item.price * item.qty)}</td></tr>"
        }
        val html = """
            <html><head><meta name='viewport' content='width=device-width'/>
            <style>
              body{font-family:monospace;width:$widthMm;margin:0 auto;padding:8px;color:#000;font-size:12px;}
              h2{margin:0;text-align:center;font-size:16px;}
              .c{text-align:center;}
              hr{border:none;border-top:1px dashed #333;margin:6px 0;}
              table{width:100%;border-collapse:collapse;}
              td{padding:2px 0;}
              .b{font-weight:bold;font-size:14px;}
            </style></head><body>
            <h2>${store.name}</h2>
            <div class='c'>${store.address}<br>${store.phone}</div>
            <hr/>
            <div>No: ${tx.txCode}<br>Waktu: ${fmtDT(tx.datetimeIso)}<br>Kasir: ${tx.cashier}${if (tx.customerName.isNotBlank()) "<br>Pelanggan: ${tx.customerName}" else ""}</div>
            <hr/>
            <table>$itemsHtml</table>
            <hr/>
            <table>
              <tr><td>Subtotal</td><td style='text-align:right'>${fmtRp(tx.subtotal)}</td></tr>
              ${if (tx.discount > 0L) "<tr><td>Diskon</td><td style='text-align:right'>-${fmtRp(tx.discount)}</td></tr>" else ""}
              ${if (tx.tax > 0L) "<tr><td>PPN (${tx.taxRate}%)</td><td style='text-align:right'>${fmtRp(tx.tax)}</td></tr>" else ""}
              <tr class='b'><td>TOTAL</td><td style='text-align:right'>${fmtRp(tx.total)}</td></tr>
              <tr><td>Bayar (${tx.method.uppercase()})</td><td style='text-align:right'>${fmtRp(tx.pay)}</td></tr>
              ${if (tx.change > 0L) "<tr><td>Kembali</td><td style='text-align:right'>${fmtRp(tx.change)}</td></tr>" else ""}
            </table>
            <hr/>
            <div class='c'>${store.footer}</div>
            </body></html>
        """.trimIndent()
        printHtml(context, "Struk_${tx.txCode}", html)
    }

    fun printMonthlyReport(context: Context, store: StoreProfile, r: MonthlyReport) {
        val topRows = r.top.joinToString("") { m ->
            "<tr><td>${m["name"]}</td><td style='text-align:right'>${m["qty"]}</td><td style='text-align:right'>${fmtRp((m["rev"] as? Number)?.toLong() ?: 0L)}</td></tr>"
        }
        val html = """
            <html><head><style>
              body{font-family:sans-serif;padding:24px;color:#111;font-size:12px;}
              h1{color:#FF6B00;margin:0;}
              h3{margin:16px 0 6px;border-bottom:2px solid #eee;padding-bottom:4px;}
              table{width:100%;border-collapse:collapse;margin-top:6px;}
              td,th{border-bottom:1px solid #e5e7eb;padding:6px;text-align:left;}
              .grid{display:flex;gap:12px;flex-wrap:wrap;margin:12px 0;}
              .kpi{border:1px solid #ddd;border-radius:8px;padding:10px;min-width:140px;}
            </style></head><body>
            <h1>${store.name}</h1>
            <p>${store.address} • ${store.phone}<br><b>Laporan Keuangan: ${r.label}</b></p>
            <div class='grid'>
              <div class='kpi'><small>Omzet</small><br><b>${fmtRp(r.omzet)}</b></div>
              <div class='kpi'><small>HPP</small><br><b>${fmtRp(r.hpp)}</b></div>
              <div class='kpi'><small>Laba Kotor</small><br><b>${fmtRp(r.gross)}</b></div>
              <div class='kpi'><small>Opex</small><br><b>${fmtRp(r.opex)}</b></div>
              <div class='kpi'><small>Laba Bersih</small><br><b>${fmtRp(r.net)}</b></div>
              <div class='kpi'><small>Transaksi</small><br><b>${r.trx} (${r.items} item)</b></div>
            </div>
            <h3>Produk Terlaris</h3>
            <table><tr><th>Produk</th><th style='text-align:right'>Qty</th><th style='text-align:right'>Omzet</th></tr>$topRows</table>
            <h3>Kas & Piutang</h3>
            <table>
              <tr><td>Total Setoran</td><td style='text-align:right'>${fmtRp(r.deposit)}</td></tr>
              <tr><td>Selisih Kas</td><td style='text-align:right'>${fmtRp(r.selisih)}</td></tr>
              <tr><td>Piutang Baru</td><td style='text-align:right'>${fmtRp(r.newCredit)}</td></tr>
              <tr><td>Piutang Lunas</td><td style='text-align:right'>${fmtRp(r.paidCredit)}</td></tr>
              <tr><td>Piutang Belum Lunas</td><td style='text-align:right'>${fmtRp(r.outstanding)}</td></tr>
              <tr><td>Nilai Stok Modal</td><td style='text-align:right'>${fmtRp(r.stockValue)}</td></tr>
              <tr><td>Nilai Stok Jual</td><td style='text-align:right'>${fmtRp(r.stockRetail)}</td></tr>
            </table>
            </body></html>
        """.trimIndent()
        printHtml(context, "Laporan_${r.key}", html)
    }

    private fun printHtml(context: Context, jobName: String, html: String) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                val adapter = webView.createPrintDocumentAdapter(jobName)
                pm.print(jobName, adapter, PrintAttributes.Builder().build())
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }
}
