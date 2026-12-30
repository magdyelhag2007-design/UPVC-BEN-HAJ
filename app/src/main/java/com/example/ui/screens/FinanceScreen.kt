package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppConstants
import com.example.core.CairoTime
import com.example.core.DatePeriod
import com.example.core.FinancialSummary
import com.example.core.MoneyFormat
import com.example.core.ReportType
import com.example.data.local.ExpenseEntity
import com.example.data.local.SaleInvoiceWithItems
import com.example.ui.PeriodFilterState
import com.example.ui.ShopSettingsState
import com.example.ui.components.CleanCard
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PeriodFilterRow
import com.example.ui.components.SalesProfitBarChart
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusPill
import com.example.ui.components.UpvcTextField
import com.example.ui.components.profitColor
import com.example.ui.components.profitSoftColor
import com.example.ui.theme.BorderLight
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LossRed
import com.example.ui.theme.LossSoft
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningSoft

@Composable
fun FinanceScreen(
    initialTab: Int = 0,
    filter: PeriodFilterState,
    summary: FinancialSummary,
    sales: List<SaleInvoiceWithItems>,
    expenses: List<ExpenseEntity>,
    settings: ShopSettingsState,
    onPeriodSelected: (DatePeriod) -> Unit,
    onCustomRangeSelected: (Long, Long) -> Unit,
    onSaveExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onOpenSale: (Long) -> Unit,
    onExportPdf: (Uri, ReportType, PeriodFilterState) -> Unit,
    onExportCsv: (Uri, ReportType, PeriodFilterState) -> Unit,
    onBackup: (Uri) -> Unit,
    onRestore: (Uri) -> Unit,
    onUpdateSettings: (String, String, String, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("الأرباح والخسائر", "المصروفات", "التقارير والنسخ")

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.White,
            contentColor = EmeraldPrimary,
            indicator = {
                TabRowDefaults.PrimaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(selectedTab),
                    color = GoldAccent
                )
            }
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> ProfitLossTabContent(
                filter = filter,
                summary = summary,
                sales = sales,
                onPeriodSelected = onPeriodSelected,
                onCustomRangeSelected = onCustomRangeSelected,
                onOpenSale = onOpenSale
            )
            1 -> ExpensesTabContent(
                filter = filter,
                expenses = expenses,
                onPeriodSelected = onPeriodSelected,
                onCustomRangeSelected = onCustomRangeSelected,
                onSaveExpense = onSaveExpense,
                onDeleteExpense = onDeleteExpense
            )
            2 -> ReportsBackupTabContent(
                filter = filter,
                settings = settings,
                onPeriodSelected = onPeriodSelected,
                onCustomRangeSelected = onCustomRangeSelected,
                onExportPdf = onExportPdf,
                onExportCsv = onExportCsv,
                onBackup = onBackup,
                onRestore = onRestore,
                onUpdateSettings = onUpdateSettings
            )
        }
    }
}

@Composable
private fun ProfitLossTabContent(
    filter: PeriodFilterState,
    summary: FinancialSummary,
    sales: List<SaleInvoiceWithItems>,
    onPeriodSelected: (DatePeriod) -> Unit,
    onCustomRangeSelected: (Long, Long) -> Unit,
    onOpenSale: (Long) -> Unit
) {
    var bucketMode by remember { mutableIntStateOf(0) } // 0=يومي, 1=شهري, 2=سنوي
    val range = filter.toDateRange()
    val salesInPeriod = remember(sales, range) { sales.filter { range.contains(it.invoice.createdAt) } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PeriodFilterRow(
                selectedPeriod = filter.period,
                customStart = filter.customStart,
                customEnd = filter.customEnd,
                onPeriodSelected = onPeriodSelected,
                onCustomRangeSelected = onCustomRangeSelected
            )
        }

        // Net Profit Hero
        item {
            CleanCard(containerColor = EmeraldPrimary, borderColor = EmeraldPrimary) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "صافي الأرباح بعد المصروفات (${filter.displayLabel()})",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        MoneyFormat.formatEgp(summary.netProfit),
                        style = MaterialTheme.typography.displaySmall,
                        color = if (summary.netProfit >= 0) Color.White else Color(0xFFFFC1C1)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "صافي الربح = إجمالي المبيعات − التكلفة الفعلية للبضاعة − المصروفات",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldSoft
                    )
                }
            }
        }

        // All 9 Financial Metrics Card
        item {
            CleanCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    SectionTitle("التقرير المالي الشامل")
                    DetailLine("1. إجمالي المبيعات:", MoneyFormat.formatEgp(summary.totalSales), EmeraldPrimary)
                    DetailLine("2. إجمالي المشتريات:", MoneyFormat.formatEgp(summary.totalPurchases))
                    DetailLine("3. إجمالي الأرباح (قبل المصروفات):", MoneyFormat.formatEgp(summary.grossProfit), SuccessGreen)
                    DetailLine("   • تكلفة البضاعة المباعة:", MoneyFormat.formatEgp(summary.totalCostOfGoodsSold), InkSecondary)
                    DetailLine("   • إجمالي المصروفات:", MoneyFormat.formatEgp(summary.totalExpenses), WarningAmber)
                    DetailLine("4. صافي الأرباح بعد المصروفات:", MoneyFormat.formatEgp(summary.netProfit), profitColor(summary.netProfit))
                    DetailLine("5. إجمالي الخسائر:", MoneyFormat.formatEgp(summary.totalLosses), if (summary.totalLosses > 0) LossRed else InkSecondary)
                    DetailLine("6. إجمالي الخصومات:", MoneyFormat.formatEgp(summary.totalDiscounts), GoldAccent)
                    DetailLine("7. إجمالي المبالغ المحصلة:", MoneyFormat.formatEgp(summary.totalCollected), SuccessGreen)
                    DetailLine("8. المبالغ المتبقية عند العملاء:", MoneyFormat.formatEgp(summary.totalCustomerReceivables), if (summary.totalCustomerReceivables > 0) WarningAmber else InkPrimary)
                    DetailLine("   • المتبقي للموردين:", MoneyFormat.formatEgp(summary.totalSupplierPayables), InkSecondary)
                    HorizontalDivider(color = BorderLight)
                    DetailLine("9. قيمة المخزون الحالي (بالتكلفة):", MoneyFormat.formatEgp(summary.totalInventoryValueAtCost), EmeraldPrimary)
                }
            }
        }

        // Top Profitable Product Card
        summary.topProfitableProduct?.let { top ->
            item {
                CleanCard(containerColor = GoldSoft, borderColor = GoldAccent.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(34.dp))
                        Column(Modifier.weight(1f)) {
                            Text("أكثر صنف حقق أرباحاً", style = MaterialTheme.typography.labelMedium, color = Color(0xFF6B4F17))
                            Text(top.productName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                            Text(
                                "مباع: ${MoneyFormat.formatNumber(top.totalQuantitySold)} ${top.unit}  •  الربح الصافي: ${MoneyFormat.formatEgp(top.netProfit)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldDeep
                            )
                        }
                    }
                }
            }
        }

        // Loss-Making Products Alert
        if (summary.lossProducts.isNotEmpty()) {
            item {
                CleanCard(containerColor = LossSoft, borderColor = LossRed.copy(alpha = 0.4f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = LossRed)
                            Text("أصناف تم بيعها بخسارة (${summary.lossProducts.size})", style = MaterialTheme.typography.titleSmall, color = LossRed)
                        }
                        summary.lossProducts.forEach { lp ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${lp.productName} (${lp.soldAtLossCount} مرة)", style = MaterialTheme.typography.bodySmall, color = InkPrimary, modifier = Modifier.weight(1f))
                                Text("خسارة: ${MoneyFormat.formatCompact(lp.lossAmount)}", style = MaterialTheme.typography.labelLarge, color = LossRed)
                            }
                        }
                    }
                }
            }
        }

        // Daily / Monthly / Yearly Chart & Breakdown
        item {
            CleanCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("الأرباح حسب الفترة الزمنية")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("يومي", "شهري", "سنوي").forEachIndexed { idx, label ->
                            FilterChip(
                                selected = bucketMode == idx,
                                onClick = { bucketMode = idx },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    val activeBuckets = when (bucketMode) {
                        0 -> summary.dailyStats
                        1 -> summary.monthlyStats
                        else -> summary.yearlyStats
                    }
                    SalesProfitBarChart(buckets = activeBuckets)
                    activeBuckets.takeLast(6).reversed().forEach { b ->
                        HorizontalDivider(color = BorderLight.copy(alpha = 0.6f))
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(b.label, style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                            Text("مبيعات: ${MoneyFormat.formatCompact(b.sales)}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            Text("ربح: ${MoneyFormat.formatCompact(b.netProfit)}", style = MaterialTheme.typography.labelLarge, color = profitColor(b.netProfit))
                        }
                    }
                }
            }
        }

        // Per-Product Profit Breakdown
        item { SectionTitle("ربح وخسارة كل صنف (${summary.productStats.size})") }
        if (summary.productStats.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = "لا توجد مبيعات في هذه الفترة",
                    description = "بمجرد تسجيل فواتير بيع، ستظهر هنا تفاصيل الأرباح والخسائر لكل صنف بدقة."
                )
            }
        } else {
            items(summary.productStats, key = { "${it.productId}_${it.productName}" }) { ps ->
                CleanCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(ps.productName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            StatusPill(
                                text = "${if (ps.netProfit >= 0) "ربح" else "خسارة"} ${MoneyFormat.formatCompact(ps.netProfit)}",
                                containerColor = profitSoftColor(ps.netProfit),
                                contentColor = profitColor(ps.netProfit)
                            )
                        }
                        Text(
                            "الكمية: ${MoneyFormat.formatNumber(ps.totalQuantitySold)} ${ps.unit}  •  الإيراد: ${MoneyFormat.formatCompact(ps.totalRevenue)}  •  التكلفة: ${MoneyFormat.formatCompact(ps.totalCost)}  •  الخصم: ${MoneyFormat.formatCompact(ps.totalDiscount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            }
        }

        // Per-Invoice Profit Breakdown
        if (salesInPeriod.isNotEmpty()) {
            item { SectionTitle("الربح في كل فاتورة (${salesInPeriod.size})") }
            items(salesInPeriod.take(30), key = { it.invoice.id }) { data ->
                val inv = data.invoice
                CleanCard(onClick = { onOpenSale(inv.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("${inv.invoiceNumber} — ${inv.customerName}", style = MaterialTheme.typography.titleSmall)
                            Text("${CairoTime.formatDateTime(inv.createdAt)} • صافي البيع: ${MoneyFormat.formatCompact(inv.totalAmount)}", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                        }
                        StatusPill(
                            text = MoneyFormat.formatCompact(inv.profit),
                            containerColor = profitSoftColor(inv.profit),
                            contentColor = profitColor(inv.profit)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpensesTabContent(
    filter: PeriodFilterState,
    expenses: List<ExpenseEntity>,
    onPeriodSelected: (DatePeriod) -> Unit,
    onCustomRangeSelected: (Long, Long) -> Unit,
    onSaveExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val range = filter.toDateRange()
    val filtered = remember(expenses, range) { expenses.filter { range.contains(it.createdAt) } }
    val totalExp = remember(filtered) { filtered.sumOf { it.amount } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CleanCard(containerColor = WarningSoft, borderColor = WarningAmber.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("إجمالي المصروفات (${filter.displayLabel()})", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                        Text(MoneyFormat.formatEgp(totalExp), style = MaterialTheme.typography.headlineSmall, color = WarningAmber)
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("add_expense_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إضافة مصروف")
                    }
                }
            }
        }

        item {
            PeriodFilterRow(
                selectedPeriod = filter.period,
                customStart = filter.customStart,
                customEnd = filter.customEnd,
                onPeriodSelected = onPeriodSelected,
                onCustomRangeSelected = onCustomRangeSelected
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = "لا توجد مصروفات مسجلة",
                    description = "سجّل مصروفات النقل والشحن والعمالة ليتم خصمها تلقائياً من صافي الأرباح.",
                    icon = Icons.Outlined.MoneyOff,
                    actionLabel = "إضافة أول مصروف",
                    onActionClick = { showAddDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { exp ->
                CleanCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(exp.title, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                            Text("${exp.category} • ${CairoTime.formatDateTime(exp.createdAt)}", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                            if (exp.notes.isNotBlank()) {
                                Text(exp.notes, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            }
                        }
                        Text(MoneyFormat.formatCompact(exp.amount), style = MaterialTheme.typography.titleSmall, color = LossRed, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { onDeleteExpense(exp) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = LossRed, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddExpenseDialog(
            onDismiss = { showAddDialog = false },
            onSave = { exp ->
                showAddDialog = false
                onSaveExpense(exp)
            }
        )
    }
}

@Composable
internal fun AddExpenseDialog(
    onDismiss: () -> Unit,
    onSave: (ExpenseEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AppConstants.EXPENSE_CATEGORIES.first()) }
    var amountText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("تسجيل مصروف يومي", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                UpvcTextField(value = title, onValueChange = { title = it; error = null }, label = "بند المصروف *")
                DropdownSelectorField(
                    label = "التصنيف",
                    selectedValue = category,
                    options = AppConstants.EXPENSE_CATEGORIES,
                    onOptionSelected = { category = it }
                )
                UpvcTextField(value = amountText, onValueChange = { amountText = it; error = null }, label = "المبلغ (ج.م) *", keyboardType = KeyboardType.Decimal, suffixText = "ج.م")
                UpvcTextField(value = notes, onValueChange = { notes = it }, label = "ملاحظات", singleLine = false)
                error?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = LossRed) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = MoneyFormat.parseDoubleOrNull(amountText)
                    when {
                        title.trim().isEmpty() -> error = "يرجى كتابة بند المصروف"
                        amt == null || amt <= 0.0 -> error = "يرجى إدخال مبلغ صحيح"
                        else -> onSave(
                            ExpenseEntity(
                                title = title.trim(),
                                category = category,
                                amount = amt,
                                notes = notes.trim(),
                                createdAt = CairoTime.nowMillis()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) { Text("حفظ المصروف") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun ReportsBackupTabContent(
    filter: PeriodFilterState,
    settings: ShopSettingsState,
    onPeriodSelected: (DatePeriod) -> Unit,
    onCustomRangeSelected: (Long, Long) -> Unit,
    onExportPdf: (Uri, ReportType, PeriodFilterState) -> Unit,
    onExportCsv: (Uri, ReportType, PeriodFilterState) -> Unit,
    onBackup: (Uri) -> Unit,
    onRestore: (Uri) -> Unit,
    onUpdateSettings: (String, String, String, Double) -> Unit
) {
    var pendingPdfType by remember { mutableStateOf<ReportType?>(null) }
    var pendingCsvType by remember { mutableStateOf<ReportType?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val type = pendingPdfType
        if (uri != null && type != null) onExportPdf(uri, type, filter)
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val type = pendingCsvType
        if (uri != null && type != null) onExportCsv(uri, type, filter)
    }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onBackup(uri)
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onRestore(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionTitle("الفترة الزمنية للتقارير") }
        item {
            PeriodFilterRow(
                selectedPeriod = filter.period,
                customStart = filter.customStart,
                customEnd = filter.customEnd,
                onPeriodSelected = onPeriodSelected,
                onCustomRangeSelected = onCustomRangeSelected
            )
        }

        item { SectionTitle("استخراج التقارير (PDF وExcel CSV)") }
        items(ReportType.entries) { reportType ->
            CleanCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = EmeraldPrimary)
                        Text(reportType.titleAr, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                pendingPdfType = reportType
                                pdfLauncher.launch("UPVC_BEN_HAJ_${reportType.fileSlug}_${CairoTime.formatCompactInvoiceDate(CairoTime.nowMillis())}.pdf")
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تصدير PDF", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                pendingCsvType = reportType
                                csvLauncher.launch("UPVC_BEN_HAJ_${reportType.fileSlug}_${CairoTime.formatCompactInvoiceDate(CairoTime.nowMillis())}.csv")
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(17.dp), tint = EmeraldDeep)
                            Spacer(Modifier.width(6.dp))
                            Text("Excel (CSV)", style = MaterialTheme.typography.labelMedium, color = EmeraldDeep)
                        }
                    }
                }
            }
        }

        item { SectionTitle("النسخ الاحتياطي والاستعادة") }
        item {
            CleanCard(containerColor = EmeraldSoft, borderColor = EmeraldPrimary.copy(alpha = 0.25f)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "احفظ نسخة كاملة من الأصناف والفواتير والمشتريات والمصروفات في ملف JSON آمن على جهازك أو Google Drive واستعدها في أي وقت.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldDeep
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                backupLauncher.launch("UPVC_BEN_HAJ_backup_${CairoTime.formatCompactInvoiceDate(CairoTime.nowMillis())}.json")
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("نسخة احتياطية")
                        }
                        OutlinedButton(
                            onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp), tint = EmeraldDeep)
                            Spacer(Modifier.width(6.dp))
                            Text("استعادة البيانات", color = EmeraldDeep)
                        }
                    }
                }
            }
        }

        item { SectionTitle("بيانات النشاط في الفواتير") }
        item {
            CleanCard(onClick = { showSettingsDialog = true }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Settings, contentDescription = null, tint = GoldAccent)
                        Column {
                            Text(settings.companyName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                buildString {
                                    append(settings.companyPhone.ifBlank { "أضف رقم الهاتف" })
                                    if (settings.companyAddress.isNotBlank()) append(" • ${settings.companyAddress}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                    StatusPill("تعديل")
                }
            }
        }
    }

    if (showSettingsDialog) {
        var name by remember { mutableStateOf(settings.companyName) }
        var phone by remember { mutableStateOf(settings.companyPhone) }
        var address by remember { mutableStateOf(settings.companyAddress) }
        var threshold by remember { mutableStateOf(MoneyFormat.formatNumber(settings.defaultLowStockThreshold)) }

        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = Color.White,
            title = { Text("بيانات المتجر وتنبيه المخزون") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UpvcTextField(value = name, onValueChange = { name = it }, label = "اسم النشاط")
                    UpvcTextField(value = phone, onValueChange = { phone = it }, label = "رقم الهاتف (يظهر في PDF)", keyboardType = KeyboardType.Phone)
                    UpvcTextField(value = address, onValueChange = { address = it }, label = "العنوان")
                    UpvcTextField(value = threshold, onValueChange = { threshold = it }, label = "حد تنبيه انخفاض المخزون الافتراضي", keyboardType = KeyboardType.Decimal)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSettings(name, phone, address, MoneyFormat.parseDoubleOrZero(threshold).coerceAtLeast(0.0))
                        showSettingsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showSettingsDialog = false }) { Text("إلغاء") } }
        )
    }
}
