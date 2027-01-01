package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "violations")
data class ViolationEntity(
    @PrimaryKey val id: String,
    val date: String,
    val driver: String,
    val license: String = "",
    val plate: String = "",
    val woreda: String,
    val kebele: String = "",
    val location: String = "",
    val violation: String,
    val points: Int = 0,
    val fine: Int = 0,
    val ticketNo: String = "",
    val paid: Boolean = false,
    val paymentReceiptNo: String = "",
    val paymentDate: String = "",
    val paidInterest: Int = 0,
    val heldType: String = "",
    val archiveNo: String = "",
    val appealStatus: String = "NONE",
    val returned: Boolean = false
)

@Entity(tableName = "ticket_pads")
data class TicketPadEntity(
    @PrimaryKey val id: String,
    val code: String,
    val controller: String,
    val woreda: String,
    val date: String,
    val fromNum: Int,
    val toNum: Int,
    val prefix: String = "",
    val padLen: Int = 0,
    /** JSON object mapping sheet number string to "used" or "void" */
    val statusesJson: String = "{}"
)

@Entity(tableName = "receipt_books")
data class ReceiptBookEntity(
    @PrimaryKey val id: String,
    val code: String,
    val cashier: String,
    val woreda: String,
    val date: String,
    val fromNum: Int,
    val toNum: Int,
    val prefix: String = "",
    val padLen: Int = 0,
    /** JSON object mapping sheet number string to "used" or "void" */
    val statusesJson: String = "{}"
)

@Entity(tableName = "dispatch_logs")
data class DispatchLogEntity(
    @PrimaryKey val id: String,
    val fromWoreda: String,
    val period: String,
    val preparedBy: String,
    val approvedBy: String = "",
    val note: String = "",
    val sentAt: String,
    val count: Int = 0,
    val paidTotal: Long = 0L,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "trash_entries")
data class TrashEntryEntity(
    @PrimaryKey val id: String,
    /** "violation", "pad", or "receiptBook" */
    val kind: String,
    val label: String,
    val deletedAt: String,
    val payloadJson: String,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "snapshots")
data class SnapshotEntity(
    @PrimaryKey val id: String,
    val time: String,
    val reason: String,
    val dataJson: String,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ts: String,
    val action: String,
    val detail: String,
    val status: String,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "training_credits")
data class TrainingCreditEntity(
    @PrimaryKey val driverKey: String,
    val credits: Int
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val graceDays: Int = 10,
    val dailyRatePct: Double = 5.0,
    val maxInterestPct: Double = 0.0,
    val isDemo: Boolean = true,
    val seeded: Boolean = false
)

@Entity(tableName = "security_config")
data class SecurityConfigEntity(
    @PrimaryKey val id: Int = 1,
    val pwHash: String? = null,
    val mustChange: Boolean = true,
    val fails: Int = 0,
    val lockUntilMs: Long = 0L
)
