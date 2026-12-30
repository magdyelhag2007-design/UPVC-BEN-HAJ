package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.UpvcApplication
import com.example.core.AccountingEngine
import com.example.core.BackupJsonCodec
import com.example.core.CairoTime
import com.example.core.CsvExporter
import com.example.core.DatePeriod
import com.example.core.DateRange
import com.example.core.DraftSaleLine
import com.example.core.FinancialSummary
import com.example.core.PdfExporter
import com.example.core.ReportType
import com.example.data.local.ActivityLogEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseInvoiceWithItems
import com.example.data.local.SaleInvoiceWithItems
import com.example.data.local.SaleItemEntity
import com.example.data.repository.DraftPurchaseLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PeriodFilterState(
    val period: DatePeriod = DatePeriod.ALL,
    val customStart: Long? = null,
    val customEnd: Long? = null
) {
    fun toDateRange(): DateRange = DateRange.forPeriod(period, customStart, customEnd)
    fun displayLabel(): String {
        return if (period == DatePeriod.CUSTOM) {
            val s = customStart?.let { CairoTime.formatDate(it) } ?: "البداية"
            val e = customEnd?.let { CairoTime.formatDate(it) } ?: "اليوم"
            "من $s إلى $e"
        } else period.label
    }
}

data class ShopSettingsState(
    val companyName: String,
    val companyPhone: String,
    val companyAddress: String,
    val defaultLowStockThreshold: Double
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as UpvcApplication
    private val repository = app.repository
    private val prefs = app.preferences

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage = _toastMessage.asSharedFlow()

    private val _nowMillis = MutableStateFlow(CairoTime.nowMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _financeFilter = MutableStateFlow(PeriodFilterState(DatePeriod.ALL))
    val financeFilter: StateFlow<PeriodFilterState> = _financeFilter.asStateFlow()

    private val _settings = MutableStateFlow(
        ShopSettingsState(
            companyName = prefs.companyName,
            companyPhone = prefs.companyPhone,
            companyAddress = prefs.companyAddress,
            defaultLowStockThreshold = prefs.defaultLowStockThreshold
        )
    )
    val settings: StateFlow<ShopSettingsState> = _settings.asStateFlow()

    val products: StateFlow<List<ProductEntity>> = repository.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val saleInvoicesWithItems: StateFlow<List<SaleInvoiceWithItems>> = repository.saleInvoicesWithItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val saleItems: StateFlow<List<SaleItemEntity>> = repository.saleItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val purchaseInvoicesWithItems: StateFlow<List<PurchaseInvoiceWithItems>> = repository.purchaseInvoicesWithItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = repository.expenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activityLogs: StateFlow<List<ActivityLogEntity>> = repository.activityLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTimeSummary: StateFlow<FinancialSummary> = combine(
        products,
        repository.saleInvoices,
        saleItems,
        repository.purchaseInvoices,
        expenses
    ) { prods, sales, items, purchases, exps ->
        AccountingEngine.buildFinancialSummary(
            products = prods,
            allSales = sales,
            allSaleItems = items,
            allPurchases = purchases,
            allExpenses = exps,
            range = DateRange.forPeriod(DatePeriod.ALL)
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AccountingEngine.buildFinancialSummary(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), DateRange.forPeriod(DatePeriod.ALL))
    )

    val filteredSummary: StateFlow<FinancialSummary> = combine(
        products,
        repository.saleInvoices,
        saleItems,
        repository.purchaseInvoices,
        expenses,
        _financeFilter
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val prods = arr[0] as List<ProductEntity>
        @Suppress("UNCHECKED_CAST")
        val sales = arr[1] as List<com.example.data.local.SaleInvoiceEntity>
        @Suppress("UNCHECKED_CAST")
        val items = arr[2] as List<SaleItemEntity>
        @Suppress("UNCHECKED_CAST")
        val purchases = arr[3] as List<com.example.data.local.PurchaseInvoiceEntity>
        @Suppress("UNCHECKED_CAST")
        val exps = arr[4] as List<ExpenseEntity>
        val filter = arr[5] as PeriodFilterState
        AccountingEngine.buildFinancialSummary(
            products = prods,
            allSales = sales,
            allSaleItems = items,
            allPurchases = purchases,
            allExpenses = exps,
            range = filter.toDateRange()
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AccountingEngine.buildFinancialSummary(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), DateRange.forPeriod(DatePeriod.ALL))
    )

    init {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                _nowMillis.value = CairoTime.nowMillis()
            }
        }
    }

    fun observeProduct(id: Long) = repository.observeProductById(id)
    fun observeSaleInvoice(id: Long) = repository.observeSaleInvoiceWithItems(id)
    fun observePurchaseInvoice(id: Long) = repository.observePurchaseInvoiceWithItems(id)

    fun setFinancePeriod(period: DatePeriod) {
        _financeFilter.value = _financeFilter.value.copy(period = period)
    }

    fun setFinanceCustomRange(start: Long, end: Long) {
        _financeFilter.value = PeriodFilterState(DatePeriod.CUSTOM, start, end)
    }

    fun updateSettings(name: String, phone: String, address: String, lowStockThreshold: Double) {
        prefs.companyName = name
        prefs.companyPhone = phone
        prefs.companyAddress = address
        prefs.defaultLowStockThreshold = lowStockThreshold
        _settings.value = ShopSettingsState(
            companyName = prefs.companyName,
            companyPhone = prefs.companyPhone,
            companyAddress = prefs.companyAddress,
            defaultLowStockThreshold = prefs.defaultLowStockThreshold
        )
        _toastMessage.tryEmit("تم حفظ بيانات المتجر بنجاح")
    }

    fun saveProduct(product: ProductEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveProduct(product)
            _toastMessage.tryEmit(if (product.id == 0L) "تمت إضافة الصنف بنجاح" else "تم تحديث بيانات الصنف")
            onSaved()
        }
    }

    fun updateProductDiscount(productId: Long, newDiscountPercent: Double) {
        viewModelScope.launch {
            repository.updateProductDiscount(productId, newDiscountPercent)
            _toastMessage.tryEmit("تم تحديث نسبة الخصم بنجاح")
        }
    }

    fun deleteProduct(product: ProductEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            _toastMessage.tryEmit("تم حذف الصنف")
            onDeleted()
        }
    }

    fun createSaleInvoice(
        customerName: String,
        customerPhone: String,
        draftLines: List<DraftSaleLine>,
        invoiceDiscountPercent: Double,
        invoiceDiscountFixed: Double,
        paidAmount: Double,
        notes: String,
        timestamp: Long = CairoTime.nowMillis(),
        onResult: (Result<Long>) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.createSaleInvoice(
                customerName = customerName,
                customerPhone = customerPhone,
                draftLines = draftLines,
                invoiceDiscountPercent = invoiceDiscountPercent,
                invoiceDiscountFixed = invoiceDiscountFixed,
                paidAmount = paidAmount,
                notes = notes,
                timestamp = timestamp
            )
            result.onSuccess {
                _toastMessage.tryEmit("تم حفظ فاتورة البيع وتحديث المخزون تلقائياً")
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "تعذر حفظ فاتورة البيع")
            }
            onResult(result)
        }
    }

    fun recordSalePayment(invoiceId: Long, additionalPaid: Double) {
        viewModelScope.launch {
            repository.recordSalePayment(invoiceId, additionalPaid)
            _toastMessage.tryEmit("تم تسجيل الدفعة وتحديث المتبقي")
        }
    }

    fun deleteSaleInvoice(invoiceId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteSaleInvoiceAndRestoreStock(invoiceId)
            _toastMessage.tryEmit("تم حذف الفاتورة واسترجاع الكميات إلى المخزون")
            onDeleted()
        }
    }

    fun createPurchaseInvoice(
        supplierName: String,
        supplierPhone: String,
        lines: List<DraftPurchaseLine>,
        paidAmount: Double,
        notes: String,
        timestamp: Long = CairoTime.nowMillis(),
        onResult: (Result<Long>) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.createPurchaseInvoice(
                supplierName = supplierName,
                supplierPhone = supplierPhone,
                lines = lines,
                paidAmount = paidAmount,
                notes = notes,
                timestamp = timestamp
            )
            result.onSuccess {
                _toastMessage.tryEmit("تم حفظ فاتورة الشراء وتحديث المخزون والتكلفة")
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "تعذر حفظ فاتورة الشراء")
            }
            onResult(result)
        }
    }

    fun recordPurchasePayment(invoiceId: Long, additionalPaid: Double) {
        viewModelScope.launch {
            repository.recordPurchasePayment(invoiceId, additionalPaid)
            _toastMessage.tryEmit("تم تسجيل سداد المورد بنجاح")
        }
    }

    fun deletePurchaseInvoice(invoiceId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deletePurchaseInvoiceAndRevertStock(invoiceId)
            _toastMessage.tryEmit("تم حذف فاتورة الشراء وتعديل المخزون")
            onDeleted()
        }
    }

    fun saveExpense(expense: ExpenseEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveExpense(expense)
            _toastMessage.tryEmit("تم تسجيل المصروف وخصمه من صافي الربح")
            onSaved()
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            _toastMessage.tryEmit("تم حذف المصروف")
        }
    }

    fun saveSaleInvoicePdfToUri(uri: Uri, data: SaleInvoiceWithItems) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val s = _settings.value
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        PdfExporter.writeSaleInvoicePdf(
                            app, out, s.companyName, s.companyPhone, s.companyAddress, data
                        )
                    } ?: error("تعذر فتح مسار الحفظ")
                }
            }
            result.onSuccess { _toastMessage.tryEmit("تم حفظ فاتورة PDF بنجاح") }
                .onFailure { _toastMessage.tryEmit("فشل حفظ PDF: ${it.message}") }
        }
    }

    fun shareSaleInvoicePdf(data: SaleInvoiceWithItems) {
        viewModelScope.launch {
            runCatching {
                val s = _settings.value
                PdfExporter.writeAndSharePdf(app, "${data.invoice.invoiceNumber}.pdf") { out ->
                    PdfExporter.writeSaleInvoicePdf(
                        app, out, s.companyName, s.companyPhone, s.companyAddress, data
                    )
                }
            }.onFailure { _toastMessage.tryEmit("تعذر مشاركة ملف PDF: ${it.message}") }
        }
    }

    fun printSaleInvoicePdf(activityContext: android.content.Context, data: SaleInvoiceWithItems) {
        runCatching {
            val s = _settings.value
            PdfExporter.printPdfFile(activityContext, data.invoice.invoiceNumber) { out ->
                PdfExporter.writeSaleInvoicePdf(
                    activityContext, out, s.companyName, s.companyPhone, s.companyAddress, data
                )
            }
        }.onFailure { _toastMessage.tryEmit("تعذرت الطباعة: ${it.message}") }
    }

    fun exportReportPdfToUri(uri: Uri, type: ReportType, filter: PeriodFilterState) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val range = filter.toDateRange()
                    val allProds = products.value
                    val allSales = saleInvoicesWithItems.value.map { it.invoice }
                    val allItems = saleItems.value
                    val allPurchases = purchaseInvoicesWithItems.value.map { it.invoice }
                    val allExpenses = expenses.value
                    val summary = AccountingEngine.buildFinancialSummary(allProds, allSales, allItems, allPurchases, allExpenses, range)
                    val s = _settings.value
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        PdfExporter.writeReportPdf(
                            context = app,
                            output = out,
                            companyName = s.companyName,
                            companyPhone = s.companyPhone,
                            companyAddress = s.companyAddress,
                            type = type,
                            periodLabel = filter.displayLabel(),
                            products = allProds,
                            sales = allSales.filter { range.contains(it.createdAt) },
                            purchases = allPurchases.filter { range.contains(it.createdAt) },
                            expenses = allExpenses.filter { range.contains(it.createdAt) },
                            summary = summary
                        )
                    } ?: error("تعذر فتح مسار الحفظ")
                }
            }
            result.onSuccess { _toastMessage.tryEmit("تم تصدير التقرير بصيغة PDF بنجاح") }
                .onFailure { _toastMessage.tryEmit("فشل تصدير PDF: ${it.message}") }
        }
    }

    fun exportReportCsvToUri(uri: Uri, type: ReportType, filter: PeriodFilterState) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val range = filter.toDateRange()
                    val allProds = products.value
                    val allSales = saleInvoicesWithItems.value.map { it.invoice }
                    val allItems = saleItems.value
                    val allPurchases = purchaseInvoicesWithItems.value.map { it.invoice }
                    val allExpenses = expenses.value
                    val summary = AccountingEngine.buildFinancialSummary(allProds, allSales, allItems, allPurchases, allExpenses, range)
                    val csv = CsvExporter.buildCsv(
                        type = type,
                        products = allProds,
                        sales = allSales.filter { range.contains(it.createdAt) },
                        purchases = allPurchases.filter { range.contains(it.createdAt) },
                        expenses = allExpenses.filter { range.contains(it.createdAt) },
                        summary = summary
                    )
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("تعذر فتح مسار الحفظ")
                }
            }
            result.onSuccess { _toastMessage.tryEmit("تم تصدير ملف Excel (CSV) بنجاح") }
                .onFailure { _toastMessage.tryEmit("فشل تصدير CSV: ${it.message}") }
        }
    }

    fun backupDatabaseToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = repository.exportBackupPayload()
                    val json = BackupJsonCodec.encode(payload)
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("تعذر إنشاء ملف النسخة الاحتياطية")
                }
            }
            result.onSuccess { _toastMessage.tryEmit("تم حفظ النسخة الاحتياطية بنجاح") }
                .onFailure { _toastMessage.tryEmit("فشل النسخ الاحتياطي: ${it.message}") }
        }
    }

    fun restoreDatabaseFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = app.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("تعذر قراءة الملف المختار")
                    val payload = BackupJsonCodec.decode(json).getOrThrow()
                    repository.restoreBackupPayload(payload)
                    payload
                }
            }
            result.onSuccess { payload ->
                _toastMessage.tryEmit("تمت استعادة البيانات (${payload.products.size} صنف و${payload.saleInvoices.size} فاتورة بيع)")
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "تعذرت استعادة النسخة الاحتياطية")
            }
        }
    }

    fun notifyMessage(message: String) {
        _toastMessage.tryEmit(message)
    }
}
