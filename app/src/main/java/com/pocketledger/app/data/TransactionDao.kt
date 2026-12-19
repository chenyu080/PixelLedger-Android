package com.pocketledger.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Query(
        """
        SELECT * FROM transactions
        WHERE timestamp >= :startTime AND timestamp < :endTime
        ORDER BY timestamp DESC, id DESC
        """
    )
    fun getTransactionsBetween(startTime: Long, endTime: Long): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT * FROM transactions
        WHERE timestamp >= :startTime AND timestamp < :endTime
        ORDER BY timestamp DESC, id DESC
        """
    )
    suspend fun getTransactionsBetweenOnce(startTime: Long, endTime: Long): List<TransactionEntity>

    @Query(
        """
        SELECT category, SUM(amountInCents) AS totalCents, COUNT(*) AS count
        FROM transactions
        WHERE type = :type AND timestamp >= :startTime AND timestamp < :endTime
        GROUP BY category
        ORDER BY totalCents DESC
        """
    )
    fun getCategoryTotals(
        type: String,
        startTime: Long,
        endTime: Long
    ): Flow<List<CategoryTotal>>

    @Query(
        """
        SELECT COALESCE(SUM(amountInCents), 0)
        FROM transactions
        WHERE type = :type AND timestamp >= :startTime AND timestamp < :endTime
        """
    )
    suspend fun getTotalAmountBetween(
        type: String,
        startTime: Long,
        endTime: Long
    ): Long

    @Query(
        """
        SELECT COALESCE(SUM(amountInCents), 0)
        FROM transactions
        WHERE type = :type AND category = :category AND timestamp >= :startTime AND timestamp < :endTime
        """
    )
    suspend fun getCategoryTotalAmountBetween(
        type: String,
        category: String,
        startTime: Long,
        endTime: Long
    ): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}
