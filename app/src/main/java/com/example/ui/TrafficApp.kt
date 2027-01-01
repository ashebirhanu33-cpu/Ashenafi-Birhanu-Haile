package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.JsonCodec
import com.example.data.TrafficConstants
import com.example.data.db.ReceiptBookEntity
import com.example.data.db.TicketPadEntity
import com.example.data.db.ViolationEntity
import com.example.ui.components.AddViolationDialog
import com.example.ui.components.AdminAuthDialog
import com.example.ui.components.AppDropdownField
import com.example.ui.components.AuditLogDialog
import com.example.ui.components.ChangePasswordDialog
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.KpiCard
import com.example.ui.components.RecordPaymentDialog
import com.example.ui.components.SecurityGateOverlay
import com.example.ui.screens.AddBookDialog
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.BookItemModel
import com.example.ui.screens.BookTrackingScreen
import com.example.ui.screens.ConfiscatedItemsScreen
import com.example.ui.screens.DispatchDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SixMonthsOverdueScreen
import com.example.ui.screens.ViolationsScreen
import com.example.ui.screens.ZoneReportScreen
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber700
import com.example.ui.theme.Blue700
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Rose700
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate950
import com.example.ui.theme.Teal700
import com.example.util.EthDateUtils
import com.example.util.PrintHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class KpiSpec(
    val label: String,
    val value: String,
    val subtitle: String,
    val accent: Color
)

@Composable
fun TrafficApp(viewModel: TrafficViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val showChangePwDialog by viewModel.showChangePwDialog.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val scopeWoreda by viewModel.scopeWoreda.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val payFilter by viewModel.payFilter.collectAsStateWithLifecycle()
    val padStatusFilter by viewModel.padStatusFilter.collectAsStateWithLifecycle()
    val receiptStatusFilter by viewModel.receiptStatusFilter.collectAsStateWithLifecycle()
    val itemStatusFilter by viewModel.itemStatusFilter.collectAsStateWithLifecycle()
    val lastMergeResult by viewModel.lastMergeResult.collectAsStateWithLifecycle()
    val pendingAdmin by viewModel.pendingAdmin.collectAsStateWithLifecycle()
    val adminAuthError by viewModel.adminAuthError.collectAsStateWithLifecycle()
    val pendingConfirm by viewModel.pendingConfirm.collectAsStateWithLifecycle()
    val aiUiState by viewModel.aiUiState.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val aiIncludeLiveData by viewModel.aiIncludeLiveData.collectAsStateWithLifecycle()
    val lastFailedPrompt by viewModel.lastFailedPrompt.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

    var showAddViolation by remember { mutableStateOf(false) }
    var editingViolation by remember { mutableStateOf<ViolationEntity?>(null) }
    var payingViolation by remember { mutableStateOf<ViolationEntity?>(null) }
    var showAddPad by remember { mutableStateOf(false) }
    var showAddReceiptBook by remember { mutableStateOf(false) }
    var showDispatch by remember { mutableStateOf(false) }
    var showAuditLog by remember { mutableStateOf(false) }

    // Pending file export payload for SAF CreateDocument
    var pendingSaveContent by remember { mutableStateOf<String?>(null) }
    var pendingSaveSuccessMsg by remember { mutableStateOf("") }

    val createJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val content = pendingSaveContent
        pendingSaveContent = null
        if (uri != null && content != null) {
            scope.launch {
                val ok = writeTextToUri(context, uri, content)
                if (ok) viewModel.emitToast(pendingSaveSuccessMsg.ifBlank { "JSON ፋይሉ ተቀምጧል።" })
                else viewModel.emitToast("ፋይሉን ማስቀመጥ አልተቻለም።", true)
            }
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        val content = pendingSaveContent
        pendingSaveContent = null
        if (uri != null && content != null) {
            scope.launch {
                val ok = writeTextToUri(context, uri, content)
                if (ok) viewModel.emitToast(pendingSaveSuccessMsg.ifBlank { "CSV ፋይሉ ወርዷል።" })
                else viewModel.emitToast("CSV ፋይሉን ማስቀመጥ አልተቻለም።", true)
            }
        }
    }

    val openRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = readTextFromUri(context, uri)
                if (text != null) viewModel.restoreBackupJsonWithAuth(text)
                else viewModel.emitToast("ፋይሉን ማንበብ አልተቻለም።", true)
            }
        }
    }

    val openMergeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val texts = uris.mapNotNull { readTextFromUri(context, it) }
                viewModel.mergeDispatchFiles(texts)
            }
        }
    }

    fun launchJsonSave(fileName: String, content: String, successMsg: String) {
        pendingSaveContent = content
        pendingSaveSuccessMsg = successMsg
        createJsonLauncher.launch(fileName)
    }

    fun launchCsvSave(fileName: String, content: String) {
        pendingSaveContent = content
        pendingSaveSuccessMsg = "CSV ፋይሉ ወርዷል፦ $fileName"
        createCsvLauncher.launch(fileName)
    }

    fun exportFullBackup() {
        scope.launch {
            val json = viewModel.prepareBackupJson()
            val tag = if (scopeWoreda == TrafficConstants.SCOPE_ALL) "bench_sheko_zone" else scopeWoreda.split(" ").first()
            val fname = "${tag}_backup_${EthDateUtils.todayIso()}.json"
            launchJsonSave(fname, json, "JSON ምትኬ ወርዷል፦ $fname")
        }
    }

    fun printZoneReport() {
        val rows = viewModel.buildSummaryRows(uiState)
        val paidMissingRec = uiState.violations.count { it.paid && it.paymentReceiptNo.isBlank() }
        val missingTicket = uiState.violations.count { it.ticketNo.isBlank() }
        val qualityMsg = if (paidMissingRec == 0 && missingTicket == 0) {
            "የሪፖርት ጥራት ማረጋገጫ ✓ — ሁሉም «ተከፍሏል» የተባሉ መዝገቦች የክፍያ ደረሰኝ ቁጥር አላቸው፣ ሁሉም ጥፋቶች የቅጣት ፓድ ቁጥር ተያይዞላቸዋል።"
        } else {
            "የጥራት ማስጠንቀቂያ፦ የክፍያ ደረሰኝ ቁጥር የሌላቸው «ተከፍሏል» መዝገቦች፡ $paidMissingRec • የቅጣት ፓድ ቁጥር የሌላቸው ጥፋቶች፡ $missingTicket።"
        }
        val scopeLabel = if (scopeWoreda == TrafficConstants.SCOPE_ALL) "ሁሉም የቤንች ሸኮ ዞን ወረዳዎችና ከተማ አስተዳደሮች" else scopeWoreda
        val html = JsonCodec.buildPrintableReportHtml(scopeLabel, uiState.settings, rows, qualityMsg)
        PrintHelper.printHtmlReport(context, "BSZ_Traffic_Report_${EthDateUtils.todayIso()}", html)
    }

    fun printSingleViolation(v: ViolationEntity) {
        val interest = viewModel.repo.getViolationInterest(v, uiState.settings)
        val html = JsonCodec.buildSingleViolationPrintHtml(v, interest, uiState.settings)
        PrintHelper.printHtmlReport(context, "BSZ_Ticket_${v.ticketNo.ifBlank { v.id }}", html)
    }

    fun sharePlainText(subject: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        try {
            context.startActivity(Intent.createChooser(intent, subject))
        } catch (_: Exception) {
            viewModel.emitToast("ለማጋራት ተስማሚ መተግበሪያ አልተገኘም።", true)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toasts.collect { toast ->
            snackbarHostState.showSnackbar(toast.message)
        }
    }

    if (!uiState.ready) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().background(Slate950)
        ) {
            Text("በመጫን ላይ...", color = Color.White, style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    if (!isUnlocked) {
        SecurityGateOverlay(
            securityConfig = uiState.securityConfig,
            authError = authError,
            onLogin = { viewModel.login(it) },
            onSetupPassword = { p1, p2 -> viewModel.setNewPassword(p1, p2) }
        )
        return
    }

    val scopedViolations = remember(uiState.violations, scopeWoreda) { viewModel.scopedViolations(uiState) }
    val scopedPads = remember(uiState.ticketPads, scopeWoreda) { viewModel.scopedPads(uiState) }
    val scopedReceipts = remember(uiState.receiptBooks, scopeWoreda) { viewModel.scopedReceiptBooks(uiState) }
    val heldItemsCount = remember(scopedViolations) { scopedViolations.count { it.heldType.isNotBlank() && !it.returned } }
    val sixMoCount = remember(scopedViolations) { scopedViolations.count { EthDateUtils.daysBetween(it.date, null) >= 180 } }

    val getInterest: (ViolationEntity) -> Int = remember(uiState.settings) {
        { v -> viewModel.repo.getViolationInterest(v, uiState.settings) }
    }

    val tabCounts = mapOf(
        AppTab.SEARCH to scopedViolations.size,
        AppTab.PADS to scopedPads.size,
        AppTab.RECEIPTS to scopedReceipts.size,
        AppTab.ITEMS to heldItemsCount,
        AppTab.SIX_MO to sixMoCount,
        AppTab.SUMMARY to 0,
        AppTab.AI to 0,
        AppTab.SETTINGS to uiState.trashEntries.size
    )

    val tabIcons = mapOf(
        AppTab.SEARCH to Icons.Filled.Search,
        AppTab.PADS to Icons.Filled.ConfirmationNumber,
        AppTab.RECEIPTS to Icons.Filled.ReceiptLong,
        AppTab.ITEMS to Icons.Filled.FolderOpen,
        AppTab.SIX_MO to Icons.Filled.Schedule,
        AppTab.SUMMARY to Icons.Filled.Assessment,
        AppTab.AI to Icons.Filled.AutoAwesome,
        AppTab.SETTINGS to Icons.Filled.Settings
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding()
                )
            },
            floatingActionButton = {
                if (activeTab != AppTab.AI) {
                    ExtendedFloatingActionButton(
                        onClick = { showAddViolation = true },
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text("ጥፋት መዝግብ") },
                        containerColor = Teal700,
                        contentColor = Color.White,
                        modifier = Modifier.navigationBarsPadding().testTag("fab_add_violation")
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { _ ->
            Column(modifier = Modifier.fillMaxSize()) {
                // Civic Authority Top Bar
                Surface(
                    color = Slate950,
                    contentColor = Color.White,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Surface(
                            color = Teal700,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("ቤ", color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ቤንች ሸኮ ዞን ትራፊክ",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Offline Room • Gemini AI • 557/2016",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate300,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { exportFullBackup() }, modifier = Modifier.testTag("top_backup_btn")) {
                            Icon(Icons.Filled.Backup, contentDescription = "JSON ምትኬ", tint = Color.White)
                        }
                        IconButton(onClick = { printZoneReport() }, modifier = Modifier.testTag("top_print_btn")) {
                            Icon(Icons.Filled.Print, contentDescription = "አትም (PDF)", tint = Color.White)
                        }
                        IconButton(onClick = { showAuditLog = true }, modifier = Modifier.testTag("top_audit_btn")) {
                            Icon(Icons.Filled.Security, contentDescription = "የኦዲት መዝገብ", tint = Color.White)
                        }
                        IconButton(onClick = { viewModel.lockApp() }, modifier = Modifier.testTag("top_lock_btn")) {
                            Icon(Icons.Filled.Lock, contentDescription = "ቆልፍ", tint = Color(0xFFFDA4AF))
                        }
                    }
                }

                // Body with adaptive NavigationRail on tablets
                Row(modifier = Modifier.fillMaxSize()) {
                    if (isExpanded) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight().navigationBarsPadding()
                        ) {
                            AppTab.entries.forEach { tab ->
                                val count = tabCounts[tab] ?: 0
                                val icon = tabIcons[tab] ?: Icons.Filled.Search
                                NavigationRailItem(
                                    selected = activeTab == tab,
                                    onClick = { viewModel.setActiveTab(tab) },
                                    icon = {
                                        RailIconWithBadge(icon = icon, count = count, isDanger = tab == AppTab.SIX_MO)
                                    },
                                    label = { Text(tab.label, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        // Scrollable Tab Bar on phones/medium screens
                        if (!isExpanded) {
                            PrimaryScrollableTabRow(
                                selectedTabIndex = activeTab.ordinal,
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.primary,
                                edgePadding = 8.dp
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val count = tabCounts[tab] ?: 0
                                    val selected = activeTab == tab
                                    Tab(
                                        selected = selected,
                                        onClick = { viewModel.setActiveTab(tab) },
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = tab.label,
                                                    maxLines = 1,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                                if (count > 0) {
                                                    Badge(
                                                        containerColor = when (tab) {
                                                            AppTab.SIX_MO -> Rose700
                                                            AppTab.RECEIPTS -> Blue700
                                                            AppTab.ITEMS -> Amber700
                                                            AppTab.SETTINGS -> MaterialTheme.colorScheme.outline
                                                            else -> Teal700
                                                        },
                                                        contentColor = Color.White
                                                    ) {
                                                        Text(count.toString(), style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        // Scrollable content area
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .navigationBarsPadding(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Centered fluid container for wide tablets, laptops & desktops
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 1280.dp)
                                    .align(Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Scope Bar
                                val scopeOptions = remember {
                                    listOf(TrafficConstants.SCOPE_ALL to "ሁሉም (ቤንች ሸኮ ዞን ማጠቃለያ)") +
                                        TrafficConstants.WOREDAS.map { it to it }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AppDropdownField(
                                            label = "ወረዳ / ከተማ አስተዳደር",
                                            selectedLabel = scopeOptions.find { it.first == scopeWoreda }?.second ?: scopeWoreda,
                                            options = scopeOptions,
                                            onSelect = { viewModel.setScopeWoreda(it) }
                                        )
                                        if (uiState.settings.isDemo) {
                                            Surface(
                                                color = Amber100,
                                                shape = RoundedCornerShape(8.dp),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, Amber700.copy(alpha = 0.35f)),
                                                modifier = Modifier.fillMaxWidth().testTag("demo_data_banner")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = "የሙከራ ዳታ (Demo Data) ንቁ ነው — ለትክክለኛ ስራ ከመጀመርዎ በፊት ያጽዱ።",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(0xFF78350F),
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Button(
                                                        onClick = { viewModel.clearAllForLiveUseWithAuth() },
                                                        colors = ButtonDefaults.buttonColors(containerColor = Amber700, contentColor = Color.White),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                        modifier = Modifier.testTag("clear_demo_banner_btn")
                                                    ) {
                                                        Text("ለስራ አጽዳ", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = "የትክክለኛ ስራ ዳታ ንቁ ነው (100% Offline በዚህ ስልክ ተቀምጧል)።",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                // KPI Strip
                                val paidFine = scopedViolations.filter { it.paid }.sumOf { it.fine.toLong() }
                                val paidInt = scopedViolations.filter { it.paid }.sumOf { getInterest(it).toLong() }
                                val unpaidFine = scopedViolations.filter { !it.paid }.sumOf { it.fine.toLong() }
                                val unpaidInt = scopedViolations.filter { !it.paid }.sumOf { getInterest(it).toLong() }
                                var padT = 0; var padU = 0; var recT = 0; var recU = 0
                                scopedPads.forEach {
                                    val c = JsonCodec.computeBookCounts(it.fromNum, it.toNum, it.statusesJson)
                                    padT += c.total; padU += c.used
                                }
                                scopedReceipts.forEach {
                                    val c = JsonCodec.computeBookCounts(it.fromNum, it.toNum, it.statusesJson)
                                    recT += c.total; recU += c.used
                                }

                                val kpiItems = listOf(
                                    KpiSpec("ጠቅላላ ጥፋቶች", EthDateUtils.fmtMoney(scopedViolations.size), "6+ ወር ያለፉ፡ ${EthDateUtils.fmtMoney(sixMoCount)}", Teal700),
                                    KpiSpec("ጠቅላላ የተሰበሰበ (ብር)", EthDateUtils.fmtMoney(paidFine + paidInt), "ዋና፡ ${EthDateUtils.fmtMoney(paidFine)} • ወለድ፡ ${EthDateUtils.fmtMoney(paidInt)}", Emerald700),
                                    KpiSpec("ያልተከፈለ ጠቅላላ (ብር)", EthDateUtils.fmtMoney(unpaidFine + unpaidInt), "ዋና፡ ${EthDateUtils.fmtMoney(unpaidFine)} • ወለድ፡ ${EthDateUtils.fmtMoney(unpaidInt)}", Rose700),
                                    KpiSpec("የቅጣት ፓድ (ተቀጣ/ጠቅ.)", "$padU / $padT", "ፓዶች፡ ${scopedPads.size} (ተቆጣጣሪ)", Teal700),
                                    KpiSpec("ክፍያ ደረሰኝ (ተከፈለ/ጠቅ.)", "$recU / $recT", "ፓዶች፡ ${scopedReceipts.size} (ገንዘብ ያዥ)", Blue700),
                                    KpiSpec("ያልተመለሱ ሰነዶች", EthDateUtils.fmtMoney(heldItemsCount), "ከጠቅላላ የተያዙ", Amber700)
                                )

                                if (isExpanded) {
                                    // Balanced 3x2 grid on laptops, desktops & tablets (no horizontal scrollbar needed)
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        kpiItems.chunked(3).forEach { rowItems ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                rowItems.forEach { item ->
                                                    KpiCard(
                                                        label = item.label,
                                                        value = item.value,
                                                        subtitle = item.subtitle,
                                                        accentColor = item.accent,
                                                        flexibleWidth = true,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                                    ) {
                                        kpiItems.forEach { item ->
                                            KpiCard(
                                                label = item.label,
                                                value = item.value,
                                                subtitle = item.subtitle,
                                                accentColor = item.accent
                                            )
                                        }
                                    }
                                }

                                // Active Tab Screen
                                when (activeTab) {
                                    AppTab.SEARCH -> ViolationsScreen(
                                        violations = scopedViolations,
                                        settings = uiState.settings,
                                        trainingCredits = uiState.trainingCredits,
                                        searchQuery = searchQuery,
                                        payFilter = payFilter,
                                        getInterest = getInterest,
                                        onSearchChange = { viewModel.setSearchQuery(it) },
                                        onPayFilterChange = { viewModel.setPayFilter(it) },
                                        onOpenPay = { payingViolation = it },
                                        onEdit = { editingViolation = it },
                                        onPrintTicket = { printSingleViolation(it) },
                                        onShare = { v ->
                                            val text = JsonCodec.buildViolationShareText(v, getInterest(v))
                                            sharePlainText("የትራፊክ ጥፋት — ${v.driver}", text)
                                        },
                                        onUnpay = { viewModel.unpayViolationWithAuth(it) },
                                        onDelete = { viewModel.deleteViolationWithAuth(it) },
                                        onRemedialTraining = { viewModel.addRemedialTrainingWithConfirm(it) },
                                        onExportCsv = {
                                            val rows = scopedViolations.map { v ->
                                                val intr = getInterest(v)
                                                listOf(
                                                    EthDateUtils.toEtDateStr(v.date), v.date, v.driver, v.license, v.plate,
                                                    v.woreda, v.kebele, v.location, v.violation, v.ticketNo, v.paymentReceiptNo,
                                                    if (v.paymentDate.isNotBlank()) EthDateUtils.toEtDateStr(v.paymentDate) else "",
                                                    v.points, v.fine, intr, v.fine + intr,
                                                    if (v.paid) "ተከፍሏል" else "አልተከፈለም", v.heldType, v.archiveNo,
                                                    if (v.returned) "ተመልሷል" else if (v.heldType.isNotBlank()) "ተይዟል" else ""
                                                )
                                            }
                                            val csv = JsonCodec.buildCsv(
                                                listOf(
                                                    "ቀን (ኢ.አ.አ.)", "ቀን (ISO)", "አሽከርካሪ", "መንጃ ፈቃድ", "ታርጋ", "ወረዳ/ከተማ",
                                                    "ቀበሌ", "ቦታ", "ጥፋት", "የቅጣት ፓድ ቁ.", "የክፍያ ደረሰኝ ቁ.", "የክፍያ ቀን",
                                                    "ነጥብ", "ዋና ቅጣት", "ወለድ", "ጠቅላላ", "ክፍያ ሁኔታ", "የተያዘ ሰነድ", "ማህደር ቁጥር", "ሰነድ ሁኔታ"
                                                ),
                                                rows
                                            )
                                            launchCsvSave("bench_sheko_violations_${EthDateUtils.todayIso()}.csv", csv)
                                        }
                                    )

                                    AppTab.PADS -> BookTrackingScreen(
                                        books = scopedPads.map {
                                            BookItemModel(it.id, it.code, it.controller, it.woreda, it.date, it.fromNum, it.toNum, it.prefix, it.padLen, it.statusesJson)
                                        },
                                        isReceiptBook = false,
                                        statusFilter = padStatusFilter,
                                        onStatusFilterChange = { viewModel.setPadStatusFilter(it) },
                                        onCycleSheet = { id, num -> viewModel.cycleTicketSheet(id, num) },
                                        onDeleteBook = { b -> scopedPads.find { it.id == b.id }?.let { viewModel.deleteTicketPadWithAuth(it) } },
                                        onOpenAddDialog = { showAddPad = true },
                                        onExportCsv = {
                                            val rows = scopedPads.map { p ->
                                                val c = JsonCodec.computeBookCounts(p.fromNum, p.toNum, p.statusesJson)
                                                listOf(p.code, p.controller, p.woreda, EthDateUtils.toEtDateStr(p.date), p.fromNum, p.toNum, c.total, c.used, c.unused, c.voided)
                                            }
                                            val csv = JsonCodec.buildCsv(
                                                listOf("የቅጣት ፓድ መለያ", "ተቆጣጣሪ", "ወረዳ/ከተማ", "ቀን", "ከ", "እስከ", "ጠቅላላ", "ተቀጣ", "ያልተቀጣ", "ተበላሸ"),
                                                rows
                                            )
                                            launchCsvSave("bench_sheko_ticket_pads_${EthDateUtils.todayIso()}.csv", csv)
                                        }
                                    )

                                    AppTab.RECEIPTS -> BookTrackingScreen(
                                        books = scopedReceipts.map {
                                            BookItemModel(it.id, it.code, it.cashier, it.woreda, it.date, it.fromNum, it.toNum, it.prefix, it.padLen, it.statusesJson)
                                        },
                                        isReceiptBook = true,
                                        statusFilter = receiptStatusFilter,
                                        onStatusFilterChange = { viewModel.setReceiptStatusFilter(it) },
                                        onCycleSheet = { id, num -> viewModel.cycleReceiptSheet(id, num) },
                                        onDeleteBook = { b -> scopedReceipts.find { it.id == b.id }?.let { viewModel.deleteReceiptBookWithAuth(it) } },
                                        onOpenAddDialog = { showAddReceiptBook = true },
                                        onExportCsv = {
                                            val rows = scopedReceipts.map { p ->
                                                val c = JsonCodec.computeBookCounts(p.fromNum, p.toNum, p.statusesJson)
                                                listOf(p.code, p.cashier, p.woreda, EthDateUtils.toEtDateStr(p.date), p.fromNum, p.toNum, c.total, c.used, c.unused, c.voided)
                                            }
                                            val csv = JsonCodec.buildCsv(
                                                listOf("የክፍያ ደረሰኝ መለያ", "ገንዘብ ያዥ", "ወረዳ/ከተማ", "የርክክብ ቀን (ኢ.አ.አ.)", "ከ", "እስከ", "ጠቅላላ", "ተከፈለበት", "ያልተጠቀመ", "ተበላሸ"),
                                                rows
                                            )
                                            launchCsvSave("bench_sheko_payment_receipts_${EthDateUtils.todayIso()}.csv", csv)
                                        }
                                    )

                                    AppTab.ITEMS -> ConfiscatedItemsScreen(
                                        violations = scopedViolations,
                                        statusFilter = itemStatusFilter,
                                        onStatusFilterChange = { viewModel.setItemStatusFilter(it) },
                                        onToggleReturn = { viewModel.toggleDocumentReturned(it) },
                                        onExportCsv = {
                                            val rows = scopedViolations.filter { it.heldType.isNotBlank() }.map { v ->
                                                listOf(
                                                    EthDateUtils.toEtDateStr(v.date), v.date, v.driver, v.plate, v.woreda,
                                                    v.kebele, v.location, v.heldType, v.archiveNo, v.ticketNo, v.paymentReceiptNo,
                                                    if (v.returned) "ተመልሷል" else "ተይዟል"
                                                )
                                            }
                                            val csv = JsonCodec.buildCsv(
                                                listOf("ቀን (ኢ.አ.አ.)", "ቀን (ISO)", "አሽከርካሪ", "ታርጋ", "ወረዳ/ከተማ", "ቀበሌ", "ቦታ", "የተያዘው አይነት", "ማህደር ቁጥር", "የቅጣት ፓድ", "የክፍያ ደረሰኝ", "ሁኔታ"),
                                                rows
                                            )
                                            launchCsvSave("bench_sheko_confiscated_${EthDateUtils.todayIso()}.csv", csv)
                                        }
                                    )

                                    AppTab.SIX_MO -> SixMonthsOverdueScreen(
                                        violations = scopedViolations,
                                        getInterest = getInterest,
                                        onExportCsv = {
                                            val rows = scopedViolations.filter { EthDateUtils.daysBetween(it.date, null) >= 180 }.map { v ->
                                                val intr = getInterest(v)
                                                listOf(
                                                    EthDateUtils.toEtDateStr(v.date), v.date, EthDateUtils.daysBetween(v.date, null),
                                                    v.driver, v.woreda, v.kebele, v.location, v.violation, v.fine, intr,
                                                    v.fine + intr, if (v.paid) "ተከፍሏል" else "አልተከፈለም", v.heldType
                                                )
                                            }
                                            val csv = JsonCodec.buildCsv(
                                                listOf("ቀን (ኢ.አ.አ.)", "ቀን (ISO)", "ያለፈበት ቀን", "አሽከርካሪ", "ወረዳ/ከተማ", "ቀበሌ", "ቦታ", "ጥፋት", "ዋና ቅጣት", "ወለድ", "ጠቅላላ", "ክፍያ", "ሰነድ"),
                                                rows
                                            )
                                            launchCsvSave("bench_sheko_6plus_months_${EthDateUtils.todayIso()}.csv", csv)
                                        }
                                    )

                                    AppTab.SUMMARY -> ZoneReportScreen(
                                        scopeWoreda = scopeWoreda,
                                        settings = uiState.settings,
                                        violations = uiState.violations,
                                        rows = viewModel.buildSummaryRows(uiState),
                                        dispatchLogs = uiState.dispatchLogs,
                                        lastMergeResult = lastMergeResult,
                                        onOpenDispatch = { showDispatch = true },
                                        onMergeFiles = { openMergeLauncher.launch(arrayOf("application/json", "*/*")) },
                                        onExportCsv = {
                                            val rows = viewModel.buildSummaryRows(uiState).map { r ->
                                                listOf(
                                                    r.woreda, r.count, r.points, r.paidFine, r.paidInt, r.paidTotal,
                                                    r.unpaidFine, r.unpaidInt, r.held, r.sixMo, r.padUsed, r.padTotal, r.recUsed, r.recTotal
                                                )
                                            }
                                            val csv = JsonCodec.buildCsv(
                                                listOf(
                                                    "ወረዳ/ከተማ አስተዳደር", "ጥፋቶች", "ነጥቦች", "የተከፈለ ዋና", "የተሰበሰበ ወለድ",
                                                    "ጠቅላላ የተሰበሰበ", "ያልተከፈለ ዋና", "ያልተከፈለ ወለድ", "ያልተመለሰ ሰነድ",
                                                    "6+ ወር", "ቅጣት ፓድ ተቀጣ", "ቅጣት ፓድ ጠቅላላ", "ክፍያ ደረሰኝ ተከፈለ", "ክፍያ ደረሰኝ ጠቅላላ"
                                                ),
                                                rows
                                            )
                                            launchCsvSave("bench_sheko_zone_report_${EthDateUtils.todayIso()}.csv", csv)
                                        },
                                        onPrintReport = { printZoneReport() },
                                        onAnalyzeWithAi = { viewModel.analyzeReportWithAi() }
                                    )

                                    AppTab.AI -> AiAssistantScreen(
                                        scopeWoreda = scopeWoreda,
                                        aiState = aiUiState,
                                        messages = aiMessages,
                                        includeLiveData = aiIncludeLiveData,
                                        canRetry = lastFailedPrompt != null,
                                        onIncludeLiveDataChange = { viewModel.setAiIncludeLiveData(it) },
                                        onSendPrompt = { viewModel.askAi(it) },
                                        onRetry = { viewModel.retryLastAiPrompt() },
                                        onClearChat = { viewModel.clearAiChat() },
                                        onCopied = { viewModel.emitToast(it) },
                                        onShare = { text -> sharePlainText("የቤንች ሸኮ ትራፊክ — Gemini AI ምላሽ", text) }
                                    )

                                    AppTab.SETTINGS -> SettingsScreen(
                                        settings = uiState.settings,
                                        themeMode = themeMode,
                                        trashEntries = uiState.trashEntries,
                                        snapshots = uiState.snapshots,
                                        onThemeModeChange = { viewModel.setThemeMode(it) },
                                        onSaveInterest = { g, r, c -> viewModel.saveInterestSettings(g, r, c) },
                                        onBackupJson = { exportFullBackup() },
                                        onRestoreJson = { openRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
                                        onLoadDemo = { viewModel.loadDemoDataWithConfirm() },
                                        onClearLive = { viewModel.clearAllForLiveUseWithAuth() },
                                        onRestoreTrash = { viewModel.restoreTrash(it) },
                                        onEmptyTrash = { viewModel.emptyTrashWithAuth() },
                                        onRestoreSnapshot = { viewModel.restoreSnapshotWithAuth(it) },
                                        onOpenAuditLog = { showAuditLog = true },
                                        onChangePassword = { viewModel.requestChangePassword() },
                                        onLockApp = { viewModel.lockApp() }
                                    )
                                }

                                // Extra scroll space so FAB doesn't cover bottom buttons
                                Spacer(modifier = Modifier.height(72.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (showAddViolation || editingViolation != null) {
        val currentEdit = editingViolation
        AddViolationDialog(
            initialWoreda = scopeWoreda,
            settings = uiState.settings,
            editingViolation = currentEdit,
            calcInterest = { fine, vDate, payDate ->
                viewModel.repo.calcInterestAsOf(fine, vDate, payDate, uiState.settings)
            },
            onSave = { entity ->
                if (currentEdit != null) {
                    viewModel.updateViolation(entity)
                    editingViolation = null
                } else {
                    viewModel.addViolation(entity)
                    showAddViolation = false
                }
            },
            onError = { viewModel.emitToast(it, true) },
            onDismiss = {
                showAddViolation = false
                editingViolation = null
            }
        )
    }

    payingViolation?.let { v ->
        RecordPaymentDialog(
            violation = v,
            settings = uiState.settings,
            calcInterest = { fine, vDate, payDate ->
                viewModel.repo.calcInterestAsOf(fine, vDate, payDate, uiState.settings)
            },
            onConfirm = { recNo, payDate ->
                viewModel.confirmPayment(v.id, recNo, payDate)
                payingViolation = null
            },
            onError = { viewModel.emitToast(it, true) },
            onDismiss = { payingViolation = null }
        )
    }

    if (showAddPad) {
        AddBookDialog(
            isReceiptBook = false,
            initialWoreda = scopeWoreda,
            onSave = { woreda, dateIso, person, code, fromN, toN, prefix, padLen ->
                viewModel.addTicketPad(
                    TicketPadEntity(
                        id = "p_${System.currentTimeMillis()}",
                        code = code,
                        controller = person,
                        woreda = woreda,
                        date = dateIso,
                        fromNum = fromN,
                        toNum = toN,
                        prefix = prefix,
                        padLen = padLen,
                        statusesJson = "{}"
                    )
                )
                showAddPad = false
            },
            onError = { viewModel.emitToast(it, true) },
            onDismiss = { showAddPad = false }
        )
    }

    if (showAddReceiptBook) {
        AddBookDialog(
            isReceiptBook = true,
            initialWoreda = scopeWoreda,
            onSave = { woreda, dateIso, person, code, fromN, toN, prefix, padLen ->
                viewModel.addReceiptBook(
                    ReceiptBookEntity(
                        id = "rb_${System.currentTimeMillis()}",
                        code = code,
                        cashier = person,
                        woreda = woreda,
                        date = dateIso,
                        fromNum = fromN,
                        toNum = toN,
                        prefix = prefix,
                        padLen = padLen,
                        statusesJson = "{}"
                    )
                )
                showAddReceiptBook = false
            },
            onError = { viewModel.emitToast(it, true) },
            onDismiss = { showAddReceiptBook = false }
        )
    }

    if (showDispatch) {
        DispatchDialog(
            initialWoreda = scopeWoreda,
            rows = viewModel.buildSummaryRows(uiState),
            onDownloadDispatch = { woreda, period, preparedBy, approvedBy, note ->
                scope.launch {
                    val (fname, json) = viewModel.prepareAndLogDispatch(woreda, period, preparedBy, approvedBy, note)
                    showDispatch = false
                    launchJsonSave(fname, json, "የወረዳ መላኪያ ፋይል ወርዷል፦ $fname")
                }
            },
            onPrintCover = { woreda ->
                viewModel.setScopeWoreda(woreda)
                showDispatch = false
                viewModel.setActiveTab(AppTab.SUMMARY)
                printZoneReport()
            },
            onError = { viewModel.emitToast(it, true) },
            onDismiss = { showDispatch = false }
        )
    }

    if (showAuditLog) {
        AuditLogDialog(
            logs = uiState.auditLogs,
            onExportCsv = {
                val csv = JsonCodec.buildAuditCsv(uiState.auditLogs)
                launchCsvSave("bench_sheko_audit_log_${EthDateUtils.todayIso()}.csv", csv)
            },
            onDismiss = { showAuditLog = false }
        )
    }

    if (showChangePwDialog) {
        ChangePasswordDialog(
            onSave = { p1, p2 -> viewModel.setNewPassword(p1, p2) },
            onDismiss = { viewModel.dismissChangePassword() }
        )
    }

    pendingAdmin?.let { action ->
        AdminAuthDialog(
            action = action,
            error = adminAuthError,
            onSubmit = { viewModel.submitAdminAuth(it) },
            onCancel = { viewModel.cancelAdminAuth() }
        )
    }

    pendingConfirm?.let { confirm ->
        ConfirmActionDialog(
            confirm = confirm,
            onConfirm = { viewModel.acceptConfirm() },
            onCancel = { viewModel.cancelConfirm() }
        )
    }
}

@Composable
private fun RailIconWithBadge(icon: ImageVector, count: Int, isDanger: Boolean) {
    if (count > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = if (isDanger) Rose700 else Teal700,
                    contentColor = Color.White
                ) { Text(count.toString()) }
            }
        ) {
            Icon(icon, contentDescription = null)
        }
    } else {
        Icon(icon, contentDescription = null)
    }
}

private suspend fun writeTextToUri(context: android.content.Context, uri: Uri, text: String): Boolean =
    withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

private suspend fun readTextFromUri(context: android.content.Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        } catch (_: Exception) {
            null
        }
    }
