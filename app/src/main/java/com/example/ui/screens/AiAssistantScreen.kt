package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.ai.AiChatMessage
import com.example.ai.AiUiState
import com.example.data.TrafficConstants
import com.example.ui.components.BadgeTone
import com.example.ui.components.StatusBadge
import com.example.ui.theme.Blue700
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose700
import com.example.ui.theme.Slate950
import com.example.ui.theme.Teal100
import com.example.ui.theme.Teal50
import com.example.ui.theme.Teal700
import com.example.ui.theme.Teal800

private data class AiQuickPrompt(
    val label: String,
    val prompt: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val QUICK_PROMPTS = listOf(
    AiQuickPrompt(
        label = "የሪፖርት ትንተና",
        prompt = "የአሁኑን የትራፊክ ሪፖርት ዳታ ተንትን። ዋና ዋና ግኝቶችን፣ ያልተከፈለ ቅጣትና የ6+ ወር ስጋቶችን፣ የፓድ እና የደረሰኝ ርክክብ ሁኔታን እንዲሁም 3 ተግባራዊ የማሻሻያ ምክሮችን በግልጽ አማርኛ አቅርብ።",
        icon = Icons.Filled.Analytics
    ),
    AiQuickPrompt(
        label = "ደንብ 557/2016 ማብራሪያ",
        prompt = "በደንብ ቁጥር 557/2016 ዓ.ም. መሠረት የጥፋት ነጥብ እግድ ደረጃዎችን (14–16፣ 17–20፣ 21+)፣ የ10 ቀን የእፎይታ ጊዜን፣ የ5% ዕለታዊ ወለድን እና የአንቀጽ 96 የማስተካከያ ስልጠና (−4 ነጥብ) በአጭሩ አብራራ።",
        icon = Icons.Filled.Gavel
    ),
    AiQuickPrompt(
        label = "የ6+ ወር ማስጠንቀቂያ ደብዳቤ",
        prompt = "ከ6 ወር በላይ ቅጣታቸውን ላልከፈሉ አሽከርካሪዎች በቤንች ሸኮ ዞን ትራንስፖርት መምሪያ ስም የሚላክ አጭር እና ይፋዊ የአማርኛ ማስጠንቀቂያ ደብዳቤ ረቂቅ አዘጋጅ (አንቀጽ 95(6)፣ (10)–(11) በመጥቀስ)።",
        icon = Icons.Filled.WarningAmber
    ),
    AiQuickPrompt(
        label = "የቅሬታ ምላሽ ረቂቅ",
        prompt = "በአንቀጽ 95(5) በ2 የስራ ቀን እና በአንቀጽ 95(7) በ5 የስራ ቀን ለሚቀርቡ የትራፊክ ቅጣት ቅሬታዎች እና ይግባኞች የምላሽ አሰጣጥ መመሪያ እና አጭር የውሳኔ ደብዳቤ አወቃቀር አዘጋጅ።",
        icon = Icons.Filled.Description
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
    scopeWoreda: String,
    aiState: AiUiState,
    messages: List<AiChatMessage>,
    includeLiveData: Boolean,
    canRetry: Boolean,
    onIncludeLiveDataChange: (Boolean) -> Unit,
    onSendPrompt: (String) -> Unit,
    onRetry: () -> Unit,
    onClearChat: () -> Unit,
    onCopied: (String) -> Unit,
    onShare: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val isBusy = aiState is AiUiState.Loading || aiState is AiUiState.Streaming
    val scopeLabel = if (scopeWoreda == TrafficConstants.SCOPE_ALL) "ሁሉም ዞን" else scopeWoreda.split(" ").first()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Hero Header Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(Slate950, Teal700)))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFF5EEAD4),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Gemini AI የትራፊክ ረዳት",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "የኢንተርኔት ግንኙነት ይጠይቃል • የደንብ 557/2016 ትንተናና ረቂቅ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                        if (messages.isNotEmpty()) {
                            IconButton(
                                onClick = onClearChat,
                                modifier = Modifier.testTag("ai_clear_chat_btn")
                            ) {
                                Icon(
                                    Icons.Filled.DeleteSweep,
                                    contentDescription = "ውይይቱን አጽዳ",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "የቀጥታ የሪፖርት ዳታ አካትት ($scopeLabel)",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            Text(
                                text = "አጠቃላይ ቁጥሮችን ብቻ ለትንተና ያጋራል (የይለፍ ቃል አያጋራም)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                        Switch(
                            checked = includeLiveData,
                            onCheckedChange = onIncludeLiveDataChange,
                            modifier = Modifier.testTag("ai_include_data_switch")
                        )
                    }
                }
            }
        }

        // Quick Prompts
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ፈጣን ጥያቄዎች",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUICK_PROMPTS.forEach { qp ->
                        SuggestionChip(
                            onClick = { if (!isBusy) onSendPrompt(qp.prompt) },
                            icon = {
                                Icon(qp.icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = Teal700)
                            },
                            label = {
                                Text(qp.label, style = MaterialTheme.typography.labelMedium)
                            }
                        )
                    }
                }
            }
        }

        // Error Banner (never swallowed)
        if (aiState is AiUiState.Error) {
            Surface(
                color = Rose100,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Rose700.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().testTag("ai_error_banner")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = Rose700)
                        Text(
                            text = aiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = Rose700,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (canRetry) {
                        OutlinedButton(
                            onClick = onRetry,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose700),
                            border = BorderStroke(1.dp, Rose700.copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ድጋሚ ሞክር")
                        }
                    }
                }
            }
        }

        // Chat Conversation Area
        if (messages.isEmpty() && aiState !is AiUiState.Loading) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = Teal700.copy(alpha = 0.7f),
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "ማንኛውንም የትራፊክ ደንብ፣ የገቢ ትንተና ወይም የደብዳቤ ረቂቅ ጥያቄ ይጠይቁ።",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                messages.forEach { msg ->
                    val isUser = msg.isUser
                    Surface(
                        color = if (isUser) Blue700 else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(
                            topStart = 14.dp,
                            topEnd = 14.dp,
                            bottomStart = if (isUser) 14.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 14.dp
                        ),
                        border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = if (isUser) 0.dp else 1.dp,
                        modifier = Modifier
                            .fillMaxWidth(if (isUser) 0.92f else 1f)
                            .align(if (isUser) Alignment.End else Alignment.Start)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isUser) {
                                    Text(
                                        text = "እርስዎ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StatusBadge(
                                            text = if (msg.isStreaming) "በመመለስ ላይ..." else "Gemini AI",
                                            tone = BadgeTone.ACCENT
                                        )
                                        if (msg.isStreaming) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                color = Teal700
                                            )
                                        }
                                    }
                                    if (!msg.isStreaming && msg.text.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onShare(msg.text) },
                                                modifier = Modifier.testTag("ai_share_msg_btn")
                                            ) {
                                                Icon(
                                                    Icons.Filled.Share,
                                                    contentDescription = "ምላሹን አጋራ",
                                                    tint = Blue700,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(msg.text))
                                                    onCopied("ምላሹ ተቀድቷል።")
                                                },
                                                modifier = Modifier.testTag("ai_copy_msg_btn")
                                            ) {
                                                Icon(
                                                    Icons.Filled.ContentCopy,
                                                    contentDescription = "ምላሹን ቅዳ",
                                                    tint = Teal800,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (aiState is AiUiState.Loading) {
                    Surface(
                        color = Teal50,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Teal100),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Teal700)
                            Text(
                                text = "Gemini AI መልስ በማዘጋጀት ላይ...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Teal800,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Prompt Input Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("ጥያቄዎን በአማርኛ ወይም በእንግሊዝኛ ይጻፉ...") },
                    minLines = 2,
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (!isBusy && inputText.isNotBlank()) {
                                val p = inputText
                                inputText = ""
                                onSendPrompt(p)
                            }
                        }
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "ዋና የትራፊክ ዳታ 100% Offline ይቆያል",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val p = inputText
                            inputText = ""
                            onSendPrompt(p)
                        },
                        enabled = !isBusy && inputText.isNotBlank(),
                        modifier = Modifier.testTag("ai_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ላክ")
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
