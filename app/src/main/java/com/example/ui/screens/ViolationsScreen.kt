package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TrafficConstants
import com.example.data.db.AppSettingsEntity
import com.example.data.db.ViolationEntity
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.Amber700
import com.example.ui.theme.Blue700
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose700
import com.example.ui.theme.Teal100
import com.example.ui.theme.Teal50
import com.example.ui.theme.Teal800
import com.example.util.EthDateUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ViolationsScreen(
    violations: List<ViolationEntity>,
    settings: AppSettingsEntity,
    trainingCredits: Map<String, Int>,
    searchQuery: String,
    payFilter: String,
    getInterest: (ViolationEntity) -> Int,
    onSearchChange: (String) -> Unit,
    onPayFilterChange: (String) -> Unit,
    onOpenPay: (ViolationEntity) -> Unit,
    onEdit: (ViolationEntity) -> Unit,
    onPrintTicket: (ViolationEntity) -> Unit,
    onShare: (ViolationEntity) -> Unit,
    onUnpay: (ViolationEntity) -> Unit,
    onDelete: (ViolationEntity) -> Unit,
    onRemedialTraining: (String) -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    val quickDriverNames = remember(violations) {
        violations.map { it.driver }.distinct().take(6)
    }

    val filtered = remember(violations, searchQuery, payFilter) {
        val q = searchQuery.trim().lowercase()
        violations.filter { v ->
            if (payFilter == "PAID" && !v.paid) return@filter false
            if (payFilter == "UNPAID" && v.paid) return@filter false
            if (q.isEmpty()) return@filter true
            val hay = listOf(
                v.driver, v.license, v.plate, v.woreda, v.kebele,
                v.location, v.violation, v.ticketNo, v.paymentReceiptNo, v.archiveNo
            ).joinToString(" ").lowercase()
            hay.contains(q)
        }.sortedByDescending { it.date }
    }

    val uniqueDrivers = remember(filtered) { filtered.map { it.driver }.distinct() }
    val showDriverBanner = searchQuery.isNotBlank() && uniqueDrivers.size == 1 && filtered.isNotEmpty()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Search & Filter Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("በስም፣ መንጃ ፈቃድ፣ ታርጋ፣ ቀበሌ፣ ፓድ ወይም ደረሰኝ ቁ. ይፈልጉ...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "ፍለጋ አጽዳ")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("search_violations_input")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = payFilter == "ALL",
                        onClick = { onPayFilterChange("ALL") },
                        label = { Text("ሁሉም") }
                    )
                    FilterChip(
                        selected = payFilter == "UNPAID",
                        onClick = { onPayFilterChange("UNPAID") },
                        label = { Text("ያልተከፈለ ብቻ") }
                    )
                    FilterChip(
                        selected = payFilter == "PAID",
                        onClick = { onPayFilterChange("PAID") },
                        label = { Text("የተከፈለ ብቻ") }
                    )
                    OutlinedButton(onClick = onExportCsv) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CSV አውርድ")
                    }
                }

                if (quickDriverNames.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        quickDriverNames.forEach { name ->
                            SuggestionChip(
                                onClick = { onSearchChange(name) },
                                label = { Text(name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        if (searchQuery.isNotBlank()) {
                            SuggestionChip(
                                onClick = { onSearchChange("") },
                                label = { Text("× ፍለጋ አጽዳ", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        // Single Driver Summary Banner
        if (showDriverBanner) {
            val drvName = uniqueDrivers.first()
            val drvLic = filtered.first().license
            val drvKey = drvLic.ifBlank { drvName }.lowercase()
            val activePtsRaw = filtered.filter { EthDateUtils.daysBetween(it.date, null) <= 365 }.sumOf { it.points }
            val expiredPts = filtered.filter { EthDateUtils.daysBetween(it.date, null) > 365 }.sumOf { it.points }
            val credit = trainingCredits[drvKey] ?: 0
            val activePts = (activePtsRaw - credit).coerceAtLeast(0)
            val unpaidPrincipal = filtered.filter { !it.paid }.sumOf { it.fine.toLong() }
            val unpaidInterest = filtered.filter { !it.paid }.sumOf { getInterest(it).toLong() }
            val heldCount = filtered.count { it.heldType.isNotBlank() && !it.returned }
            val sixMoUnpaid = filtered.count { !it.paid && EthDateUtils.daysBetween(it.date, null) >= 180 }

            val (suspText, suspTone) = when {
                activePts >= 21 -> "18 ወር እግድ (21+ ነጥብ)" to BadgeTone.DANGER
                activePts >= 17 -> "1 ዓመት እግድ (17–20 ነጥብ)" to BadgeTone.DANGER
                activePts >= 14 -> "6 ወር እግድ (14–16 ነጥብ)" to BadgeTone.DANGER
                else -> "ከእግድ ገደብ በታች" to BadgeTone.OK
            }

            Surface(
                color = Teal50,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Teal100),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(drvName, style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                        StatusBadge(suspText, suspTone)
                        if (sixMoUnpaid > 0) {
                            StatusBadge("6+ ወር ያልተከፈለ → 6 ወር እግድ (አንቀጽ 95)", BadgeTone.DANGER)
                        }
                    }
                    Text(
                        text = buildString {
                            append("መንጃ ፈቃድ፡ ${drvLic.ifBlank { "—" }} • ታርጋ፡ ${filtered.first().plate.ifBlank { "—" }} • ጥፋቶች፡ ${filtered.size}")
                            if (expiredPts > 0) append(" • ከ1 ዓመት በላይ ያለፈ (አንቀጽ 95(9))፡ $expiredPts ነጥብ")
                            if (credit > 0) append(" • የማስተካከያ ስልጠና ተቀናሽ፡ −$credit ነጥብ")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Teal800
                    )
                    // Color-coded suspension points progress gauge
                    val gaugeProgress = (activePts / 21f).coerceIn(0f, 1f)
                    val gaugeColor = when {
                        activePts >= 14 -> Rose700
                        activePts >= 9 -> Amber700
                        else -> Emerald700
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("የእግድ ስጋት መለኪያ", style = MaterialTheme.typography.labelSmall, color = Teal800, fontWeight = FontWeight.Bold)
                            Text("$activePts / 21+ ነጥብ", style = MaterialTheme.typography.labelSmall, color = gaugeColor, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(
                            progress = { gaugeProgress },
                            color = gaugeColor,
                            trackColor = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                        )
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("0", style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
                            Text("14 (6ወር)", style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
                            Text("17 (1ዓመት)", style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
                            Text("21+ (18ወር)", style = MaterialTheme.typography.labelSmall, color = Rose700, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("የ12 ወር ንቁ ነጥብ፡ $activePts", style = MaterialTheme.typography.labelLarge, color = Rose700)
                        Text("ያልተከፈለ ዋና፡ ${EthDateUtils.fmtMoney(unpaidPrincipal)} ብር", style = MaterialTheme.typography.labelLarge, color = Color(0xFF0F172A))
                        Text("ወለድ፡ ${EthDateUtils.fmtMoney(unpaidInterest)} ብር", style = MaterialTheme.typography.labelLarge, color = Color(0xFF0F172A))
                        Text("ያልተመለሰ ሰነድ፡ $heldCount", style = MaterialTheme.typography.labelLarge, color = Color(0xFF0F172A))
                    }
                    Button(
                        onClick = { onRemedialTraining(drvKey) },
                        colors = ButtonDefaults.buttonColors(containerColor = Blue700, contentColor = Color.White)
                    ) {
                        Text("ስልጠና (−4 ነጥብ · አንቀጽ 96)")
                    }
                }
            }
        }

        // Violation List
        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Filled.SearchOff,
                message = "ምንም ተዛማጅ መዝገብ አልተገኘም።"
            )
        } else {
            filtered.forEach { v ->
                val interest = getInterest(v)
                val total = v.fine.toLong() + interest.toLong()
                val isSixMo = EthDateUtils.daysBetween(v.date, null) >= 180
                val appealText = TrafficConstants.appealBadgeText(v.appealStatus)

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth().testTag("violation_card_${v.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Top Row: Driver + Status Badge
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(v.driver, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${EthDateUtils.toEtDateStr(v.date)} • ${v.woreda}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(
                                text = if (v.paid) "ተከፍሏል" else "አልተከፈለም",
                                tone = if (v.paid) BadgeTone.OK else BadgeTone.DANGER
                            )
                        }

                        // Metadata chips
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (v.ticketNo.isNotBlank()) {
                                StatusBadge("ፓድ #${v.ticketNo}", BadgeTone.ACCENT)
                            }
                            if (v.paymentReceiptNo.isNotBlank()) {
                                StatusBadge("ደረሰኝ #${v.paymentReceiptNo}", BadgeTone.BLUE)
                            }
                            if (isSixMo) {
                                StatusBadge("6+ ወር", BadgeTone.DANGER)
                            }
                            if (v.heldType.isNotBlank()) {
                                StatusBadge(
                                    text = "ሰነድ: ${v.heldType} (${if (v.returned) "ተመልሷል" else "ተይዟል"})",
                                    tone = if (v.returned) BadgeTone.OK else BadgeTone.WARN
                                )
                            }
                            if (appealText != null) {
                                StatusBadge(
                                    text = appealText,
                                    tone = if (v.appealStatus == "RESOLVED") BadgeTone.OK else BadgeTone.WARN
                                )
                            }
                        }

                        // Violation details & license/plate
                        Text(v.violation, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = buildString {
                                append("መንጃ ፈቃድ: ${v.license.ifBlank { "—" }}")
                                if (v.plate.isNotBlank()) append(" • ታርጋ: ${v.plate}")
                                if (v.kebele.isNotBlank() || v.location.isNotBlank()) {
                                    append(" • ")
                                    append(listOf(v.kebele, v.location).filter { it.isNotBlank() }.joinToString(" • "))
                                }
                                if (v.paymentDate.isNotBlank()) {
                                    append(" • የክፍያ ቀን: ${EthDateUtils.toEtDateStr(v.paymentDate)}")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Amounts Grid
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AmountColumn("ነጥብ", "${v.points}")
                            AmountColumn("ዋና ቅጣት", "${EthDateUtils.fmtMoney(v.fine)}")
                            AmountColumn(
                                label = "ወለድ",
                                value = EthDateUtils.fmtMoney(interest),
                                valueColor = if (interest > 0 && !v.paid) Rose700 else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            AmountColumn("ጠቅላላ (ብር)", EthDateUtils.fmtMoney(total), bold = true)
                        }

                        // Action Buttons (utility icons on left, primary actions on right)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onEdit(v) },
                                    modifier = Modifier.testTag("edit_violation_${v.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "መረጃ አርም",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onPrintTicket(v) },
                                    modifier = Modifier.testTag("print_violation_${v.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.Print,
                                        contentDescription = "ደረሰኝ ወይም ማስታወቂያ አትም",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onShare(v) },
                                    modifier = Modifier.testTag("share_violation_${v.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.Share,
                                        contentDescription = "መረጃውን አጋራ",
                                        tint = Blue700,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (v.paid) {
                                    OutlinedButton(
                                        onClick = { onUnpay(v) },
                                        modifier = Modifier.testTag("unpay_button_${v.id}")
                                    ) {
                                        Icon(Icons.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("ክፍያ ሰርዝ")
                                    }
                                } else {
                                    Button(
                                        onClick = { onOpenPay(v) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Blue700, contentColor = Color.White),
                                        modifier = Modifier.testTag("pay_button_${v.id}")
                                    ) {
                                        Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("ክፈል")
                                    }
                                }
                                IconButton(
                                    onClick = { onDelete(v) },
                                    modifier = Modifier.testTag("delete_violation_${v.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "ጥፋቱን ሰርዝ",
                                        tint = Rose700,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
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
private fun AmountColumn(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Column(horizontalAlignment = Alignment.End) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}
