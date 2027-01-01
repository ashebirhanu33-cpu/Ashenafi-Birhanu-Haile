package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.MergeResult
import com.example.data.TrafficConstants
import com.example.data.WoredaSummaryRow
import com.example.data.db.AppSettingsEntity
import com.example.data.db.DispatchLogEntity
import com.example.data.db.ViolationEntity
import com.example.ui.components.AppDropdownField
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NoteBox
import com.example.ui.components.StatusBadge
import com.example.ui.theme.Blue50
import com.example.ui.theme.Blue700
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Rose700
import com.example.ui.theme.Slate950
import com.example.ui.theme.Teal50
import com.example.ui.theme.Teal700
import com.example.util.EthDateUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZoneReportScreen(
    scopeWoreda: String,
    settings: AppSettingsEntity,
    violations: List<ViolationEntity>,
    rows: List<WoredaSummaryRow>,
    dispatchLogs: List<DispatchLogEntity>,
    lastMergeResult: MergeResult?,
    onOpenDispatch: () -> Unit,
    onMergeFiles: () -> Unit,
    onExportCsv: () -> Unit,
    onPrintReport: () -> Unit,
    onAnalyzeWithAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val submittedCount = rows.count { it.count > 0 || it.padTotal > 0 || it.recTotal > 0 }
    val missingNames = rows.filter { it.count == 0 && it.padTotal == 0 && it.recTotal == 0 }
        .map { it.woreda.split(" ").first() }
    val paidMissingRec = violations.count { it.paid && it.paymentReceiptNo.isBlank() }
    val missingTicket = violations.count { it.ticketNo.isBlank() }

    val totalCount = rows.sumOf { it.count }
    val totalPts = rows.sumOf { it.points }
    val totalPaidFine = rows.sumOf { it.paidFine }
    val totalPaidInt = rows.sumOf { it.paidInt }
    val totalPaid = rows.sumOf { it.paidTotal }
    val totalUnpaidFine = rows.sumOf { it.unpaidFine }
    val totalUnpaidInt = rows.sumOf { it.unpaidInt }
    val totalHeld = rows.sumOf { it.held }
    val totalSix = rows.sumOf { it.sixMo }
    val totalPadU = rows.sumOf { it.padUsed }
    val totalPadT = rows.sumOf { it.padTotal }
    val totalRecU = rows.sumOf { it.recUsed }
    val totalRecT = rows.sumOf { it.recTotal }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ደቡብ ምዕራብ ኢትዮጵያ ሕዝቦች ክልል • ቤንች ሸኮ ዞን ትራንስፖርት መምሪያ",
                    style = MaterialTheme.typography.labelSmall,
                    color = Teal700,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "የትራፊክ ደንብ መተላለፍ፣ የፓድ/ደረሰኝ ርክክብ እና የገቢ ማጠቃለያ ሪፖርት",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "የሪፖርት ቀን፡ ${EthDateUtils.todayEtLabel()} • ወሰን፡ ${if (scopeWoreda == TrafficConstants.SCOPE_ALL) "ሁሉም ወረዳዎችና ከተማ አስተዳደሮች" else scopeWoreda} • ወለድ፡ ከ${settings.graceDays} ቀን በኋላ ${settings.dailyRatePct}%/ቀን",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = Slate950, thickness = 1.5.dp)

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = onOpenDispatch, modifier = Modifier.testTag("open_dispatch_btn")) {
                        Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ወደ ዞን መላኪያ")
                    }
                    Button(
                        onClick = onMergeFiles,
                        colors = ButtonDefaults.buttonColors(containerColor = Blue700, contentColor = Color.White),
                        modifier = Modifier.testTag("merge_woredas_btn")
                    ) {
                        Icon(Icons.Filled.MergeType, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ከወረዳ JSON ሰብስብ")
                    }
                    OutlinedButton(onClick = onExportCsv) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CSV ሪፖርት")
                    }
                    OutlinedButton(onClick = onPrintReport) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("አትም (A4)")
                    }
                    Button(
                        onClick = onAnalyzeWithAi,
                        colors = ButtonDefaults.buttonColors(containerColor = Slate950, contentColor = Color.White),
                        modifier = Modifier.testTag("report_ai_analyze_btn")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF5EEAD4))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI ትንተና")
                    }
                }

                NoteBox(
                    text = buildString {
                        append("የወረዳ ሪፖርት መሰብሰቢያ፦ $submittedCount / ${rows.size} ወረዳዎችና ከተማ አስተዳደሮች መረጃ አላቸው")
                        if (missingNames.isNotEmpty()) append(" • ገና ያልላኩ (${missingNames.size})፡ ${missingNames.joinToString("፣ ")}")
                        else append(" • ሁሉም ወረዳዎች መረጃ አስገብተዋል ✓")
                    },
                    accentColor = Blue700
                )

                if (lastMergeResult != null) {
                    NoteBox(
                        text = buildString {
                            append("የውህደት ውጤት፦ ${lastMergeResult.filesOk} ፋይል ተነቧል")
                            if (lastMergeResult.filesBad > 0) append(" (${lastMergeResult.filesBad} አልተነበበም)")
                            append(" • አዲስ ጥፋቶች፡ ${lastMergeResult.addedViolations}")
                            if (lastMergeResult.skippedViolations > 0) append(" (ድግግሞሽ የታለፉ፡ ${lastMergeResult.skippedViolations})")
                            append(" • አዲስ ቅጣት ፓድ፡ ${lastMergeResult.addedPads} • አዲስ ክፍያ ደረሰኝ፡ ${lastMergeResult.addedReceipts}")
                        },
                        accentColor = Teal700
                    )
                }

                // Executive Revenue Bar Chart (Collected vs Unpaid for active woredas)
                WoredaRevenueChartCard(rows = rows)

                // Horizontally scrollable summary table
                val scroll = rememberScrollState()
                Column(modifier = Modifier.fillMaxWidth().horizontalScroll(scroll)) {
                    SummaryTableRow(
                        isHeader = true,
                        cells = listOf(
                            "ወረዳ / ከተማ አስተዳደር" to 190.dp,
                            "ጥፋት" to 58.dp,
                            "ነጥብ" to 58.dp,
                            "የተከፈለ ዋና" to 88.dp,
                            "ወለድ" to 72.dp,
                            "ጠቅላላ" to 88.dp,
                            "ያልተከፈለ ዋና" to 92.dp,
                            "ያልተከፈለ ወለድ" to 96.dp,
                            "ሰነድ" to 56.dp,
                            "6+ ወር" to 62.dp,
                            "ቅጣት ፓድ" to 78.dp,
                            "ክፍያ ደረሰኝ" to 84.dp
                        )
                    )
                    rows.forEach { r ->
                        SummaryTableRow(
                            isHeader = false,
                            cells = listOf(
                                r.woreda to 190.dp,
                                EthDateUtils.fmtMoney(r.count) to 58.dp,
                                EthDateUtils.fmtMoney(r.points) to 58.dp,
                                EthDateUtils.fmtMoney(r.paidFine) to 88.dp,
                                EthDateUtils.fmtMoney(r.paidInt) to 72.dp,
                                EthDateUtils.fmtMoney(r.paidTotal) to 88.dp,
                                EthDateUtils.fmtMoney(r.unpaidFine) to 92.dp,
                                EthDateUtils.fmtMoney(r.unpaidInt) to 96.dp,
                                EthDateUtils.fmtMoney(r.held) to 56.dp,
                                EthDateUtils.fmtMoney(r.sixMo) to 62.dp,
                                "${r.padUsed}/${r.padTotal}" to 78.dp,
                                "${r.recUsed}/${r.recTotal}" to 84.dp
                            ),
                            dangerIndex = if (r.unpaidInt > 0) 7 else -1
                        )
                    }
                    SummaryTableRow(
                        isHeader = false,
                        isTotal = true,
                        cells = listOf(
                            "የቤንች ሸኮ ዞን ድምር" to 190.dp,
                            EthDateUtils.fmtMoney(totalCount) to 58.dp,
                            EthDateUtils.fmtMoney(totalPts) to 58.dp,
                            EthDateUtils.fmtMoney(totalPaidFine) to 88.dp,
                            EthDateUtils.fmtMoney(totalPaidInt) to 72.dp,
                            EthDateUtils.fmtMoney(totalPaid) to 88.dp,
                            EthDateUtils.fmtMoney(totalUnpaidFine) to 92.dp,
                            EthDateUtils.fmtMoney(totalUnpaidInt) to 96.dp,
                            EthDateUtils.fmtMoney(totalHeld) to 56.dp,
                            EthDateUtils.fmtMoney(totalSix) to 62.dp,
                            "$totalPadU/$totalPadT" to 78.dp,
                            "$totalRecU/$totalRecT" to 84.dp
                        )
                    )
                }

                // Data quality check
                val qOk = paidMissingRec == 0 && missingTicket == 0
                NoteBox(
                    text = if (qOk) {
                        "የሪፖርት ጥራት ማረጋገጫ ✓ — ሁሉም «ተከፍሏል» የተባሉ መዝገቦች የክፍያ ደረሰኝ ቁጥር አላቸው፣ ሁሉም ጥፋቶች የቅጣት ፓድ ቁጥር ተያይዞላቸዋል። ሪፖርቱ ወደ ዞን ለመላክ ዝግጁ ነው።"
                    } else {
                        "የጥራት ማስጠንቀቂያ፦ የክፍያ ደረሰኝ ቁጥር የሌላቸው «ተከፍሏል» መዝገቦች፡ $paidMissingRec • የቅጣት ፓድ ቁጥር የሌላቸው ጥፋቶች፡ $missingTicket። እባክዎ ወደ ዞን ከመላክዎ በፊት ያስተካክሉ።"
                    },
                    accentColor = if (qOk) Emerald700 else Rose700
                )

                // Signature block
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    SignatureBlock("ያዘጋጀው የመረጃ ሰራተኛ", Modifier.weight(1f))
                    SignatureBlock("ያረጋገጠው የወረዳ ኃላፊ", Modifier.weight(1f))
                    SignatureBlock("የተረከበው የዞን መምሪያ", Modifier.weight(1f))
                }
            }
        }

        // Submission Log Panel
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("የተቀበልናቸው የወረዳ መላኪያዎች መዝገብ (Submission Log)", style = MaterialTheme.typography.titleMedium)
                if (dispatchLogs.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.Inbox,
                        message = "እስካሁን የተላከ ወይም የተቀበሉት የወረዳ መላኪያ የለም።"
                    )
                } else {
                    dispatchLogs.forEach { m ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatusBadge(m.period.ifBlank { "—" }, BadgeTone.BLUE)
                                    Text(m.fromWoreda, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                }
                                Text(
                                    text = buildString {
                                        append("ያዘጋጀው፡ ${m.preparedBy.ifBlank { "—" }}")
                                        if (m.approvedBy.isNotBlank()) append(" • ያረጋገጠው፡ ${m.approvedBy}")
                                        append(" • ቀን፡ ${m.sentAt}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (m.note.isNotBlank()) {
                                    Text("«${m.note}»", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(
                                    text = "ጥፋት፡ ${EthDateUtils.fmtMoney(m.count)} • የተሰበሰበ፡ ${EthDateUtils.fmtMoney(m.paidTotal)} ብር",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Teal700
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SummaryTableRow(
    cells: List<Pair<String, Dp>>,
    isHeader: Boolean,
    isTotal: Boolean = false,
    dangerIndex: Int = -1
) {
    val bg = when {
        isHeader -> MaterialTheme.colorScheme.surfaceVariant
        isTotal -> Teal50
        else -> MaterialTheme.colorScheme.surface
    }
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.background(bg).padding(vertical = 8.dp, horizontal = 6.dp)
        ) {
            cells.forEachIndexed { idx, (text, width) ->
                Text(
                    text = text,
                    style = if (isHeader || isTotal) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
                    fontWeight = if (isHeader || isTotal || idx == 0 || idx == 5) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        isTotal -> Color(0xFF0F172A)
                        idx == dangerIndex -> Rose700
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = if (idx == 0) TextAlign.Start else TextAlign.End,
                    modifier = Modifier.width(width).padding(horizontal = 4.dp)
                )
            }
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            thickness = if (isHeader) 1.5.dp else 0.75.dp
        )
    }
}

@Composable
private fun SignatureBlock(title: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Text("ስም፣ ፊርማ እና ቀን", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WoredaRevenueChartCard(rows: List<WoredaSummaryRow>) {
    val activeRows = remember(rows) {
        rows.filter { it.paidTotal > 0L || it.unpaidFine > 0L || it.unpaidInt > 0L }
            .sortedByDescending { it.paidTotal + it.unpaidFine + it.unpaidInt }
    }
    if (activeRows.isEmpty()) return

    val maxVal = remember(activeRows) {
        activeRows.maxOf { maxOf(it.paidTotal, it.unpaidFine + it.unpaidInt) }.coerceAtLeast(1L)
    }
    val collectedColor = Emerald700
    val unpaidColor = Rose700
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("የገቢ ንጽጽር በወረዳ (ብር)", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(color = collectedColor, label = "የተሰበሰበ")
                    LegendDot(color = unpaidColor, label = "ያልተከፈለ")
                }
            }
            Text(
                text = "ከፍተኛ እሴት፡ ${EthDateUtils.fmtMoney(maxVal)} ብር • ንቁ ወረዳዎች፡ ${activeRows.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 4.dp)
            ) {
                activeRows.forEach { r ->
                    val paid = r.paidTotal
                    val unpaid = r.unpaidFine + r.unpaidInt
                    val shortName = r.woreda.split(" ").first()
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.width(64.dp)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                        ) {
                            val h = size.height
                            val w = size.width
                            // Horizontal grid lines
                            drawLine(gridColor.copy(alpha = 0.5f), Offset(0f, 0f), Offset(w, 0f), 1f)
                            drawLine(gridColor.copy(alpha = 0.5f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1f)
                            drawLine(gridColor, Offset(0f, h), Offset(w, h), 2f)

                            val barW = (w * 0.34f).coerceAtLeast(10f)
                            val gap = w * 0.08f
                            val startX = (w - (barW * 2f + gap)) / 2f
                            val radius = CornerRadius(6f, 6f)

                            val paidH = ((paid.toFloat() / maxVal.toFloat()) * (h - 6f)).coerceAtLeast(if (paid > 0L) 6f else 0f)
                            if (paidH > 0f) {
                                drawRoundRect(
                                    color = collectedColor,
                                    topLeft = Offset(startX, h - paidH),
                                    size = Size(barW, paidH),
                                    cornerRadius = radius
                                )
                            }

                            val unpaidH = ((unpaid.toFloat() / maxVal.toFloat()) * (h - 6f)).coerceAtLeast(if (unpaid > 0L) 6f else 0f)
                            if (unpaidH > 0f) {
                                drawRoundRect(
                                    color = unpaidColor,
                                    topLeft = Offset(startX + barW + gap, h - unpaidH),
                                    size = Size(barW, unpaidH),
                                    cornerRadius = radius
                                )
                            }
                        }
                        Text(
                            text = shortName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${EthDateUtils.fmtMoney(paid)} / ${EthDateUtils.fmtMoney(unpaid)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(10.dp).background(color, RoundedCornerShape(3.dp)))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun DispatchDialog(
    initialWoreda: String,
    rows: List<WoredaSummaryRow>,
    onDownloadDispatch: (woreda: String, period: String, preparedBy: String, approvedBy: String, note: String) -> Unit,
    onPrintCover: (woreda: String) -> Unit,
    onError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultWoreda = if (initialWoreda != TrafficConstants.SCOPE_ALL) initialWoreda else TrafficConstants.WOREDAS.first()
    var woreda by remember { mutableStateOf(defaultWoreda) }
    var period by remember { mutableStateOf(EthDateUtils.currentEtYearMonth()) }
    var preparedBy by remember { mutableStateOf("") }
    var approvedBy by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val woredaOptions = remember { TrafficConstants.WOREDAS.map { it to it } }
    val stats = remember(woreda, rows) { rows.find { it.woreda == woreda } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(0.95f).heightIn(max = 720.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 6.dp)
                ) {
                    Text("ከወረዳ ወደ ቤንች ሸኮ ዞን ሪፖርት መላኪያ", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "ዝጋ") }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(16.dp)
                ) {
                    AppDropdownField("ላኪ ወረዳ / ከተማ አስተዳደር *", woreda, woredaOptions, { woreda = it })
                    OutlinedTextField(
                        value = period,
                        onValueChange = { period = it },
                        label = { Text("የሪፖርት ወር / ጊዜ *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = preparedBy,
                        onValueChange = { preparedBy = it },
                        label = { Text("ያዘጋጀው ባለሙያ ስም *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = approvedBy,
                        onValueChange = { approvedBy = it },
                        label = { Text("ያረጋገጠው የወረዳ ኃላፊ ስም") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("ተጨማሪ ማስታወሻ (ለዞን)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (stats != null) {
                        Column(
                            modifier = Modifier.fillMaxWidth().background(Blue50, RoundedCornerShape(10.dp)).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("$woreda — ለዞን የሚላክ ማጠቃለያ", style = MaterialTheme.typography.titleSmall, color = Color(0xFF0F172A))
                            Text("ጥፋቶች፡ ${EthDateUtils.fmtMoney(stats.count)} (6+ ወር፡ ${stats.sixMo})", style = MaterialTheme.typography.bodySmall, color = Color(0xFF334155))
                            Text("የተሰበሰበ፡ ${EthDateUtils.fmtMoney(stats.paidTotal)} ብር (ዋና፡ ${EthDateUtils.fmtMoney(stats.paidFine)} • ወለድ፡ ${EthDateUtils.fmtMoney(stats.paidInt)})", style = MaterialTheme.typography.bodySmall, color = Color(0xFF334155))
                            Text("ያልተከፈለ፡ ${EthDateUtils.fmtMoney(stats.unpaidFine + stats.unpaidInt)} ብር • ያልተመለሱ ሰነዶች፡ ${stats.held}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF334155))
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    OutlinedButton(onClick = { onPrintCover(woreda) }) { Text("አትም") }
                    Button(
                        onClick = {
                            if (preparedBy.trim().isEmpty()) {
                                onError("እባክዎ ያዘጋጀውን ባለሙያ ስም ያስገቡ።")
                                return@Button
                            }
                            onDownloadDispatch(woreda, period.trim(), preparedBy.trim(), approvedBy.trim(), note.trim())
                        }
                    ) {
                        Text("JSON መላኪያ አውርድ")
                    }
                }
            }
        }
    }
}
