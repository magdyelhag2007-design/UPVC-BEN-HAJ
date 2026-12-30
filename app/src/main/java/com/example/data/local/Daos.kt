package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY name ASC")
    suspend fun getAllOnce(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<ProductEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<ProductEntity>)

    @Update
    suspend fun update(product: ProductEntity)

    @Delete
    suspend fun delete(product: ProductEntity)

    @Query("DELETE FROM products")
    suspend fun deleteAll()
}

@Dao
interface SaleDao {
    @Query("SELECT * FROM sale_invoices ORDER BY createdAt DESC")
    fun observeAllInvoices(): Flow<List<SaleInvoiceEntity>>

    @Transaction
    @Query("SELECT * FROM sale_invoices ORDER BY createdAt DESC")
    fun observeAllInvoicesWithItems(): Flow<List<SaleInvoiceWithItems>>

    @Query("SELECT * FROM sale_items")
    fun observeAllItems(): Flow<List<SaleItemEntity>>

    @Query("SELECT * FROM sale_invoices ORDER BY createdAt DESC")
    suspend fun getAllInvoicesOnce(): List<SaleInvoiceEntity>

    @Query("SELECT * FROM sale_items")
    suspend fun getAllItemsOnce(): List<SaleItemEntity>

    @Transaction
    @Query("SELECT * FROM sale_invoices WHERE id = :id LIMIT 1")
    suspend fun getInvoiceWithItems(id: Long): SaleInvoiceWithItems?

    @Transaction
    @Query("SELECT * FROM sale_invoices WHERE id = :id LIMIT 1")
    fun observeInvoiceWithItems(id: Long): Flow<SaleInvoiceWithItems?>

    @Query("SELECT COUNT(*) FROM sale_invoices WHERE createdAt >= :startMillis AND createdAt <= :endMillis")
    suspend fun countInRange(startMillis: Long, endMillis: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: SaleInvoiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoices(invoices: List<SaleInvoiceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<SaleItemEntity>)

    @Update
    suspend fun updateInvoice(invoice: SaleInvoiceEntity)

    @Query("DELETE FROM sale_invoices WHERE id = :id")
    suspend fun deleteInvoiceById(id: Long)

    @Query("DELETE FROM sale_items")
    suspend fun deleteAllItems()

    @Query("DELETE FROM sale_invoices")
    suspend fun deleteAllInvoices()
}

@Dao
interface PurchaseDao {
    @Query("SELECT * FROM purchase_invoices ORDER BY createdAt DESC")
    fun observeAllInvoices(): Flow<List<PurchaseInvoiceEntity>>

    @Transaction
    @Query("SELECT * FROM purchase_invoices ORDER BY createdAt DESC")
    fun observeAllInvoicesWithItems(): Flow<List<PurchaseInvoiceWithItems>>

    @Query("SELECT * FROM purchase_invoices ORDER BY createdAt DESC")
    suspend fun getAllInvoicesOnce(): List<PurchaseInvoiceEntity>

    @Query("SELECT * FROM purchase_items")
    suspend fun getAllItemsOnce(): List<PurchaseItemEntity>

    @Transaction
    @Query("SELECT * FROM purchase_invoices WHERE id = :id LIMIT 1")
    suspend fun getInvoiceWithItems(id: Long): PurchaseInvoiceWithItems?

    @Transaction
    @Query("SELECT * FROM purchase_invoices WHERE id = :id LIMIT 1")
    fun observeInvoiceWithItems(id: Long): Flow<PurchaseInvoiceWithItems?>

    @Query("SELECT COUNT(*) FROM purchase_invoices WHERE createdAt >= :startMillis AND createdAt <= :endMillis")
    suspend fun countInRange(startMillis: Long, endMillis: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: PurchaseInvoiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoices(invoices: List<PurchaseInvoiceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<PurchaseItemEntity>)

    @Update
    suspend fun updateInvoice(invoice: PurchaseInvoiceEntity)

    @Query("DELETE FROM purchase_invoices WHERE id = :id")
    suspend fun deleteInvoiceById(id: Long)

    @Query("DELETE FROM purchase_items")
    suspend fun deleteAllItems()

    @Query("DELETE FROM purchase_invoices")
    suspend fun deleteAllInvoices()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<ExpenseEntity>)

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}

@Dao
interface ActivityLogDao {
    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC LIMIT 100")
    fun observeRecent(): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC")
    suspend fun getAllOnce(): List<ActivityLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: ActivityLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<ActivityLogEntity>)

    @Query("DELETE FROM activity_logs")
    suspend fun deleteAll()
}
