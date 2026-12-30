package com.example

import com.example.core.AccountingEngine
import com.example.core.CairoTime
import com.example.core.DatePeriod
import com.example.core.DateRange
import com.example.core.DraftSaleLine
import com.example.core.MoneyFormat
import com.example.data.local.ExpenseEntity
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseInvoiceEntity
import com.example.data.local.SaleInvoiceEntity
import com.example.data.local.SaleItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountingEngineTest {

    @Test
    fun `discount calculation handles percent and fixed discount accurately`() {
        val price = AccountingEngine.calculatePriceAfterDiscount(
            originalPrice = 1000.0,
            discountPercent = 10.0,
            manualFixedDiscount = 50.0
        )
        assertEquals(850.0, price, 0.001)
    }

    @Test
    fun `weighted average cost updates correctly on purchase`() {
        val avg = AccountingEngine.calculateWeightedAverageCost(
            existingQty = 10.0,
            existingUnitCost = 100.0,
            purchasedQty = 10.0,
            purchasedUnitCost = 120.0
        )
        assertEquals(110.0, avg, 0.001)

        // When stock was zero, cost equals latest purchase price
        val zeroAvg = AccountingEngine.calculateWeightedAverageCost(
            existingQty = 0.0,
            existingUnitCost = 80.0,
            purchasedQty = 5.0,
            purchasedUnitCost = 150.0
        )
        assertEquals(150.0, zeroAvg, 0.001)
    }

    @Test
    fun `pro-rata invoice discount keeps line profits summing exactly to invoice profit`() {
        val lines = listOf(
            DraftSaleLine(1L, "بروفايل UPVC", "UP-1", "متر", 100.0, unitCost = 50.0, unitSalePrice = 60.0, quantity = 10.0, discountPercent = 0.0, discountFixed = 0.0),
            DraftSaleLine(2L, "مفصلات", "H-2", "قطعة", 50.0, unitCost = 35.0, unitSalePrice = 40.0, quantity = 10.0, discountPercent = 0.0, discountFixed = 0.0)
        )
        val totals = AccountingEngine.computeSaleTotals(lines, invoiceDiscountPercent = 10.0, invoiceDiscountFixed = 0.0)

        assertEquals(1000.0, totals.subtotal, 0.001)
        assertEquals(100.0, totals.invoiceDiscountTotal, 0.001)
        assertEquals(900.0, totals.totalAmount, 0.001)
        assertEquals(850.0, totals.totalCost, 0.001)
        assertEquals(50.0, totals.profit, 0.001)

        val sumLineRevenue = totals.lines.sumOf { it.netLineRevenue }
        val sumLineProfit = totals.lines.sumOf { it.lineProfit }
        assertEquals(totals.totalAmount, sumLineRevenue, 0.001)
        assertEquals(totals.profit, sumLineProfit, 0.001)
    }

    @Test
    fun `financial summary separates gross profit, losses, and expenses accurately`() {
        val now = CairoTime.nowMillis()
        val products = listOf(
            ProductEntity(1L, "بروفايل 60", "P1", "بروفايل UPVC", 100.0, 150.0, 20.0, "متر", 0.0, 5.0, "", now, now),
            ProductEntity(2L, "سيليكون", "S1", "سيليكون وفوم", 50.0, 40.0, 3.0, "علبة", 0.0, 5.0, "", now, now)
        )
        val sales = listOf(
            SaleInvoiceEntity(10L, "SAL-001", "أحمد", "", 1100.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1100.0, 1000.0, 100.0, 700.0, 400.0, "", now)
        )
        val saleItems = listOf(
            SaleItemEntity(1L, 10L, 1L, "بروفايل 60", "P1", "متر", 5.0, 100.0, 140.0, 0.0, 0.0, 700.0, 0.0, 700.0, 0.0, 700.0, 500.0, 200.0),
            SaleItemEntity(2L, 10L, 2L, "سيليكون", "S1", "علبة", 10.0, 50.0, 40.0, 0.0, 0.0, 400.0, 0.0, 400.0, 0.0, 400.0, 500.0, -100.0)
        )
        val purchases = listOf(
            PurchaseInvoiceEntity(5L, "PUR-001", "مورد 1", "", 2000.0, 1500.0, 500.0, "", now)
        )
        val expenses = listOf(
            ExpenseEntity(1L, "نقل خامات", "نقل ومواصلات", 30.0, "", now)
        )

        val summary = AccountingEngine.buildFinancialSummary(
            products, sales, saleItems, purchases, expenses, DateRange.forPeriod(DatePeriod.ALL)
        )

        assertEquals(1100.0, summary.totalSales, 0.001)
        assertEquals(2000.0, summary.totalPurchases, 0.001)
        assertEquals(200.0, summary.grossProfit, 0.001)
        assertEquals(100.0, summary.totalLosses, 0.001)
        assertEquals(100.0, summary.netSalesProfit, 0.001)
        assertEquals(30.0, summary.totalExpenses, 0.001)
        assertEquals(70.0, summary.netProfit, 0.001)
        assertEquals(700.0, summary.totalCollected, 0.001)
        assertEquals(400.0, summary.totalCustomerReceivables, 0.001)
        assertEquals(500.0, summary.totalSupplierPayables, 0.001)
        assertEquals(2150.0, summary.totalInventoryValueAtCost, 0.001)
        assertEquals(1, summary.lowStockCount)
        assertEquals("بروفايل 60", summary.topProfitableProduct?.productName)
        assertEquals(1, summary.lossProducts.size)
        assertTrue(summary.lossSaleItems.size == 1)
    }

    @Test
    fun `arabic numerals normalize cleanly when parsing user input`() {
        assertEquals(125.5, MoneyFormat.parseDoubleOrZero("١٢٥٫٥"), 0.001)
        assertEquals(2500.0, MoneyFormat.parseDoubleOrZero("2,500"), 0.001)
    }
}
