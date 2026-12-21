package com.example.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.CartItem
import com.example.data.Category
import com.example.data.Customer
import com.example.data.ExcelImportRow
import com.example.data.MonthlyReport
import com.example.data.PosPage
import com.example.data.PosRepository
import com.example.data.PosTransaction
import com.example.data.Product
import com.example.data.Receivable
import com.example.data.SavedView
import com.example.data.ScanLogEntry
import com.example.data.SeedData
import com.example.data.Settlement
import com.example.data.StaffUser
import com.example.data.StockIn
import com.example.data.StoreProfile
import com.example.data.Supplier
import com.example.data.SyncStatus
import com.example.data.ToastMessage
import com.example.data.UiState
import com.example.data.ViewConfig
import com.example.data.ViewPrefsStore
import com.example.data.parsedItems
import com.example.util.dstr
import com.example.util.fmtDMillis
import com.example.util.isoFromMillis
import com.example.util.monthName
import com.example.util.mstr
import com.example.util.nowIso
import com.example.util.parseIsoMillis
import com.example.util.playBeep
import com.example.util.sha256
import com.example.util.uid
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToLong

data class CartTotals(
    val subtotal: Long = 0L,
    val discount: Long = 0L,
    val tax: Long = 0L,
    val total: Long = 0L,
    val itemCount: Int = 0
)

data class WaShareState(
    val title: String,
    val message: String,
    val initialPhone: String = "",
    val posterProduct: Product? = null
)

class PosViewModel(
    private val repository: PosRepository,
    private val prefsStore: ViewPrefsStore,
    appContext: Context,
    val userId: String,
    val googleEmail: String,
    val googleDisplayName: String
) : ViewModel() {

    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    // ---- Navigation & Session ----
    private val _currentPage = MutableStateFlow(PosPage.KASIR)
    val currentPage: StateFlow<PosPage> = _currentPage.asStateFlow()

    private val _activeStaff = MutableStateFlow<StaffUser?>(null)
    val activeStaff: StateFlow<StaffUser?> = _activeStaff.asStateFlow()

    private val _lastStaffUsername = MutableStateFlow("admin")
    val lastStaffUsername: StateFlow<String> = _lastStaffUsername.asStateFlow()

    private val _pinAttempts = MutableStateFlow(0)
    private val _pinLockUntil = MutableStateFlow(0L)
    val pinLockUntil: StateFlow<Long> = _pinLockUntil.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    // ---- Core Data States ----
    private val _bootState = MutableStateFlow<UiState<Boolean>>(UiState.Loading)
    val bootState: StateFlow<UiState<Boolean>> = _bootState.asStateFlow()

    private val _store = MutableStateFlow(SeedData.defaultStore)
    val store: StateFlow<StoreProfile> = _store.asStateFlow()

    private val _settings = MutableStateFlow(SeedData.defaultSettings)
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()

    private val _staff = MutableStateFlow<List<StaffUser>>(emptyList())
    val staff: StateFlow<List<StaffUser>> = _staff.asStateFlow()

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _transactions = MutableStateFlow<List<PosTransaction>>(emptyList())
    val transactions: StateFlow<List<PosTransaction>> = _transactions.asStateFlow()

    private val _receivables = MutableStateFlow<List<Receivable>>(emptyList())
    val receivables: StateFlow<List<Receivable>> = _receivables.asStateFlow()

    private val _settlements = MutableStateFlow<List<Settlement>>(emptyList())
    val settlements: StateFlow<List<Settlement>> = _settlements.asStateFlow()

    private val _customers = MutableStateFlow<List<Customer>>(emptyList())
    val customers: StateFlow<List<Customer>> = _customers.asStateFlow()

    private val _suppliers = MutableStateFlow<List<Supplier>>(emptyList())
    val suppliers: StateFlow<List<Supplier>> = _suppliers.asStateFlow()

    private val _stockIn = MutableStateFlow<List<StockIn>>(emptyList())
    val stockIn: StateFlow<List<StockIn>> = _stockIn.asStateFlow()

    private val _reports = MutableStateFlow<List<MonthlyReport>>(emptyList())
    val reports: StateFlow<List<MonthlyReport>> = _reports.asStateFlow()

    private val _savedViews = MutableStateFlow<List<SavedView>>(emptyList())
    val savedViews: StateFlow<List<SavedView>> = _savedViews.asStateFlow()

    private val _viewConfig = MutableStateFlow(ViewConfig())
    val viewConfig: StateFlow<ViewConfig> = _viewConfig.asStateFlow()

    // ---- Sync & Network ----
    private val _isOnline = MutableStateFlow(checkIsOnline())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    private val _syncStatus = MutableStateFlow(SyncStatus.SYNCING)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    val lastSyncMillis: StateFlow<Long> = repository.lastSyncMillis

    // ---- POS Cart ----
    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _cartDiscRp = MutableStateFlow(0L)
    val cartDiscRp: StateFlow<Long> = _cartDiscRp.asStateFlow()

    private val _cartDiscPct = MutableStateFlow(0.0)
    val cartDiscPct: StateFlow<Double> = _cartDiscPct.asStateFlow()

    private val _cartTaxEnabled = MutableStateFlow(false)
    val cartTaxEnabled: StateFlow<Boolean> = _cartTaxEnabled.asStateFlow()

    private val _payMethod = MutableStateFlow("cash")
    val payMethod: StateFlow<String> = _payMethod.asStateFlow()

    private val _cartPayAmount = MutableStateFlow(0L)
    val cartPayAmount: StateFlow<Long> = _cartPayAmount.asStateFlow()

    private val _cartCustomerName = MutableStateFlow("")
    val cartCustomerName: StateFlow<String> = _cartCustomerName.asStateFlow()

    private val _cartPrintFormat = MutableStateFlow("r58")
    val cartPrintFormat: StateFlow<String> = _cartPrintFormat.asStateFlow()

    private val _lastPrintedTx = MutableStateFlow<PosTransaction?>(null)
    val lastPrintedTx: StateFlow<PosTransaction?> = _lastPrintedTx.asStateFlow()

    // ---- Global Dialogs / Modals ----
    private val _showScanner = MutableStateFlow(false)
    val showScanner: StateFlow<Boolean> = _showScanner.asStateFlow()

    private val _scannerTargetCallback = MutableStateFlow<((String) -> Unit)?>(null)
    private val _showPalette = MutableStateFlow(false)
    val showPalette: StateFlow<Boolean> = _showPalette.asStateFlow()

    private val _showKbdHelp = MutableStateFlow(false)
    val showKbdHelp: StateFlow<Boolean> = _showKbdHelp.asStateFlow()

    private val _waShareState = MutableStateFlow<WaShareState?>(null)
    val waShareState: StateFlow<WaShareState?> = _waShareState.asStateFlow()

    private val _stockInProductTarget = MutableStateFlow<Product?>(null)
    val stockInProductTarget: StateFlow<Product?> = _stockInProductTarget.asStateFlow()

    private val _showCategoryManager = MutableStateFlow(false)
    val showCategoryManager: StateFlow<Boolean> = _showCategoryManager.asStateFlow()

    private val _showExcelImport = MutableStateFlow(false)
    val showExcelImport: StateFlow<Boolean> = _showExcelImport.asStateFlow()

    private val _scanLog = MutableStateFlow<List<ScanLogEntry>>(emptyList())
    val scanLog: StateFlow<List<ScanLogEntry>> = _scanLog.asStateFlow()

    private val _toast = MutableStateFlow<ToastMessage?>(null)
    val toast: StateFlow<ToastMessage?> = _toast.asStateFlow()

    private val _syncLogs = MutableStateFlow<List<String>>(emptyList())
    val syncLogs: StateFlow<List<String>> = _syncLogs.asStateFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
            addSyncLog("Jaringan terhubung — sinkronisasi otomatis aktif.")
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkIsOnline()
            if (!_isOnline.value) {
                addSyncLog("Mode offline — data tersimpan lokal & akan tersinkron saat online.")
            }
        }
    }

    init {
        try {
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }

        viewModelScope.launch {
            prefsStore.viewConfigFlow.collect { _viewConfig.value = it }
        }
        viewModelScope.launch {
            prefsStore.lastStaffUsernameFlow.collect { _lastStaffUsername.value = it }
        }

        viewModelScope.launch {
            combine(
                _isOnline,
                repository.hasPendingWrites,
                repository.isFromCache,
                _syncError
            ) { online, pending, fromCache, err ->
                when {
                    err != null -> SyncStatus.ERROR
                    !online -> SyncStatus.OFFLINE_LOCAL
                    pending -> SyncStatus.PENDING_SYNC
                    fromCache -> SyncStatus.SYNCING
                    else -> SyncStatus.ONLINE_SYNCED
                }
            }.collect { _syncStatus.value = it }
        }

        viewModelScope.launch {
            val seedRes = repository.ensureSeeded()
            if (seedRes.isFailure) {
                addSyncLog("Seed tertunda/offline: ${seedRes.exceptionOrNull()?.message}")
            } else {
                addSyncLog("Database Citra Abadi siap (offline cache + cloud sync).")
            }
            _bootState.value = UiState.Success(true)
            startObservers()
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
    }

    private fun checkIsOnline(): Boolean {
        return try {
            val net = connectivityManager.activeNetwork ?: return false
            val caps = connectivityManager.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    private fun addSyncLog(msg: String) {
        val time = nowIso().substring(11, 19)
        _syncLogs.value = (listOf("[$time] $msg") + _syncLogs.value).take(40)
    }

    private fun <T> observeSafe(name: String, flow: Flow<T>, onValue: (T) -> Unit) {
        viewModelScope.launch {
            flow.catch { error ->
                val cause = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (cause != null) {
                    val friendly = when (cause.code) {
                        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                            "Akses ditolak pada $name. Pastikan akun Google aktif."
                        else -> "Sinkronisasi $name terganggu: ${cause.message}"
                    }
                    _syncError.value = friendly
                    addSyncLog(friendly)
                } else if (error is CancellationException) {
                    throw error
                } else {
                    addSyncLog("Error $name: ${error.message}")
                }
            }.collect { value ->
                _syncError.value = null
                onValue(value)
            }
        }
    }

    private fun startObservers() {
        observeSafe("storeProfile", repository.observeStoreProfile()) { _store.value = it }
        observeSafe("appSettings", repository.observeAppSettings()) { st ->
            _settings.value = st
            _cartPrintFormat.value = st.printFormat
            _cartTaxEnabled.value = st.taxRate > 0.0
        }
        observeSafe("categories", repository.observeCategories()) { _categories.value = it }
        observeSafe("staff", repository.observeStaff()) { _staff.value = it }
        observeSafe("products", repository.observeProducts()) { _products.value = it }
        observeSafe("transactions", repository.observeTransactions()) {
            _transactions.value = it
            maybeAutoReport()
        }
        observeSafe("receivables", repository.observeReceivables()) { _receivables.value = it }
        observeSafe("settlements", repository.observeSettlements()) { _settlements.value = it }
        observeSafe("customers", repository.observeCustomers()) { _customers.value = it }
        observeSafe("suppliers", repository.observeSuppliers()) { _suppliers.value = it }
        observeSafe("stockIn", repository.observeStockIn()) { _stockIn.value = it }
        observeSafe("reports", repository.observeReports()) { _reports.value = it }
        observeSafe("savedViews", repository.observeSavedViews()) { _savedViews.value = it }
    }

    // ---- Toasts / Snackbars ----
    fun showToast(
        message: String,
        type: String = "success",
        undoLabel: String? = null,
        onUndo: (() -> Unit)? = null
    ) {
        _toast.value = ToastMessage(
            id = System.currentTimeMillis(),
            message = message,
            type = type,
            undoLabel = undoLabel,
            onUndo = onUndo
        )
    }

    fun clearToast() {
        _toast.value = null
    }

    // ---- Navigation & Staff Auth ----
    fun navigate(page: PosPage) {
        val role = _activeStaff.value?.role ?: "kasir"
        if (page.adminOnly && role != "admin") {
            showToast("Halaman ini khusus Admin.", "warning")
            return
        }
        _currentPage.value = page
    }

    fun loginWithPin(usernameInput: String, pin: String) {
        val now = System.currentTimeMillis()
        if (now < _pinLockUntil.value) {
            val sec = ((_pinLockUntil.value - now) / 1000L).coerceAtLeast(1L)
            _pinError.value = "Terlalu banyak percobaan. Tunggu ${sec}d."
            return
        }
        val uName = usernameInput.trim().lowercase()
        val staffList = _staff.value.ifEmpty { SeedData.defaultStaff }
        val user = staffList.find { it.username.lowercase() == uName }
        val inputHash = sha256(pin)
        if (user != null && user.pinHash == inputHash) {
            _activeStaff.value = user
            _pinAttempts.value = 0
            _pinError.value = null
            _pinLockUntil.value = 0L
            viewModelScope.launch { prefsStore.saveLastStaffUsername(user.username) }
            if (user.role != "admin" && _currentPage.value.adminOnly) {
                _currentPage.value = PosPage.KASIR
            }
            showToast("Selamat bertugas, ${user.name}!")
        } else {
            val next = _pinAttempts.value + 1
            _pinAttempts.value = next
            if (next >= 5) {
                _pinLockUntil.value = now + 30_000L
                _pinAttempts.value = 0
                _pinError.value = "PIN salah 5x — terkunci 30 detik."
                viewModelScope.launch {
                    delay(30_200L)
                    if (System.currentTimeMillis() >= _pinLockUntil.value) _pinError.value = null
                }
            } else {
                _pinError.value = "Username atau PIN salah (${next}/5)"
            }
        }
    }

    fun clearPinError() {
        _pinError.value = null
    }

    fun logoutStaff() {
        _activeStaff.value = null
        _currentPage.value = PosPage.KASIR
    }

    // ---- View Config ----
    fun updateViewConfig(transform: (ViewConfig) -> ViewConfig) {
        val next = transform(_viewConfig.value)
        _viewConfig.value = next
        viewModelScope.launch { prefsStore.saveViewConfig(next) }
    }

    fun toggleSound() {
        val next = !_viewConfig.value.sound
        updateViewConfig { it.copy(sound = next) }
        showToast(if (next) "Suara scan aktif" else "Suara scan dibisukan", "info")
    }

    // ---- Sync ----
    fun forceSync() {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.SYNCING
            val res = repository.forceSyncNow()
            if (res.isSuccess) {
                _syncError.value = null
                addSyncLog("Sinkronisasi cloud manual berhasil.")
                showToast("Data tersinkron dengan cloud!")
            } else {
                addSyncLog("Sinkronisasi gagal (offline): ${res.exceptionOrNull()?.message}")
                showToast("Sedang offline — data tetap aman tersimpan lokal.", "warning")
            }
        }
    }

    // ---- Cart Math & Actions ----
    private fun resolveCartPrice(item: CartItem, product: Product?, qty: Int, mode: String, customPrice: Long): Long {
        val wsEnabled = _settings.value.wholesaleEnabled
        val p = product ?: return item.price
        return when (mode) {
            "ecer" -> p.sellPrice
            "grosir" -> if (p.wholesalePrice > 0L) p.wholesalePrice else p.sellPrice
            "custom" -> if (customPrice > 0L) customPrice else p.sellPrice
            else -> { // auto
                if (wsEnabled && p.wholesalePrice > 0L && p.wholesaleMin > 0L && qty >= p.wholesaleMin) {
                    p.wholesalePrice
                } else {
                    p.sellPrice
                }
            }
        }
    }

    fun addToCart(product: Product, qtyDelta: Int = 1) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.productId == product.id }
        if (idx >= 0) {
            val existing = current[idx]
            val nextQty = (existing.qty + qtyDelta).coerceAtLeast(1)
            if (nextQty > product.stock && product.stock > 0L) {
                showToast("Stok ${product.name} tersisa ${product.stock}", "warning")
            }
            val nextPrice = resolveCartPrice(existing, product, nextQty, existing.priceMode, existing.customPrice)
            current[idx] = existing.copy(qty = nextQty, price = nextPrice, basePrice = product.sellPrice)
        } else {
            val initQty = qtyDelta.coerceAtLeast(1)
            if (product.stock <= 0L) {
                showToast("Stok ${product.name} habis (ditambahkan tetap untuk catatan)", "warning")
            }
            val temp = CartItem(
                productId = product.id, name = product.name, cat = product.cat,
                image = product.image, qty = initQty, basePrice = product.sellPrice,
                price = product.sellPrice, buyPrice = product.buyPrice, priceMode = "auto"
            )
            val resolved = resolveCartPrice(temp, product, initQty, "auto", 0L)
            current.add(temp.copy(price = resolved))
        }
        _cart.value = current
        if (_viewConfig.value.sound && _settings.value.beep) playBeep()
    }

    fun changeCartQty(productId: String, delta: Int) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.productId == productId }
        if (idx < 0) return
        val existing = current[idx]
        val nextQty = existing.qty + delta
        if (nextQty <= 0) {
            current.removeAt(idx)
        } else {
            val p = _products.value.find { it.id == productId }
            val nextPrice = resolveCartPrice(existing, p, nextQty, existing.priceMode, existing.customPrice)
            current[idx] = existing.copy(qty = nextQty, price = nextPrice)
        }
        _cart.value = current
    }

    fun removeFromCart(productId: String) {
        _cart.value = _cart.value.filterNot { it.productId == productId }
    }

    fun setItemPriceMode(productId: String, mode: String, customPrice: Long = 0L) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.productId == productId }
        if (idx < 0) return
        val existing = current[idx]
        val p = _products.value.find { it.id == productId }
        val nextCustom = if (mode == "custom") customPrice else existing.customPrice
        val nextPrice = resolveCartPrice(existing, p, existing.qty, mode, nextCustom)
        current[idx] = existing.copy(priceMode = mode, customPrice = nextCustom, price = nextPrice)
        _cart.value = current
    }

    fun clearCart() {
        _cart.value = emptyList()
        _cartDiscRp.value = 0L
        _cartDiscPct.value = 0.0
        _cartPayAmount.value = 0L
        _cartCustomerName.value = ""
        _payMethod.value = "cash"
    }

    fun setCartDiscRp(amount: Long) { _cartDiscRp.value = amount.coerceAtLeast(0L) }
    fun setCartDiscPct(pct: Double) { _cartDiscPct.value = pct.coerceIn(0.0, 100.0) }
    fun setCartTaxEnabled(enabled: Boolean) { _cartTaxEnabled.value = enabled }
    fun setPayMethod(method: String) {
        _payMethod.value = method
        if (method == "qris") {
            _cartPayAmount.value = computeCartTotals().total
        }
    }
    fun setCartPayAmount(amount: Long) { _cartPayAmount.value = amount.coerceAtLeast(0L) }
    fun setCartCustomerName(name: String) { _cartCustomerName.value = name }
    fun setCartPrintFormat(fmt: String) { _cartPrintFormat.value = fmt }

    fun computeCartTotals(): CartTotals {
        val items = _cart.value
        val subtotal = items.sumOf { it.price * it.qty }
        val itemCount = items.sumOf { it.qty }
        val discEnabled = _settings.value.discountEnabled
        val rawDisc = if (discEnabled) {
            _cartDiscRp.value + (subtotal * _cartDiscPct.value / 100.0).roundToLong()
        } else 0L
        val discount = rawDisc.coerceIn(0L, subtotal)
        val afterDisc = (subtotal - discount).coerceAtLeast(0L)
        val rate = if (_cartTaxEnabled.value) _settings.value.taxRate else 0.0
        val tax = (afterDisc * rate / 100.0).roundToLong()
        return CartTotals(subtotal, discount, tax, afterDisc + tax, itemCount)
    }

    fun checkout(onSuccess: (PosTransaction) -> Unit) {
        val items = _cart.value
        if (items.isEmpty()) {
            showToast("Keranjang masih kosong!", "warning")
            return
        }
        val totals = computeCartTotals()
        val meth = _payMethod.value
        val custName = _cartCustomerName.value.trim()
        if (meth == "credit" && custName.isBlank()) {
            showToast("Isi nama pelanggan untuk transaksi Kredit/Bon!", "warning")
            return
        }
        val pay = when (meth) {
            "qris" -> totals.total
            "credit" -> _cartPayAmount.value.coerceIn(0L, totals.total)
            else -> _cartPayAmount.value
        }
        if (meth == "cash" && pay < totals.total) {
            showToast("Uang bayar kurang dari total!", "warning")
            return
        }

        val txId = "TX_${System.currentTimeMillis()}"
        val txCode = "TX${(System.currentTimeMillis() % 1_000_000L).toString().padStart(6, '0')}"
        val existingCust = _customers.value.find { it.name.equals(custName, true) }
        val newCustomer = if (custName.isNotBlank() && existingCust == null) {
            Customer(id = uid("C"), name = custName, nip = "", phone = "", rek = "")
        } else null
        val custId = existingCust?.id ?: newCustomer?.id.orEmpty()

        val tx = PosTransaction(
            id = txId,
            txCode = txCode,
            datetimeIso = nowIso(),
            cashier = _activeStaff.value?.name ?: "Kasir",
            items = items.map {
                mapOf(
                    "id" to it.productId,
                    "name" to it.name,
                    "price" to it.price,
                    "basePrice" to it.basePrice,
                    "buyPrice" to it.buyPrice,
                    "qty" to it.qty
                )
            },
            subtotal = totals.subtotal,
            discount = totals.discount,
            tax = totals.tax,
            taxRate = if (_cartTaxEnabled.value) _settings.value.taxRate else 0.0,
            total = totals.total,
            pay = pay,
            change = if (meth == "cash") (pay - totals.total).coerceAtLeast(0L) else 0L,
            method = meth,
            customerName = custName,
            customerId = custId,
            printFormat = _cartPrintFormat.value
        )

        val newReceivable = if (meth == "credit" && (totals.total - pay) > 0L) {
            Receivable(
                id = uid("R"),
                customerName = custName,
                amount = totals.total - pay,
                txId = txCode,
                datetimeIso = tx.datetimeIso,
                paid = false,
                paidDateIso = null,
                note = "Kredit kasir ($txCode)"
            )
        } else null

        viewModelScope.launch {
            val res = repository.checkoutTransaction(tx, items, _products.value, newReceivable, newCustomer)
            if (res.isSuccess) {
                _lastPrintedTx.value = tx
                clearCart()
                showToast("Transaksi $txCode berhasil!")
                onSuccess(tx)
            } else {
                showToast("Gagal menyimpan transaksi: ${res.exceptionOrNull()?.message}", "error")
            }
        }
    }

    // ---- Scanner & Modals ----
    fun openScanner(onResult: ((String) -> Unit)? = null) {
        _scannerTargetCallback.value = onResult
        _showScanner.value = true
    }

    fun closeScanner() {
        _showScanner.value = false
        _scannerTargetCallback.value = null
    }

    fun handleScanCode(raw: String, mode: String = "Kamera") {
        val code = raw.trim()
        if (code.isBlank()) return
        val cb = _scannerTargetCallback.value
        if (cb != null) {
            cb(code)
            _scanLog.value = listOf(ScanLogEntry(nowIso(), code, "Input SKU", mode, true)) + _scanLog.value
            if (_viewConfig.value.sound && _settings.value.beep) playBeep()
            closeScanner()
            return
        }
        val product = _products.value.find {
            it.sku.equals(code, true) || it.name.equals(code, true)
        }
        if (product != null) {
            addToCart(product, 1)
            _scanLog.value = listOf(ScanLogEntry(nowIso(), code, product.name, mode, true)) + _scanLog.value
            showToast("+1 ${product.name}")
        } else {
            _scanLog.value = listOf(ScanLogEntry(nowIso(), code, "Tidak ditemukan", mode, false)) + _scanLog.value
            showToast("Kode '$code' tidak ditemukan", "warning")
        }
    }

    fun clearScanLog() { _scanLog.value = emptyList() }
    fun setShowPalette(show: Boolean) { _showPalette.value = show }
    fun setShowKbdHelp(show: Boolean) { _showKbdHelp.value = show }
    fun openWaShare(state: WaShareState) { _waShareState.value = state }
    fun closeWaShare() { _waShareState.value = null }
    fun openStockInModal(product: Product) { _stockInProductTarget.value = product }
    fun closeStockInModal() { _stockInProductTarget.value = null }
    fun setShowCategoryManager(show: Boolean) { _showCategoryManager.value = show }
    fun setShowExcelImport(show: Boolean) { _showExcelImport.value = show }

    // ---- CRUD Actions ----
    fun saveStoreProfile(s: StoreProfile) = viewModelScope.launch {
        repository.saveStoreProfile(s)
            .onSuccess { showToast("Profil toko tersimpan!") }
            .onFailure { showToast("Gagal simpan profil: ${it.message}", "error") }
    }

    fun saveAppSettings(s: AppSettings) = viewModelScope.launch {
        repository.saveAppSettings(s)
            .onSuccess { showToast("Pengaturan tersimpan!") }
            .onFailure { showToast("Gagal simpan pengaturan: ${it.message}", "error") }
    }

    fun saveCategory(name: String, existing: Category? = null) = viewModelScope.launch {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return@launch
        if (existing == null) {
            repository.saveCategory(Category(id = uid("cat"), name = trimmed), true)
                .onSuccess { showToast("Kategori '$trimmed' ditambahkan") }
                .onFailure { showToast("Gagal: ${it.message}", "error") }
        } else {
            repository.renameCategoryAndProducts(existing, trimmed, _products.value)
                .onSuccess { showToast("Kategori diubah ke '$trimmed'") }
                .onFailure { showToast("Gagal: ${it.message}", "error") }
        }
    }

    fun deleteCategory(cat: Category) = viewModelScope.launch {
        repository.deleteCategory(cat.id)
            .onSuccess { showToast("Kategori dihapus", "info") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun saveStaff(user: StaffUser, isNew: Boolean) = viewModelScope.launch {
        repository.saveStaff(user, isNew)
            .onSuccess { showToast("Akun ${user.name} tersimpan!") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun deleteStaff(user: StaffUser) = viewModelScope.launch {
        if (user.id == _activeStaff.value?.id) {
            showToast("Tidak bisa menghapus akun yang sedang aktif.", "warning")
            return@launch
        }
        repository.deleteStaff(user.id)
            .onSuccess { showToast("Akun dihapus", "info") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun changeCurrentPin(oldPin: String, newPin: String, onDone: (Boolean) -> Unit) = viewModelScope.launch {
        val cur = _activeStaff.value ?: return@launch onDone(false)
        if (sha256(oldPin) != cur.pinHash) {
            showToast("PIN lama tidak sesuai!", "error")
            return@launch onDone(false)
        }
        if (newPin.length != 6 || !newPin.all { it.isDigit() }) {
            showToast("PIN baru harus 6 angka!", "warning")
            return@launch onDone(false)
        }
        val updated = cur.copy(pinHash = sha256(newPin))
        repository.saveStaff(updated, false)
            .onSuccess {
                _activeStaff.value = updated
                showToast("PIN berhasil diperbarui!")
                onDone(true)
            }
            .onFailure {
                showToast("Gagal ubah PIN: ${it.message}", "error")
                onDone(false)
            }
    }

    fun saveProduct(p: Product, isNew: Boolean) = viewModelScope.launch {
        repository.saveProduct(p, isNew, true, _categories.value)
            .onSuccess { showToast(if (isNew) "Produk ditambahkan!" else "Produk diperbarui!") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun deleteProductsWithUndo(ids: List<String>) {
        val backup = _products.value.filter { it.id in ids }
        if (backup.isEmpty()) return
        viewModelScope.launch {
            repository.deleteProducts(ids)
                .onSuccess {
                    showToast("${backup.size} produk dihapus", "info", "Urungkan") {
                        viewModelScope.launch { repository.bulkRestoreProducts(backup) }
                    }
                }
                .onFailure { showToast("Gagal hapus: ${it.message}", "error") }
        }
    }

    fun bulkMoveCategory(ids: List<String>, newCat: String) = viewModelScope.launch {
        repository.bulkMoveCategory(ids, newCat)
            .onSuccess { showToast("${ids.size} produk dipindah ke $newCat") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun bulkAdjustStock(ids: List<String>, delta: Long) = viewModelScope.launch {
        val targets = _products.value.filter { it.id in ids }
        repository.bulkAdjustStock(targets, delta)
            .onSuccess { showToast("Stok ${targets.size} produk diubah (${if (delta >= 0) "+$delta" else delta})") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun deleteTransactionWithUndo(tx: PosTransaction) = viewModelScope.launch {
        repository.deleteTransaction(tx.id)
            .onSuccess {
                showToast("Transaksi ${tx.txCode} dihapus", "info", "Urungkan") {
                    viewModelScope.launch { repository.saveTransaction(tx) }
                }
            }
            .onFailure { showToast("Gagal hapus: ${it.message}", "error") }
    }

    fun saveReceivable(r: Receivable, isNew: Boolean) = viewModelScope.launch {
        repository.saveReceivable(r, isNew)
            .onSuccess { showToast(if (isNew) "Piutang ditambahkan!" else "Piutang diperbarui!") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun markReceivablePaid(r: Receivable) = viewModelScope.launch {
        val updated = r.copy(paid = true, paidDateIso = nowIso())
        repository.saveReceivable(updated, false)
            .onSuccess { showToast("Piutang ${r.customerName} ditandai LUNAS!") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun deleteReceivableWithUndo(r: Receivable) = viewModelScope.launch {
        repository.deleteReceivable(r.id)
            .onSuccess {
                showToast("Piutang dihapus", "info", "Urungkan") {
                    viewModelScope.launch { repository.saveReceivable(r, true) }
                }
            }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun saveSettlement(s: Settlement, isNew: Boolean) = viewModelScope.launch {
        repository.saveSettlement(s, isNew)
            .onSuccess { showToast(if (isNew) "Setoran kas tersimpan!" else "Setoran diperbarui!") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun deleteSettlementWithUndo(s: Settlement) = viewModelScope.launch {
        repository.deleteSettlement(s.id)
            .onSuccess {
                showToast("Setoran dihapus", "info", "Urungkan") {
                    viewModelScope.launch { repository.saveSettlement(s, true) }
                }
            }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun saveCustomer(c: Customer, isNew: Boolean) = viewModelScope.launch {
        repository.saveCustomer(c, isNew)
            .onSuccess { showToast(if (isNew) "Pelanggan ditambahkan!" else "Pelanggan diperbarui!") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun deleteCustomer(c: Customer) = viewModelScope.launch {
        repository.deleteCustomer(c.id)
            .onSuccess { showToast("Pelanggan dihapus", "info") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun saveSupplier(s: Supplier, isNew: Boolean) = viewModelScope.launch {
        repository.saveSupplier(s, isNew)
            .onSuccess { showToast(if (isNew) "Suplayer ditambahkan!" else "Suplayer diperbarui!") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun deleteSupplier(s: Supplier) = viewModelScope.launch {
        repository.deleteSupplier(s.id)
            .onSuccess { showToast("Suplayer dihapus", "info") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun recordStockIn(
        product: Product,
        qty: Long,
        newBuyPrice: Long,
        newSellPrice: Long,
        supplierName: String
    ) = viewModelScope.launch {
        val prevBuy = product.buyPrice
        val status = when {
            prevBuy == 0L -> "baru"
            newBuyPrice > prevBuy -> "naik"
            newBuyPrice < prevBuy -> "turun"
            else -> "tetap"
        }
        val entry = StockIn(
            id = uid("M"),
            datetimeIso = nowIso(),
            productId = product.id,
            sku = product.sku,
            name = product.name,
            supplier = supplierName.trim(),
            buyPrice = newBuyPrice,
            prevBuyPrice = prevBuy,
            qty = qty,
            status = status
        )
        val changed = newBuyPrice != prevBuy
        val updatedProduct = product.copy(
            buyPrice = newBuyPrice,
            prevBuyPrice = if (changed) prevBuy else product.prevBuyPrice,
            buyChangedAt = if (changed) System.currentTimeMillis() else product.buyChangedAt,
            sellPrice = if (newSellPrice > 0L) newSellPrice else product.sellPrice,
            stock = (product.stock + qty).coerceAtLeast(0L),
            supplier = supplierName.trim().ifBlank { product.supplier }
        )
        val newSup = if (supplierName.isNotBlank() && _suppliers.value.none { it.name.equals(supplierName.trim(), true) }) {
            Supplier(id = uid("SUP"), name = supplierName.trim())
        } else null

        repository.recordStockIn(entry, updatedProduct, newSup)
            .onSuccess {
                val tag = when (status) {
                    "naik" -> " (Harga NAIK)"
                    "turun" -> " (Harga TURUN)"
                    else -> ""
                }
                showToast("Barang masuk +$qty ${product.name}$tag")
                closeStockInModal()
            }
            .onFailure { showToast("Gagal catat barang masuk: ${it.message}", "error") }
    }

    fun updateStockIn(entry: StockIn) = viewModelScope.launch {
        repository.saveStockInOnly(entry, false)
            .onSuccess { showToast("Catatan barang masuk diperbarui") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun deleteStockInWithUndo(entry: StockIn) = viewModelScope.launch {
        repository.deleteStockIn(entry.id)
            .onSuccess {
                showToast("Catatan dihapus", "info", "Urungkan") {
                    viewModelScope.launch { repository.saveStockInOnly(entry, true) }
                }
            }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun saveSavedView(name: String, query: String, cat: String, sort: String) = viewModelScope.launch {
        if (name.isBlank()) return@launch
        repository.saveSavedView(SavedView(id = uid("vw"), name = name.trim(), query = query, cat = cat, sort = sort))
            .onSuccess { showToast("Filter '$name' disimpan!") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    fun deleteSavedView(id: String) = viewModelScope.launch {
        repository.deleteSavedView(id)
    }

    fun commitExcelImport(rows: List<ExcelImportRow>, mode: String, onDone: (Triple<Int, Int, Int>) -> Unit) = viewModelScope.launch {
        repository.commitExcelImport(rows, mode, _products.value, _categories.value)
            .onSuccess { counts ->
                showToast("Import selesai: ${counts.first} baru, ${counts.second} update, ${counts.third} dilewati")
                onDone(counts)
            }
            .onFailure { showToast("Gagal import Excel: ${it.message}", "error") }
    }

    // ---- Backup & Reset ----
    fun buildBackupJson(): String = repository.buildBackupJson(
        _store.value, _settings.value, _categories.value, _staff.value, _products.value,
        _transactions.value, _receivables.value, _settlements.value, _customers.value,
        _suppliers.value, _stockIn.value, _reports.value, _savedViews.value
    )

    fun importBackupJson(json: String) = viewModelScope.launch {
        repository.importBackupJson(json)
            .onSuccess { showToast("Backup berhasil dipulihkan!") }
            .onFailure { showToast("Gagal pulihkan backup: ${it.message}", "error") }
    }

    fun resetAllData() = viewModelScope.launch {
        repository.resetAllData()
            .onSuccess {
                clearCart()
                showToast("Data direset ke default Citra Abadi!")
            }
            .onFailure { showToast("Gagal reset: ${it.message}", "error") }
    }

    // ---- Report Engine ----
    fun computeReport(fromMs: Long, toMs: Long, label: String, key: String): MonthlyReport {
        val txInRange = _transactions.value.filter {
            val ms = parseIsoMillis(it.datetimeIso)
            ms in fromMs..toMs
        }
        val setlInRange = _settlements.value.filter {
            val ms = parseIsoMillis(it.datetimeIso)
            ms in fromMs..toMs
        }
        val masukInRange = _stockIn.value.filter {
            val ms = parseIsoMillis(it.datetimeIso)
            ms in fromMs..toMs
        }
        val recvAll = _receivables.value
        val newCredit = recvAll.filter { parseIsoMillis(it.datetimeIso) in fromMs..toMs }.sumOf { it.amount }
        val paidCredit = recvAll.filter { it.paid && parseIsoMillis(it.paidDateIso) in fromMs..toMs }.sumOf { it.amount }
        val outstanding = recvAll.filter { !it.paid }.sumOf { it.amount }

        var omzet = 0L
        var hpp = 0L
        var disc = 0L
        var tax = 0L
        var itemsCount = 0L
        val byMethod = mutableMapOf("cash" to 0L, "qris" to 0L, "credit" to 0L)
        val byCashier = mutableMapOf<String, Long>()
        val prodAgg = mutableMapOf<String, Triple<String, Long, Long>>() // name -> (name, qty, rev)
        val catAgg = mutableMapOf<String, Long>()
        val dayAgg = mutableMapOf<String, Triple<Long, Long, Long>>() // date -> (omzet, trx, hpp)
        val custAgg = mutableMapOf<String, Pair<Long, Long>>() // cust -> (rev, trx)

        val prodById = _products.value.associateBy { it.id }

        txInRange.forEach { t ->
            omzet += t.total
            disc += t.discount
            tax += t.tax
            byMethod[t.method] = (byMethod[t.method] ?: 0L) + t.total
            byCashier[t.cashier] = (byCashier[t.cashier] ?: 0L) + t.total
            val dk = dstr(parseIsoMillis(t.datetimeIso))
            var txHpp = 0L
            t.parsedItems().forEach { li ->
                itemsCount += li.qty
                val lineRev = li.price * li.qty
                val lineHpp = li.buyPrice * li.qty
                txHpp += lineHpp
                val curP = prodAgg[li.name]
                prodAgg[li.name] = Triple(li.name, (curP?.second ?: 0L) + li.qty, (curP?.third ?: 0L) + lineRev)
                val catName = prodById[li.id]?.cat ?: "Lainnya"
                catAgg[catName] = (catAgg[catName] ?: 0L) + lineRev
            }
            hpp += txHpp
            val curD = dayAgg[dk]
            dayAgg[dk] = Triple((curD?.first ?: 0L) + t.total, (curD?.second ?: 0L) + 1L, (curD?.third ?: 0L) + txHpp)
            if (t.customerName.isNotBlank()) {
                val curC = custAgg[t.customerName]
                custAgg[t.customerName] = ((curC?.first ?: 0L) + t.total) to ((curC?.second ?: 0L) + 1L)
            }
        }

        val gross = omzet - hpp
        val opex = setlInRange.sumOf { it.opex }
        val deposit = setlInRange.sumOf { it.deposit }
        val selisih = setlInRange.sumOf { it.difference }
        val net = gross - opex
        val avg = if (txInRange.isNotEmpty()) omzet / txInRange.size else 0L
        val stockValue = _products.value.sumOf { it.buyPrice * it.stock }
        val stockRetail = _products.value.sumOf { it.sellPrice * it.stock }
        val kulakan = masukInRange.sumOf { it.buyPrice * it.qty }

        val topList = prodAgg.values.sortedByDescending { it.third }.take(15).map {
            mapOf<String, Any>("name" to it.first, "qty" to it.second, "rev" to it.third)
        }
        val catsList = catAgg.entries.sortedByDescending { it.value }.map {
            mapOf<String, Any>("name" to it.key, "rev" to it.value)
        }
        val daysList = dayAgg.entries.sortedBy { it.key }.map {
            mapOf<String, Any>("date" to it.key, "omzet" to it.value.first, "trx" to it.value.second, "hpp" to it.value.third)
        }
        val custsList = custAgg.entries.sortedByDescending { it.value.first }.take(10).map {
            mapOf<String, Any>("name" to it.key, "rev" to it.value.first, "trx" to it.value.second)
        }

        return MonthlyReport(
            id = key.replace(Regex("[^a-zA-Z0-9_-]"), "_"),
            key = key,
            label = label,
            fromIso = isoFromMillis(fromMs),
            toIso = isoFromMillis(toMs),
            generatedAtMillis = System.currentTimeMillis(),
            omzet = omzet,
            hpp = hpp,
            gross = gross,
            opex = opex,
            net = net,
            trx = txInRange.size.toLong(),
            items = itemsCount,
            avg = avg,
            deposit = deposit,
            selisih = selisih,
            newCredit = newCredit,
            paidCredit = paidCredit,
            outstanding = outstanding,
            stockValue = stockValue,
            stockRetail = stockRetail,
            kulakan = kulakan,
            masukCount = masukInRange.size.toLong(),
            disc = disc,
            tax = tax,
            byMethod = byMethod,
            byCashier = byCashier,
            top = topList,
            cats = catsList,
            days = daysList,
            custs = custsList
        )
    }

    fun prevRange(fromMs: Long, toMs: Long): Pair<Long, Long> {
        val dur = abs(toMs - fromMs).coerceAtLeast(86_400_000L)
        return (fromMs - dur - 1L) to (fromMs - 1L)
    }

    fun saveReportArchive(r: MonthlyReport) = viewModelScope.launch {
        repository.saveReport(r, true)
            .onSuccess { showToast("Arsip laporan '${r.label}' disimpan!") }
            .onFailure { showToast("Gagal simpan arsip: ${it.message}", "error") }
    }

    fun deleteReportArchive(id: String) = viewModelScope.launch {
        repository.deleteReport(id)
            .onSuccess { showToast("Arsip laporan dihapus", "info") }
            .onFailure { showToast("Gagal: ${it.message}", "error") }
    }

    private fun maybeAutoReport() {
        val st = _settings.value
        if (!st.autoMonthlyReport) return
        val cal = Calendar.getInstance().apply {
            add(Calendar.MONTH, -1)
        }
        val prevYm = mstr(cal.timeInMillis)
        if (st.lastAutoReportMonth == prevYm) return
        val start = Calendar.getInstance().apply {
            timeInMillis = cal.timeInMillis
            set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1); add(Calendar.DAY_OF_YEAR, -1)
            set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        val rep = computeReport(start, end, monthName(prevYm), prevYm)
        if (rep.trx > 0L) {
            viewModelScope.launch {
                repository.saveReport(rep, true)
                repository.saveAppSettings(st.copy(lastAutoReportMonth = prevYm))
                addSyncLog("Laporan bulanan otomatis diarsipkan: ${rep.label} (${fmtDMillis(start)} - ${fmtDMillis(end)})")
            }
        }
    }
}
