package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrafficDao {
    // Violations
    @Query("SELECT * FROM violations ORDER BY date DESC, id DESC")
    fun observeViolations(): Flow<List<ViolationEntity>>

    @Query("SELECT * FROM violations ORDER BY date DESC, id DESC")
    suspend fun getViolationsOnce(): List<ViolationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertViolation(entity: ViolationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertViolations(entities: List<ViolationEntity>)

    @Query("DELETE FROM violations WHERE id = :id")
    suspend fun deleteViolationById(id: String)

    @Query("DELETE FROM violations")
    suspend fun clearViolations()

    // Ticket Pads (Controller)
    @Query("SELECT * FROM ticket_pads ORDER BY date DESC, id DESC")
    fun observeTicketPads(): Flow<List<TicketPadEntity>>

    @Query("SELECT * FROM ticket_pads ORDER BY date DESC, id DESC")
    suspend fun getTicketPadsOnce(): List<TicketPadEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTicketPad(entity: TicketPadEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTicketPads(entities: List<TicketPadEntity>)

    @Query("DELETE FROM ticket_pads WHERE id = :id")
    suspend fun deleteTicketPadById(id: String)

    @Query("DELETE FROM ticket_pads")
    suspend fun clearTicketPads()

    // Receipt Books (Cashier)
    @Query("SELECT * FROM receipt_books ORDER BY date DESC, id DESC")
    fun observeReceiptBooks(): Flow<List<ReceiptBookEntity>>

    @Query("SELECT * FROM receipt_books ORDER BY date DESC, id DESC")
    suspend fun getReceiptBooksOnce(): List<ReceiptBookEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReceiptBook(entity: ReceiptBookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReceiptBooks(entities: List<ReceiptBookEntity>)

    @Query("DELETE FROM receipt_books WHERE id = :id")
    suspend fun deleteReceiptBookById(id: String)

    @Query("DELETE FROM receipt_books")
    suspend fun clearReceiptBooks()

    // Dispatch Logs
    @Query("SELECT * FROM dispatch_logs ORDER BY timestampMs DESC")
    fun observeDispatchLogs(): Flow<List<DispatchLogEntity>>

    @Query("SELECT * FROM dispatch_logs ORDER BY timestampMs DESC")
    suspend fun getDispatchLogsOnce(): List<DispatchLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDispatchLog(entity: DispatchLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDispatchLogs(entities: List<DispatchLogEntity>)

    @Query("DELETE FROM dispatch_logs")
    suspend fun clearDispatchLogs()

    // Trash
    @Query("SELECT * FROM trash_entries ORDER BY timestampMs DESC")
    fun observeTrash(): Flow<List<TrashEntryEntity>>

    @Query("SELECT * FROM trash_entries ORDER BY timestampMs DESC")
    suspend fun getTrashOnce(): List<TrashEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrash(entity: TrashEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrashAll(entities: List<TrashEntryEntity>)

    @Query("DELETE FROM trash_entries WHERE id = :id")
    suspend fun deleteTrashById(id: String)

    @Query("DELETE FROM trash_entries")
    suspend fun clearTrash()

    // Snapshots
    @Query("SELECT * FROM snapshots ORDER BY timestampMs DESC")
    fun observeSnapshots(): Flow<List<SnapshotEntity>>

    @Query("SELECT * FROM snapshots ORDER BY timestampMs DESC")
    suspend fun getSnapshotsOnce(): List<SnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(entity: SnapshotEntity)

    @Query("DELETE FROM snapshots WHERE id IN (SELECT id FROM snapshots ORDER BY timestampMs DESC LIMIT -1 OFFSET :keepCount)")
    suspend fun trimSnapshots(keepCount: Int = 10)

    // Audit Logs (immutable append-only)
    @Query("SELECT * FROM audit_logs ORDER BY id DESC LIMIT 2000")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY id DESC LIMIT 2000")
    suspend fun getAuditLogsOnce(): List<AuditLogEntity>

    @Insert
    suspend fun insertAuditLog(entity: AuditLogEntity)

    // Training Credits
    @Query("SELECT * FROM training_credits")
    fun observeTrainingCredits(): Flow<List<TrainingCreditEntity>>

    @Query("SELECT * FROM training_credits")
    suspend fun getTrainingCreditsOnce(): List<TrainingCreditEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrainingCredit(entity: TrainingCreditEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrainingCredits(entities: List<TrainingCreditEntity>)

    @Query("DELETE FROM training_credits")
    suspend fun clearTrainingCredits()

    // App Settings
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettingsOnce(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(entity: AppSettingsEntity)

    // Security Config
    @Query("SELECT * FROM security_config WHERE id = 1")
    fun observeSecurityConfig(): Flow<SecurityConfigEntity?>

    @Query("SELECT * FROM security_config WHERE id = 1")
    suspend fun getSecurityConfigOnce(): SecurityConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSecurityConfig(entity: SecurityConfigEntity)
}
