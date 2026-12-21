package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Category
import com.example.data.Customer
import com.example.data.ExcelImportRow
import com.example.data.PosPage
import com.example.data.Product
import com.example.data.StoreProfile
import com.example.data.Supplier
import com.example.ui.WaShareState
import com.example.ui.theme.RacingBorder
import com.example.ui.theme.RacingCard
import com.example.ui.theme.RacingCard2
import com.example.ui.theme.RacingCyan
import com.example.ui.theme.RacingGreen
import com.example.ui.theme.RacingMuted
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RacingRed
import com.example.ui.theme.RacingText
import com.example.ui.theme.WhatsAppBubbleBg
import com.example.ui.theme.WhatsAppBubbleText
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ExcelUtil
import com.example.util.ShareAndPrintUtil
import com.example.util.fmtRp

@Composable
fun CommandPaletteDialog(
    role: String,
    products: List<Product>,
    onNavigate: (PosPage) -> Unit,
    onAddProductToCart: (Product) -> Unit,
    onOpenScanner: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val pages = PosPage.entries.filter {
        (!it.adminOnly || role == "admin") &&
            (q.isBlank() || it.title.lowercase().contains(q) || it.route.contains(q))
    }
    val matchedProds = if (q.isNotBlank()) {
        products.filter { it.name.lowercase().contains(q) || it.sku.lowercase().contains(q) }.take(6)
    } else emptyList()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = RacingCard,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, RacingBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari halaman atau produk...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = RacingOrange) },
                    trailingIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = RacingMuted)
                        }
                    },
                    singleLine = true,
                    colors = racingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    item {
                        Surface(
                            onClick = { onDismiss(); onOpenScanner() },
                            color = RacingCard2,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("📷  Buka Scanner Barcode", color = RacingCyan, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    items(pages) { p ->
                        Surface(
                            onClick = { onNavigate(p); onDismiss() },
                            color = Color.Transparent,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(p.emoji)
                                Text(p.title, color = RacingText, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    if (matchedProds.isNotEmpty()) {
                        item { HorizontalDivider(color = RacingBorder, modifier = Modifier.padding(vertical = 4.dp)) }
                        items(matchedProds) { prod ->
                            Surface(
                                onClick = {
                                    onAddProductToCart(prod)
                                    onNavigate(PosPage.KASIR)
                                    onDismiss()
                                },
                                color = RacingCard2,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("➕ ${prod.name}", color = RacingText, modifier = Modifier.weight(1f))
                                    Text(fmtRp(prod.sellPrice), color = RacingOrange, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KeyboardHelpDialog(onDismiss: () -> Unit) {
    val items = listOf(
        "Ctrl+K" to "Buka Command Palette",
        "F2" to "Fokus pencarian kasir",
        "F4" to "Buka scanner barcode",
        "F8" to "Proses bayar transaksi",
        "Shift+M" to "Toggle Mode Fokus",
        "Escape" to "Tutup modal / batal"
    )
    Dialog(onDismissRequest = onDismiss) {
        Surface(color = RacingCard, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, RacingBorder)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("⌨ Pintasan Keyboard", style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = RacingMuted) }
                }
                items.forEach { (k, v) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatusBadge(k, RacingCyan)
                        Text(v, style = MaterialTheme.typography.bodySmall, color = RacingText)
                    }
                }
                RacingOutlineButton("Tutup", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun WaShareDialog(
    state: WaShareState,
    store: StoreProfile,
    customers: List<Customer>,
    suppliers: List<Supplier>,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var phone by remember { mutableStateOf(state.initialPhone) }
    var text by remember { mutableStateOf(state.message) }
    var showContacts by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = RacingCard,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(0.94f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("💬 ${state.title}", style = MaterialTheme.typography.titleMedium, color = WhatsAppGreen, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = RacingMuted) }
                }

                // Live WhatsApp bubble preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(WhatsAppBubbleBg)
                        .padding(12.dp)
                ) {
                    Text(text, color = WhatsAppBubbleText, style = MaterialTheme.typography.bodySmall)
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Nomor WA Tujuan (628...)") },
                        singleLine = true,
                        colors = racingTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        RacingOutlineButton("Kontak", onClick = { showContacts = true })
                        DropdownMenu(expanded = showContacts, onDismissRequest = { showContacts = false }) {
                            customers.filter { it.phone.isNotBlank() }.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.name} (${c.phone})") },
                                    onClick = { phone = c.phone; showContacts = false }
                                )
                            }
                            suppliers.filter { it.phone.isNotBlank() }.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text("Sup: ${s.name} (${s.phone})") },
                                    onClick = { phone = s.phone; showContacts = false }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Edit Pesan") },
                    minLines = 4,
                    maxLines = 8,
                    colors = racingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RacingOutlineButton(
                        text = "Salin",
                        onClick = {
                            ShareAndPrintUtil.copyToClipboard(context, "WA", text)
                            onToast("Pesan disalin!")
                        },
                        icon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f)
                    )
                    if (state.posterProduct != null) {
                        RacingOutlineButton(
                            text = "Poster",
                            onClick = { ShareAndPrintUtil.shareProductPoster(context, store, state.posterProduct) },
                            borderColor = RacingOrange,
                            contentColor = RacingOrange,
                            icon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                RacingButton(
                    text = "Kirim via WhatsApp",
                    onClick = { ShareAndPrintUtil.openWhatsApp(context, phone, text) },
                    containerColor = WhatsAppGreen,
                    contentColor = Color.Black,
                    icon = { Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun StockInModal(
    product: Product,
    suppliers: List<Supplier>,
    onConfirm: (qty: Long, newBuy: Long, newSell: Long, supplier: String) -> Unit,
    onDismiss: () -> Unit
) {
    var qtyText by remember { mutableStateOf("10") }
    var newBuy by remember { mutableLongStateOf(product.buyPrice) }
    var newSell by remember { mutableLongStateOf(product.sellPrice) }
    var supplier by remember { mutableStateOf(product.supplier) }
    var showSupMenu by remember { mutableStateOf(false) }

    val diff = newBuy - product.buyPrice
    val diffText = when {
        diff > 0L -> "Harga NAIK +${fmtRp(diff)}"
        diff < 0L -> "Harga TURUN ${fmtRp(diff)}"
        else -> "Harga beli tetap"
    }
    val diffColor = when {
        diff > 0L -> RacingRed
        diff < 0L -> RacingGreen
        else -> RacingMuted
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(color = RacingCard, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, RacingBorder)) {
            Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("📥 Barang Masuk", style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
                Text("${product.name} (Stok saat ini: ${product.stock})", style = MaterialTheme.typography.bodySmall, color = RacingCyan)
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { c -> c.isDigit() } },
                    label = { Text("Jumlah Masuk (Qty)") },
                    singleLine = true,
                    colors = racingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                MoneyOutlinedField(newBuy, { newBuy = it }, "Harga Beli Baru (Lama: ${fmtRp(product.buyPrice)})", Modifier.fillMaxWidth())
                StatusBadge(diffText, diffColor)
                MoneyOutlinedField(newSell, { newSell = it }, "Harga Jual Baru (Opsional)", Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = supplier,
                        onValueChange = { supplier = it },
                        label = { Text("Suplayer") },
                        singleLine = true,
                        colors = racingTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    if (suppliers.isNotEmpty()) {
                        Box {
                            RacingOutlineButton("Pilih", onClick = { showSupMenu = true })
                            DropdownMenu(expanded = showSupMenu, onDismissRequest = { showSupMenu = false }) {
                                suppliers.forEach { s ->
                                    DropdownMenuItem(text = { Text(s.name) }, onClick = { supplier = s.name; showSupMenu = false })
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    RacingOutlineButton("Batal", onClick = onDismiss, modifier = Modifier.weight(1f))
                    RacingButton("Simpan Masuk", onClick = {
                        val qty = qtyText.toLongOrNull() ?: 0L
                        if (qty > 0L) onConfirm(qty, newBuy, newSell, supplier)
                    }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun CategoryManagerDialog(
    categories: List<Category>,
    onAddOrRename: (String, Category?) -> Unit,
    onDelete: (Category) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Category?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(color = RacingCard, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, RacingBorder)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Kelola Kategori", style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = RacingMuted) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        label = { Text(if (editing == null) "Kategori baru" else "Ubah nama") },
                        singleLine = true,
                        colors = racingTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    RacingButton(
                        text = if (editing == null) "Tambah" else "Ubah",
                        onClick = {
                            if (input.isNotBlank()) {
                                onAddOrRename(input, editing)
                                input = ""
                                editing = null
                            }
                        },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories, key = { it.id }) { cat ->
                        Surface(color = RacingCard2, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(cat.name, color = RacingText, modifier = Modifier.weight(1f))
                                IconButton(onClick = { editing = cat; input = cat.name }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Kategori", tint = RacingCyan, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDelete(cat) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus Kategori", tint = RacingRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExcelImportDialog(
    products: List<Product>,
    onCommit: (List<ExcelImportRow>, String) -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var rows by remember { mutableStateOf<List<ExcelImportRow>>(emptyList()) }
    var mode by remember { mutableStateOf("add") } // add, replace, skip
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val openDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val res = ExcelUtil.readProductsFromUri(context, uri, products)
            res.onSuccess {
                rows = it
                errorMsg = null
            }.onFailure {
                errorMsg = it.message
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = RacingCard,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, RacingBorder),
            modifier = Modifier.fillMaxWidth(0.95f)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("📊 Import / Export Excel (.xlsx)", style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = RacingMuted) }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    RacingOutlineButton(
                        text = "Template",
                        onClick = {
                            ShareAndPrintUtil.shareFileBytes(
                                context, "template_produk_citra_abadi.xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                ExcelUtil.exportTemplateXlsx()
                            )
                            onToast("Template Excel dibuat!")
                        },
                        icon = { Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f)
                    )
                    RacingOutlineButton(
                        text = "Export Produk",
                        onClick = {
                            ShareAndPrintUtil.shareFileBytes(
                                context, "produk_citra_abadi.xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                ExcelUtil.exportProductsXlsx(products)
                            )
                            onToast("Export Excel siap!")
                        },
                        icon = { Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f)
                    )
                }

                RacingButton(
                    text = "Pilih File Excel (.xlsx / .csv)",
                    onClick = {
                        openDocLauncher.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "text/csv",
                                "text/comma-separated-values",
                                "*/*"
                            )
                        )
                    },
                    icon = { Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.fillMaxWidth()
                )

                errorMsg?.let { Text(it, color = RacingRed, style = MaterialTheme.typography.bodySmall) }

                if (rows.isNotEmpty()) {
                    val newCnt = rows.count { it.status == "BARU" }
                    val adaCnt = rows.count { it.status == "ADA" }
                    val errCnt = rows.count { it.status == "ERROR" }
                    Text("Preview: $newCnt baru • $adaCnt sudah ada • $errCnt error", style = MaterialTheme.typography.labelMedium, color = RacingCyan)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf("add" to "Tambah Stok", "replace" to "Timpa Stok", "skip" to "Lewati").forEach { (k, lbl) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { mode = k }
                            ) {
                                RadioButton(
                                    selected = mode == k,
                                    onClick = { mode = k },
                                    colors = RadioButtonDefaults.colors(selectedColor = RacingOrange)
                                )
                                Text(lbl, style = MaterialTheme.typography.labelSmall, color = RacingText)
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RacingCard2)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(rows) { r ->
                            val badgeCol = when (r.status) {
                                "BARU" -> RacingGreen
                                "ADA" -> RacingCyan
                                else -> RacingRed
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${r.name} (${r.sku})", style = MaterialTheme.typography.bodySmall, color = RacingText)
                                    Text("Jual ${fmtRp(r.sellPrice)} • Stok ${r.stock}" + if (r.errors.isNotEmpty()) " • ${r.errors.joinToString()}" else "", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                                }
                                StatusBadge(r.status, badgeCol)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { rows = emptyList() }, modifier = Modifier.weight(1f)) {
                            Text("Reset", color = RacingMuted)
                        }
                        RacingButton(
                            text = "Simpan ke Database",
                            onClick = { onCommit(rows, mode); onDismiss() },
                            modifier = Modifier.weight(2f)
                        )
                    }
                }
            }
        }
    }
}
