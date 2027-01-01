package com.example.data

import com.example.data.db.AppSettingsEntity
import com.example.data.db.AuditLogEntity
import com.example.data.db.DispatchLogEntity
import com.example.data.db.ReceiptBookEntity
import com.example.data.db.SecurityConfigEntity
import com.example.data.db.SnapshotEntity
import com.example.data.db.TicketPadEntity
import com.example.data.db.TrafficDao
import com.example.data.db.TrainingCreditEntity
import com.example.data.db.TrashEntryEntity
import com.example.data.db.ViolationEntity
import com.example.util.EthDateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import kotlin.math.min
import kotlin.math.roundToInt

data class MergeResult(
    val filesOk: Int,
    val filesBad: Int,
    val addedViolations: Int,
    val skippedViolations: Int,
    val addedPads: Int,
    val addedReceipts: Int
)

class TrafficRepository(private val dao: TrafficDao) {
    val violations: Flow<List<ViolationEntity>> = dao.observeViolations()
    val ticketPads: Flow<List<TicketPadEntity>> = dao.observeTicketPads()
    val receiptBooks: Flow<List<ReceiptBookEntity>> = dao.observeReceiptBooks()
    val dispatchLogs: Flow<List<DispatchLogEntity>> = dao.observeDispatchLogs()
    val trashEntries: Flow<List<TrashEntryEntity>> = dao.observeTrash()
    val snapshots: Flow<List<SnapshotEntity>> = dao.observeSnapshots()
    val auditLogs: Flow<List<AuditLogEntity>> = dao.observeAuditLogs()
    val trainingCredits: Flow<Map<String, Int>> = dao.observeTrainingCredits()
        .map { list -> list.associate { it.driverKey to it.credits } }
    val settings: Flow<AppSettingsEntity> = dao.observeSettings()
        .map { it ?: AppSettingsEntity() }
    val securityConfig: Flow<SecurityConfigEntity> = dao.observeSecurityConfig()
        .map { it ?: SecurityConfigEntity() }

    suspend fun ensureSeeded() {
        val currentSettings = dao.getSettingsOnce()
        if (currentSettings == null || !currentSettings.seeded) {
            dao.upsertViolations(DemoDataFactory.buildViolations())
            dao.upsertTicketPads(DemoDataFactory.buildTicketPads())
            dao.upsertReceiptBooks(DemoDataFactory.buildReceiptBooks())
            dao.upsertSettings(
                AppSettingsEntity(
                    id = 1,
                    graceDays = 10,
                    dailyRatePct = 5.0,
                    maxInterestPct = 0.0,
                    isDemo = true,
                    seeded = true
                )
            )
        }
        val sec = dao.getSecurityConfigOnce()
        if (sec == null) {
            dao.upsertSecurityConfig(
                SecurityConfigEntity(id = 1, pwHash = null, mustChange = true, fails = 0, lockUntilMs = 0L)
            )
            addAudit("ስርዓት ተጀመረ", "በመጀመሪያ መግቢያ የአስተዳዳሪ ይለፍ ቃል ይዘጋጃል", "INFO")
        }
    }

    fun calcInterestAsOf(fine: Int, violationDate: String, asOfDate: String?, settings: AppSettingsEntity): Int {
        val age = EthDateUtils.daysBetween(violationDate, asOfDate)
        if (age <= settings.graceDays || settings.dailyRatePct <= 0.0) return 0
        var pct = settings.dailyRatePct * (age - settings.graceDays)
        if (settings.maxInterestPct > 0.0) pct = min(pct, settings.maxInterestPct)
        return (fine * pct / 100.0).roundToInt()
    }

    fun getViolationInterest(v: ViolationEntity, settings: AppSettingsEntity): Int {
        return if (v.paid) {
            if (v.paidInterest >= 0 && (v.paidInterest > 0 || v.paymentDate.isBlank())) {
                v.paidInterest
            } else {
                if (v.paymentDate.isNotBlank()) calcInterestAsOf(v.fine, v.date, v.paymentDate, settings) else 0
            }
        } else {
            calcInterestAsOf(v.fine, v.date, null, settings)
        }
    }

    suspend fun saveSnapshot(reason: String) {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val dataJson = JsonCodec.exportFullBackupJson(
            settings = settings,
            violations = dao.getViolationsOnce(),
            pads = dao.getTicketPadsOnce(),
            receiptBooks = dao.getReceiptBooksOnce(),
            trash = dao.getTrashOnce(),
            dispatchLogs = dao.getDispatchLogsOnce(),
            trainingCredits = dao.getTrainingCreditsOnce()
        )
        dao.upsertSnapshot(
            SnapshotEntity(
                id = "sn_${System.currentTimeMillis()}",
                time = EthDateUtils.toEtDateTimeStr(),
                reason = reason,
                dataJson = dataJson
            )
        )
        dao.trimSnapshots(10)
    }

    suspend fun addAudit(action: String, detail: String, status: String = "INFO") {
        dao.insertAuditLog(
            AuditLogEntity(
                ts = EthDateUtils.toEtDateTimeStr(),
                action = action,
                detail = detail,
                status = status
            )
        )
    }

    suspend fun updateSecurityConfig(config: SecurityConfigEntity) {
        dao.upsertSecurityConfig(config)
    }

    suspend fun getSecurityConfigOnce(): SecurityConfigEntity =
        dao.getSecurityConfigOnce() ?: SecurityConfigEntity()

    suspend fun addViolation(v: ViolationEntity): Pair<Boolean, Boolean> {
        dao.upsertViolation(v)
        val padMarked = if (v.ticketNo.isNotBlank()) markTicketNoUsed(v.ticketNo, v.woreda) else false
        val recMarked = if (v.paid && v.paymentReceiptNo.isNotBlank()) markReceiptNoUsed(v.paymentReceiptNo) else false
        saveSnapshot("አዲስ ጥፋት ተመዘገበ፡ ${v.driver}")
        return padMarked to recMarked
    }

    suspend fun updateViolation(v: ViolationEntity): Pair<Boolean, Boolean> {
        dao.upsertViolation(v)
        val padMarked = if (v.ticketNo.isNotBlank()) markTicketNoUsed(v.ticketNo, v.woreda) else false
        val recMarked = if (v.paid && v.paymentReceiptNo.isNotBlank()) markReceiptNoUsed(v.paymentReceiptNo) else false
        saveSnapshot("ጥፋት ተስተካከለ፡ ${v.driver}")
        addAudit("ጥፋት መረጃ ተስተካከለ", "${v.driver} (${v.woreda}) — ${v.violation}", "OK")
        return padMarked to recMarked
    }

    suspend fun confirmPayment(violationId: String, receiptNo: String, payDate: String): Boolean {
        val all = dao.getViolationsOnce()
        val target = all.find { it.id == violationId } ?: return false
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val frozenInterest = calcInterestAsOf(target.fine, target.date, payDate, settings)
        dao.upsertViolation(
            target.copy(
                paid = true,
                paymentReceiptNo = receiptNo.trim(),
                paymentDate = payDate,
                paidInterest = frozenInterest
            )
        )
        val recMarked = markReceiptNoUsed(receiptNo)
        saveSnapshot("ክፍያ ተረጋገጠ፡ ${target.driver} (ደረሰኝ #$receiptNo)")
        return recMarked
    }

    suspend fun unpayViolation(violationId: String) {
        val target = dao.getViolationsOnce().find { it.id == violationId } ?: return
        dao.upsertViolation(
            target.copy(paid = false, paymentReceiptNo = "", paymentDate = "", paidInterest = 0)
        )
        saveSnapshot("ክፍያ ተሰረዘ፡ ${target.driver}")
    }

    suspend fun toggleDocumentReturned(violationId: String) {
        val target = dao.getViolationsOnce().find { it.id == violationId } ?: return
        dao.upsertViolation(target.copy(returned = !target.returned))
        saveSnapshot("ሰነድ ሁኔታ ተቀየረ፡ ${target.driver}")
    }

    suspend fun deleteViolationToTrash(violationId: String) {
        val target = dao.getViolationsOnce().find { it.id == violationId } ?: return
        dao.deleteViolationById(violationId)
        dao.upsertTrash(
            TrashEntryEntity(
                id = "tr_${System.currentTimeMillis()}",
                kind = "violation",
                label = "${target.driver} — ${target.violation}",
                deletedAt = EthDateUtils.toEtDateTimeStr(),
                payloadJson = JsonCodec.violationToJson(target).toString()
            )
        )
        saveSnapshot("ጥፋት ወደ መጣያ ተላከ፡ ${target.driver}")
    }

    suspend fun addTicketPad(pad: TicketPadEntity) {
        val statuses = JsonCodec.parseStatusesMap(pad.statusesJson)
        dao.getViolationsOnce().forEach { v ->
            val tp = EthDateUtils.parseSerial(v.ticketNo)
            if (tp != null && tp.num in pad.fromNum..pad.toNum && v.woreda == pad.woreda) {
                statuses[tp.num.toString()] = "used"
            }
        }
        dao.upsertTicketPad(pad.copy(statusesJson = JsonCodec.mapToStatusesJson(statuses)))
        saveSnapshot("አዲስ የቅጣት ፓድ ተመዘገበ፡ ${pad.code}")
    }

    suspend fun cycleTicketSheet(padId: String, sheetNum: Int) {
        val pad = dao.getTicketPadsOnce().find { it.id == padId } ?: return
        val statuses = JsonCodec.parseStatusesMap(pad.statusesJson)
        val key = sheetNum.toString()
        val next = when (statuses[key]) {
            "used" -> "void"
            "void" -> null
            else -> "used"
        }
        if (next == null) statuses.remove(key) else statuses[key] = next
        dao.upsertTicketPad(pad.copy(statusesJson = JsonCodec.mapToStatusesJson(statuses)))
    }

    suspend fun deleteTicketPadToTrash(padId: String) {
        val pad = dao.getTicketPadsOnce().find { it.id == padId } ?: return
        dao.deleteTicketPadById(padId)
        dao.upsertTrash(
            TrashEntryEntity(
                id = "tr_${System.currentTimeMillis()}",
                kind = "pad",
                label = "${pad.code} — ${pad.controller}",
                deletedAt = EthDateUtils.toEtDateTimeStr(),
                payloadJson = JsonCodec.ticketPadToJson(pad).toString()
            )
        )
        saveSnapshot("የቅጣት ፓድ ወደ መጣያ ተላከ፡ ${pad.code}")
    }

    suspend fun addReceiptBook(book: ReceiptBookEntity) {
        val statuses = JsonCodec.parseStatusesMap(book.statusesJson)
        dao.getViolationsOnce().forEach { v ->
            val rp = EthDateUtils.parseSerial(v.paymentReceiptNo)
            if (v.paid && rp != null && rp.num in book.fromNum..book.toNum) {
                statuses[rp.num.toString()] = "used"
            }
        }
        dao.upsertReceiptBook(book.copy(statusesJson = JsonCodec.mapToStatusesJson(statuses)))
        saveSnapshot("አዲስ የክፍያ ደረሰኝ ፓድ ተመዘገበ፡ ${book.code}")
    }

    suspend fun cycleReceiptSheet(bookId: String, sheetNum: Int) {
        val book = dao.getReceiptBooksOnce().find { it.id == bookId } ?: return
        val statuses = JsonCodec.parseStatusesMap(book.statusesJson)
        val key = sheetNum.toString()
        val next = when (statuses[key]) {
            "used" -> "void"
            "void" -> null
            else -> "used"
        }
        if (next == null) statuses.remove(key) else statuses[key] = next
        dao.upsertReceiptBook(book.copy(statusesJson = JsonCodec.mapToStatusesJson(statuses)))
    }

    suspend fun deleteReceiptBookToTrash(bookId: String) {
        val book = dao.getReceiptBooksOnce().find { it.id == bookId } ?: return
        dao.deleteReceiptBookById(bookId)
        dao.upsertTrash(
            TrashEntryEntity(
                id = "tr_${System.currentTimeMillis()}",
                kind = "receiptBook",
                label = "${book.code} — ${book.cashier}",
                deletedAt = EthDateUtils.toEtDateTimeStr(),
                payloadJson = JsonCodec.receiptBookToJson(book).toString()
            )
        )
        saveSnapshot("የክፍያ ደረሰኝ ፓድ ወደ መጣያ ተላከ፡ ${book.code}")
    }

    suspend fun addRemedialCredit(driverKey: String, amount: Int = 4) {
        val cur = dao.getTrainingCreditsOnce().find { it.driverKey == driverKey }?.credits ?: 0
        dao.upsertTrainingCredit(TrainingCreditEntity(driverKey, cur + amount))
        saveSnapshot("የማስተካከያ ስልጠና (−$amount ነጥብ) ተመዘገበ")
    }

    suspend fun restoreTrashEntry(trashId: String) {
        val entry = dao.getTrashOnce().find { it.id == trashId } ?: return
        val obj = try { JSONObject(entry.payloadJson) } catch (_: Exception) { return }
        when (entry.kind) {
            "pad" -> JsonCodec.ticketPadFromJson(obj)?.let { dao.upsertTicketPad(it) }
            "receiptBook" -> JsonCodec.receiptBookFromJson(obj)?.let { dao.upsertReceiptBook(it) }
            else -> JsonCodec.violationFromJson(obj)?.let { dao.upsertViolation(it) }
        }
        dao.deleteTrashById(trashId)
        saveSnapshot("ከመጣያ ተመለሰ፡ ${entry.label}")
    }

    suspend fun emptyTrash() {
        dao.clearTrash()
        saveSnapshot("መጣያ ጸዳ")
    }

    suspend fun restoreSnapshot(snapshotId: String): Boolean {
        val snap = dao.getSnapshotsOnce().find { it.id == snapshotId } ?: return false
        val parsed = JsonCodec.parseBackupJson(snap.dataJson) ?: return false
        replaceAllData(parsed, isDemo = false)
        return true
    }

    suspend fun restoreFromBackupJson(rawJson: String): Int? {
        val parsed = JsonCodec.parseBackupJson(rawJson) ?: return null
        saveSnapshot("ምትኬ ከመመለሱ በፊት")
        replaceAllData(parsed, isDemo = false)
        saveSnapshot("JSON ምትኬ ተመለሰ")
        return parsed.violations.size
    }

    private suspend fun replaceAllData(parsed: ParsedBackup, isDemo: Boolean) {
        dao.clearViolations()
        dao.clearTicketPads()
        dao.clearReceiptBooks()
        dao.clearTrash()
        dao.clearDispatchLogs()
        dao.clearTrainingCredits()
        dao.upsertViolations(parsed.violations)
        dao.upsertTicketPads(parsed.pads)
        dao.upsertReceiptBooks(parsed.receiptBooks)
        dao.upsertTrashAll(parsed.trash)
        dao.upsertDispatchLogs(parsed.dispatchLogs)
        dao.upsertTrainingCredits(parsed.trainingCredits)
        val curSettings = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(
            (parsed.settings ?: curSettings).copy(id = 1, isDemo = isDemo, seeded = true)
        )
    }

    suspend fun mergeDispatchJsonList(rawFiles: List<String>): MergeResult {
        var filesOk = 0
        var filesBad = 0
        var addV = 0
        var skipV = 0
        var addP = 0
        var addR = 0

        val existingV = dao.getViolationsOnce().map { it.id }.toMutableSet()
        val existingP = dao.getTicketPadsOnce().map { it.id }.toMutableSet()
        val existingR = dao.getReceiptBooksOnce().map { it.id }.toMutableSet()
        val existingD = dao.getDispatchLogsOnce().map { it.id }.toMutableSet()

        val newViolations = mutableListOf<ViolationEntity>()
        val newPads = mutableListOf<TicketPadEntity>()
        val newReceipts = mutableListOf<ReceiptBookEntity>()
        val newDispatches = mutableListOf<DispatchLogEntity>()

        for (raw in rawFiles) {
            val parsed = JsonCodec.parseBackupJson(raw)
            if (parsed == null) {
                filesBad++
                continue
            }
            filesOk++
            parsed.submissionMeta?.let { meta ->
                if (existingD.add(meta.id)) newDispatches.add(meta)
            }
            for (v in parsed.violations) {
                if (existingV.add(v.id)) {
                    newViolations.add(v)
                    addV++
                } else {
                    skipV++
                }
            }
            for (p in parsed.pads) {
                if (existingP.add(p.id)) {
                    newPads.add(p)
                    addP++
                }
            }
            for (r in parsed.receiptBooks) {
                if (existingR.add(r.id)) {
                    newReceipts.add(r)
                    addR++
                }
            }
        }

        if (filesOk > 0) {
            if (newViolations.isNotEmpty()) dao.upsertViolations(newViolations)
            if (newPads.isNotEmpty()) dao.upsertTicketPads(newPads)
            if (newReceipts.isNotEmpty()) dao.upsertReceiptBooks(newReceipts)
            if (newDispatches.isNotEmpty()) dao.upsertDispatchLogs(newDispatches)
            val s = dao.getSettingsOnce() ?: AppSettingsEntity()
            dao.upsertSettings(s.copy(isDemo = false, seeded = true))
            saveSnapshot("ከወረዳ JSON ተዋህዷል ($filesOk ፋይል)")
        }

        return MergeResult(filesOk, filesBad, addV, skipV, addP, addR)
    }

    suspend fun saveDispatchLog(meta: DispatchLogEntity) {
        dao.upsertDispatchLog(meta)
        saveSnapshot("ወደ ዞን መላኪያ ተዘጋጀ፡ ${meta.fromWoreda}")
    }

    suspend fun updateInterestSettings(graceDays: Int, dailyRatePct: Double, maxInterestPct: Double) {
        val cur = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(
            cur.copy(
                id = 1,
                graceDays = graceDays.coerceAtLeast(0),
                dailyRatePct = dailyRatePct.coerceAtLeast(0.0),
                maxInterestPct = maxInterestPct.coerceAtLeast(0.0),
                seeded = true
            )
        )
        saveSnapshot("የወለድ ቅንብር ተዘምኗል")
    }

    suspend fun clearAllForLiveUse() {
        dao.clearViolations()
        dao.clearTicketPads()
        dao.clearReceiptBooks()
        dao.clearTrash()
        dao.clearTrainingCredits()
        val cur = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(cur.copy(isDemo = false, seeded = true))
        saveSnapshot("ሁሉም ዳታ ለትክክለኛ ስራ ጸዳ")
    }

    suspend fun reloadDemoData() {
        dao.clearViolations()
        dao.clearTicketPads()
        dao.clearReceiptBooks()
        dao.clearTrash()
        dao.clearTrainingCredits()
        dao.upsertViolations(DemoDataFactory.buildViolations())
        dao.upsertTicketPads(DemoDataFactory.buildTicketPads())
        dao.upsertReceiptBooks(DemoDataFactory.buildReceiptBooks())
        val cur = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(cur.copy(isDemo = true, seeded = true))
    }

    suspend fun buildFullBackupJson(): String {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        return JsonCodec.exportFullBackupJson(
            settings = settings,
            violations = dao.getViolationsOnce(),
            pads = dao.getTicketPadsOnce(),
            receiptBooks = dao.getReceiptBooksOnce(),
            trash = dao.getTrashOnce(),
            dispatchLogs = dao.getDispatchLogsOnce(),
            trainingCredits = dao.getTrainingCreditsOnce()
        )
    }

    private suspend fun markTicketNoUsed(ticketNo: String, woreda: String): Boolean {
        val parsed = EthDateUtils.parseSerial(ticketNo) ?: return false
        for (pad in dao.getTicketPadsOnce()) {
            if (parsed.num in pad.fromNum..pad.toNum) {
                val samePrefix = pad.prefix.isEmpty() || pad.prefix == parsed.prefix
                if (samePrefix && pad.woreda == woreda) {
                    val statuses = JsonCodec.parseStatusesMap(pad.statusesJson)
                    statuses[parsed.num.toString()] = "used"
                    dao.upsertTicketPad(pad.copy(statusesJson = JsonCodec.mapToStatusesJson(statuses)))
                    return true
                }
            }
        }
        return false
    }

    private suspend fun markReceiptNoUsed(receiptNo: String): Boolean {
        val parsed = EthDateUtils.parseSerial(receiptNo) ?: return false
        for (book in dao.getReceiptBooksOnce()) {
            if (parsed.num in book.fromNum..book.toNum) {
                val samePrefix = book.prefix.isEmpty() || book.prefix == parsed.prefix
                if (samePrefix) {
                    val statuses = JsonCodec.parseStatusesMap(book.statusesJson)
                    statuses[parsed.num.toString()] = "used"
                    dao.upsertReceiptBook(book.copy(statusesJson = JsonCodec.mapToStatusesJson(statuses)))
                    return true
                }
            }
        }
        return false
    }
}
