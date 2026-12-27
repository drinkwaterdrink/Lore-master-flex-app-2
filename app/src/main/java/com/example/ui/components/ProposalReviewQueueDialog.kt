package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Refresh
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
import com.example.model.ProposalQueueStatus
import com.example.model.QueuedProposalItem
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.LoreMasterThemeTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProposalReviewQueueDialog(
    items: List<QueuedProposalItem>,
    onDismiss: () -> Unit,
    onSync: () -> Unit,
    onSetStatus: (itemId: String, status: ProposalQueueStatus, reason: String) -> Unit,
    onRebaseConflict: (itemId: String) -> Unit,
    onApplyAccepted: () -> Unit,
    onClearFinished: () -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    var filterMode by remember { mutableStateOf("ALL") }
    var expandedId by remember { mutableStateOf<String?>(null) }

    val pendingCount = items.count { it.status == ProposalQueueStatus.PENDING }
    val acceptedCount = items.count { it.status == ProposalQueueStatus.ACCEPTED }
    val conflictCount = items.count { it.status == ProposalQueueStatus.CONFLICT || it.status == ProposalQueueStatus.FAILED }
    val finishedCount = items.count { it.status == ProposalQueueStatus.APPLIED || it.status == ProposalQueueStatus.SKIPPED }

    val visibleItems = remember(items, filterMode) {
        when (filterMode) {
            "PENDING" -> items.filter { it.status == ProposalQueueStatus.PENDING }
            "ACCEPTED" -> items.filter { it.status == ProposalQueueStatus.ACCEPTED }
            "CONFLICT" -> items.filter { it.status == ProposalQueueStatus.CONFLICT || it.status == ProposalQueueStatus.FAILED }
            "APPLIED" -> items.filter { it.status == ProposalQueueStatus.APPLIED }
            "SKIPPED" -> items.filter { it.status == ProposalQueueStatus.SKIPPED }
            else -> items
        }
    }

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
                            imageVector = Icons.Default.PlaylistAddCheck,
                            contentDescription = null,
                            tint = palette.accentCopper,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Unified Review Queue",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "$pendingCount pending · $acceptedCount accepted · $conflictCount blocked",
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                                color = palette.textMuted
                            )
                        }
                    }
                    IconButton(onClick = onSync) {
                        Icon(Icons.Default.Refresh, contentDescription = "Sync proposals", tint = palette.accentCopper)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                    }
                }

                // Filter row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                ) {
                    FilterChip(selected = filterMode == "ALL", onClick = { filterMode = "ALL" }, label = { Text("All (${items.size})") })
                    FilterChip(selected = filterMode == "PENDING", onClick = { filterMode = "PENDING" }, label = { Text("Pending ($pendingCount)") })
                    FilterChip(selected = filterMode == "ACCEPTED", onClick = { filterMode = "ACCEPTED" }, label = { Text("Accepted ($acceptedCount)") })
                    FilterChip(selected = filterMode == "CONFLICT", onClick = { filterMode = "CONFLICT" }, label = { Text("Conflict ($conflictCount)") })
                    FilterChip(selected = filterMode == "APPLIED", onClick = { filterMode = "APPLIED" }, label = { Text("Applied") })
                    FilterChip(selected = filterMode == "SKIPPED", onClick = { filterMode = "SKIPPED" }, label = { Text("Skipped") })
                }

                // Item list
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    if (visibleItems.isEmpty()) {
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
                                    text = if (items.isEmpty()) "Queue is empty" else "No proposals match this filter",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Tap the refresh icon above to pull active Audit, Forge, Canon Expander, and Chat-to-Delta proposals into one place.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    } else {
                        visibleItems.forEach { item ->
                            val isExpanded = expandedId == item.id
                            val statusColor = when (item.status) {
                                ProposalQueueStatus.ACCEPTED, ProposalQueueStatus.APPLIED -> palette.accentSage
                                ProposalQueueStatus.CONFLICT, ProposalQueueStatus.FAILED -> palette.semanticDanger
                                ProposalQueueStatus.SKIPPED -> palette.textMuted
                                ProposalQueueStatus.PENDING -> palette.accentCopper
                            }
                            Surface(
                                color = palette.surface1,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (item.status == ProposalQueueStatus.CONFLICT || item.status == ProposalQueueStatus.FAILED) {
                                        palette.semanticDanger.copy(alpha = 0.6f)
                                    } else if (isExpanded) {
                                        palette.accentCopper.copy(alpha = 0.65f)
                                    } else {
                                        palette.borderStrong
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedId = if (isExpanded) null else item.id }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(color = palette.bgCanvas, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = item.source.label,
                                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                                color = palette.accentCopper,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Surface(color = palette.bgCanvas, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = if (item.source.isMachineGenerated) "AI" else "Rule",
                                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                color = if (item.source.isMachineGenerated) palette.accentBrass else palette.accentSage,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Surface(color = statusColor.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = item.status.label,
                                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                color = statusColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.summary.isNotBlank()) {
                                        Text(
                                            text = item.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    if (item.errorDetail.isNotBlank()) {
                                        Surface(color = palette.dangerSoft, shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                text = item.errorDetail,
                                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                                                color = palette.semanticDanger,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (item.dismissalReason.isNotBlank()) {
                                        Text(
                                            text = "Skipped reason: ${item.dismissalReason}",
                                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                            color = palette.textMuted
                                        )
                                    }

                                    AnimatedVisibility(visible = isExpanded && (item.beforeText.isNotBlank() || item.afterText.isNotBlank())) {
                                        Surface(
                                            color = palette.bgCanvas,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, palette.borderSubtle),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (item.beforeText.isNotBlank()) {
                                                    Text("BEFORE", style = InstrumentTypeScale.MonoBadge.copy(fontSize = 8.5.sp), color = palette.semanticDanger)
                                                    Text(
                                                        text = item.beforeText.take(300) + if (item.beforeText.length > 300) "…" else "",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.textSecondary
                                                    )
                                                }
                                                if (item.afterText.isNotBlank()) {
                                                    Text("PROPOSED", style = InstrumentTypeScale.MonoBadge.copy(fontSize = 8.5.sp), color = palette.accentSage)
                                                    Text(
                                                        text = item.afterText.take(360) + if (item.afterText.length > 360) "…" else "",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.textPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (item.status != ProposalQueueStatus.APPLIED) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (item.status == ProposalQueueStatus.CONFLICT || item.status == ProposalQueueStatus.FAILED) {
                                                OutlinedButton(
                                                    onClick = { onRebaseConflict(item.id) },
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text("Rebase & Retry", style = MaterialTheme.typography.labelSmall, color = palette.accentBrass)
                                                }
                                            } else {
                                                if (item.status != ProposalQueueStatus.ACCEPTED) {
                                                    OutlinedButton(
                                                        onClick = { onSetStatus(item.id, ProposalQueueStatus.ACCEPTED, "") },
                                                        shape = RoundedCornerShape(8.dp),
                                                        border = BorderStroke(1.dp, palette.accentSage)
                                                    ) {
                                                        Icon(Icons.Default.Check, contentDescription = null, tint = palette.accentSage, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Accept", style = MaterialTheme.typography.labelSmall, color = palette.accentSage)
                                                    }
                                                }
                                                if (item.status != ProposalQueueStatus.SKIPPED) {
                                                    TextButton(onClick = { onSetStatus(item.id, ProposalQueueStatus.SKIPPED, "Keep canon") }) {
                                                        Text("Skip: Canon", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                                    }
                                                    TextButton(onClick = { onSetStatus(item.id, ProposalQueueStatus.SKIPPED, "Duplicate") }) {
                                                        Text("Duplicate", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                                    }
                                                } else {
                                                    TextButton(onClick = { onSetStatus(item.id, ProposalQueueStatus.PENDING, "") }) {
                                                        Text("Reopen", style = MaterialTheme.typography.labelSmall, color = palette.accentCopper)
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

                // Footer
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    TextButton(onClick = onClearFinished, enabled = finishedCount > 0) {
                        Text("Clear Done ($finishedCount)")
                    }
                    Button(
                        onClick = onApplyAccepted,
                        enabled = acceptedCount > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentSage,
                            contentColor = palette.inkPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Apply Accepted ($acceptedCount)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
