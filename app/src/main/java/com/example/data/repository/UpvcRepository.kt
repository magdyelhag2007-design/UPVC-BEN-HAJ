package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.core.AccountingEngine
import com.example.core.CairoTime
import com.example.core.DraftSaleLine
import com.example.core.MoneyFormat
import com.example.data.local.ActivityLogEntity
import com.example.data.local.AppDatabase
import com.example.data.local.ExpenseEntity
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseInvoiceEntity
import com.example.data.local.PurchaseInvoiceWithItems
import com.example.data.local.PurchaseItemEntity
import com.example.data.local.SaleInvoiceEntity
import com.example.data.local.SaleInvoiceWithItems
import com.example.data.local.SaleItemEntity
import kotlinx.coroutines.flow.Flow
import java.util.Locale

data class DraftPurchaseLine(
    val productId: Long,
    val productName: String,
    val productCode: String,
    val unit: String,
    val quantity: Double,
    val unitPurchasePrice: Double
)

data class BackupPayload(
    val version: Int = 1,
    val exportedAt: Long,
    val products: List<ProductEntity>,
    val saleInvoices: List<SaleInvoiceEntity>,
    val saleItems: List<SaleItemEntity>,
    val purchaseInvoices: List<PurchaseInvoiceEntity>,
    val purchaseItems: List<PurchaseItemEntity>,
    val expenses: List<ExpenseEntity>,
    val activityLogs: List<ActivityLogEntity>
)

class ShopPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("upvc_ben_haj_prefs", Context.MODE_PRIVATE)

    var companyName: String
        get() = prefs.getString("company_name", "UPVC BEN HAJ") ?: "UPVC BEN HAJ"
        set(value) = prefs.edit().putString("company_name", value.trim().ifEmpty { "UPVC BEN HAJ" }).apply()

    var companyPhone: String
        get() = prefs.getString("company_phone", "") ?: ""
        set(value) = prefs.edit().putString("company_phone", value.trim()).apply()

    var companyAddress: String
        get() = prefs.getString("company_address", "") ?: ""
        set(value) = prefs.edit().putString("company_address", value.trim()).apply()

    var defaultLowStockThreshold: Double
        get() = prefs.getFloat("low_stock_threshold", 5f).toDouble()
        set(value) = prefs.edit().putFloat("low_stock_threshold", value.toFloat().coerceAtLeast(0f)).apply()
}

class UpvcRepository(private val db: AppDatabase) {

    val products: Flow<List<ProductEntity>> = db.productDao().observeAll()
    val saleInvoices: Flow<List<SaleInvoiceEntity>> = db.saleDao().observeAllInvoices()
    val saleInvoicesWithItems: Flow<List<SaleInvoiceWithItems>> = db.saleDao().observeAllInvoicesWithItems()
    val saleItems: Flow<List<SaleItemEntity>> = db.saleDao().observeAllItems()
    val purchaseInvoices: Flow<List<PurchaseInvoiceEntity>> = db.purchaseDao().observeAllInvoices()
    val purchaseInvoicesWithItems: Flow<List<PurchaseInvoiceWithItems>> = db.purchaseDao().observeAllInvoicesWithItems()
    val expenses: Flow<List<ExpenseEntity>> = db.expenseDao().observeAll()
    val activityLogs: Flow<List<ActivityLogEntity>> = db.activityLogDao().observeRecent()

    fun observeProductById(id: Long): Flow<ProductEntity?> = db.productDao().observeById(id)
    fun observeSaleInvoiceWithItems(id: Long): Flow<SaleInvoiceWithItems?> = db.saleDao().observeInvoiceWithItems(id)
    fun observePurchaseInvoiceWithItems(id: Long): Flow<PurchaseInvoiceWithItems?> = db.purchaseDao().observeInvoiceWithItems(id)

    suspend fun saveProduct(product: ProductEntity): Long = db.withTransaction {
        val now = CairoTime.nowMillis()
        val isNew = product.id == 0L
        val sanitized = product.copy(
            name = product.name.trim(),
            code = product.code.trim(),
            category = product.category.trim().ifEmpty { "أخرى" },
            purchasePrice = MoneyFormat.round2(product.purchasePrice.coerceAtLeast(0.0)),
            salePrice = MoneyFormat.round2(product.salePrice.coerceAtLeast(0.0)),
            quantity = MoneyFormat.round2(product.quantity.coerceAtLeast(0.0)),
            unit = product.unit.trim().ifEmpty { "قطعة" },
            discountPercent = MoneyFormat.round2(product.discountPercent.coerceIn(0.0, 100.0)),
            minStockAlert = MoneyFormat.round2(product.minStockAlert.coerceAtLeast(0.0)),
            notes = product.notes.trim(),
            createdAt = if (isNew) now else product.createdAt,
            updatedAt = now
        )
        val id = db.productDao().insert(sanitized)
        db.activityLogDao().insert(
            ActivityLogEntity(
                type = if (isNew) "PRODUCT_ADD" else "PRODUCT_EDIT",
                title = if (isNew) "إضافة صنف: ${sanitized.name}" else "تعديل صنف: ${sanitized.name}",
                subtitle = "الكمية: ${MoneyFormat.formatNumber(sanitized.quantity)} ${sanitized.unit} • بيع: ${MoneyFormat.formatCompact(sanitized.salePrice)}",
                amount = sanitized.salePrice,
                timestamp = now
            )
        )
        id
    }

    suspend fun updateProductDiscount(productId: Long, newDiscountPercent: Double) = db.withTransaction {
        val existing = db.productDao().getById(productId) ?: return@withTransaction
        val now = CairoTime.nowMillis()
        val safePct = MoneyFormat.round2(newDiscountPercent.coerceIn(0.0, 100.0))
        db.productDao().update(existing.copy(discountPercent = safePct, updatedAt = now))
        db.activityLogDao().insert(
            ActivityLogEntity(
                type = "PRODUCT_EDIT",
                title = "تحديث خصم: ${existing.name}",
                subtitle = "نسبة الخصم الجديدة: ${MoneyFormat.formatPercent(safePct)}",
                amount = AccountingEngine.calculatePriceAfterDiscount(existing.salePrice, safePct),
                timestamp = now
            )
        )
    }

    suspend fun deleteProduct(product: ProductEntity) = db.withTransaction {
        db.productDao().delete(product)
        db.activityLogDao().insert(
            ActivityLogEntity(
                type = "PRODUCT_EDIT",
                title = "حذف صنف: ${product.name}",
                subtitle = "كود: ${product.code.ifEmpty { "-" }}",
                amount = null,
                timestamp = CairoTime.nowMillis()
            )
        )
    }

    suspend fun createSaleInvoice(
        customerName: String,
        customerPhone: String,
        draftLines: List<DraftSaleLine>,
        invoiceDiscountPercent: Double,
        invoiceDiscountFixed: Double,
        paidAmount: Double,
        notes: String,
        timestamp: Long = CairoTime.nowMillis()
    ): Result<Long> = runCatching {
        require(draftLines.isNotEmpty()) { "أضف صنفاً واحداً على الأقل إلى الفاتورة" }
        db.withTransaction {
            // Re-read authoritative stock and cost from Room inside transaction
            val verifiedLines = draftLines.map { line ->
                require(line.quantity > 0.0) { "الكمية يجب أن تكون أكبر من صفر للصنف: ${line.productName}" }
                val dbProduct = db.productDao().getById(line.productId)
                    ?: throw IllegalStateException("الصنف غير موجود في المخزون: ${line.productName}")
                require(dbProduct.quantity + 0.0001 >= line.quantity) {
                    "الكمية المتوفرة غير كافية للصنف ${dbProduct.name} (المتوفر: ${MoneyFormat.formatNumber(dbProduct.quantity)} ${dbProduct.unit})"
                }
                line.copy(
                    productName = dbProduct.name,
                    productCode = dbProduct.code,
                    unit = dbProduct.unit,
                    availableStock = dbProduct.quantity,
                    unitCost = dbProduct.purchasePrice
                )
            }

            // Deduct stock grouped by product (handles same product added twice in one invoice!)
            val qtyByProductId = verifiedLines.groupBy { it.productId }
                .mapValues { (_, list) -> list.sumOf { it.quantity } }
            for ((prodId, totalSoldQty) in qtyByProductId) {
                val p = db.productDao().getById(prodId)!!
                require(p.quantity + 0.0001 >= totalSoldQty) {
                    "إجمالي الكمية المطلوبة يتجاوز المتوفر للصنف ${p.name} (المتوفر: ${MoneyFormat.formatNumber(p.quantity)} ${p.unit})"
                }
                val newQty = MoneyFormat.round2((p.quantity - totalSoldQty).coerceAtLeast(0.0))
                db.productDao().update(p.copy(quantity = newQty, updatedAt = timestamp))
            }

            val totals = AccountingEngine.computeSaleTotals(
                draftLines = verifiedLines,
                invoiceDiscountPercent = invoiceDiscountPercent,
                invoiceDiscountFixed = invoiceDiscountFixed
            )

            val dayCount = db.saleDao().countInRange(
                CairoTime.startOfDay(timestamp),
                CairoTime.endOfDay(timestamp)
            )
            val invNum = "SAL-${CairoTime.formatCompactInvoiceDate(timestamp)}-${String.format(Locale.US, "%03d", dayCount + 1)}"
            val safePaid = MoneyFormat.round2(paidAmount.coerceIn(0.0, totals.totalAmount))
            val remaining = MoneyFormat.round2((totals.totalAmount - safePaid).coerceAtLeast(0.0))

            val invoiceId = db.saleDao().insertInvoice(
                SaleInvoiceEntity(
                    invoiceNumber = invNum,
                    customerName = customerName.trim().ifEmpty { "عميل نقدي" },
                    customerPhone = customerPhone.trim(),
                    subtotal = totals.subtotal,
                    lineDiscountsTotal = totals.lineDiscountsTotal,
                    invoiceDiscountPercent = totals.invoiceDiscountPercent,
                    invoiceDiscountFixed = totals.invoiceDiscountFixed,
                    invoiceDiscountTotal = totals.invoiceDiscountTotal,
                    totalDiscount = totals.totalDiscount,
                    totalAmount = totals.totalAmount,
                    totalCost = totals.totalCost,
                    profit = totals.profit,
                    paidAmount = safePaid,
                    remainingAmount = remaining,
                    notes = notes.trim(),
                    createdAt = timestamp
                )
            )

            val entities = totals.lines.map { c ->
                SaleItemEntity(
                    saleInvoiceId = invoiceId,
                    productId = c.productId,
                    productName = c.productName,
                    productCode = c.productCode,
                    unit = c.unit,
                    quantity = c.quantity,
                    unitCost = c.unitCost,
                    unitSalePrice = c.unitSalePrice,
                    discountPercent = c.discountPercent,
                    discountFixed = c.discountFixed,
                    lineSubtotal = c.lineSubtotal,
                    lineDiscountTotal = c.lineDiscountTotal,
                    lineTotal = c.lineTotal,
                    allocatedInvoiceDiscount = c.allocatedInvoiceDiscount,
                    netLineRevenue = c.netLineRevenue,
                    lineCost = c.lineCost,
                    lineProfit = c.lineProfit
                )
            }
            db.saleDao().insertItems(entities)

            db.activityLogDao().insert(
                ActivityLogEntity(
                    type = "SALE",
                    title = "فاتورة بيع $invNum",
                    subtitle = "${customerName.trim().ifEmpty { "عميل نقدي" }} • ${if (totals.profit >= 0) "ربح" else "خسارة"}: ${MoneyFormat.formatCompact(totals.profit)}",
                    amount = totals.totalAmount,
                    timestamp = timestamp
                )
            )
            invoiceId
        }
    }

    suspend fun recordSalePayment(invoiceId: Long, additionalPaid: Double) = db.withTransaction {
        val inv = db.saleDao().getInvoiceWithItems(invoiceId)?.invoice ?: return@withTransaction
        if (additionalPaid <= 0.0) return@withTransaction
        val newPaid = MoneyFormat.round2((inv.paidAmount + additionalPaid).coerceAtMost(inv.totalAmount))
        val added = MoneyFormat.round2(newPaid - inv.paidAmount)
        if (added <= 0.0) return@withTransaction
        val newRemaining = MoneyFormat.round2((inv.totalAmount - newPaid).coerceAtLeast(0.0))
        db.saleDao().updateInvoice(inv.copy(paidAmount = newPaid, remainingAmount = newRemaining))
        db.activityLogDao().insert(
            ActivityLogEntity(
                type = "PAYMENT",
                title = "تحصيل دفعة • ${inv.invoiceNumber}",
                subtitle = "${inv.customerName} • المتبقي: ${MoneyFormat.formatCompact(newRemaining)}",
                amount = added,
                timestamp = CairoTime.nowMillis()
            )
        )
    }

    suspend fun deleteSaleInvoiceAndRestoreStock(invoiceId: Long) = db.withTransaction {
        val data = db.saleDao().getInvoiceWithItems(invoiceId) ?: return@withTransaction
        val now = CairoTime.nowMillis()
        for (item in data.items) {
            val product = db.productDao().getById(item.productId) ?: continue
            val restoredQty = MoneyFormat.round2(product.quantity + item.quantity)
            db.productDao().update(product.copy(quantity = restoredQty, updatedAt = now))
        }
        db.saleDao().deleteInvoiceById(invoiceId)
        db.activityLogDao().insert(
            ActivityLogEntity(
                type = "SALE",
                title = "حذف فاتورة بيع ${data.invoice.invoiceNumber}",
                subtitle = "تم استرجاع الكميات إلى المخزون تلقائياً",
                amount = -data.invoice.totalAmount,
                timestamp = now
            )
        )
    }

    suspend fun createPurchaseInvoice(
        supplierName: String,
        supplierPhone: String,
        lines: List<DraftPurchaseLine>,
        paidAmount: Double,
        notes: String,
        timestamp: Long = CairoTime.nowMillis()
    ): Result<Long> = runCatching {
        require(lines.isNotEmpty()) { "أضف صنفاً واحداً على الأقل إلى فاتورة الشراء" }
        db.withTransaction {
            val totalAmount = MoneyFormat.round2(
                lines.sumOf {
                    require(it.quantity > 0.0) { "الكمية يجب أن تكون أكبر من صفر" }
                    require(it.unitPurchasePrice >= 0.0) { "سعر الشراء غير صحيح" }
                    MoneyFormat.round2(it.quantity * it.unitPurchasePrice)
                }
            )
            val safePaid = MoneyFormat.round2(paidAmount.coerceIn(0.0, totalAmount))
            val remaining = MoneyFormat.round2((totalAmount - safePaid).coerceAtLeast(0.0))

            val dayCount = db.purchaseDao().countInRange(
                CairoTime.startOfDay(timestamp),
                CairoTime.endOfDay(timestamp)
            )
            val invNum = "PUR-${CairoTime.formatCompactInvoiceDate(timestamp)}-${String.format(Locale.US, "%03d", dayCount + 1)}"

            // Update stock & weighted average purchase price
            val verifiedEntities = mutableListOf<PurchaseItemEntity>()
            val invoiceId = db.purchaseDao().insertInvoice(
                PurchaseInvoiceEntity(
                    invoiceNumber = invNum,
                    supplierName = supplierName.trim().ifEmpty { "مورد عام" },
                    supplierPhone = supplierPhone.trim(),
                    totalAmount = totalAmount,
                    paidAmount = safePaid,
                    remainingAmount = remaining,
                    notes = notes.trim(),
                    createdAt = timestamp
                )
            )

            for (line in lines) {
                val product = db.productDao().getById(line.productId)
                    ?: throw IllegalStateException("الصنف غير موجود: ${line.productName}")
                val avgCost = AccountingEngine.calculateWeightedAverageCost(
                    existingQty = product.quantity,
                    existingUnitCost = product.purchasePrice,
                    purchasedQty = line.quantity,
                    purchasedUnitCost = line.unitPurchasePrice
                )
                val newQty = MoneyFormat.round2(product.quantity + line.quantity)
                db.productDao().update(
                    product.copy(
                        quantity = newQty,
                        purchasePrice = avgCost,
                        updatedAt = timestamp
                    )
                )
                verifiedEntities.add(
                    PurchaseItemEntity(
                        purchaseInvoiceId = invoiceId,
                        productId = product.id,
                        productName = product.name,
                        productCode = product.code,
                        unit = product.unit,
                        quantity = line.quantity,
                        unitPurchasePrice = MoneyFormat.round2(line.unitPurchasePrice),
                        lineTotal = MoneyFormat.round2(line.quantity * line.unitPurchasePrice)
                    )
                )
            }
            db.purchaseDao().insertItems(verifiedEntities)

            db.activityLogDao().insert(
                ActivityLogEntity(
                    type = "PURCHASE",
                    title = "فاتورة شراء $invNum",
                    subtitle = "${supplierName.trim().ifEmpty { "مورد عام" }} • ${lines.size} صنف",
                    amount = totalAmount,
                    timestamp = timestamp
                )
            )
            invoiceId
        }
    }

    suspend fun recordPurchasePayment(invoiceId: Long, additionalPaid: Double) = db.withTransaction {
        val inv = db.purchaseDao().getInvoiceWithItems(invoiceId)?.invoice ?: return@withTransaction
        if (additionalPaid <= 0.0) return@withTransaction
        val newPaid = MoneyFormat.round2((inv.paidAmount + additionalPaid).coerceAtMost(inv.totalAmount))
        val added = MoneyFormat.round2(newPaid - inv.paidAmount)
        if (added <= 0.0) return@withTransaction
        val newRemaining = MoneyFormat.round2((inv.totalAmount - newPaid).coerceAtLeast(0.0))
        db.purchaseDao().updateInvoice(inv.copy(paidAmount = newPaid, remainingAmount = newRemaining))
        db.activityLogDao().insert(
            ActivityLogEntity(
                type = "PAYMENT",
                title = "سداد لمورد • ${inv.invoiceNumber}",
                subtitle = "${inv.supplierName} • المتبقي: ${MoneyFormat.formatCompact(newRemaining)}",
                amount = added,
                timestamp = CairoTime.nowMillis()
            )
        )
    }

    suspend fun deletePurchaseInvoiceAndRevertStock(invoiceId: Long) = db.withTransaction {
        val data = db.purchaseDao().getInvoiceWithItems(invoiceId) ?: return@withTransaction
        val now = CairoTime.nowMillis()
        for (item in data.items) {
            val product = db.productDao().getById(item.productId) ?: continue
            val newQty = MoneyFormat.round2((product.quantity - item.quantity).coerceAtLeast(0.0))
            db.productDao().update(product.copy(quantity = newQty, updatedAt = now))
        }
        db.purchaseDao().deleteInvoiceById(invoiceId)
        db.activityLogDao().insert(
            ActivityLogEntity(
                type = "PURCHASE",
                title = "حذف فاتورة شراء ${data.invoice.invoiceNumber}",
                subtitle = "تم خصم الكميات من المخزون تلقائياً",
                amount = -data.invoice.totalAmount,
                timestamp = now
            )
        )
    }

    suspend fun saveExpense(expense: ExpenseEntity): Long = db.withTransaction {
        val isNew = expense.id == 0L
        val now = if (expense.createdAt > 0L) expense.createdAt else CairoTime.nowMillis()
        val sanitized = expense.copy(
            title = expense.title.trim(),
            category = expense.category.trim().ifEmpty { "مصروفات أخرى" },
            amount = MoneyFormat.round2(expense.amount.coerceAtLeast(0.0)),
            notes = expense.notes.trim(),
            createdAt = now
        )
        val id = db.expenseDao().insert(sanitized)
        db.activityLogDao().insert(
            ActivityLogEntity(
                type = "EXPENSE",
                title = if (isNew) "مصروف: ${sanitized.title}" else "تعديل مصروف: ${sanitized.title}",
                subtitle = sanitized.category,
                amount = sanitized.amount,
                timestamp = CairoTime.nowMillis()
            )
        )
        id
    }

    suspend fun deleteExpense(expense: ExpenseEntity) = db.withTransaction {
        db.expenseDao().delete(expense)
    }

    suspend fun exportBackupPayload(): BackupPayload = db.withTransaction {
        BackupPayload(
            version = 1,
            exportedAt = CairoTime.nowMillis(),
            products = db.productDao().getAllOnce(),
            saleInvoices = db.saleDao().getAllInvoicesOnce(),
            saleItems = db.saleDao().getAllItemsOnce(),
            purchaseInvoices = db.purchaseDao().getAllInvoicesOnce(),
            purchaseItems = db.purchaseDao().getAllItemsOnce(),
            expenses = db.expenseDao().getAllOnce(),
            activityLogs = db.activityLogDao().getAllOnce()
        )
    }

    suspend fun restoreBackupPayload(payload: BackupPayload) = db.withTransaction {
        db.saleDao().deleteAllItems()
        db.saleDao().deleteAllInvoices()
        db.purchaseDao().deleteAllItems()
        db.purchaseDao().deleteAllInvoices()
        db.expenseDao().deleteAll()
        db.productDao().deleteAll()
        db.activityLogDao().deleteAll()

        if (payload.products.isNotEmpty()) db.productDao().insertAll(payload.products)
        if (payload.saleInvoices.isNotEmpty()) db.saleDao().insertInvoices(payload.saleInvoices)
        if (payload.saleItems.isNotEmpty()) db.saleDao().insertItems(payload.saleItems)
        if (payload.purchaseInvoices.isNotEmpty()) db.purchaseDao().insertInvoices(payload.purchaseInvoices)
        if (payload.purchaseItems.isNotEmpty()) db.purchaseDao().insertItems(payload.purchaseItems)
        if (payload.expenses.isNotEmpty()) db.expenseDao().insertAll(payload.expenses)
        if (payload.activityLogs.isNotEmpty()) db.activityLogDao().insertAll(payload.activityLogs)

        db.activityLogDao().insert(
            ActivityLogEntity(
                type = "BACKUP",
                title = "تمت استعادة نسخة احتياطية",
                subtitle = "${payload.products.size} صنف • ${payload.saleInvoices.size} فاتورة بيع",
                amount = null,
                timestamp = CairoTime.nowMillis()
            )
        )
    }
}
