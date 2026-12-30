package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AccountingEngine
import com.example.core.CairoTime
import com.example.core.DatePeriod
import com.example.core.DateRange
import com.example.core.MoneyFormat
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseInvoiceWithItems
import com.example.data.repository.DraftPurchaseLine
import com.example.ui.components.CleanCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PeriodFilterRow
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusPill
import com.example.ui.components.UpvcTextField
import com.example.ui.components.paymentStatusColors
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
import com.example.ui.theme.SuccessGreen

@Composable
fun PurchasesListScreen(
    purchases: List<PurchaseInvoiceWithItems>,
    onNewPurchase: () -> Unit,
    onOpenPurchase: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var period by remember { mutableStateOf(DatePeriod.ALL) }
    var customStart by remember { mutableStateOf<Long?>(null) }
    var customEnd by remember { mutableStateOf<Long?>(null) }

    val filtered = remember(purchases, searchQuery, period, customStart, customEnd) {
        val range = DateRange.forPeriod(period, customStart, customEnd)
        val q = searchQuery.trim()
        purchases.filter { item ->
            val inv = item.invoice
            range.contains(inv.createdAt) && (q.isEmpty() ||
                inv.invoiceNumber.contains(q, true) ||
                inv.supplierName.contains(q, true) ||
                inv.supplierPhone.contains(q, true))
        }
    }

    val totalPurchases = remember(filtered) { filtered.sumOf { it.invoice.totalAmount } }
    val totalDue = remember(filtered) { filtered.sumOf { it.invoice.remainingAmount } }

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
                        Text("إجمالي المشتريات", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        Text(MoneyFormat.formatEgp(totalPurchases), style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("المتبقي للموردين", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        Text(MoneyFormat.formatEgp(totalDue), style = MaterialTheme.typography.titleLarge, color = if (totalDue > 0) GoldSoft else Color.White)
                    }
                }
            }
        }

        item {
            UpvcTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "بحث بالمورد أو الهاتف أو رقم الفاتورة",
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

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = if (purchases.isEmpty()) "لا توجد فواتير شراء مسجلة" else "لا توجد نتائج مطابقة",
                    description = "سجّل مشتريات الخامات من الموردين ليتم تحديث كميات المخزون ومتوسط التكلفة تلقائياً.",
                    icon = Icons.Outlined.AddShoppingCart,
                    actionLabel = if (purchases.isEmpty()) "تسجيل فاتورة شراء" else null,
                    onActionClick = if (purchases.isEmpty()) onNewPurchase else null
                )
            }
        } else {
            items(filtered, key = { it.invoice.id }) { data ->
                val inv = data.invoice
                val (payBg, payFg) = paymentStatusColors(inv.remainingAmount)
                CleanCard(onClick = { onOpenPurchase(inv.id) }) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(inv.supplierName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                Text(
                                    "${inv.invoiceNumber} • ${CairoTime.formatDateTime(inv.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                            }
                            StatusPill(
                                text = if (inv.remainingAmount <= 0.01) "خالصة" else "متبقي ${MoneyFormat.formatCompact(inv.remainingAmount)}",
                                containerColor = payBg,
                                contentColor = payFg
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = BorderLight.copy(alpha = 0.7f))
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${data.items.size} صنف • مدفوع: ${MoneyFormat.formatCompact(inv.paidAmount)}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            Text(MoneyFormat.formatEgp(inv.totalAmount), style = MaterialTheme.typography.titleSmall, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewPurchaseInvoiceScreen(
    products: List<ProductEntity>,
    onBack: () -> Unit,
    onCreatePurchase: (
        supplierName: String,
        supplierPhone: String,
        lines: List<DraftPurchaseLine>,
        paidAmount: Double,
        notes: String
    ) -> Unit
) {
    var supplierName by remember { mutableStateOf("") }
    var supplierPhone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var paidManuallyEdited by remember { mutableStateOf(false) }
    var paidText by remember { mutableStateOf("") }
    var showProductPicker by remember { mutableStateOf(false) }
    var lineToAdd by remember { mutableStateOf<ProductEntity?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val draftLines = remember { mutableStateListOf<DraftPurchaseLine>() }

    val totalAmount = MoneyFormat.round2(draftLines.sumOf { it.quantity * it.unitPurchasePrice })
    val effectivePaidText = if (paidManuallyEdited) paidText else MoneyFormat.formatNumber(totalAmount)
    val paidValue = if (paidManuallyEdited) MoneyFormat.parseDoubleOrZero(paidText).coerceIn(0.0, totalAmount) else totalAmount
    val remainingValue = MoneyFormat.round2((totalAmount - paidValue).coerceAtLeast(0.0))

    Scaffold(
        containerColor = AlabasterBg,
        topBar = {
            TopAppBar(
                title = { Text("تسجيل فاتورة شراء جديدة") },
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
                    SectionTitle("بيانات المورد")
                    UpvcTextField(value = supplierName, onValueChange = { supplierName = it }, label = "اسم المورد")
                    UpvcTextField(value = supplierPhone, onValueChange = { supplierPhone = it }, label = "رقم هاتف المورد", keyboardType = KeyboardType.Phone)
                }
            }

            CleanCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(
                        title = "الخامات المشتراة (${draftLines.size})",
                        actionLabel = "+ إضافة صنف",
                        onActionClick = { showProductPicker = true }
                    )
                    if (draftLines.isEmpty()) {
                        OutlinedButton(
                            onClick = { showProductPicker = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("اختر صنفاً لإضافته للمخزون")
                        }
                    } else {
                        draftLines.forEachIndexed { idx, line ->
                            Surface(shape = RoundedCornerShape(12.dp), color = AlabasterBg, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(line.productName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${MoneyFormat.formatNumber(line.quantity)} ${line.unit} × ${MoneyFormat.formatCompact(line.unitPurchasePrice)} = ${MoneyFormat.formatEgp(line.quantity * line.unitPurchasePrice)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                    IconButton(onClick = { draftLines.removeAt(idx) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = LossRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            CleanCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("السداد والملاحظات")
                    UpvcTextField(
                        value = effectivePaidText,
                        onValueChange = { paidManuallyEdited = true; paidText = it },
                        label = "المبلغ المدفوع للمورد",
                        keyboardType = KeyboardType.Decimal,
                        suffixText = "ج.م"
                    )
                    UpvcTextField(value = notes, onValueChange = { notes = it }, label = "ملاحظات", singleLine = false)
                }
            }

            CleanCard(containerColor = EmeraldSoft, borderColor = EmeraldPrimary.copy(alpha = 0.2f)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailLine("إجمالي تكلفة المشتريات:", MoneyFormat.formatEgp(totalAmount), EmeraldPrimary)
                    DetailLine("المدفوع:", MoneyFormat.formatEgp(paidValue), SuccessGreen)
                    DetailLine("المتبقي للمورد:", MoneyFormat.formatEgp(remainingValue), if (remainingValue > 0.01) LossRed else SuccessGreen)
                    Text(
                        "ملاحظة: عند الحفظ سيتم إضافة الكميات تلقائياً للمخزون وتحديث متوسط سعر التكلفة بدقة.",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldDeep
                    )
                }
            }

            errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LossRed) }

            Button(
                onClick = {
                    if (draftLines.isEmpty()) {
                        errorMsg = "أضف صنفاً واحداً على الأقل لفاتورة الشراء"
                        return@Button
                    }
                    onCreatePurchase(supplierName, supplierPhone, draftLines.toList(), paidValue, notes)
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("حفظ فاتورة الشراء وتحديث المخزون", style = MaterialTheme.typography.titleSmall)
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
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("اختر الصنف المشترى", style = MaterialTheme.typography.titleMedium)
                UpvcTextField(value = q, onValueChange = { q = it }, label = "بحث...", leadingIcon = Icons.Outlined.Search)
                if (filtered.isEmpty()) {
                    Text("أضف الصنف أولاً من شاشة الأصناف ثم سجّل فاتورة الشراء.", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                } else {
                    LazyColumn(modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filtered, key = { it.id }) { p ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AlabasterBg,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    showProductPicker = false
                                    lineToAdd = p
                                }
                            ) {
                                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text(p.name, style = MaterialTheme.typography.titleSmall)
                                        Text("الرصيد الحالي: ${MoneyFormat.formatNumber(p.quantity)} ${p.unit}", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                    }
                                    Text(MoneyFormat.formatCompact(p.purchasePrice), style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    lineToAdd?.let { product ->
        var qtyText by remember { mutableStateOf("1") }
        var priceText by remember { mutableStateOf(MoneyFormat.formatNumber(product.purchasePrice)) }
        val qty = MoneyFormat.parseDoubleOrZero(qtyText)
        val price = MoneyFormat.parseDoubleOrZero(priceText)
        val newAvgCost = AccountingEngine.calculateWeightedAverageCost(product.quantity, product.purchasePrice, qty, price)

        AlertDialog(
            onDismissRequest = { lineToAdd = null },
            containerColor = Color.White,
            title = { Text(product.name, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UpvcTextField(value = qtyText, onValueChange = { qtyText = it }, label = "الكمية المشتراة", keyboardType = KeyboardType.Decimal, suffixText = product.unit)
                    UpvcTextField(value = priceText, onValueChange = { priceText = it }, label = "سعر شراء الوحدة", keyboardType = KeyboardType.Decimal, suffixText = "ج.م")
                    Surface(shape = RoundedCornerShape(10.dp), color = GoldSoft) {
                        Column(Modifier.fillMaxWidth().padding(10.dp)) {
                            Text("إجمالي البند: ${MoneyFormat.formatEgp(qty * price)}", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                            Text("متوسط التكلفة الجديد: ${MoneyFormat.formatEgp(newAvgCost)}", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (qty > 0.0 && price >= 0.0) {
                            draftLines.add(
                                DraftPurchaseLine(
                                    productId = product.id,
                                    productName = product.name,
                                    productCode = product.code,
                                    unit = product.unit,
                                    quantity = qty,
                                    unitPurchasePrice = price
                                )
                            )
                            lineToAdd = null
                            errorMsg = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { lineToAdd = null }) { Text("إلغاء") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseDetailScreen(
    data: PurchaseInvoiceWithItems,
    onBack: () -> Unit,
    onRecordPayment: (Double) -> Unit,
    onDelete: () -> Unit
) {
    val inv = data.invoice
    var showPayDialog by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = AlabasterBg,
        topBar = {
            TopAppBar(
                title = { Text("فاتورة شراء ${inv.invoiceNumber}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = LossRed)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CleanCard(containerColor = EmeraldPrimary, borderColor = EmeraldPrimary) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(inv.supplierName, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        if (inv.supplierPhone.isNotBlank()) {
                            Text("الهاتف: ${inv.supplierPhone}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                        }
                        Text("التاريخ والوقت (القاهرة): ${CairoTime.formatDateTime(inv.createdAt)}", style = MaterialTheme.typography.labelSmall, color = GoldSoft)
                        Spacer(modifier = Modifier.height(6.dp))
                        DetailLine("الإجمالي:", MoneyFormat.formatEgp(inv.totalAmount), Color.White)
                        DetailLine("المدفوع:", MoneyFormat.formatEgp(inv.paidAmount), GoldSoft)
                        DetailLine("المتبقي للمورد:", MoneyFormat.formatEgp(inv.remainingAmount), Color.White)
                    }
                }
            }

            if (inv.remainingAmount > 0.01) {
                item {
                    Button(
                        onClick = { showPayDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تسجيل دفعة سداد للمورد")
                    }
                }
            }

            if (inv.notes.isNotBlank()) {
                item {
                    CleanCard { Text("ملاحظات: ${inv.notes}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp), color = InkSecondary) }
                }
            }

            item { SectionTitle("الأصناف المشتراة (${data.items.size})") }
            items(data.items, key = { it.id }) { item ->
                CleanCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.productName, style = MaterialTheme.typography.titleSmall)
                            Text("${MoneyFormat.formatNumber(item.quantity)} ${item.unit} × ${MoneyFormat.formatCompact(item.unitPurchasePrice)}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                        Text(MoneyFormat.formatEgp(item.lineTotal), style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                    }
                }
            }
        }
    }

    if (showPayDialog) {
        RecordPaymentDialog(
            title = "سداد دفعة للمورد ${inv.supplierName}",
            remaining = inv.remainingAmount,
            onDismiss = { showPayDialog = false },
            onConfirm = { amount -> showPayDialog = false; onRecordPayment(amount) }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = Color.White,
            title = { Text("حذف فاتورة الشراء") },
            text = { Text("سيتم حذف الفاتورة ${inv.invoiceNumber} وخصم الكميات المضافة من المخزون. هل تريد المتابعة؟") },
            confirmButton = {
                Button(onClick = { confirmDelete = false; onDelete() }, colors = ButtonDefaults.buttonColors(containerColor = LossRed)) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("إلغاء") } }
        )
    }
}
