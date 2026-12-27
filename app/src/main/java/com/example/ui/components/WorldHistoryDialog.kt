package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.LorebookAndCardCodec
import com.example.model.UniverseProject
import com.example.model.WorldCheckpoint
import com.example.model.WorldCheckpointDiff
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.LoreMasterThemeTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorldHistoryDialog(
    currentProject: UniverseProject,
    checkpoints: List<WorldCheckpoint>,
    onDismiss: () -> Unit,
    onCreateCheckpoint: (String) -> Unit,
    onRestoreRevision: (String) -> Unit,
    onRestoreAsCopy: (String) -> Unit,
    onRestoreSingleEntry: (checkpointId: String, entryUid: Int) -> Unit = { _, _ -> },
    onDeleteCheckpoint: (String) -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    var labelInput by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var includeCheckpointsInBackup by remember { mutableStateOf(false) }
    var backupCopiedNotice by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = palette.bgCanvas,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = palette.accentCopper,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "World History & Checkpoints",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${currentProject.name} · ${checkpoints.size} saved (max 15)",
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                                color = palette.textMuted
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                    }
                }

                // Quick-save row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = { labelInput = it },
                        placeholder = { Text("Label (e.g., Before Act 2 rewrite)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onCreateCheckpoint(labelInput.trim())
                            labelInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentCopper,
                            contentColor = palette.inkPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("world_history_save_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }

                // Optional portable backup row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { includeCheckpointsInBackup = !includeCheckpointsInBackup }
                    ) {
                        Checkbox(
                            checked = includeCheckpointsInBackup,
                            onCheckedChange = { includeCheckpointsInBackup = it }
                        )
                        Text(
                            text = "Include checkpoints in backup",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val json = LorebookAndCardCodec.exportPortableBackupJson(
                                project = currentProject,
                                checkpoints = checkpoints,
                                includeCheckpoints = includeCheckpointsInBackup
                            )
                            clipboard.setText(AnnotatedString(json))
                            backupCopiedNotice = true
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (backupCopiedNotice) "Copied!" else "Copy Backup", style = MaterialTheme.typography.labelSmall)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Checkpoint list
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    if (checkpoints.isEmpty()) {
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
                                    text = "No checkpoints saved yet",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Save a checkpoint before big rewrites, audits, or merges so you can compare and roll back anytime.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    } else {
                        checkpoints.forEach { cp ->
                            val isExpanded = expandedId == cp.id
                            val diff = remember(cp.id, currentProject.revision) {
                                if (!isExpanded) null
                                else runCatching {
                                    WorldCheckpointDiff.compare(
                                        current = currentProject,
                                        snapshot = LorebookAndCardCodec.deserializeProject(cp.snapshotJson)
                                    )
                                }.getOrNull()
                            }

                            Surface(
                                color = palette.surface1,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isExpanded) palette.accentCopper.copy(alpha = 0.65f) else palette.borderStrong
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedId = if (isExpanded) null else cp.id }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = cp.label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            color = if (cp.origin == "AUTO_BEFORE_RESTORE") palette.accentBrassSoft else palette.bgCanvas,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (cp.origin == "AUTO_BEFORE_RESTORE") "Auto" else cp.origin,
                                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                                color = if (cp.origin == "AUTO_BEFORE_RESTORE") palette.accentBrass else palette.accentSage,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "rev ${cp.revision} · ${cp.entryCount} entries · ${cp.cardCount} cards · ${cp.timelineCount} timeline · ${dateFormat.format(Date(cp.createdAt))}",
                                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                                        color = palette.textMuted
                                    )

                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(top = 4.dp)
                                        ) {
                                            if (diff == null) {
                                                Text(
                                                    text = "Could not compute diff for this snapshot.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.semanticDanger
                                                )
                                            } else if (!diff.hasChanges) {
                                                Text(
                                                    text = "Matches your current world state.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.accentSage
                                                )
                                            } else {
                                                Surface(
                                                    color = palette.bgCanvas,
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(1.dp, palette.borderSubtle),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = "Changes since this checkpoint:",
                                                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                                            color = palette.textSecondary
                                                        )
                                                        if (diff.addedEntryTitles.isNotEmpty()) {
                                                            Text(
                                                                text = "+${diff.addedEntryTitles.size} added: ${diff.addedEntryTitles.take(4).joinToString(", ")}",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = palette.accentSage
                                                            )
                                                        }
                                                        if (diff.removedEntryTitles.isNotEmpty()) {
                                                            Text(
                                                                text = "-${diff.removedEntryTitles.size} removed: ${diff.removedEntryTitles.take(4).joinToString(", ")}",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = palette.semanticDanger
                                                            )
                                                        }
                                                        if (diff.modifiedEntryTitles.isNotEmpty()) {
                                                            Text(
                                                                text = "~${diff.modifiedEntryTitles.size} modified: ${diff.modifiedEntryTitles.take(4).joinToString(", ")}",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = palette.accentBrass
                                                            )
                                                        }
                                                        if (diff.cardDelta != 0 || diff.timelineDelta != 0) {
                                                            val parts = buildList {
                                                                if (diff.cardDelta != 0) add("cards ${if (diff.cardDelta > 0) "+" else ""}${diff.cardDelta}")
                                                                if (diff.timelineDelta != 0) add("timeline ${if (diff.timelineDelta > 0) "+" else ""}${diff.timelineDelta}")
                                                            }
                                                            Text(
                                                                text = parts.joinToString(" · "),
                                                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                                                                color = palette.textMuted
                                                            )
                                                        }
                                                        if (diff.removedEntries.isNotEmpty() || diff.modifiedSnapshots.isNotEmpty()) {
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            Text(
                                                                text = "Quick recover single entry:",
                                                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                                                color = palette.textMuted
                                                            )
                                                            FlowRow(
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                diff.removedEntries.take(8).forEach { deleted ->
                                                                    OutlinedButton(
                                                                        onClick = {
                                                                            onRestoreSingleEntry(cp.id, deleted.uid)
                                                                            onDismiss()
                                                                        },
                                                                        shape = RoundedCornerShape(8.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = "Restore #${deleted.uid} ${deleted.comment.take(16)}",
                                                                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                                                            color = palette.accentSage
                                                                        )
                                                                    }
                                                                }
                                                                diff.modifiedSnapshots.take(8).forEach { oldEntry ->
                                                                    OutlinedButton(
                                                                        onClick = {
                                                                            onRestoreSingleEntry(cp.id, oldEntry.uid)
                                                                            onDismiss()
                                                                        },
                                                                        shape = RoundedCornerShape(8.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = "Revert #${oldEntry.uid} ${oldEntry.comment.take(16)}",
                                                                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                                                            color = palette.accentBrass
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        onRestoreRevision(cp.id)
                                                        onDismiss()
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = palette.accentCopper,
                                                        contentColor = palette.inkPrimary
                                                    ),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Restore Revision", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        onRestoreAsCopy(cp.id)
                                                        onDismiss()
                                                    },
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Restore as Copy", style = MaterialTheme.typography.labelMedium)
                                                }
                                                IconButton(onClick = { onDeleteCheckpoint(cp.id) }) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Delete checkpoint",
                                                        tint = palette.semanticDanger,
                                                        modifier = Modifier.size(18.dp)
                                                    )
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
}
