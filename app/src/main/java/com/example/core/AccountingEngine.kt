package com.example.core

import com.example.data.local.ExpenseEntity
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseInvoiceEntity
import com.example.data.local.SaleInvoiceEntity
import com.example.data.local.SaleItemEntity
import kotlin.math.abs

enum class DatePeriod(val label: String) {
    TODAY("اليوم"),
    WEEK("هذا الأسبوع"),
    MONTH("هذا الشهر"),
    YEAR("هذه السنة"),
    ALL("الكل"),
    CUSTOM("فترة مخصصة")
}

data class DateRange(val startMillis: Long, val endMillis: Long) {
    fun contains(timestamp: Long): Boolean = timestamp in startMillis..endMillis

    companion object {
        fun forPeriod(
            period: DatePeriod,
            customStart: Long? = null,
            customEnd: Long? = null,
            now: Long = CairoTime.nowMillis()
        ): DateRange {
            return when (period) {
                DatePeriod.TODAY -> DateRange(CairoTime.startOfDay(now), CairoTime.endOfDay(now))
                DatePeriod.WEEK -> DateRange(CairoTime.startOfWeek(now), CairoTime.endOfDay(now))
                DatePeriod.MONTH -> DateRange(CairoTime.startOfMonth(now), CairoTime.endOfDay(now))
                DatePeriod.YEAR -> DateRange(CairoTime.startOfYear(now), CairoTime.endOfDay(now))
                DatePeriod.ALL -> DateRange(0L, Long.MAX_VALUE)
                DatePeriod.CUSTOM -> {
                    val s = customStart?.let { CairoTime.startOfDay(it) } ?: 0L
                    val e = customEnd?.let { CairoTime.endOfDay(it) } ?: CairoTime.endOfDay(now)
                    if (s <= e) DateRange(s, e) else DateRange(e, s)
                }
            }
        }
    }
}

data class DraftSaleLine(
    val productId: Long,
    val productName: String,
    val productCode: String,
    val unit: String,
    val availableStock: Double,
    val unitCost: Double,
    val unitSalePrice: Double,
    val quantity: Double,
    val discountPercent: Double,
    val discountFixed: Double
)

data class ComputedSaleLine(
    val productId: Long,
    val productName: String,
    val productCode: String,
    val unit: String,
    val quantity: Double,
    val unitCost: Double,
    val unitSalePrice: Double,
    val discountPercent: Double,
    val discountFixed: Double,
    val lineSubtotal: Double,
    val lineDiscountTotal: Double,
    val lineTotal: Double,
    val allocatedInvoiceDiscount: Double,
    val netLineRevenue: Double,
    val lineCost: Double,
    val lineProfit: Double
)

data class ComputedSaleTotals(
    val lines: List<ComputedSaleLine>,
    val subtotal: Double,
    val lineDiscountsTotal: Double,
    val afterLineDiscounts: Double,
    val invoiceDiscountPercent: Double,
    val invoiceDiscountFixed: Double,
    val invoiceDiscountTotal: Double,
    val totalDiscount: Double,
    val totalAmount: Double,
    val totalCost: Double,
    val profit: Double
)

data class ProductProfitStats(
    val productId: Long,
    val productName: String,
    val productCode: String,
    val unit: String,
    val totalQuantitySold: Double,
    val totalRevenue: Double,
    val totalCost: Double,
    val totalDiscount: Double,
    val netProfit: Double,
    val lossAmount: Double,
    val soldAtLossCount: Int
)

data class TimeBucketStat(
    val key: String,
    val label: String,
    val sales: Double,
    val cost: Double,
    val expenses: Double,
    val grossProfit: Double,
    val totalLosses: Double,
    val netProfit: Double
)

data class FinancialSummary(
    val totalSales: Double,
    val totalPurchases: Double,
    val totalCostOfGoodsSold: Double,
    val grossProfit: Double,
    val totalLosses: Double,
    val netSalesProfit: Double,
    val totalExpenses: Double,
    val netProfit: Double,
    val totalDiscounts: Double,
    val totalCollected: Double,
    val totalCustomerReceivables: Double,
    val totalSupplierPayables: Double,
    val totalInventoryValueAtCost: Double,
    val totalInventoryValueAtSale: Double,
    val salesCount: Int,
    val purchasesCount: Int,
    val productCount: Int,
    val lowStockCount: Int,
    val productStats: List<ProductProfitStats>,
    val topProfitableProduct: ProductProfitStats?,
    val lossProducts: List<ProductProfitStats>,
    val lossSaleItems: List<SaleItemEntity>,
    val dailyStats: List<TimeBucketStat>,
    val monthlyStats: List<TimeBucketStat>,
    val yearlyStats: List<TimeBucketStat>
)

object AccountingEngine {

    /**
     * Calculates net unit price after applying percentage discount and optional fixed discount per unit.
     */
    fun calculatePriceAfterDiscount(
        originalPrice: Double,
        discountPercent: Double,
        manualFixedDiscount: Double = 0.0
    ): Double {
        val safePrice = originalPrice.coerceAtLeast(0.0)
        val safePct = discountPercent.coerceIn(0.0, 100.0)
        val afterPct = safePrice * (1.0 - safePct / 100.0)
        return MoneyFormat.round2((afterPct - manualFixedDiscount.coerceAtLeast(0.0)).coerceAtLeast(0.0))
    }

    /**
     * Weighted average unit cost when adding purchased stock to existing inventory.
     */
    fun calculateWeightedAverageCost(
        existingQty: Double,
        existingUnitCost: Double,
        purchasedQty: Double,
        purchasedUnitCost: Double
    ): Double {
        val safeExistingQty = existingQty.coerceAtLeast(0.0)
        val safePurchasedQty = purchasedQty.coerceAtLeast(0.0)
        val totalQty = safeExistingQty + safePurchasedQty
        if (totalQty <= 0.0) return MoneyFormat.round2(purchasedUnitCost.coerceAtLeast(0.0))
        if (safeExistingQty <= 0.0) return MoneyFormat.round2(purchasedUnitCost.coerceAtLeast(0.0))
        val totalValue = (safeExistingQty * existingUnitCost.coerceAtLeast(0.0)) +
            (safePurchasedQty * purchasedUnitCost.coerceAtLeast(0.0))
        return MoneyFormat.round2(totalValue / totalQty)
    }

    /**
     * Computes exact line totals, discounts, pro-rata invoice discount allocation, COGS, and exact profit/loss.
     * Guarantees sum(line.netLineRevenue) == totalAmount and sum(line.lineProfit) == profit.
     */
    fun computeSaleTotals(
        draftLines: List<DraftSaleLine>,
        invoiceDiscountPercent: Double,
        invoiceDiscountFixed: Double
    ): ComputedSaleTotals {
        val safeInvPct = invoiceDiscountPercent.coerceIn(0.0, 100.0)
        val safeInvFixed = invoiceDiscountFixed.coerceAtLeast(0.0)

        data class RawLine(
            val draft: DraftSaleLine,
            val lineSubtotal: Double,
            val lineDiscountTotal: Double,
            val lineTotal: Double,
            val lineCost: Double
        )

        val rawLines = draftLines.map { line ->
            val qty = line.quantity.coerceAtLeast(0.0)
            val price = line.unitSalePrice.coerceAtLeast(0.0)
            val cost = line.unitCost.coerceAtLeast(0.0)
            val pct = line.discountPercent.coerceIn(0.0, 100.0)
            val fixed = line.discountFixed.coerceAtLeast(0.0)

            val lineSubtotal = MoneyFormat.round2(qty * price)
            val pctDiscount = lineSubtotal * (pct / 100.0)
            val rawLineDisc = MoneyFormat.round2((pctDiscount + fixed).coerceAtMost(lineSubtotal))
            val lineTotal = MoneyFormat.round2((lineSubtotal - rawLineDisc).coerceAtLeast(0.0))
            val lineCost = MoneyFormat.round2(qty * cost)
            RawLine(line, lineSubtotal, rawLineDisc, lineTotal, lineCost)
        }

        val subtotal = MoneyFormat.round2(rawLines.sumOf { it.lineSubtotal })
        val lineDiscountsTotal = MoneyFormat.round2(rawLines.sumOf { it.lineDiscountTotal })
        val afterLineDiscounts = MoneyFormat.round2((subtotal - lineDiscountsTotal).coerceAtLeast(0.0))

        val invPctValue = afterLineDiscounts * (safeInvPct / 100.0)
        val invoiceDiscountTotal = MoneyFormat.round2((invPctValue + safeInvFixed).coerceAtMost(afterLineDiscounts))
        val totalDiscount = MoneyFormat.round2(lineDiscountsTotal + invoiceDiscountTotal)
        val totalAmount = MoneyFormat.round2((afterLineDiscounts - invoiceDiscountTotal).coerceAtLeast(0.0))
        val totalCost = MoneyFormat.round2(rawLines.sumOf { it.lineCost })

        var remainingInvDiscount = invoiceDiscountTotal
        val computedLines = rawLines.mapIndexed { idx, raw ->
            val allocated = if (afterLineDiscounts <= 0.0 || invoiceDiscountTotal <= 0.0) {
                0.0
            } else if (idx == rawLines.lastIndex) {
                MoneyFormat.round2(remainingInvDiscount.coerceIn(0.0, raw.lineTotal))
            } else {
                val share = MoneyFormat.round2(invoiceDiscountTotal * (raw.lineTotal / afterLineDiscounts))
                    .coerceIn(0.0, raw.lineTotal)
                    .coerceAtMost(remainingInvDiscount)
                remainingInvDiscount = MoneyFormat.round2((remainingInvDiscount - share).coerceAtLeast(0.0))
                share
            }
            val netLineRevenue = MoneyFormat.round2((raw.lineTotal - allocated).coerceAtLeast(0.0))
            val lineProfit = MoneyFormat.round2(netLineRevenue - raw.lineCost)

            ComputedSaleLine(
                productId = raw.draft.productId,
                productName = raw.draft.productName,
                productCode = raw.draft.productCode,
                unit = raw.draft.unit,
                quantity = raw.draft.quantity,
                unitCost = raw.draft.unitCost,
                unitSalePrice = raw.draft.unitSalePrice,
                discountPercent = raw.draft.discountPercent.coerceIn(0.0, 100.0),
                discountFixed = raw.draft.discountFixed.coerceAtLeast(0.0),
                lineSubtotal = raw.lineSubtotal,
                lineDiscountTotal = raw.lineDiscountTotal,
                lineTotal = raw.lineTotal,
                allocatedInvoiceDiscount = allocated,
                netLineRevenue = netLineRevenue,
                lineCost = raw.lineCost,
                lineProfit = lineProfit
            )
        }

        val profit = MoneyFormat.round2(totalAmount - totalCost)
        return ComputedSaleTotals(
            lines = computedLines,
            subtotal = subtotal,
            lineDiscountsTotal = lineDiscountsTotal,
            afterLineDiscounts = afterLineDiscounts,
            invoiceDiscountPercent = safeInvPct,
            invoiceDiscountFixed = safeInvFixed,
            invoiceDiscountTotal = invoiceDiscountTotal,
            totalDiscount = totalDiscount,
            totalAmount = totalAmount,
            totalCost = totalCost,
            profit = profit
        )
    }

    /**
     * Builds the complete 9-metric financial summary + per-product breakdown + daily/monthly/yearly profit buckets.
     */
    fun buildFinancialSummary(
        products: List<ProductEntity>,
        allSales: List<SaleInvoiceEntity>,
        allSaleItems: List<SaleItemEntity>,
        allPurchases: List<PurchaseInvoiceEntity>,
        allExpenses: List<ExpenseEntity>,
        range: DateRange
    ): FinancialSummary {
        val salesInPeriod = allSales.filter { range.contains(it.createdAt) }
        val saleIdsInPeriod = salesInPeriod.map { it.id }.toHashSet()
        val saleTimeById = salesInPeriod.associate { it.id to it.createdAt }
        val saleItemsInPeriod = allSaleItems.filter { it.saleInvoiceId in saleIdsInPeriod }
        val purchasesInPeriod = allPurchases.filter { range.contains(it.createdAt) }
        val expensesInPeriod = allExpenses.filter { range.contains(it.createdAt) }

        val totalSales = MoneyFormat.round2(salesInPeriod.sumOf { it.totalAmount })
        val totalPurchases = MoneyFormat.round2(purchasesInPeriod.sumOf { it.totalAmount })
        val totalCostOfGoodsSold = MoneyFormat.round2(salesInPeriod.sumOf { it.totalCost })

        // Compute gross profit & total losses from exact sale line items
        var grossProfit = 0.0
        var totalLosses = 0.0
        val lossSaleItems = mutableListOf<SaleItemEntity>()
        saleItemsInPeriod.forEach { item ->
            if (item.lineProfit >= 0.0) {
                grossProfit += item.lineProfit
            } else {
                totalLosses += abs(item.lineProfit)
                lossSaleItems.add(item)
            }
        }
        grossProfit = MoneyFormat.round2(grossProfit)
        totalLosses = MoneyFormat.round2(totalLosses)

        val netSalesProfit = MoneyFormat.round2(totalSales - totalCostOfGoodsSold)
        val totalExpenses = MoneyFormat.round2(expensesInPeriod.sumOf { it.amount })
        val netProfit = MoneyFormat.round2(netSalesProfit - totalExpenses)
        val totalDiscounts = MoneyFormat.round2(salesInPeriod.sumOf { it.totalDiscount })
        val totalCollected = MoneyFormat.round2(salesInPeriod.sumOf { it.paidAmount })
        val totalCustomerReceivables = MoneyFormat.round2(salesInPeriod.sumOf { it.remainingAmount })
        val totalSupplierPayables = MoneyFormat.round2(purchasesInPeriod.sumOf { it.remainingAmount })

        val totalInventoryValueAtCost = MoneyFormat.round2(
            products.sumOf { it.quantity.coerceAtLeast(0.0) * it.purchasePrice.coerceAtLeast(0.0) }
        )
        val totalInventoryValueAtSale = MoneyFormat.round2(
            products.sumOf {
                val effectivePrice = calculatePriceAfterDiscount(it.salePrice, it.discountPercent)
                it.quantity.coerceAtLeast(0.0) * effectivePrice
            }
        )
        val lowStockCount = products.count { it.quantity <= it.minStockAlert }

        // Per-product profit & loss breakdown
        val productStats = saleItemsInPeriod
            .groupBy { if (it.productId > 0L) it.productId.toString() else it.productName }
            .map { (_, items) ->
                val sample = items.first()
                val soldQty = MoneyFormat.round2(items.sumOf { it.quantity })
                val rev = MoneyFormat.round2(items.sumOf { it.netLineRevenue })
                val cost = MoneyFormat.round2(items.sumOf { it.lineCost })
                val disc = MoneyFormat.round2(items.sumOf { it.lineDiscountTotal + it.allocatedInvoiceDiscount })
                val net = MoneyFormat.round2(items.sumOf { it.lineProfit })
                val lossLines = items.filter { it.lineProfit < 0.0 }
                val lossAmt = MoneyFormat.round2(lossLines.sumOf { abs(it.lineProfit) })
                ProductProfitStats(
                    productId = sample.productId,
                    productName = sample.productName,
                    productCode = sample.productCode,
                    unit = sample.unit,
                    totalQuantitySold = soldQty,
                    totalRevenue = rev,
                    totalCost = cost,
                    totalDiscount = disc,
                    netProfit = net,
                    lossAmount = lossAmt,
                    soldAtLossCount = lossLines.size
                )
            }
            .sortedByDescending { it.netProfit }

        val topProfitableProduct = productStats.firstOrNull { it.netProfit > 0.0 }
        val lossProducts = productStats.filter { it.netProfit < 0.0 || it.soldAtLossCount > 0 }
            .sortedBy { it.netProfit }

        // Daily, Monthly, Yearly buckets
        val dailyStats = buildBuckets(
            sales = salesInPeriod,
            saleItems = saleItemsInPeriod,
            saleTimeById = saleTimeById,
            expenses = expensesInPeriod,
            keyFn = { CairoTime.formatDayKey(it) },
            labelFn = { CairoTime.formatShortDate(it) }
        )
        val monthlyStats = buildBuckets(
            sales = salesInPeriod,
            saleItems = saleItemsInPeriod,
            saleTimeById = saleTimeById,
            expenses = expensesInPeriod,
            keyFn = { CairoTime.formatMonthKey(it) },
            labelFn = { CairoTime.formatMonthLabel(it) }
        )
        val yearlyStats = buildBuckets(
            sales = salesInPeriod,
            saleItems = saleItemsInPeriod,
            saleTimeById = saleTimeById,
            expenses = expensesInPeriod,
            keyFn = { CairoTime.formatYearKey(it) },
            labelFn = { CairoTime.formatYearKey(it) }
        )

        return FinancialSummary(
            totalSales = totalSales,
            totalPurchases = totalPurchases,
            totalCostOfGoodsSold = totalCostOfGoodsSold,
            grossProfit = grossProfit,
            totalLosses = totalLosses,
            netSalesProfit = netSalesProfit,
            totalExpenses = totalExpenses,
            netProfit = netProfit,
            totalDiscounts = totalDiscounts,
            totalCollected = totalCollected,
            totalCustomerReceivables = totalCustomerReceivables,
            totalSupplierPayables = totalSupplierPayables,
            totalInventoryValueAtCost = totalInventoryValueAtCost,
            totalInventoryValueAtSale = totalInventoryValueAtSale,
            salesCount = salesInPeriod.size,
            purchasesCount = purchasesInPeriod.size,
            productCount = products.size,
            lowStockCount = lowStockCount,
            productStats = productStats,
            topProfitableProduct = topProfitableProduct,
            lossProducts = lossProducts,
            lossSaleItems = lossSaleItems,
            dailyStats = dailyStats,
            monthlyStats = monthlyStats,
            yearlyStats = yearlyStats
        )
    }

    private fun buildBuckets(
        sales: List<SaleInvoiceEntity>,
        saleItems: List<SaleItemEntity>,
        saleTimeById: Map<Long, Long>,
        expenses: List<ExpenseEntity>,
        keyFn: (Long) -> String,
        labelFn: (Long) -> String
    ): List<TimeBucketStat> {
        val labelByKey = mutableMapOf<String, String>()
        val salesByKey = mutableMapOf<String, Double>()
        val costByKey = mutableMapOf<String, Double>()
        val expByKey = mutableMapOf<String, Double>()
        val grossByKey = mutableMapOf<String, Double>()
        val lossByKey = mutableMapOf<String, Double>()

        sales.forEach { s ->
            val key = keyFn(s.createdAt)
            labelByKey.putIfAbsent(key, labelFn(s.createdAt))
            salesByKey[key] = (salesByKey[key] ?: 0.0) + s.totalAmount
            costByKey[key] = (costByKey[key] ?: 0.0) + s.totalCost
        }

        saleItems.forEach { item ->
            val ts = saleTimeById[item.saleInvoiceId] ?: return@forEach
            val key = keyFn(ts)
            if (item.lineProfit >= 0.0) {
                grossByKey[key] = (grossByKey[key] ?: 0.0) + item.lineProfit
            } else {
                lossByKey[key] = (lossByKey[key] ?: 0.0) + abs(item.lineProfit)
            }
        }

        expenses.forEach { e ->
            val key = keyFn(e.createdAt)
            labelByKey.putIfAbsent(key, labelFn(e.createdAt))
            expByKey[key] = (expByKey[key] ?: 0.0) + e.amount
        }

        return labelByKey.keys.sorted().map { key ->
            val salesAmt = MoneyFormat.round2(salesByKey[key] ?: 0.0)
            val costAmt = MoneyFormat.round2(costByKey[key] ?: 0.0)
            val expAmt = MoneyFormat.round2(expByKey[key] ?: 0.0)
            val grossAmt = MoneyFormat.round2(grossByKey[key] ?: 0.0)
            val lossAmt = MoneyFormat.round2(lossByKey[key] ?: 0.0)
            val net = MoneyFormat.round2((salesAmt - costAmt) - expAmt)
            TimeBucketStat(
                key = key,
                label = labelByKey[key] ?: key,
                sales = salesAmt,
                cost = costAmt,
                expenses = expAmt,
                grossProfit = grossAmt,
                totalLosses = lossAmt,
                netProfit = net
            )
        }
    }
}
