package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Product
import com.example.ui.PosViewModel
import com.example.ui.WaShareState
import com.example.ui.components.EmptyState
import com.example.ui.components.MoneyOutlinedField
import com.example.ui.components.ProductThumbnail
import com.example.ui.components.RacingButton
import com.example.ui.components.RacingOutlineButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.racingTextFieldColors
import com.example.ui.theme.RacingAmber
import com.example.ui.theme.RacingBorder
import com.example.ui.theme.RacingCard
import com.example.ui.theme.RacingCard2
import com.example.ui.theme.RacingCyan
import com.example.ui.theme.RacingGreen
import com.example.ui.theme.RacingMuted
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RacingOrangeLight
import com.example.ui.theme.RacingRed
import com.example.ui.theme.RacingText
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ShareAndPrintUtil
import com.example.util.compressUriToDataUrl
import com.example.util.fmtDT
import com.example.util.fmtRp
import com.example.util.uid

@Composable
fun ProductsScreen(viewModel: PosViewModel) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    val stockIn by viewModel.stockIn.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val store by viewModel.store.collectAsStateWithLifecycle()
    val savedViews by viewModel.savedViews.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var catFilter by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf("name") } // name, price, stock, changed
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showAddEdit by remember { mutableStateOf(false) }
    var detailProduct by remember { mutableStateOf<Product?>(null) }
    var showBulkCatMenu by remember { mutableStateOf(false) }
    var showSaveViewDialog by remember { mutableStateOf(false) }

    val changedCount = remember(products) { products.count { it.buyChangedAt > 0L && it.prevBuyPrice != it.buyPrice } }

    val filtered = remember(products, query, catFilter, sortBy) {
        val q = query.trim().lowercase()
        val list = products.filter { p ->
            (catFilter.isBlank() || p.cat == catFilter) &&
                (q.isBlank() || p.name.lowercase().contains(q) || p.sku.lowercase().contains(q) || p.supplier.lowercase().contains(q))
        }
        when (sortBy) {
            "price" -> list.sortedByDescending { it.sellPrice }
            "stock" -> list.sortedBy { it.stock }
            "changed" -> list.sortedByDescending { it.buyChangedAt }
            else -> list.sortedBy { it.name.lowercase() }
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Price change alert banner
        if (changedCount > 0) {
            Surface(
                onClick = { sortBy = "changed" },
                color = RacingAmber.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RacingAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "⚡ $changedCount produk mengalami perubahan harga beli — ketuk untuk cek.",
                    color = RacingAmber,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Actions bar
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RacingButton(
                text = "Tambah Produk",
                onClick = { editingProduct = null; showAddEdit = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("add_product_button")
            )
            RacingOutlineButton(
                text = "Excel",
                onClick = { viewModel.setShowExcelImport(true) },
                icon = { Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            RacingOutlineButton(
                text = "Kategori",
                onClick = { viewModel.setShowCategoryManager(true) },
                icon = { Icon(Icons.Rounded.Category, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            RacingOutlineButton(
                text = "Katalog WA",
                onClick = {
                    viewModel.openWaShare(
                        WaShareState(
                            title = "Kirim Katalog Produk",
                            message = ShareAndPrintUtil.waCatalogMsg(store, filtered)
                        )
                    )
                },
                borderColor = WhatsAppGreen,
                contentColor = WhatsAppGreen,
                icon = { Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
        }

        // Search + sort + saved views
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari SKU, nama, suplayer...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = RacingOrange) },
                singleLine = true,
                colors = racingTextFieldColors(),
                modifier = Modifier.weight(1f)
            )
            RacingOutlineButton(
                text = when (sortBy) {
                    "price" -> "Harga"
                    "stock" -> "Stok"
                    "changed" -> "Hrg Beli"
                    else -> "Nama"
                },
                onClick = {
                    sortBy = when (sortBy) {
                        "name" -> "price"
                        "price" -> "stock"
                        "stock" -> "changed"
                        else -> "name"
                    }
                }
            )
            RacingOutlineButton("Simpan", onClick = { showSaveViewDialog = true })
        }

        // Categories + saved views row
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (listOf("") + categories.map { it.name }).forEach { c ->
                val active = catFilter == c
                FilterChip(
                    selected = active,
                    onClick = { catFilter = c },
                    label = { Text(if (c.isBlank()) "Semua (${products.size})" else c) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RacingOrange.copy(alpha = 0.22f),
                        selectedLabelColor = RacingOrangeLight,
                        containerColor = RacingCard2,
                        labelColor = RacingMuted
                    )
                )
            }
            savedViews.forEach { sv ->
                FilterChip(
                    selected = false,
                    onClick = { query = sv.query; catFilter = sv.cat; sortBy = sv.sort },
                    label = { Text("★ ${sv.name}") }
                )
            }
        }

        // Bulk action bar
        if (selectedIds.isNotEmpty()) {
            Surface(
                color = RacingOrange.copy(alpha = 0.16f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RacingOrange),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp).horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("${selectedIds.size} dipilih", color = RacingOrangeLight, fontWeight = FontWeight.Bold)
                    Box {
                        RacingOutlineButton("Pindah Kat", onClick = { showBulkCatMenu = true })
                        DropdownMenu(expanded = showBulkCatMenu, onDismissRequest = { showBulkCatMenu = false }) {
                            categories.forEach { c ->
                                DropdownMenuItem(text = { Text(c.name) }, onClick = {
                                    viewModel.bulkMoveCategory(selectedIds.toList(), c.name)
                                    selectedIds = emptySet()
                                    showBulkCatMenu = false
                                })
                            }
                        }
                    }
                    RacingOutlineButton("+5 Stok", onClick = {
                        viewModel.bulkAdjustStock(selectedIds.toList(), 5L)
                        selectedIds = emptySet()
                    })
                    RacingOutlineButton("Hapus", onClick = {
                        viewModel.deleteProductsWithUndo(selectedIds.toList())
                        selectedIds = emptySet()
                    }, borderColor = RacingRed, contentColor = RacingRed)
                    TextButton(onClick = { selectedIds = emptySet() }) { Text("Batal", color = RacingMuted) }
                }
            }
        }

        // Products list
        if (filtered.isEmpty()) {
            EmptyState("📦", "Belum ada produk cocok", "Tambah produk baru atau import dari Excel.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { p ->
                    val checked = selectedIds.contains(p.id)
                    val margin = p.sellPrice - p.buyPrice
                    val stockColor = when {
                        p.stock <= 0L -> RacingRed
                        p.stock <= settings.criticalThreshold -> RacingAmber
                        else -> RacingGreen
                    }
                    Surface(
                        onClick = { detailProduct = p },
                        color = RacingCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (checked) RacingOrange else RacingBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selectedIds = if (it) selectedIds + p.id else selectedIds - p.id
                                },
                                colors = CheckboxDefaults.colors(checkedColor = RacingOrange)
                            )
                            ProductThumbnail(p.name, p.cat, p.image, Modifier.size(56.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(p.name, style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("SKU ${p.sku} • ${p.cat}${if (p.rack.isNotBlank()) " • Rak ${p.rack}" else ""}", style = MaterialTheme.typography.labelSmall, color = RacingMuted, maxLines = 1)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(fmtRp(p.sellPrice), style = MaterialTheme.typography.bodySmall, color = RacingOrangeLight, fontWeight = FontWeight.Bold)
                                    Text("Beli ${fmtRp(p.buyPrice)}", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                                    Text("Laba ${fmtRp(margin)}", style = MaterialTheme.typography.labelSmall, color = RacingGreen)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusBadge("Stok ${p.stock}", stockColor)
                                    if (p.buyChangedAt > 0L && p.prevBuyPrice != p.buyPrice) {
                                        val up = p.buyPrice > p.prevBuyPrice
                                        StatusBadge(if (up) "Beli ▲" else "Beli ▼", if (up) RacingRed else RacingGreen)
                                    }
                                }
                            }
                            Column {
                                IconButton(onClick = { viewModel.openStockInModal(p) }) {
                                    Icon(Icons.Rounded.Inventory2, contentDescription = "Barang Masuk", tint = RacingCyan, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { editingProduct = p; showAddEdit = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Produk", tint = RacingOrangeLight, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEdit) {
        ProductFormDialog(
            initial = editingProduct,
            categories = categories.map { it.name },
            suppliers = suppliers.map { it.name },
            onScanBarcode = { cb -> viewModel.openScanner(cb) },
            onSave = { prod, isNew ->
                viewModel.saveProduct(prod, isNew)
                showAddEdit = false
            },
            onDismiss = { showAddEdit = false }
        )
    }

    detailProduct?.let { p ->
        val hist = stockIn.filter { it.productId == p.id || it.sku == p.sku }.take(8)
        val margin = p.sellPrice - p.buyPrice
        val pct = if (p.sellPrice > 0L) (margin * 100 / p.sellPrice) else 0L
        Dialog(onDismissRequest = { detailProduct = null }) {
            Surface(color = RacingCard, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProductThumbnail(p.name, p.cat, p.image, Modifier.size(72.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
                            Text("SKU: ${p.sku} • ${p.cat}", style = MaterialTheme.typography.labelSmall, color = RacingCyan)
                            StatusBadge("Margin: ${fmtRp(margin)} ($pct%)", RacingGreen)
                        }
                    }
                    Text("Harga Beli: ${fmtRp(p.buyPrice)}  •  Jual: ${fmtRp(p.sellPrice)}", style = MaterialTheme.typography.bodySmall, color = RacingText)
                    if (p.wholesalePrice > 0L) Text("Grosir: ${fmtRp(p.wholesalePrice)} (min ${p.wholesaleMin})", style = MaterialTheme.typography.bodySmall, color = RacingCyan)
                    Text("Stok: ${p.stock}  •  Rak: ${p.rack.ifBlank { "-" }}  •  Suplayer: ${p.supplier.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = RacingMuted)
                    if (hist.isNotEmpty()) {
                        Text("Riwayat Harga Beli / Masuk:", style = MaterialTheme.typography.labelMedium, color = RacingOrangeLight, fontWeight = FontWeight.Bold)
                        hist.forEach { h ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${fmtDT(h.datetimeIso).take(11)} • +${h.qty} (${h.status})", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                                Text(fmtRp(h.buyPrice), style = MaterialTheme.typography.labelSmall, color = RacingText)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RacingOutlineButton("Masuk", onClick = { detailProduct = null; viewModel.openStockInModal(p) }, modifier = Modifier.weight(1f))
                        RacingOutlineButton("WA", onClick = {
                            viewModel.openWaShare(
                                WaShareState(
                                    title = "Bagikan ${p.name}",
                                    message = ShareAndPrintUtil.waProductMsg(store, p),
                                    posterProduct = p
                                )
                            )
                            detailProduct = null
                        }, borderColor = WhatsAppGreen, contentColor = WhatsAppGreen, modifier = Modifier.weight(1f))
                        RacingOutlineButton("Edit", onClick = { detailProduct = null; editingProduct = p; showAddEdit = true }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RacingOutlineButton("Hapus", onClick = {
                            viewModel.deleteProductsWithUndo(listOf(p.id))
                            detailProduct = null
                        }, borderColor = RacingRed, contentColor = RacingRed, modifier = Modifier.weight(1f))
                        RacingButton("Tutup", onClick = { detailProduct = null }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showSaveViewDialog) {
        var name by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showSaveViewDialog = false }) {
            Surface(color = RacingCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Simpan Filter Tampilan", style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Filter") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RacingOutlineButton("Batal", onClick = { showSaveViewDialog = false }, modifier = Modifier.weight(1f))
                        RacingButton("Simpan", onClick = {
                            viewModel.saveSavedView(name, query, catFilter, sortBy)
                            showSaveViewDialog = false
                        }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductFormDialog(
    initial: Product?,
    categories: List<String>,
    suppliers: List<String>,
    onScanBarcode: ((String) -> Unit) -> Unit,
    onSave: (Product, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isNew = initial == null
    var sku by remember { mutableStateOf(initial?.sku.orEmpty()) }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var cat by remember { mutableStateOf(initial?.cat ?: categories.firstOrNull().orEmpty().ifBlank { "Umum" }) }
    var image by remember { mutableStateOf(initial?.image.orEmpty()) }
    var buyPrice by remember { mutableLongStateOf(initial?.buyPrice ?: 0L) }
    var sellPrice by remember { mutableLongStateOf(initial?.sellPrice ?: 0L) }
    var wsPrice by remember { mutableLongStateOf(initial?.wholesalePrice ?: 0L) }
    var wsMin by remember { mutableStateOf((initial?.wholesaleMin ?: 0L).toString()) }
    var stock by remember { mutableStateOf((initial?.stock ?: 0L).toString()) }
    var rack by remember { mutableStateOf(initial?.rack.orEmpty()) }
    var supplier by remember { mutableStateOf(initial?.supplier.orEmpty()) }
    var showCatMenu by remember { mutableStateOf(false) }
    var showSupMenu by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            compressUriToDataUrl(context, uri)?.let { image = it }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = RacingCard,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, RacingBorder),
            modifier = Modifier.fillMaxWidth(0.95f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (isNew) "Tambah Produk Baru" else "Edit Produk", style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ProductThumbnail(name.ifBlank { "CA" }, cat, image, Modifier.size(68.dp))
                    RacingOutlineButton(
                        text = "Pilih Foto",
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        icon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    if (image.isNotBlank()) {
                        TextButton(onClick = { image = "" }) { Text("Hapus", color = RacingRed) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(sku, { sku = it }, label = { Text("SKU / Barcode") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.weight(1f))
                    IconButton(onClick = { onScanBarcode { sku = it } }) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scan SKU", tint = RacingCyan)
                    }
                }
                OutlinedTextField(name, { name = it }, label = { Text("Nama Produk *") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(cat, { cat = it }, label = { Text("Kategori") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.weight(1f))
                    Box {
                        RacingOutlineButton("Pilih", onClick = { showCatMenu = true })
                        DropdownMenu(expanded = showCatMenu, onDismissRequest = { showCatMenu = false }) {
                            categories.forEach { c -> DropdownMenuItem(text = { Text(c) }, onClick = { cat = c; showCatMenu = false }) }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MoneyOutlinedField(buyPrice, { buyPrice = it }, "Harga Beli", Modifier.weight(1f))
                    MoneyOutlinedField(sellPrice, { sellPrice = it }, "Harga Jual *", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MoneyOutlinedField(wsPrice, { wsPrice = it }, "Harga Grosir", Modifier.weight(1f))
                    OutlinedTextField(wsMin, { wsMin = it.filter { c -> c.isDigit() } }, label = { Text("Min Grosir") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(stock, { stock = it.filter { c -> c.isDigit() } }, label = { Text("Stok") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(rack, { rack = it }, label = { Text("Rak") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(supplier, { supplier = it }, label = { Text("Suplayer") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.weight(1f))
                    if (suppliers.isNotEmpty()) {
                        Box {
                            RacingOutlineButton("Pilih", onClick = { showSupMenu = true })
                            DropdownMenu(expanded = showSupMenu, onDismissRequest = { showSupMenu = false }) {
                                suppliers.forEach { s -> DropdownMenuItem(text = { Text(s) }, onClick = { supplier = s; showSupMenu = false }) }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    RacingOutlineButton("Batal", onClick = onDismiss, modifier = Modifier.weight(1f))
                    RacingButton(
                        text = if (isNew) "Simpan" else "Perbarui",
                        onClick = {
                            if (name.isBlank() || sellPrice <= 0L) return@RacingButton
                            val buyChanged = initial != null && initial.buyPrice != buyPrice
                            val prod = Product(
                                id = initial?.id ?: uid("p"),
                                sku = sku.ifBlank { uid("SKU") },
                                name = name.trim(),
                                cat = cat.trim().ifBlank { "Umum" },
                                image = image,
                                buyPrice = buyPrice,
                                prevBuyPrice = if (buyChanged) initial.buyPrice else (initial?.prevBuyPrice ?: buyPrice),
                                buyChangedAt = if (buyChanged) System.currentTimeMillis() else (initial?.buyChangedAt ?: 0L),
                                sellPrice = sellPrice,
                                wholesalePrice = wsPrice,
                                wholesaleMin = wsMin.toLongOrNull() ?: 0L,
                                stock = stock.toLongOrNull() ?: 0L,
                                rack = rack.trim(),
                                supplier = supplier.trim()
                            )
                            onSave(prod, isNew)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
