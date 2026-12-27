package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.ProjectReviewBase
import com.example.model.TableReadQuestion
import com.example.model.UniverseProject
import com.example.viewmodel.LoreMasterViewModel

@Composable
internal fun TableReadDialog(project: UniverseProject, viewModel: LoreMasterViewModel, onClose: () -> Unit) {
    var draft by remember(project.id) { mutableStateOf(viewModel.loadTableReadDraft(project.id)) }
    var more by rememberSaveable(project.id) { mutableStateOf(false) }
    val questions = if (more) TableReadQuestion.entries else TableReadQuestion.entries.take(6)
    var index by rememberSaveable(project.id) {
        mutableStateOf(questions.indexOfFirst { it !in draft.answers }.coerceAtLeast(0))
    }
    var reviewRevision by rememberSaveable(project.id) { mutableStateOf<Long?>(null) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val question = questions[index.coerceIn(questions.indices)]
    val review = reviewRevision
    val nameReady = draft.toCard() != null

    AlertDialog(
        onDismissRequest = { if (!saving) onClose() },
        title = { Text(if (review == null) "Character Table Read" else "Review character") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (review == null) {
                    Text(question.prompt)
                    OutlinedTextField(
                        value = draft.answers[question].orEmpty(),
                        onValueChange = { value ->
                            draft = draft.copy(answers = draft.answers + (question to value))
                            viewModel.saveTableReadDraft(project.id, draft)
                        },
                        label = { Text(question.label) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = if (question == TableReadQuestion.NAME) 1 else 3
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { index-- }, enabled = index > 0) { Text("Previous") }
                        if (index < questions.lastIndex) {
                            TextButton(onClick = { index++ }) {
                                Text(if (draft.answers[question].isNullOrBlank()) "Skip" else "Next")
                            }
                        }
                        if (!more && index == questions.lastIndex) {
                            TextButton(onClick = { more = true; index++ }) { Text("Ask more") }
                        }
                    }
                    Text("Your draft is saved as you type.", style = MaterialTheme.typography.bodySmall)
                } else {
                    draft.answers.entries.sortedBy { it.key.ordinal }
                        .filter { it.value.isNotBlank() }
                        .forEach { (field, answer) ->
                            Text(field.label, style = MaterialTheme.typography.labelLarge)
                            Text(answer)
                        }
                    if (review != project.revision && !saving) {
                        Text("This world changed. Return to the interview and reopen the review before saving.")
                    }
                }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            if (review == null) {
                TextButton(onClick = { error = ""; reviewRevision = project.revision }, enabled = nameReady) {
                    Text("Review")
                }
            } else {
                TextButton(
                    enabled = !saving && review == project.revision,
                    onClick = {
                        saving = true
                        error = ""
                        viewModel.commitTableReadCard(ProjectReviewBase(project.id, review), draft) { saved ->
                            saving = false
                            if (saved) onClose()
                            else {
                                error = "Save could not be confirmed. Your draft is available to retry."
                                reviewRevision = null
                            }
                        }
                    }
                ) { Text(if (saving) "Saving…" else "Create card") }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !saving,
                onClick = { if (review == null) onClose() else reviewRevision = null }
            ) { Text(if (review == null) "Close" else "Edit answers") }
        }
    )
}
