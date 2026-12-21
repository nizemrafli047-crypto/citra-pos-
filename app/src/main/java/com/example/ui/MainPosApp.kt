package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PosPage
import com.example.data.SidebarMode
import com.example.data.UiState
import com.example.ui.components.CategoryManagerDialog
import com.example.ui.components.CommandPaletteDialog
import com.example.ui.components.ExcelImportDialog
import com.example.ui.components.KeyboardHelpDialog
import com.example.ui.components.LogoBadge
import com.example.ui.components.ScannerDialog
import com.example.ui.components.StatusBadge
import com.example.ui.components.StockInModal
import com.example.ui.components.SyncPill
import com.example.ui.components.WaShareDialog
import com.example.ui.screens.CriticalStockScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.PinLoginScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.ReceivablesScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettlementsScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.StockInScreen
import com.example.ui.screens.SuppliersScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.RacingBg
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
import com.example.util.fmtTopDate
import kotlinx.coroutines.launch

@Composable
fun MainPosApp(
    viewModel: PosViewModel,
    onSignOutGoogle: () -> Unit
) {
    val bootState by viewModel.bootState.collectAsStateWithLifecycle()
    val activeStaff by viewModel.activeStaff.collectAsStateWithLifecycle()
    val store by viewModel.store.collectAsStateWithLifecycle()
    val lastUsername by viewModel.lastStaffUsername.collectAsStateWithLifecycle()
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()
    val currentPage by viewModel.currentPage.collectAsStateWithLifecycle()
    val viewCfg by viewModel.viewConfig.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val scanLog by viewModel.scanLog.collectAsStateWithLifecycle()

    val showScanner by viewModel.showScanner.collectAsStateWithLifecycle()
    val showPalette by viewModel.showPalette.collectAsStateWithLifecycle()
    val showKbdHelp by viewModel.showKbdHelp.collectAsStateWithLifecycle()
    val waShareState by viewModel.waShareState.collectAsStateWithLifecycle()
    val stockInTarget by viewModel.stockInProductTarget.collectAsStateWithLifecycle()
    val showCatMgr by viewModel.showCategoryManager.collectAsStateWithLifecycle()
    val showExcel by viewModel.showExcelImport.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(toast?.id) {
        val t = toast ?: return@LaunchedEffect
        val res = snackbarHostState.showSnackbar(
            message = t.message,
            actionLabel = t.undoLabel,
            duration = if (t.undoLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (res == SnackbarResult.ActionPerformed) t.onUndo?.invoke()
        viewModel.clearToast()
    }

    if (bootState is UiState.Loading) {
        Box(modifier = Modifier.fillMaxSize().background(RacingBg), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LogoBadge(store.logo, 64.dp)
                Text("Memuat Citra Abadi POS...", color = RacingMuted, style = MaterialTheme.typography.bodyMedium)
            }
        }
        return
    }

    if (activeStaff == null) {
        PinLoginScreen(
            store = store,
            googleEmail = viewModel.googleEmail,
            defaultUsername = lastUsername,
            errorMessage = pinError,
            onLogin = viewModel::loginWithPin,
            onClearError = viewModel::clearPinError,
            onSignOutGoogle = onSignOutGoogle
        )
        return
    }

    val role = activeStaff?.role ?: "kasir"
    val criticalCount = remember(products, settings.criticalThreshold) {
        products.count { it.stock <= settings.criticalThreshold }
    }
    val visiblePages = remember(role) { PosPage.entries.filter { !it.adminOnly || role == "admin" } }

    if (currentPage != PosPage.KASIR) {
        BackHandler { viewModel.navigate(PosPage.KASIR) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(RacingBg)) {
        val isWide = maxWidth >= 840.dp

        val mainScaffold: @Composable () -> Unit = {
            Scaffold(
                containerColor = RacingBg,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = RacingCard2,
                            contentColor = RacingText,
                            actionColor = RacingOrangeLight
                        )
                    }
                },
                topBar = {
                    Surface(color = RacingCard, border = BorderStroke(0.5.dp, RacingBorder)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (isWide) {
                                        val next = when (viewCfg.sb) {
                                            SidebarMode.FULL -> SidebarMode.MINI
                                            SidebarMode.MINI -> SidebarMode.HIDDEN
                                            SidebarMode.HIDDEN -> SidebarMode.FULL
                                        }
                                        viewModel.updateViewConfig { it.copy(sb = next) }
                                    } else {
                                        scope.launch { drawerState.open() }
                                    }
                                },
                                modifier = Modifier.testTag("hamburger_menu_button")
                            ) {
                                Icon(Icons.Rounded.Menu, contentDescription = "Menu Navigasi", tint = RacingText)
                            }
                            Text(
                                "${currentPage.emoji} ${currentPage.title}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = RacingText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isWide) {
                                Text(fmtTopDate(), style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                            }
                            SyncPill(syncStatus, { viewModel.forceSync() })
                            IconButton(onClick = viewModel::toggleSound) {
                                Icon(
                                    if (viewCfg.sound) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                    contentDescription = "Suara Scan",
                                    tint = if (viewCfg.sound) RacingCyan else RacingMuted
                                )
                            }
                            IconButton(onClick = { viewModel.setShowPalette(true) }) {
                                Icon(Icons.Rounded.Search, contentDescription = "Command Palette", tint = RacingOrangeLight)
                            }
                            if (isWide) {
                                IconButton(onClick = { viewModel.setShowKbdHelp(true) }) {
                                    Icon(Icons.Rounded.Keyboard, contentDescription = "Pintasan Keyboard", tint = RacingMuted)
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    when (currentPage) {
                        PosPage.KASIR -> PosScreen(viewModel)
                        PosPage.PRODUK -> ProductsScreen(viewModel)
                        PosPage.TRANSAKSI -> TransactionsScreen(viewModel)
                        PosPage.LAPORAN -> ReportScreen(viewModel)
                        PosPage.SETORAN -> SettlementsScreen(viewModel)
                        PosPage.PIUTANG -> ReceivablesScreen(viewModel)
                        PosPage.MASUK -> StockInScreen(viewModel)
                        PosPage.PELANGGAN -> CustomersScreen(viewModel)
                        PosPage.SUPLAYER -> SuppliersScreen(viewModel)
                        PosPage.KRITIS -> CriticalStockScreen(viewModel)
                        PosPage.PENGATURAN -> SettingsScreen(viewModel, onSignOutGoogle)
                        PosPage.SETUP -> SetupScreen(viewModel)
                    }
                }
            }
        }

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                if (viewCfg.sb != SidebarMode.HIDDEN && !viewCfg.focus) {
                    SidebarContent(
                        storeName = store.name,
                        storeLogo = store.logo,
                        staffName = activeStaff?.name.orEmpty(),
                        staffRole = role,
                        pages = visiblePages,
                        currentPage = currentPage,
                        criticalCount = criticalCount,
                        mini = viewCfg.sb == SidebarMode.MINI,
                        onSelect = { viewModel.navigate(it) },
                        onLogoutStaff = viewModel::logoutStaff,
                        modifier = Modifier.width(if (viewCfg.sb == SidebarMode.MINI) 72.dp else 232.dp).fillMaxHeight()
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    mainScaffold()
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = RacingCard,
                        modifier = Modifier.width(270.dp)
                    ) {
                        SidebarContent(
                            storeName = store.name,
                            storeLogo = store.logo,
                            staffName = activeStaff?.name.orEmpty(),
                            staffRole = role,
                            pages = visiblePages,
                            currentPage = currentPage,
                            criticalCount = criticalCount,
                            mini = false,
                            onSelect = {
                                viewModel.navigate(it)
                                scope.launch { drawerState.close() }
                            },
                            onLogoutStaff = {
                                scope.launch { drawerState.close() }
                                viewModel.logoutStaff()
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            ) {
                Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                    mainScaffold()
                }
            }
        }
    }

    // ---- Global Dialogs ----
    if (showScanner) {
        ScannerDialog(
            scanLog = scanLog,
            onScanResult = viewModel::handleScanCode,
            onDismiss = viewModel::closeScanner
        )
    }

    if (showPalette) {
        CommandPaletteDialog(
            role = role,
            products = products,
            onNavigate = viewModel::navigate,
            onAddProductToCart = { viewModel.addToCart(it, 1) },
            onOpenScanner = { viewModel.openScanner() },
            onDismiss = { viewModel.setShowPalette(false) }
        )
    }

    if (showKbdHelp) {
        KeyboardHelpDialog { viewModel.setShowKbdHelp(false) }
    }

    waShareState?.let { ws ->
        WaShareDialog(
            state = ws,
            store = store,
            customers = customers,
            suppliers = suppliers,
            onToast = { viewModel.showToast(it) },
            onDismiss = viewModel::closeWaShare
        )
    }

    stockInTarget?.let { prod ->
        StockInModal(
            product = prod,
            suppliers = suppliers,
            onConfirm = { qty, buy, sell, sup -> viewModel.recordStockIn(prod, qty, buy, sell, sup) },
            onDismiss = viewModel::closeStockInModal
        )
    }

    if (showCatMgr) {
        CategoryManagerDialog(
            categories = categories,
            onAddOrRename = viewModel::saveCategory,
            onDelete = viewModel::deleteCategory,
            onDismiss = { viewModel.setShowCategoryManager(false) }
        )
    }

    if (showExcel) {
        ExcelImportDialog(
            products = products,
            onCommit = { rows, mode -> viewModel.commitExcelImport(rows, mode) {} },
            onToast = { viewModel.showToast(it) },
            onDismiss = { viewModel.setShowExcelImport(false) }
        )
    }
}

@Composable
private fun SidebarContent(
    storeName: String,
    storeLogo: String,
    staffName: String,
    staffRole: String,
    pages: List<PosPage>,
    currentPage: PosPage,
    criticalCount: Int,
    mini: Boolean,
    onSelect: (PosPage) -> Unit,
    onLogoutStaff: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = RacingCard,
        border = BorderStroke(0.5.dp, RacingBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
            ) {
                LogoBadge(storeLogo, 40.dp)
                if (!mini) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(storeName.uppercase(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black, color = RacingOrangeLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Racing POS", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                    }
                }
            }
            HorizontalDivider(color = RacingBorder, modifier = Modifier.padding(vertical = 6.dp))

            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                pages.forEach { p ->
                    val active = currentPage == p
                    Surface(
                        onClick = { onSelect(p) },
                        color = if (active) RacingOrange.copy(alpha = 0.2f) else Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        border = if (active) BorderStroke(1.dp, RacingOrange.copy(alpha = 0.6f)) else null,
                        modifier = Modifier.fillMaxWidth().testTag("nav_${p.route}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (mini) Arrangement.Center else Arrangement.spacedBy(10.dp)
                        ) {
                            Text(p.emoji)
                            if (!mini) {
                                Text(
                                    p.navLabel,
                                    color = if (active) RacingOrangeLight else RacingText,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (p == PosPage.KRITIS && criticalCount > 0) {
                                    StatusBadge("$criticalCount", RacingRed)
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = RacingBorder, modifier = Modifier.padding(vertical = 6.dp))
            if (!mini) {
                Surface(color = RacingCard2, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(staffName, color = RacingText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(if (staffRole == "admin") "ADMIN" else "KASIR", color = if (staffRole == "admin") RacingGreen else RacingCyan, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Surface(
                onClick = onLogoutStaff,
                color = RacingRed.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("lock_pin_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Kunci Kasir", tint = RacingRed, modifier = Modifier.size(18.dp))
                    if (!mini) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kunci / Ganti Shift", color = RacingRed, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
