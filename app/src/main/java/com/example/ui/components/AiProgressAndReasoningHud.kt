package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.AiReasoningTelemetry
import com.example.model.AiPhaseStep
import com.example.model.AiTaskProgress
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoreMasterThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Animated multi-phase segmented progress bar with flowing sheen shimmer and glowing active node.
 * Automatically adapts to any number of phases (1, 2, 3, 4+).
 */
@Composable
fun MultiPhaseProgressBar(
    progress: AiTaskProgress?,
    isStreaming: Boolean,
    showLabels: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LoreMasterThemeTokens.colors
    val steps = remember(progress) {
        if (progress != null && progress.phaseSteps.isNotEmpty()) {
            progress.phaseSteps
        } else {
            listOf(AiPhaseStep(label = "Working", completed = false, active = isStreaming))
        }
    }
    val totalPhases = steps.size.coerceAtLeast(1)
    val isPaused = progress?.isPaused == true
    val overallFraction = (progress?.progressFraction ?: if (isStreaming) 0.35f else 1f).coerceIn(0f, 1f)

    val infiniteTransition = rememberInfiniteTransition(label = "phase_sheen")
    val sheenOffset by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1750, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen_offset"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    val activeColor = when {
        isPaused -> palette.accentBrass
        isStreaming -> palette.accentSage
        overallFraction >= 0.999f -> palette.accentSage
        else -> palette.accentCopper
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showLabels && steps.size > 1) {
            val useScroll = steps.size > 5
            val stepperRowModifier = if (useScroll) {
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 6.dp)
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            }
            Row(
                modifier = stepperRowModifier,
                verticalAlignment = Alignment.CenterVertically
            ) {
                steps.forEachIndexed { idx, step ->
                    val nodeColor = when {
                        step.completed -> palette.accentSage
                        step.active && !isPaused -> palette.accentCopper
                        step.active && isPaused -> palette.accentBrass
                        else -> palette.borderStrong
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = if (useScroll) Modifier.width(64.dp).padding(horizontal = 2.dp) else Modifier.padding(horizontal = 2.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(nodeColor.copy(alpha = if (step.active || step.completed) 0.2f else 0.08f))
                                .borderIfActive(nodeColor, if (step.active) glowPulse else 1f)
                        ) {
                            if (step.completed) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = palette.accentSage,
                                    modifier = Modifier.size(12.dp)
                                )
                            } else {
                                Text(
                                    text = "${idx + 1}",
                                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                                    color = if (step.active) nodeColor else palette.textMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = step.label,
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                            color = if (step.active) palette.textPrimary else if (step.completed) palette.accentSage else palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (idx < steps.lastIndex) {
                        val connectorColor = if (step.completed) palette.accentSage else palette.borderSubtle
                        Box(
                            modifier = if (useScroll) {
                                Modifier
                                    .width(16.dp)
                                    .padding(bottom = 14.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(connectorColor.copy(alpha = if (step.completed) 0.85f else 0.5f))
                            } else {
                                Modifier
                                    .weight(1f)
                                    .padding(bottom = 14.dp, start = 4.dp, end = 4.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(connectorColor.copy(alpha = if (step.completed) 0.85f else 0.5f))
                            }
                        )
                    }
                }
            }
        } else if (!showLabels && steps.size in 2..6) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                steps.forEachIndexed { idx, step ->
                    val nodeColor = when {
                        step.completed -> palette.accentSage
                        step.active && !isPaused -> palette.accentCopper
                        step.active && isPaused -> palette.accentBrass
                        else -> palette.borderStrong
                    }
                    val pillText = when {
                        step.completed -> "✓ ${idx + 1}"
                        step.active -> "${idx + 1} · ${step.label}"
                        else -> "${idx + 1}"
                    }
                    Surface(
                        color = nodeColor.copy(alpha = if (step.active) 0.18f else if (step.completed) 0.14f else 0.08f),
                        shape = RoundedCornerShape(6.dp),
                        border = if (step.active) {
                            BorderStroke(1.dp, nodeColor.copy(alpha = 0.65f * glowPulse))
                        } else {
                            BorderStroke(0.5.dp, palette.borderSubtle.copy(alpha = 0.45f))
                        },
                        modifier = Modifier.weight(if (step.active) 1.8f else 0.85f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (step.active) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(nodeColor.copy(alpha = if (isPaused) 0.9f else glowPulse))
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = pillText,
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                fontWeight = if (step.active || step.completed) FontWeight.Bold else FontWeight.Medium,
                                color = if (step.active) palette.textPrimary else if (step.completed) palette.accentSage else palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else if (!showLabels && steps.size > 6) {
            val activeIdx = steps.indexOfFirst { it.active }.takeIf { it >= 0 }
                ?: steps.indexOfFirst { !it.completed }.takeIf { it >= 0 }
                ?: steps.lastIndex
            val activeStep = steps[activeIdx]
            val completedCount = steps.count { it.completed }
            val nodeColor = if (isPaused) palette.accentBrass else palette.accentCopper
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = nodeColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, nodeColor.copy(alpha = 0.65f * glowPulse))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(nodeColor.copy(alpha = if (isPaused) 0.9f else glowPulse))
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Phase ${activeIdx + 1}/${steps.size} · ${activeStep.label}",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = "$completedCount/${steps.size} done",
                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                    fontWeight = FontWeight.Bold,
                    color = if (completedCount > 0) palette.accentSage else palette.textMuted
                )
            }
        }

        // Segmented glowing tracks
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (totalPhases > 1) 4.dp else 0.dp)
        ) {
            val perPhase = 1f / totalPhases.toFloat()
            steps.forEachIndexed { idx, step ->
                val rawFill = when {
                    step.completed -> 1f
                    else -> ((overallFraction - idx * perPhase) / perPhase).coerceIn(
                        if (step.active && isStreaming) 0.16f else 0f,
                        1f
                    )
                }
                val animatedFill by animateFloatAsState(
                    targetValue = rawFill,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "seg_fill_$idx"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (showLabels) 5.dp else 4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(palette.bgCanvas.copy(alpha = 0.85f))
                ) {
                    if (animatedFill > 0f) {
                        val fillColor = when {
                            step.completed -> palette.accentSage
                            isPaused -> palette.accentBrass
                            else -> activeColor
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedFill)
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    if (step.active && isStreaming && !isPaused) {
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                fillColor.copy(alpha = 0.72f),
                                                Color.White.copy(alpha = 0.88f * glowPulse),
                                                fillColor
                                            ),
                                            startX = (sheenOffset - 0.35f) * 320f,
                                            endX = (sheenOffset + 0.35f) * 320f
                                        )
                                    } else {
                                        Brush.horizontalGradient(listOf(fillColor, fillColor))
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}

private fun Modifier.borderIfActive(color: Color, alpha: Float): Modifier =
    this.background(color.copy(alpha = 0.08f * alpha), CircleShape)

private data class ThoughtBlock(
    val tag: String,
    val body: String,
    val isFlag: Boolean,
    val isLatest: Boolean
)

private fun parseThoughtBlocks(raw: String): List<ThoughtBlock> {
    val normalized = raw.trim()
    if (normalized.isEmpty()) return emptyList()
    val chunks = normalized.split(Regex("(?m)^---\\s*|\\n\\n+"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    val pieces = if (chunks.size == 1 && normalized.length > 260) {
        normalized.split(Regex("(?<=\\.)\\s+(?=[A-Z#\\[])"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    } else chunks
    return pieces.mapIndexed { idx, chunk ->
        val headerMatch = Regex("^(Batch\\s*\\d+[^-\\n]*)\\s*---\\s*(.*)$", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)).find(chunk)
        val tag = headerMatch?.groupValues?.get(1)?.trim()?.uppercase()
            ?: if (idx == pieces.lastIndex) "LIVE" else "STEP ${idx + 1}"
        val body = (headerMatch?.groupValues?.get(2)?.trim()?.ifBlank { chunk } ?: chunk)
        val isFlag = body.contains("flag", ignoreCase = true) ||
            body.contains("contradict", ignoreCase = true) ||
            body.contains("broad", ignoreCase = true) ||
            body.contains("missing", ignoreCase = true)
        ThoughtBlock(tag = tag, body = body, isFlag = isFlag, isLatest = idx == pieces.lastIndex)
    }
}

private fun highlightEntryUids(text: String, chipColor: Color): AnnotatedString = buildAnnotatedString {
    append(text)
    Regex("#\\d+").findAll(text).forEach { match ->
        addStyle(
            style = SpanStyle(
                color = chipColor,
                fontWeight = FontWeight.SemiBold,
                fontFamily = JetBrainsMonoFontFamily
            ),
            start = match.range.first,
            end = match.range.last + 1
        )
    }
}

/**
 * Overhauled reasoning viewer with:
 * - Structured Thought Cards OR Raw text toggle
 * - Free manual scroll (auto-follow automatically pauses when user scrolls up!)
 * - Soft top/bottom fade masks & "↓ Latest" snap-back pill
 * - Animated checkmark Copy button with haptic feedback
 */
@Composable
fun ReasoningThoughtViewer(
    reasoningText: String,
    textScale: Float,
    autoFollowDefault: Boolean,
    showRaw: Boolean,
    onToggleRaw: () -> Unit,
    isStreaming: Boolean,
    maxHeightDp: Int? = 180,
    modifier: Modifier = Modifier
) {
    val palette = LoreMasterThemeTokens.colors
    val clipboardManager = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    var autoFollow by remember(autoFollowDefault) { mutableStateOf(autoFollowDefault) }
    var copied by remember { mutableStateOf(false) }

    val scaledSize = (13.2f * textScale).sp
    val scaledLineHeight = (scaledSize.value * 1.48f).sp

    // Pause auto-follow whenever the user scrolls up manually
    LaunchedEffect(scrollState.value, scrollState.maxValue) {
        if (scrollState.isScrollInProgress) {
            val nearBottom = scrollState.value >= (scrollState.maxValue - 36).coerceAtLeast(0)
            autoFollow = nearBottom
        }
    }

    // Only auto-scroll if autoFollow is active
    LaunchedEffect(reasoningText.length) {
        if (autoFollow && isStreaming && !scrollState.isScrollInProgress) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1400)
            copied = false
        }
    }

    val thoughts = remember(reasoningText, showRaw) {
        if (showRaw) emptyList() else parseThoughtBlocks(reasoningText)
    }

    val cursorAlpha by rememberInfiniteTransition(label = "cursor_blink").animateFloat(
        initialValue = 1f,
        targetValue = 0.1f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "cursor_alpha"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        val viewerBoxModifier = if (maxHeightDp != null) {
            Modifier.fillMaxWidth().heightIn(min = 56.dp, max = maxHeightDp.dp)
        } else {
            Modifier.fillMaxWidth().weight(1f)
        }
        Box(
            modifier = viewerBoxModifier.background(Color(0xFF0A0D13))
        ) {
            val contentModifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 36.dp)

            if (reasoningText.isBlank()) {
                Box(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    Text(
                        text = if (isStreaming) "Waiting for reasoning tokens…" else "No reasoning trace recorded for this run.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = palette.textMuted
                    )
                }
            } else if (showRaw) {
                SelectionContainer {
                    Text(
                        text = reasoningText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = scaledSize,
                            lineHeight = scaledLineHeight
                        ),
                        color = palette.textSecondary,
                        modifier = contentModifier
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = contentModifier
                ) {
                    thoughts.forEach { block ->
                        val cardBg = when {
                            block.isLatest && isStreaming -> Color(0xFF132024)
                            block.isFlag -> Color(0xFF211C15)
                            else -> Color(0xFF121722)
                        }
                        val cardBorder = when {
                            block.isLatest && isStreaming -> palette.accentSage.copy(alpha = 0.42f)
                            block.isFlag -> palette.accentBrass.copy(alpha = 0.4f)
                            else -> Color(0xFF222A3C)
                        }
                        val tagColor = when {
                            block.isFlag -> palette.accentBrass
                            block.isLatest && isStreaming -> palette.accentSage
                            else -> palette.accentCopper
                        }
                        Surface(
                            color = cardBg,
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)) {
                                Text(
                                    text = block.tag,
                                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                                    color = tagColor
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                SelectionContainer {
                                    Text(
                                        text = highlightEntryUids(block.body, palette.accentCopper),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = scaledSize,
                                            lineHeight = scaledLineHeight
                                        ),
                                        color = if (block.isLatest && isStreaming) palette.textPrimary else palette.textSecondary
                                    )
                                }
                                if (block.isLatest && isStreaming) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(width = 6.dp, height = 11.dp)
                                            .background(palette.accentSage.copy(alpha = cursorAlpha), RoundedCornerShape(1.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Soft top & bottom fade masks
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(Color(0xFF0A0D13), Color.Transparent)))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF0A0D13))))
            )

            // Jump-to-latest pill when user paused auto-follow
            androidx.compose.animation.AnimatedVisibility(
                visible = !autoFollow && reasoningText.isNotBlank(),
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            ) {
                Surface(
                    color = palette.accentSageSoft,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, palette.accentSage.copy(alpha = 0.5f)),
                    modifier = Modifier.clickable {
                        autoFollow = true
                        scope.launch { scrollState.animateScrollTo(scrollState.maxValue) }
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = palette.accentSage, modifier = Modifier.size(12.dp))
                        Text("Latest", style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp), color = palette.accentSage)
                    }
                }
            }
        }

        // Control footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface1)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (autoFollow) "FOLLOW: ON" else "FOLLOW: PAUSED",
                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                color = if (autoFollow) palette.accentSage else palette.accentBrass
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = if (showRaw) palette.accentCopperSoft else palette.surface2,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (showRaw) palette.accentCopper.copy(alpha = 0.5f) else palette.borderStrong),
                    modifier = Modifier.clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleRaw()
                    }
                ) {
                    Text(
                        text = if (showRaw) "Cards" else "Raw",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                        color = if (showRaw) palette.accentCopper else palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    color = if (copied) palette.accentSageSoft else palette.surface2,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (copied) palette.accentSage.copy(alpha = 0.5f) else palette.borderStrong),
                    modifier = Modifier
                        .clickable(enabled = reasoningText.isNotBlank()) {
                            clipboardManager.setText(AnnotatedString(reasoningText))
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            copied = true
                        }
                        .testTag("copy_reasoning_hud_button")
                ) {
                    AnimatedContent(targetState = copied, label = "copy_morph") { isDone ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = if (isDone) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = "Copy reasoning",
                                tint = if (isDone) palette.accentSage else palette.textSecondary,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = if (isDone) "Copied" else "Copy",
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                                color = if (isDone) palette.accentSage else palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Default-collapsed 2-line precision instrument telemetry bar.
 * Shows live tokens, elapsed time, phase/entry range, %, [⤢] Full Console icon, and [■]/[▶] Stop & Save / Resume.
 * Tapping smoothly unfolds the inline ReasoningThoughtViewer.
 */
@Composable
fun DockedTelemetryBar(
    telemetry: AiReasoningTelemetry,
    progress: AiTaskProgress?,
    textScale: Float,
    defaultCollapsed: Boolean,
    autoFollowDefault: Boolean,
    onOpenFullConsole: () -> Unit,
    onStopOrResume: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LoreMasterThemeTokens.colors
    var expanded by remember(defaultCollapsed) { mutableStateOf(!defaultCollapsed) }
    var showRaw by remember { mutableStateOf(false) }
    val isPaused = progress?.isPaused == true
    val isStreaming = telemetry.isGenerating && !isPaused

    // Chunk heartbeat pulse
    var pulseBump by remember { mutableStateOf(false) }
    LaunchedEffect(telemetry.chunksReceived) {
        if (telemetry.chunksReceived > 0 && isStreaming) {
            pulseBump = true
            delay(160)
            pulseBump = false
        }
    }
    val dotScale by animateFloatAsState(
        targetValue = if (pulseBump) 1.55f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "dot_scale"
    )

    // Elapsed seconds timer
    var elapsedSec by remember(telemetry.startedAtEpochMs, isStreaming) { mutableStateOf(0) }
    LaunchedEffect(telemetry.startedAtEpochMs, isStreaming) {
        if (isStreaming && telemetry.startedAtEpochMs > 0L) {
            while (true) {
                elapsedSec = ((System.currentTimeMillis() - telemetry.startedAtEpochMs) / 1000L).toInt().coerceAtLeast(0)
                delay(500L)
            }
        }
    }

    val estTokens = (telemetry.reasoningText.length + telemetry.outputPreview.length) / 4
    val tokPerSec = if (elapsedSec > 0) (estTokens / elapsedSec).coerceAtLeast(1) else 0
    val elapsedText = "%d:%02d".format(elapsedSec / 60, elapsedSec % 60)

    val line1Title = when {
        isPaused -> "PAUSED · ${progress?.resumeLabel?.ifBlank { progress.title } ?: "Saved"}"
        progress != null && progress.rangeLabel.isNotBlank() -> "${progress.title.uppercase()} · ${progress.rangeLabel}"
        telemetry.taskTitle.isNotBlank() -> telemetry.taskTitle.uppercase()
        else -> "AI READY"
    }
    val pctLabel = when {
        isPaused -> "SAVED"
        progress != null && progress.progressFraction > 0f -> "${(progress.progressFraction * 100).toInt()}%"
        isStreaming -> "LIVE"
        else -> "DONE"
    }
    val line2Text = buildString {
        if (estTokens > 0) append("$estTokens tok · ")
        if (tokPerSec > 0 && isStreaming) append("$tokPerSec tok/s · ")
        if (elapsedSec > 0 || isStreaming) append("$elapsedText · ")
        if (progress != null && progress.foundCountLabel.isNotBlank()) {
            append(progress.foundCountLabel)
        } else {
            append(if (expanded) "Tap to collapse" else "Tap to peek reasoning")
        }
    }.trimEnd(' ', '·')

    val borderColor = when {
        isPaused -> palette.accentBrass.copy(alpha = 0.55f)
        isStreaming -> palette.accentSage.copy(alpha = 0.45f)
        else -> palette.borderStrong
    }

    Surface(
        color = palette.bgCanvas,
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(start = 10.dp, end = 8.dp, top = 7.dp, bottom = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .scale(dotScale)
                        .clip(CircleShape)
                        .background(
                            when {
                                isPaused -> palette.accentBrass
                                isStreaming -> palette.accentSage
                                else -> palette.accentCopper
                            }
                        )
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = line1Title,
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = pctLabel,
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (isPaused) palette.accentBrass else palette.accentSage
                        )
                    }
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = line2Text.ifBlank { telemetry.activeModelBadge },
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // [⤢] Full Reasoning Console icon
                Surface(
                    color = palette.surface2,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier
                        .size(27.dp)
                        .clickable(onClick = onOpenFullConsole)
                        .testTag("open_full_reasoning_console_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.OpenInFull,
                            contentDescription = "Open full reasoning console",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                // [■] Stop & Save / [▶] Resume icon
                if (isStreaming || isPaused) {
                    Surface(
                        color = if (isPaused) palette.accentBrassSoft else palette.semanticDangerSoft,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (isPaused) palette.accentBrass.copy(alpha = 0.5f) else palette.semanticDanger.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(27.dp)
                            .clickable(onClick = onStopOrResume)
                            .testTag("telemetry_stop_resume_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Stop,
                                contentDescription = if (isPaused) "Resume saved progress" else "Stop and save progress",
                                tint = if (isPaused) palette.accentBrass else palette.semanticDanger,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            MultiPhaseProgressBar(
                progress = progress,
                isStreaming = isStreaming,
                showLabels = false
            )

            AnimatedVisibility(visible = expanded) {
                ReasoningThoughtViewer(
                    reasoningText = telemetry.thinkingStreamText,
                    textScale = textScale,
                    autoFollowDefault = autoFollowDefault,
                    showRaw = showRaw,
                    onToggleRaw = { showRaw = !showRaw },
                    isStreaming = isStreaming,
                    maxHeightDp = 172
                )
            }
        }
    }
}

/**
 * Full-screen spiced-up Reasoning Console with dynamic milestone phase stepper,
 * 3-tile telemetry strip, Cards / Raw toggle, free scroll, Copy, and Stop & Save / Resume.
 */
@Composable
fun FullReasoningConsoleDialog(
    telemetry: AiReasoningTelemetry,
    progress: AiTaskProgress?,
    textScale: Float,
    autoFollowDefault: Boolean,
    onDismiss: () -> Unit,
    onStopOrResume: () -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    var showRaw by remember { mutableStateOf(false) }
    val isPaused = progress?.isPaused == true
    val isStreaming = telemetry.isGenerating && !isPaused
    val estTokens = (telemetry.reasoningText.length + telemetry.outputPreview.length) / 4
    var elapsedSec by remember(telemetry.startedAtEpochMs, isStreaming) { mutableStateOf(0) }
    LaunchedEffect(telemetry.startedAtEpochMs, isStreaming) {
        if (isStreaming && telemetry.startedAtEpochMs > 0L) {
            while (true) {
                elapsedSec = ((System.currentTimeMillis() - telemetry.startedAtEpochMs) / 1000L).toInt().coerceAtLeast(0)
                delay(500L)
            }
        }
    }
    val tokPerSec = if (elapsedSec > 0) (estTokens / elapsedSec).coerceAtLeast(1) else 0
    val elapsedText = "%d:%02d".format(elapsedSec / 60, elapsedSec % 60)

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
                .padding(top = 12.dp, bottom = 8.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface1)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reasoning Console",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = progress?.rangeLabel?.ifBlank { progress.title } ?: telemetry.taskTitle.ifBlank { telemetry.activeModelBadge },
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                            color = if (isPaused) palette.accentBrass else palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = palette.surface2,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.borderStrong),
                        modifier = Modifier
                            .size(34.dp)
                            .clickable(onClick = onDismiss)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Multi-phase milestone stepper & 3-tile stats
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MultiPhaseProgressBar(
                        progress = progress,
                        isStreaming = isStreaming,
                        showLabels = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TelemetryStatTile("TOKENS", "$estTokens", Modifier.weight(1f))
                        TelemetryStatTile("SPEED", if (tokPerSec > 0) "$tokPerSec/s" else "—", Modifier.weight(1f))
                        TelemetryStatTile("ELAPSED", elapsedText, Modifier.weight(1f))
                    }
                }

                // Main trace viewer
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    ReasoningThoughtViewer(
                        reasoningText = telemetry.thinkingStreamText,
                        textScale = textScale,
                        autoFollowDefault = autoFollowDefault,
                        showRaw = showRaw,
                        onToggleRaw = { showRaw = !showRaw },
                        isStreaming = isStreaming,
                        maxHeightDp = null
                    )
                }

                // Footer controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface1)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isStreaming || isPaused) {
                        Button(
                            onClick = onStopOrResume,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPaused) palette.accentCopper else palette.semanticDangerSoft,
                                contentColor = if (isPaused) palette.inkPrimary else palette.semanticDanger
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isPaused) "Resume Checkpoint" else "Stop & Save", fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.borderStrong),
                        modifier = Modifier.weight(if (isStreaming || isPaused) 0.7f else 1f)
                    ) {
                        Text("Minimize", color = palette.textPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LoreMasterThemeTokens.colors
    Surface(
        color = palette.surface1,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, palette.borderSubtle),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(label, style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp), color = palette.textMuted)
            Text(value, style = InstrumentTypeScale.MonoCode.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold), color = palette.textPrimary)
        }
    }
}
