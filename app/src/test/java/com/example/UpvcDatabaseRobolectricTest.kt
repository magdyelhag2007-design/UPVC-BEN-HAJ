package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.BackupJsonCodec
import com.example.core.CairoTime
import com.example.core.DraftSaleLine
import com.example.data.local.AppDatabase
import com.example.data.local.ProductEntity
import com.example.data.repository.DraftPurchaseLine
import com.example.data.repository.UpvcRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpvcDatabaseRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: UpvcRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = UpvcRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name matches UPVC BEN HAJ`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("UPVC BEN HAJ", context.getString(R.string.app_name))
    }

    @Test
    fun `purchase updates stock and cost, sale deducts stock, delete restores stock, and backup round-trips`() = runTest {
        val now = CairoTime.nowMillis()
        val prodId = repository.saveProduct(
            ProductEntity(
                name = "بروفايل UPVC 60 ملم",
                code = "UP-60",
                category = "بروفايل UPVC",
                purchasePrice = 100.0,
                salePrice = 150.0,
                quantity = 10.0,
                unit = "متر",
                discountPercent = 10.0,
                minStockAlert = 5.0,
                notes = "أبيض",
                createdAt = now,
                updatedAt = now
            )
        )

        // Purchase 10 more @ 120 -> qty=20, weighted avg cost = 110
        val purResult = repository.createPurchaseInvoice(
            supplierName = "مورد القاهرة",
            supplierPhone = "01000000000",
            lines = listOf(DraftPurchaseLine(prodId, "بروفايل UPVC 60 ملم", "UP-60", "متر", 10.0, 120.0)),
            paidAmount = 1000.0,
            notes = ""
        )
        assertTrue(purResult.isSuccess)
        val afterPurchase = repository.products.first().first { it.id == prodId }
        assertEquals(20.0, afterPurchase.quantity, 0.001)
        assertEquals(110.0, afterPurchase.purchasePrice, 0.001)

        // Sell 5 @ 150 with 10% discount (= 675 total, cost = 550, profit = 125)
        val saleResult = repository.createSaleInvoice(
            customerName = "عميل تجريبي",
            customerPhone = "01200000000",
            draftLines = listOf(
                DraftSaleLine(
                    productId = prodId,
                    productName = afterPurchase.name,
                    productCode = afterPurchase.code,
                    unit = afterPurchase.unit,
                    availableStock = afterPurchase.quantity,
                    unitCost = afterPurchase.purchasePrice,
                    unitSalePrice = 150.0,
                    quantity = 5.0,
                    discountPercent = 10.0,
                    discountFixed = 0.0
                )
            ),
            invoiceDiscountPercent = 0.0,
            invoiceDiscountFixed = 25.0,
            paidAmount = 500.0,
            notes = ""
        )
        assertTrue(saleResult.isSuccess)
        val saleId = saleResult.getOrThrow()

        val afterSaleProduct = repository.products.first().first { it.id == prodId }
        assertEquals(15.0, afterSaleProduct.quantity, 0.001)

        val saleWithItems = repository.observeSaleInvoiceWithItems(saleId).first()!!
        assertEquals(650.0, saleWithItems.invoice.totalAmount, 0.001)
        assertEquals(550.0, saleWithItems.invoice.totalCost, 0.001)
        assertEquals(100.0, saleWithItems.invoice.profit, 0.001)
        assertEquals(150.0, saleWithItems.invoice.remainingAmount, 0.001)

        // Record remaining payment
        repository.recordSalePayment(saleId, 150.0)
        val paidSale = repository.observeSaleInvoiceWithItems(saleId).first()!!
        assertEquals(0.0, paidSale.invoice.remainingAmount, 0.001)

        // Backup & restore round trip
        val json = BackupJsonCodec.encode(repository.exportBackupPayload())
        val decoded = BackupJsonCodec.decode(json).getOrThrow()
        assertEquals(1, decoded.products.size)
        assertEquals(1, decoded.saleInvoices.size)
        assertEquals(1, decoded.purchaseInvoices.size)

        // Delete sale restores stock back to 20
        repository.deleteSaleInvoiceAndRestoreStock(saleId)
        val restored = repository.products.first().first { it.id == prodId }
        assertEquals(20.0, restored.quantity, 0.001)
    }
}
