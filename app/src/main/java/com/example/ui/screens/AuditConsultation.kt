package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ai.GeminiLoreService
import com.example.domain.ActivationSimulatorEngine
import com.example.model.AuditRuntimeProfile
import com.example.model.UniverseProject
import com.example.ui.components.UnifiedAuditRow
import kotlinx.coroutines.*

@Composable
internal fun AuditConsultation(
    project: UniverseProject,
    profile: AuditRuntimeProfile,
    question: UnifiedAuditRow?,
    provider: String,
    offline: Boolean,
    busy: Boolean,
    close: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var greeting by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf("") }
    val entries = listOfNotNull(question?.entryUidToOpen, question?.canonIssue?.secondaryEntryUid)
        .distinct().mapNotNull { id -> project.lorebook.entries.singleOrNull { it.uid == id } }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (question == null) "Test opening greeting" else "Review this finding") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (question == null) {
                    Text("Local simulation · ${profile.shortLabel}. Paste the opening message to check which entries it may activate.")
                    OutlinedTextField(value = greeting, onValueChange = { greeting = it; answer = "" },
                        enabled = !running, label = { Text("Opening message") }, minLines = 3, maxLines = 7)
                } else {
                    Text(question.title)
                    Text(question.description)
                    Text(when {
                        offline -> "Switch to Live AI in Settings to request advice."
                        entries.isEmpty() -> "Reopen the finding after refreshing the book."
                        else -> "Send ${entries.joinToString { "#${it.uid}" }}, book settings, author rules and this concern to $provider. You decide whether to edit."
                    })
                }
                if (answer.isNotBlank()) SelectionContainer { Text(answer) }
            }
        },
        dismissButton = { TextButton(onClick = close) { Text(if (running) "Cancel" else "Close") } },
        confirmButton = {
            Button(
                enabled = !running && if (question == null) greeting.isNotBlank() else !busy && !offline && entries.isNotEmpty(),
                onClick = {
                    running = true
                    scope.launch {
                        try {
                            answer = if (question != null) {
                                GeminiLoreService.adviseAuditFinding(project, profile, entries, question.description)
                            } else withContext(Dispatchers.Default) {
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
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            answer = if (question == null) "Simulation failed. Check entry settings." else "AI review failed. Check the provider and retry."
                        } finally {
                            running = false
                        }
                    }
                }
            ) { Text(if (running) "Working…" else if (question == null) "Simulate" else "Ask AI") }
        }
    )
}
