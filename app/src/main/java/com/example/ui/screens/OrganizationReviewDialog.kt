package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.viewmodel.LoreMasterUiState
import com.example.viewmodel.LoreMasterViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OrganizationReviewDialog(
    state: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    onClose: () -> Unit
) {
    val project = state.activeProject ?: return
    val review = state.organizationReview?.takeIf { it.project == project }
    val suggestions = review?.suggestions.orEmpty()
    var selection by remember { mutableStateOf(emptySet<Int>()) }
    val selected = selection.intersect(suggestions.map { it.entry.uid }.toSet())
    val organizing = state.isBusy && (state.busyStepLabel == "Preparing folder review…" ||
        state.busyStepLabel.startsWith("Suggest folders ·"))

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            shape = MaterialTheme.shapes.large,
            tonalElevation = 2.dp
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Suggest Organization", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onClose) { Text("Close") }
                }
                Text("Review suggested folders before applying them. In Codex, use the folder filters to browse the result.",
                    style = MaterialTheme.typography.bodyMedium)
                if (state.useMockAiMode) {
                    Text("Switch to Live AI in Settings to generate suggestions.", style = MaterialTheme.typography.bodySmall)
                } else if (!organizing) {
                    Text("Generate sends entry text in batches to ${state.activeConnectionProfile.providerType.shortTag}.",
                        style = MaterialTheme.typography.bodySmall)
                }
                if (organizing) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(state.busyStepLabel, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = viewModel::cancelActiveGeneration) { Text("Stop") }
                } else {
                    OutlinedButton(
                        onClick = { selection = emptySet(); viewModel.suggestOrganization() },
                        enabled = !state.isBusy && !state.useMockAiMode,
                        modifier = Modifier.testTag("generate_organization")
                    ) { Text(if (review == null) "Generate suggestions" else "Run again") }
                }
                if (review != null) {
                    Text("${review.reviewed} of ${review.eligible} eligible entries reviewed · ${suggestions.size} pending",
                        style = MaterialTheme.typography.bodySmall)
                    if (review.incompleteBatches > 0) {
                        Text("${review.incompleteBatches} batches incomplete. Run again to review the current book.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
                if (suggestions.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            selection = if (selected.size == suggestions.size) emptySet()
                            else suggestions.map { it.entry.uid }.toSet()
                        }, enabled = !state.isBusy) {
                            Text(if (selected.size == suggestions.size) "Clear selection" else "Select all")
                        }
                        Spacer(Modifier.weight(1f))
                        Button(onClick = {
                            viewModel.applyOrganizationSuggestions(selected)
                            selection = emptySet()
                        }, enabled = selected.isNotEmpty() && !state.isBusy) {
                            Text("Apply selected (${selected.size})")
                        }
                    }
                }
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(suggestions, key = { it.entry.uid }) { suggestion ->
                        val uid = suggestion.entry.uid
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(suggestion.entry.comment.ifBlank { "Entry #$uid" }, style = MaterialTheme.typography.titleMedium)
                                Text("${suggestion.entry.folder.ifBlank { "No saved folder" }} → ${suggestion.folder.label}")
                                Text("“${suggestion.quote}”", style = MaterialTheme.typography.bodySmall)
                                Text(suggestion.reason, style = MaterialTheme.typography.bodyMedium)
                                FlowRow(verticalArrangement = Arrangement.Center, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = uid in selected,
                                        onClick = { selection = if (uid in selected) selected - uid else selected + uid },
                                        label = { Text(if (uid in selected) "Selected" else "Select") },
                                        enabled = !state.isBusy
                                    )
                                    TextButton(onClick = {
                                        viewModel.applyOrganizationSuggestions(setOf(uid))
                                        selection = selected - uid
                                    }, enabled = !state.isBusy) { Text("Apply folder") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
