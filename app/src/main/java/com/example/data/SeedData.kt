package com.example.data

import com.example.util.dstr
import com.example.util.isoFromMillis
import com.example.util.sha256
import kotlin.math.ceil
import kotlin.random.Random

object SeedData {
    val defaultStore = StoreProfile(
        id = "main",
        name = "CITRA ABADI",
        address = "Jl. Racing No. 17, Jakarta",
        phone = "0812-3456-7890",
        footer = "Terima kasih — gaspol terus! 🏁",
        logo = ""
    )

    val defaultSettings = AppSettings(
        id = "main",
        taxRate = 0.0,
        discountEnabled = true,
        creditEnabled = true,
        wholesaleEnabled = true,
        autoPrint = true,
        printFormat = "r58",
        criticalThreshold = 5L,
        beep = true,
        autoMonthlyReport = true,
        lastAutoReportMonth = ""
    )

    val defaultCategories = listOf(
        Category(id = "cat_ban", name = "Ban"),
        Category(id = "cat_oli", name = "Oli"),
        Category(id = "cat_rem", name = "Rem"),
        Category(id = "cat_kelistrikan", name = "Kelistrikan"),
        Category(id = "cat_drivetrain", name = "Drivetrain"),
        Category(id = "cat_aksesoris", name = "Aksesoris"),
        Category(id = "cat_sembako", name = "Sembako")
    )

    val defaultStaff = listOf(
        StaffUser(id = "staff_admin", username = "admin", name = "Admin Utama", pinHash = sha256("123456"), role = "admin"),
        StaffUser(id = "staff_kasir", username = "kasir", name = "Kasir 1", pinHash = sha256("111111"), role = "kasir")
    )

    val defaultProducts: List<Product> = listOf(
        Product("p1", "8991001001", "Ban Luar Racing Ring 17", "Ban", "", 185000, 185000, 0, 235000, 225000, 3, 24, "A1", "CV Maju Jaya"),
        Product("p2", "8991001002", "Ban Dalam Ring 17", "Ban", "", 28000, 28000, 0, 40000, 37000, 6, 40, "A2", "CV Maju Jaya"),
        Product("p3", "8992002001", "Oli Mesin Sport 1L", "Oli", "", 48000, 52000, System.currentTimeMillis() - 7_200_000L, 65000, 60000, 6, 36, "B1", "PT Lubrikindo"),
        Product("p4", "8992002002", "Oli Gardan 120ml", "Oli", "", 12000, 12000, 0, 18000, 16500, 12, 50, "B2", "PT Lubrikindo"),
        Product("p5", "8993003001", "Kampas Rem Depan", "Rem", "", 22000, 22000, 0, 35000, 32000, 6, 30, "C1", "UD Brake Master"),
        Product("p6", "8993003002", "Kampas Rem Belakang", "Rem", "", 20000, 20000, 0, 32000, 29000, 6, 3, "C2", "UD Brake Master"),
        Product("p7", "8994004001", "Busi Racing Iridium", "Kelistrikan", "", 35000, 35000, 0, 55000, 50000, 4, 28, "D1", "PT Spark Indo"),
        Product("p8", "8994004002", "Aki Kering 12V 5Ah", "Kelistrikan", "", 145000, 145000, 0, 185000, 175000, 2, 12, "D2", "PT Spark Indo"),
        Product("p9", "8995005001", "Rantai Keteng 428H", "Drivetrain", "", 65000, 65000, 0, 95000, 88000, 3, 18, "E1", "CV Chain Pro"),
        Product("p10", "8995005002", "Gir Depan 14T", "Drivetrain", "", 28000, 28000, 0, 45000, 41000, 4, 0, "E2", "CV Chain Pro"),
        Product("p11", "8996006001", "Lampu LED Headlight", "Aksesoris", "", 75000, 75000, 0, 110000, 100000, 2, 15, "F1", "UD Terang Jaya"),
        Product("p12", "8996006002", "Spion Racing CNC", "Aksesoris", "", 42000, 42000, 0, 68000, 62000, 2, 4, "F2", "UD Terang Jaya"),
        Product("p13", "8997007001", "Minyak Goreng 2L", "Sembako", "", 28000, 26500, System.currentTimeMillis() - 8L * 86_400_000L, 37000, 35000, 6, 20, "G1", "CV Sumber Rejeki"),
        Product("p14", "8997007002", "Garam Dapur 500gr", "Sembako", "", 2500, 2500, 0, 4000, 3600, 12, 60, "G2", "CV Sumber Rejeki")
    )

    val defaultCustomers = listOf(
        Customer("C1", "Bengkel Speed", "NIP-001", "0813-1111-2222", "BCA 1234567890"),
        Customer("C2", "Rudi Racing", "NIP-002", "0857-3333-4444", "BRI 0987654321"),
        Customer("C3", "Warung Bu Siti", "NIP-003", "0821-5555-6666", "Mandiri 1122334455"),
        Customer("C4", "Toko Jaya Motor", "NIP-004", "0896-7777-8888", "BNI 5566778899")
    )

    val defaultSuppliers = listOf(
        Supplier("SUP1", "CV Maju Jaya", "021-555-0001", "Jakarta Barat", "Ban & ban dalam"),
        Supplier("SUP2", "PT Lubrikindo", "021-555-0002", "Tangerang", "Oli semua merek"),
        Supplier("SUP3", "CV Sumber Rejeki", "021-555-0003", "Bekasi", "Sembako & kebutuhan warung")
    )

    fun defaultReceivables(now: Long = System.currentTimeMillis()): List<Receivable> = listOf(
        Receivable("R1", "Bengkel Speed", 150000, "TX2000", isoFromMillis(now - 86_400_000L), false, null, "Bayar minggu depan"),
        Receivable("R2", "Rudi Racing", 275000, "TX2001", isoFromMillis(now - 6L * 86_400_000L), false, null, ""),
        Receivable("R3", "Bengkel Speed", 90000, "TX1999", isoFromMillis(now - 40L * 86_400_000L), true, isoFromMillis(now - 30L * 86_400_000L), "Lunas tunai")
    )

    fun defaultSettlements(now: Long = System.currentTimeMillis()): List<Settlement> = listOf(
        Settlement("S1", dstr(now - 86_400_000L), isoFromMillis(now - 86_400_000L), "Admin Utama", 470000, 475000, 400000, 25000, 30000, 75000, 495000, 330000, 140000, "Setoran sore"),
        Settlement("S2", dstr(now - 9L * 86_400_000L), isoFromMillis(now - 9L * 86_400_000L), "Kasir 1", 310000, 305000, 250000, 15000, -20000, 55000, 325000, 210000, 100000, "Selisih kurang"),
        Settlement("S3", dstr(now - 34L * 86_400_000L), isoFromMillis(now - 34L * 86_400_000L), "Admin Utama", 520000, 520000, 450000, 30000, 30000, 70000, 550000, 360000, 160000, "Tutup bulan")
    )

    fun defaultStockIn(now: Long = System.currentTimeMillis()): List<StockIn> = listOf(
        StockIn("M1", isoFromMillis(now - 172_800_000L), "p1", "8991001001", "Ban Luar Racing Ring 17", "CV Maju Jaya", 180000, 0, 24, "baru"),
        StockIn("M2", isoFromMillis(now - 36_000_000L), "p1", "8991001001", "Ban Luar Racing Ring 17", "CV Maju Jaya", 185000, 180000, 12, "naik"),
        StockIn("M3", isoFromMillis(now - 7_200_000L), "p3", "8992002001", "Oli Mesin Sport 1L", "PT Lubrikindo", 48000, 52000, 24, "turun"),
        StockIn("M4", isoFromMillis(now - 8L * 86_400_000L), "p13", "8997007001", "Minyak Goreng 2L", "CV Sumber Rejeki", 28000, 26500, 20, "naik"),
        StockIn("M5", isoFromMillis(now - 35L * 86_400_000L), "p14", "8997007002", "Garam Dapur 500gr", "CV Sumber Rejeki", 2500, 0, 60, "baru")
    )

    fun defaultTransactions(now: Long = System.currentTimeMillis()): List<PosTransaction> {
        val rng = Random(2026)
        val names = listOf("Bengkel Speed", "Rudi Racing", "Warung Bu Siti", "Toko Jaya Motor", "")
        val list = mutableListOf<PosTransaction>()
        for (i in 0 until 26) {
            val day = rng.nextInt(55)
            val hourOff = rng.nextInt(8)
            val ts = now - day * 86_400_000L - hourOff * 3_600_000L
            val p1 = defaultProducts[rng.nextInt(defaultProducts.size)]
            val p2 = defaultProducts[rng.nextInt(defaultProducts.size)]
            val q1 = 1 + rng.nextInt(3)
            val q2 = 1 + rng.nextInt(2)
            val items = mutableListOf(
                mapOf<String, Any>(
                    "id" to p1.id, "name" to p1.name, "price" to p1.sellPrice,
                    "basePrice" to p1.sellPrice, "buyPrice" to p1.buyPrice, "qty" to q1
                )
            )
            if (p2.id != p1.id) {
                items.add(
                    mapOf<String, Any>(
                        "id" to p2.id, "name" to p2.name, "price" to p2.sellPrice,
                        "basePrice" to p2.sellPrice, "buyPrice" to p2.buyPrice, "qty" to q2
                    )
                )
            }
            val sub = items.sumOf { (it["price"] as Long) * (it["qty"] as Int) }
            val r = rng.nextDouble()
            val meth = when {
                r < 0.68 -> "cash"
                r < 0.88 -> "qris"
                else -> "credit"
            }
            val pay = if (meth == "cash") (ceil(sub / 50000.0) * 50000.0).toLong() else sub
            val cn = if (meth == "credit") names[rng.nextInt(4)] else names[rng.nextInt(5)]
            list.add(
                PosTransaction(
                    id = "TX${2000 + i}",
                    txCode = "TX${2000 + i}",
                    datetimeIso = isoFromMillis(ts),
                    cashier = if (rng.nextDouble() < 0.6) "Admin Utama" else "Kasir 1",
                    items = items,
                    subtotal = sub,
                    discount = 0L,
                    tax = 0L,
                    taxRate = 0.0,
                    total = sub,
                    pay = pay,
                    change = pay - sub,
                    method = meth,
                    customerName = cn,
                    customerId = "",
                    printFormat = "r58"
                )
            )
        }
        return list.sortedByDescending { it.datetimeIso }
    }
}
