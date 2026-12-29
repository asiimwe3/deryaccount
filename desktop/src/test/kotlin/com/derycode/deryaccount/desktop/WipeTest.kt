package com.derycode.deryaccount.desktop

import com.derycode.deryaccount.desktop.data.*
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The owner's reset: delete every transaction and record, keep the accounts,
 * the profile and the chart of accounts, and still be able to trade after.
 */
class WipeTest {

    private lateinit var file: File
    private lateinit var repo: Repo
    private lateinit var reports: Reports
    private lateinit var admin: AdminOps

    @BeforeTest
    fun setUp() {
        file = File.createTempFile("deryaccount-wipe-", ".db")
        file.delete()
        repo = Repo.open(file)
        reports = Reports(repo)
        admin = AdminOps(repo)
        repo.saveProfile(mapOf("name" to "Test Shop", "phone" to "0700000000"))
    }

    @AfterTest
    fun tearDown() {
        runCatching { repo.db.conn.close() }
        file.delete()
    }

    private fun sell(name: String, price: Double, cost: Double, qty: Double): String {
        val id = repo.db.insert("products", mapOf(
            "id" to java.util.UUID.randomUUID().toString(), "name" to name, "barcode" to "",
            "category" to "General", "subcategory" to "", "unit" to "pcs", "cost_price" to cost,
            "retail_price" to price, "wholesale_price" to price * 0.9, "wholesale_min_qty" to 10,
            "tax_rate" to 0.0, "stock_qty" to 0.0, "low_stock_alert" to 5.0, "reorder_level" to 5.0,
            "branch_id" to repo.branchId(), "is_favourite" to 0,
            "created_at" to Clock.nowIso(), "updated_at" to Clock.nowIso()
        ))
        if (qty > 0) repo.addStock(id, qty, cost, "Opening stock", "CASH")
        return id
    }

    @Test
    fun `deleting everything empties the books but keeps the shop able to trade`() {
        val id = sell("Sugar 1kg", 4000.0, 3200.0, 20.0)
        repo.checkout(
            lines = listOf(Repo.CartLine(id, "Sugar 1kg", 3.0, 4000.0, 3200.0, 0.0)),
            customerId = null, method = "CASH", amountPaid = 12000.0,
            discount = 0.0, saleType = "RETAIL"
        )
        repo.db.insert("customers", mapOf(
            "id" to java.util.UUID.randomUUID().toString(), "name" to "Musa", "phone" to "0700",
            "address" to "", "type" to "RETAIL", "credit_limit" to 0.0, "balance" to 0.0,
            "created_at" to Clock.nowIso()
        ))
        assertTrue(repo.db.count("sales") > 0)
        assertTrue(repo.db.count("journal_lines") > 0)

        val removed = admin.wipeAll("owner")
        assertTrue(removed.values.sum() > 0, "something must have been deleted")

        // Business records are gone.
        listOf("sales", "sale_items", "stock_movements", "products", "customers",
               "journal_entries", "journal_lines", "expenses", "shifts", "fixed_assets")
            .forEach { assertEquals(0, repo.db.count(it), "$it should be empty") }

        // What keeps the program working survives.
        assertTrue(repo.db.count("users") > 0, "the owner must still be able to sign in")
        assertTrue(repo.db.count("accounts") > 0, "the chart of accounts must stay")
        assertTrue(repo.db.count("branches") > 0, "the shop branch must stay")
        assertEquals("Test Shop", repo.profile()["name"])
        assertEquals(0.0, reports.checkBalance(), 0.01, "an empty shop still balances")

        // And the shop can trade the same minute.
        val fresh = sell("Soap", 3000.0, 2200.0, 5.0)
        repo.checkout(
            lines = listOf(Repo.CartLine(fresh, "Soap", 1.0, 3000.0, 2200.0, 0.0)),
            customerId = null, method = "CASH", amountPaid = 3000.0,
            discount = 0.0, saleType = "RETAIL"
        )
        assertEquals(1, repo.db.count("sales"))
        assertEquals(0.0, reports.checkBalance(), 0.01, "the first sale after a wipe still balances")
        assertEquals(800.0, reports.incomeStatement("2000-01-01", "2100-01-01").netProfit, 0.01)
    }

    @Test
    fun `a wipe also clears the sample shop`() {
        admin.loadSampleData()
        assertTrue(repo.db.count("sales") > 0, "the sample shop must load")
        admin.wipeAll("owner")
        assertEquals(0, repo.db.count("sales"))
        assertEquals(0, repo.db.count("products"))
        assertEquals(0.0, reports.checkBalance(), 0.01)
    }
}
