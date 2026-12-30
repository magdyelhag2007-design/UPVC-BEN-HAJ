package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Discount
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AccountingEngine
import com.example.core.AppConstants
import com.example.core.CairoTime
import com.example.core.MoneyFormat
import com.example.data.local.ProductEntity
import com.example.data.local.SaleItemEntity
import com.example.ui.components.CleanCard
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusPill
import com.example.ui.components.UpvcTextField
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
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningSoft

@Composable
fun InventoryScreen(
    products: List<ProductEntity>,
    initialLowStockOnly: Boolean = false,
    onAddProduct: () -> Unit,
    onOpenProduct: (Long) -> Unit,
    onQuickUpdateDiscount: (Long, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var lowStockOnly by remember(initialLowStockOnly) { mutableStateOf(initialLowStockOnly) }
    var discountDialogProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val filteredProducts = remember(products, searchQuery, selectedCategory, lowStockOnly) {
        products.filter { p ->
            val q = searchQuery.trim()
            val matchesSearch = q.isEmpty() ||
                p.name.contains(q, ignoreCase = true) ||
                p.code.contains(q, ignoreCase = true) ||
                p.category.contains(q, ignoreCase = true) ||
                p.notes.contains(q, ignoreCase = true)
            val matchesCat = selectedCategory == "الكل" || p.category == selectedCategory
            val matchesLow = !lowStockOnly || p.quantity <= p.minStockAlert
            matchesSearch && matchesCat && matchesLow
        }
    }

    val totalCapital = remember(products) {
        products.sumOf { it.quantity * it.purchasePrice }
    }
    val lowCount = remember(products) { products.count { it.quantity <= it.minStockAlert } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary Strip
        item {
            CleanCard(containerColor = EmeraldPrimary, borderColor = EmeraldPrimary) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "رأس المال في المخزون (بالتكلفة)",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = MoneyFormat.formatEgp(totalCapital),
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        StatusPill(
                            text = "${products.size} صنف",
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White
                        )
                        if (lowCount > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusPill(
                                text = "$lowCount منخفض",
                                containerColor = GoldSoft,
                                contentColor = Color(0xFF6B4F17)
                            )
                        }
                    }
                }
            }
        }

        // Search
        item {
            UpvcTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "بحث بالاسم أو الكود أو التصنيف",
                leadingIcon = Icons.Outlined.Search,
                modifier = Modifier.testTag("inventory_search_input")
            )
        }

        // Category + Low Stock Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = lowStockOnly,
                    onClick = { lowStockOnly = !lowStockOnly },
                    label = { Text("نواقص المخزون ($lowCount)") },
                    leadingIcon = {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = WarningAmber,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White,
                        containerColor = Color.White
                    )
                )
                val cats = listOf("الكل") + AppConstants.PRODUCT_CATEGORIES
                cats.forEach { cat ->
                    val selected = selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White
                        )
                    )
                }
            }
        }

        if (filteredProducts.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = if (products.isEmpty()) "المخزون فارغ حالياً" else "لا توجد أصناف مطابقة للبحث",
                    description = if (products.isEmpty()) {
                        "أضف خامات ومستلزمات PVC وUPVC مع أسعار الشراء والبيع ونسب الخصم لتظهر هنا وتُحسب الأرباح تلقائياً."
                    } else {
                        "جرب تغيير كلمات البحث أو إزالة فلتر التصنيف."
                    },
                    icon = Icons.Outlined.Inventory2,
                    actionLabel = if (products.isEmpty()) "إضافة أول صنف" else null,
                    onActionClick = if (products.isEmpty()) onAddProduct else null
                )
            }
        } else {
            items(filteredProducts, key = { it.id }) { product ->
                ProductCard(
                    product = product,
                    onClick = { onOpenProduct(product.id) },
                    onQuickDiscountClick = { discountDialogProduct = product }
                )
            }
        }
    }

    discountDialogProduct?.let { target ->
        QuickDiscountDialog(
            product = target,
            onDismiss = { discountDialogProduct = null },
            onSave = { newPct ->
                onQuickUpdateDiscount(target.id, newPct)
                discountDialogProduct = null
            }
        )
    }
}

@Composable
private fun ProductCard(
    product: ProductEntity,
    onClick: () -> Unit,
    onQuickDiscountClick: () -> Unit
) {
    val isLow = product.quantity <= product.minStockAlert
    val finalPrice = AccountingEngine.calculatePriceAfterDiscount(product.salePrice, product.discountPercent)
    val unitProfit = MoneyFormat.round2(finalPrice - product.purchasePrice)

    CleanCard(
        onClick = onClick,
        borderColor = if (isLow) WarningAmber.copy(alpha = 0.5f) else BorderLight,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (product.code.isNotBlank()) {
                            StatusPill(product.code, containerColor = EmeraldSoft, contentColor = EmeraldDeep)
                        }
                        Text(
                            text = product.category,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onQuickDiscountClick,
                    modifier = Modifier.testTag("quick_discount_${product.id}")
                ) {
                    Icon(
                        Icons.Outlined.Discount,
                        contentDescription = "تعديل الخصم",
                        tint = GoldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = BorderLight.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("الكمية المتوفرة", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    Spacer(modifier = Modifier.height(2.dp))
                    StatusPill(
                        text = "${MoneyFormat.formatNumber(product.quantity)} ${product.unit}" + if (isLow) " (منخفض)" else "",
                        containerColor = if (isLow) WarningSoft else EmeraldSoft,
                        contentColor = if (isLow) WarningAmber else EmeraldDeep
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("سعر الشراء", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    Text(
                        text = MoneyFormat.formatCompact(product.purchasePrice),
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (product.discountPercent > 0) "بعد خصم ${MoneyFormat.formatPercent(product.discountPercent)}" else "سعر البيع",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (product.discountPercent > 0) GoldAccent else InkSecondary
                    )
                    if (product.discountPercent > 0) {
                        Text(
                            text = MoneyFormat.formatCompact(product.salePrice),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                    Text(
                        text = MoneyFormat.formatCompact(finalPrice),
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (unitProfit >= 0) "هامش الربح/وحدة: +${MoneyFormat.formatCompact(unitProfit)}"
                    else "تنبيه بيع بخسارة: ${MoneyFormat.formatCompact(unitProfit)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = profitColor(unitProfit)
                )
                Text(
                    text = "تحديث: ${CairoTime.formatShortDate(product.updatedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary
                )
            }
        }
    }
}

@Composable
private fun QuickDiscountDialog(
    product: ProductEntity,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var percentText by remember { mutableStateOf(MoneyFormat.formatNumber(product.discountPercent)) }
    var fixedText by remember { mutableStateOf("") }
    val pct = MoneyFormat.parseDoubleOrZero(percentText).coerceIn(0.0, 100.0)
    val fixedPreview = MoneyFormat.parseDoubleOrZero(fixedText).coerceAtLeast(0.0)
    val finalPreview = AccountingEngine.calculatePriceAfterDiscount(product.salePrice, pct, fixedPreview)
    val discAmount = MoneyFormat.round2(product.salePrice - finalPreview)
    val unitProfit = MoneyFormat.round2(finalPreview - product.purchasePrice)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("حاسبة وتعديل الخصم • ${product.name}", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                UpvcTextField(
                    value = percentText,
                    onValueChange = { percentText = it },
                    label = "نسبة الخصم الدائمة للصنف (%)",
                    keyboardType = KeyboardType.Decimal,
                    suffixText = "%"
                )
                UpvcTextField(
                    value = fixedText,
                    onValueChange = { fixedText = it },
                    label = "معاينة خصم يدوي إضافي (ج.م)",
                    keyboardType = KeyboardType.Decimal,
                    suffixText = "ج.م",
                    supportingText = "للمعاينة السريعة فقط — يمكنك تطبيقه داخل الفاتورة"
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSoft
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("السعر الأصلي:", style = MaterialTheme.typography.bodySmall)
                            Text(MoneyFormat.formatEgp(product.salePrice), style = MaterialTheme.typography.labelLarge)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("قيمة الخصم:", style = MaterialTheme.typography.bodySmall)
                            Text(MoneyFormat.formatEgp(discAmount), style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                        }
                        HorizontalDivider(color = BorderLight)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("السعر النهائي:", style = MaterialTheme.typography.titleSmall)
                            Text(MoneyFormat.formatEgp(finalPreview), style = MaterialTheme.typography.titleSmall, color = EmeraldPrimary)
                        }
                        Text(
                            text = if (unitProfit >= 0) "صافي ربح الوحدة: ${MoneyFormat.formatEgp(unitProfit)}"
                            else "تحذير! السعر أقل من التكلفة بمقدار ${MoneyFormat.formatEgp(-unitProfit)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = profitColor(unitProfit)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(pct) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) { Text("حفظ الخصم") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorScreen(
    existingProduct: ProductEntity?,
    defaultLowStockThreshold: Double,
    onBack: () -> Unit,
    onSave: (ProductEntity) -> Unit
) {
    var name by remember(existingProduct) { mutableStateOf(existingProduct?.name ?: "") }
    var code by remember(existingProduct) { mutableStateOf(existingProduct?.code ?: "") }
    var category by remember(existingProduct) { mutableStateOf(existingProduct?.category ?: AppConstants.PRODUCT_CATEGORIES.first()) }
    var purchasePrice by remember(existingProduct) { mutableStateOf(existingProduct?.let { MoneyFormat.formatNumber(it.purchasePrice) } ?: "") }
    var salePrice by remember(existingProduct) { mutableStateOf(existingProduct?.let { MoneyFormat.formatNumber(it.salePrice) } ?: "") }
    var quantity by remember(existingProduct) { mutableStateOf(existingProduct?.let { MoneyFormat.formatNumber(it.quantity) } ?: "0") }
    var unit by remember(existingProduct) { mutableStateOf(existingProduct?.unit ?: AppConstants.MEASUREMENT_UNITS.first()) }
    var discountPercent by remember(existingProduct) { mutableStateOf(existingProduct?.let { MoneyFormat.formatNumber(it.discountPercent) } ?: "0") }
    var minStockAlert by remember(existingProduct) { mutableStateOf(existingProduct?.let { MoneyFormat.formatNumber(it.minStockAlert) } ?: MoneyFormat.formatNumber(defaultLowStockThreshold)) }
    var notes by remember(existingProduct) { mutableStateOf(existingProduct?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val pPriceVal = MoneyFormat.parseDoubleOrZero(purchasePrice)
    val sPriceVal = MoneyFormat.parseDoubleOrZero(salePrice)
    val discVal = MoneyFormat.parseDoubleOrZero(discountPercent).coerceIn(0.0, 100.0)
    val afterDisc = AccountingEngine.calculatePriceAfterDiscount(sPriceVal, discVal)
    val discEgp = MoneyFormat.round2(sPriceVal - afterDisc)
    val estProfit = MoneyFormat.round2(afterDisc - pPriceVal)

    Scaffold(
        containerColor = AlabasterBg,
        topBar = {
            TopAppBar(
                title = { Text(if (existingProduct == null) "إضافة صنف خامة جديد" else "تعديل بيانات الصنف") },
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
            UpvcTextField(
                value = name,
                onValueChange = { name = it; validationError = null },
                label = "اسم الصنف *",
                placeholder = "مثال: بروفايل UPVC 60 ملم أبيض",
                modifier = Modifier.testTag("product_name_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UpvcTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = "كود الصنف",
                    placeholder = "UP-101",
                    modifier = Modifier.weight(1f)
                )
                DropdownSelectorField(
                    label = "وحدة القياس",
                    selectedValue = unit,
                    options = AppConstants.MEASUREMENT_UNITS,
                    onOptionSelected = { unit = it },
                    modifier = Modifier.weight(1f)
                )
            }
            DropdownSelectorField(
                label = "نوع الخامة والتصنيف",
                selectedValue = category,
                options = AppConstants.PRODUCT_CATEGORIES,
                onOptionSelected = { category = it }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UpvcTextField(
                    value = purchasePrice,
                    onValueChange = { purchasePrice = it; validationError = null },
                    label = "سعر الشراء (التكلفة) *",
                    keyboardType = KeyboardType.Decimal,
                    suffixText = "ج.م",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_cost_input")
                )
                UpvcTextField(
                    value = salePrice,
                    onValueChange = { salePrice = it; validationError = null },
                    label = "سعر البيع الأصلي *",
                    keyboardType = KeyboardType.Decimal,
                    suffixText = "ج.م",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_sale_price_input")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UpvcTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = "الكمية الحالية",
                    keyboardType = KeyboardType.Decimal,
                    suffixText = unit,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_qty_input")
                )
                UpvcTextField(
                    value = discountPercent,
                    onValueChange = { discountPercent = it },
                    label = "نسبة الخصم %",
                    keyboardType = KeyboardType.Decimal,
                    suffixText = "%",
                    modifier = Modifier.weight(1f)
                )
            }
            UpvcTextField(
                value = minStockAlert,
                onValueChange = { minStockAlert = it },
                label = "حد تنبيه انخفاض الكمية",
                keyboardType = KeyboardType.Decimal,
                suffixText = unit
            )

            // Live Discount & Profit Calculator Card
            CleanCard(containerColor = EmeraldSoft, borderColor = EmeraldPrimary.copy(alpha = 0.2f)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("معاينة التسعير والخصم والربح التلقائية", style = MaterialTheme.typography.titleSmall, color = EmeraldDeep)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("السعر الأصلي:", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        Text(MoneyFormat.formatEgp(sPriceVal), style = MaterialTheme.typography.labelLarge)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("قيمة الخصم (${MoneyFormat.formatPercent(discVal)}):", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        Text(MoneyFormat.formatEgp(discEgp), style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("السعر النهائي للعميل:", style = MaterialTheme.typography.titleSmall, color = EmeraldDeep)
                        Text(MoneyFormat.formatEgp(afterDisc), style = MaterialTheme.typography.titleSmall, color = EmeraldPrimary)
                    }
                    HorizontalDivider(color = BorderLight)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الربح/الخسارة للوحدة:", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        Text(
                            MoneyFormat.formatEgp(estProfit),
                            style = MaterialTheme.typography.labelLarge,
                            color = profitColor(estProfit)
                        )
                    }
                }
            }

            UpvcTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "ملاحظات",
                placeholder = "اللون، الماركة، المورد المفضل...",
                singleLine = false
            )

            validationError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = LossRed)
            }

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val cost = MoneyFormat.parseDoubleOrNull(purchasePrice)
                    val sale = MoneyFormat.parseDoubleOrNull(salePrice)
                    val qty = MoneyFormat.parseDoubleOrZero(quantity).coerceAtLeast(0.0)
                    val alert = MoneyFormat.parseDoubleOrZero(minStockAlert).coerceAtLeast(0.0)
                    val disc = MoneyFormat.parseDoubleOrZero(discountPercent).coerceIn(0.0, 100.0)
                    when {
                        trimmedName.isEmpty() -> validationError = "يرجى إدخال اسم الصنف"
                        cost == null || cost < 0.0 -> validationError = "يرجى إدخال سعر شراء صحيح"
                        sale == null || sale < 0.0 -> validationError = "يرجى إدخال سعر بيع صحيح"
                        else -> {
                            val now = CairoTime.nowMillis()
                            onSave(
                                ProductEntity(
                                    id = existingProduct?.id ?: 0L,
                                    name = trimmedName,
                                    code = code.trim(),
                                    category = category,
                                    purchasePrice = cost,
                                    salePrice = sale,
                                    quantity = qty,
                                    unit = unit,
                                    discountPercent = disc,
                                    minStockAlert = alert,
                                    notes = notes.trim(),
                                    createdAt = existingProduct?.createdAt ?: now,
                                    updatedAt = now
                                )
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_product_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (existingProduct == null) "حفظ الصنف في المخزون" else "حفظ التعديلات", style = MaterialTheme.typography.titleSmall)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    product: ProductEntity,
    saleItems: List<SaleItemEntity>,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }
    val finalPrice = AccountingEngine.calculatePriceAfterDiscount(product.salePrice, product.discountPercent)
    val stockCapital = MoneyFormat.round2(product.quantity * product.purchasePrice)
    val totalSoldQty = remember(saleItems) { MoneyFormat.round2(saleItems.sumOf { it.quantity }) }
    val totalRevenue = remember(saleItems) { MoneyFormat.round2(saleItems.sumOf { it.netLineRevenue }) }
    val totalProfit = remember(saleItems) { MoneyFormat.round2(saleItems.sumOf { it.lineProfit }) }
    val lossSalesCount = remember(saleItems) { saleItems.count { it.lineProfit < 0.0 } }

    Scaffold(
        containerColor = AlabasterBg,
        topBar = {
            TopAppBar(
                title = { Text("تفاصيل الصنف", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "تعديل", tint = EmeraldPrimary)
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = LossRed)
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
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(product.name, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (product.code.isNotBlank()) {
                                StatusPill(product.code, Color.White.copy(alpha = 0.2f), Color.White)
                            }
                            StatusPill(product.category, GoldSoft, Color(0xFF5C4514))
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("الرصيد المتاح", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                                Text("${MoneyFormat.formatNumber(product.quantity)} ${product.unit}", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("قيمة المخزون بالتكلفة", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                                Text(MoneyFormat.formatEgp(stockCapital), style = MaterialTheme.typography.titleLarge, color = Color.White)
                            }
                        }
                    }
                }
            }

            item {
                CleanCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionTitle("الأسعار والخصم")
                        DetailLine("سعر الشراء (متوسط التكلفة):", MoneyFormat.formatEgp(product.purchasePrice))
                        DetailLine("سعر البيع الأصلي:", MoneyFormat.formatEgp(product.salePrice))
                        DetailLine("نسبة الخصم:", MoneyFormat.formatPercent(product.discountPercent), GoldAccent)
                        DetailLine("قيمة الخصم:", MoneyFormat.formatEgp(product.salePrice - finalPrice), GoldAccent)
                        HorizontalDivider(color = BorderLight)
                        DetailLine("السعر النهائي للعميل:", MoneyFormat.formatEgp(finalPrice), EmeraldPrimary)
                        DetailLine("حد التنبيه المنخفض:", "${MoneyFormat.formatNumber(product.minStockAlert)} ${product.unit}")
                        DetailLine("تاريخ الإضافة:", CairoTime.formatDateTime(product.createdAt))
                        DetailLine("آخر تعديل:", CairoTime.formatDateTime(product.updatedAt))
                        if (product.notes.isNotBlank()) {
                            HorizontalDivider(color = BorderLight)
                            Text("ملاحظات: ${product.notes}", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                        }
                    }
                }
            }

            item {
                CleanCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionTitle("ملخص مبيعات وأرباح الصنف")
                        DetailLine("إجمالي الكمية المباعة:", "${MoneyFormat.formatNumber(totalSoldQty)} ${product.unit}")
                        DetailLine("صافي إيرادات المبيعات:", MoneyFormat.formatEgp(totalRevenue))
                        DetailLine(
                            if (totalProfit >= 0) "صافي الربح المحقق:" else "صافي الخسارة:",
                            MoneyFormat.formatEgp(totalProfit),
                            profitColor(totalProfit)
                        )
                        if (lossSalesCount > 0) {
                            StatusPill(
                                text = "تم بيعه بخسارة $lossSalesCount مرة",
                                containerColor = LossSoft,
                                contentColor = LossRed
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onEdit,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تعديل الصنف")
                    }
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = LossRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حذف", color = LossRed)
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = Color.White,
            title = { Text("تأكيد حذف الصنف") },
            text = { Text("هل أنت متأكد من حذف \"${product.name}\"؟ لن تُحذف الفواتير السابقة الخاصة به.") },
            confirmButton = {
                Button(
                    onClick = { confirmDelete = false; onDelete() },
                    colors = ButtonDefaults.buttonColors(containerColor = LossRed)
                ) { Text("حذف نهائي") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
internal fun DetailLine(label: String, value: String, valueColor: Color = InkPrimary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
        Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor)
    }
}
