package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Discount
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.CairoTime
import com.example.core.FinancialSummary
import com.example.core.MoneyFormat
import com.example.data.local.ActivityLogEntity
import com.example.data.local.ProductEntity
import com.example.ui.components.CleanCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.KpiTile
import com.example.ui.components.SalesProfitBarChart
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderLight
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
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
fun DashboardScreen(
    companyName: String,
    nowMillis: Long,
    summary: FinancialSummary,
    products: List<ProductEntity>,
    activityLogs: List<ActivityLogEntity>,
    onNewSale: () -> Unit,
    onNewPurchase: () -> Unit,
    onNewProduct: () -> Unit,
    onAddExpense: () -> Unit,
    onOpenLowStock: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenSales: () -> Unit,
    onOpenPurchases: () -> Unit,
    onOpenFinance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lowStockItems = remember(products) { products.filter { it.quantity <= it.minStockAlert } }
    var chartModeMonthly by remember { mutableStateOf(false) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_architecture)
    } else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Hero Banner with Live Cairo Clock & Net Profit Highlight
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_architecture,
                    contentDescription = "خلفية لوحة تحكم UPVC BEN HAJ",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    EmeraldDeep.copy(alpha = 0.80f),
                                    EmeraldPrimary.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = companyName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "إدارة خامات ومستلزمات PVC وUPVC",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = R.drawable.ic_upvc_icon,
                                contentDescription = "شعار UPVC BEN HAJ",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Live Cairo Date & Clock pill
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.22f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Schedule,
                                    contentDescription = "توقيت القاهرة",
                                    tint = GoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = CairoTime.formatArabicDayHeader(nowMillis),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = CairoTime.formatClockSeconds(nowMillis),
                                style = MaterialTheme.typography.labelLarge,
                                color = GoldBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = "صافي الربح (بعد المصروفات)",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = MoneyFormat.formatEgp(summary.netProfit),
                                style = MaterialTheme.typography.displaySmall,
                                color = if (summary.netProfit >= 0) Color.White else Color(0xFFFFC1C1)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = GoldAccent.copy(alpha = 0.25f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "رأس مال المخزون",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldSoft
                                )
                                Text(
                                    text = MoneyFormat.formatCompact(summary.totalInventoryValueAtCost),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    label = "فاتورة بيع",
                    icon = Icons.Outlined.PointOfSale,
                    container = EmeraldPrimary,
                    content = Color.White,
                    testTag = "quick_new_sale",
                    onClick = onNewSale,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    label = "شراء خامات",
                    icon = Icons.Outlined.AddShoppingCart,
                    container = GoldSoft,
                    content = Color(0xFF6B4F17),
                    testTag = "quick_new_purchase",
                    onClick = onNewPurchase,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    label = "صنف جديد",
                    icon = Icons.Rounded.Add,
                    container = EmeraldSoft,
                    content = EmeraldDeep,
                    testTag = "quick_new_product",
                    onClick = onNewProduct,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    label = "مصروف",
                    icon = Icons.Outlined.MoneyOff,
                    container = WarningSoft,
                    content = WarningAmber,
                    testTag = "quick_add_expense",
                    onClick = onAddExpense,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Low Stock Alert Banner
        if (lowStockItems.isNotEmpty()) {
            item {
                CleanCard(
                    containerColor = WarningSoft,
                    borderColor = WarningAmber.copy(alpha = 0.4f),
                    onClick = onOpenLowStock,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("low_stock_alert_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(WarningAmber.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.WarningAmber,
                                contentDescription = "تنبيه انخفاض المخزون",
                                tint = WarningAmber
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تنبيه: ${lowStockItems.size} أصناف أوشكت على النفاد",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary
                            )
                            Text(
                                text = lowStockItems.take(2).joinToString(" • ") {
                                    "${it.name} (${MoneyFormat.formatNumber(it.quantity)} ${it.unit})"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusPill("عرض", containerColor = Color.White, contentColor = WarningAmber)
                    }
                }
            }
        }

        // Core Financial KPI Grid
        item {
            SectionTitle(
                title = "المؤشرات الرئيسية",
                actionLabel = "التفاصيل المالية",
                onActionClick = onOpenFinance
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile(
                        title = "إجمالي المبيعات",
                        value = MoneyFormat.formatCompact(summary.totalSales),
                        icon = Icons.Outlined.PointOfSale,
                        tint = EmeraldPrimary,
                        containerTint = EmeraldSoft,
                        subtitle = "${summary.salesCount} فاتورة بيع",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenSales
                    )
                    KpiTile(
                        title = "إجمالي المشتريات",
                        value = MoneyFormat.formatCompact(summary.totalPurchases),
                        icon = Icons.Outlined.ShoppingBag,
                        tint = GoldAccent,
                        containerTint = GoldSoft,
                        subtitle = "${summary.purchasesCount} فاتورة شراء",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenPurchases
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile(
                        title = "إجمالي الأرباح",
                        value = MoneyFormat.formatCompact(summary.grossProfit),
                        icon = Icons.Outlined.TrendingUp,
                        tint = SuccessGreen,
                        containerTint = SuccessSoft,
                        subtitle = "من الأصناف الرابحة",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenFinance
                    )
                    KpiTile(
                        title = "إجمالي الخسائر",
                        value = MoneyFormat.formatCompact(summary.totalLosses),
                        icon = Icons.Outlined.TrendingDown,
                        tint = if (summary.totalLosses > 0) LossRed else InkSecondary,
                        containerTint = if (summary.totalLosses > 0) LossSoft else EmeraldSoft,
                        subtitle = if (summary.lossSaleItems.isEmpty()) "لا توجد مبيعات بخسارة" else "${summary.lossSaleItems.size} بند بخسارة",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenFinance
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile(
                        title = "إجمالي الخصومات",
                        value = MoneyFormat.formatCompact(summary.totalDiscounts),
                        icon = Icons.Outlined.Discount,
                        tint = GoldAccent,
                        containerTint = GoldSoft,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenSales
                    )
                    KpiTile(
                        title = "المتبقي عند العملاء",
                        value = MoneyFormat.formatCompact(summary.totalCustomerReceivables),
                        icon = Icons.Outlined.AccountBalanceWallet,
                        tint = if (summary.totalCustomerReceivables > 0) WarningAmber else EmeraldPrimary,
                        containerTint = if (summary.totalCustomerReceivables > 0) WarningSoft else EmeraldSoft,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenSales
                    )
                }
            }
        }

        // Count Strip (Products / Sales / Purchases)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CountMiniCard("الأصناف", summary.productCount.toString(), Icons.Outlined.Category, Modifier.weight(1f), onOpenInventory)
                CountMiniCard("فواتير البيع", summary.salesCount.toString(), Icons.Outlined.ReceiptLong, Modifier.weight(1f), onOpenSales)
                CountMiniCard("فواتير الشراء", summary.purchasesCount.toString(), Icons.Outlined.Inventory2, Modifier.weight(1f), onOpenPurchases)
            }
        }

        // Profit & Sales Chart
        item {
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Assessment, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                            Text("حركة المبيعات والأرباح", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = !chartModeMonthly,
                                onClick = { chartModeMonthly = false },
                                label = { Text("يومي", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                            FilterChip(
                                selected = chartModeMonthly,
                                onClick = { chartModeMonthly = true },
                                label = { Text("شهري", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SalesProfitBarChart(
                        buckets = if (chartModeMonthly) summary.monthlyStats else summary.dailyStats
                    )
                }
            }
        }

        // Recent Operations
        item {
            SectionTitle(title = "آخر العمليات المسجلة")
        }

        if (activityLogs.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = "لا توجد عمليات مسجلة بعد",
                    description = "ابدأ بإضافة خامات ومستلزمات PVC وUPVC أو تسجيل أول فاتورة شراء أو بيع لمتابعة حساباتك بدقة.",
                    actionLabel = "إضافة أول صنف",
                    onActionClick = onNewProduct
                )
            }
        } else {
            items(activityLogs.take(8), key = { it.id }) { log ->
                ActivityRowCard(log = log)
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    container: Color,
    content: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(78.dp)
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = container
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = content, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CountMiniCard(
    label: String,
    count: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    CleanCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
            Column {
                Text(count, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                Text(label, style = MaterialTheme.typography.labelSmall, color = InkSecondary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ActivityRowCard(log: ActivityLogEntity) {
    val (badgeColor, iconTint, icon) = when (log.type) {
        "SALE" -> Triple(SuccessSoft, SuccessGreen, Icons.Outlined.PointOfSale)
        "PURCHASE" -> Triple(GoldSoft, GoldAccent, Icons.Outlined.AddShoppingCart)
        "EXPENSE" -> Triple(LossSoft, LossRed, Icons.Outlined.MoneyOff)
        "PAYMENT" -> Triple(EmeraldSoft, EmeraldPrimary, Icons.Outlined.AccountBalanceWallet)
        else -> Triple(EmeraldSoft, EmeraldPrimary, Icons.Outlined.Inventory2)
    }
    CleanCard(modifier = Modifier.fillMaxWidth(), borderColor = BorderLight) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = log.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = CairoTime.formatDateTime(log.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary.copy(alpha = 0.78f)
                )
            }
            if (log.amount != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = MoneyFormat.formatCompact(log.amount),
                    style = MaterialTheme.typography.labelLarge,
                    color = iconTint
                )
            }
        }
    }
}
