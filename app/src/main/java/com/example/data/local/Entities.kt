package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "products",
    indices = [Index(value = ["code"]), Index(value = ["name"]), Index(value = ["category"])]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val code: String,
    val category: String,
    val purchasePrice: Double,
    val salePrice: Double,
    val quantity: Double,
    val unit: String,
    val discountPercent: Double = 0.0,
    val minStockAlert: Double = 5.0,
    val notes: String = "",
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "sale_invoices",
    indices = [Index(value = ["invoiceNumber"]), Index(value = ["createdAt"])]
)
data class SaleInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceNumber: String,
    val customerName: String,
    val customerPhone: String,
    val subtotal: Double,
    val lineDiscountsTotal: Double,
    val invoiceDiscountPercent: Double,
    val invoiceDiscountFixed: Double,
    val invoiceDiscountTotal: Double,
    val totalDiscount: Double,
    val totalAmount: Double,
    val totalCost: Double,
    val profit: Double,
    val paidAmount: Double,
    val remainingAmount: Double,
    val notes: String = "",
    val createdAt: Long
)

@Entity(
    tableName = "sale_items",
    foreignKeys = [
        ForeignKey(
            entity = SaleInvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["saleInvoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["saleInvoiceId"]), Index(value = ["productId"])]
)
data class SaleItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val saleInvoiceId: Long,
    val productId: Long,
    val productName: String,
    val productCode: String,
    val unit: String,
    val quantity: Double,
    val unitCost: Double,
    val unitSalePrice: Double,
    val discountPercent: Double,
    val discountFixed: Double,
    val lineSubtotal: Double,
    val lineDiscountTotal: Double,
    val lineTotal: Double,
    val allocatedInvoiceDiscount: Double,
    val netLineRevenue: Double,
    val lineCost: Double,
    val lineProfit: Double
)

data class SaleInvoiceWithItems(
    @Embedded val invoice: SaleInvoiceEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "saleInvoiceId"
    )
    val items: List<SaleItemEntity>
)

@Entity(
    tableName = "purchase_invoices",
    indices = [Index(value = ["invoiceNumber"]), Index(value = ["createdAt"])]
)
data class PurchaseInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceNumber: String,
    val supplierName: String,
    val supplierPhone: String,
    val totalAmount: Double,
    val paidAmount: Double,
    val remainingAmount: Double,
    val notes: String = "",
    val createdAt: Long
)

@Entity(
    tableName = "purchase_items",
    foreignKeys = [
        ForeignKey(
            entity = PurchaseInvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseInvoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["purchaseInvoiceId"]), Index(value = ["productId"])]
)
data class PurchaseItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val purchaseInvoiceId: Long,
    val productId: Long,
    val productName: String,
    val productCode: String,
    val unit: String,
    val quantity: Double,
    val unitPurchasePrice: Double,
    val lineTotal: Double
)

data class PurchaseInvoiceWithItems(
    @Embedded val invoice: PurchaseInvoiceEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "purchaseInvoiceId"
    )
    val items: List<PurchaseItemEntity>
)

@Entity(
    tableName = "expenses",
    indices = [Index(value = ["createdAt"]), Index(value = ["category"])]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String,
    val amount: Double,
    val notes: String = "",
    val createdAt: Long
)

@Entity(
    tableName = "activity_logs",
    indices = [Index(value = ["timestamp"])]
)
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: String,
    val title: String,
    val subtitle: String,
    val amount: Double? = null,
    val timestamp: Long
)
