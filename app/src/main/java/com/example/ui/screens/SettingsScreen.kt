package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.db.AppSettingsEntity
import com.example.data.db.SnapshotEntity
import com.example.data.db.TrashEntryEntity
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose700

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettingsEntity,
    themeMode: String,
    trashEntries: List<TrashEntryEntity>,
    snapshots: List<SnapshotEntity>,
    onThemeModeChange: (String) -> Unit,
    onSaveInterest: (graceDays: Int, dailyRatePct: Double, maxInterestPct: Double) -> Unit,
    onBackupJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onLoadDemo: () -> Unit,
    onClearLive: () -> Unit,
    onRestoreTrash: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    onRestoreSnapshot: (SnapshotEntity) -> Unit,
    onOpenAuditLog: () -> Unit,
    onChangePassword: () -> Unit,
    onLockApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    var graceStr by remember { mutableStateOf(settings.graceDays.toString()) }
    var rateStr by remember { mutableStateOf(settings.dailyRatePct.toString()) }
    var maxCapStr by remember { mutableStateOf(settings.maxInterestPct.toString()) }

    LaunchedEffect(settings.graceDays, settings.dailyRatePct, settings.maxInterestPct) {
        graceStr = settings.graceDays.toString()
        rateStr = if (settings.dailyRatePct % 1.0 == 0.0) settings.dailyRatePct.toInt().toString() else settings.dailyRatePct.toString()
        maxCapStr = if (settings.maxInterestPct % 1.0 == 0.0) settings.maxInterestPct.toInt().toString() else settings.maxInterestPct.toString()
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Appearance / Theme Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("የመተግበሪያ ገጽታ (Theme)", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val options = listOf(
                        Triple("SYSTEM", "ስርዓት", Icons.Filled.SettingsBrightness),
                        Triple("LIGHT", "ብሩህ", Icons.Filled.LightMode),
                        Triple("DARK", "ጨለማ", Icons.Filled.DarkMode)
                    )
                    options.forEach { (mode, label, icon) ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("theme_chip_${mode.lowercase()}")
                        )
                    }
                }
            }
        }

        // Interest Settings Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("የወለድ ቅንብር", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = maxCapStr,
                    onValueChange = { maxCapStr = it },
                    label = { Text("የወለድ ከፍተኛ ገደብ (% ከዋናው ቅጣት፤ 0 = ገደብ የለም)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = graceStr,
                        onValueChange = { graceStr = it.filter(Char::isDigit) },
                        label = { Text("የእፎይታ ቀናት") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rateStr,
                        onValueChange = { rateStr = it },
                        label = { Text("ዕለታዊ ወለድ (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        val grace = graceStr.toIntOrNull() ?: 10
                        val rate = rateStr.toDoubleOrNull() ?: 5.0
                        val cap = maxCapStr.toDoubleOrNull() ?: 0.0
                        onSaveInterest(grace, rate, cap)
                    },
                    modifier = Modifier.testTag("save_interest_btn")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ቅንብሩን አስቀምጥ")
                }
                Text(
                    text = "በደንብ ቁጥር 557/2016 ዓ.ም. አንቀጽ 95(6) መሠረት ቅጣቱ በ10 የስራ ቀን ውስጥ መከፈል አለበት፤ ከ10ኛው ቀን በኋላ በየቀኑ 5% ወለድ ይታሰባል። ሲከፈል ወለዱ እስከተከፈለበት ቀን ይቆማል (Freeze)።",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Security Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ደህንነት እና የኦዲት መዝገብ", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onOpenAuditLog) {
                        Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("የኦዲት መዝገብ")
                    }
                    OutlinedButton(onClick = onChangePassword) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ይለፍ ቃል ቀይር")
                    }
                    Button(
                        onClick = onLockApp,
                        colors = ButtonDefaults.buttonColors(containerColor = Rose700, contentColor = Color.White)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("መተግበሪያውን ቆልፍ")
                    }
                }
            }
        }

        // Backup & Restore Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ምትኬ (Backup) እና ዳታ መልስ", style = MaterialTheme.typography.titleMedium)
                Text(
                    "ሁሉም መረጃ በዚህ ስልክ ውስጥ (100% Offline SQLite) ይቀመጣል። በየቀኑ መጨረሻ በወረዳዎ ስም JSON ምትኬ ያውርዱ።",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = onBackupJson) {
                        Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("JSON ምትኬ አውርድ")
                    }
                    OutlinedButton(onClick = onRestoreJson) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ዳታ መልስ (JSON)")
                    }
                    OutlinedButton(onClick = onLoadDemo) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("የሙከራ ዳታ ጫን")
                    }
                    OutlinedButton(
                        onClick = onClearLive,
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Rose100.copy(alpha = 0.6f), contentColor = Rose700),
                        border = BorderStroke(1.dp, Rose700.copy(alpha = 0.35f))
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ሁሉንም አጽዳ")
                    }
                }
            }
        }

        // Trash (Recycle Bin)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("መጣያ (Recycle Bin) — ${trashEntries.size}", style = MaterialTheme.typography.titleMedium)
                    if (trashEntries.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onEmptyTrash,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose700),
                            border = BorderStroke(1.dp, Rose700.copy(alpha = 0.4f))
                        ) {
                            Text("መጣያውን አጽዳ")
                        }
                    }
                }
                if (trashEntries.isEmpty()) {
                    EmptyStateCard(icon = Icons.Filled.DeleteOutline, message = "መጣያው ባዶ ነው።")
                } else {
                    trashEntries.forEach { t ->
                        val kindLabel = when (t.kind) {
                            "pad" -> "ቅጣት ፓድ"
                            "receiptBook" -> "ክፍያ ደረሰኝ"
                            else -> "ጥፋት"
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusBadge(kindLabel, BadgeTone.NEUTRAL)
                                        Text(t.deletedAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(t.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(onClick = { onRestoreTrash(t.id) }) {
                                    Icon(Icons.Filled.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("መልስ")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Auto-Snapshots
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Auto-Snapshots (የመጨረሻ 10 ለውጦች)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "በማንኛውም ለውጥ ጊዜ ስርዓቱ በራስ-ሰር ምትኬ ያስቀምጣል፤ ስህተት ከተፈጠረ በአንድ ጠቅታ ይመልሱ።",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (snapshots.isEmpty()) {
                    EmptyStateCard(icon = Icons.Filled.History, message = "እስካሁን Auto-Snapshot አልተቀመጠም።")
                } else {
                    snapshots.forEach { sn ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sn.reason, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(sn.time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(onClick = { onRestoreSnapshot(sn) }) {
                                    Text("ወደዚህ መልስ")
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
