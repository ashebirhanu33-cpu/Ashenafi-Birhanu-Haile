package com.example.ui

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiChatMessage
import com.example.ai.AiUiState
import com.example.ai.TrafficAiService
import com.example.data.JsonCodec
import com.example.data.MergeResult
import com.example.data.TrafficConstants
import com.example.data.TrafficRepository
import com.example.data.WoredaSummaryRow
import com.example.data.db.AppSettingsEntity
import com.example.data.db.AuditLogEntity
import com.example.data.db.DispatchLogEntity
import com.example.data.db.ReceiptBookEntity
import com.example.data.db.SecurityConfigEntity
import com.example.data.db.SnapshotEntity
import com.example.data.db.TicketPadEntity
import com.example.data.db.TrafficDatabase
import com.example.data.db.TrashEntryEntity
import com.example.data.db.ViolationEntity
import com.example.util.EthDateUtils
import com.example.util.SecurityUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    SEARCH("ጥፋቶች"),
    PADS("ቅጣት ፓድ"),
    RECEIPTS("ደረሰኝ"),
    ITEMS("ሰነዶች"),
    SIX_MO("6+ ወር"),
    SUMMARY("ሪፖርት"),
    AI("AI ረዳት"),
    SETTINGS("ቅንብር")
}

data class PendingAdminAction(
    val title: String,
    val detail: String,
    val onApproved: suspend () -> Unit
)

data class PendingConfirm(
    val title: String,
    val message: String,
    val onConfirm: suspend () -> Unit
)

data class TrafficUiState(
    val violations: List<ViolationEntity> = emptyList(),
    val ticketPads: List<TicketPadEntity> = emptyList(),
    val receiptBooks: List<ReceiptBookEntity> = emptyList(),
    val dispatchLogs: List<DispatchLogEntity> = emptyList(),
    val trashEntries: List<TrashEntryEntity> = emptyList(),
    val snapshots: List<SnapshotEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val trainingCredits: Map<String, Int> = emptyMap(),
    val settings: AppSettingsEntity = AppSettingsEntity(),
    val securityConfig: SecurityConfigEntity = SecurityConfigEntity(),
    val ready: Boolean = false
)

data class ToastEvent(val message: String, val isError: Boolean = false)

class TrafficViewModel(application: Application) : AndroidViewModel(application) {
    private val db = TrafficDatabase.getInstance(application)
    private val prefs = application.getSharedPreferences("bsz_prefs", Context.MODE_PRIVATE)
    val repo = TrafficRepository(db.trafficDao())
    private val aiService = TrafficAiService()
    private var activeAiJob: Job? = null

    private val _themeMode = MutableStateFlow(prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _aiUiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiUiState: StateFlow<AiUiState> = _aiUiState.asStateFlow()

    private val _aiMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val aiMessages: StateFlow<List<AiChatMessage>> = _aiMessages.asStateFlow()

    private val _aiIncludeLiveData = MutableStateFlow(true)
    val aiIncludeLiveData: StateFlow<Boolean> = _aiIncludeLiveData.asStateFlow()

    private val _lastFailedPrompt = MutableStateFlow<String?>(null)
    val lastFailedPrompt: StateFlow<String?> = _lastFailedPrompt.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _showChangePwDialog = MutableStateFlow(false)
    val showChangePwDialog: StateFlow<Boolean> = _showChangePwDialog.asStateFlow()

    private val _authError = MutableStateFlow("")
    val authError: StateFlow<String> = _authError.asStateFlow()

    private val _activeTab = MutableStateFlow(AppTab.SEARCH)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _scopeWoreda = MutableStateFlow(TrafficConstants.SCOPE_ALL)
    val scopeWoreda: StateFlow<String> = _scopeWoreda.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _payFilter = MutableStateFlow("ALL")
    val payFilter: StateFlow<String> = _payFilter.asStateFlow()

    private val _padStatusFilter = MutableStateFlow("ALL")
    val padStatusFilter: StateFlow<String> = _padStatusFilter.asStateFlow()

    private val _receiptStatusFilter = MutableStateFlow("ALL")
    val receiptStatusFilter: StateFlow<String> = _receiptStatusFilter.asStateFlow()

    private val _itemStatusFilter = MutableStateFlow("ALL")
    val itemStatusFilter: StateFlow<String> = _itemStatusFilter.asStateFlow()

    private val _lastMergeResult = MutableStateFlow<MergeResult?>(null)
    val lastMergeResult: StateFlow<MergeResult?> = _lastMergeResult.asStateFlow()

    private val _pendingAdmin = MutableStateFlow<PendingAdminAction?>(null)
    val pendingAdmin: StateFlow<PendingAdminAction?> = _pendingAdmin.asStateFlow()

    private val _adminAuthError = MutableStateFlow("")
    val adminAuthError: StateFlow<String> = _adminAuthError.asStateFlow()

    private val _pendingConfirm = MutableStateFlow<PendingConfirm?>(null)
    val pendingConfirm: StateFlow<PendingConfirm?> = _pendingConfirm.asStateFlow()

    private val _toasts = MutableSharedFlow<ToastEvent>(extraBufferCapacity = 8)
    val toasts: SharedFlow<ToastEvent> = _toasts.asSharedFlow()

    private var lastActivityMs: Long = System.currentTimeMillis()

    val uiState: StateFlow<TrafficUiState> = combine(
        combine(repo.violations, repo.ticketPads, repo.receiptBooks, repo.dispatchLogs) { v, p, r, d ->
            listOf(v, p, r, d)
        },
        combine(repo.trashEntries, repo.snapshots, repo.auditLogs, repo.trainingCredits) { t, s, a, c ->
            listOf(t, s, a, c)
        },
        combine(repo.settings, repo.securityConfig) { st, sec -> st to sec }
    ) { part1, part2, (settings, securityConfig) ->
        @Suppress("UNCHECKED_CAST")
        TrafficUiState(
            violations = part1[0] as List<ViolationEntity>,
            ticketPads = part1[1] as List<TicketPadEntity>,
            receiptBooks = part1[2] as List<ReceiptBookEntity>,
            dispatchLogs = part1[3] as List<DispatchLogEntity>,
            trashEntries = part2[0] as List<TrashEntryEntity>,
            snapshots = part2[1] as List<SnapshotEntity>,
            auditLogs = part2[2] as List<AuditLogEntity>,
            trainingCredits = part2[3] as Map<String, Int>,
            settings = settings,
            securityConfig = securityConfig,
            ready = true
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TrafficUiState())

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
        }
    }

    fun recordUserActivity() {
        lastActivityMs = System.currentTimeMillis()
    }

    fun checkIdleTimeout() {
        if (_isUnlocked.value && System.currentTimeMillis() - lastActivityMs > SecurityUtils.IDLE_TIMEOUT_MS) {
            viewModelScope.launch {
                repo.addAudit("ራስ-ሰር መቆለፊያ", "ለ15 ደቂቃ እንቅስቃሴ ስላልነበረ ተቆልፏል", "LOCK")
                _isUnlocked.value = false
                _authError.value = ""
            }
        }
    }

    fun emitToast(message: String, isError: Boolean = false) {
        _toasts.tryEmit(ToastEvent(message, isError))
    }

    fun setThemeMode(mode: String) {
        recordUserActivity()
        val normalized = if (mode in listOf("SYSTEM", "LIGHT", "DARK")) mode else "SYSTEM"
        _themeMode.value = normalized
        prefs.edit().putString("theme_mode", normalized).apply()
    }

    fun setActiveTab(tab: AppTab) {
        recordUserActivity()
        _activeTab.value = tab
    }

    fun setScopeWoreda(woreda: String) {
        recordUserActivity()
        _scopeWoreda.value = woreda
    }

    fun setSearchQuery(query: String) {
        recordUserActivity()
        _searchQuery.value = query
    }

    fun setPayFilter(filter: String) {
        recordUserActivity()
        _payFilter.value = filter
    }

    fun setPadStatusFilter(filter: String) {
        recordUserActivity()
        _padStatusFilter.value = filter
    }

    fun setReceiptStatusFilter(filter: String) {
        recordUserActivity()
        _receiptStatusFilter.value = filter
    }

    fun setItemStatusFilter(filter: String) {
        recordUserActivity()
        _itemStatusFilter.value = filter
    }

    // Security operations
    fun login(password: String) {
        viewModelScope.launch {
            val cfg = repo.getSecurityConfigOnce()
            if (cfg.lockUntilMs > System.currentTimeMillis()) {
                _authError.value = "በብዙ ስህተት ምክንያት ለ5 ደቂቃ ተዘግቷል። እባክዎ ትንሽ ቆይተው ይሞክሩ።"
                return@launch
            }
            val hash = SecurityUtils.hashPassword(password)
            if (hash == cfg.pwHash) {
                repo.updateSecurityConfig(cfg.copy(fails = 0, lockUntilMs = 0L))
                repo.addAudit("መግቢያ", "አስተዳዳሪ በስኬት ገባ", "OK")
                _authError.value = ""
                lastActivityMs = System.currentTimeMillis()
                if (cfg.mustChange) {
                    _showChangePwDialog.value = true
                } else {
                    _isUnlocked.value = true
                }
            } else {
                val fails = cfg.fails + 1
                if (fails >= SecurityUtils.MAX_FAILS) {
                    repo.updateSecurityConfig(
                        cfg.copy(fails = 0, lockUntilMs = System.currentTimeMillis() + SecurityUtils.LOCK_DURATION_MS)
                    )
                    repo.addAudit("የተሳሳተ ሙከራ", "5 ጊዜ ተሳስቷል — ለ5 ደቂቃ ተዘጋ", "ALERT")
                    _authError.value = "5 ጊዜ ተሳስተዋል! ለ5 ደቂቃ ተዘግቷል።"
                } else {
                    repo.updateSecurityConfig(cfg.copy(fails = fails))
                    repo.addAudit("የተሳሳተ ሙከራ", "ሙከራ $fails/${SecurityUtils.MAX_FAILS}", "FAIL")
                    _authError.value = "የተሳሳተ ይለፍ ቃል ($fails/${SecurityUtils.MAX_FAILS})"
                }
            }
        }
    }

    fun setNewPassword(pw1: String, pw2: String): String? {
        if (pw1.length < 8) return "ይለፍ ቃሉ ቢያንስ 8 ቁምፊ መሆን አለበት።"
        if (pw1 != pw2) return "ሁለቱ ይለፍ ቃሎች አይዛመዱም።"
        viewModelScope.launch {
            val hash = SecurityUtils.hashPassword(pw1)
            repo.updateSecurityConfig(
                SecurityConfigEntity(id = 1, pwHash = hash, mustChange = false, fails = 0, lockUntilMs = 0L)
            )
            repo.addAudit("ይለፍ ቃል ተቀየረ", "አስተዳዳሪ አዲስ የተመሰጠረ (SHA-256) ይለፍ ቃል አዘጋጀ", "OK")
            _showChangePwDialog.value = false
            _isUnlocked.value = true
            _authError.value = ""
            lastActivityMs = System.currentTimeMillis()
            emitToast("አዲስ የአስተዳዳሪ ይለፍ ቃል ተቀምጧል።")
        }
        return null
    }

    fun lockApp() {
        viewModelScope.launch {
            repo.addAudit("መቆለፍ", "መተግበሪያው በአስተዳዳሪ ተቆለፈ", "LOCK")
            _isUnlocked.value = false
            _authError.value = ""
        }
    }

    fun requestChangePassword() {
        requestAdminAuth(
            title = "ይለፍ ቃል መቀየር",
            detail = "የአሁኑን የአስተዳዳሪ ይለፍ ቃል ያረጋግጡ።"
        ) {
            _showChangePwDialog.value = true
        }
    }

    fun dismissChangePassword() {
        _showChangePwDialog.value = false
    }

    fun requestAdminAuth(title: String, detail: String, onApproved: suspend () -> Unit) {
        _adminAuthError.value = ""
        _pendingAdmin.value = PendingAdminAction(title, detail, onApproved)
    }

    fun cancelAdminAuth() {
        _pendingAdmin.value = null
        _adminAuthError.value = ""
    }

    fun submitAdminAuth(password: String) {
        val pending = _pendingAdmin.value ?: return
        viewModelScope.launch {
            val cfg = repo.getSecurityConfigOnce()
            val hash = SecurityUtils.hashPassword(password)
            if (cfg.pwHash != null && hash == cfg.pwHash) {
                repo.addAudit(pending.title, pending.detail, "APPROVED")
                _pendingAdmin.value = null
                _adminAuthError.value = ""
                pending.onApproved()
            } else {
                repo.addAudit("የተከለከለ ሙከራ", "${pending.title} — የተሳሳተ ይለፍ ቃል", "DENIED")
                _adminAuthError.value = "የተሳሳተ የአስተዳዳሪ ይለፍ ቃል!"
            }
        }
    }

    fun requestConfirm(title: String, message: String, onConfirm: suspend () -> Unit) {
        _pendingConfirm.value = PendingConfirm(title, message, onConfirm)
    }

    fun cancelConfirm() {
        _pendingConfirm.value = null
    }

    fun acceptConfirm() {
        val p = _pendingConfirm.value ?: return
        _pendingConfirm.value = null
        viewModelScope.launch { p.onConfirm() }
    }

    // Violations
    fun addViolation(v: ViolationEntity) {
        viewModelScope.launch {
            val (padMarked, recMarked) = repo.addViolation(v)
            emitToast(
                if (padMarked || recMarked) "ጥፋቱ ተመዝግቦ ተያያዥ ቁጥሮቹም ተዘምነዋል።"
                else "ጥፋቱ በተሳካ ሁኔታ ተመዝግቧል።"
            )
        }
    }

    fun updateViolation(v: ViolationEntity) {
        viewModelScope.launch {
            val (padMarked, recMarked) = repo.updateViolation(v)
            emitToast(
                if (padMarked || recMarked) "መዝገቡ ተስተካክሎ ተያያዥ ቁጥሮቹም ተዘምነዋል።"
                else "የጥፋቱ መረጃ በተሳካ ሁኔታ ተስተካክሏል።"
            )
        }
    }

    fun confirmPayment(violationId: String, receiptNo: String, payDate: String) {
        viewModelScope.launch {
            val recMarked = repo.confirmPayment(violationId, receiptNo, payDate)
            emitToast(
                if (recMarked) "ክፍያው ተረጋግጦ ደረሰኝ #$receiptNo «ተከፈለበት» ተብሏል።"
                else "ክፍያው በደረሰኝ #$receiptNo ተረጋግጧል።"
            )
        }
    }

    fun unpayViolationWithAuth(v: ViolationEntity) {
        requestAdminAuth(
            title = "ክፍያ መሰረዝ",
            detail = "የ${v.driver} ክፍያ (ደረሰኝ #${v.paymentReceiptNo}) ወደ «አልተከፈለም» እንዲመለስ"
        ) {
            repo.unpayViolation(v.id)
            emitToast("መዝገቡ ወደ ያልተከፈለ ተመልሷል።")
        }
    }

    fun toggleDocumentReturned(violationId: String) {
        viewModelScope.launch {
            repo.toggleDocumentReturned(violationId)
            emitToast("የሰነድ ሁኔታ ተቀይሯል።")
        }
    }

    fun deleteViolationWithAuth(v: ViolationEntity) {
        requestAdminAuth(
            title = "ጥፋት መሰረዝ",
            detail = "የ${v.driver} (${v.violation}) መዝገብ ወደ መጣያ እንዲላክ"
        ) {
            repo.deleteViolationToTrash(v.id)
            emitToast("መዝገቡ ወደ መጣያ ተላከ።")
        }
    }

    fun addRemedialTrainingWithConfirm(driverKey: String) {
        requestConfirm(
            title = "የማስተካከያ ስልጠና (−4 ነጥብ · አንቀጽ 96)",
            message = "አሽከርካሪው የእገዳ ደረጃ ከመድረሱ በፊት የማስተካከያ ስልጠና ማጠናቀቁን አረጋግጠው 4 ነጥብ መቀነስ ይፈልጋሉ?"
        ) {
            repo.addRemedialCredit(driverKey, 4)
            emitToast("በአንቀጽ 96 መሠረት 4 ነጥብ ተቀንሷል።")
        }
    }

    // Ticket Pads
    fun addTicketPad(pad: TicketPadEntity) {
        viewModelScope.launch {
            repo.addTicketPad(pad)
            emitToast("የቅጣት ፓዱ ተመዝግቧል።")
        }
    }

    fun cycleTicketSheet(padId: String, sheetNum: Int) {
        viewModelScope.launch {
            repo.cycleTicketSheet(padId, sheetNum)
        }
    }

    fun deleteTicketPadWithAuth(pad: TicketPadEntity) {
        requestAdminAuth(
            title = "የቅጣት ፓድ መሰረዝ",
            detail = "የቅጣት ፓድ ${pad.code} (${pad.controller}) ወደ መጣያ እንዲላክ"
        ) {
            repo.deleteTicketPadToTrash(pad.id)
            emitToast("የቅጣት ፓዱ ወደ መጣያ ተላከ።")
        }
    }

    // Receipt Books
    fun addReceiptBook(book: ReceiptBookEntity) {
        viewModelScope.launch {
            repo.addReceiptBook(book)
            emitToast("የክፍያ ደረሰኝ ፓዱ ተመዝግቧል።")
        }
    }

    fun cycleReceiptSheet(bookId: String, sheetNum: Int) {
        viewModelScope.launch {
            repo.cycleReceiptSheet(bookId, sheetNum)
        }
    }

    fun deleteReceiptBookWithAuth(book: ReceiptBookEntity) {
        requestAdminAuth(
            title = "የክፍያ ደረሰኝ ርክክብ መሰረዝ",
            detail = "የክፍያ ደረሰኝ ${book.code} (${book.cashier}) ወደ መጣያ እንዲላክ"
        ) {
            repo.deleteReceiptBookToTrash(book.id)
            emitToast("የክፍያ ደረሰኝ ፓዱ ወደ መጣያ ተላከ።")
        }
    }

    // Settings, Trash, Snapshots, Backup & Merge
    fun saveInterestSettings(graceDays: Int, dailyRatePct: Double, maxInterestPct: Double) {
        viewModelScope.launch {
            repo.updateInterestSettings(graceDays, dailyRatePct, maxInterestPct)
            emitToast("የወለድ ቅንብሩ ተቀምጧል።")
        }
    }

    fun restoreTrash(trashId: String) {
        viewModelScope.launch {
            repo.restoreTrashEntry(trashId)
            emitToast("መዝገቡ በተሳካ ሁኔታ ተመልሷል።")
        }
    }

    fun emptyTrashWithAuth() {
        if (uiState.value.trashEntries.isEmpty()) return
        requestAdminAuth(
            title = "መጣያ ማጽዳት",
            detail = "በመጣያ ውስጥ ያሉ ሁሉም መዝገቦች በቋሚነት ይሰረዛሉ።"
        ) {
            repo.emptyTrash()
            emitToast("መጣያው ጸድቷል።")
        }
    }

    fun restoreSnapshotWithAuth(snap: SnapshotEntity) {
        requestAdminAuth(
            title = "ወደ ቀደመ ምትኬ መመለስ",
            detail = "ወደ «${snap.reason}» (${snap.time}) ለመመለስ"
        ) {
            val ok = repo.restoreSnapshot(snap.id)
            emitToast(if (ok) "ዳታው ወደ ተመረጠው Snapshot ተመልሷል።" else "ምትኬውን መመለስ አልተቻለም።", !ok)
        }
    }

    fun clearAllForLiveUseWithAuth() {
        requestAdminAuth(
            title = "ሁሉንም ዳታ ማጽዳት",
            detail = "ሁሉም ጥፋቶች፣ ፓዶችና ደረሰኞች ይጸዳሉ።"
        ) {
            repo.clearAllForLiveUse()
            emitToast("ሁሉም ዳታ ጸድቷል — ለትክክለኛ ስራ ዝግጁ ነው።")
        }
    }

    fun loadDemoDataWithConfirm() {
        requestConfirm(
            title = "የሙከራ ዳታ መጫን",
            message = "የአሁኑን መዝገብ በሙከራ ዳታ (Demo Data) መተካት ይፈልጋሉ?"
        ) {
            repo.reloadDemoData()
            emitToast("የሙከራ ዳታ ተጭኗል።")
        }
    }

    fun restoreBackupJsonWithAuth(rawJson: String) {
        val preview = JsonCodec.parseBackupJson(rawJson)
        if (preview == null) {
            emitToast("ትክክለኛ የJSON ምትኬ ፋይል አይደለም።", true)
            return
        }
        val curCount = uiState.value.violations.size
        requestAdminAuth(
            title = "ምትኬ መመለስ",
            detail = "አሁን ያሉት $curCount መዝገቦች በፋይሉ ${preview.violations.size} መዝገቦች ይተካሉ።"
        ) {
            val count = repo.restoreFromBackupJson(rawJson)
            if (count != null) emitToast("የJSON ምትኬው በተሳካ ሁኔታ ተመልሷል።")
            else emitToast("ምትኬውን መመለስ አልተቻለም።", true)
        }
    }

    fun mergeDispatchFiles(rawFiles: List<String>) {
        viewModelScope.launch {
            val res = repo.mergeDispatchJsonList(rawFiles)
            _lastMergeResult.value = res
            emitToast(
                if (res.filesOk > 0) "${res.filesOk} የወረዳ ፋይል ተዋህዷል (+${res.addedViolations} ጥፋት)።"
                else "ትክክለኛ የJSON ፋይል አልተገኘም።",
                res.filesOk == 0
            )
        }
    }

    suspend fun prepareBackupJson(): String = repo.buildFullBackupJson()

    suspend fun prepareAndLogDispatch(
        woreda: String,
        period: String,
        preparedBy: String,
        approvedBy: String,
        note: String
    ): Pair<String, String> {
        val state = uiState.value
        val vs = state.violations.filter { it.woreda == woreda }
        val ps = state.ticketPads.filter { it.woreda == woreda }
        val rs = state.receiptBooks.filter { it.woreda == woreda }
        val paidFine = vs.filter { it.paid }.sumOf { it.fine.toLong() }
        val paidInt = vs.filter { it.paid }.sumOf { repo.getViolationInterest(it, state.settings).toLong() }
        val meta = DispatchLogEntity(
            id = "dm_${System.currentTimeMillis()}",
            fromWoreda = woreda,
            period = period.ifBlank { EthDateUtils.currentEtYearMonth() },
            preparedBy = preparedBy,
            approvedBy = approvedBy,
            note = note,
            sentAt = EthDateUtils.toEtDateTimeStr(),
            count = vs.size,
            paidTotal = paidFine + paidInt
        )
        repo.saveDispatchLog(meta)
        val json = JsonCodec.exportDispatchJson(meta, state.settings, vs, ps, rs)
        val slug = woreda.split(" ").first().replace(Regex("""[^a-zA-Z0-9ሀ-፿]"""), "_")
        val fname = "BSZ_${slug}_${meta.period.replace(Regex("""\s+"""), "_")}_dispatch.json"
        return fname to json
    }

    fun buildSummaryRows(state: TrafficUiState = uiState.value): List<WoredaSummaryRow> {
        return TrafficConstants.WOREDAS.map { w ->
            val vs = state.violations.filter { it.woreda == w }
            val ps = state.ticketPads.filter { it.woreda == w }
            val rs = state.receiptBooks.filter { it.woreda == w }
            var padT = 0; var padU = 0; var recT = 0; var recU = 0
            ps.forEach { val c = JsonCodec.computeBookCounts(it.fromNum, it.toNum, it.statusesJson); padT += c.total; padU += c.used }
            rs.forEach { val c = JsonCodec.computeBookCounts(it.fromNum, it.toNum, it.statusesJson); recT += c.total; recU += c.used }
            val paidFine = vs.filter { it.paid }.sumOf { it.fine.toLong() }
            val paidInt = vs.filter { it.paid }.sumOf { repo.getViolationInterest(it, state.settings).toLong() }
            val unpaidFine = vs.filter { !it.paid }.sumOf { it.fine.toLong() }
            val unpaidInt = vs.filter { !it.paid }.sumOf { repo.getViolationInterest(it, state.settings).toLong() }
            WoredaSummaryRow(
                woreda = w,
                count = vs.size,
                points = vs.sumOf { it.points },
                paidFine = paidFine,
                paidInt = paidInt,
                paidTotal = paidFine + paidInt,
                unpaidFine = unpaidFine,
                unpaidInt = unpaidInt,
                held = vs.count { it.heldType.isNotBlank() && !it.returned },
                sixMo = vs.count { EthDateUtils.daysBetween(it.date, null) >= 180 },
                padUsed = padU,
                padTotal = padT,
                recUsed = recU,
                recTotal = recT
            )
        }
    }

    fun scopedViolations(state: TrafficUiState): List<ViolationEntity> =
        if (_scopeWoreda.value == TrafficConstants.SCOPE_ALL) state.violations
        else state.violations.filter { it.woreda == _scopeWoreda.value }

    fun scopedPads(state: TrafficUiState): List<TicketPadEntity> =
        if (_scopeWoreda.value == TrafficConstants.SCOPE_ALL) state.ticketPads
        else state.ticketPads.filter { it.woreda == _scopeWoreda.value }

    fun scopedReceiptBooks(state: TrafficUiState): List<ReceiptBookEntity> =
        if (_scopeWoreda.value == TrafficConstants.SCOPE_ALL) state.receiptBooks
        else state.receiptBooks.filter { it.woreda == _scopeWoreda.value }

    // --- Gemini AI Assistant (Firebase AI Logic) ---

    fun setAiIncludeLiveData(include: Boolean) {
        recordUserActivity()
        _aiIncludeLiveData.value = include
    }

    fun clearAiChat() {
        recordUserActivity()
        activeAiJob?.cancel()
        activeAiJob = null
        _aiMessages.value = emptyList()
        _aiUiState.value = AiUiState.Idle
        _lastFailedPrompt.value = null
    }

    fun analyzeReportWithAi() {
        recordUserActivity()
        _activeTab.value = AppTab.AI
        val scopeLabel = if (_scopeWoreda.value == TrafficConstants.SCOPE_ALL) {
            "ሁሉም የቤንች ሸኮ ዞን ወረዳዎችና ከተማ አስተዳደሮች"
        } else {
            _scopeWoreda.value
        }
        askAi(
            prompt = "የ$scopeLabel ወቅታዊ የትራፊክ ሪፖርት ዳታን በጥልቀት ተንትን። ዋና ዋና ግኝቶችን፣ ያልተከፈለ ቅጣትና የ6+ ወር ስጋቶችን፣ የፓድ እና የደረሰኝ ርክክብ ሁኔታን እንዲሁም 3 ተግባራዊ የማሻሻያ ምክሮችን በግልጽ አማርኛ አቅርብ።",
            includeDataContext = true
        )
    }

    fun retryLastAiPrompt() {
        val prompt = _lastFailedPrompt.value ?: return
        askAi(prompt, includeDataContext = _aiIncludeLiveData.value)
    }

    fun askAi(prompt: String, includeDataContext: Boolean = _aiIncludeLiveData.value) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        recordUserActivity()

        activeAiJob?.cancel()
        val historySnapshot = _aiMessages.value
        val userMsgId = "ai_u_${System.currentTimeMillis()}"
        val modelMsgId = "ai_m_${System.currentTimeMillis() + 1}"

        _lastFailedPrompt.value = null
        _aiMessages.value = historySnapshot + AiChatMessage(
            id = userMsgId,
            isUser = true,
            text = trimmed
        )
        _aiUiState.value = AiUiState.Loading

        val dataContext = if (includeDataContext) buildAiDataContext() else ""

        activeAiJob = viewModelScope.launch {
            try {
                var insertedPlaceholder = false
                val fullText = aiService.streamChat(
                    history = historySnapshot,
                    userPrompt = trimmed,
                    dataContext = dataContext,
                    onChunk = { accumulated ->
                        if (!insertedPlaceholder) {
                            insertedPlaceholder = true
                            _aiMessages.value = _aiMessages.value + AiChatMessage(
                                id = modelMsgId,
                                isUser = false,
                                text = accumulated,
                                isStreaming = true
                            )
                        } else {
                            _aiMessages.value = _aiMessages.value.map { msg ->
                                if (msg.id == modelMsgId) msg.copy(text = accumulated, isStreaming = true)
                                else msg
                            }
                        }
                        _aiUiState.value = AiUiState.Streaming(accumulated)
                    }
                )

                if (fullText.isNotBlank()) {
                    _aiMessages.value = if (insertedPlaceholder) {
                        _aiMessages.value.map { msg ->
                            if (msg.id == modelMsgId) msg.copy(text = fullText, isStreaming = false)
                            else msg
                        }
                    } else {
                        _aiMessages.value + AiChatMessage(
                            id = modelMsgId,
                            isUser = false,
                            text = fullText,
                            isStreaming = false
                        )
                    }
                    _aiUiState.value = AiUiState.Success(fullText)
                    repo.addAudit("AI ጥያቄ", "በGemini AI ረዳት ትንተና ተፈጽሟል", "OK")
                } else {
                    _lastFailedPrompt.value = trimmed
                    _aiUiState.value = AiUiState.Error("ሞዴሉ ባዶ ምላሽ መልሷል። እባክዎ ድጋሚ ይሞክሩ።")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("TrafficViewModel", "AI request timed out after fallback attempt", e)
                _lastFailedPrompt.value = trimmed
                _aiUiState.value = AiUiState.Error("የAI ጥያቄው ጊዜው አልቋል። እባክዎ የኢንተርኔት ግንኙነትዎን አረጋግጠው ድጋሚ ይሞክሩ።")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("TrafficViewModel", "Firebase AI request failed", e)
                _lastFailedPrompt.value = trimmed
                _aiUiState.value = AiUiState.Error(
                    e.localizedMessage ?: "ከGemini AI ጋር መገናኘት አልተቻለም።"
                )
            }
        }
    }

    private fun buildAiDataContext(): String {
        val state = uiState.value
        val scoped = scopedViolations(state)
        val pads = scopedPads(state)
        val receipts = scopedReceiptBooks(state)
        val scopeLabel = if (_scopeWoreda.value == TrafficConstants.SCOPE_ALL) {
            "All Bench Sheko Zone (11 Woredas/Towns)"
        } else {
            _scopeWoreda.value
        }

        val paidFine = scoped.filter { it.paid }.sumOf { it.fine.toLong() }
        val paidInt = scoped.filter { it.paid }.sumOf { repo.getViolationInterest(it, state.settings).toLong() }
        val unpaidFine = scoped.filter { !it.paid }.sumOf { it.fine.toLong() }
        val unpaidInt = scoped.filter { !it.paid }.sumOf { repo.getViolationInterest(it, state.settings).toLong() }
        val heldCount = scoped.count { it.heldType.isNotBlank() && !it.returned }
        val sixMoCount = scoped.count { EthDateUtils.daysBetween(it.date, null) >= 180 }
        val sixMoUnpaid = scoped.count { !it.paid && EthDateUtils.daysBetween(it.date, null) >= 180 }
        val missingReceipt = scoped.count { it.paid && it.paymentReceiptNo.isBlank() }
        val missingTicket = scoped.count { it.ticketNo.isBlank() }
        val appealsOpen = scoped.count { it.appealStatus == "OFFICE_2D" || it.appealStatus == "BODY_5D" }

        var padUsed = 0; var padTotal = 0
        pads.forEach {
            val c = JsonCodec.computeBookCounts(it.fromNum, it.toNum, it.statusesJson)
            padUsed += c.used; padTotal += c.total
        }
        var recUsed = 0; var recTotal = 0
        receipts.forEach {
            val c = JsonCodec.computeBookCounts(it.fromNum, it.toNum, it.statusesJson)
            recUsed += c.used; recTotal += c.total
        }

        val woredaLines = buildSummaryRows(state)
            .filter { it.count > 0 || it.padTotal > 0 || it.recTotal > 0 }
            .joinToString("\n") { r ->
                "- ${r.woreda}: violations=${r.count}, points=${r.points}, paid=${r.paidTotal} ETB (principal=${r.paidFine}, int=${r.paidInt}), unpaid=${r.unpaidFine + r.unpaidInt} ETB, held=${r.held}, 6+mo=${r.sixMo}, pads=${r.padUsed}/${r.padTotal}, receipts=${r.recUsed}/${r.recTotal}"
            }

        return """
            Date (Ethiopian): ${EthDateUtils.todayEtLabel()}
            Scope: $scopeLabel
            Data Type: ${if (state.settings.isDemo) "Demo Data" else "Live Operational Data"}
            Interest Rule: graceDays=${state.settings.graceDays}, dailyRatePct=${state.settings.dailyRatePct}%, maxCapPct=${state.settings.maxInterestPct}%
            Totals: violations=${scoped.size}, paidPrincipal=$paidFine ETB, paidInterest=$paidInt ETB, totalCollected=${paidFine + paidInt} ETB, unpaidPrincipal=$unpaidFine ETB, unpaidInterest=$unpaidInt ETB, totalUnpaid=${unpaidFine + unpaidInt} ETB
            Alerts: heldDocumentsNotReturned=$heldCount, sixPlusMonthsTotal=$sixMoCount, sixPlusMonthsUnpaid=$sixMoUnpaid, openAppeals=$appealsOpen, paidMissingReceiptNo=$missingReceipt, missingTicketPadNo=$missingTicket
            Books: ticketPads=${pads.size} ($padUsed/$padTotal used), receiptBooks=${receipts.size} ($recUsed/$recTotal used)
            Active Woredas:
            ${woredaLines.ifBlank { "- None with records yet" }}
        """.trimIndent()
    }
}
