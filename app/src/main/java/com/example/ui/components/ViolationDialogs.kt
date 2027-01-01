package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.TrafficConstants
import com.example.data.db.AppSettingsEntity
import com.example.data.db.ViolationEntity
import com.example.ui.theme.Blue100
import com.example.ui.theme.Blue50
import com.example.ui.theme.Blue700
import com.example.util.EthDateUtils

@Composable
fun AddViolationDialog(
    initialWoreda: String,
    settings: AppSettingsEntity,
    calcInterest: (fine: Int, vDate: String, payDate: String) -> Int,
    editingViolation: ViolationEntity? = null,
    onSave: (ViolationEntity) -> Unit,
    onError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isEdit = editingViolation != null
    val defaultWoreda = editingViolation?.woreda
        ?: if (initialWoreda != TrafficConstants.SCOPE_ALL) initialWoreda else TrafficConstants.WOREDAS.first()
    var woreda by remember(editingViolation) { mutableStateOf(defaultWoreda) }
    var dateIso by remember(editingViolation) { mutableStateOf(editingViolation?.date ?: EthDateUtils.todayIso()) }
    var kebele by remember(editingViolation) { mutableStateOf(editingViolation?.kebele ?: "") }
    var location by remember(editingViolation) { mutableStateOf(editingViolation?.location ?: "") }
    var driver by remember(editingViolation) { mutableStateOf(editingViolation?.driver ?: "") }
    var license by remember(editingViolation) { mutableStateOf(editingViolation?.license ?: "") }
    var plate by remember(editingViolation) { mutableStateOf(editingViolation?.plate ?: "") }
    var ticketNo by remember(editingViolation) { mutableStateOf(editingViolation?.ticketNo ?: "") }
    var presetLabel by remember(editingViolation) { mutableStateOf("— ከዝርዝር ይምረጡ ወይም ከታች ይጻፉ —") }
    var violationText by remember(editingViolation) { mutableStateOf(editingViolation?.violation ?: "") }
    var pointsStr by remember(editingViolation) { mutableStateOf((editingViolation?.points ?: 3).toString()) }
    var fineStr by remember(editingViolation) { mutableStateOf((editingViolation?.fine ?: 1000).toString()) }
    var paidStatus by remember(editingViolation) { mutableStateOf(if (editingViolation?.paid == true) "PAID" else "UNPAID") }
    var paymentReceiptNo by remember(editingViolation) { mutableStateOf(editingViolation?.paymentReceiptNo ?: "") }
    var heldType by remember(editingViolation) { mutableStateOf(editingViolation?.heldType ?: "") }
    var archiveNo by remember(editingViolation) { mutableStateOf(editingViolation?.archiveNo ?: "") }
    var appealStatus by remember(editingViolation) { mutableStateOf(editingViolation?.appealStatus ?: "NONE") }

    val woredaOptions = remember { TrafficConstants.WOREDAS.map { it to it } }
    val presetOptions = remember {
        listOf("" to "— ከዝርዝር ይምረጡ ወይም ከታች ይጻፉ —") +
            TrafficConstants.VIOLATION_PRESETS.mapIndexed { idx, p -> idx.toString() to p.displayLabel }
    }
    val paidOptions = listOf(
        "UNPAID" to "አልተከፈለም",
        "PAID" to "ተከፍሏል (የክፍያ ደረሰኝ ቁ. ግዴታ ነው)"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 760.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 6.dp)
                ) {
                    Text(
                        if (isEdit) "የትራፊክ ጥፋት መረጃ አርም" else "አዲስ የትራፊክ ጥፋት መዝግብ",
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "ዝጋ")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    SectionDividerHeader("1. የቦታና የአሽከርካሪ መረጃ")
                    AppDropdownField(
                        label = "ወረዳ / ከተማ አስተዳደር *",
                        selectedLabel = woreda,
                        options = woredaOptions,
                        onSelect = { woreda = it }
                    )
                    EthDatePickerField(
                        label = "ጥፋቱ የተፈፀመበት ቀን (ኢ.አ.አ.) *",
                        isoDate = dateIso,
                        onIsoDateChange = { dateIso = it }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = kebele,
                            onValueChange = { kebele = it },
                            label = { Text("ቀበሌ") },
                            placeholder = { Text("01 ቀበሌ") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it },
                            label = { Text("ቦታ / መለያ") },
                            placeholder = { Text("መናኸሪያ መግቢያ") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = driver,
                        onValueChange = { driver = it },
                        label = { Text("የአሽከርካሪ ሙሉ ስም *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("violation_driver_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = license,
                            onValueChange = { license = it },
                            label = { Text("መንጃ ፈቃድ ቁ.") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = plate,
                            onValueChange = { plate = it },
                            label = { Text("ታርጋ ቁጥር") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = ticketNo,
                        onValueChange = { ticketNo = it },
                        label = { Text("የቅጣት ፓድ ቁጥር (ከተቆጣጣሪ)") },
                        placeholder = { Text("ምሳሌ፡ 1005 ወይም 001005") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("violation_ticket_input")
                    )

                    SectionDividerHeader("2. የጥፋቱ ዝርዝር (ደንብ 557/2016 ዓ.ም.)")
                    AppDropdownField(
                        label = "ፈጣን የጥፋት መምረጫ",
                        selectedLabel = presetLabel,
                        options = presetOptions,
                        onSelect = { idxStr ->
                            val idx = idxStr.toIntOrNull()
                            if (idx != null && idx in TrafficConstants.VIOLATION_PRESETS.indices) {
                                val p = TrafficConstants.VIOLATION_PRESETS[idx]
                                presetLabel = p.displayLabel
                                violationText = p.violationText
                                pointsStr = p.points.toString()
                                fineStr = p.fine.toString()
                            } else {
                                presetLabel = "— ከዝርዝር ይምረጡ ወይም ከታች ይጻፉ —"
                            }
                        }
                    )
                    Text(
                        text = "ማሳሰቢያ፡ የገንዘብና የነጥብ ደረጃዎቹ ከተዘገበ የአዲስ ፎርቹን ማጣቀሻ የተወሰዱ ሲሆኑ ትክክለኛ መጠኖችን ከይፋዊው የቅጣት ደብዳቤ ያረጋግጡ።",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = violationText,
                        onValueChange = { violationText = it },
                        label = { Text("የጥፋቱ ዝርዝር *") },
                        modifier = Modifier.fillMaxWidth().testTag("violation_desc_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = pointsStr,
                            onValueChange = { pointsStr = it.filter(Char::isDigit) },
                            label = { Text("የጥፋት ነጥብ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = fineStr,
                            onValueChange = { fineStr = it.filter(Char::isDigit) },
                            label = { Text("ዋና ቅጣት (ብር)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    SectionDividerHeader("3. የክፍያ ሁኔታ እና የተያዘ ሰነድ")
                    AppDropdownField(
                        label = "ክፍያ ሁኔታ",
                        selectedLabel = paidOptions.find { it.first == paidStatus }?.second ?: "አልተከፈለም",
                        options = paidOptions,
                        onSelect = { paidStatus = it }
                    )
                    if (paidStatus == "PAID") {
                        OutlinedTextField(
                            value = paymentReceiptNo,
                            onValueChange = { paymentReceiptNo = it },
                            label = { Text("የክፍያ ደረሰኝ ቁጥር *", color = Blue700) },
                            placeholder = { Text("ምሳሌ፡ 5004 ወይም 005004") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AppDropdownField(
                            label = "የተያዘ ሰነድ",
                            selectedLabel = TrafficConstants.HELD_TYPES.find { it.first == heldType }?.second ?: "ምንም አልተያዘም",
                            options = TrafficConstants.HELD_TYPES,
                            onSelect = { heldType = it },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = archiveNo,
                            onValueChange = { archiveNo = it },
                            label = { Text("ማህደር ቁጥር") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    AppDropdownField(
                        label = "የቅሬታ / ይግባኝ ሁኔታ (አንቀጽ 95)",
                        selectedLabel = TrafficConstants.APPEAL_OPTIONS.find { it.first == appealStatus }?.second ?: "ቅሬታ የለም",
                        options = TrafficConstants.APPEAL_OPTIONS,
                        onSelect = { appealStatus = it }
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
                            val dName = driver.trim()
                            val vDesc = violationText.trim()
                            val isPaid = paidStatus == "PAID"
                            val recNo = paymentReceiptNo.trim()
                            if (dName.isEmpty() || vDesc.isEmpty()) {
                                onError("እባክዎ የአሽከርካሪ ስም እና የጥፋት ዝርዝር ያስገቡ።")
                                return@Button
                            }
                            if (isPaid && recNo.isEmpty()) {
                                onError("«ተከፍሏል» ለማለት የክፍያ ደረሰኝ ቁጥር ማስገባት ግዴታ ነው።")
                                return@Button
                            }
                            val fineVal = fineStr.toIntOrNull() ?: 0
                            val today = EthDateUtils.todayIso()
                            val preservedPayDate = when {
                                !isPaid -> ""
                                editingViolation != null && editingViolation.paid && editingViolation.paymentDate.isNotBlank() -> editingViolation.paymentDate
                                else -> today
                            }
                            val resolvedPaidInterest = when {
                                !isPaid -> 0
                                editingViolation != null && editingViolation.paid && editingViolation.fine == fineVal && editingViolation.date == dateIso -> editingViolation.paidInterest
                                else -> calcInterest(fineVal, dateIso, preservedPayDate)
                            }
                            val entity = ViolationEntity(
                                id = editingViolation?.id ?: "v_${System.currentTimeMillis()}",
                                date = dateIso,
                                driver = dName,
                                license = license.trim(),
                                plate = plate.trim(),
                                woreda = woreda,
                                kebele = kebele.trim(),
                                location = location.trim(),
                                violation = vDesc,
                                points = pointsStr.toIntOrNull() ?: 0,
                                fine = fineVal,
                                ticketNo = ticketNo.trim(),
                                paid = isPaid,
                                paymentReceiptNo = if (isPaid) recNo else "",
                                paymentDate = preservedPayDate,
                                paidInterest = resolvedPaidInterest,
                                heldType = heldType,
                                archiveNo = archiveNo.trim(),
                                appealStatus = appealStatus,
                                returned = editingViolation?.returned ?: false
                            )
                            onSave(entity)
                        },
                        modifier = Modifier.testTag("save_violation_button")
                    ) {
                        Text(if (isEdit) "ለውጡን አስቀምጥ" else "መዝግብ")
                    }
                }
            }
        }
    }
}

@Composable
fun RecordPaymentDialog(
    violation: ViolationEntity,
    settings: AppSettingsEntity,
    calcInterest: (fine: Int, vDate: String, payDate: String) -> Int,
    onConfirm: (receiptNo: String, payDate: String) -> Unit,
    onError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var receiptNo by remember { mutableStateOf("") }
    var payDateIso by remember { mutableStateOf(EthDateUtils.todayIso()) }

    val ageDays = remember(violation.date, payDateIso) { EthDateUtils.daysBetween(violation.date, payDateIso) }
    val interest = remember(violation.fine, violation.date, payDateIso, settings) {
        calcInterest(violation.fine, violation.date, payDateIso)
    }
    val total = violation.fine.toLong() + interest.toLong()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(0.93f)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "ክፍያ ማረጋገጫ — የክፍያ ደረሰኝ ቁጥር",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "ዝጋ")
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Blue50, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${violation.driver} — ${violation.violation}",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color(0xFF0F172A)
                    )
                    PaymentRow("የጥፋት ቀን ($ageDays ቀን ቆይቷል)", EthDateUtils.toEtDateStr(violation.date))
                    PaymentRow("ዋና ቅጣት", "${EthDateUtils.fmtMoney(violation.fine)} ብር")
                    PaymentRow("ወለድ (ከ${settings.graceDays} ቀን በኋላ ${settings.dailyRatePct}%/ቀን)", "${EthDateUtils.fmtMoney(interest)} ብር")
                    HorizontalDivider(color = Blue100, modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ጠቅላላ የሚከፈል", style = MaterialTheme.typography.titleMedium, color = Blue700)
                        Text("${EthDateUtils.fmtMoney(total)} ብር", style = MaterialTheme.typography.titleMedium, color = Blue700, fontWeight = FontWeight.ExtraBold)
                    }
                }

                OutlinedTextField(
                    value = receiptNo,
                    onValueChange = { receiptNo = it },
                    label = { Text("የክፍያ ደረሰኝ ቁጥር *", color = Blue700) },
                    placeholder = { Text("ምሳሌ፡ 5005 ወይም 005005") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payment_receipt_input")
                )

                EthDatePickerField(
                    label = "የክፍያ ቀን (ኢ.አ.አ.) *",
                    isoDate = payDateIso,
                    onIsoDateChange = { payDateIso = it }
                )

                Text(
                    text = "ማሳሰቢያ፡ «ተከፍሏል» የሚለውን የሚያነቃው ይህ የክፍያ ደረሰኝ ቁጥር ብቻ ነው፤ ቁጥሩም በ«የክፍያ ደረሰኝ ርክክብ» ትር ላይ በራስ-ሰር «ተከፍሎበታል» ይሆናል።",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss) { Text("ሰርዝ") }
                    Button(
                        onClick = {
                            val trimmed = receiptNo.trim()
                            if (trimmed.isEmpty()) {
                                onError("እባክዎ የክፍያ ደረሰኝ ቁጥሩን ያስገቡ።")
                                return@Button
                            }
                            onConfirm(trimmed, payDateIso)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Blue700, contentColor = Color.White),
                        modifier = Modifier.testTag("confirm_payment_button")
                    ) {
                        Text("ክፍያውን አረጋግጥ")
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentRow(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color(0xFF334155), modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
    }
}
