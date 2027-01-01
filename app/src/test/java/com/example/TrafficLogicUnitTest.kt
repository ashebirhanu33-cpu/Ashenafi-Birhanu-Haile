package com.example

import com.example.data.DemoDataFactory
import com.example.data.JsonCodec
import com.example.data.TrafficRepository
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
import com.example.util.SecurityUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TrafficLogicUnitTest {

    private val repo = TrafficRepository(NoOpTrafficDao())

    @Test
    fun `ethiopian calendar round-trip including leap year pagume 6`() {
        // 2015 E.C. is a leap year ((2015 + 1) % 4 == 0) -> Pagume has 6 days
        assertTrue(EthDateUtils.isEthLeapYear(2015))
        assertEquals(6, EthDateUtils.maxDaysInMonth(2015, 13))
        // 2016 E.C. is a non-leap year -> Pagume has 5 days
        assertFalse(EthDateUtils.isEthLeapYear(2016))
        assertEquals(5, EthDateUtils.maxDaysInMonth(2016, 13))

        val dates = listOf(
            Triple(2015, 13, 6), // Pagume 6 leap day
            Triple(2016, 1, 1),  // Meskerem 1 New Year
            Triple(2016, 13, 5), // Pagume 5 non-leap year end
            Triple(2017, 1, 1),  // Meskerem 1, 2017 E.C.
            Triple(2017, 6, 15)  // Mid-year date
        )
        for ((y, m, d) in dates) {
            val iso = EthDateUtils.ethToGregorianIso(y, m, d)
            val back = EthDateUtils.isoToEthDate(iso)
            assertEquals("Year mismatch for $y-$m-$d ($iso)", y, back.year)
            assertEquals("Month mismatch for $y-$m-$d ($iso)", m, back.month)
            assertEquals("Day mismatch for $y-$m-$d ($iso)", d, back.day)
        }
    }

    @Test
    fun `parseSerial and formatSheetNo preserve prefixes and leading zeros`() {
        val plain = EthDateUtils.parseSerial("0012")
        assertNotNull(plain)
        assertEquals("", plain!!.prefix)
        assertEquals(4, plain.padLen)
        assertEquals(12, plain.num)
        assertEquals("0050", EthDateUtils.formatSheetNo(plain.prefix, plain.padLen, 50))

        val prefixed = EthDateUtils.parseSerial("REC-0007")
        assertNotNull(prefixed)
        assertEquals("REC-", prefixed!!.prefix)
        assertEquals(4, prefixed.padLen)
        assertEquals(7, prefixed.num)
        assertEquals("REC-0042", EthDateUtils.formatSheetNo(prefixed.prefix, prefixed.padLen, 42))

        assertNull(EthDateUtils.parseSerial("   "))
        assertNull(EthDateUtils.parseSerial("ABC"))
    }

    @Test
    fun `interest respects grace period, daily rate, cap, and payment freeze`() {
        val settings = AppSettingsEntity(graceDays = 10, dailyRatePct = 5.0, maxInterestPct = 50.0)
        // Within grace period -> 0
        assertEquals(0, repo.calcInterestAsOf(1000, "2026-01-01", "2026-01-11", settings))
        // 4 days past grace (14 - 10 = 4) -> 20% of 1000 = 200
        assertEquals(200, repo.calcInterestAsOf(1000, "2026-01-01", "2026-01-15", settings))
        // 30 days past grace (150%) capped at 50% -> 500
        assertEquals(500, repo.calcInterestAsOf(1000, "2026-01-01", "2026-02-10", settings))

        // Uncapped settings
        val uncapped = settings.copy(maxInterestPct = 0.0)
        assertEquals(1500, repo.calcInterestAsOf(1000, "2026-01-01", "2026-02-10", uncapped))

        // Freeze-on-payment: uses paidInterest when paid
        val paidViolation = DemoDataFactory.buildViolations().first().copy(
            paid = true,
            fine = 1000,
            date = "2024-01-01",
            paymentDate = "2024-01-15",
            paidInterest = 200
        )
        assertEquals(200, repo.getViolationInterest(paidViolation, uncapped))
    }

    @Test
    fun `book counts stay balanced and backup json round-trips cleanly`() {
        val counts = JsonCodec.computeBookCounts(1, 50, """{"1":"used","2":"used","5":"void"}""")
        assertEquals(50, counts.total)
        assertEquals(2, counts.used)
        assertEquals(1, counts.voided)
        assertEquals(47, counts.unused)
        assertTrue(counts.balanced)

        val violations = DemoDataFactory.buildViolations()
        val pads = DemoDataFactory.buildTicketPads()
        val receipts = DemoDataFactory.buildReceiptBooks()
        val settings = AppSettingsEntity(graceDays = 10, dailyRatePct = 5.0, maxInterestPct = 100.0)

        val json = JsonCodec.exportFullBackupJson(
            settings = settings,
            violations = violations,
            pads = pads,
            receiptBooks = receipts,
            trash = emptyList(),
            dispatchLogs = emptyList(),
            trainingCredits = listOf(TrainingCreditEntity("drv1", 4))
        )
        val parsed = JsonCodec.parseBackupJson(json)
        assertNotNull(parsed)
        assertEquals(violations.size, parsed!!.violations.size)
        assertEquals(pads.size, parsed.pads.size)
        assertEquals(receipts.size, parsed.receiptBooks.size)
        assertEquals(100.0, parsed.settings?.maxInterestPct ?: -1.0, 0.001)
        assertEquals(4, parsed.trainingCredits.first().credits)
    }

    @Test
    fun `single violation print html escapes user text and share text includes totals`() {
        val v = DemoDataFactory.buildViolations().first().copy(
            driver = "አበበ <Test>",
            fine = 1000,
            paid = false
        )
        val html = JsonCodec.buildSingleViolationPrintHtml(v, 250, AppSettingsEntity())
        assertTrue(html.contains("&lt;Test&gt;"))
        assertFalse(html.contains("<Test>"))
        assertTrue(html.contains("1,250"))

        val share = JsonCodec.buildViolationShareText(v, 250)
        assertTrue(share.contains("አበበ <Test>"))
        assertTrue(share.contains("1,250 ብር"))
        assertTrue(share.contains("አልተከፈለም"))
    }

    @Test
    fun `password hash is deterministic and salted`() {
        val h1 = SecurityUtils.hashPassword("BenchSheko@2016")
        val h2 = SecurityUtils.hashPassword("BenchSheko@2016")
        val h3 = SecurityUtils.hashPassword("Different@2016")
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
    }
}

private class NoOpTrafficDao : TrafficDao {
    override fun observeViolations(): Flow<List<ViolationEntity>> = emptyFlow()
    override suspend fun getViolationsOnce(): List<ViolationEntity> = emptyList()
    override suspend fun upsertViolation(entity: ViolationEntity) {}
    override suspend fun upsertViolations(entities: List<ViolationEntity>) {}
    override suspend fun deleteViolationById(id: String) {}
    override suspend fun clearViolations() {}

    override fun observeTicketPads(): Flow<List<TicketPadEntity>> = emptyFlow()
    override suspend fun getTicketPadsOnce(): List<TicketPadEntity> = emptyList()
    override suspend fun upsertTicketPad(entity: TicketPadEntity) {}
    override suspend fun upsertTicketPads(entities: List<TicketPadEntity>) {}
    override suspend fun deleteTicketPadById(id: String) {}
    override suspend fun clearTicketPads() {}

    override fun observeReceiptBooks(): Flow<List<ReceiptBookEntity>> = emptyFlow()
    override suspend fun getReceiptBooksOnce(): List<ReceiptBookEntity> = emptyList()
    override suspend fun upsertReceiptBook(entity: ReceiptBookEntity) {}
    override suspend fun upsertReceiptBooks(entities: List<ReceiptBookEntity>) {}
    override suspend fun deleteReceiptBookById(id: String) {}
    override suspend fun clearReceiptBooks() {}

    override fun observeDispatchLogs(): Flow<List<DispatchLogEntity>> = emptyFlow()
    override suspend fun getDispatchLogsOnce(): List<DispatchLogEntity> = emptyList()
    override suspend fun upsertDispatchLog(entity: DispatchLogEntity) {}
    override suspend fun upsertDispatchLogs(entities: List<DispatchLogEntity>) {}
    override suspend fun clearDispatchLogs() {}

    override fun observeTrash(): Flow<List<TrashEntryEntity>> = emptyFlow()
    override suspend fun getTrashOnce(): List<TrashEntryEntity> = emptyList()
    override suspend fun upsertTrash(entity: TrashEntryEntity) {}
    override suspend fun upsertTrashAll(entities: List<TrashEntryEntity>) {}
    override suspend fun deleteTrashById(id: String) {}
    override suspend fun clearTrash() {}

    override fun observeSnapshots(): Flow<List<SnapshotEntity>> = emptyFlow()
    override suspend fun getSnapshotsOnce(): List<SnapshotEntity> = emptyList()
    override suspend fun upsertSnapshot(entity: SnapshotEntity) {}
    override suspend fun trimSnapshots(keepCount: Int) {}

    override fun observeAuditLogs(): Flow<List<AuditLogEntity>> = emptyFlow()
    override suspend fun getAuditLogsOnce(): List<AuditLogEntity> = emptyList()
    override suspend fun insertAuditLog(entity: AuditLogEntity) {}

    override fun observeTrainingCredits(): Flow<List<TrainingCreditEntity>> = emptyFlow()
    override suspend fun getTrainingCreditsOnce(): List<TrainingCreditEntity> = emptyList()
    override suspend fun upsertTrainingCredit(entity: TrainingCreditEntity) {}
    override suspend fun upsertTrainingCredits(entities: List<TrainingCreditEntity>) {}
    override suspend fun clearTrainingCredits() {}

    override fun observeSettings(): Flow<AppSettingsEntity?> = emptyFlow()
    override suspend fun getSettingsOnce(): AppSettingsEntity? = null
    override suspend fun upsertSettings(entity: AppSettingsEntity) {}

    override fun observeSecurityConfig(): Flow<SecurityConfigEntity?> = emptyFlow()
    override suspend fun getSecurityConfigOnce(): SecurityConfigEntity? = null
    override suspend fun upsertSecurityConfig(entity: SecurityConfigEntity) {}
}
