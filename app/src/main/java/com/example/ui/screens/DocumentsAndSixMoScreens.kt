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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.ViolationEntity
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NoteBox
import com.example.ui.components.StatusBadge
import com.example.ui.theme.Rose700
import com.example.util.EthDateUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfiscatedItemsScreen(
    violations: List<ViolationEntity>,
    statusFilter: String,
    onStatusFilterChange: (String) -> Unit,
    onToggleReturn: (String) -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    val items = remember(violations, statusFilter) {
        violations.filter { v ->
            if (v.heldType.isBlank()) return@filter false
            if (statusFilter == "HELD" && v.returned) return@filter false
            if (statusFilter == "RETURNED" && !v.returned) return@filter false
            true
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("የተያዘ መረጃ / ሰነድ እና ንብረት ክትትል", style = MaterialTheme.typography.titleMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = statusFilter == "ALL",
                        onClick = { onStatusFilterChange("ALL") },
                        label = { Text("ሁሉም ሁኔታ") }
                    )
                    FilterChip(
                        selected = statusFilter == "HELD",
                        onClick = { onStatusFilterChange("HELD") },
                        label = { Text("ተይዟል") }
                    )
                    FilterChip(
                        selected = statusFilter == "RETURNED",
                        onClick = { onStatusFilterChange("RETURNED") },
                        label = { Text("ተመልሷል") }
                    )
                    OutlinedButton(onClick = onExportCsv) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CSV")
                    }
                }
            }
        }

        if (items.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Filled.FolderOpen,
                message = "ምንም የተያዘ ሰነድ ወይም ንብረት የለም።"
            )
        } else {
            items.forEach { v ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                text = if (v.returned) "ተመልሷል" else "ተይዟል",
                                tone = if (v.returned) BadgeTone.OK else BadgeTone.WARN
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusBadge("የተያዘው: ${v.heldType}", BadgeTone.WARN)
                            if (v.archiveNo.isNotBlank()) StatusBadge("ማህደር: ${v.archiveNo}", BadgeTone.NEUTRAL)
                            if (v.ticketNo.isNotBlank()) StatusBadge("ፓድ #${v.ticketNo}", BadgeTone.ACCENT)
                            if (v.paymentReceiptNo.isNotBlank()) StatusBadge("ደረሰኝ #${v.paymentReceiptNo}", BadgeTone.BLUE)
                        }
                        val loc = listOf(v.plate, v.kebele, v.location).filter { it.isNotBlank() }.joinToString(" • ")
                        if (loc.isNotBlank()) {
                            Text(loc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { onToggleReturn(v.id) }) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (v.returned) "ወደ ተይዟል መልስ" else "ተመልሷል በል")
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SixMonthsOverdueScreen(
    violations: List<ViolationEntity>,
    getInterest: (ViolationEntity) -> Int,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sixMo = remember(violations) {
        violations.filter { EthDateUtils.daysBetween(it.date, null) >= 180 }
            .sortedByDescending { EthDateUtils.daysBetween(it.date, null) }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ስድስት ወር የሞላቸው መዝገቦች (180+ ቀናት)", style = MaterialTheme.typography.titleMedium)
                NoteBox(
                    text = "ከተመዘገበበት ቀን ጀምሮ 180 ቀን (6 ወር) ወይም ከዚያ በላይ ያለፋቸው ጥፋቶች እዚህ ይለያሉ። በደንብ 557/2016 አንቀጽ 95(6)፣ (10)–(11) መሠረት በ6 ወር ውስጥ ያልተከፈለ ቅጣት የ6 ወር መንጃ ፈቃድ እግድ ያስከትላል።",
                    accentColor = Rose700
                )
                Button(onClick = onExportCsv) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("የ6+ ወር CSV አውርድ")
                }
            }
        }

        if (sixMo.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Filled.Schedule,
                message = "180 ቀን የሞላው መዝገብ የለም።"
            )
        } else {
            sixMo.forEach { v ->
                val age = EthDateUtils.daysBetween(v.date, null)
                val interest = getInterest(v)
                val total = v.fine.toLong() + interest.toLong()
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            StatusBadge("$age ቀን", BadgeTone.DANGER)
                        }
                        Text(v.violation, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusBadge(if (v.paid) "ተከፍሏል" else "አልተከፈለም", if (v.paid) BadgeTone.OK else BadgeTone.DANGER)
                            if (v.heldType.isNotBlank()) {
                                StatusBadge(
                                    "${v.heldType} (${if (v.returned) "ተመልሷል" else "ተይዟል"})",
                                    if (v.returned) BadgeTone.OK else BadgeTone.WARN
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("ዋና: ${EthDateUtils.fmtMoney(v.fine)}", style = MaterialTheme.typography.bodySmall)
                            Text("ወለድ: ${EthDateUtils.fmtMoney(interest)}", style = MaterialTheme.typography.bodySmall, color = if (!v.paid && interest > 0) Rose700 else MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("ጠቅላላ: ${EthDateUtils.fmtMoney(total)} ብር", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
