package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PosPage(
    val route: String,
    val title: String,
    val navLabel: String,
    val emoji: String,
    val adminOnly: Boolean
) {
    KASIR("kasir", "Kasir", "Kasir", "🛒", false),
    PRODUK("produk", "Data Produk", "Data Produk", "📦", true),
    TRANSAKSI("transaksi", "Catatan Keuangan", "Catatan Keuangan", "📊", true),
    LAPORAN("laporan", "Laporan Bulanan", "Laporan Bulanan", "📈", true),
    SETORAN("setoran", "Setoran Kas", "Setoran Kas", "💰", false),
    PIUTANG("piutang", "Piutang", "Piutang", "📋", true),
    MASUK("masuk", "Barang Masuk", "Barang Masuk", "📥", true),
    PELANGGAN("pelanggan", "Pelanggan", "Pelanggan", "👤", true),
    SUPLAYER("suplayer", "Suplayer", "Suplayer", "🏭", true),
    KRITIS("kritis", "Stok Kritis", "Stok Kritis", "⚠️", true),
    PENGATURAN("pengaturan", "Pengaturan", "Pengaturan", "⚙️", true),
    SETUP("setup", "Instal & Server", "Instal & Server", "🚀", true)
}

enum class PeriodFilter(val label: String) {
    TODAY("Hari Ini"),
    WEEK("Minggu Ini"),
    MONTH("Bulan Ini"),
    LAST_MONTH("Bulan Lalu"),
    ALL("Semua"),
    CUSTOM("Custom")
}

enum class SidebarMode { FULL, MINI, HIDDEN }

data class ViewConfig(
    val sb: SidebarMode = SidebarMode.FULL,
    val cardW: Int = 150,
    val cartW: Int = 392,
    val imgRatio: Int = 100,
    val focus: Boolean = false,
    val showWs: Boolean = true,
    val showStock: Boolean = true,
    val sound: Boolean = true,
    val showAdj: Boolean = true,
    val listTall: Boolean = false,
    val prodView: String = "auto" // auto, cards, table
)

@Keep
@IgnoreExtraProperties
data class StoreProfile(
    @DocumentId val id: String = "main",
    val name: String = "CITRA ABADI",
    val address: String = "Jl. Racing No. 17, Jakarta",
    val phone: String = "0812-3456-7890",
    val footer: String = "Terima kasih — gaspol terus! 🏁",
    val logo: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "main",
    val taxRate: Double = 0.0,
    val discountEnabled: Boolean = true,
    val creditEnabled: Boolean = true,
    val wholesaleEnabled: Boolean = true,
    val autoPrint: Boolean = true,
    val printFormat: String = "r58",
    val criticalThreshold: Long = 5L,
    val beep: Boolean = true,
    val autoMonthlyReport: Boolean = true,
    val lastAutoReportMonth: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffUser(
    @DocumentId val id: String = "",
    val username: String = "",
    val name: String = "",
    val pinHash: String = "",
    val role: String = "kasir",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val sku: String = "",
    val name: String = "",
    val cat: String = "",
    val image: String = "",
    val buyPrice: Long = 0L,
    val prevBuyPrice: Long = 0L,
    val buyChangedAt: Long = 0L,
    val sellPrice: Long = 0L,
    val wholesalePrice: Long = 0L,
    val wholesaleMin: Long = 0L,
    val stock: Long = 0L,
    val rack: String = "",
    val supplier: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CartItem(
    val productId: String,
    val name: String,
    val cat: String,
    val image: String,
    val qty: Int,
    val basePrice: Long,
    val price: Long,
    val buyPrice: Long,
    val priceMode: String = "auto", // auto, ecer, grosir, custom
    val customPrice: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class PosTransaction(
    @DocumentId val id: String = "",
    val txCode: String = "",
    val datetimeIso: String = "",
    val cashier: String = "",
    val items: List<Map<String, Any>> = emptyList(),
    val subtotal: Long = 0L,
    val discount: Long = 0L,
    val tax: Long = 0L,
    val taxRate: Double = 0.0,
    val total: Long = 0L,
    val pay: Long = 0L,
    val change: Long = 0L,
    val method: String = "cash", // cash, qris, credit
    val customerName: String = "",
    val customerId: String = "",
    val printFormat: String = "r58",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class TxLineItem(
    val id: String,
    val name: String,
    val price: Long,
    val basePrice: Long,
    val buyPrice: Long,
    val qty: Int
)

fun PosTransaction.parsedItems(): List<TxLineItem> = items.map { map ->
    TxLineItem(
        id = (map["id"] as? String).orEmpty(),
        name = (map["name"] as? String).orEmpty(),
        price = (map["price"] as? Number)?.toLong() ?: 0L,
        basePrice = (map["basePrice"] as? Number)?.toLong() ?: ((map["price"] as? Number)?.toLong() ?: 0L),
        buyPrice = (map["buyPrice"] as? Number)?.toLong() ?: 0L,
        qty = (map["qty"] as? Number)?.toInt() ?: 1
    )
}

@Keep
@IgnoreExtraProperties
data class Receivable(
    @DocumentId val id: String = "",
    val customerName: String = "",
    val amount: Long = 0L,
    val txId: String = "",
    val datetimeIso: String = "",
    val paid: Boolean = false,
    val paidDateIso: String? = null,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Settlement(
    @DocumentId val id: String = "",
    val date: String = "",
    val datetimeIso: String = "",
    val cashier: String = "",
    val expectedCash: Long = 0L,
    val countedCash: Long = 0L,
    val deposit: Long = 0L,
    val opex: Long = 0L,
    val difference: Long = 0L,
    val remaining: Long = 0L,
    val revenue: Long = 0L,
    val modal: Long = 0L,
    val netProfit: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val name: String = "",
    val nip: String = "",
    val phone: String = "",
    val rek: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Supplier(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StockIn(
    @DocumentId val id: String = "",
    val datetimeIso: String = "",
    val productId: String = "",
    val sku: String = "",
    val name: String = "",
    val supplier: String = "",
    val buyPrice: Long = 0L,
    val prevBuyPrice: Long = 0L,
    val qty: Long = 0L,
    val status: String = "baru", // baru, naik, turun, tetap
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MonthlyReport(
    @DocumentId val id: String = "",
    val key: String = "",
    val label: String = "",
    val fromIso: String = "",
    val toIso: String = "",
    val generatedAtMillis: Long = 0L,
    val omzet: Long = 0L,
    val hpp: Long = 0L,
    val gross: Long = 0L,
    val opex: Long = 0L,
    val net: Long = 0L,
    val trx: Long = 0L,
    val items: Long = 0L,
    val avg: Long = 0L,
    val deposit: Long = 0L,
    val selisih: Long = 0L,
    val newCredit: Long = 0L,
    val paidCredit: Long = 0L,
    val outstanding: Long = 0L,
    val stockValue: Long = 0L,
    val stockRetail: Long = 0L,
    val kulakan: Long = 0L,
    val masukCount: Long = 0L,
    val disc: Long = 0L,
    val tax: Long = 0L,
    val byMethod: Map<String, Long> = emptyMap(),
    val byCashier: Map<String, Long> = emptyMap(),
    val top: List<Map<String, Any>> = emptyList(),
    val cats: List<Map<String, Any>> = emptyList(),
    val days: List<Map<String, Any>> = emptyList(),
    val custs: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedView(
    @DocumentId val id: String = "",
    val name: String = "",
    val query: String = "",
    val cat: String = "",
    val sort: String = "name",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ExcelImportRow(
    val rowNum: Int,
    val sku: String,
    val name: String,
    val cat: String,
    val rack: String,
    val supplier: String,
    val buyPrice: Long,
    val sellPrice: Long,
    val wholesalePrice: Long,
    val wholesaleMin: Long,
    val stock: Long,
    val errors: List<String>,
    val status: String // BARU, ADA, ERROR
)

data class ScanLogEntry(
    val timeIso: String,
    val code: String,
    val name: String,
    val mode: String,
    val found: Boolean
)

data class ToastMessage(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val type: String = "success", // success, info, warning, error
    val undoLabel: String? = null,
    val onUndo: (() -> Unit)? = null
)

enum class SyncStatus {
    ONLINE_SYNCED,
    SYNCING,
    OFFLINE_LOCAL,
    PENDING_SYNC,
    ERROR
}
