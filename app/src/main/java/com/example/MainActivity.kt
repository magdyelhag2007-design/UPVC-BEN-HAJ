package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.MainViewModel
import com.example.ui.screens.AddExpenseDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.NewPurchaseInvoiceScreen
import com.example.ui.screens.NewSaleInvoiceScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProductEditorScreen
import com.example.ui.screens.PurchaseDetailScreen
import com.example.ui.screens.PurchasesListScreen
import com.example.ui.screens.SaleDetailScreen
import com.example.ui.screens.SalesListScreen
import com.example.ui.theme.AlabasterBg
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.UpvcBenHajTheme
import kotlinx.coroutines.flow.collectLatest

sealed class AppRoute(val route: String) {
    data object Dashboard : AppRoute("dashboard")
    data object Inventory : AppRoute("inventory")
    data object Sales : AppRoute("sales")
    data object Purchases : AppRoute("purchases")
    data object Finance : AppRoute("finance")
    data object ProductEditor : AppRoute("product_editor?id={id}") {
        fun create(id: Long = 0L) = "product_editor?id=$id"
    }
    data object ProductDetail : AppRoute("product_detail/{id}") {
        fun create(id: Long) = "product_detail/$id"
    }
    data object NewSale : AppRoute("new_sale")
    data object SaleDetail : AppRoute("sale_detail/{id}") {
        fun create(id: Long) = "sale_detail/$id"
    }
    data object NewPurchase : AppRoute("new_purchase")
    data object PurchaseDetail : AppRoute("purchase_detail/{id}") {
        fun create(id: Long) = "purchase_detail/$id"
    }
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    BottomNavTab(AppRoute.Dashboard.route, "الرئيسية", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    BottomNavTab(AppRoute.Inventory.route, "الأصناف", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    BottomNavTab(AppRoute.Sales.route, "المبيعات", Icons.Filled.PointOfSale, Icons.Outlined.PointOfSale),
    BottomNavTab(AppRoute.Purchases.route, "المشتريات", Icons.Filled.AddShoppingCart, Icons.Outlined.AddShoppingCart),
    BottomNavTab(AppRoute.Finance.route, "المالية", Icons.Filled.Assessment, Icons.Outlined.Assessment)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UpvcBenHajTheme {
                UpvcBenHajApp()
            }
        }
    }
}

@Composable
fun UpvcBenHajApp(viewModel: MainViewModel = viewModel()) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoute.Dashboard.route

    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val sales by viewModel.saleInvoicesWithItems.collectAsStateWithLifecycle()
    val saleItems by viewModel.saleItems.collectAsStateWithLifecycle()
    val purchases by viewModel.purchaseInvoicesWithItems.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val allTimeSummary by viewModel.allTimeSummary.collectAsStateWithLifecycle()
    val financeFilter by viewModel.financeFilter.collectAsStateWithLifecycle()
    val filteredSummary by viewModel.filteredSummary.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var inventoryLowStockFlag by remember { mutableStateOf(false) }
    var financeInitialTab by remember { mutableIntStateOf(0) }
    var showQuickExpenseDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isMainTab = mainTabs.any { it.route == currentRoute }

    val navigateToMainTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(AppRoute.Dashboard.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && isMainTab) {
                NavigationRail(
                    containerColor = Color.White,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    mainTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToMainTab(tab.route) },
                            icon = {
                                Icon(
                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = EmeraldDeep,
                                selectedTextColor = EmeraldPrimary,
                                indicatorColor = EmeraldSoft,
                                unselectedIconColor = InkSecondary,
                                unselectedTextColor = InkSecondary
                            )
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = AlabasterBg,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail && isMainTab) {
                        NavigationBar(
                            containerColor = Color.White,
                            windowInsets = WindowInsets.navigationBars,
                            tonalElevation = 2.dp
                        ) {
                            mainTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab.route == AppRoute.Inventory.route) {
                                            inventoryLowStockFlag = false
                                        }
                                        navigateToMainTab(tab.route)
                                    },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = EmeraldDeep,
                                        selectedTextColor = EmeraldPrimary,
                                        indicatorColor = EmeraldSoft,
                                        unselectedIconColor = InkSecondary,
                                        unselectedTextColor = InkSecondary
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    when (currentRoute) {
                        AppRoute.Inventory.route -> FloatingActionButton(
                            onClick = { navController.navigate(AppRoute.ProductEditor.create(0L)) },
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("fab_add_product")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "إضافة صنف")
                        }
                        AppRoute.Sales.route -> FloatingActionButton(
                            onClick = { navController.navigate(AppRoute.NewSale.route) },
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("fab_add_sale")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "فاتورة بيع جديدة")
                        }
                        AppRoute.Purchases.route -> FloatingActionButton(
                            onClick = { navController.navigate(AppRoute.NewPurchase.route) },
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("fab_add_purchase")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "فاتورة شراء جديدة")
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoute.Dashboard.route
                    ) {
                        composable(AppRoute.Dashboard.route) {
                            DashboardScreen(
                                companyName = settings.companyName,
                                nowMillis = nowMillis,
                                summary = allTimeSummary,
                                products = products,
                                activityLogs = activityLogs,
                                onNewSale = { navController.navigate(AppRoute.NewSale.route) },
                                onNewPurchase = { navController.navigate(AppRoute.NewPurchase.route) },
                                onNewProduct = { navController.navigate(AppRoute.ProductEditor.create(0L)) },
                                onAddExpense = { showQuickExpenseDialog = true },
                                onOpenLowStock = {
                                    inventoryLowStockFlag = true
                                    navigateToMainTab(AppRoute.Inventory.route)
                                },
                                onOpenInventory = {
                                    inventoryLowStockFlag = false
                                    navigateToMainTab(AppRoute.Inventory.route)
                                },
                                onOpenSales = { navigateToMainTab(AppRoute.Sales.route) },
                                onOpenPurchases = { navigateToMainTab(AppRoute.Purchases.route) },
                                onOpenFinance = {
                                    financeInitialTab = 0
                                    navigateToMainTab(AppRoute.Finance.route)
                                }
                            )
                        }

                        composable(AppRoute.Inventory.route) {
                            InventoryScreen(
                                products = products,
                                initialLowStockOnly = inventoryLowStockFlag,
                                onAddProduct = { navController.navigate(AppRoute.ProductEditor.create(0L)) },
                                onOpenProduct = { id -> navController.navigate(AppRoute.ProductDetail.create(id)) },
                                onQuickUpdateDiscount = { id, pct -> viewModel.updateProductDiscount(id, pct) }
                            )
                        }

                        composable(AppRoute.Sales.route) {
                            SalesListScreen(
                                sales = sales,
                                onNewSale = { navController.navigate(AppRoute.NewSale.route) },
                                onOpenSale = { id -> navController.navigate(AppRoute.SaleDetail.create(id)) }
                            )
                        }

                        composable(AppRoute.Purchases.route) {
                            PurchasesListScreen(
                                purchases = purchases,
                                onNewPurchase = { navController.navigate(AppRoute.NewPurchase.route) },
                                onOpenPurchase = { id -> navController.navigate(AppRoute.PurchaseDetail.create(id)) }
                            )
                        }

                        composable(AppRoute.Finance.route) {
                            FinanceScreen(
                                initialTab = financeInitialTab,
                                filter = financeFilter,
                                summary = filteredSummary,
                                sales = sales,
                                expenses = expenses,
                                settings = settings,
                                onPeriodSelected = viewModel::setFinancePeriod,
                                onCustomRangeSelected = viewModel::setFinanceCustomRange,
                                onSaveExpense = { viewModel.saveExpense(it) },
                                onDeleteExpense = { viewModel.deleteExpense(it) },
                                onOpenSale = { id -> navController.navigate(AppRoute.SaleDetail.create(id)) },
                                onExportPdf = viewModel::exportReportPdfToUri,
                                onExportCsv = viewModel::exportReportCsvToUri,
                                onBackup = viewModel::backupDatabaseToUri,
                                onRestore = viewModel::restoreDatabaseFromUri,
                                onUpdateSettings = viewModel::updateSettings
                            )
                        }

                        composable(
                            route = AppRoute.ProductEditor.route,
                            arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = 0L })
                        ) { entry ->
                            val id = entry.arguments?.getLong("id") ?: 0L
                            val existing = if (id > 0L) products.firstOrNull { it.id == id } else null
                            ProductEditorScreen(
                                existingProduct = existing,
                                defaultLowStockThreshold = settings.defaultLowStockThreshold,
                                onBack = { navController.popBackStack() },
                                onSave = { product ->
                                    viewModel.saveProduct(product) { navController.popBackStack() }
                                }
                            )
                        }

                        composable(
                            route = AppRoute.ProductDetail.route,
                            arguments = listOf(navArgument("id") { type = NavType.LongType })
                        ) { entry ->
                            val id = entry.arguments?.getLong("id") ?: 0L
                            val product by viewModel.observeProduct(id).collectAsStateWithLifecycle(initialValue = null)
                            product?.let { p ->
                                ProductDetailScreen(
                                    product = p,
                                    saleItems = saleItems.filter { it.productId == p.id },
                                    onBack = { navController.popBackStack() },
                                    onEdit = { navController.navigate(AppRoute.ProductEditor.create(p.id)) },
                                    onDelete = { viewModel.deleteProduct(p) { navController.popBackStack() } }
                                )
                            }
                        }

                        composable(AppRoute.NewSale.route) {
                            NewSaleInvoiceScreen(
                                products = products,
                                onBack = { navController.popBackStack() },
                                onCreateSale = { cName, cPhone, lines, invPct, invFixed, paid, notes ->
                                    viewModel.createSaleInvoice(
                                        customerName = cName,
                                        customerPhone = cPhone,
                                        draftLines = lines,
                                        invoiceDiscountPercent = invPct,
                                        invoiceDiscountFixed = invFixed,
                                        paidAmount = paid,
                                        notes = notes
                                    ) { result ->
                                        result.onSuccess { invoiceId ->
                                            navController.popBackStack()
                                            navController.navigate(AppRoute.SaleDetail.create(invoiceId))
                                        }
                                    }
                                }
                            )
                        }

                        composable(
                            route = AppRoute.SaleDetail.route,
                            arguments = listOf(navArgument("id") { type = NavType.LongType })
                        ) { entry ->
                            val id = entry.arguments?.getLong("id") ?: 0L
                            val invoiceData by viewModel.observeSaleInvoice(id).collectAsStateWithLifecycle(initialValue = null)
                            invoiceData?.let { data ->
                                SaleDetailScreen(
                                    data = data,
                                    onBack = { navController.popBackStack() },
                                    onRecordPayment = { amt -> viewModel.recordSalePayment(data.invoice.id, amt) },
                                    onSavePdfUri = { uri -> viewModel.saveSaleInvoicePdfToUri(uri, data) },
                                    onSharePdf = { viewModel.shareSaleInvoicePdf(data) },
                                    onPrintPdf = { viewModel.printSaleInvoicePdf(context, data) },
                                    onDelete = { viewModel.deleteSaleInvoice(data.invoice.id) { navController.popBackStack() } }
                                )
                            }
                        }

                        composable(AppRoute.NewPurchase.route) {
                            NewPurchaseInvoiceScreen(
                                products = products,
                                onBack = { navController.popBackStack() },
                                onCreatePurchase = { sName, sPhone, lines, paid, notes ->
                                    viewModel.createPurchaseInvoice(
                                        supplierName = sName,
                                        supplierPhone = sPhone,
                                        lines = lines,
                                        paidAmount = paid,
                                        notes = notes
                                    ) { result ->
                                        result.onSuccess { invoiceId ->
                                            navController.popBackStack()
                                            navController.navigate(AppRoute.PurchaseDetail.create(invoiceId))
                                        }
                                    }
                                }
                            )
                        }

                        composable(
                            route = AppRoute.PurchaseDetail.route,
                            arguments = listOf(navArgument("id") { type = NavType.LongType })
                        ) { entry ->
                            val id = entry.arguments?.getLong("id") ?: 0L
                            val purchaseData by viewModel.observePurchaseInvoice(id).collectAsStateWithLifecycle(initialValue = null)
                            purchaseData?.let { data ->
                                PurchaseDetailScreen(
                                    data = data,
                                    onBack = { navController.popBackStack() },
                                    onRecordPayment = { amt -> viewModel.recordPurchasePayment(data.invoice.id, amt) },
                                    onDelete = { viewModel.deletePurchaseInvoice(data.invoice.id) { navController.popBackStack() } }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickExpenseDialog) {
        AddExpenseDialog(
            onDismiss = { showQuickExpenseDialog = false },
            onSave = { expense ->
                showQuickExpenseDialog = false
                viewModel.saveExpense(expense)
            }
        )
    }
}
