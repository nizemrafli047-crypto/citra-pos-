package com.example.util

import android.content.Context
import android.net.Uri
import android.util.Xml
import com.example.data.Customer
import com.example.data.ExcelImportRow
import com.example.data.MonthlyReport
import com.example.data.PosTransaction
import com.example.data.Product
import com.example.data.Receivable
import com.example.data.ScanLogEntry
import com.example.data.Settlement
import com.example.data.StockIn
import com.example.data.Supplier
import com.example.data.parsedItems
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object ExcelUtil {

    private val XALIAS: Map<String, List<String>> = mapOf(
        "sku" to listOf("sku", "kode", "kode barang", "barcode", "kode produk", "id barang", "item code", "code", "plu"),
        "name" to listOf("nama", "nama barang", "nama produk", "produk", "barang", "name", "description", "deskripsi", "item", "item name"),
        "cat" to listOf("kategori", "category", "jenis", "grup", "group", "golongan", "tipe", "type"),
        "rack" to listOf("rak", "lokasi", "rack", "bin", "shelf", "slot"),
        "supplier" to listOf("suplayer", "supplier", "pemasok", "vendor", "distributor", "toko asal"),
        "buyPrice" to listOf("harga beli", "beli", "modal", "hpp", "hrg beli", "h beli", "buy", "buy price", "cost", "harga modal"),
        "sellPrice" to listOf("harga jual", "jual", "harga", "hrg jual", "h jual", "sell", "sell price", "price", "ecer", "harga ecer"),
        "wholesalePrice" to listOf("harga grosir", "grosir", "hrg grosir", "wholesale", "ws price", "partai"),
        "wholesaleMin" to listOf("min grosir", "minimal grosir", "qty grosir", "min qty", "ws min", "minimum grosir", "batas grosir"),
        "stock" to listOf("stok", "stock", "qty", "jumlah", "saldo", "qty stok", "stok akhir", "persediaan", "sisa")
    )

    private val HEADERS = listOf(
        "SKU / Barcode", "Nama Produk", "Kategori", "Rak", "Suplayer",
        "Harga Beli", "Harga Jual", "Harga Grosir", "Min Grosir", "Stok"
    )

    fun exportProductsXlsx(products: List<Product>): ByteArray {
        val rows = mutableListOf<List<Any>>()
        rows.add(HEADERS)
        products.forEach { p ->
            rows.add(
                listOf(
                    p.sku, p.name, p.cat, p.rack, p.supplier,
                    p.buyPrice, p.sellPrice, p.wholesalePrice, p.wholesaleMin, p.stock
                )
            )
        }
        return buildMinimalXlsx("Produk", rows)
    }

    fun exportTemplateXlsx(): ByteArray {
        val rows = listOf(
            HEADERS,
            listOf("8991234567890", "Ban Dalam Ring 17", "Ban", "A2", "CV Maju Jaya", 28000L, 40000L, 37000L, 6L, 25L),
            listOf("8999876543210", "Oli Sport 1L", "Oli", "B1", "PT Lubrikindo", 48000L, 65000L, 60000L, 6L, 12L)
        )
        return buildMinimalXlsx("Template", rows)
    }

    private fun xmlEscape(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")

    private fun colLetter(idx: Int): String {
        var n = idx + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, ('A' + rem))
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    /** Generates a clean standards-compliant OOXML (.xlsx) workbook with zero external deps. */
    private fun buildMinimalXlsx(sheetName: String, rows: List<List<Any>>): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zos ->
            fun put(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }

            put(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""
            )

            put(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )

            put(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="${xmlEscape(sheetName)}" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""
            )

            put(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
            )

            put(
                "xl/styles.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFFF6B00"/></patternFill></fill>
  </fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""
            )

            val sb = StringBuilder()
            sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            rows.forEachIndexed { rIdx, row ->
                val rowNum = rIdx + 1
                sb.append("""<row r="$rowNum">""")
                row.forEachIndexed { cIdx, cell ->
                    val ref = "${colLetter(cIdx)}$rowNum"
                    val styleAttr = if (rIdx == 0) """ s="1"""" else ""
                    if (cell is Number && rIdx > 0) {
                        sb.append("""<c r="$ref"$styleAttr><v>$cell</v></c>""")
                    } else {
                        sb.append("""<c r="$ref" t="inlineStr"$styleAttr><is><t>${xmlEscape(cell.toString())}</t></is></c>""")
                    }
                }
                sb.append("</row>")
            }
            sb.append("</sheetData></worksheet>")
            put("xl/worksheets/sheet1.xml", sb.toString())
        }
        return bos.toByteArray()
    }

    fun readProductsFromUri(
        context: Context,
        uri: Uri,
        existingProducts: List<Product>
    ): Result<List<ExcelImportRow>> {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return Result.failure(IllegalStateException("File tidak dapat dibaca."))
            val isZip = bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
            val rawRows: List<List<String>> = if (isZip) {
                parseXlsxRows(bytes)
            } else {
                parseCsvRows(String(bytes, StandardCharsets.UTF_8))
            }
            if (rawRows.isEmpty()) {
                return Result.failure(IllegalStateException("File kosong atau format tidak didukung (.xlsx / .csv)."))
            }
            val parsed = mapAndValidateRows(rawRows, existingProducts)
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Gagal membaca file Excel/CSV: ${e.message}"))
        }
    }

    private fun parseCsvRows(text: String): List<List<String>> {
        val clean = text.removePrefix("\uFEFF")
        val lines = clean.split(Regex("\r?\n")).filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val firstLine = lines.first()
        val sep = if (firstLine.count { it == ';' } > firstLine.count { it == ',' }) ';' else ','
        return lines.map { line ->
            val out = mutableListOf<String>()
            val cur = StringBuilder()
            var inQuote = false
            var i = 0
            while (i < line.length) {
                val ch = line[i]
                if (ch == '"') {
                    if (inQuote && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuote = !inQuote
                    }
                } else if (ch == sep && !inQuote) {
                    out.add(cur.toString().trim())
                    cur.clear()
                } else {
                    cur.append(ch)
                }
                i++
            }
            out.add(cur.toString().trim())
            out
        }
    }

    private fun parseXlsxRows(bytes: ByteArray): List<List<String>> {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                entries[e.name] = zis.readBytes()
                zis.closeEntry()
                e = zis.nextEntry
            }
        }
        val sharedStrings = mutableListOf<String>()
        entries["xl/sharedStrings.xml"]?.let { ssBytes ->
            val parser = Xml.newPullParser()
            parser.setInput(ByteArrayInputStream(ssBytes), "UTF-8")
            var event = parser.eventType
            var inSi = false
            var inT = false
            val cur = StringBuilder()
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        if (parser.name == "si") { inSi = true; cur.clear() }
                        if (inSi && parser.name == "t") inT = true
                    }
                    XmlPullParser.TEXT -> if (inT) cur.append(parser.text)
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "t") inT = false
                        if (parser.name == "si") { sharedStrings.add(cur.toString()); inSi = false }
                    }
                }
                event = parser.next()
            }
        }

        val sheetEntry = entries.entries.firstOrNull { it.key.startsWith("xl/worksheets/sheet") && it.key.endsWith(".xml") }
            ?: return emptyList()

        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(sheetEntry.value), "UTF-8")
        var event = parser.eventType
        var curRow = mutableListOf<String>()
        var cellType = ""
        var cellRef = ""
        var inV = false
        var inT = false
        val cellBuf = StringBuilder()

        fun colIndexFromRef(ref: String): Int {
            val letters = ref.takeWhile { it.isLetter() }.uppercase()
            var idx = 0
            for (c in letters) {
                idx = idx * 26 + (c - 'A' + 1)
            }
            return (idx - 1).coerceAtLeast(0)
        }

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> curRow = mutableListOf()
                        "c" -> {
                            cellType = parser.getAttributeValue(null, "t").orEmpty()
                            cellRef = parser.getAttributeValue(null, "r").orEmpty()
                            cellBuf.clear()
                        }
                        "v" -> inV = true
                        "t" -> inT = true
                    }
                }
                XmlPullParser.TEXT -> if (inV || inT) cellBuf.append(parser.text)
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v" -> inV = false
                        "t" -> inT = false
                        "c" -> {
                            val raw = cellBuf.toString().trim()
                            val value = when (cellType) {
                                "s" -> raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                                else -> raw
                            }
                            val colIdx = colIndexFromRef(cellRef)
                            while (curRow.size <= colIdx) curRow.add("")
                            curRow[colIdx] = value
                        }
                        "row" -> if (curRow.any { it.isNotBlank() }) rows.add(curRow)
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun mapAndValidateRows(rawRows: List<List<String>>, existingProducts: List<Product>): List<ExcelImportRow> {
        val header = rawRows.first().map { it.lowercase().trim() }
        val colMap = mutableMapOf<String, Int>()
        XALIAS.forEach { (field, aliases) ->
            val idx = header.indexOfFirst { h -> aliases.any { a -> h == a || h.contains(a) } }
            if (idx >= 0) colMap[field] = idx
        }
        val bySku = existingProducts.associateBy { it.sku.lowercase() }
        val byName = existingProducts.associateBy { it.name.lowercase() }

        fun parseNum(s: String): Long {
            val cleaned = s.replace(",", ".").replace(Regex("[^0-9.]"), "")
            return cleaned.toDoubleOrNull()?.toLong()?.coerceAtLeast(0L) ?: parseRupiah(s)
        }

        return rawRows.drop(1).mapIndexed { i, cols ->
            fun g(field: String): String = colMap[field]?.let { cols.getOrNull(it) }?.trim().orEmpty()
            val sku = g("sku")
            val name = g("name")
            val cat = g("cat").ifBlank { "Umum" }
            val rack = g("rack")
            val supplier = g("supplier")
            val buy = parseNum(g("buyPrice"))
            val sell = parseNum(g("sellPrice"))
            val ws = parseNum(g("wholesalePrice"))
            val wsMin = parseNum(g("wholesaleMin"))
            val stock = parseNum(g("stock"))

            val errs = mutableListOf<String>()
            if (name.isBlank()) errs.add("Nama kosong")
            if (sell <= 0L) errs.add("Harga jual <= 0")
            val exists = (sku.isNotBlank() && bySku.containsKey(sku.lowercase())) ||
                (name.isNotBlank() && byName.containsKey(name.lowercase()))
            val status = when {
                errs.isNotEmpty() -> "ERROR"
                exists -> "ADA"
                else -> "BARU"
            }
            ExcelImportRow(i + 2, sku, name, cat, rack, supplier, buy, sell, ws, wsMin, stock, errs, status)
        }
    }

    // ---- CSV Exports ----

    fun transactionsCsv(list: List<PosTransaction>): String {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine(listOf("No", "Waktu", "Kasir", "Pelanggan", "Metode", "Item", "Subtotal", "Diskon", "PPN", "Total", "Bayar", "Kembali").joinToString(",") { csvCell(it) })
        list.forEach { t ->
            val itemsStr = t.parsedItems().joinToString(" | ") { "${it.name} x${it.qty}" }
            sb.appendLine(
                listOf(t.txCode, fmtDT(t.datetimeIso), t.cashier, t.customerName, t.method, itemsStr, t.subtotal, t.discount, t.tax, t.total, t.pay, t.change)
                    .joinToString(",") { csvCell(it) }
            )
        }
        return sb.toString()
    }

    fun reportCsv(r: MonthlyReport): String {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine("Bagian,Keterangan,Nilai")
        listOf(
            "Ringkasan" to ("Periode" to r.label),
            "Ringkasan" to ("Omzet" to r.omzet),
            "Ringkasan" to ("HPP" to r.hpp),
            "Ringkasan" to ("Laba Kotor" to r.gross),
            "Ringkasan" to ("Beban Operasional" to r.opex),
            "Ringkasan" to ("Laba Bersih" to r.net),
            "Ringkasan" to ("Transaksi" to r.trx),
            "Ringkasan" to ("Item Terjual" to r.items),
            "Ringkasan" to ("Diskon" to r.disc),
            "Ringkasan" to ("PPN" to r.tax),
            "Kas" to ("Total Setor" to r.deposit),
            "Kas" to ("Selisih Kas" to r.selisih),
            "Piutang" to ("Kredit Baru" to r.newCredit),
            "Piutang" to ("Piutang Lunas" to r.paidCredit),
            "Piutang" to ("Belum Lunas" to r.outstanding),
            "Stok" to ("Nilai Modal Stok" to r.stockValue),
            "Stok" to ("Nilai Jual Stok" to r.stockRetail),
            "Stok" to ("Total Kulakan" to r.kulakan)
        ).forEach { (sec, kv) ->
            sb.appendLine(listOf(sec, kv.first, kv.second).joinToString(",") { csvCell(it) })
        }
        r.top.forEach { m ->
            sb.appendLine(listOf("Produk Terlaris", m["name"] ?: "", m["rev"] ?: 0).joinToString(",") { csvCell(it) })
        }
        return sb.toString()
    }

    fun settlementsCsv(list: List<Settlement>): String {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine(listOf("Tanggal", "Kasir", "Kas Sistem", "Kas Fisik", "Setoran", "Operasional", "Selisih", "Sisa Laci", "Omzet", "Modal", "Laba Bersih", "Catatan").joinToString(",") { csvCell(it) })
        list.forEach { s ->
            sb.appendLine(listOf(s.date, s.cashier, s.expectedCash, s.countedCash, s.deposit, s.opex, s.difference, s.remaining, s.revenue, s.modal, s.netProfit, s.note).joinToString(",") { csvCell(it) })
        }
        return sb.toString()
    }

    fun receivablesCsv(list: List<Receivable>): String {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine(listOf("Pelanggan", "Jumlah", "Ref Transaksi", "Tanggal", "Status", "Tanggal Lunas", "Catatan").joinToString(",") { csvCell(it) })
        list.forEach { r ->
            sb.appendLine(listOf(r.customerName, r.amount, r.txId, fmtD(r.datetimeIso), if (r.paid) "Lunas" else "Belum Lunas", r.paidDateIso?.let { fmtD(it) }.orEmpty(), r.note).joinToString(",") { csvCell(it) })
        }
        return sb.toString()
    }

    fun stockInCsv(list: List<StockIn>): String {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine(listOf("Waktu", "SKU", "Produk", "Suplayer", "Harga Lama", "Harga Baru", "Qty", "Status").joinToString(",") { csvCell(it) })
        list.forEach { m ->
            sb.appendLine(listOf(fmtDT(m.datetimeIso), m.sku, m.name, m.supplier, m.prevBuyPrice, m.buyPrice, m.qty, m.status).joinToString(",") { csvCell(it) })
        }
        return sb.toString()
    }

    fun customersCsv(list: List<Customer>): String {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine(listOf("Nama", "NIP/ID", "Telepon", "Rekening").joinToString(",") { csvCell(it) })
        list.forEach { c ->
            sb.appendLine(listOf(c.name, c.nip, c.phone, c.rek).joinToString(",") { csvCell(it) })
        }
        return sb.toString()
    }

    fun suppliersCsv(list: List<Supplier>): String {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine(listOf("Nama", "Telepon", "Alamat", "Catatan").joinToString(",") { csvCell(it) })
        list.forEach { s ->
            sb.appendLine(listOf(s.name, s.phone, s.address, s.note).joinToString(",") { csvCell(it) })
        }
        return sb.toString()
    }

    fun scanLogCsv(list: List<ScanLogEntry>): String {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine(listOf("Waktu", "Kode", "Produk", "Mode", "Status").joinToString(",") { csvCell(it) })
        list.forEach { e ->
            sb.appendLine(listOf(fmtDT(e.timeIso), e.code, e.name, e.mode, if (e.found) "Ketemu" else "Tidak Ada").joinToString(",") { csvCell(it) })
        }
        return sb.toString()
    }
}
