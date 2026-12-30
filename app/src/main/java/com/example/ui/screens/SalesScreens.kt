package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AccountingEngine
import com.example.core.CairoTime
import com.example.core.DatePeriod
import com.example.core.DateRange
import com.example.core.DraftSaleLine
import com.example.core.MoneyFormat
import com.example.data.local.ProductEntity
import com.example.data.local.SaleInvoiceWithItems
import com.example.ui.components.CleanCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PeriodFilterRow
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusPill
import com.example.ui.components.UpvcTextField
import com.example.ui.components.paymentStatusColors
import com.example.ui.components.profitColor
import com.example.ui.components.profitSoftColor
import com.example.ui.theme.AlabasterBg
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
import com.example.ui.theme.SuccessSoft

@Composable
fun SalesListScreen(
    sales: List<SaleInvoiceWithItems>,
    onNewSale: () -> Unit,
    onOpenSale: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var period by remember { mutableStateOf(DatePeriod.ALL) }
    var customStart by remember { mutableStateOf<Long?>(null) }
    var customEnd by remember { mutableStateOf<Long?>(null) }
    var unpaidOnly by remember { mutableStateOf(false) }

    val filtered = remember(sales, searchQuery, period, customStart, customEnd, unpaidOnly) {
        val range = DateRange.forPeriod(period, customStart, customEnd)
        val q = searchQuery.trim()
        sales.filter { item ->
            val inv = item.invoice
            val inRange = range.contains(inv.createdAt)
            val matchQ = q.isEmpty() ||
                inv.invoiceNumber.contains(q, ignoreCase = true) ||
                inv.customerName.contains(q, ignoreCase = true) ||
                inv.customerPhone.contains(q, ignoreCase = true)
            val matchUnpaid = !unpaidOnly || inv.remainingAmount > 0.01
            inRange && matchQ && matchUnpaid
        }
    }

    val totalAmount = remember(filtered) { filtered.sumOf { it.invoice.totalAmount } }
    val totalProfit = remember(filtered) { filtered.sumOf { it.invoice.profit } }
    val totalRemaining = remember(filtered) { filtered.sumOf { it.invoice.remainingAmount } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CleanCard(containerColor = EmeraldPrimary, borderColor = EmeraldPrimary) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("إجمالي المبيعات", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        Text(MoneyFormat.formatCompact(totalAmount), style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("صافي الربح", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        Text(
                            MoneyFormat.formatCompact(totalProfit),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (totalProfit >= 0) GoldSoft else Color(0xFFFFC1C1)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("متبقي عملاء", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        Text(MoneyFormat.formatCompact(totalRemaining), style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                }
            }
        }

        item {
            UpvcTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "بحث بالعميل أو الهاتف أو رقم الفاتورة",
                leadingIcon = Icons.Outlined.Search
            )
        }

        item {
            PeriodFilterRow(
                selectedPeriod = period,
                customStart = customStart,
                customEnd = customEnd,
                onPeriodSelected = { period = it },
                onCustomRangeSelected = { s, e -> customStart = s; customEnd = e }
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = unpaidOnly,
                    onClick = { unpaidOnly = !unpaidOnly },
                    label = { Text("الفواتير الآجلة فقط (عليها متبقي)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldPrimary,
                        selectedLabelColor = Color.White,
                        containerColor = Color.White
                    )
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = if (sales.isEmpty()) "لا توجد فواتير بيع بعد" else "لا توجد فواتير مطابقة",
                    description = if (sales.isEmpty()) "أنشئ أول فاتورة بيع متعددة الأصناف مع خصم تلقائي وتحديث فوري للمخزون وحساب دقيق للأرباح." else "جرّب تعديل الفترة الزمنية أو كلمة البحث.",
                    icon = Icons.Outlined.PointOfSale,
                    actionLabel = if (sales.isEmpty()) "فاتورة بيع جديدة" else null,
                    onActionClick = if (sales.isEmpty()) onNewSale else null
                )
            }
        } else {
            items(filtered, key = { it.invoice.id }) { data ->
                val inv = data.invoice
                val (payBg, payFg) = paymentStatusColors(inv.remainingAmount)
                CleanCard(onClick = { onOpenSale(inv.id) }) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inv.customerName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                Text(
                                    "${inv.invoiceNumber} • ${CairoTime.formatDateTime(inv.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                            }
                            StatusPill(
                                text = if (inv.remainingAmount <= 0.01) "مدفوعة" else "متبقي ${MoneyFormat.formatCompact(inv.remainingAmount)}",
                                containerColor = payBg,
                                contentColor = payFg
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = BorderLight.copy(alpha = 0.7f))
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${data.items.size} صنف", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            StatusPill(
                                text = "${if (inv.profit >= 0) "ربح" else "خسارة"} ${MoneyFormat.formatCompact(inv.profit)}",
                                containerColor = profitSoftColor(inv.profit),
                                contentColor = profitColor(inv.profit)
                            )
                            Text(
                                MoneyFormat.formatEgp(inv.totalAmount),
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewSaleInvoiceScreen(
    products: List<ProductEntity>,
    onBack: () -> Unit,
    onCreateSale: (
        customerName: String,
        customerPhone: String,
        lines: List<DraftSaleLine>,
        invDiscountPct: Double,
        invDiscountFixed: Double,
        paidAmount: Double,
        notes: String
    ) -> Unit
) {
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var invDiscPctText by remember { mutableStateOf("0") }
    var invDiscFixedText by remember { mutableStateOf("0") }
    var paidManuallyEdited by remember { mutableStateOf(false) }
    var paidText by remember { mutableStateOf("") }
    var showProductPicker by remember { mutableStateOf(false) }
    var lineToAdd by remember { mutableStateOf<ProductEntity?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val draftLines = remember { mutableStateListOf<DraftSaleLine>() }

    val invDiscPct = MoneyFormat.parseDoubleOrZero(invDiscPctText).coerceIn(0.0, 100.0)
    val invDiscFixed = MoneyFormat.parseDoubleOrZero(invDiscFixedText).coerceAtLeast(0.0)
    val totals = AccountingEngine.computeSaleTotals(draftLines, invDiscPct, invDiscFixed)

    val effectivePaidText = if (paidManuallyEdited) paidText else MoneyFormat.formatNumber(totals.totalAmount)
    val paidValue = if (paidManuallyEdited) MoneyFormat.parseDoubleOrZero(paidText).coerceIn(0.0, totals.totalAmount) else totals.totalAmount
    val remainingValue = MoneyFormat.round2((totals.totalAmount - paidValue).coerceAtLeast(0.0))

    Scaffold(
        containerColor = AlabasterBg,
        topBar = {
            TopAppBar(
                title = { Text("إنشاء فاتورة بيع جديدة") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CleanCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("بيانات العميل")
                    UpvcTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = "اسم العميل (اختياري — الافتراضي نقدي)",
                        modifier = Modifier.testTag("sale_customer_input")
                    )
                    UpvcTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it },
                        label = "رقم الهاتف",
                        keyboardType = KeyboardType.Phone
                    )
                }
            }

            CleanCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(
                        title = "أصناف الفاتورة (${draftLines.size})",
                        actionLabel = "+ إضافة صنف",
                        onActionClick = { showProductPicker = true }
                    )
                    if (draftLines.isEmpty()) {
                        OutlinedButton(
                            onClick = { showProductPicker = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sale_add_item_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("اختر صنفاً من المخزون")
                        }
                    } else {
                        totals.lines.forEachIndexed { idx, line ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AlabasterBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(line.productName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { draftLines.removeAt(idx) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "إزالة", tint = LossRed, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Text(
                                        "الكمية: ${MoneyFormat.formatNumber(line.quantity)} ${line.unit} × ${MoneyFormat.formatCompact(line.unitSalePrice)}  |  خصم البند: ${MoneyFormat.formatCompact(line.lineDiscountTotal)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("الصافي: ${MoneyFormat.formatEgp(line.netLineRevenue)}", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                                        Text(
                                            "${if (line.lineProfit >= 0) "ربح" else "خسارة"}: ${MoneyFormat.formatCompact(line.lineProfit)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = profitColor(line.lineProfit)
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { showProductPicker = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("إضافة صنف آخر")
                        }
                    }
                }
            }

            CleanCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("خصم على الفاتورة بالكامل والدفع")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UpvcTextField(
                            value = invDiscPctText,
                            onValueChange = { invDiscPctText = it },
                            label = "خصم % على الفاتورة",
                            keyboardType = KeyboardType.Decimal,
                            suffixText = "%",
                            modifier = Modifier.weight(1f)
                        )
                        UpvcTextField(
                            value = invDiscFixedText,
                            onValueChange = { invDiscFixedText = it },
                            label = "خصم يدوي بالجنيه",
                            keyboardType = KeyboardType.Decimal,
                            suffixText = "ج.م",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    UpvcTextField(
                        value = effectivePaidText,
                        onValueChange = { paidManuallyEdited = true; paidText = it },
                        label = "المبلغ المدفوع",
                        keyboardType = KeyboardType.Decimal,
                        suffixText = "ج.م",
                        modifier = Modifier.testTag("sale_paid_input")
                    )
                    UpvcTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = "ملاحظات الفاتورة",
                        singleLine = false
                    )
                }
            }

            // Live Totals & Profit Summary Card
            CleanCard(containerColor = EmeraldSoft, borderColor = EmeraldPrimary.copy(alpha = 0.25f)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ملخص الفاتورة والأرباح (مباشر)", style = MaterialTheme.typography.titleSmall, color = EmeraldDeep)
                    DetailLine("الإجمالي قبل الخصم:", MoneyFormat.formatEgp(totals.subtotal))
                    DetailLine("خصم الأصناف:", MoneyFormat.formatEgp(totals.lineDiscountsTotal), GoldAccent)
                    DetailLine("خصم الفاتورة الكلي:", MoneyFormat.formatEgp(totals.invoiceDiscountTotal), GoldAccent)
                    DetailLine("إجمالي الخصومات:", MoneyFormat.formatEgp(totals.totalDiscount), GoldAccent)
                    HorizontalDivider(color = BorderLight)
                    DetailLine("الصافي المطلوب:", MoneyFormat.formatEgp(totals.totalAmount), EmeraldPrimary)
                    DetailLine("المدفوع / المتبقي:", "${MoneyFormat.formatCompact(paidValue)}  /  ${MoneyFormat.formatCompact(remainingValue)}", if (remainingValue > 0.01) LossRed else SuccessGreen)
                    HorizontalDivider(color = BorderLight)
                    DetailLine("التكلفة الفعلية:", MoneyFormat.formatEgp(totals.totalCost), InkSecondary)
                    DetailLine(
                        if (totals.profit >= 0) "صافي ربح الفاتورة:" else "تحذير! خسارة الفاتورة:",
                        MoneyFormat.formatEgp(totals.profit),
                        profitColor(totals.profit)
                    )
                }
            }

            errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LossRed) }

            Button(
                onClick = {
                    if (draftLines.isEmpty()) {
                        errorMsg = "يرجى إضافة صنف واحد على الأقل للفاتورة"
                        return@Button
                    }
                    errorMsg = null
                    onCreateSale(customerName, customerPhone, draftLines.toList(), invDiscPct, invDiscFixed, paidValue, notes)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_sale_invoice_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("حفظ الفاتورة وتحديث المخزون", style = MaterialTheme.typography.titleSmall)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showProductPicker) {
        ModalBottomSheet(onDismissRequest = { showProductPicker = false }, containerColor = Color.White) {
            var q by remember { mutableStateOf("") }
            val filtered = products.filter {
                q.isBlank() || it.name.contains(q, true) || it.code.contains(q, true)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("اختر صنفاً من المخزون", style = MaterialTheme.typography.titleMedium)
                UpvcTextField(value = q, onValueChange = { q = it }, label = "بحث...", leadingIcon = Icons.Outlined.Search)
                if (filtered.isEmpty()) {
                    Text("لا توجد أصناف متاحة في المخزون.", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                } else {
                    LazyColumn(
                        modifier = Modifier.height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.id }) { p ->
                            val afterDisc = AccountingEngine.calculatePriceAfterDiscount(p.salePrice, p.discountPercent)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (p.quantity > 0) AlabasterBg else LossSoft.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showProductPicker = false
                                        lineToAdd = p
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(p.name, style = MaterialTheme.typography.titleSmall)
                                        Text("متاح: ${MoneyFormat.formatNumber(p.quantity)} ${p.unit} • تكلفة: ${MoneyFormat.formatCompact(p.purchasePrice)}", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                    }
                                    Text(MoneyFormat.formatCompact(afterDisc), style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    lineToAdd?.let { product ->
        val alreadyUsed = draftLines.filter { it.productId == product.id }.sumOf { it.quantity }
        val maxAvailable = MoneyFormat.round2((product.quantity - alreadyUsed).coerceAtLeast(0.0))
        AddSaleLineDialog(
            product = product,
            maxAvailable = maxAvailable,
            onDismiss = { lineToAdd = null },
            onAdd = { line ->
                draftLines.add(line)
                lineToAdd = null
                errorMsg = null
            }
        )
    }
}

@Composable
private fun AddSaleLineDialog(
    product: ProductEntity,
    maxAvailable: Double,
    onDismiss: () -> Unit,
    onAdd: (DraftSaleLine) -> Unit
) {
    var qtyText by remember { mutableStateOf(if (maxAvailable >= 1.0) "1" else MoneyFormat.formatNumber(maxAvailable)) }
    var priceText by remember { mutableStateOf(MoneyFormat.formatNumber(product.salePrice)) }
    var pctText by remember { mutableStateOf(MoneyFormat.formatNumber(product.discountPercent)) }
    var fixedText by remember { mutableStateOf("0") }
    var err by remember { mutableStateOf<String?>(null) }

    val qty = MoneyFormat.parseDoubleOrZero(qtyText)
    val price = MoneyFormat.parseDoubleOrZero(priceText)
    val pct = MoneyFormat.parseDoubleOrZero(pctText).coerceIn(0.0, 100.0)
    val fixed = MoneyFormat.parseDoubleOrZero(fixedText).coerceAtLeast(0.0)
    val subtotal = MoneyFormat.round2(qty * price)
    val lineDisc = MoneyFormat.round2((subtotal * pct / 100.0 + fixed).coerceAtMost(subtotal))
    val lineTotal = MoneyFormat.round2((subtotal - lineDisc).coerceAtLeast(0.0))
    val lineProfit = MoneyFormat.round2(lineTotal - qty * product.purchasePrice)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text(product.name, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "المتوفر حالياً: ${MoneyFormat.formatNumber(maxAvailable)} ${product.unit}  •  التكلفة: ${MoneyFormat.formatCompact(product.purchasePrice)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary
                )
                UpvcTextField(value = qtyText, onValueChange = { qtyText = it; err = null }, label = "الكمية *", keyboardType = KeyboardType.Decimal, suffixText = product.unit)
                UpvcTextField(value = priceText, onValueChange = { priceText = it }, label = "سعر البيع الأصلي للوحدة", keyboardType = KeyboardType.Decimal, suffixText = "ج.م")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UpvcTextField(value = pctText, onValueChange = { pctText = it }, label = "خصم %", keyboardType = KeyboardType.Decimal, suffixText = "%", modifier = Modifier.weight(1f))
                    UpvcTextField(value = fixedText, onValueChange = { fixedText = it }, label = "خصم يدوي", keyboardType = KeyboardType.Decimal, suffixText = "ج.م", modifier = Modifier.weight(1f))
                }
                Surface(shape = RoundedCornerShape(10.dp), color = EmeraldSoft) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("السعر بعد الخصم: ${MoneyFormat.formatEgp(lineTotal)}", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                        Text(
                            "الربح المتوقع لهذا البند: ${MoneyFormat.formatEgp(lineProfit)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = profitColor(lineProfit)
                        )
                    }
                }
                err?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = LossRed) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        qty <= 0.0 -> err = "الكمية يجب أن تكون أكبر من صفر"
                        qty > maxAvailable + 0.0001 -> err = "الكمية تتجاوز المتوفر في المخزون"
                        else -> onAdd(
                            DraftSaleLine(
                                productId = product.id,
                                productName = product.name,
                                productCode = product.code,
                                unit = product.unit,
                                availableStock = maxAvailable,
                                unitCost = product.purchasePrice,
                                unitSalePrice = price,
                                quantity = qty,
                                discountPercent = pct,
                                discountFixed = fixed
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) { Text("إضافة للفاتورة") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaleDetailScreen(
    data: SaleInvoiceWithItems,
    onBack: () -> Unit,
    onRecordPayment: (Double) -> Unit,
    onSavePdfUri: (android.net.Uri) -> Unit,
    onSharePdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onDelete: () -> Unit
) {
    val inv = data.invoice
    var showPayDialog by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onSavePdfUri(uri)
    }

    Scaffold(
        containerColor = AlabasterBg,
        topBar = {
            TopAppBar(
                title = { Text("فاتورة ${inv.invoiceNumber}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = onPrintPdf) {
                        Icon(Icons.Outlined.Print, contentDescription = "طباعة", tint = EmeraldPrimary)
                    }
                    IconButton(onClick = onSharePdf) {
                        Icon(Icons.Outlined.Share, contentDescription = "مشاركة PDF", tint = EmeraldPrimary)
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف الفاتورة", tint = LossRed)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CleanCard(containerColor = EmeraldPrimary, borderColor = EmeraldPrimary) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(inv.customerName, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        if (inv.customerPhone.isNotBlank()) {
                            Text("الهاتف: ${inv.customerPhone}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                        }
                        Text("التاريخ والوقت (القاهرة): ${CairoTime.formatDateTime(inv.createdAt)}", style = MaterialTheme.typography.labelSmall, color = GoldSoft)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("الصافي النهائي", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                                Text(MoneyFormat.formatEgp(inv.totalAmount), style = MaterialTheme.typography.titleLarge, color = Color.White)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(if (inv.profit >= 0) "ربح الفاتورة" else "خسارة الفاتورة", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                                Text(MoneyFormat.formatEgp(inv.profit), style = MaterialTheme.typography.titleLarge, color = if (inv.profit >= 0) GoldSoft else Color(0xFFFFC1C1))
                            }
                        }
                    }
                }
            }

            // PDF Actions Row
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { savePdfLauncher.launch("${inv.invoiceNumber}.pdf") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("حفظ PDF", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onSharePdf,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مشاركة", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onPrintPdf,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("طباعة", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Payment Status Card
            item {
                CleanCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle("تفاصيل الحساب والسداد")
                        DetailLine("الإجمالي قبل الخصم:", MoneyFormat.formatEgp(inv.subtotal))
                        DetailLine("إجمالي الخصومات:", MoneyFormat.formatEgp(inv.totalDiscount), GoldAccent)
                        DetailLine("الصافي المطلوب:", MoneyFormat.formatEgp(inv.totalAmount), EmeraldPrimary)
                        DetailLine("التكلفة الفعلية للأصناف:", MoneyFormat.formatEgp(inv.totalCost), InkSecondary)
                        DetailLine("المدفوع:", MoneyFormat.formatEgp(inv.paidAmount), SuccessGreen)
                        DetailLine("المتبقي على العميل:", MoneyFormat.formatEgp(inv.remainingAmount), if (inv.remainingAmount > 0.01) LossRed else SuccessGreen)
                        if (inv.notes.isNotBlank()) {
                            HorizontalDivider(color = BorderLight)
                            Text("ملاحظات: ${inv.notes}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                        if (inv.remainingAmount > 0.01) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = { showPayDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                            ) {
                                Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تسجيل دفعة تحصيل جديدة")
                            }
                        }
                    }
                }
            }

            item { SectionTitle("الأصناف داخل الفاتورة (${data.items.size})") }

            items(data.items, key = { it.id }) { item ->
                CleanCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.productName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            StatusPill(
                                text = "${if (item.lineProfit >= 0) "ربح" else "خسارة"} ${MoneyFormat.formatCompact(item.lineProfit)}",
                                containerColor = profitSoftColor(item.lineProfit),
                                contentColor = profitColor(item.lineProfit)
                            )
                        }
                        Text(
                            "الكمية: ${MoneyFormat.formatNumber(item.quantity)} ${item.unit} • سعر البيع: ${MoneyFormat.formatCompact(item.unitSalePrice)} • التكلفة: ${MoneyFormat.formatCompact(item.unitCost)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            val totalDisc = item.lineDiscountTotal + item.allocatedInvoiceDiscount
                            Text("الخصم المطبق: ${MoneyFormat.formatCompact(totalDisc)}", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                            Text("الصافي: ${MoneyFormat.formatEgp(item.netLineRevenue)}", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showPayDialog) {
        RecordPaymentDialog(
            title = "تحصيل دفعة من ${inv.customerName}",
            remaining = inv.remainingAmount,
            onDismiss = { showPayDialog = false },
            onConfirm = { amount ->
                showPayDialog = false
                onRecordPayment(amount)
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = Color.White,
            title = { Text("حذف الفاتورة واسترجاع المخزون") },
            text = { Text("سيتم حذف الفاتورة ${inv.invoiceNumber} واسترجاع جميع الكميات المباعة إلى المخزون تلقائياً. هل تريد المتابعة؟") },
            confirmButton = {
                Button(
                    onClick = { confirmDelete = false; onDelete() },
                    colors = ButtonDefaults.buttonColors(containerColor = LossRed)
                ) { Text("نعم، حذف واسترجاع") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
internal fun RecordPaymentDialog(
    title: String,
    remaining: Double,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var text by remember { mutableStateOf(MoneyFormat.formatNumber(remaining)) }
    val amount = MoneyFormat.parseDoubleOrZero(text).coerceIn(0.0, remaining)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("المبلغ المتبقي حالياً: ${MoneyFormat.formatEgp(remaining)}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                UpvcTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = "قيمة الدفعة المسددة",
                    keyboardType = KeyboardType.Decimal,
                    suffixText = "ج.م"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (amount > 0.0) onConfirm(amount) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) { Text("تأكيد السداد") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
