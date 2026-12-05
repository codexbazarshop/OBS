package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentSmsDao {
    @Query("SELECT * FROM payment_sms ORDER BY timestamp DESC, id DESC")
    fun observeAll(): Flow<List<PaymentSmsEntity>>

    @Query("SELECT * FROM payment_sms ORDER BY timestamp DESC, id DESC")
    suspend fun getAllSnapshot(): List<PaymentSmsEntity>

    @Query("SELECT * FROM payment_sms WHERE syncStatusCode IN ('failed', 'pending') ORDER BY timestamp ASC")
    suspend fun getUnsentQueue(): List<PaymentSmsEntity>

    @Query("SELECT * FROM payment_sms WHERE UPPER(trxId) = UPPER(:trxId) LIMIT 1")
    suspend fun findByTrxId(trxId: String): PaymentSmsEntity?

    @Query("SELECT * FROM payment_sms WHERE UPPER(trxId) = UPPER(:trxId) AND providerCode = :providerCode LIMIT 1")
    suspend fun findByTrxIdAndProvider(trxId: String, providerCode: String): PaymentSmsEntity?

    @Query("SELECT * FROM payment_sms WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): PaymentSmsEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM payment_sms WHERE sender = :sender AND rawSms = :rawSms AND ABS(timestamp - :timestamp) < 5000)")
    suspend fun existsExactMessage(sender: String, rawSms: String, timestamp: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: PaymentSmsEntity): Long

    @Query("UPDATE payment_sms SET syncStatusCode = :statusCode, syncMessage = :message, retryCount = :retryCount WHERE id = :id")
    suspend fun updateSyncStatus(id: Long, statusCode: String, message: String?, retryCount: Int)

    @Query("SELECT trxId FROM payment_sms WHERE isUsed = 0 AND TRIM(trxId) != '' AND UPPER(trxId) != 'N/A' ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getUnusedTrxIds(limit: Int = 200): List<String>

    @Query("UPDATE payment_sms SET isUsed = 1, usedAt = :usedAt WHERE id = :id AND isUsed = 0")
    suspend fun markUsedAtomic(id: Long, usedAt: Long): Int

    @Query("UPDATE payment_sms SET isUsed = 1, usedAt = :usedAt WHERE isUsed = 0 AND UPPER(TRIM(trxId)) IN (:upperTrxIds)")
    suspend fun markManyUsedByTrxIds(upperTrxIds: List<String>, usedAt: Long): Int

    @Query("SELECT * FROM payment_sms WHERE isUsed = 1")
    suspend fun getAllUsedSnapshot(): List<PaymentSmsEntity>

    @Query("DELETE FROM payment_sms WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM payment_sms WHERE isUsed = 1")
    suspend fun deleteAllUsed(): Int

    @Query("DELETE FROM payment_sms")
    suspend fun clearAll()

    // --- Dismissed / Deleted SMS Blocklist (prevents auto-detect from re-importing deleted items) ---

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDismissed(items: List<DismissedSmsEntity>)

    @Query("SELECT EXISTS(SELECT 1 FROM dismissed_sms WHERE fingerprint IN (:fingerprints))")
    suspend fun isAnyDismissed(fingerprints: List<String>): Boolean

    @Query("DELETE FROM dismissed_sms WHERE fingerprint IN (:fingerprints)")
    suspend fun removeDismissed(fingerprints: List<String>)

    @Query("SELECT COUNT(*) FROM dismissed_sms WHERE fingerprint LIKE 'body:%'")
    fun observeDismissedMessageCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM dismissed_sms")
    fun observeDismissedRawCount(): Flow<Int>

    @Query("DELETE FROM dismissed_sms")
    suspend fun clearAllDismissed(): Int
}
