package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CanonTimelineEngine
import com.example.model.CanonTimelineEvent
import com.example.model.DeltaLorebookProposal
import com.example.model.TimelineConflictState
import com.example.model.TimelineEventKind
import com.example.model.UniverseProject
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.LoreMasterThemeTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CanonTimelineSection(
    project: UniverseProject,
    deltaProposals: List<DeltaLorebookProposal>,
    pendingTimelineSuggestions: List<CanonTimelineEvent> = emptyList(),
    chatDeltaInput: String,
    chatDeltaSourceRef: String,
    isBusy: Boolean,
    onChatDeltaInputChange: (String) -> Unit,
    onChatDeltaSourceRefChange: (String) -> Unit,
    onExtractChatDeltas: () -> Unit,
    onSuggestTimelineEvents: () -> Unit = {},
    onApproveTimelineSuggestion: (String) -> Unit = {},
    onDismissTimelineSuggestion: (String) -> Unit = {},
    onApplyDeltaProposal: (String) -> Unit,
    onSaveTimelineEvent: (CanonTimelineEvent) -> Unit,
    onDeleteTimelineEvent: (String) -> Unit,
    onMoveTimelineEvent: (String, Int) -> Unit,
    onCycleConflictState: (String) -> Unit,
    onOpenEntryInCodex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LoreMasterThemeTokens.colors
    var searchQuery by remember { mutableStateOf("") }
    var kindFilter by remember { mutableStateOf<TimelineEventKind?>(null) }
    var flaggedOnly by remember { mutableStateOf(false) }
    var showDeltaExtractor by remember { mutableStateOf(deltaProposals.isNotEmpty()) }
    var editingEvent by remember { mutableStateOf<CanonTimelineEvent?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }

    val filteredEvents = remember(project.timelineEvents, searchQuery, kindFilter, flaggedOnly) {
        CanonTimelineEngine.filterEvents(
            events = project.timelineEvents,
            query = searchQuery,
            kindFilter = kindFilter,
            flaggedOnly = flaggedOnly
        )
    }

    val entryTitleMap = remember(project.lorebook.entries) {
        project.lorebook.entries.associate { it.uid to it.comment.ifBlank { "Entry #${it.uid}" } }
    }

    val dateFormatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Collapsible Chat-to-Delta Extractor
        Surface(
            color = palette.surface1,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDeltaExtractor = !showDeltaExtractor }
                        .testTag("timeline_delta_toggle")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = palette.accentCopper,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = "Chat-to-Delta Extractor",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (deltaProposals.isNotEmpty()) {
                                    "${deltaProposals.count { !it.isApplied }} pending proposal(s) — confirm before changing canon"
                                } else {
                                    "Paste RP turns to extract lorebook updates & timeline events"
                                },
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = if (showDeltaExtractor) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = palette.textSecondary
                    )
                }

                AnimatedVisibility(visible = showDeltaExtractor) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = chatDeltaSourceRef,
                            onValueChange = onChatDeltaSourceRefChange,
                            label = { Text("Source turn / scene label (optional)") },
                            placeholder = { Text("e.g., Turn 14 · Harbour ambush") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = chatDeltaInput,
                            onValueChange = onChatDeltaInputChange,
                            label = { Text("RP chat snippet") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = onSuggestTimelineEvents,
                                enabled = !isBusy && chatDeltaInput.isNotBlank(),
                                border = BorderStroke(1.dp, palette.accentSage),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("timeline_suggest_events_button")
                            ) {
                                Text("Suggest Timeline", color = palette.accentSage, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onExtractChatDeltas,
                                enabled = !isBusy && chatDeltaInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accentCopper,
                                    contentColor = palette.inkPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("timeline_extract_deltas_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isBusy) "Analyzing..." else "Extract Deltas", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (pendingTimelineSuggestions.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "SUGGESTED TIMELINE EVENTS (${pendingTimelineSuggestions.size})",
                                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                                    color = palette.accentSage
                                )
                                pendingTimelineSuggestions.forEach { suggestion ->
                                    Surface(
                                        color = palette.bgCanvas,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, palette.accentSage.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = suggestion.title,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Surface(
                                                    color = palette.accentBrassSoft,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = suggestion.kind.label,
                                                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                                        color = palette.accentBrass,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = suggestion.summary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End), modifier = Modifier.fillMaxWidth()) {
                                                TextButton(onClick = { onDismissTimelineSuggestion(suggestion.id) }) {
                                                    Text("Dismiss", color = palette.textMuted)
                                                }
                                                Button(
                                                    onClick = { onApproveTimelineSuggestion(suggestion.id) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = palette.accentSage,
                                                        contentColor = palette.inkPrimary
                                                    ),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text("Add to Timeline", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (deltaProposals.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                deltaProposals.forEach { proposal ->
                                    Surface(
                                        color = palette.bgCanvas,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (proposal.isApplied) palette.accentSage.copy(alpha = 0.5f) else palette.borderSubtle
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = proposal.targetEntryTitle,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    color = if (proposal.isApplied) palette.accentSage.copy(alpha = 0.16f) else palette.accentBrassSoft,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = if (proposal.isApplied) "Applied" else proposal.updateType.label,
                                                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                                        color = if (proposal.isApplied) palette.accentSage else palette.accentBrass,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (proposal.changeSummary.isNotBlank()) {
                                                Text(
                                                    text = proposal.changeSummary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textSecondary
                                                )
                                            }
                                            if (!proposal.isApplied) {
                                                Row(
                                                    horizontalArrangement = Arrangement.End,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Button(
                                                        onClick = { onApplyDeltaProposal(proposal.id) },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = palette.accentSage,
                                                            contentColor = palette.inkPrimary
                                                        ),
                                                        shape = RoundedCornerShape(8.dp)
                                                    ) {
                                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Confirm & Apply", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Controls row: Search + Add Event
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                placeholder = { Text("Search timeline, source, expiry…") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    editingEvent = null
                    showEditorDialog = true
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentCopper,
                    contentColor = palette.inkPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("timeline_add_event_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add", fontWeight = FontWeight.Bold)
            }
        }

        // Filter chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            FilterChip(
                selected = kindFilter == null && !flaggedOnly,
                onClick = {
                    kindFilter = null
                    flaggedOnly = false
                },
                label = { Text("All (${project.timelineEvents.size})") }
            )
            TimelineEventKind.values().forEach { kind ->
                FilterChip(
                    selected = kindFilter == kind,
                    onClick = { kindFilter = if (kindFilter == kind) null else kind },
                    label = { Text(kind.label) }
                )
            }
            FilterChip(
                selected = flaggedOnly,
                onClick = { flaggedOnly = !flaggedOnly },
                label = { Text("Conflicts / Expiry") }
            )
        }

        // Timeline event list
        if (filteredEvents.isEmpty()) {
            Surface(
                color = palette.surface1,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        text = if (project.timelineEvents.isEmpty()) "No Canon Timeline events yet" else "No matching events",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Add story beats manually or extract updates from an RP chat log above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        } else {
            filteredEvents.forEachIndexed { idx, event ->
                val conflictColor = when (event.conflictState) {
                    TimelineConflictState.CLEAR -> palette.accentSage
                    TimelineConflictState.CONFLICT -> palette.semanticDanger
                    TimelineConflictState.EXPIRED -> palette.accentBrass
                }
                Surface(
                    color = palette.surface1,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (event.conflictState == TimelineConflictState.CONFLICT) palette.semanticDanger.copy(alpha = 0.55f)
                        else palette.borderStrong
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = palette.bgCanvas,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, palette.borderSubtle)
                            ) {
                                Text(
                                    text = "#${event.sequenceOrder + 1}",
                                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = palette.accentCopper,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (event.storyTimeLabel.isNotBlank()) {
                                Surface(
                                    color = palette.accentBrassSoft,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = event.storyTimeLabel,
                                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                                        color = palette.accentBrass,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Surface(
                                color = conflictColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.5.dp, conflictColor.copy(alpha = 0.5f)),
                                modifier = Modifier.clickable { onCycleConflictState(event.id) }
                            ) {
                                Text(
                                    text = event.conflictState.label,
                                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = conflictColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        if (event.summary.isNotBlank()) {
                            Text(
                                text = event.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(color = palette.bgCanvas, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = event.kind.label,
                                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Surface(color = palette.bgCanvas, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = if (event.isInferred) "Inferred" else "Authored",
                                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                    color = if (event.isInferred) palette.accentBrass else palette.accentSage,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (event.sourceTurnRef.isNotBlank()) {
                                Surface(color = palette.bgCanvas, shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        text = "Src: ${event.sourceTurnRef}",
                                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                        color = palette.textMuted,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (event.expiresAfterStoryLabel.isNotBlank()) {
                                Surface(color = palette.accentBrassSoft, shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        text = "Expires: ${event.expiresAfterStoryLabel}",
                                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                        color = palette.accentBrass,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        if (event.conflictNote.isNotBlank()) {
                            Text(
                                text = "Note: ${event.conflictNote}",
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                                color = palette.semanticDanger
                            )
                        }

                        if (event.involvedEntryUids.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                event.involvedEntryUids.forEach { uid ->
                                    val label = entryTitleMap[uid] ?: "Entry #$uid"
                                    Surface(
                                        color = palette.bgCanvas,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(0.5.dp, palette.accentCopper.copy(alpha = 0.45f)),
                                        modifier = Modifier.clickable { onOpenEntryInCodex(uid) }
                                    ) {
                                        Text(
                                            text = "#$uid · ${label.take(26)}",
                                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                                            color = palette.accentCopper,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Edited ${dateFormatter.format(Date(event.updatedAt))}",
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                color = palette.textMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(
                                    onClick = { onMoveTimelineEvent(event.id, -1) },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move earlier", modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { onMoveTimelineEvent(event.id, 1) },
                                    enabled = idx < filteredEvents.lastIndex,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move later", modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        editingEvent = event
                                        showEditorDialog = true
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit event", modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { onDeleteTimelineEvent(event.id) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete event",
                                        tint = palette.semanticDanger,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        TimelineEventEditorDialog(
            initial = editingEvent,
            onDismiss = { showEditorDialog = false },
            onSave = { saved ->
                onSaveTimelineEvent(saved)
                showEditorDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimelineEventEditorDialog(
    initial: CanonTimelineEvent?,
    onDismiss: () -> Unit,
    onSave: (CanonTimelineEvent) -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var storyTime by remember(initial) { mutableStateOf(initial?.storyTimeLabel.orEmpty()) }
    var summary by remember(initial) { mutableStateOf(initial?.summary.orEmpty()) }
    var kind by remember(initial) { mutableStateOf(initial?.kind ?: TimelineEventKind.EVENT) }
    var sourceRef by remember(initial) { mutableStateOf(initial?.sourceTurnRef.orEmpty()) }
    var expiresAfter by remember(initial) { mutableStateOf(initial?.expiresAfterStoryLabel.orEmpty()) }
    var conflictState by remember(initial) { mutableStateOf(initial?.conflictState ?: TimelineConflictState.CLEAR) }
    var conflictNote by remember(initial) { mutableStateOf(initial?.conflictNote.orEmpty()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = palette.bgCanvas,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (initial == null) "New Timeline Event" else "Edit Timeline Event",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Event title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = storyTime,
                    onValueChange = { storyTime = it },
                    label = { Text("Story time (e.g., Day 3 · Dusk)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("What happened / canon fact") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Kind", style = InstrumentTypeScale.MonoBadge, color = palette.textMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TimelineEventKind.values().forEach { item ->
                        FilterChip(
                            selected = kind == item,
                            onClick = { kind = item },
                            label = { Text(item.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = sourceRef,
                    onValueChange = { sourceRef = it },
                    label = { Text("Source turn / scene reference") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = expiresAfter,
                    onValueChange = { expiresAfter = it },
                    label = { Text("Expires after (optional, e.g., Until Act 2)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Status", style = InstrumentTypeScale.MonoBadge, color = palette.textMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TimelineConflictState.values().forEach { item ->
                        FilterChip(
                            selected = conflictState == item,
                            onClick = { conflictState = item },
                            label = { Text(item.label) }
                        )
                    }
                }
                if (conflictState != TimelineConflictState.CLEAR) {
                    OutlinedTextField(
                        value = conflictNote,
                        onValueChange = { conflictNote = it },
                        label = { Text("Conflict / expiry note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            val base = initial ?: CanonTimelineEvent(title = title.trim(), summary = summary.trim())
                            onSave(
                                base.copy(
                                    title = title.trim(),
                                    summary = summary.trim(),
                                    storyTimeLabel = storyTime.trim(),
                                    kind = kind,
                                    sourceTurnRef = sourceRef.trim(),
                                    expiresAfterStoryLabel = expiresAfter.trim(),
                                    conflictState = conflictState,
                                    conflictNote = conflictNote.trim()
                                )
                            )
                        },
                        enabled = title.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentCopper,
                            contentColor = palette.inkPrimary
                        )
                    ) {
                        Text("Save Event", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
