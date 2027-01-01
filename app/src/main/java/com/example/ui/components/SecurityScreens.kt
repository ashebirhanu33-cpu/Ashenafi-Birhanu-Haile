package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.db.AuditLogEntity
import com.example.data.db.SecurityConfigEntity
import com.example.ui.PendingAdminAction
import com.example.ui.PendingConfirm
import com.example.ui.theme.Rose700
import com.example.ui.theme.Slate950
import com.example.ui.theme.Teal700

@Composable
fun SecurityGateOverlay(
    securityConfig: SecurityConfigEntity,
    authError: String,
    onLogin: (String) -> Unit,
    onSetupPassword: (String, String) -> String?,
    modifier: Modifier = Modifier
) {
    val isFirstSetup = securityConfig.pwHash.isNullOrBlank() || securityConfig.mustChange
    val isLockedOut = securityConfig.lockUntilMs > System.currentTimeMillis()

    var password by remember { mutableStateOf("") }
    var newPw1 by remember { mutableStateOf("") }
    var newPw2 by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(Slate950, Teal700)
                )
            )
            .safeDrawingPadding()
            .padding(20.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = Teal700,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (isFirstSetup) "አዲስ ይለፍ ቃል ያዘጋጁ (ግዴታ)" else "የቤንች ሸኮ ዞን ትራንስፖርት",
                            style = MaterialTheme.typography.titleMedium,
                            color = Teal700,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "ደንብ ቁጥር 557/2016 ዓ.ም. • 100% Offline",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = if (isFirstSetup) {
                        "እባክዎ የራስዎን የአስተዳዳሪ ይለፍ ቃል ያዘጋጁ። ቢያንስ 8 ቁምፊ ይጠቀሙ።"
                    } else {
                        "መተግበሪያው በጠንካራ ደህንነት ተቆልፏል። እባክዎ የአስተዳዳሪ ይለፍ ቃል ያስገቡ።"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val displayError = if (isFirstSetup) localError else {
                    if (isLockedOut) "በብዙ ስህተት ምክንያት ለ5 ደቂቃ ተዘግቷል።" else authError
                }
                if (displayError.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = displayError,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (isFirstSetup) {
                    OutlinedTextField(
                        value = newPw1,
                        onValueChange = { newPw1 = it; localError = "" },
                        label = { Text("አዲስ ይለፍ ቃል (ቢያንስ 8 ቁምፊ)") },
                        singleLine = true,
                        visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        ),
                        trailingIcon = {
                            IconButton(onClick = { showPw = !showPw }) {
                                Icon(
                                    imageVector = if (showPw) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "ይለፍ ቃል አሳይ/ደብቅ"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("setup_pw1_input")
                    )
                    OutlinedTextField(
                        value = newPw2,
                        onValueChange = { newPw2 = it; localError = "" },
                        label = { Text("አዲሱን ይለፍ ቃል ይድገሙ") },
                        singleLine = true,
                        visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val err = onSetupPassword(newPw1, newPw2)
                                if (err != null) localError = err
                            }
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("setup_pw2_input")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            val err = onSetupPassword(newPw1, newPw2)
                            if (err != null) localError = err
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("setup_save_button")
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("አስቀምጥና ቀጥል")
                    }
                } else {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("የይለፍ ቃል") },
                        enabled = !isLockedOut,
                        singleLine = true,
                        visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { if (!isLockedOut) onLogin(password) }
                        ),
                        trailingIcon = {
                            IconButton(onClick = { showPw = !showPw }) {
                                Icon(
                                    imageVector = if (showPw) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "ይለፍ ቃል አሳይ/ደብቅ"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("login_pw_input")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { onLogin(password) },
                        enabled = !isLockedOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_button")
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ግባ")
                    }
                }
            }
        }
    }
}

@Composable
fun ChangePasswordDialog(
    onSave: (String, String) -> String?,
    onDismiss: () -> Unit
) {
    var pw1 by remember { mutableStateOf("") }
    var pw2 by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("የይለፍ ቃል መቀየሪያ", color = MaterialTheme.colorScheme.primary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "አዲስ ጠንካራ ይለፍ ቃል (ቢያንስ 8 ቁምፊ) ያስገቡ።",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (err.isNotEmpty()) {
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = pw1,
                    onValueChange = { pw1 = it; err = "" },
                    label = { Text("አዲስ ይለፍ ቃል") },
                    singleLine = true,
                    visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { show = !show }) {
                            Icon(if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pw2,
                    onValueChange = { pw2 = it; err = "" },
                    label = { Text("አዲሱን ይለፍ ቃል ይድገሙ") },
                    singleLine = true,
                    visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val res = onSave(pw1, pw2)
                if (res != null) err = res
            }) {
                Text("አስቀምጥ")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("ሰርዝ") }
        }
    )
}

@Composable
fun AdminAuthDialog(
    action: PendingAdminAction,
    error: String,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit
) {
    var pw by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onCancel,
        icon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = Rose700) },
        title = { Text("${action.title} — ይለፍ ቃል ይጠየቃል", color = Rose700, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(action.detail, style = MaterialTheme.typography.bodyMedium)
                if (error.isNotEmpty()) {
                    Text(error, color = Rose700, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = pw,
                    onValueChange = { pw = it },
                    label = { Text("የአስተዳዳሪ ይለፍ ቃል *") },
                    singleLine = true,
                    visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { show = !show }) {
                            Icon(if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("admin_auth_pw_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(pw) },
                colors = ButtonDefaults.buttonColors(containerColor = Rose700, contentColor = Color.White),
                modifier = Modifier.testTag("admin_auth_confirm_button")
            ) {
                Text("አረጋግጥ እና ፈጽም")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onCancel) { Text("ሰርዝ") }
        }
    )
}

@Composable
fun ConfirmActionDialog(
    confirm: PendingConfirm,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(confirm.title, style = MaterialTheme.typography.titleMedium) },
        text = { Text(confirm.message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("confirm_ok_button")) {
                Text("አረጋግጥ")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onCancel) { Text("ሰርዝ") }
        }
    )
}

@Composable
fun AuditLogDialog(
    logs: List<AuditLogEntity>,
    onExportCsv: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 640.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Slate950)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "የማይሰረዝ የኦዲት መዝገብ (${logs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onExportCsv) {
                        Icon(Icons.Filled.Download, contentDescription = "Audit CSV አውርድ", tint = Color.White)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "ዝጋ", tint = Color.White)
                    }
                }
                if (logs.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth().padding(32.dp)
                    ) {
                        Text("ምንም የኦዲት መዝገብ የለም", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(logs) { index, log ->
                            val tone = when (log.status) {
                                "OK", "APPROVED" -> BadgeTone.OK
                                "ALERT", "DENIED", "FAIL" -> BadgeTone.DANGER
                                "LOCK" -> BadgeTone.WARN
                                else -> BadgeTone.NEUTRAL
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "#${index + 1}  ${log.action}",
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatusBadge(text = log.status, tone = tone)
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = log.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = log.ts,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (index < logs.lastIndex) {
                                HorizontalDivider(color = Color.Transparent, thickness = 0.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
