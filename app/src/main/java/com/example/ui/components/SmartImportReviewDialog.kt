package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.ImportConflictStrategy
import com.example.model.PendingSmartImportPreview
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.LoreMasterThemeTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartImportReviewDialog(
    preview: PendingSmartImportPreview,
    onDismiss: () -> Unit,
    onImportAsNewWorld: () -> Unit,
    onConfirmMerge: (
        entryStrategies: Map<Int, ImportConflictStrategy>,
        cardStrategy: ImportConflictStrategy,
        defaultStrategy: ImportConflictStrategy
    ) -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    var defaultStrategy by remember(preview) { mutableStateOf(ImportConflictStrategy.KEEP_BOTH) }
    var cardStrategy by remember(preview) { mutableStateOf(ImportConflictStrategy.KEEP_BOTH) }
    val entryStrategies = remember(preview) { mutableStateMapOf<Int, ImportConflictStrategy>() }
    val totalEntries = (preview.importedLorebook?.entries?.size ?: 0)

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
                .padding(horizontal = 12.dp, vertical = 14.dp)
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
                        Icon(Icons.Default.FileUpload, contentDescription = null, tint = palette.accentCopper, modifier = Modifier.size(20.dp))
                        Column {
                            Text(
                                text = "Smart Import Review",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = preview.fileName,
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    // Summary card
                    Surface(
                        color = palette.surface1,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "DETECTED CONTENTS → ${preview.targetWorldName} (rev ${preview.baseRevision})",
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                                color = palette.accentCopper
                            )
                            Text(
                                text = "$totalEntries lorebook entries (${preview.cleanEntryCount} new, ${preview.entryConflicts.size} conflicts)" +
                                    (preview.importedCard?.let { " · Card: '${it.name}'" + if (preview.hasEmbeddedPortrait) " + portrait" else "" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "A safety checkpoint is saved automatically before merging so you can Undo or roll back anytime.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            OutlinedButton(
                                onClick = onImportAsNewWorld,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Import as New World Instead", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    if (preview.entryConflicts.isNotEmpty() || preview.cardConflict != null) {
                        Text(
                            text = "Default conflict handling",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                            color = palette.textSecondary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ImportConflictStrategy.values().forEach { strategy ->
                                FilterChip(
                                    selected = defaultStrategy == strategy,
                                    onClick = { defaultStrategy = strategy },
                                    label = { Text(strategy.label) }
                                )
                            }
                        }
                    }

                    preview.cardConflict?.let { cardConflict ->
                        Surface(
                            color = palette.surface1,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.accentBrass.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Card conflict: '${cardConflict.matchedExistingName}'",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = cardConflict.matchReason,
                                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                    color = palette.accentBrass
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ImportConflictStrategy.values().forEach { strategy ->
                                        FilterChip(
                                            selected = cardStrategy == strategy,
                                            onClick = { cardStrategy = strategy },
                                            label = { Text(strategy.label) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (preview.entryConflicts.isNotEmpty()) {
                        Text(
                            text = "Entry conflicts (${preview.entryConflicts.size})",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                            color = palette.accentBrass
                        )
                        preview.entryConflicts.take(25).forEach { conflict ->
                            val chosen = entryStrategies[conflict.importedIndex] ?: defaultStrategy
                            Surface(
                                color = palette.surface1,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, palette.borderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${conflict.matchedExistingTitle} (existing #${conflict.matchedExistingUid})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = conflict.matchReason,
                                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                        color = palette.textMuted
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ImportConflictStrategy.values().forEach { strategy ->
                                            FilterChip(
                                                selected = chosen == strategy,
                                                onClick = { entryStrategies[conflict.importedIndex] = strategy },
                                                label = { Text(strategy.label) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (preview.entryConflicts.size > 25) {
                            Text(
                                text = "…and ${preview.entryConflicts.size - 25} more conflict(s) using '${defaultStrategy.label}'.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                }

                // Footer
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = { onConfirmMerge(entryStrategies.toMap(), cardStrategy, defaultStrategy) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentCopper,
                            contentColor = palette.inkPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Confirm Merge", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
