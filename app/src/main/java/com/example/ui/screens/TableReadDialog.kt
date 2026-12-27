package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.LorebookTableReadApproval
import com.example.model.LorebookTableReadQuestion
import com.example.model.ProjectReviewBase
import com.example.model.TableReadExpansionGoal
import com.example.model.TableReadMode
import com.example.model.TableReadQuestion
import com.example.model.UniverseProject
import com.example.viewmodel.LoreMasterViewModel

@Composable
internal fun TableReadDialog(project: UniverseProject, viewModel: LoreMasterViewModel, onClose: () -> Unit) {
    var targetCardId by rememberSaveable(project.id) { mutableStateOf<String?>(null) }
    var draft by remember(project.id, targetCardId) {
        mutableStateOf(viewModel.loadTableReadDraft(project.id, targetCardId))
    }
    var more by rememberSaveable(project.id) { mutableStateOf(draft.mode == TableReadMode.DEEP) }
    val questions = if (more || draft.mode == TableReadMode.DEEP) {
        TableReadQuestion.entries
    } else {
        TableReadQuestion.entries.take(6)
    }
    var index by rememberSaveable(project.id, targetCardId) {
        mutableStateOf(questions.indexOfFirst { draft.answers[it].isNullOrBlank() }.coerceAtLeast(0))
    }
    var reviewRevision by rememberSaveable(project.id) { mutableStateOf<Long?>(null) }
    var saving by remember { mutableStateOf(false) }
    var aiLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val safeIndex = index.coerceIn(questions.indices)
    val question = questions[safeIndex]
    val isLocked = question in draft.lockedFields
    val pendingSuggestion = draft.aiSuggestions[question]
    val review = reviewRevision
    val existingCard = targetCardId?.let { id -> project.characterCards.find { it.id == id } }
    val changedFields = existingCard?.let { draft.changedFieldsAgainst(it) }.orEmpty()
    var approvedFields by remember(project.id, targetCardId, reviewRevision) {
        mutableStateOf(changedFields.keys)
    }
    val nameReady = draft.toCard() != null

    fun closeDialog() {
        if (aiLoading) {
            viewModel.cancelTableReadAiAssist()
            aiLoading = false
        }
        onClose()
    }

    AlertDialog(
        onDismissRequest = { if (!saving) closeDialog() },
        title = {
            Text(
                when {
                    review == null -> "Character Table Read"
                    targetCardId != null -> "Review card expansion"
                    else -> "Review character"
                }
            )
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (review == null) {
                    if (project.characterCards.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = targetCardId == null,
                                onClick = {
                                    if (aiLoading) {
                                        viewModel.cancelTableReadAiAssist()
                                        aiLoading = false
                                    }
                                    error = ""
                                    targetCardId = null
                                },
                                label = { Text("New card") }
                            )
                            project.characterCards.forEach { card ->
                                FilterChip(
                                    selected = targetCardId == card.id,
                                    onClick = {
                                        if (aiLoading) {
                                            viewModel.cancelTableReadAiAssist()
                                            aiLoading = false
                                        }
                                        error = ""
                                        targetCardId = card.id
                                    },
                                    label = { Text(card.name.take(24)) }
                                )
                            }
                        }
                    }
                    if (targetCardId != null) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TableReadExpansionGoal.entries.forEach { goal ->
                                FilterChip(
                                    selected = draft.expansionGoal == goal,
                                    onClick = {
                                        draft = draft.copy(expansionGoal = goal)
                                        viewModel.saveTableReadDraft(project.id, draft)
                                    },
                                    label = { Text(goal.label) }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TableReadMode.entries.forEach { mode ->
                            FilterChip(
                                selected = draft.mode == mode,
                                onClick = {
                                    draft = draft.copy(mode = mode)
                                    if (mode == TableReadMode.DEEP) more = true
                                    viewModel.saveTableReadDraft(project.id, draft)
                                },
                                label = { Text(mode.label) }
                            )
                        }
                        FilterChip(
                            selected = isLocked,
                            onClick = {
                                draft = draft.toggleLock(question)
                                viewModel.saveTableReadDraft(project.id, draft)
                            },
                            label = { Text(if (isLocked) "Locked" else "Lock field") }
                        )
                    }

                    Text(question.prompt)
                    if (draft.lastFollowUpQuestion.isNotBlank()) {
                        Text(
                            "Follow-up idea: ${draft.lastFollowUpQuestion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    OutlinedTextField(
                        value = draft.answers[question].orEmpty(),
                        onValueChange = { value ->
                            draft = draft.copy(
                                answers = draft.answers + (question to value),
                                aiSuggestions = draft.aiSuggestions - question
                            )
                            viewModel.saveTableReadDraft(project.id, draft)
                        },
                        label = { Text(question.label) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = if (question == TableReadQuestion.NAME) 1 else 3
                    )

                    if (isLocked) {
                        Text(
                            "Locked — AI will not fill or overwrite this field.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    if (!pendingSuggestion.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "AI suggestion (not applied)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(pendingSuggestion, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = {
                                        draft = draft.acceptSuggestion(question)
                                        viewModel.saveTableReadDraft(project.id, draft)
                                    }) { Text("Accept") }
                                    TextButton(onClick = {
                                        draft = draft.dismissSuggestion(question)
                                        viewModel.saveTableReadDraft(project.id, draft)
                                    }) { Text("Dismiss") }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { index = safeIndex - 1 }, enabled = safeIndex > 0) { Text("Previous") }
                        if (safeIndex < questions.lastIndex) {
                            TextButton(onClick = { index = safeIndex + 1 }) {
                                Text(if (draft.answers[question].isNullOrBlank()) "Skip" else "Next")
                            }
                        }
                        if (!more && draft.mode == TableReadMode.QUICK && safeIndex == questions.lastIndex) {
                            TextButton(onClick = { more = true; index = safeIndex + 1 }) { Text("Ask more") }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (aiLoading) {
                            TextButton(onClick = {
                                viewModel.cancelTableReadAiAssist()
                                aiLoading = false
                            }) { Text("Stop AI") }
                        } else {
                            TextButton(
                                enabled = !saving,
                                onClick = {
                                    aiLoading = true
                                    error = ""
                                    viewModel.requestTableReadAiAssist(project.id, draft) { result ->
                                        aiLoading = false
                                        result.onSuccess { updated ->
                                            draft = updated
                                        }.onFailure { err ->
                                            error = err.localizedMessage ?: "AI suggestion request failed. Your draft is intact."
                                        }
                                    }
                                }
                            ) { Text("Ask AI for suggestions") }
                        }
                    }

                    if (draft.aiSuggestions.isNotEmpty()) {
                        Text(
                            "${draft.aiSuggestions.size} pending AI suggestion(s) — unaccepted suggestions are never saved.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text("Your draft is saved as you type.", style = MaterialTheme.typography.bodySmall)
                } else {
                    if (targetCardId != null) {
                        if (existingCard == null) {
                            Text("Target card was deleted. Return to the interview or choose another card.")
                        } else if (changedFields.isEmpty()) {
                            Text("No field changes yet. Edit an answer or accept an AI suggestion before applying.")
                        } else {
                            Text(
                                "All unrelated card fields (portrait, alternate greetings, linked lore, extensions) are preserved untouched.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            changedFields.forEach { (field, pair) ->
                                val checked = field in approvedFields
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            approvedFields = if (checked) approvedFields - field else approvedFields + field
                                        }
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            approvedFields = if (isChecked) approvedFields + field else approvedFields - field
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(field.label, style = MaterialTheme.typography.labelLarge)
                                        Text(
                                            "Before: ${pair.first.ifBlank { "(blank)" }.take(120)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            "After: ${pair.second.ifBlank { "(blank)" }.take(160)}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        draft.answers.entries.sortedBy { it.key.ordinal }
                            .filter { it.value.isNotBlank() }
                            .forEach { (field, answer) ->
                                Text(field.label, style = MaterialTheme.typography.labelLarge)
                                Text(answer)
                            }
                    }
                    val lockedBlanks = draft.lockedFields.filter { draft.answers[it].isNullOrBlank() }
                    if (lockedBlanks.isNotEmpty()) {
                        Text(
                            "Preserved blank (locked): ${lockedBlanks.joinToString { it.label }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (draft.aiSuggestions.isNotEmpty()) {
                        Text(
                            "${draft.aiSuggestions.size} unaccepted AI suggestion(s) will not be applied.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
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
                TextButton(
                    onClick = {
                        if (aiLoading) {
                            viewModel.cancelTableReadAiAssist()
                            aiLoading = false
                        }
                        error = ""
                        reviewRevision = project.revision
                    },
                    enabled = if (targetCardId != null) existingCard != null && changedFields.isNotEmpty() else nameReady
                ) {
                    Text("Review")
                }
            } else {
                val canCommit = if (targetCardId != null) {
                    !saving && review == project.revision && existingCard != null && approvedFields.any { it in changedFields }
                } else {
                    !saving && review == project.revision
                }
                TextButton(
                    enabled = canCommit,
                    onClick = {
                        saving = true
                        error = ""
                        viewModel.commitTableReadCard(
                            base = ProjectReviewBase(project.id, review),
                            draft = draft,
                            approvedFields = if (targetCardId != null) approvedFields else null
                        ) { saved ->
                            saving = false
                            if (saved) closeDialog()
                            else {
                                error = "Save could not be confirmed. Your draft is available to retry."
                                reviewRevision = null
                            }
                        }
                    }
                ) {
                    Text(
                        when {
                            saving -> "Saving…"
                            targetCardId != null -> "Apply approved edits"
                            else -> "Create card"
                        }
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !saving,
                onClick = { if (review == null) closeDialog() else reviewRevision = null }
            ) { Text(if (review == null) "Close" else "Edit answers") }
        }
    )
}

@Composable
internal fun LorebookTableReadDialog(project: UniverseProject, viewModel: LoreMasterViewModel, onClose: () -> Unit) {
    var draft by remember(project.id) { mutableStateOf(viewModel.loadLorebookTableReadDraft(project.id)) }
    var more by rememberSaveable(project.id) { mutableStateOf(draft.mode == TableReadMode.DEEP) }
    val questions = if (more || draft.mode == TableReadMode.DEEP) {
        LorebookTableReadQuestion.entries
    } else {
        LorebookTableReadQuestion.entries.take(6)
    }
    var index by rememberSaveable(project.id) {
        mutableStateOf(questions.indexOfFirst { it !in draft.answers }.coerceAtLeast(0))
    }
    var reviewRevision by rememberSaveable(project.id) { mutableStateOf<Long?>(null) }
    var saving by remember { mutableStateOf(false) }
    var aiLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val safeIndex = index.coerceIn(questions.indices)
    val question = questions[safeIndex]
    val isLocked = question in draft.lockedFields
    val pendingSuggestion = draft.aiSuggestions[question]
    val review = reviewRevision
    val handoff = draft.toForgeHandoff()
    var approval by remember(project.id, reviewRevision) {
        mutableStateOf(handoff?.defaultApproval() ?: LorebookTableReadApproval())
    }
    val approvedHandoff = handoff?.filterApproved(approval)

    fun closeDialog() {
        if (aiLoading) {
            viewModel.cancelLorebookTableReadAiAssist()
            aiLoading = false
        }
        onClose()
    }

    AlertDialog(
        onDismissRequest = { if (!saving) closeDialog() },
        title = { Text(if (review == null) "Lorebook Table Read" else "Review lorebook brief") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (review == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TableReadMode.entries.forEach { mode ->
                            FilterChip(
                                selected = draft.mode == mode,
                                onClick = {
                                    draft = draft.copy(mode = mode)
                                    if (mode == TableReadMode.DEEP) more = true
                                    viewModel.saveLorebookTableReadDraft(project.id, draft)
                                },
                                label = { Text(mode.label) }
                            )
                        }
                        FilterChip(
                            selected = isLocked,
                            onClick = {
                                draft = draft.toggleLock(question)
                                viewModel.saveLorebookTableReadDraft(project.id, draft)
                            },
                            label = { Text(if (isLocked) "Locked" else "Lock field") }
                        )
                    }

                    Text(question.prompt)
                    if (draft.lastFollowUpQuestion.isNotBlank()) {
                        Text(
                            "Follow-up idea: ${draft.lastFollowUpQuestion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    OutlinedTextField(
                        value = draft.answers[question].orEmpty(),
                        onValueChange = { value ->
                            draft = draft.copy(
                                answers = draft.answers + (question to value),
                                aiSuggestions = draft.aiSuggestions - question
                            )
                            viewModel.saveLorebookTableReadDraft(project.id, draft)
                        },
                        label = { Text(question.label) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = if (question == LorebookTableReadQuestion.PREMISE) 2 else 3
                    )

                    if (isLocked) {
                        Text(
                            "Locked — AI will not fill or overwrite this field.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    if (!pendingSuggestion.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "AI suggestion (not applied)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(pendingSuggestion, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = {
                                        draft = draft.acceptSuggestion(question)
                                        viewModel.saveLorebookTableReadDraft(project.id, draft)
                                    }) { Text("Accept") }
                                    TextButton(onClick = {
                                        draft = draft.dismissSuggestion(question)
                                        viewModel.saveLorebookTableReadDraft(project.id, draft)
                                    }) { Text("Dismiss") }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { index = safeIndex - 1 }, enabled = safeIndex > 0) { Text("Previous") }
                        if (safeIndex < questions.lastIndex) {
                            TextButton(onClick = { index = safeIndex + 1 }) {
                                Text(if (draft.answers[question].isNullOrBlank()) "Skip" else "Next")
                            }
                        }
                        if (!more && draft.mode == TableReadMode.QUICK && safeIndex == questions.lastIndex) {
                            TextButton(onClick = { more = true; index = safeIndex + 1 }) { Text("Ask more") }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (aiLoading) {
                            TextButton(onClick = {
                                viewModel.cancelLorebookTableReadAiAssist()
                                aiLoading = false
                            }) { Text("Stop AI") }
                        } else {
                            TextButton(
                                enabled = !saving,
                                onClick = {
                                    aiLoading = true
                                    error = ""
                                    viewModel.requestLorebookTableReadAiAssist(project.id, draft) { result ->
                                        aiLoading = false
                                        result.onSuccess { updated ->
                                            draft = updated
                                        }.onFailure { err ->
                                            error = err.localizedMessage ?: "AI suggestion request failed. Your draft is intact."
                                        }
                                    }
                                }
                            ) { Text("Ask AI for suggestions") }
                        }
                    }

                    if (draft.aiSuggestions.isNotEmpty()) {
                        Text(
                            "${draft.aiSuggestions.size} pending AI suggestion(s) — unaccepted suggestions are never sent to Forge.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text("Your draft is saved as you type.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(
                        "Choose which items to send to Forge as a draft. No lorebook entries or canon changes are applied until you review in Forge.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (handoff != null && handoff.premiseSummary.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { approval = approval.copy(includePremise = !approval.includePremise) }
                        ) {
                            Checkbox(
                                checked = approval.includePremise,
                                onCheckedChange = { approval = approval.copy(includePremise = it) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Premise & setting context", style = MaterialTheme.typography.labelLarge)
                                Text(handoff.premiseSummary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (handoff != null && handoff.hardRules.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { approval = approval.copy(includeWorldRules = !approval.includeWorldRules) }
                        ) {
                            Checkbox(
                                checked = approval.includeWorldRules,
                                onCheckedChange = { approval = approval.copy(includeWorldRules = it) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("World rules", style = MaterialTheme.typography.labelLarge)
                                Text(handoff.hardRules, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (handoff != null && handoff.vibes.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { approval = approval.copy(includeToneAndAvoid = !approval.includeToneAndAvoid) }
                        ) {
                            Checkbox(
                                checked = approval.includeToneAndAvoid,
                                onCheckedChange = { approval = approval.copy(includeToneAndAvoid = it) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tone & avoid", style = MaterialTheme.typography.labelLarge)
                                Text(handoff.vibes, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (handoff != null && handoff.pillars.isNotEmpty()) {
                        Text("Story Pillars (${approval.approvedPillarIds.size}/${handoff.pillars.size})", style = MaterialTheme.typography.labelLarge)
                        handoff.pillars.forEach { pillar ->
                            val checked = pillar.id in approval.approvedPillarIds
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val next = if (checked) approval.approvedPillarIds - pillar.id else approval.approvedPillarIds + pillar.id
                                        approval = approval.copy(approvedPillarIds = next)
                                    }
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        val next = if (isChecked) approval.approvedPillarIds + pillar.id else approval.approvedPillarIds - pillar.id
                                        approval = approval.copy(approvedPillarIds = next)
                                    }
                                )
                                Text(pillar.title, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    if (handoff != null && handoff.starterIdeas.isNotEmpty()) {
                        Text("Starter Ideas (${approval.approvedStarterIdeas.size}/${handoff.starterIdeas.size})", style = MaterialTheme.typography.labelLarge)
                        handoff.starterIdeas.forEach { idea ->
                            val checked = idea in approval.approvedStarterIdeas
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val next = if (checked) approval.approvedStarterIdeas - idea else approval.approvedStarterIdeas + idea
                                        approval = approval.copy(approvedStarterIdeas = next)
                                    }
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        val next = if (isChecked) approval.approvedStarterIdeas + idea else approval.approvedStarterIdeas - idea
                                        approval = approval.copy(approvedStarterIdeas = next)
                                    }
                                )
                                Text(idea, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    val lockedBlanks = draft.lockedFields.filter { draft.answers[it].isNullOrBlank() }
                    if (lockedBlanks.isNotEmpty()) {
                        Text(
                            "Preserved blank (locked): ${lockedBlanks.joinToString { it.label }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (draft.aiSuggestions.isNotEmpty()) {
                        Text(
                            "${draft.aiSuggestions.size} unaccepted AI suggestion(s) will not be sent to Forge.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (review != project.revision && !saving) {
                        Text("This world changed. Return to the interview and reopen the review before sending to Forge.")
                    }
                }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            if (review == null) {
                TextButton(
                    onClick = {
                        if (aiLoading) {
                            viewModel.cancelLorebookTableReadAiAssist()
                            aiLoading = false
                        }
                        error = ""
                        reviewRevision = project.revision
                    },
                    enabled = handoff != null
                ) {
                    Text("Review")
                }
            } else {
                TextButton(
                    enabled = !saving && review == project.revision && approvedHandoff != null,
                    onClick = {
                        saving = true
                        error = ""
                        viewModel.commitLorebookTableReadToForge(ProjectReviewBase(project.id, review), draft, approval) { saved ->
                            saving = false
                            if (saved) closeDialog()
                            else {
                                error = "Forge handoff could not be confirmed. Your draft is available to retry."
                                reviewRevision = null
                            }
                        }
                    }
                ) { Text(if (saving) "Sending…" else "Send approved to Forge") }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !saving,
                onClick = { if (review == null) closeDialog() else reviewRevision = null }
            ) { Text(if (review == null) "Close" else "Edit answers") }
        }
    )
}
