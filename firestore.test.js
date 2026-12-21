const { describe, it, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = "demo-no-project";
const RULES = fs.readFileSync("./firestore.rules", "utf8");

let testEnv;

before(async () => {
  const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: RULES,
      host,
      port: Number(portStr),
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  await testEnv.cleanup();
});

const ts = () => new Date(Date.now() - 2000);
const futureTs = () => new Date(Date.now() + 3600 * 1000);

describe("Citra Abadi POS Firestore Security Rules", () => {
  it("denies unauthenticated read/write and global root access", async () => {
    const anonDb = testEnv.unauthenticatedContext().firestore();
    await assertFails(anonDb.doc("users/u1/products/p1").get());
    await assertFails(anonDb.doc("users/u1/storeProfile/main").set({ name: "Hack" }));
    await assertFails(anonDb.doc("users/u1").get());
    await assertFails(anonDb.doc("other/doc").get());
  });

  it("isolates data per owner userId", async () => {
    const u1 = testEnv.authenticatedContext("u1").firestore();
    const u2 = testEnv.authenticatedContext("u2").firestore();
    const now = ts();
    await assertSucceeds(
      u1.doc("users/u1/categories/cat_ban").set({
        name: "Ban",
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertFails(u2.doc("users/u1/categories/cat_ban").get());
    await assertFails(u2.collection("users/u1/categories").get());
    await assertFails(
      u2.doc("users/u1/categories/cat_ban").update({
        name: "Pwn",
        updatedAt: ts(),
      })
    );
    await assertFails(u2.doc("users/u1/categories/cat_ban").delete());
  });

  it("validates storeProfile and appSettings create/update and rejects bad payloads", async () => {
    const db = testEnv.authenticatedContext("owner1").firestore();
    const t0 = ts();
    await assertSucceeds(
      db.doc("users/owner1/storeProfile/main").set({
        name: "CITRA ABADI",
        address: "Jl. Racing No. 17",
        phone: "0812-3456-7890",
        footer: "Terima kasih",
        logo: "",
        createdAt: t0,
        updatedAt: t0,
      })
    );
    await assertSucceeds(
      db.doc("users/owner1/storeProfile/main").update({
        name: "CITRA ABADI PRO",
        updatedAt: ts(),
      })
    );
    // Reject future timestamp
    await assertFails(
      db.doc("users/owner1/storeProfile/main").update({
        name: "Bad",
        updatedAt: futureTs(),
      })
    );
    // Reject extra field ("id")
    await assertFails(
      db.doc("users/owner1/storeProfile/alt").set({
        id: "alt",
        name: "CITRA ABADI",
        address: "",
        phone: "",
        footer: "",
        logo: "",
        createdAt: t0,
        updatedAt: t0,
      })
    );

    await assertSucceeds(
      db.doc("users/owner1/appSettings/main").set({
        taxRate: 11.0,
        discountEnabled: true,
        creditEnabled: true,
        wholesaleEnabled: true,
        autoPrint: true,
        printFormat: "r58",
        criticalThreshold: 5,
        beep: true,
        autoMonthlyReport: true,
        lastAutoReportMonth: "",
        createdAt: t0,
        updatedAt: t0,
      })
    );
    await assertFails(
      db.doc("users/owner1/appSettings/bad").set({
        taxRate: 150,
        discountEnabled: true,
        creditEnabled: true,
        wholesaleEnabled: true,
        autoPrint: true,
        printFormat: "r58",
        criticalThreshold: 5,
        beep: true,
        autoMonthlyReport: true,
        lastAutoReportMonth: "",
        createdAt: t0,
        updatedAt: t0,
      })
    );
  });

  it("validates staff, products, list queries, transactions, receivables", async () => {
    const db = testEnv.authenticatedContext("owner1").firestore();
    const t0 = ts();
    const fakeHash = "a".repeat(64);
    await assertSucceeds(
      db.doc("users/owner1/staff/staff_admin").set({
        username: "admin",
        name: "Admin Utama",
        pinHash: fakeHash,
        role: "admin",
        createdAt: t0,
        updatedAt: t0,
      })
    );
    await assertFails(
      db.doc("users/owner1/staff/bad").set({
        username: "x",
        name: "X",
        pinHash: "short",
        role: "admin",
        createdAt: t0,
        updatedAt: t0,
      })
    );

    await assertSucceeds(
      db.doc("users/owner1/products/p1").set({
        sku: "8991001001",
        name: "Ban Racing",
        cat: "Ban",
        image: "",
        buyPrice: 185000,
        prevBuyPrice: 185000,
        buyChangedAt: 0,
        sellPrice: 235000,
        wholesalePrice: 225000,
        wholesaleMin: 3,
        stock: 24,
        rack: "A1",
        supplier: "CV Maju Jaya",
        createdAt: t0,
        updatedAt: t0,
      })
    );
    await assertSucceeds(db.collection("users/owner1/products").get());
    await assertFails(
      db.doc("users/owner1/products/p_bad").set({
        sku: "BAD",
        name: "Bad",
        cat: "Ban",
        image: "",
        buyPrice: 1000,
        prevBuyPrice: 1000,
        buyChangedAt: 0,
        sellPrice: 0, // must be >= 1
        wholesalePrice: 0,
        wholesaleMin: 0,
        stock: 1,
        rack: "",
        supplier: "",
        createdAt: t0,
        updatedAt: t0,
      })
    );

    // Transaction create + list
    await assertSucceeds(
      db.doc("users/owner1/transactions/TX_1").set({
        txCode: "TX001",
        datetimeIso: "2026-12-20T10:00:00.000Z",
        cashier: "Admin Utama",
        items: [{ id: "p1", name: "Ban Racing", price: 235000, basePrice: 235000, buyPrice: 185000, qty: 1 }],
        subtotal: 235000,
        discount: 0,
        tax: 0,
        taxRate: 0,
        total: 235000,
        pay: 250000,
        change: 15000,
        method: "cash",
        customerName: "",
        customerId: "",
        printFormat: "r58",
        createdAt: t0,
        updatedAt: t0,
      })
    );
    await assertSucceeds(db.collection("users/owner1/transactions").get());

    // Receivable with omitted optional paidDateIso, then update with paidDateIso
    await assertSucceeds(
      db.doc("users/owner1/receivables/R1").set({
        customerName: "Bengkel Speed",
        amount: 150000,
        txId: "TX001",
        datetimeIso: "2026-12-20T10:00:00.000Z",
        paid: false,
        note: "Tempo",
        createdAt: t0,
        updatedAt: t0,
      })
    );
    await assertSucceeds(
      db.doc("users/owner1/receivables/R1").update({
        paid: true,
        paidDateIso: "2026-12-21T10:00:00.000Z",
        updatedAt: ts(),
      })
    );
  });

  it("validates settlements, customers, suppliers, stockIn, reports, savedViews", async () => {
    const db = testEnv.authenticatedContext("owner1").firestore();
    const t0 = ts();

    await assertSucceeds(
      db.doc("users/owner1/settlements/S1").set({
        date: "2026-12-20",
        datetimeIso: "2026-12-20T17:00:00.000Z",
        cashier: "Admin Utama",
        expectedCash: 400000,
        countedCash: 400000,
        deposit: 300000,
        opex: 20000,
        difference: 0,
        remaining: 80000,
        revenue: 400000,
        modal: 250000,
        netProfit: 130000,
        note: "",
        createdAt: t0,
        updatedAt: t0,
      })
    );
    await assertSucceeds(
      db.doc("users/owner1/customers/C1").set({
        name: "Bengkel Speed",
        nip: "NIP-1",
        phone: "08123",
        rek: "BCA",
        createdAt: t0,
        updatedAt: t0,
      })
    );
    await assertSucceeds(
      db.doc("users/owner1/suppliers/SUP1").set({
        name: "CV Maju Jaya",
        phone: "021555",
        address: "Jakarta",
        note: "",
        createdAt: t0,
        updatedAt: t0,
      })
    );
    await assertSucceeds(
      db.doc("users/owner1/stockIn/M1").set({
        datetimeIso: "2026-12-20T09:00:00.000Z",
        productId: "p1",
        sku: "8991001001",
        name: "Ban Racing",
        supplier: "CV Maju Jaya",
        buyPrice: 185000,
        prevBuyPrice: 180000,
        qty: 10,
        status: "naik",
        createdAt: t0,
        updatedAt: t0,
      })
    );
    await assertSucceeds(
      db.doc("users/owner1/reports/2026-12").set({
        key: "2026-12",
        label: "Desember 2026",
        fromIso: "2026-12-01T00:00:00.000Z",
        toIso: "2026-12-31T23:59:59.000Z",
        generatedAtMillis: 1700000000000,
        omzet: 1000000,
        hpp: 600000,
        gross: 400000,
        opex: 50000,
        net: 350000,
        trx: 5,
        items: 10,
        avg: 200000,
        deposit: 500000,
        selisih: 0,
        newCredit: 0,
        paidCredit: 0,
        outstanding: 0,
        stockValue: 1000000,
        stockRetail: 1500000,
        kulakan: 0,
        masukCount: 0,
        disc: 0,
        tax: 0,
        byMethod: { cash: 1000000 },
        byCashier: { "Admin Utama": 1000000 },
        top: [],
        cats: [],
        days: [],
        custs: [],
        createdAt: t0,
        updatedAt: t0,
      })
    );
    await assertSucceeds(
      db.doc("users/owner1/savedViews/vw1").set({
        name: "Ban Murah",
        query: "ban",
        cat: "Ban",
        sort: "price",
        createdAt: t0,
        updatedAt: t0,
      })
    );
  });
});
