package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.ActivityLogEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseInvoiceEntity
import com.example.data.local.PurchaseInvoiceWithItems
import com.example.data.local.PurchaseItemEntity
import com.example.data.local.SaleInvoiceEntity
import com.example.data.local.SaleInvoiceWithItems
import com.example.data.local.SaleItemEntity
import com.example.data.repository.BackupPayload
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream

enum class ReportType(val titleAr: String, val fileSlug: String) {
    SALES("تقرير المبيعات والفواتير", "sales"),
    PURCHASES("تقرير المشتريات والموردين", "purchases"),
    PROFIT_LOSS("تقرير الأرباح والخسائر", "profit_loss"),
    INVENTORY("تقرير المخزون والتسعير", "inventory"),
    EXPENSES("تقرير المصروفات", "expenses")
}

object BackupJsonCodec {
    fun encode(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("app", "UPVC BEN HAJ")
        root.put("version", payload.version)
        root.put("exportedAt", payload.exportedAt)

        root.put("products", JSONArray().apply {
            payload.products.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("code", p.code)
                    put("category", p.category)
                    put("purchasePrice", p.purchasePrice)
                    put("salePrice", p.salePrice)
                    put("quantity", p.quantity)
                    put("unit", p.unit)
                    put("discountPercent", p.discountPercent)
                    put("minStockAlert", p.minStockAlert)
                    put("notes", p.notes)
                    put("createdAt", p.createdAt)
                    put("updatedAt", p.updatedAt)
                })
            }
        })

        root.put("saleInvoices", JSONArray().apply {
            payload.saleInvoices.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("invoiceNumber", s.invoiceNumber)
                    put("customerName", s.customerName)
                    put("customerPhone", s.customerPhone)
                    put("subtotal", s.subtotal)
                    put("lineDiscountsTotal", s.lineDiscountsTotal)
                    put("invoiceDiscountPercent", s.invoiceDiscountPercent)
                    put("invoiceDiscountFixed", s.invoiceDiscountFixed)
                    put("invoiceDiscountTotal", s.invoiceDiscountTotal)
                    put("totalDiscount", s.totalDiscount)
                    put("totalAmount", s.totalAmount)
                    put("totalCost", s.totalCost)
                    put("profit", s.profit)
                    put("paidAmount", s.paidAmount)
                    put("remainingAmount", s.remainingAmount)
                    put("notes", s.notes)
                    put("createdAt", s.createdAt)
                })
            }
        })

        root.put("saleItems", JSONArray().apply {
            payload.saleItems.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("saleInvoiceId", item.saleInvoiceId)
                    put("productId", item.productId)
                    put("productName", item.productName)
                    put("productCode", item.productCode)
                    put("unit", item.unit)
                    put("quantity", item.quantity)
                    put("unitCost", item.unitCost)
                    put("unitSalePrice", item.unitSalePrice)
                    put("discountPercent", item.discountPercent)
                    put("discountFixed", item.discountFixed)
                    put("lineSubtotal", item.lineSubtotal)
                    put("lineDiscountTotal", item.lineDiscountTotal)
                    put("lineTotal", item.lineTotal)
                    put("allocatedInvoiceDiscount", item.allocatedInvoiceDiscount)
                    put("netLineRevenue", item.netLineRevenue)
                    put("lineCost", item.lineCost)
                    put("lineProfit", item.lineProfit)
                })
            }
        })

        root.put("purchaseInvoices", JSONArray().apply {
            payload.purchaseInvoices.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("invoiceNumber", p.invoiceNumber)
                    put("supplierName", p.supplierName)
                    put("supplierPhone", p.supplierPhone)
                    put("totalAmount", p.totalAmount)
                    put("paidAmount", p.paidAmount)
                    put("remainingAmount", p.remainingAmount)
                    put("notes", p.notes)
                    put("createdAt", p.createdAt)
                })
            }
        })

        root.put("purchaseItems", JSONArray().apply {
            payload.purchaseItems.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("purchaseInvoiceId", item.purchaseInvoiceId)
                    put("productId", item.productId)
                    put("productName", item.productName)
                    put("productCode", item.productCode)
                    put("unit", item.unit)
                    put("quantity", item.quantity)
                    put("unitPurchasePrice", item.unitPurchasePrice)
                    put("lineTotal", item.lineTotal)
                })
            }
        })

        root.put("expenses", JSONArray().apply {
            payload.expenses.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("title", e.title)
                    put("category", e.category)
                    put("amount", e.amount)
                    put("notes", e.notes)
                    put("createdAt", e.createdAt)
                })
            }
        })

        root.put("activityLogs", JSONArray().apply {
            payload.activityLogs.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("type", l.type)
                    put("title", l.title)
                    put("subtitle", l.subtitle)
                    if (l.amount != null) put("amount", l.amount) else put("amount", JSONObject.NULL)
                    put("timestamp", l.timestamp)
                })
            }
        })

        return root.toString(2)
    }

    fun decode(jsonText: String): Result<BackupPayload> = runCatching {
        val root = JSONObject(jsonText)
        require(root.has("products") || root.has("saleInvoices")) {
            "ملف النسخة الاحتياطية غير صالح أو لا يخص تطبيق UPVC BEN HAJ"
        }

        val products = mutableListOf<ProductEntity>()
        root.optJSONArray("products")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                products.add(
                    ProductEntity(
                        id = o.optLong("id", 0L),
                        name = o.getString("name"),
                        code = o.optString("code", ""),
                        category = o.optString("category", "أخرى"),
                        purchasePrice = o.optDouble("purchasePrice", 0.0),
                        salePrice = o.optDouble("salePrice", 0.0),
                        quantity = o.optDouble("quantity", 0.0),
                        unit = o.optString("unit", "قطعة"),
                        discountPercent = o.optDouble("discountPercent", 0.0),
                        minStockAlert = o.optDouble("minStockAlert", 5.0),
                        notes = o.optString("notes", ""),
                        createdAt = o.optLong("createdAt", CairoTime.nowMillis()),
                        updatedAt = o.optLong("updatedAt", CairoTime.nowMillis())
                    )
                )
            }
        }

        val saleInvoices = mutableListOf<SaleInvoiceEntity>()
        root.optJSONArray("saleInvoices")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                saleInvoices.add(
                    SaleInvoiceEntity(
                        id = o.optLong("id", 0L),
                        invoiceNumber = o.optString("invoiceNumber", ""),
                        customerName = o.optString("customerName", "عميل نقدي"),
                        customerPhone = o.optString("customerPhone", ""),
                        subtotal = o.optDouble("subtotal", 0.0),
                        lineDiscountsTotal = o.optDouble("lineDiscountsTotal", 0.0),
                        invoiceDiscountPercent = o.optDouble("invoiceDiscountPercent", 0.0),
                        invoiceDiscountFixed = o.optDouble("invoiceDiscountFixed", 0.0),
                        invoiceDiscountTotal = o.optDouble("invoiceDiscountTotal", 0.0),
                        totalDiscount = o.optDouble("totalDiscount", 0.0),
                        totalAmount = o.optDouble("totalAmount", 0.0),
                        totalCost = o.optDouble("totalCost", 0.0),
                        profit = o.optDouble("profit", 0.0),
                        paidAmount = o.optDouble("paidAmount", 0.0),
                        remainingAmount = o.optDouble("remainingAmount", 0.0),
                        notes = o.optString("notes", ""),
                        createdAt = o.optLong("createdAt", CairoTime.nowMillis())
                    )
                )
            }
        }

        val saleItems = mutableListOf<SaleItemEntity>()
        root.optJSONArray("saleItems")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                saleItems.add(
                    SaleItemEntity(
                        id = o.optLong("id", 0L),
                        saleInvoiceId = o.getLong("saleInvoiceId"),
                        productId = o.optLong("productId", 0L),
                        productName = o.optString("productName", ""),
                        productCode = o.optString("productCode", ""),
                        unit = o.optString("unit", "قطعة"),
                        quantity = o.optDouble("quantity", 0.0),
                        unitCost = o.optDouble("unitCost", 0.0),
                        unitSalePrice = o.optDouble("unitSalePrice", 0.0),
                        discountPercent = o.optDouble("discountPercent", 0.0),
                        discountFixed = o.optDouble("discountFixed", 0.0),
                        lineSubtotal = o.optDouble("lineSubtotal", 0.0),
                        lineDiscountTotal = o.optDouble("lineDiscountTotal", 0.0),
                        lineTotal = o.optDouble("lineTotal", 0.0),
                        allocatedInvoiceDiscount = o.optDouble("allocatedInvoiceDiscount", 0.0),
                        netLineRevenue = o.optDouble("netLineRevenue", 0.0),
                        lineCost = o.optDouble("lineCost", 0.0),
                        lineProfit = o.optDouble("lineProfit", 0.0)
                    )
                )
            }
        }

        val purchaseInvoices = mutableListOf<PurchaseInvoiceEntity>()
        root.optJSONArray("purchaseInvoices")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                purchaseInvoices.add(
                    PurchaseInvoiceEntity(
                        id = o.optLong("id", 0L),
                        invoiceNumber = o.optString("invoiceNumber", ""),
                        supplierName = o.optString("supplierName", "مورد عام"),
                        supplierPhone = o.optString("supplierPhone", ""),
                        totalAmount = o.optDouble("totalAmount", 0.0),
                        paidAmount = o.optDouble("paidAmount", 0.0),
                        remainingAmount = o.optDouble("remainingAmount", 0.0),
                        notes = o.optString("notes", ""),
                        createdAt = o.optLong("createdAt", CairoTime.nowMillis())
                    )
                )
            }
        }

        val purchaseItems = mutableListOf<PurchaseItemEntity>()
        root.optJSONArray("purchaseItems")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                purchaseItems.add(
                    PurchaseItemEntity(
                        id = o.optLong("id", 0L),
                        purchaseInvoiceId = o.getLong("purchaseInvoiceId"),
                        productId = o.optLong("productId", 0L),
                        productName = o.optString("productName", ""),
                        productCode = o.optString("productCode", ""),
                        unit = o.optString("unit", "قطعة"),
                        quantity = o.optDouble("quantity", 0.0),
                        unitPurchasePrice = o.optDouble("unitPurchasePrice", 0.0),
                        lineTotal = o.optDouble("lineTotal", 0.0)
                    )
                )
            }
        }

        val expenses = mutableListOf<ExpenseEntity>()
        root.optJSONArray("expenses")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                expenses.add(
                    ExpenseEntity(
                        id = o.optLong("id", 0L),
                        title = o.optString("title", ""),
                        category = o.optString("category", "مصروفات أخرى"),
                        amount = o.optDouble("amount", 0.0),
                        notes = o.optString("notes", ""),
                        createdAt = o.optLong("createdAt", CairoTime.nowMillis())
                    )
                )
            }
        }

        val logs = mutableListOf<ActivityLogEntity>()
        root.optJSONArray("activityLogs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                logs.add(
                    ActivityLogEntity(
                        id = o.optLong("id", 0L),
                        type = o.optString("type", ""),
                        title = o.optString("title", ""),
                        subtitle = o.optString("subtitle", ""),
                        amount = if (o.isNull("amount")) null else o.optDouble("amount"),
                        timestamp = o.optLong("timestamp", CairoTime.nowMillis())
                    )
                )
            }
        }

        BackupPayload(
            version = root.optInt("version", 1),
            exportedAt = root.optLong("exportedAt", CairoTime.nowMillis()),
            products = products,
            saleInvoices = saleInvoices,
            saleItems = saleItems,
            purchaseInvoices = purchaseInvoices,
            purchaseItems = purchaseItems,
            expenses = expenses,
            activityLogs = logs
        )
    }
}

object CsvExporter {
    private fun escape(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }

    fun buildCsv(
        type: ReportType,
        products: List<ProductEntity>,
        sales: List<SaleInvoiceEntity>,
        purchases: List<PurchaseInvoiceEntity>,
        expenses: List<ExpenseEntity>,
        summary: FinancialSummary
    ): String {
        val sb = StringBuilder()
        // UTF-8 BOM ensures Excel opens Arabic text cleanly without encoding glitches
        sb.append('\uFEFF')

        when (type) {
            ReportType.SALES -> {
                sb.appendLine("رقم الفاتورة,التاريخ والوقت (القاهرة),العميل,الهاتف,الإجمالي قبل الخصم,إجمالي الخصم,الصافي النهائي,التكلفة,الربح/الخسارة,المدفوع,المتبقي,ملاحظات")
                sales.forEach { s ->
                    sb.appendLine(
                        listOf(
                            s.invoiceNumber,
                            CairoTime.formatDateTime(s.createdAt),
                            s.customerName,
                            s.customerPhone,
                            MoneyFormat.round2(s.subtotal).toString(),
                            MoneyFormat.round2(s.totalDiscount).toString(),
                            MoneyFormat.round2(s.totalAmount).toString(),
                            MoneyFormat.round2(s.totalCost).toString(),
                            MoneyFormat.round2(s.profit).toString(),
                            MoneyFormat.round2(s.paidAmount).toString(),
                            MoneyFormat.round2(s.remainingAmount).toString(),
                            s.notes
                        ).joinToString(",") { escape(it) }
                    )
                }
            }

            ReportType.PURCHASES -> {
                sb.appendLine("رقم الفاتورة,التاريخ والوقت (القاهرة),المورد,الهاتف,الإجمالي,المدفوع,المتبقي,ملاحظات")
                purchases.forEach { p ->
                    sb.appendLine(
                        listOf(
                            p.invoiceNumber,
                            CairoTime.formatDateTime(p.createdAt),
                            p.supplierName,
                            p.supplierPhone,
                            MoneyFormat.round2(p.totalAmount).toString(),
                            MoneyFormat.round2(p.paidAmount).toString(),
                            MoneyFormat.round2(p.remainingAmount).toString(),
                            p.notes
                        ).joinToString(",") { escape(it) }
                    )
                }
            }

            ReportType.INVENTORY -> {
                sb.appendLine("كود الصنف,اسم الصنف,التصنيف,الوحدة,الكمية المتوفرة,سعر الشراء,سعر البيع الأصلي,نسبة الخصم %,السعر بعد الخصم,قيمة المخزون بالتكلفة,حد التنبيه,آخر تحديث,ملاحظات")
                products.forEach { p ->
                    val afterDisc = AccountingEngine.calculatePriceAfterDiscount(p.salePrice, p.discountPercent)
                    val stockValue = MoneyFormat.round2(p.quantity * p.purchasePrice)
                    sb.appendLine(
                        listOf(
                            p.code,
                            p.name,
                            p.category,
                            p.unit,
                            MoneyFormat.round2(p.quantity).toString(),
                            MoneyFormat.round2(p.purchasePrice).toString(),
                            MoneyFormat.round2(p.salePrice).toString(),
                            MoneyFormat.round2(p.discountPercent).toString(),
                            afterDisc.toString(),
                            stockValue.toString(),
                            MoneyFormat.round2(p.minStockAlert).toString(),
                            CairoTime.formatDateTime(p.updatedAt),
                            p.notes
                        ).joinToString(",") { escape(it) }
                    )
                }
            }

            ReportType.EXPENSES -> {
                sb.appendLine("البند,التصنيف,المبلغ (ج.م),التاريخ والوقت (القاهرة),ملاحظات")
                expenses.forEach { e ->
                    sb.appendLine(
                        listOf(
                            e.title,
                            e.category,
                            MoneyFormat.round2(e.amount).toString(),
                            CairoTime.formatDateTime(e.createdAt),
                            e.notes
                        ).joinToString(",") { escape(it) }
                    )
                }
            }

            ReportType.PROFIT_LOSS -> {
                sb.appendLine("البند المالي,القيمة (ج.م)")
                val rows = listOf(
                    "إجمالي المبيعات" to summary.totalSales,
                    "إجمالي المشتريات" to summary.totalPurchases,
                    "تكلفة البضاعة المباعة" to summary.totalCostOfGoodsSold,
                    "إجمالي الأرباح" to summary.grossProfit,
                    "إجمالي الخسائر" to summary.totalLosses,
                    "إجمالي المصروفات" to summary.totalExpenses,
                    "صافي الأرباح بعد المصروفات" to summary.netProfit,
                    "إجمالي الخصومات" to summary.totalDiscounts,
                    "إجمالي المبالغ المحصلة" to summary.totalCollected,
                    "المتبقي عند العملاء" to summary.totalCustomerReceivables,
                    "المتبقي للموردين" to summary.totalSupplierPayables,
                    "قيمة المخزون الحالي (بالتكلفة)" to summary.totalInventoryValueAtCost
                )
                rows.forEach { (k, v) ->
                    sb.appendLine("${escape(k)},${escape(MoneyFormat.round2(v).toString())}")
                }
                sb.appendLine()
                sb.appendLine("الصنف,الكود,الكمية المباعة,صافي الإيراد,التكلفة,إجمالي الخصم,صافي الربح/الخسارة")
                summary.productStats.forEach { ps ->
                    sb.appendLine(
                        listOf(
                            ps.productName,
                            ps.productCode,
                            MoneyFormat.round2(ps.totalQuantitySold).toString(),
                            ps.totalRevenue.toString(),
                            ps.totalCost.toString(),
                            ps.totalDiscount.toString(),
                            ps.netProfit.toString()
                        ).joinToString(",") { escape(it) }
                    )
                }
            }
        }
        return sb.toString()
    }
}

object PdfExporter {
    private const val PAGE_WIDTH = 595 // A4 width at 72 dpi
    private const val PAGE_HEIGHT = 842 // A4 height at 72 dpi
    private const val MARGIN = 32f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - (MARGIN * 2)).toInt()

    private val emeraldColor = Color.rgb(30, 94, 75)
    private val emeraldSoftColor = Color.rgb(228, 239, 234)
    private val goldColor = Color.rgb(184, 142, 59)
    private val inkColor = Color.rgb(27, 39, 35)
    private val mutedColor = Color.rgb(92, 108, 102)
    private val borderColor = Color.rgb(214, 222, 218)
    private val redColor = Color.rgb(184, 66, 66)

    private fun loadArabicTypeface(context: Context): Typeface {
        return try {
            ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
    }

    private fun drawRtlText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        paint: TextPaint,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): Float {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(2f, 1.05f)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun drawHeaderBanner(
        canvas: Canvas,
        companyName: String,
        companyPhone: String,
        companyAddress: String,
        documentTitle: String,
        subtitle: String,
        typeface: Typeface
    ): Float {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emeraldColor }
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldColor }
        canvas.drawRoundRect(RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 82f), 12f, 12f, bgPaint)
        canvas.drawRect(MARGIN, MARGIN + 76f, PAGE_WIDTH - MARGIN, MARGIN + 82f, goldPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(225, 240, 234)
            textSize = 10.5f
            this.typeface = typeface
        }

        drawRtlText(canvas, companyName, MARGIN + 16f, MARGIN + 14f, CONTENT_WIDTH - 32, titlePaint)
        val infoLine = buildString {
            append(documentTitle)
            if (companyPhone.isNotBlank()) append("  |  هاتف: $companyPhone")
            if (companyAddress.isNotBlank()) append("  |  $companyAddress")
        }
        drawRtlText(canvas, infoLine, MARGIN + 16f, MARGIN + 40f, CONTENT_WIDTH - 32, subPaint)
        drawRtlText(canvas, subtitle, MARGIN + 16f, MARGIN + 56f, CONTENT_WIDTH - 32, subPaint)
        return MARGIN + 98f
    }

    fun writeSaleInvoicePdf(
        context: Context,
        output: OutputStream,
        companyName: String,
        companyPhone: String,
        companyAddress: String,
        data: SaleInvoiceWithItems
    ) {
        val doc = PdfDocument()
        val typeface = loadArabicTypeface(context)
        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 10.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 9.5f
            this.typeface = typeface
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 8.5f
            this.typeface = typeface
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            strokeWidth = 0.8f
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = drawHeaderBanner(
            canvas,
            companyName,
            companyPhone,
            companyAddress,
            "فاتورة بيع رقم: ${data.invoice.invoiceNumber}",
            "التاريخ والوقت (توقيت القاهرة): ${CairoTime.formatDateTime(data.invoice.createdAt)}",
            typeface
        )

        // Customer Box
        fillPaint.color = emeraldSoftColor
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 44f), 8f, 8f, fillPaint)
        val customerInfo = "العميل: ${data.invoice.customerName}    |    الهاتف: ${data.invoice.customerPhone.ifBlank { "-" }}"
        drawRtlText(canvas, customerInfo, MARGIN + 12f, y + 10f, CONTENT_WIDTH - 24, boldPaint)
        val noteLine = if (data.invoice.notes.isNotBlank()) "ملاحظات: ${data.invoice.notes}" else "شكراً لتعاملكم مع $companyName"
        drawRtlText(canvas, noteLine, MARGIN + 12f, y + 26f, CONTENT_WIDTH - 24, mutedPaint)
        y += 58f

        // Table Header (RTL columns right -> left)
        fillPaint.color = emeraldColor
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 26f), 6f, 6f, fillPaint)
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        drawRtlText(canvas, "الصنف", PAGE_WIDTH - MARGIN - 205f, y + 7f, 195, headerPaint)
        drawRtlText(canvas, "الكمية", PAGE_WIDTH - MARGIN - 265f, y + 7f, 55, headerPaint)
        drawRtlText(canvas, "السعر", PAGE_WIDTH - MARGIN - 340f, y + 7f, 70, headerPaint)
        drawRtlText(canvas, "الخصم", PAGE_WIDTH - MARGIN - 415f, y + 7f, 70, headerPaint)
        drawRtlText(canvas, "النهائي", MARGIN + 8f, y + 7f, 100, headerPaint)
        y += 30f

        data.items.forEachIndexed { index, item ->
            if (y > PAGE_HEIGHT - 165f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = MARGIN + 16f
            }
            if (index % 2 == 1) {
                fillPaint.color = Color.rgb(246, 248, 247)
                canvas.drawRect(MARGIN, y - 2f, PAGE_WIDTH - MARGIN, y + 28f, fillPaint)
            }
            val itemLabel = buildString {
                append(item.productName)
                if (item.productCode.isNotBlank()) append(" (${item.productCode})")
            }
            val h1 = drawRtlText(canvas, itemLabel, PAGE_WIDTH - MARGIN - 205f, y + 4f, 195, bodyPaint)
            drawRtlText(canvas, "${MoneyFormat.formatNumber(item.quantity)} ${item.unit}", PAGE_WIDTH - MARGIN - 265f, y + 4f, 55, bodyPaint)
            drawRtlText(canvas, MoneyFormat.formatCompact(item.unitSalePrice), PAGE_WIDTH - MARGIN - 340f, y + 4f, 70, bodyPaint)
            val totalItemDisc = item.lineDiscountTotal + item.allocatedInvoiceDiscount
            drawRtlText(canvas, MoneyFormat.formatCompact(totalItemDisc), PAGE_WIDTH - MARGIN - 415f, y + 4f, 70, bodyPaint)
            drawRtlText(canvas, MoneyFormat.formatCompact(item.netLineRevenue), MARGIN + 8f, y + 4f, 100, boldPaint)
            y += maxOf(h1 + 10f, 26f)
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 4f
        }

        y += 14f
        if (y > PAGE_HEIGHT - 140f) {
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            y = MARGIN + 16f
        }

        // Totals Summary Box
        fillPaint.color = Color.rgb(247, 249, 248)
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 114f), 10f, 10f, fillPaint)
        canvas.drawRoundRect(
            RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 114f), 10f, 10f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = borderColor; strokeWidth = 1f }
        )

        val rows = listOf(
            "الإجمالي قبل الخصم:" to MoneyFormat.formatEgp(data.invoice.subtotal),
            "إجمالي الخصومات:" to MoneyFormat.formatEgp(data.invoice.totalDiscount),
            "الصافي المطلوب:" to MoneyFormat.formatEgp(data.invoice.totalAmount),
            "المبلغ المدفوع:" to MoneyFormat.formatEgp(data.invoice.paidAmount),
            "المبلغ المتبقي:" to MoneyFormat.formatEgp(data.invoice.remainingAmount)
        )
        var ry = y + 10f
        rows.forEachIndexed { idx, (label, value) ->
            val paint = if (idx == 2) {
                TextPaint(boldPaint).apply { color = emeraldColor; textSize = 11.5f }
            } else if (idx == 4 && data.invoice.remainingAmount > 0.01) {
                TextPaint(boldPaint).apply { color = redColor; textSize = 10.5f }
            } else bodyPaint
            drawRtlText(canvas, label, PAGE_WIDTH - MARGIN - 200f, ry, 185, paint)
            drawRtlText(canvas, value, MARGIN + 16f, ry, 180, paint)
            ry += 20f
        }

        // Footer
        drawRtlText(
            canvas,
            "تم الإصدار بواسطة تطبيق $companyName — توقيت القاهرة (${CairoTime.formatDateTime(CairoTime.nowMillis())})",
            MARGIN,
            PAGE_HEIGHT - 36f,
            CONTENT_WIDTH,
            mutedPaint,
            Layout.Alignment.ALIGN_CENTER
        )

        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    fun writeReportPdf(
        context: Context,
        output: OutputStream,
        companyName: String,
        companyPhone: String,
        companyAddress: String,
        type: ReportType,
        periodLabel: String,
        products: List<ProductEntity>,
        sales: List<SaleInvoiceEntity>,
        purchases: List<PurchaseInvoiceEntity>,
        expenses: List<ExpenseEntity>,
        summary: FinancialSummary
    ) {
        val doc = PdfDocument()
        val typeface = loadArabicTypeface(context)
        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 10.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 9f
            this.typeface = typeface
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 8.5f
            this.typeface = typeface
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderColor; strokeWidth = 0.7f }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = drawHeaderBanner(
            canvas,
            companyName,
            companyPhone,
            companyAddress,
            type.titleAr,
            "الفترة: $periodLabel  |  تاريخ الاستخراج: ${CairoTime.formatDateTime(CairoTime.nowMillis())}",
            typeface
        )

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_HEIGHT - 48f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = MARGIN + 12f
            }
        }

        fun addRow(text: String, sub: String? = null, accentColor: Int? = null) {
            ensureSpace(34f)
            val h1 = drawRtlText(
                canvas,
                text,
                MARGIN + 8f,
                y + 4f,
                CONTENT_WIDTH - 16,
                if (accentColor != null) TextPaint(boldPaint).apply { color = accentColor } else bodyPaint
            )
            var used = h1 + 6f
            if (!sub.isNullOrBlank()) {
                val h2 = drawRtlText(canvas, sub, MARGIN + 8f, y + used, CONTENT_WIDTH - 16, mutedPaint)
                used += h2 + 4f
            }
            y += used + 2f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 4f
        }

        when (type) {
            ReportType.PROFIT_LOSS -> {
                fillPaint.color = emeraldSoftColor
                canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 30f), 6f, 6f, fillPaint)
                drawRtlText(canvas, "الملخص المالي التفصيلي", MARGIN + 12f, y + 8f, CONTENT_WIDTH - 24, boldPaint)
                y += 38f
                val metrics = listOf(
                    "إجمالي المبيعات: ${MoneyFormat.formatEgp(summary.totalSales)}" to emeraldColor,
                    "إجمالي المشتريات: ${MoneyFormat.formatEgp(summary.totalPurchases)}" to null,
                    "تكلفة البضاعة المباعة: ${MoneyFormat.formatEgp(summary.totalCostOfGoodsSold)}" to null,
                    "إجمالي الأرباح: ${MoneyFormat.formatEgp(summary.grossProfit)}" to emeraldColor,
                    "إجمالي الخسائر: ${MoneyFormat.formatEgp(summary.totalLosses)}" to if (summary.totalLosses > 0) redColor else null,
                    "إجمالي المصروفات: ${MoneyFormat.formatEgp(summary.totalExpenses)}" to null,
                    "صافي الأرباح بعد المصروفات: ${MoneyFormat.formatEgp(summary.netProfit)}" to if (summary.netProfit >= 0) emeraldColor else redColor,
                    "إجمالي الخصومات الممنوحة: ${MoneyFormat.formatEgp(summary.totalDiscounts)}" to null,
                    "إجمالي المبالغ المحصلة: ${MoneyFormat.formatEgp(summary.totalCollected)}" to null,
                    "إجمالي المبالغ المتبقية عند العملاء: ${MoneyFormat.formatEgp(summary.totalCustomerReceivables)}" to null,
                    "إجمالي المتبقي للموردين: ${MoneyFormat.formatEgp(summary.totalSupplierPayables)}" to null,
                    "قيمة المخزون الحالي (بالتكلفة): ${MoneyFormat.formatEgp(summary.totalInventoryValueAtCost)}" to null
                )
                metrics.forEach { (line, color) -> addRow(line, accentColor = color) }

                y += 10f
                ensureSpace(36f)
                fillPaint.color = emeraldSoftColor
                canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 28f), 6f, 6f, fillPaint)
                drawRtlText(canvas, "أرباح وخسائر الأصناف", MARGIN + 12f, y + 7f, CONTENT_WIDTH - 24, boldPaint)
                y += 36f
                summary.productStats.forEach { ps ->
                    val status = if (ps.netProfit >= 0) "ربح" else "خسارة"
                    addRow(
                        "${ps.productName} (${ps.productCode.ifBlank { "-" }}) — $status: ${MoneyFormat.formatEgp(ps.netProfit)}",
                        "الكمية المباعة: ${MoneyFormat.formatNumber(ps.totalQuantitySold)} ${ps.unit}  |  الإيراد: ${MoneyFormat.formatCompact(ps.totalRevenue)}  |  التكلفة: ${MoneyFormat.formatCompact(ps.totalCost)}  |  الخصم: ${MoneyFormat.formatCompact(ps.totalDiscount)}",
                        if (ps.netProfit >= 0) emeraldColor else redColor
                    )
                }
            }

            ReportType.SALES -> {
                addRow("عدد الفواتير: ${sales.size}  |  إجمالي المبيعات: ${MoneyFormat.formatEgp(summary.totalSales)}  |  صافي الربح: ${MoneyFormat.formatEgp(summary.netSalesProfit)}", accentColor = emeraldColor)
                sales.forEach { s ->
                    addRow(
                        "${s.invoiceNumber} — ${s.customerName} — الإجمالي: ${MoneyFormat.formatEgp(s.totalAmount)}",
                        "التاريخ: ${CairoTime.formatDateTime(s.createdAt)}  |  المدفوع: ${MoneyFormat.formatCompact(s.paidAmount)}  |  المتبقي: ${MoneyFormat.formatCompact(s.remainingAmount)}  |  الخصم: ${MoneyFormat.formatCompact(s.totalDiscount)}  |  الربح: ${MoneyFormat.formatCompact(s.profit)}"
                    )
                }
            }

            ReportType.PURCHASES -> {
                addRow("عدد فواتير الشراء: ${purchases.size}  |  إجمالي المشتريات: ${MoneyFormat.formatEgp(summary.totalPurchases)}  |  المتبقي للموردين: ${MoneyFormat.formatEgp(summary.totalSupplierPayables)}", accentColor = emeraldColor)
                purchases.forEach { p ->
                    addRow(
                        "${p.invoiceNumber} — ${p.supplierName} — الإجمالي: ${MoneyFormat.formatEgp(p.totalAmount)}",
                        "التاريخ: ${CairoTime.formatDateTime(p.createdAt)}  |  المدفوع: ${MoneyFormat.formatCompact(p.paidAmount)}  |  المتبقي: ${MoneyFormat.formatCompact(p.remainingAmount)}"
                    )
                }
            }

            ReportType.INVENTORY -> {
                addRow("عدد الأصناف: ${products.size}  |  رأس المال بالمخزون (التكلفة): ${MoneyFormat.formatEgp(summary.totalInventoryValueAtCost)}", accentColor = emeraldColor)
                products.forEach { p ->
                    val afterDisc = AccountingEngine.calculatePriceAfterDiscount(p.salePrice, p.discountPercent)
                    val capital = MoneyFormat.round2(p.quantity * p.purchasePrice)
                    addRow(
                        "${p.name} (${p.code.ifBlank { "-" }}) — ${MoneyFormat.formatNumber(p.quantity)} ${p.unit}",
                        "التصنيف: ${p.category}  |  شراء: ${MoneyFormat.formatCompact(p.purchasePrice)}  |  بيع: ${MoneyFormat.formatCompact(p.salePrice)}  |  خصم: ${MoneyFormat.formatPercent(p.discountPercent)}  |  بعد الخصم: ${MoneyFormat.formatCompact(afterDisc)}  |  قيمة الرصيد: ${MoneyFormat.formatCompact(capital)}"
                    )
                }
            }

            ReportType.EXPENSES -> {
                addRow("عدد المصروفات: ${expenses.size}  |  إجمالي المصروفات: ${MoneyFormat.formatEgp(summary.totalExpenses)}", accentColor = emeraldColor)
                expenses.forEach { e ->
                    addRow(
                        "${e.title} (${e.category}) — ${MoneyFormat.formatEgp(e.amount)}",
                        "التاريخ: ${CairoTime.formatDateTime(e.createdAt)}${if (e.notes.isNotBlank()) "  |  ${e.notes}" else ""}"
                    )
                }
            }
        }

        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    fun writeAndSharePdf(
        context: Context,
        fileName: String,
        writer: (OutputStream) -> Unit
    ): Uri {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use(writer)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة ملف PDF"))
        return uri
    }

    fun printPdfFile(context: Context, jobName: String, writer: (OutputStream) -> Unit) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "print_temp.pdf")
        FileOutputStream(file).use(writer)

        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null) {
                    callback?.onWriteFailed("تعذر فتح ملف الطباعة")
                    return
                }
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { out ->
                            input.copyTo(out)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    fun writeAndShareCsv(context: Context, fileName: String, csvContent: String) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(csvContent, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة ملف Excel (CSV)"))
    }
}
