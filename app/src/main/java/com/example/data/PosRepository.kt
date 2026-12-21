package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.util.nowIso
import com.example.util.uid
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class PosRepository(
    private val firestore: FirebaseFirestore,
    private val userId: String
) {
    companion object {
        private const val TAG = "PosRepository"
        @Volatile private var configured = false

        fun createFirestore(context: Context): FirebaseFirestore {
            val dbId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            if (!configured) {
                synchronized(this) {
                    if (!configured) {
                        try {
                            val settings = FirebaseFirestoreSettings.Builder()
                                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                                .build()
                            db.firestoreSettings = settings
                        } catch (e: Exception) {
                            Log.w(TAG, "Firestore settings already initialized: ${e.message}")
                        }
                        configured = true
                    }
                }
            }
            return db
        }
    }

    private fun userRoot() = firestore.collection("users").document(userId)
    private fun col(name: String) = userRoot().collection(name)

    private val _hasPendingWrites = MutableStateFlow(false)
    val hasPendingWrites: StateFlow<Boolean> = _hasPendingWrites.asStateFlow()

    private val _isFromCache = MutableStateFlow(false)
    val isFromCache: StateFlow<Boolean> = _isFromCache.asStateFlow()

    private val _lastSyncMillis = MutableStateFlow(0L)
    val lastSyncMillis: StateFlow<Long> = _lastSyncMillis.asStateFlow()

    private fun trackMetadata(hasPending: Boolean, fromCache: Boolean) {
        _hasPendingWrites.value = hasPending
        _isFromCache.value = fromCache
        if (!fromCache && !hasPending) {
            _lastSyncMillis.value = System.currentTimeMillis()
        }
    }

    private inline fun <reified T> DocumentSnapshot.toEstimatedObject(): T? {
        return try {
            toObject(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: Exception) {
            Log.e(TAG, "Failed mapping ${T::class.java.simpleName} id=$id", e)
            null
        }
    }

    // ---- Observers ----

    fun observeStoreProfile(): Flow<StoreProfile> =
        col("storeProfile").document("main")
            .snapshots(MetadataChanges.INCLUDE)
            .map { snap ->
                trackMetadata(snap.metadata.hasPendingWrites(), snap.metadata.isFromCache)
                snap.toEstimatedObject<StoreProfile>() ?: SeedData.defaultStore
            }

    fun observeAppSettings(): Flow<AppSettings> =
        col("appSettings").document("main")
            .snapshots(MetadataChanges.INCLUDE)
            .map { snap ->
                snap.toEstimatedObject<AppSettings>() ?: SeedData.defaultSettings
            }

    fun observeCategories(): Flow<List<Category>> =
        col("categories").snapshots(MetadataChanges.INCLUDE).map { qs ->
            qs.documents.mapNotNull { it.toEstimatedObject<Category>() }
                .sortedBy { it.name.lowercase() }
        }

    fun observeStaff(): Flow<List<StaffUser>> =
        col("staff").snapshots(MetadataChanges.INCLUDE).map { qs ->
            qs.documents.mapNotNull { it.toEstimatedObject<StaffUser>() }
                .sortedBy { it.username.lowercase() }
        }

    fun observeProducts(): Flow<List<Product>> =
        col("products").snapshots(MetadataChanges.INCLUDE).map { qs ->
            trackMetadata(qs.metadata.hasPendingWrites(), qs.metadata.isFromCache)
            qs.documents.mapNotNull { it.toEstimatedObject<Product>() }
                .sortedBy { it.name.lowercase() }
        }

    fun observeTransactions(): Flow<List<PosTransaction>> =
        col("transactions").orderBy("datetimeIso", Query.Direction.DESCENDING)
            .snapshots(MetadataChanges.INCLUDE).map { qs ->
                trackMetadata(qs.metadata.hasPendingWrites(), qs.metadata.isFromCache)
                qs.documents.mapNotNull { it.toEstimatedObject<PosTransaction>() }
            }

    fun observeReceivables(): Flow<List<Receivable>> =
        col("receivables").orderBy("datetimeIso", Query.Direction.DESCENDING)
            .snapshots(MetadataChanges.INCLUDE).map { qs ->
                qs.documents.mapNotNull { it.toEstimatedObject<Receivable>() }
            }

    fun observeSettlements(): Flow<List<Settlement>> =
        col("settlements").orderBy("datetimeIso", Query.Direction.DESCENDING)
            .snapshots(MetadataChanges.INCLUDE).map { qs ->
                qs.documents.mapNotNull { it.toEstimatedObject<Settlement>() }
            }

    fun observeCustomers(): Flow<List<Customer>> =
        col("customers").snapshots(MetadataChanges.INCLUDE).map { qs ->
            qs.documents.mapNotNull { it.toEstimatedObject<Customer>() }
                .sortedBy { it.name.lowercase() }
        }

    fun observeSuppliers(): Flow<List<Supplier>> =
        col("suppliers").snapshots(MetadataChanges.INCLUDE).map { qs ->
            qs.documents.mapNotNull { it.toEstimatedObject<Supplier>() }
                .sortedBy { it.name.lowercase() }
        }

    fun observeStockIn(): Flow<List<StockIn>> =
        col("stockIn").orderBy("datetimeIso", Query.Direction.DESCENDING)
            .snapshots(MetadataChanges.INCLUDE).map { qs ->
                qs.documents.mapNotNull { it.toEstimatedObject<StockIn>() }
            }

    fun observeReports(): Flow<List<MonthlyReport>> =
        col("reports").snapshots(MetadataChanges.INCLUDE).map { qs ->
            qs.documents.mapNotNull { it.toEstimatedObject<MonthlyReport>() }
                .sortedByDescending { it.generatedAtMillis }
        }

    fun observeSavedViews(): Flow<List<SavedView>> =
        col("savedViews").snapshots(MetadataChanges.INCLUDE).map { qs ->
            qs.documents.mapNotNull { it.toEstimatedObject<SavedView>() }
                .sortedBy { it.name.lowercase() }
        }

    // ---- Seeding ----

    suspend fun ensureSeeded(): Result<Unit> {
        return try {
            val storeDoc = col("storeProfile").document("main")
            val exists = try {
                storeDoc.get(Source.DEFAULT).await().exists()
            } catch (_: Exception) {
                storeDoc.get(Source.CACHE).await().exists()
            }
            if (exists) return Result.success(Unit)

            val batch = firestore.batch()
            batch.set(storeDoc, storeProfileCreateMap(SeedData.defaultStore))
            batch.set(col("appSettings").document("main"), appSettingsCreateMap(SeedData.defaultSettings))
            SeedData.defaultCategories.forEach { batch.set(col("categories").document(it.id), categoryCreateMap(it)) }
            SeedData.defaultStaff.forEach { batch.set(col("staff").document(it.id), staffCreateMap(it)) }
            SeedData.defaultProducts.forEach { batch.set(col("products").document(it.id), productCreateMap(it)) }
            SeedData.defaultCustomers.forEach { batch.set(col("customers").document(it.id), customerCreateMap(it)) }
            SeedData.defaultSuppliers.forEach { batch.set(col("suppliers").document(it.id), supplierCreateMap(it)) }
            val now = System.currentTimeMillis()
            SeedData.defaultReceivables(now).forEach { batch.set(col("receivables").document(it.id), receivableCreateMap(it)) }
            SeedData.defaultSettlements(now).forEach { batch.set(col("settlements").document(it.id), settlementCreateMap(it)) }
            SeedData.defaultStockIn(now).forEach { batch.set(col("stockIn").document(it.id), stockInCreateMap(it)) }
            SeedData.defaultTransactions(now).forEach { batch.set(col("transactions").document(it.id), transactionCreateMap(it)) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.WRITE, "users/$userId/seed")))
        }
    }

    suspend fun forceSyncNow(): Result<Unit> {
        return try {
            col("products").get(Source.SERVER).await()
            _lastSyncMillis.value = System.currentTimeMillis()
            _isFromCache.value = false
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- Helpers for Rule-Compliant Maps (NO "id", exact keys, ServerTimestamp) ----

    private fun storeProfileCreateMap(s: StoreProfile) = hashMapOf<String, Any>(
        "name" to s.name.take(120).ifBlank { "CITRA ABADI" },
        "address" to s.address.take(300),
        "phone" to s.phone.take(40),
        "footer" to s.footer.take(240),
        "logo" to s.logo.take(400_000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun storeProfileUpdateMap(s: StoreProfile) = hashMapOf<String, Any>(
        "name" to s.name.take(120).ifBlank { "CITRA ABADI" },
        "address" to s.address.take(300),
        "phone" to s.phone.take(40),
        "footer" to s.footer.take(240),
        "logo" to s.logo.take(400_000),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun appSettingsCreateMap(s: AppSettings) = hashMapOf<String, Any>(
        "taxRate" to s.taxRate.coerceIn(0.0, 100.0),
        "discountEnabled" to s.discountEnabled,
        "creditEnabled" to s.creditEnabled,
        "wholesaleEnabled" to s.wholesaleEnabled,
        "autoPrint" to s.autoPrint,
        "printFormat" to s.printFormat.takeIf { it in listOf("r58", "r80", "rA5", "rA4", "rF4") }.orEmpty().ifBlank { "r58" },
        "criticalThreshold" to s.criticalThreshold.coerceIn(0L, 100_000L),
        "beep" to s.beep,
        "autoMonthlyReport" to s.autoMonthlyReport,
        "lastAutoReportMonth" to s.lastAutoReportMonth.take(20),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun appSettingsUpdateMap(s: AppSettings) = hashMapOf<String, Any>(
        "taxRate" to s.taxRate.coerceIn(0.0, 100.0),
        "discountEnabled" to s.discountEnabled,
        "creditEnabled" to s.creditEnabled,
        "wholesaleEnabled" to s.wholesaleEnabled,
        "autoPrint" to s.autoPrint,
        "printFormat" to s.printFormat.takeIf { it in listOf("r58", "r80", "rA5", "rA4", "rF4") }.orEmpty().ifBlank { "r58" },
        "criticalThreshold" to s.criticalThreshold.coerceIn(0L, 100_000L),
        "beep" to s.beep,
        "autoMonthlyReport" to s.autoMonthlyReport,
        "lastAutoReportMonth" to s.lastAutoReportMonth.take(20),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun categoryCreateMap(c: Category) = hashMapOf<String, Any>(
        "name" to c.name.trim().take(80).ifBlank { "Umum" },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun staffCreateMap(s: StaffUser) = hashMapOf<String, Any>(
        "username" to s.username.trim().lowercase().take(60),
        "name" to s.name.trim().take(100),
        "pinHash" to s.pinHash,
        "role" to if (s.role == "admin") "admin" else "kasir",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun productCreateMap(p: Product) = hashMapOf<String, Any>(
        "sku" to p.sku.trim().take(80).ifBlank { uid("SKU") },
        "name" to p.name.trim().take(160).ifBlank { "Produk" },
        "cat" to p.cat.trim().take(80).ifBlank { "Umum" },
        "image" to p.image.take(400_000),
        "buyPrice" to p.buyPrice.coerceIn(0L, 999_999_999_999L),
        "prevBuyPrice" to p.prevBuyPrice.coerceIn(0L, 999_999_999_999L),
        "buyChangedAt" to p.buyChangedAt.coerceAtLeast(0L),
        "sellPrice" to p.sellPrice.coerceIn(1L, 999_999_999_999L),
        "wholesalePrice" to p.wholesalePrice.coerceIn(0L, 999_999_999_999L),
        "wholesaleMin" to p.wholesaleMin.coerceIn(0L, 1_000_000L),
        "stock" to p.stock.coerceIn(0L, 100_000_000L),
        "rack" to p.rack.trim().take(60),
        "supplier" to p.supplier.trim().take(120),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun productUpdateMap(p: Product) = hashMapOf<String, Any>(
        "sku" to p.sku.trim().take(80).ifBlank { uid("SKU") },
        "name" to p.name.trim().take(160).ifBlank { "Produk" },
        "cat" to p.cat.trim().take(80).ifBlank { "Umum" },
        "image" to p.image.take(400_000),
        "buyPrice" to p.buyPrice.coerceIn(0L, 999_999_999_999L),
        "prevBuyPrice" to p.prevBuyPrice.coerceIn(0L, 999_999_999_999L),
        "buyChangedAt" to p.buyChangedAt.coerceAtLeast(0L),
        "sellPrice" to p.sellPrice.coerceIn(1L, 999_999_999_999L),
        "wholesalePrice" to p.wholesalePrice.coerceIn(0L, 999_999_999_999L),
        "wholesaleMin" to p.wholesaleMin.coerceIn(0L, 1_000_000L),
        "stock" to p.stock.coerceIn(0L, 100_000_000L),
        "rack" to p.rack.trim().take(60),
        "supplier" to p.supplier.trim().take(120),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun transactionCreateMap(t: PosTransaction) = hashMapOf<String, Any>(
        "txCode" to t.txCode.take(80).ifBlank { uid("TX") },
        "datetimeIso" to t.datetimeIso.take(40).ifBlank { nowIso() },
        "cashier" to t.cashier.take(100).ifBlank { "Kasir" },
        "items" to t.items.take(200),
        "subtotal" to t.subtotal.coerceIn(0L, 999_999_999_999L),
        "discount" to t.discount.coerceIn(0L, 999_999_999_999L),
        "tax" to t.tax.coerceIn(0L, 999_999_999_999L),
        "taxRate" to t.taxRate.coerceIn(0.0, 100.0),
        "total" to t.total.coerceIn(0L, 999_999_999_999L),
        "pay" to t.pay.coerceIn(0L, 999_999_999_999L),
        "change" to t.change.coerceIn(0L, 999_999_999_999L),
        "method" to t.method.takeIf { it in listOf("cash", "qris", "credit") }.orEmpty().ifBlank { "cash" },
        "customerName" to t.customerName.take(120),
        "customerId" to t.customerId.take(128),
        "printFormat" to t.printFormat.takeIf { it in listOf("r58", "r80", "rA5", "rA4", "rF4") }.orEmpty().ifBlank { "r58" },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun receivableCreateMap(r: Receivable): Map<String, Any> {
        val map = hashMapOf<String, Any>(
            "customerName" to r.customerName.trim().take(120).ifBlank { "Pelanggan" },
            "amount" to r.amount.coerceIn(0L, 999_999_999_999L),
            "txId" to r.txId.take(128),
            "datetimeIso" to r.datetimeIso.take(40).ifBlank { nowIso() },
            "paid" to r.paid,
            "note" to r.note.take(300),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!r.paidDateIso.isNullOrBlank()) {
            map["paidDateIso"] = r.paidDateIso.take(40)
        }
        return map
    }

    private fun settlementCreateMap(s: Settlement) = hashMapOf<String, Any>(
        "date" to s.date.take(20).ifBlank { nowIso().take(10) },
        "datetimeIso" to s.datetimeIso.take(40).ifBlank { nowIso() },
        "cashier" to s.cashier.take(100).ifBlank { "Kasir" },
        "expectedCash" to s.expectedCash,
        "countedCash" to s.countedCash.coerceAtLeast(0L),
        "deposit" to s.deposit.coerceAtLeast(0L),
        "opex" to s.opex.coerceAtLeast(0L),
        "difference" to s.difference,
        "remaining" to s.remaining,
        "revenue" to s.revenue.coerceAtLeast(0L),
        "modal" to s.modal.coerceAtLeast(0L),
        "netProfit" to s.netProfit,
        "note" to s.note.take(300),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun customerCreateMap(c: Customer) = hashMapOf<String, Any>(
        "name" to c.name.trim().take(120).ifBlank { "Pelanggan" },
        "nip" to c.nip.trim().take(60),
        "phone" to c.phone.trim().take(40),
        "rek" to c.rek.trim().take(120),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun supplierCreateMap(s: Supplier) = hashMapOf<String, Any>(
        "name" to s.name.trim().take(120).ifBlank { "Suplayer" },
        "phone" to s.phone.trim().take(40),
        "address" to s.address.trim().take(300),
        "note" to s.note.trim().take(300),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun stockInCreateMap(m: StockIn) = hashMapOf<String, Any>(
        "datetimeIso" to m.datetimeIso.take(40).ifBlank { nowIso() },
        "productId" to m.productId.take(128),
        "sku" to m.sku.take(80).ifBlank { "-" },
        "name" to m.name.take(160).ifBlank { "Produk" },
        "supplier" to m.supplier.take(120),
        "buyPrice" to m.buyPrice.coerceIn(0L, 999_999_999_999L),
        "prevBuyPrice" to m.prevBuyPrice.coerceIn(0L, 999_999_999_999L),
        "qty" to m.qty.coerceIn(0L, 100_000_000L),
        "status" to m.status.takeIf { it in listOf("baru", "naik", "turun", "tetap") }.orEmpty().ifBlank { "baru" },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun reportCreateMap(r: MonthlyReport) = hashMapOf<String, Any>(
        "key" to r.key.take(60),
        "label" to r.label.take(120),
        "fromIso" to r.fromIso.take(40),
        "toIso" to r.toIso.take(40),
        "generatedAtMillis" to r.generatedAtMillis.coerceAtLeast(0L),
        "omzet" to r.omzet,
        "hpp" to r.hpp,
        "gross" to r.gross,
        "opex" to r.opex,
        "net" to r.net,
        "trx" to r.trx,
        "items" to r.items,
        "avg" to r.avg,
        "deposit" to r.deposit,
        "selisih" to r.selisih,
        "newCredit" to r.newCredit,
        "paidCredit" to r.paidCredit,
        "outstanding" to r.outstanding,
        "stockValue" to r.stockValue,
        "stockRetail" to r.stockRetail,
        "kulakan" to r.kulakan,
        "masukCount" to r.masukCount,
        "disc" to r.disc,
        "tax" to r.tax,
        "byMethod" to r.byMethod,
        "byCashier" to r.byCashier,
        "top" to r.top.take(30),
        "cats" to r.cats.take(100),
        "days" to r.days.take(400),
        "custs" to r.custs.take(30),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun savedViewCreateMap(v: SavedView) = hashMapOf<String, Any>(
        "name" to v.name.trim().take(80),
        "query" to v.query.take(120),
        "cat" to v.cat.take(80),
        "sort" to v.sort.take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    // ---- Mutations ----

    private suspend fun safeWrite(op: OperationType, path: String, block: suspend () -> Unit): Result<Unit> {
        return try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, op, "users/$userId/$path")))
        }
    }

    suspend fun saveStoreProfile(s: StoreProfile): Result<Unit> = safeWrite(OperationType.UPDATE, "storeProfile/main") {
        val doc = col("storeProfile").document("main")
        val snap = runCatching { doc.get(Source.CACHE).await() }.getOrNull()
        if (snap != null && snap.exists()) {
            doc.update(storeProfileUpdateMap(s)).await()
        } else {
            doc.set(storeProfileCreateMap(s)).await()
        }
    }

    suspend fun saveAppSettings(s: AppSettings): Result<Unit> = safeWrite(OperationType.UPDATE, "appSettings/main") {
        val doc = col("appSettings").document("main")
        val snap = runCatching { doc.get(Source.CACHE).await() }.getOrNull()
        if (snap != null && snap.exists()) {
            doc.update(appSettingsUpdateMap(s)).await()
        } else {
            doc.set(appSettingsCreateMap(s)).await()
        }
    }

    suspend fun saveCategory(cat: Category, isNew: Boolean): Result<Unit> {
        val docId = cat.id.ifBlank { uid("cat") }
        return safeWrite(if (isNew) OperationType.CREATE else OperationType.UPDATE, "categories/$docId") {
            val doc = col("categories").document(docId)
            if (isNew) {
                doc.set(categoryCreateMap(cat)).await()
            } else {
                doc.update(mapOf("name" to cat.name.trim().take(80), "updatedAt" to FieldValue.serverTimestamp())).await()
            }
        }
    }

    suspend fun deleteCategory(catId: String): Result<Unit> = safeWrite(OperationType.DELETE, "categories/$catId") {
        col("categories").document(catId).delete().await()
    }

    suspend fun renameCategoryAndProducts(cat: Category, newName: String, products: List<Product>): Result<Unit> {
        val trimmed = newName.trim().take(80)
        return safeWrite(OperationType.UPDATE, "categories/${cat.id}") {
            val batch = firestore.batch()
            batch.update(col("categories").document(cat.id), mapOf("name" to trimmed, "updatedAt" to FieldValue.serverTimestamp()))
            products.filter { it.cat == cat.name }.forEach { p ->
                batch.update(col("products").document(p.id), mapOf("cat" to trimmed, "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
        }
    }

    suspend fun saveStaff(user: StaffUser, isNew: Boolean): Result<Unit> {
        val docId = user.id.ifBlank { uid("staff") }
        return safeWrite(if (isNew) OperationType.CREATE else OperationType.UPDATE, "staff/$docId") {
            val doc = col("staff").document(docId)
            if (isNew) {
                doc.set(staffCreateMap(user)).await()
            } else {
                doc.update(
                    mapOf(
                        "username" to user.username.trim().lowercase().take(60),
                        "name" to user.name.trim().take(100),
                        "pinHash" to user.pinHash,
                        "role" to if (user.role == "admin") "admin" else "kasir",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun deleteStaff(staffId: String): Result<Unit> = safeWrite(OperationType.DELETE, "staff/$staffId") {
        col("staff").document(staffId).delete().await()
    }

    suspend fun saveProduct(p: Product, isNew: Boolean, ensureCategory: Boolean = true, existingCats: List<Category> = emptyList()): Result<Unit> {
        val docId = p.id.ifBlank { uid("p") }
        return safeWrite(if (isNew) OperationType.CREATE else OperationType.UPDATE, "products/$docId") {
            val batch = firestore.batch()
            val doc = col("products").document(docId)
            if (isNew) {
                batch.set(doc, productCreateMap(p))
            } else {
                batch.update(doc, productUpdateMap(p))
            }
            val catName = p.cat.trim().take(80)
            if (ensureCategory && catName.isNotBlank() && existingCats.none { it.name.equals(catName, true) }) {
                batch.set(col("categories").document(uid("cat")), categoryCreateMap(Category(name = catName)))
            }
            batch.commit().await()
        }
    }

    suspend fun deleteProducts(ids: List<String>): Result<Unit> = safeWrite(OperationType.DELETE, "products/batch") {
        ids.chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { id -> batch.delete(col("products").document(id)) }
            batch.commit().await()
        }
    }

    suspend fun bulkRestoreProducts(products: List<Product>): Result<Unit> = safeWrite(OperationType.CREATE, "products/restore") {
        products.chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { p ->
                val id = p.id.ifBlank { uid("p") }
                batch.set(col("products").document(id), productCreateMap(p))
            }
            batch.commit().await()
        }
    }

    suspend fun bulkMoveCategory(ids: List<String>, newCat: String): Result<Unit> = safeWrite(OperationType.UPDATE, "products/bulkCat") {
        val trimmed = newCat.trim().take(80)
        ids.chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { id ->
                batch.update(col("products").document(id), mapOf("cat" to trimmed, "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
        }
    }

    suspend fun bulkAdjustStock(products: List<Product>, delta: Long): Result<Unit> = safeWrite(OperationType.UPDATE, "products/bulkStock") {
        products.chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { p ->
                batch.update(
                    col("products").document(p.id),
                    mapOf("stock" to (p.stock + delta).coerceAtLeast(0L), "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
        }
    }

    suspend fun checkoutTransaction(
        tx: PosTransaction,
        cart: List<CartItem>,
        products: List<Product>,
        newReceivable: Receivable?,
        newCustomer: Customer?
    ): Result<Unit> = safeWrite(OperationType.WRITE, "transactions/${tx.id}") {
        val batch = firestore.batch()
        batch.set(col("transactions").document(tx.id), transactionCreateMap(tx))
        cart.forEach { item ->
            val p = products.find { it.id == item.productId }
            if (p != null) {
                val nextStock = (p.stock - item.qty).coerceAtLeast(0L)
                batch.update(
                    col("products").document(p.id),
                    mapOf("stock" to nextStock, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
        }
        if (newReceivable != null) {
            batch.set(col("receivables").document(newReceivable.id), receivableCreateMap(newReceivable))
        }
        if (newCustomer != null) {
            batch.set(col("customers").document(newCustomer.id), customerCreateMap(newCustomer))
        }
        batch.commit().await()
    }

    suspend fun saveTransaction(tx: PosTransaction): Result<Unit> = safeWrite(OperationType.CREATE, "transactions/${tx.id}") {
        col("transactions").document(tx.id.ifBlank { uid("TX") }).set(transactionCreateMap(tx)).await()
    }

    suspend fun deleteTransaction(id: String): Result<Unit> = safeWrite(OperationType.DELETE, "transactions/$id") {
        col("transactions").document(id).delete().await()
    }

    suspend fun saveReceivable(r: Receivable, isNew: Boolean): Result<Unit> {
        val docId = r.id.ifBlank { uid("R") }
        return safeWrite(if (isNew) OperationType.CREATE else OperationType.UPDATE, "receivables/$docId") {
            val doc = col("receivables").document(docId)
            if (isNew) {
                doc.set(receivableCreateMap(r)).await()
            } else {
                val upd = hashMapOf<String, Any>(
                    "customerName" to r.customerName.trim().take(120),
                    "amount" to r.amount.coerceIn(0L, 999_999_999_999L),
                    "txId" to r.txId.take(128),
                    "datetimeIso" to r.datetimeIso.take(40),
                    "paid" to r.paid,
                    "note" to r.note.take(300),
                    "paidDateIso" to (if (!r.paidDateIso.isNullOrBlank()) r.paidDateIso.take(40) else FieldValue.delete()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                doc.update(upd).await()
            }
        }
    }

    suspend fun deleteReceivable(id: String): Result<Unit> = safeWrite(OperationType.DELETE, "receivables/$id") {
        col("receivables").document(id).delete().await()
    }

    suspend fun saveSettlement(s: Settlement, isNew: Boolean): Result<Unit> {
        val docId = s.id.ifBlank { uid("S") }
        return safeWrite(if (isNew) OperationType.CREATE else OperationType.UPDATE, "settlements/$docId") {
            val doc = col("settlements").document(docId)
            if (isNew) {
                doc.set(settlementCreateMap(s)).await()
            } else {
                val upd = settlementCreateMap(s).toMutableMap()
                upd.remove("createdAt")
                doc.update(upd).await()
            }
        }
    }

    suspend fun deleteSettlement(id: String): Result<Unit> = safeWrite(OperationType.DELETE, "settlements/$id") {
        col("settlements").document(id).delete().await()
    }

    suspend fun saveCustomer(c: Customer, isNew: Boolean): Result<Unit> {
        val docId = c.id.ifBlank { uid("C") }
        return safeWrite(if (isNew) OperationType.CREATE else OperationType.UPDATE, "customers/$docId") {
            val doc = col("customers").document(docId)
            if (isNew) {
                doc.set(customerCreateMap(c)).await()
            } else {
                doc.update(
                    mapOf(
                        "name" to c.name.trim().take(120),
                        "nip" to c.nip.trim().take(60),
                        "phone" to c.phone.trim().take(40),
                        "rek" to c.rek.trim().take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun deleteCustomer(id: String): Result<Unit> = safeWrite(OperationType.DELETE, "customers/$id") {
        col("customers").document(id).delete().await()
    }

    suspend fun saveSupplier(s: Supplier, isNew: Boolean): Result<Unit> {
        val docId = s.id.ifBlank { uid("SUP") }
        return safeWrite(if (isNew) OperationType.CREATE else OperationType.UPDATE, "suppliers/$docId") {
            val doc = col("suppliers").document(docId)
            if (isNew) {
                doc.set(supplierCreateMap(s)).await()
            } else {
                doc.update(
                    mapOf(
                        "name" to s.name.trim().take(120),
                        "phone" to s.phone.trim().take(40),
                        "address" to s.address.trim().take(300),
                        "note" to s.note.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun deleteSupplier(id: String): Result<Unit> = safeWrite(OperationType.DELETE, "suppliers/$id") {
        col("suppliers").document(id).delete().await()
    }

    suspend fun recordStockIn(
        entry: StockIn,
        updatedProduct: Product?,
        newSupplier: Supplier?
    ): Result<Unit> = safeWrite(OperationType.WRITE, "stockIn/${entry.id}") {
        val batch = firestore.batch()
        batch.set(col("stockIn").document(entry.id), stockInCreateMap(entry))
        if (updatedProduct != null) {
            batch.update(col("products").document(updatedProduct.id), productUpdateMap(updatedProduct))
        }
        if (newSupplier != null) {
            batch.set(col("suppliers").document(newSupplier.id), supplierCreateMap(newSupplier))
        }
        batch.commit().await()
    }

    suspend fun saveStockInOnly(entry: StockIn, isNew: Boolean): Result<Unit> {
        val docId = entry.id.ifBlank { uid("M") }
        return safeWrite(if (isNew) OperationType.CREATE else OperationType.UPDATE, "stockIn/$docId") {
            val doc = col("stockIn").document(docId)
            if (isNew) {
                doc.set(stockInCreateMap(entry)).await()
            } else {
                val upd = stockInCreateMap(entry).toMutableMap()
                upd.remove("createdAt")
                doc.update(upd).await()
            }
        }
    }

    suspend fun deleteStockIn(id: String): Result<Unit> = safeWrite(OperationType.DELETE, "stockIn/$id") {
        col("stockIn").document(id).delete().await()
    }

    suspend fun saveReport(r: MonthlyReport, isNew: Boolean): Result<Unit> {
        val docId = r.id.ifBlank { r.key.replace(Regex("[^a-zA-Z0-9_-]"), "_") }
        return safeWrite(if (isNew) OperationType.CREATE else OperationType.UPDATE, "reports/$docId") {
            val doc = col("reports").document(docId)
            val snap = runCatching { doc.get(Source.CACHE).await() }.getOrNull()
            if (snap != null && snap.exists()) {
                val upd = reportCreateMap(r).toMutableMap()
                upd.remove("createdAt")
                doc.update(upd).await()
            } else {
                doc.set(reportCreateMap(r)).await()
            }
        }
    }

    suspend fun deleteReport(id: String): Result<Unit> = safeWrite(OperationType.DELETE, "reports/$id") {
        col("reports").document(id).delete().await()
    }

    suspend fun saveSavedView(v: SavedView): Result<Unit> {
        val docId = v.id.ifBlank { uid("vw") }
        return safeWrite(OperationType.CREATE, "savedViews/$docId") {
            col("savedViews").document(docId).set(savedViewCreateMap(v)).await()
        }
    }

    suspend fun deleteSavedView(id: String): Result<Unit> = safeWrite(OperationType.DELETE, "savedViews/$id") {
        col("savedViews").document(id).delete().await()
    }

    suspend fun commitExcelImport(
        rows: List<ExcelImportRow>,
        mode: String, // replace, add, skip
        existingProducts: List<Product>,
        existingCats: List<Category>
    ): Result<Triple<Int, Int, Int>> {
        return try {
            var added = 0
            var updated = 0
            var skipped = 0
            val catNames = existingCats.map { it.name.lowercase() }.toMutableSet()
            val batchOps = mutableListOf<() -> Unit>()
            val existingBySku = existingProducts.associateBy { it.sku.lowercase() }
            val existingByName = existingProducts.associateBy { it.name.lowercase() }
            val writes = mutableListOf<Pair<String, Pair<String, Map<String, Any>>>>() // col -> (id -> map)

            val newCats = mutableListOf<Category>()
            val prodCreates = mutableListOf<Pair<String, Map<String, Any>>>()
            val prodUpdates = mutableListOf<Pair<String, Map<String, Any>>>()

            rows.filter { it.errors.isEmpty() }.forEach { r ->
                val catName = r.cat.trim().ifBlank { "Umum" }
                if (!catNames.contains(catName.lowercase())) {
                    catNames.add(catName.lowercase())
                    newCats.add(Category(id = uid("cat"), name = catName))
                }
                val ex = existingBySku[r.sku.lowercase()] ?: existingByName[r.name.lowercase()]
                if (ex != null) {
                    if (mode == "skip") {
                        skipped++
                        return@forEach
                    }
                    val nextStock = if (mode == "add") ex.stock + r.stock else r.stock
                    val buyChanged = r.buyPrice != ex.buyPrice
                    val upd = Product(
                        id = ex.id,
                        sku = r.sku.ifBlank { ex.sku },
                        name = r.name.ifBlank { ex.name },
                        cat = catName,
                        image = ex.image,
                        buyPrice = if (r.buyPrice > 0L) r.buyPrice else ex.buyPrice,
                        prevBuyPrice = if (buyChanged) ex.buyPrice else ex.prevBuyPrice,
                        buyChangedAt = if (buyChanged) System.currentTimeMillis() else ex.buyChangedAt,
                        sellPrice = if (r.sellPrice > 0L) r.sellPrice else ex.sellPrice,
                        wholesalePrice = r.wholesalePrice,
                        wholesaleMin = r.wholesaleMin,
                        stock = nextStock,
                        rack = r.rack.ifBlank { ex.rack },
                        supplier = r.supplier.ifBlank { ex.supplier }
                    )
                    prodUpdates.add(ex.id to productUpdateMap(upd))
                    updated++
                } else {
                    val np = Product(
                        id = uid("p"),
                        sku = r.sku.ifBlank { uid("SKU") },
                        name = r.name,
                        cat = catName,
                        image = "",
                        buyPrice = r.buyPrice,
                        prevBuyPrice = r.buyPrice,
                        buyChangedAt = 0L,
                        sellPrice = r.sellPrice.coerceAtLeast(1L),
                        wholesalePrice = r.wholesalePrice,
                        wholesaleMin = r.wholesaleMin,
                        stock = r.stock,
                        rack = r.rack,
                        supplier = r.supplier
                    )
                    prodCreates.add(np.id to productCreateMap(np))
                    added++
                }
            }

            newCats.chunked(350).forEach { chunk ->
                val b = firestore.batch()
                chunk.forEach { b.set(col("categories").document(it.id), categoryCreateMap(it)) }
                b.commit().await()
            }
            prodCreates.chunked(350).forEach { chunk ->
                val b = firestore.batch()
                chunk.forEach { (id, m) -> b.set(col("products").document(id), m) }
                b.commit().await()
            }
            prodUpdates.chunked(350).forEach { chunk ->
                val b = firestore.batch()
                chunk.forEach { (id, m) -> b.update(col("products").document(id), m) }
                b.commit().await()
            }
            batchOps.size
            writes.size
            Result.success(Triple(added, updated, skipped))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.WRITE, "products/import")))
        }
    }

    // ---- Backup & Reset ----

    fun buildBackupJson(
        store: StoreProfile,
        settings: AppSettings,
        categories: List<Category>,
        staff: List<StaffUser>,
        products: List<Product>,
        transactions: List<PosTransaction>,
        receivables: List<Receivable>,
        settlements: List<Settlement>,
        customers: List<Customer>,
        suppliers: List<Supplier>,
        stockIn: List<StockIn>,
        reports: List<MonthlyReport>,
        savedViews: List<SavedView>
    ): String {
        val root = JSONObject()
        root.put("version", 2)
        root.put("exportedAt", nowIso())
        root.put("store", JSONObject().apply {
            put("name", store.name); put("address", store.address); put("phone", store.phone)
            put("footer", store.footer); put("logo", store.logo)
        })
        root.put("settings", JSONObject().apply {
            put("taxRate", settings.taxRate); put("discountEnabled", settings.discountEnabled)
            put("creditEnabled", settings.creditEnabled); put("wholesaleEnabled", settings.wholesaleEnabled)
            put("autoPrint", settings.autoPrint); put("printFormat", settings.printFormat)
            put("criticalThreshold", settings.criticalThreshold); put("beep", settings.beep)
            put("autoMonthlyReport", settings.autoMonthlyReport); put("lastAutoReportMonth", settings.lastAutoReportMonth)
        })
        root.put("categories", JSONArray(categories.map { JSONObject().put("id", it.id).put("name", it.name) }))
        root.put("staff", JSONArray(staff.map {
            JSONObject().put("id", it.id).put("username", it.username).put("name", it.name)
                .put("pinHash", it.pinHash).put("role", it.role)
        }))
        root.put("products", JSONArray(products.map {
            JSONObject().put("id", it.id).put("sku", it.sku).put("name", it.name).put("cat", it.cat)
                .put("image", it.image).put("buyPrice", it.buyPrice).put("prevBuyPrice", it.prevBuyPrice)
                .put("buyChangedAt", it.buyChangedAt).put("sellPrice", it.sellPrice)
                .put("wholesalePrice", it.wholesalePrice).put("wholesaleMin", it.wholesaleMin)
                .put("stock", it.stock).put("rack", it.rack).put("supplier", it.supplier)
        }))
        root.put("transactions", JSONArray(transactions.map { t ->
            JSONObject().put("id", t.id).put("txCode", t.txCode).put("datetimeIso", t.datetimeIso)
                .put("cashier", t.cashier).put("subtotal", t.subtotal).put("discount", t.discount)
                .put("tax", t.tax).put("taxRate", t.taxRate).put("total", t.total)
                .put("pay", t.pay).put("change", t.change).put("method", t.method)
                .put("customerName", t.customerName).put("customerId", t.customerId)
                .put("printFormat", t.printFormat)
                .put("items", JSONArray(t.items.map { JSONObject(it) }))
        }))
        root.put("receivables", JSONArray(receivables.map {
            JSONObject().put("id", it.id).put("customerName", it.customerName).put("amount", it.amount)
                .put("txId", it.txId).put("datetimeIso", it.datetimeIso).put("paid", it.paid)
                .put("paidDateIso", it.paidDateIso ?: JSONObject.NULL).put("note", it.note)
        }))
        root.put("settlements", JSONArray(settlements.map {
            JSONObject().put("id", it.id).put("date", it.date).put("datetimeIso", it.datetimeIso)
                .put("cashier", it.cashier).put("expectedCash", it.expectedCash).put("countedCash", it.countedCash)
                .put("deposit", it.deposit).put("opex", it.opex).put("difference", it.difference)
                .put("remaining", it.remaining).put("revenue", it.revenue).put("modal", it.modal)
                .put("netProfit", it.netProfit).put("note", it.note)
        }))
        root.put("customers", JSONArray(customers.map {
            JSONObject().put("id", it.id).put("name", it.name).put("nip", it.nip).put("phone", it.phone).put("rek", it.rek)
        }))
        root.put("suppliers", JSONArray(suppliers.map {
            JSONObject().put("id", it.id).put("name", it.name).put("phone", it.phone).put("address", it.address).put("note", it.note)
        }))
        root.put("stockIn", JSONArray(stockIn.map {
            JSONObject().put("id", it.id).put("datetimeIso", it.datetimeIso).put("productId", it.productId)
                .put("sku", it.sku).put("name", it.name).put("supplier", it.supplier)
                .put("buyPrice", it.buyPrice).put("prevBuyPrice", it.prevBuyPrice).put("qty", it.qty).put("status", it.status)
        }))
        root.put("savedViews", JSONArray(savedViews.map {
            JSONObject().put("id", it.id).put("name", it.name).put("query", it.query).put("cat", it.cat).put("sort", it.sort)
        }))
        root.put("reportsCount", reports.size)
        return root.toString(2)
    }

    suspend fun importBackupJson(jsonString: String): Result<Unit> = safeWrite(OperationType.WRITE, "backup/import") {
        val root = JSONObject(jsonString)
        val clearNames = listOf("categories", "staff", "products", "transactions", "receivables", "settlements", "customers", "suppliers", "stockIn", "savedViews")
        clearNames.forEach { name ->
            val snap = col(name).get(Source.DEFAULT).await()
            snap.documents.chunked(350).forEach { chunk ->
                val b = firestore.batch()
                chunk.forEach { b.delete(it.reference) }
                b.commit().await()
            }
        }
        root.optJSONObject("store")?.let { o ->
            val s = StoreProfile(
                name = o.optString("name", "CITRA ABADI"),
                address = o.optString("address", ""),
                phone = o.optString("phone", ""),
                footer = o.optString("footer", ""),
                logo = o.optString("logo", "")
            )
            col("storeProfile").document("main").set(storeProfileCreateMap(s), SetOptions.merge()).await()
        }
        root.optJSONObject("settings")?.let { o ->
            val st = AppSettings(
                taxRate = o.optDouble("taxRate", 0.0),
                discountEnabled = o.optBoolean("discountEnabled", true),
                creditEnabled = o.optBoolean("creditEnabled", true),
                wholesaleEnabled = o.optBoolean("wholesaleEnabled", true),
                autoPrint = o.optBoolean("autoPrint", true),
                printFormat = o.optString("printFormat", "r58"),
                criticalThreshold = o.optLong("criticalThreshold", 5L),
                beep = o.optBoolean("beep", true),
                autoMonthlyReport = o.optBoolean("autoMonthlyReport", true),
                lastAutoReportMonth = o.optString("lastAutoReportMonth", "")
            )
            col("appSettings").document("main").set(appSettingsCreateMap(st), SetOptions.merge()).await()
        }

        suspend fun writeJsonArray(name: String, arr: JSONArray?, mapper: (JSONObject) -> Pair<String, Map<String, Any>>) {
            if (arr == null) return
            val list = (0 until arr.length()).map { mapper(arr.getJSONObject(it)) }
            list.chunked(350).forEach { chunk ->
                val b = firestore.batch()
                chunk.forEach { (id, m) -> b.set(col(name).document(id), m) }
                b.commit().await()
            }
        }

        writeJsonArray("categories", root.optJSONArray("categories")) { o ->
            val id = o.optString("id").ifBlank { uid("cat") }
            id to categoryCreateMap(Category(id = id, name = o.optString("name", "Umum")))
        }
        writeJsonArray("staff", root.optJSONArray("staff")) { o ->
            val id = o.optString("id").ifBlank { uid("staff") }
            id to staffCreateMap(StaffUser(id, o.optString("username"), o.optString("name"), o.optString("pinHash"), o.optString("role", "kasir")))
        }
        writeJsonArray("products", root.optJSONArray("products")) { o ->
            val id = o.optString("id").ifBlank { uid("p") }
            id to productCreateMap(
                Product(
                    id = id, sku = o.optString("sku"), name = o.optString("name"), cat = o.optString("cat", "Umum"),
                    image = o.optString("image"), buyPrice = o.optLong("buyPrice"), prevBuyPrice = o.optLong("prevBuyPrice"),
                    buyChangedAt = o.optLong("buyChangedAt"), sellPrice = o.optLong("sellPrice", 1L),
                    wholesalePrice = o.optLong("wholesalePrice"), wholesaleMin = o.optLong("wholesaleMin"),
                    stock = o.optLong("stock"), rack = o.optString("rack"), supplier = o.optString("supplier")
                )
            )
        }
        writeJsonArray("transactions", root.optJSONArray("transactions")) { o ->
            val id = o.optString("id").ifBlank { uid("TX") }
            val itemsArr = o.optJSONArray("items")
            val itemsList = mutableListOf<Map<String, Any>>()
            if (itemsArr != null) {
                for (i in 0 until itemsArr.length()) {
                    val io = itemsArr.getJSONObject(i)
                    itemsList.add(
                        mapOf(
                            "id" to io.optString("id"),
                            "name" to io.optString("name"),
                            "price" to io.optLong("price"),
                            "basePrice" to io.optLong("basePrice"),
                            "buyPrice" to io.optLong("buyPrice"),
                            "qty" to io.optInt("qty", 1)
                        )
                    )
                }
            }
            id to transactionCreateMap(
                PosTransaction(
                    id = id, txCode = o.optString("txCode", id), datetimeIso = o.optString("datetimeIso", nowIso()),
                    cashier = o.optString("cashier", "Kasir"), items = itemsList,
                    subtotal = o.optLong("subtotal"), discount = o.optLong("discount"),
                    tax = o.optLong("tax"), taxRate = o.optDouble("taxRate", 0.0),
                    total = o.optLong("total"), pay = o.optLong("pay"), change = o.optLong("change"),
                    method = o.optString("method", "cash"), customerName = o.optString("customerName"),
                    customerId = o.optString("customerId"), printFormat = o.optString("printFormat", "r58")
                )
            )
        }
        writeJsonArray("receivables", root.optJSONArray("receivables")) { o ->
            val id = o.optString("id").ifBlank { uid("R") }
            val paidDate = if (o.isNull("paidDateIso")) null else o.optString("paidDateIso").ifBlank { null }
            id to receivableCreateMap(
                Receivable(id, o.optString("customerName"), o.optLong("amount"), o.optString("txId"), o.optString("datetimeIso", nowIso()), o.optBoolean("paid"), paidDate, o.optString("note"))
            )
        }
        writeJsonArray("settlements", root.optJSONArray("settlements")) { o ->
            val id = o.optString("id").ifBlank { uid("S") }
            id to settlementCreateMap(
                Settlement(id, o.optString("date"), o.optString("datetimeIso", nowIso()), o.optString("cashier", "Kasir"), o.optLong("expectedCash"), o.optLong("countedCash"), o.optLong("deposit"), o.optLong("opex"), o.optLong("difference"), o.optLong("remaining"), o.optLong("revenue"), o.optLong("modal"), o.optLong("netProfit"), o.optString("note"))
            )
        }
        writeJsonArray("customers", root.optJSONArray("customers")) { o ->
            val id = o.optString("id").ifBlank { uid("C") }
            id to customerCreateMap(Customer(id, o.optString("name"), o.optString("nip"), o.optString("phone"), o.optString("rek")))
        }
        writeJsonArray("suppliers", root.optJSONArray("suppliers")) { o ->
            val id = o.optString("id").ifBlank { uid("SUP") }
            id to supplierCreateMap(Supplier(id, o.optString("name"), o.optString("phone"), o.optString("address"), o.optString("note")))
        }
        writeJsonArray("stockIn", root.optJSONArray("stockIn")) { o ->
            val id = o.optString("id").ifBlank { uid("M") }
            id to stockInCreateMap(StockIn(id, o.optString("datetimeIso", nowIso()), o.optString("productId"), o.optString("sku"), o.optString("name"), o.optString("supplier"), o.optLong("buyPrice"), o.optLong("prevBuyPrice"), o.optLong("qty"), o.optString("status", "baru")))
        }
        writeJsonArray("savedViews", root.optJSONArray("savedViews")) { o ->
            val id = o.optString("id").ifBlank { uid("vw") }
            id to savedViewCreateMap(SavedView(id, o.optString("name"), o.optString("query"), o.optString("cat"), o.optString("sort", "name")))
        }
    }

    suspend fun resetAllData(): Result<Unit> = safeWrite(OperationType.WRITE, "reset") {
        val names = listOf("storeProfile", "appSettings", "categories", "staff", "products", "transactions", "receivables", "settlements", "customers", "suppliers", "stockIn", "reports", "savedViews")
        names.forEach { name ->
            val snap = col(name).get(Source.DEFAULT).await()
            snap.documents.chunked(350).forEach { chunk ->
                val b = firestore.batch()
                chunk.forEach { b.delete(it.reference) }
                b.commit().await()
            }
        }
        ensureSeeded().getOrThrow()
    }
}
