package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.RecursionLinterEngine
import com.example.model.IssueSeverity
import com.example.model.RecursionIssueType
import com.example.model.RecursionLinterAlert
import com.example.model.RecursionNode
import com.example.model.UniverseProject
import com.example.ui.components.ArcaneSectionCard
import com.example.ui.components.EntityTypeBadge
import com.example.ui.components.accentColor
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ArcaneViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IrisLight
import com.example.ui.theme.IrisPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminaCyan
import com.example.ui.theme.LuminaGold
import com.example.ui.theme.ObsidianAbyss
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.RoseError
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecursionGraphAndLinterSection(
    project: UniverseProject,
    alerts: List<RecursionLinterAlert>,
    onApplyFix: (RecursionLinterAlert) -> Unit,
    onInspectEntry: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val nodes by produceState<List<RecursionNode>>(
        initialValue = emptyList(),
        key1 = project.id,
        key2 = project.revision,
        key3 = project.lorebook.entries.size
    ) {
        value = withContext(Dispatchers.Default) {
            RecursionLinterEngine.buildRecursionGraph(project)
        }
    }

    var selectedNodeUid by remember { mutableStateOf<Int?>(null) }
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var panOffsetY by remember { mutableFloatStateOf(0f) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Section Header Card
        ArcaneSectionCard(
            title = "Visual Recursion Graph & Inter-Entry Linter",
            subtitle = "Inspect recursive keyword triggers, circular bombs (A ↔ B), and cascading chain reactions",
            accentColor = LuminaCyan
        ) {
            // Stats Row
            val circularCount = alerts.count { it.issueType == RecursionIssueType.CIRCULAR_BOMB }
            val cascadeCount = alerts.count { it.issueType == RecursionIssueType.DEEP_CASCADE }
            val totalEdges = nodes.sumOf { it.outgoingLinks.size }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RecursionKpiPill(
                    label = "Inter-Entry Links",
                    value = "$totalEdges",
                    sub = "${nodes.size} nodes mapped",
                    color = IrisLight,
                    modifier = Modifier.weight(1f)
                )
                RecursionKpiPill(
                    label = "Circular Bombs",
                    value = "$circularCount",
                    sub = if (circularCount == 0) "Zero Loops" else "Action Required",
                    color = if (circularCount == 0) EmeraldSuccess else RoseError,
                    modifier = Modifier.weight(1f)
                )
                RecursionKpiPill(
                    label = "Deep Cascades",
                    value = "$cascadeCount",
                    sub = if (cascadeCount == 0) "Controlled" else "3+ Hops Risk",
                    color = if (cascadeCount == 0) EmeraldSuccess else AmberWarning,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Interactive Canvas
            Surface(
                color = ObsidianAbyss,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    panOffsetX += dragAmount.x
                                    panOffsetY += dragAmount.y
                                }
                            }
                    ) {
                        val centerX = size.width / 2f + panOffsetX
                        val centerY = size.height / 2f + panOffsetY
                        val radius = minOf(size.width, size.height) * 0.38f

                        // Compute circular layout for nodes
                        val nodePositions = mutableMapOf<Int, Offset>()
                        val totalNodes = maxOf(1, nodes.size)

                        nodes.forEachIndexed { idx, node ->
                            val angle = 2.0 * Math.PI * idx / totalNodes
                            val x = centerX + (radius * cos(angle)).toFloat()
                            val y = centerY + (radius * sin(angle)).toFloat()
                            nodePositions[node.uid] = Offset(x, y)
                        }

                        // Draw Directed Edges
                        nodes.forEach { source ->
                            val start = nodePositions[source.uid] ?: return@forEach
                            source.outgoingLinks.forEach { edge ->
                                val end = nodePositions[edge.targetUid] ?: return@forEach
                                val isCircular = edge.isCircular
                                val edgeColor = when {
                                    isCircular -> RoseError
                                    edge.chainDepth >= 3 -> AmberWarning
                                    else -> IrisPrimary.copy(alpha = 0.35f)
                                }
                                val strokeWidth = if (isCircular) 2.5f else 1.2f

                                drawLine(
                                    color = edgeColor,
                                    start = start,
                                    end = end,
                                    strokeWidth = strokeWidth,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        // Draw Nodes
                        nodes.forEach { node ->
                            val pos = nodePositions[node.uid] ?: return@forEach
                            val isSelected = node.uid == selectedNodeUid
                            val nodeColor = node.templateType.accentColor()

                            // Outer halo
                            drawCircle(
                                color = if (isSelected) LuminaCyan.copy(alpha = 0.4f) else nodeColor.copy(alpha = 0.2f),
                                radius = if (isSelected) 18f else 12f,
                                center = pos
                            )
                            // Inner core
                            drawCircle(
                                color = if (node.preventRecursion) EmeraldSuccess else nodeColor,
                                radius = if (isSelected) 10f else 7f,
                                center = pos
                            )
                        }
                    }

                    // Canvas Legend Overlay
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LegendChip(label = "Circular Loop", color = RoseError)
                        LegendChip(label = "Cascading Link", color = AmberWarning)
                        LegendChip(label = "Standard Trigger", color = IrisLight)
                    }
                }
            }

            // Quick Node Selection Strip
            Spacer(modifier = Modifier.height(8.dp))
            Text("Tap to inspect node keyword dependencies:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                nodes.forEach { node ->
                    val isSelected = node.uid == selectedNodeUid
                    Surface(
                        color = if (isSelected) IrisPrimary.copy(alpha = 0.25f) else ObsidianElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isSelected) IrisLight else ObsidianBorder),
                        modifier = Modifier.clickable { selectedNodeUid = node.uid }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            EntityTypeBadge(type = node.templateType)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = node.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) IrisLight else TextPrimary,
                                maxLines = 1
                            )
                            if (node.preventRecursion) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("🔒", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Selected Node Details
            val activeNode = nodes.find { it.uid == selectedNodeUid }
            if (activeNode != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, IrisLight.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                EntityTypeBadge(type = activeNode.templateType)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(activeNode.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = { onInspectEntry(activeNode.uid) },
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("Open in Editor", style = MaterialTheme.typography.labelSmall, color = IrisLight)
                            }
                        }
                        Text(
                            text = "Triggers outgoing entries (${activeNode.outgoingLinks.size}): ${activeNode.outgoingLinks.joinToString { "${it.targetTitle} ('${it.matchedKeyword}')" }.ifBlank { "None" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "preventRecursion: ${activeNode.preventRecursion}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (activeNode.preventRecursion) EmeraldSuccess else AmberWarning
                            )
                            Text(
                                text = "excludeRecursion: ${activeNode.excludeRecursion}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // RECURSION LINTER ALERTS & 1-CLICK REPAIRS
        // ==========================================
        ArcaneSectionCard(
            title = "Recursion Linter Alerts (${alerts.size})",
            subtitle = "One-click fixes to neutralize circular bombs and prevent context explosions",
            accentColor = if (alerts.isEmpty()) EmeraldSuccess else AmberWarning
        ) {
            if (alerts.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(EmeraldSuccess.copy(alpha = 0.14f))
                        .padding(12.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Clean! No circular recursion loops or cascading bombs detected in this universe.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldSuccess
                    )
                }
            } else {
                alerts.forEach { alert ->
                    RecursionAlertCard(
                        alert = alert,
                        onApplyFix = { onApplyFix(alert) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecursionAlertCard(
    alert: RecursionLinterAlert,
    onApplyFix: () -> Unit
) {
    val borderColor = when (alert.issueType) {
        RecursionIssueType.CIRCULAR_BOMB -> RoseError
        RecursionIssueType.DEEP_CASCADE -> AmberWarning
        RecursionIssueType.UNPROTECTED_CHILD -> LuminaCyan
    }

    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = borderColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = alert.issueType.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = borderColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    color = ObsidianAbyss,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Text(
                        text = "key: '${alert.triggeringKeyword}'",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = IrisLight,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = "${alert.sourceTitle} ↔ ${alert.targetTitle}",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )

            Text(
                text = alert.description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            // 3 One-Click Quick Repair Actions Strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onApplyFix,
                    colors = ButtonDefaults.buttonColors(containerColor = borderColor),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("fix_recursion_alert_${alert.id}")
                ) {
                    Icon(
                        imageVector = when (alert.quickFixAction) {
                            "PREVENT_RECURSION" -> Icons.Default.Security
                            "WI_EXCLUDE" -> Icons.Default.Code
                            else -> Icons.Default.Tune
                        },
                        contentDescription = null,
                        tint = ObsidianAbyss,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (alert.quickFixAction) {
                            "PREVENT_RECURSION" -> "1-Tap: preventRecursion"
                            "WI_EXCLUDE" -> "1-Tap: Wrap <wi-exclude>"
                            else -> "1-Tap: Selective Logic"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianAbyss
                    )
                }
            }
        }
    }
}

@Composable
private fun RecursionKpiPill(
    label: String,
    value: String,
    sub: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun LegendChip(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}
