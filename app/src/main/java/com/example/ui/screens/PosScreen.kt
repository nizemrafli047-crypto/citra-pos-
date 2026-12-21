package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CartItem
import com.example.data.PosTransaction
import com.example.data.Product
import com.example.ui.CartTotals
import com.example.ui.PosViewModel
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
import com.example.util.ShareAndPrintUtil
import com.example.util.fmtRp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(viewModel: PosViewModel) {
    val context = LocalContext.current
    val products by viewModel.products.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val store by viewModel.store.collectAsStateWithLifecycle()
    val viewCfg by viewModel.viewConfig.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val discRp by viewModel.cartDiscRp.collectAsStateWithLifecycle()
    val discPct by viewModel.cartDiscPct.collectAsStateWithLifecycle()
    val taxEnabled by viewModel.cartTaxEnabled.collectAsStateWithLifecycle()
    val payMethod by viewModel.payMethod.collectAsStateWithLifecycle()
    val payAmount by viewModel.cartPayAmount.collectAsStateWithLifecycle()
    val customerName by viewModel.cartCustomerName.collectAsStateWithLifecycle()
    val printFormat by viewModel.cartPrintFormat.collectAsStateWithLifecycle()

    var search by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf("") }
    var showCartSheet by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf<PosTransaction?>(null) }

    val totals = remember(cart, discRp, discPct, taxEnabled, settings) {
        viewModel.computeCartTotals()
    }

    val filteredProducts = remember(products, search, selectedCat) {
        val q = search.trim().lowercase()
        products.filter { p ->
            (selectedCat.isBlank() || p.cat == selectedCat) &&
                (q.isBlank() || p.name.lowercase().contains(q) || p.sku.lowercase().contains(q) || p.cat.lowercase().contains(q))
        }
    }

    val catNames = remember(categories) { listOf("") + categories.map { it.name } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Catalog column
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    PosToolbar(
                        search = search,
                        onSearch = { search = it },
                        catNames = catNames,
                        selectedCat = selectedCat,
                        onSelectCat = { selectedCat = it },
                        focusMode = viewCfg.focus,
                        showAdj = viewCfg.showAdj,
                        onToggleFocus = { viewModel.updateViewConfig { it.copy(focus = !it.focus) } },
                        onToggleAdj = { viewModel.updateViewConfig { it.copy(showAdj = !it.showAdj) } },
                        onScan = { viewModel.openScanner() }
                    )
                    if (viewCfg.showAdj && !viewCfg.focus) {
                        ViewAdjustRail(
                            cardW = viewCfg.cardW,
                            cartW = viewCfg.cartW,
                            imgRatio = viewCfg.imgRatio,
                            showWs = viewCfg.showWs,
                            showStock = viewCfg.showStock,
                            onCardW = { w -> viewModel.updateViewConfig { it.copy(cardW = w) } },
                            onCartW = { w -> viewModel.updateViewConfig { it.copy(cartW = w) } },
                            onImgRatio = { r -> viewModel.updateViewConfig { it.copy(imgRatio = r) } },
                            onToggleWs = { viewModel.updateViewConfig { it.copy(showWs = !it.showWs) } },
                            onToggleStock = { viewModel.updateViewConfig { it.copy(showStock = !it.showStock) } },
                            onReset = {
                                viewModel.updateViewConfig {
                                    it.copy(cardW = 150, cartW = 392, imgRatio = 100, showWs = true, showStock = true)
                                }
                            }
                        )
                    }
                    ProductGrid(
                        products = filteredProducts,
                        cardMinWidth = viewCfg.cardW.dp,
                        imgRatio = viewCfg.imgRatio / 100f,
                        showWs = viewCfg.showWs && settings.wholesaleEnabled,
                        showStock = viewCfg.showStock,
                        criticalThreshold = settings.criticalThreshold,
                        cart = cart,
                        onAdd = { viewModel.addToCart(it, 1) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Cart right panel
                Surface(
                    color = RacingCard,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RacingBorder),
                    modifier = Modifier.width(viewCfg.cartW.coerceIn(300, 480).dp).fillMaxHeight()
                ) {
                    CartPanelContent(
                        cart = cart,
                        totals = totals,
                        discEnabled = settings.discountEnabled,
                        creditEnabled = settings.creditEnabled,
                        taxRate = settings.taxRate,
                        discRp = discRp,
                        discPct = discPct,
                        taxEnabled = taxEnabled,
                        payMethod = payMethod,
                        payAmount = payAmount,
                        customerName = customerName,
                        printFormat = printFormat,
                        customers = customers.map { it.name },
                        onQtyChange = viewModel::changeCartQty,
                        onRemove = viewModel::removeFromCart,
                        onPriceMode = viewModel::setItemPriceMode,
                        onClear = viewModel::clearCart,
                        onDiscRp = viewModel::setCartDiscRp,
                        onDiscPct = viewModel::setCartDiscPct,
                        onTaxToggle = viewModel::setCartTaxEnabled,
                        onPayMethod = viewModel::setPayMethod,
                        onPayAmount = viewModel::setCartPayAmount,
                        onCustomerName = viewModel::setCartCustomerName,
                        onPrintFormat = viewModel::setCartPrintFormat,
                        onCheckout = {
                            viewModel.checkout { tx ->
                                showSuccessDialog = tx
                                if (settings.autoPrint) {
                                    ShareAndPrintUtil.printReceipt(context, store, tx)
                                }
                            }
                        }
                    )
                }
            }
        } else {
            // Compact Phone Layout: Grid + Sticky Cart Bar + ModalBottomSheet
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    PosToolbar(
                        search = search,
                        onSearch = { search = it },
                        catNames = catNames,
                        selectedCat = selectedCat,
                        onSelectCat = { selectedCat = it },
                        focusMode = viewCfg.focus,
                        showAdj = false,
                        onToggleFocus = { viewModel.updateViewConfig { it.copy(focus = !it.focus) } },
                        onToggleAdj = { },
                        onScan = { viewModel.openScanner() }
                    )
                    ProductGrid(
                        products = filteredProducts,
                        cardMinWidth = 148.dp,
                        imgRatio = 1f,
                        showWs = viewCfg.showWs && settings.wholesaleEnabled,
                        showStock = viewCfg.showStock,
                        criticalThreshold = settings.criticalThreshold,
                        cart = cart,
                        onAdd = { viewModel.addToCart(it, 1) },
                        bottomPadding = 84.dp,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Bottom sticky cart summary bar
                Surface(
                    onClick = { showCartSheet = true },
                    color = RacingOrange,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag("open_cart_sheet_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = Color.White)
                            Text(
                                "${totals.itemCount} item • Lihat Keranjang",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            fmtRp(totals.total),
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            if (showCartSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showCartSheet = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    containerColor = RacingCard
                ) {
                    Box(modifier = Modifier.fillMaxHeight(0.88f)) {
                        CartPanelContent(
                            cart = cart,
                            totals = totals,
                            discEnabled = settings.discountEnabled,
                            creditEnabled = settings.creditEnabled,
                            taxRate = settings.taxRate,
                            discRp = discRp,
                            discPct = discPct,
                            taxEnabled = taxEnabled,
                            payMethod = payMethod,
                            payAmount = payAmount,
                            customerName = customerName,
                            printFormat = printFormat,
                            customers = customers.map { it.name },
                            onQtyChange = viewModel::changeCartQty,
                            onRemove = viewModel::removeFromCart,
                            onPriceMode = viewModel::setItemPriceMode,
                            onClear = viewModel::clearCart,
                            onDiscRp = viewModel::setCartDiscRp,
                            onDiscPct = viewModel::setCartDiscPct,
                            onTaxToggle = viewModel::setCartTaxEnabled,
                            onPayMethod = viewModel::setPayMethod,
                            onPayAmount = viewModel::setCartPayAmount,
                            onCustomerName = viewModel::setCartCustomerName,
                            onPrintFormat = viewModel::setCartPrintFormat,
                            onCheckout = {
                                viewModel.checkout { tx ->
                                    showCartSheet = false
                                    showSuccessDialog = tx
                                    if (settings.autoPrint) {
                                        ShareAndPrintUtil.printReceipt(context, store, tx)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    showSuccessDialog?.let { tx ->
        Dialog(onDismissRequest = { showSuccessDialog = null }) {
            Surface(color = RacingCard, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, RacingGreen.copy(alpha = 0.6f))) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("✅", style = MaterialTheme.typography.displaySmall)
                    Text("Transaksi Berhasil!", style = MaterialTheme.typography.titleLarge, color = RacingGreen, fontWeight = FontWeight.Bold)
                    Text("${tx.txCode} • ${fmtRp(tx.total)}", style = MaterialTheme.typography.titleMedium, color = RacingText)
                    if (tx.change > 0L) {
                        StatusBadge("Kembali: ${fmtRp(tx.change)}", RacingCyan)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RacingOutlineButton(
                            text = "Cetak",
                            onClick = { ShareAndPrintUtil.printReceipt(context, store, tx) },
                            icon = { Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f)
                        )
                        RacingOutlineButton(
                            text = "WhatsApp",
                            onClick = {
                                viewModel.openWaShare(
                                    com.example.ui.WaShareState(
                                        title = "Kirim Struk ${tx.txCode}",
                                        message = ShareAndPrintUtil.waTxReceiptMsg(store, tx)
                                    )
                                )
                                showSuccessDialog = null
                            },
                            borderColor = Color(0xFF25D366),
                            contentColor = Color(0xFF25D366),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    RacingButton("Transaksi Baru", onClick = { showSuccessDialog = null }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun PosToolbar(
    search: String,
    onSearch: (String) -> Unit,
    catNames: List<String>,
    selectedCat: String,
    onSelectCat: (String) -> Unit,
    focusMode: Boolean,
    showAdj: Boolean,
    onToggleFocus: () -> Unit,
    onToggleAdj: () -> Unit,
    onScan: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = onSearch,
                placeholder = { Text("Cari nama / SKU / barcode...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = RacingOrange) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { onSearch("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Bersihkan", tint = RacingMuted)
                        }
                    }
                },
                singleLine = true,
                colors = racingTextFieldColors(),
                modifier = Modifier.weight(1f).testTag("pos_search_input")
            )
            RacingButton(
                text = "Scan",
                onClick = onScan,
                containerColor = RacingCard2,
                contentColor = RacingCyan,
                icon = { Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.height(54.dp).testTag("pos_scan_button")
            )
            IconButton(onClick = onToggleFocus) {
                Icon(
                    Icons.Rounded.CenterFocusStrong,
                    contentDescription = "Mode Fokus",
                    tint = if (focusMode) RacingOrange else RacingMuted
                )
            }
            if (showAdj) {
                IconButton(onClick = onToggleAdj) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Atur Tampilan", tint = RacingCyan)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            catNames.forEach { cat ->
                val active = selectedCat == cat
                FilterChip(
                    selected = active,
                    onClick = { onSelectCat(cat) },
                    label = { Text(if (cat.isBlank()) "Semua" else cat, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RacingOrange.copy(alpha = 0.22f),
                        selectedLabelColor = RacingOrangeLight,
                        containerColor = RacingCard2,
                        labelColor = RacingMuted
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = active,
                        borderColor = RacingBorder,
                        selectedBorderColor = RacingOrange
                    )
                )
            }
        }
    }
}

@Composable
private fun ViewAdjustRail(
    cardW: Int,
    cartW: Int,
    imgRatio: Int,
    showWs: Boolean,
    showStock: Boolean,
    onCardW: (Int) -> Unit,
    onCartW: (Int) -> Unit,
    onImgRatio: (Int) -> Unit,
    onToggleWs: () -> Unit,
    onToggleStock: () -> Unit,
    onReset: () -> Unit
) {
    Surface(
        color = RacingCard2,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, RacingBorder),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Kartu ${cardW}px", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
            Slider(
                value = cardW.toFloat(),
                onValueChange = { onCardW(it.toInt()) },
                valueRange = 120f..220f,
                modifier = Modifier.width(88.dp),
                colors = SliderDefaults.colors(thumbColor = RacingOrange, activeTrackColor = RacingOrange)
            )
            Text("Cart ${cartW}px", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
            Slider(
                value = cartW.toFloat(),
                onValueChange = { onCartW(it.toInt()) },
                valueRange = 300f..480f,
                modifier = Modifier.width(88.dp),
                colors = SliderDefaults.colors(thumbColor = RacingCyan, activeTrackColor = RacingCyan)
            )
            Text("Foto ${imgRatio}%", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
            Slider(
                value = imgRatio.toFloat(),
                onValueChange = { onImgRatio(it.toInt()) },
                valueRange = 60f..140f,
                modifier = Modifier.width(72.dp),
                colors = SliderDefaults.colors(thumbColor = RacingOrange, activeTrackColor = RacingOrange)
            )
            TextButton(onClick = onToggleWs) {
                Text(if (showWs) "Grosir: ON" else "Grosir: OFF", color = if (showWs) RacingCyan else RacingMuted, style = MaterialTheme.typography.labelSmall)
            }
            TextButton(onClick = onToggleStock) {
                Text(if (showStock) "Stok: ON" else "Stok: OFF", color = if (showStock) RacingGreen else RacingMuted, style = MaterialTheme.typography.labelSmall)
            }
            TextButton(onClick = onReset) { Text("Reset", color = RacingOrange, style = MaterialTheme.typography.labelSmall) }
        }
    }
}

@Composable
private fun ProductGrid(
    products: List<Product>,
    cardMinWidth: androidx.compose.ui.unit.Dp,
    imgRatio: Float,
    showWs: Boolean,
    showStock: Boolean,
    criticalThreshold: Long,
    cart: List<CartItem>,
    onAdd: (Product) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    if (products.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            EmptyState("🔍", "Produk tidak ditemukan", "Coba kata kunci atau kategori lain.")
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = cardMinWidth),
        modifier = modifier,
        contentPadding = PaddingValues(bottom = bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(products, key = { it.id }) { p ->
            val inCartQty = cart.find { it.productId == p.id }?.qty ?: 0
            Surface(
                onClick = { onAdd(p) },
                color = RacingCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (inCartQty > 0) 2.dp else 1.dp,
                    color = if (inCartQty > 0) RacingOrange else RacingBorder
                ),
                modifier = Modifier.testTag("product_card_${p.sku}")
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box {
                        ProductThumbnail(
                            name = p.name,
                            cat = p.cat,
                            imageDataUrl = p.image,
                            modifier = Modifier.fillMaxWidth().aspectRatio((1.15f / imgRatio.coerceIn(0.6f, 1.4f)).coerceIn(0.75f, 1.7f))
                        )
                        if (inCartQty > 0) {
                            Surface(
                                color = RacingOrange,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                            ) {
                                Text(
                                    "x$inCartQty",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (showStock) {
                            val stColor = when {
                                p.stock <= 0L -> RacingRed
                                p.stock <= criticalThreshold -> RacingAmber
                                else -> RacingGreen
                            }
                            Surface(
                                color = RacingCard.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                            ) {
                                Text(
                                    text = if (p.stock <= 0L) "HABIS" else "Stok ${p.stock}",
                                    color = stColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        p.name,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = RacingText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        fmtRp(p.sellPrice),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = RacingOrangeLight
                    )
                    if (showWs && p.wholesalePrice > 0L) {
                        Text(
                            "Grosir ≥${p.wholesaleMin}: ${fmtRp(p.wholesalePrice)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RacingCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartPanelContent(
    cart: List<CartItem>,
    totals: CartTotals,
    discEnabled: Boolean,
    creditEnabled: Boolean,
    taxRate: Double,
    discRp: Long,
    discPct: Double,
    taxEnabled: Boolean,
    payMethod: String,
    payAmount: Long,
    customerName: String,
    printFormat: String,
    customers: List<String>,
    onQtyChange: (String, Int) -> Unit,
    onRemove: (String) -> Unit,
    onPriceMode: (String, String, Long) -> Unit,
    onClear: () -> Unit,
    onDiscRp: (Long) -> Unit,
    onDiscPct: (Double) -> Unit,
    onTaxToggle: (Boolean) -> Unit,
    onPayMethod: (String) -> Unit,
    onPayAmount: (Long) -> Unit,
    onCustomerName: (String) -> Unit,
    onPrintFormat: (String) -> Unit,
    onCheckout: () -> Unit
) {
    var showCustMenu by remember { mutableStateOf(false) }
    var showFmtMenu by remember { mutableStateOf(false) }
    var customPriceItem by remember { mutableStateOf<CartItem?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Header
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = RacingOrange)
                Text("Keranjang (${totals.itemCount})", style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
            }
            if (cart.isNotEmpty()) {
                TextButton(onClick = onClear, modifier = Modifier.testTag("clear_cart_button")) {
                    Text("Kosongkan", color = RacingRed, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        HorizontalDivider(color = RacingBorder)

        // Items list
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (cart.isEmpty()) {
                item {
                    EmptyState("🛒", "Keranjang kosong", "Ketuk produk di katalog atau scan barcode.")
                }
            } else {
                items(cart, key = { it.productId }) { item ->
                    Surface(color = RacingCard2, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, RacingBorder)) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.bodySmall, color = RacingText, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${fmtRp(item.price)} • Sub: ${fmtRp(item.price * item.qty)}", style = MaterialTheme.typography.labelSmall, color = RacingOrangeLight)
                                }
                                IconButton(onClick = { onRemove(item.productId) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus item", tint = RacingRed, modifier = Modifier.size(18.dp))
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Price mode chips
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf("auto" to "Auto", "ecer" to "Ecer", "grosir" to "Grs", "custom" to "Ubah").forEach { (m, lbl) ->
                                        val active = item.priceMode == m
                                        Surface(
                                            onClick = {
                                                if (m == "custom") customPriceItem = item
                                                else onPriceMode(item.productId, m, 0L)
                                            },
                                            color = if (active) RacingCyan.copy(alpha = 0.22f) else RacingCard,
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, if (active) RacingCyan else RacingBorder)
                                        ) {
                                            Text(lbl, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = if (active) RacingCyan else RacingMuted)
                                        }
                                    }
                                }
                                // Qty stepper
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onQtyChange(item.productId, -1) }) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Kurangi", tint = RacingText, modifier = Modifier.size(18.dp))
                                    }
                                    Text("${item.qty}", color = RacingText, fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { onQtyChange(item.productId, 1) }) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Tambah", tint = RacingOrange, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Scrollable footer controls
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HorizontalDivider(color = RacingBorder)
            if (discEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    MoneyOutlinedField(discRp, onDiscRp, "Diskon Rp", Modifier.weight(1.3f))
                    OutlinedTextField(
                        value = if (discPct == 0.0) "" else discPct.toString(),
                        onValueChange = { onDiscPct(it.toDoubleOrNull() ?: 0.0) },
                        label = { Text("Disc %") },
                        singleLine = true,
                        colors = racingTextFieldColors(),
                        modifier = Modifier.weight(0.7f)
                    )
                }
            }
            if (taxRate > 0.0) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("PPN (${taxRate}%)", style = MaterialTheme.typography.bodySmall, color = RacingMuted)
                    Switch(checked = taxEnabled, onCheckedChange = onTaxToggle)
                }
            }

            // Summary rows
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Subtotal", style = MaterialTheme.typography.bodySmall, color = RacingMuted)
                Text(fmtRp(totals.subtotal), style = MaterialTheme.typography.bodySmall, color = RacingText)
            }
            if (totals.discount > 0L) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Diskon", style = MaterialTheme.typography.bodySmall, color = RacingGreen)
                    Text("-${fmtRp(totals.discount)}", style = MaterialTheme.typography.bodySmall, color = RacingGreen)
                }
            }
            if (totals.tax > 0L) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("PPN", style = MaterialTheme.typography.bodySmall, color = RacingMuted)
                    Text(fmtRp(totals.tax), style = MaterialTheme.typography.bodySmall, color = RacingText)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("TOTAL", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = RacingText)
                Text(fmtRp(totals.total), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = RacingOrangeLight)
            }

            // Method tabs
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                val methods = buildList {
                    add("cash" to "Tunai")
                    add("qris" to "QRIS")
                    if (creditEnabled) add("credit" to "Kredit")
                }
                methods.forEach { (m, label) ->
                    val active = payMethod == m
                    Surface(
                        onClick = { onPayMethod(m) },
                        color = if (active) RacingOrange else RacingCard2,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (active) RacingOrangeLight else RacingBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            label,
                            modifier = Modifier.padding(vertical = 10.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            color = if (active) Color.White else RacingMuted,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Customer & print format
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { onCustomerName(it) },
                        label = { Text(if (payMethod == "credit") "Pelanggan (Wajib)" else "Pelanggan (Ops)") },
                        singleLine = true,
                        colors = racingTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (customers.isNotEmpty()) {
                    Box {
                        RacingOutlineButton("Pilih", onClick = { showCustMenu = true })
                        DropdownMenu(expanded = showCustMenu, onDismissRequest = { showCustMenu = false }) {
                            customers.forEach { name ->
                                DropdownMenuItem(text = { Text(name) }, onClick = { onCustomerName(name); showCustMenu = false })
                            }
                        }
                    }
                }
                Box {
                    RacingOutlineButton(printFormat.removePrefix("r").uppercase(), onClick = { showFmtMenu = true })
                    DropdownMenu(expanded = showFmtMenu, onDismissRequest = { showFmtMenu = false }) {
                        listOf("r58" to "58mm", "r80" to "80mm", "rA5" to "A5", "rA4" to "A4", "rF4" to "F4").forEach { (f, lbl) ->
                            DropdownMenuItem(text = { Text(lbl) }, onClick = { onPrintFormat(f); showFmtMenu = false })
                        }
                    }
                }
            }

            if (payMethod == "cash" || payMethod == "credit") {
                MoneyOutlinedField(
                    value = payAmount,
                    onValueChange = onPayAmount,
                    label = if (payMethod == "credit") "DP / Bayar Awal" else "Uang Bayar",
                    modifier = Modifier.fillMaxWidth()
                )
                if (payMethod == "cash" && totals.total > 0L) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val quick = listOf(totals.total, 20000L, 50000L, 100000L, 200000L, 500000L).distinct()
                        quick.forEach { amt ->
                            Surface(
                                onClick = { onPayAmount(amt) },
                                color = RacingCard2,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, RacingBorder)
                            ) {
                                Text(
                                    if (amt == totals.total) "Pas" else fmtRp(amt).replace("Rp ", ""),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RacingCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    val change = payAmount - totals.total
                    Text(
                        text = if (change >= 0L) "Kembali: ${fmtRp(change)}" else "Kurang: ${fmtRp(-change)}",
                        color = if (change >= 0L) RacingGreen else RacingRed,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            RacingButton(
                text = "BAYAR & SIMPAN • ${fmtRp(totals.total)}",
                onClick = onCheckout,
                enabled = cart.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("checkout_button")
            )
        }
    }

    customPriceItem?.let { item ->
        var newPrice by remember { mutableLongStateOf(item.price) }
        Dialog(onDismissRequest = { customPriceItem = null }) {
            Surface(color = RacingCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Ubah Harga Satuan", style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
                    Text(item.name, style = MaterialTheme.typography.bodySmall, color = RacingCyan)
                    MoneyOutlinedField(newPrice, { newPrice = it }, "Harga Custom", Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RacingOutlineButton("Batal", onClick = { customPriceItem = null }, modifier = Modifier.weight(1f))
                        RacingButton("Terapkan", onClick = {
                            if (newPrice > 0L) onPriceMode(item.productId, "custom", newPrice)
                            customPriceItem = null
                        }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
