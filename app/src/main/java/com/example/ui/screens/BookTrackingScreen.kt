package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.JsonCodec
import com.example.data.TrafficConstants
import com.example.ui.components.AppDropdownField
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EthDatePickerField
import com.example.ui.components.NoteBox
import com.example.ui.components.StatusBadge
import com.example.ui.theme.Blue100
import com.example.ui.theme.Blue300
import com.example.ui.theme.Blue700
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose300
import com.example.ui.theme.Rose700
import com.example.ui.theme.Teal700
import com.example.util.EthDateUtils
import kotlin.math.ceil

data class BookItemModel(
    val id: String,
    val code: String,
    val personName: String,
    val woreda: String,
    val date: String,
    val fromNum: Int,
    val toNum: Int,
    val prefix: String,
    val padLen: Int,
    val statusesJson: String
)

private const val PAGE_SIZE = 50

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookTrackingScreen(
    books: List<BookItemModel>,
    isReceiptBook: Boolean,
    statusFilter: String,
    onStatusFilterChange: (String) -> Unit,
    onCycleSheet: (bookId: String, sheetNum: Int) -> Unit,
    onDeleteBook: (BookItemModel) -> Unit,
    onOpenAddDialog: () -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = if (isReceiptBook) Blue700 else Teal700
    val usedLabel = if (isReceiptBook) "ተከፈለበት" else "ተቀጣ"
    val usedBg = if (isReceiptBook) Blue100 else Emerald100
    val usedBorder = if (isReceiptBook) Blue300 else Emerald300
    val usedFg = if (isReceiptBook) Blue700 else Emerald700
    val usedTone = if (isReceiptBook) BadgeTone.BLUE else BadgeTone.OK

    val pageMap = remember { mutableStateMapOf<String, Int>() }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isReceiptBook) {
                        "የክፍያ ደረሰኝ ርክክብ (ለገንዘብ ያዥ — ከ / እስከ)"
                    } else {
                        "የቅጣት ማዘዣ ፓድ ርክክብ (ለተቆጣጣሪ — ከ / እስከ)"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onOpenAddDialog,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
                        modifier = Modifier.testTag(if (isReceiptBook) "add_receipt_book_btn" else "add_ticket_pad_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isReceiptBook) "አዲስ የደረሰኝ ፓድ" else "አዲስ የቅጣት ፓድ")
                    }
                    OutlinedButton(onClick = onExportCsv) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CSV")
                    }
                }
                NoteBox(
                    text = if (isReceiptBook) {
                        "ይህ የገንዘብ መቀበያ ደረሰኝ ርክክብ ለገንዘብ ያዥ / ሂሳብ ሰራተኛ የሚሰጥ ነው። አንድ ጥፋት «ተከፍሏል» የሚሆነው የክፍያ ደረሰኝ ቁጥር ሲገባ ብቻ ሲሆን፣ ቁጥሩም እዚህ በራስ-ሰር «ተከፈለበት» ተብሎ ይመዘገባል።"
                    } else {
                        "ይህ የቅጣት ማዘዣ ፓድ ለመስክ ተቆጣጣሪ የሚሰጥ ነው። ጥፋት ሲመዘገብ የፓድ ቁጥሩ እዚህ «ተቀጥቷል» ይባላል — ነገር ግን ክፍያ መፈጸሙን የሚያረጋግጠው የክፍያ ደረሰኝ ቁጥር ብቻ ነው።"
                    },
                    accentColor = accentColor
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = statusFilter == "ALL",
                        onClick = { onStatusFilterChange("ALL") },
                        label = { Text("ሁሉንም") }
                    )
                    FilterChip(
                        selected = statusFilter == "used",
                        onClick = { onStatusFilterChange("used") },
                        label = { Text(if (isReceiptBook) "ተከፍሎበታል" else "የተቀጣበት") }
                    )
                    FilterChip(
                        selected = statusFilter == "unused",
                        onClick = { onStatusFilterChange("unused") },
                        label = { Text(if (isReceiptBook) "ያልተጠቀመ" else "ያልተቀጣበት") }
                    )
                    FilterChip(
                        selected = statusFilter == "void",
                        onClick = { onStatusFilterChange("void") },
                        label = { Text("የተበላሸ") }
                    )
                }
            }
        }

        if (books.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Filled.Book,
                message = if (isReceiptBook) "ምንም የተመዘገበ የክፍያ ደረሰኝ ፓድ የለም።" else "ምንም የተመዘገበ የቅጣት ፓድ የለም።"
            )
        } else {
            books.forEach { book ->
                val counts = remember(book) {
                    JsonCodec.computeBookCounts(book.fromNum, book.toNum, book.statusesJson)
                }
                val statuses = remember(book.statusesJson) {
                    JsonCodec.parseStatusesMap(book.statusesJson)
                }
                val totalPages = ((counts.total + PAGE_SIZE - 1) / PAGE_SIZE).coerceAtLeast(1)
                val curPage = (pageMap[book.id] ?: 0).coerceIn(0, totalPages - 1)
                val pageStart = if (statusFilter == "ALL") book.fromNum + (curPage * PAGE_SIZE) else book.fromNum
                val pageEnd = if (statusFilter == "ALL") minOf(book.toNum, pageStart + PAGE_SIZE - 1) else book.toNum

                val visibleSheets = remember(pageStart, pageEnd, statusFilter, statuses) {
                    val out = mutableListOf<Int>()
                    for (n in pageStart..pageEnd) {
                        val st = statuses[n.toString()] ?: "unused"
                        if (statusFilter != "ALL" && st != statusFilter) continue
                        out.add(n)
                        if (out.size >= 250) break
                    }
                    out
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .drawBehind {
                                drawRect(
                                    color = accentColor,
                                    topLeft = Offset.Zero,
                                    size = Size(4.dp.toPx(), size.height)
                                )
                            }
                            .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${book.code} — ${book.personName}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${book.woreda} • ${EthDateUtils.toEtDateStr(book.date)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val fromDisp = EthDateUtils.formatSheetNo(book.prefix, book.padLen, book.fromNum)
                                val toDisp = EthDateUtils.formatSheetNo(book.prefix, book.padLen, book.toNum)
                                Text(
                                    text = "ከ $fromDisp እስከ $toDisp (${EthDateUtils.fmtMoney(counts.total)} ቅጠል • ~${ceil(counts.total / 50.0).toInt()} ጥራዝ)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteBook(book) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "ሰርዝ", tint = Rose700)
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusBadge("$usedLabel፡ ${EthDateUtils.fmtMoney(counts.used)}", usedTone)
                            StatusBadge("ያልተጠቀመ፡ ${EthDateUtils.fmtMoney(counts.unused)}", BadgeTone.NEUTRAL)
                            StatusBadge("ተበላሸ፡ ${EthDateUtils.fmtMoney(counts.voided)}", BadgeTone.DANGER)
                            StatusBadge(
                                text = if (counts.balanced) "ተመጣጥኗል ✓" else "ልዩነት አለ",
                                tone = if (counts.balanced) BadgeTone.ACCENT else BadgeTone.DANGER
                            )
                        }

                        if (visibleSheets.isEmpty()) {
                            Text(
                                "በዚህ ማጣሪያ ምንም ቅጠል የለም።",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            Text(
                                text = "ሁኔታ ለመቀየር ቅጠሉን ይንኩ (ያልተጠቀመ → $usedLabel → ተበላሸ)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                visibleSheets.forEach { n ->
                                    val st = statuses[n.toString()] ?: "unused"
                                    val disp = EthDateUtils.formatSheetNo(book.prefix, book.padLen, n)
                                    val (bg, border, fg, label) = when (st) {
                                        "used" -> Quad(usedBg, usedBorder, usedFg, usedLabel)
                                        "void" -> Quad(Rose100, Rose300, Rose700, "ተበላሸ")
                                        else -> Quad(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            MaterialTheme.colorScheme.outline,
                                            MaterialTheme.colorScheme.onSurfaceVariant,
                                            "ያልተጠቀመ"
                                        )
                                    }
                                    Surface(
                                        color = bg,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, border),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .width(74.dp)
                                            .clickable { onCycleSheet(book.id, n) }
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "#$disp",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = fg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = fg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (statusFilter == "ALL" && totalPages > 1) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { pageMap[book.id] = (curPage - 1).coerceAtLeast(0) },
                                    enabled = curPage > 0
                                ) { Text("← ቀዳሚ 50") }
                                Text(
                                    text = "ጥራዝ ${curPage + 1} ከ $totalPages",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = { pageMap[book.id] = (curPage + 1).coerceAtMost(totalPages - 1) },
                                    enabled = curPage < totalPages - 1
                                ) { Text("ቀጣይ 50 →") }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun AddBookDialog(
    isReceiptBook: Boolean,
    initialWoreda: String,
    onSave: (
        woreda: String,
        dateIso: String,
        personName: String,
        code: String,
        fromNum: Int,
        toNum: Int,
        prefix: String,
        padLen: Int
    ) -> Unit,
    onError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultWoreda = if (initialWoreda != TrafficConstants.SCOPE_ALL) initialWoreda else TrafficConstants.WOREDAS.first()
    var woreda by remember { mutableStateOf(defaultWoreda) }
    var dateIso by remember { mutableStateOf(EthDateUtils.todayIso()) }
    var personName by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var fromStr by remember { mutableStateOf("") }
    var toStr by remember { mutableStateOf("") }
    val woredaOptions = remember { TrafficConstants.WOREDAS.map { it to it } }
    val accent = if (isReceiptBook) Blue700 else Teal700

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(0.94f)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 6.dp)
                ) {
                    Text(
                        text = if (isReceiptBook) "አዲስ የክፍያ ደረሰኝ ርክክብ" else "አዲስ የቅጣት ማዘዣ ፓድ ርክክብ",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "ዝጋ")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    AppDropdownField(
                        label = "ወረዳ / ከተማ አስተዳደር *",
                        selectedLabel = woreda,
                        options = woredaOptions,
                        onSelect = { woreda = it }
                    )
                    EthDatePickerField(
                        label = "የርክክብ ቀን (ኢ.አ.አ.) *",
                        isoDate = dateIso,
                        onIsoDateChange = { dateIso = it }
                    )
                    OutlinedTextField(
                        value = personName,
                        onValueChange = { personName = it },
                        label = { Text(if (isReceiptBook) "የገንዘብ ያዥ / ተረካቢ ስም *" else "የተቆጣጣሪው ሙሉ ስም *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text(if (isReceiptBook) "የደረሰኝ ፓድ መለያ *" else "የቅጣት ፓድ መለያ *") },
                        placeholder = { Text(if (isReceiptBook) "ምሳሌ፡ REC-MA-01" else "ምሳሌ፡ PAD-MA-04") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = fromStr,
                            onValueChange = { fromStr = it },
                            label = { Text("ከ (መነሻ) *") },
                            placeholder = { Text("0001") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = toStr,
                            onValueChange = { toStr = it },
                            label = { Text("እስከ (መጨረሻ) *") },
                            placeholder = { Text("0050") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = "ማሳሰቢያ፡ ባለ 50 ቅጠል ጥራዝ (እስከ 5,000 ቅጠል / 100 ጥራዝ) በአንድ ጊዜ መመዝገብ ይችላሉ፤ 0001–0050 ያለ ችግር ይቀበላል።",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss) { Text("ሰርዝ") }
                    Button(
                        onClick = {
                            val pName = personName.trim()
                            val pCode = code.trim()
                            val pFrom = EthDateUtils.parseSerial(fromStr)
                            val pTo = EthDateUtils.parseSerial(toStr)
                            if (pName.isEmpty() || pCode.isEmpty() || pFrom == null || pTo == null) {
                                onError("እባክዎ ስም፣ የፓድ መለያ እና ከ–እስከ ቁጥሮችን ያስገቡ።")
                                return@Button
                            }
                            if (pTo.num < pFrom.num) {
                                onError("«እስከ» ቁጥሩ ከ«ከ» ቁጥሩ ማነስ የለበትም።")
                                return@Button
                            }
                            val count = pTo.num - pFrom.num + 1
                            if (count > 5000) {
                                onError("በአንድ ጊዜ እስከ 5,000 ቅጠል (100 ጥራዝ) ብቻ መመዝገብ ይቻላል።")
                                return@Button
                            }
                            onSave(woreda, dateIso, pName, pCode, pFrom.num, pTo.num, pFrom.prefix, pFrom.padLen)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)
                    ) {
                        Text(if (isReceiptBook) "ደረሰኝ ፓድ መዝግብ" else "ፓድ መዝግብ")
                    }
                }
            }
        }
    }
}
