package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.GeminiLoreService
import com.example.domain.ActivationSimulatorEngine
import com.example.model.AuditAiFixDraft
import com.example.model.AuditRuntimeProfile
import com.example.model.UniverseProject
import com.example.ui.components.ReasoningThoughtViewer
import com.example.ui.components.UnifiedAuditRow
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoreMasterThemeTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun AuditConsultation(
    project: UniverseProject,
    profile: AuditRuntimeProfile,
    question: UnifiedAuditRow?,
    provider: String,
    offline: Boolean,
    busy: Boolean,
    textScale: Float = 1.08f,
    autoFollowDefault: Boolean = true,
    onApplyDraft: (AuditAiFixDraft) -> Unit = {},
    onOpenEntry: (Int) -> Unit = {},
    onChatInArchitect: (String) -> Unit = {},
    close: () -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    val scope = rememberCoroutineScope()
    var greeting by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf("") }
    var fixDraft by remember { mutableStateOf<AuditAiFixDraft?>(null) }
    var showRawReasoning by remember { mutableStateOf(false) }
    val primaryEntry = question?.entryUidToOpen?.let { uid -> project.lorebook.entries.singleOrNull { it.uid == uid } }
    val entries = listOfNotNull(question?.entryUidToOpen, question?.canonIssue?.secondaryEntryUid)
        .distinct().mapNotNull { id -> project.lorebook.entries.singleOrNull { it.uid == id } }

    AlertDialog(
        onDismissRequest = close,
        title = {
            Column {
                Text(
                    if (question == null) "Test opening greeting"
                    else "Draft AI Fix${primaryEntry?.let { " · #${it.uid}" }.orEmpty()}"
                )
                if (question != null) {
                    Text(
                        question.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (question == null) {
                    Text("Local simulation · ${profile.shortLabel}. Paste the opening message to check which entries it may activate.")
                    OutlinedTextField(
                        value = greeting,
                        onValueChange = { greeting = it; answer = "" },
                        enabled = !running,
                        label = { Text("Opening message") },
                        minLines = 3,
                        maxLines = 7,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (answer.isNotBlank()) SelectionContainer { Text(answer) }
                } else {
                    val draft = fixDraft
                    if (draft == null) {
                        Text(question.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        Text(
                            when {
                                offline -> "Switch to Live AI in Settings to draft a fix."
                                primaryEntry == null -> "Reopen the finding after refreshing the book."
                                else -> "Sends #${primaryEntry.uid} and book settings to $provider. Returns a verdict, optional Before → After edit, and reasoning."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                        if (answer.isNotBlank()) SelectionContainer { Text(answer, color = palette.semanticDanger) }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val hasEdit = draft.revisedContent != null || draft.revisedKeys != null
                            Surface(
                                color = if (hasEdit) palette.accentCopperSoft else palette.accentSageSoft,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(
                                    1.dp,
                                    (if (hasEdit) palette.accentCopper else palette.accentSage).copy(alpha = 0.45f)
                                )
                            ) {
                                Text(
                                    draft.verdict.replace('_', ' '),
                                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                                    color = if (hasEdit) palette.accentCopper else palette.accentSage,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (draft.revisedContent != null) {
                                val beforeTok = (draft.originalContent.length / 4).coerceAtLeast(1)
                                val afterTok = (draft.revisedContent.length / 4).coerceAtLeast(1)
                                Surface(
                                    color = palette.accentSageSoft,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        "$beforeTok → $afterTok tok",
                                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                                        color = palette.accentSage,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        SelectionContainer {
                            Text(draft.explanation, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }

                        if (draft.revisedKeys != null) {
                            Surface(
                                color = palette.bgCanvas,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.borderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("PROPOSED KEYS", style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp), color = palette.textMuted)
                                    Text(
                                        "- ${draft.originalKeys.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = Color(0xFFFCA5A5)
                                    )
                                    Text(
                                        "+ ${draft.revisedKeys.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = palette.accentSage
                                    )
                                }
                            }
                        }

                        if (draft.revisedContent != null) {
                            Surface(
                                color = palette.bgCanvas,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.borderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("PROPOSED CONTENT DIFF", style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp), color = palette.textMuted)
                                    Text(
                                        "- ${draft.originalContent.take(260).replace("\n", " ")}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = Color(0xFFFCA5A5)
                                    )
                                    Text(
                                        "+ ${draft.revisedContent.take(260).replace("\n", " ")}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = palette.accentSage
                                    )
                                }
                            }
                        }

                        if (draft.reasoningText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            ReasoningThoughtViewer(
                                reasoningText = draft.reasoningText,
                                textScale = textScale,
                                autoFollowDefault = autoFollowDefault,
                                showRaw = showRawReasoning,
                                onToggleRaw = { showRawReasoning = !showRawReasoning },
                                isStreaming = false,
                                maxHeightDp = 140
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onOpenEntry(draft.entryUid) }, modifier = Modifier.weight(1f)) {
                                Text("Open #${draft.entryUid}")
                            }
                            OutlinedButton(
                                onClick = {
                                    onChatInArchitect("Regarding #${draft.entryUid} (${draft.entryTitle}): ${question.description}\n\nYour draft verdict was ${draft.verdict}: ${draft.explanation}")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Ask Architect")
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = close) {
                Text(if (running) "Cancel" else if (fixDraft != null) "Keep as-is" else "Close")
            }
        },
        confirmButton = {
            val draft = fixDraft
            if (draft != null && (draft.revisedContent != null || draft.revisedKeys != null)) {
                Button(
                    onClick = { onApplyDraft(draft) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentCopper, contentColor = palette.inkPrimary)
                ) {
                    Text("Apply AI Fix", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    enabled = !running && if (question == null) greeting.isNotBlank() else !busy && !offline && primaryEntry != null,
                    onClick = {
                        running = true
                        answer = ""
                        scope.launch {
                            try {
                                if (question != null && primaryEntry != null) {
                                    fixDraft = withContext(Dispatchers.IO) {
                                        GeminiLoreService.draftAuditFix(project, profile, primaryEntry, question.description)
                                    }
                                } else {
                                    answer = withContext(Dispatchers.Default) {
                                        val result = ActivationSimulatorEngine.simulateActivation(
                                            project, greeting, isGreetingTurn = profile == AuditRuntimeProfile.LUMIVERSE
                                        )
                                        buildString {
                                            appendLine("${result.constantEntries.size} constants · ${result.activatedSteps.size} triggered")
                                            appendLine("Estimated ${result.totalConstantTokens + result.totalTriggeredTokens} tokens included.")
                                            result.activatedSteps.forEach {
                                                appendLine("#${it.entry.uid} ${it.entry.comment} · “${it.matchedKeyword}” · pass ${it.depthLevel + 1}")
                                            }
                                            append("Check whether these matches are intentional before changing any setting.")
                                        }
                                    }
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                answer = if (question == null) "Simulation failed. Check entry settings." else "AI fix draft failed. Check the provider and retry."
                            } finally {
                                running = false
                            }
                        }
                    }
                ) {
                    Text(if (running) "Drafting…" else if (question == null) "Simulate" else "Draft AI Fix")
                }
            }
        }
    )
}
