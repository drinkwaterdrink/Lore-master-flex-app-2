package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.LoreMasterThemeTokens

// ============================================================================
// LoreMaster Flex — Tactile Instrument Reusable UI Primitives
// Strictly aligned with LoreMaster_Approved_Interactive_Prototype.html
// and LoreMaster_Design_System_and_UX_Spec.md
// ============================================================================

/**
 * Signature asymmetric chamfered shape from the approved prototype:
 * border-radius: 18dp 18dp 6dp 18dp
 */
val InstrumentChamferedShape: Shape = RoundedCornerShape(
    topStart = 18.dp,
    topEnd = 18.dp,
    bottomEnd = 6.dp,
    bottomStart = 18.dp
)

fun ChamferedShape(radius: Dp = 18.dp): Shape = RoundedCornerShape(
    topStart = radius,
    topEnd = radius,
    bottomEnd = (radius / 3).coerceAtLeast(4.dp),
    bottomStart = radius
)

val InstrumentSleeveShape: Shape = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 20.dp,
    bottomEnd = 8.dp,
    bottomStart = 20.dp
)

val ManuscriptSheetShape: Shape = RoundedCornerShape(
    topStart = 22.dp,
    topEnd = 22.dp,
    bottomEnd = 18.dp,
    bottomStart = 18.dp
)

/**
 * Smoked-Indigo (Dark) / Warm-Archive (Light) Tactile Instrument Card
 * with 1dp hairline border, subtle top edge highlight, and optional asymmetric chamfer.
 */
@Composable
fun InstrumentSurfaceCard(
    modifier: Modifier = Modifier,
    chamfered: Boolean = true,
    elevated: Boolean = false,
    isSelected: Boolean = false,
    accentBorderColor: Color? = null,
    accentStripeColor: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    val shape = if (chamfered) InstrumentChamferedShape else RoundedCornerShape(16.dp)
    val bgColor = when {
        isSelected -> palette.surface2
        elevated -> palette.surface2
        else -> palette.surface1
    }
    val borderColor = accentBorderColor
        ?: if (isSelected) palette.accentCopper else palette.borderSubtle

    val cardModifier = modifier
        .clip(shape)
        .background(bgColor, shape)
        .border(BorderStroke(1.dp, borderColor), shape)
        .drawBehind {
            if (accentStripeColor != null) {
                drawRect(
                    color = accentStripeColor,
                    topLeft = Offset.Zero,
                    size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height)
                )
            }
            // Subtle 1dp top inner specular highlight
            drawLine(
                color = palette.topHighlight,
                start = Offset(12.dp.toPx(), 1.dp.toPx()),
                end = Offset(size.width - 12.dp.toPx(), 1.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
        }
        .let { base ->
            if (onClick != null) {
                base.clickable(onClick = onClick)
            } else {
                base
            }
        }
        .padding(contentPadding)

    Column(
        modifier = cardModifier,
        content = content
    )
}

/**
 * Warm Porcelain Manuscript Surface (#F2ECE0 Dark / #FDFBF6 Light)
 * with deep charcoal ink (#1C1E24) for long-form entry reading, character card editing,
 * blueprint inspection, and diff review.
 */
@Composable
fun PorcelainManuscriptSurface(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    chamfered: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    val shape = if (chamfered) InstrumentChamferedShape else ManuscriptSheetShape
    val bgColor = if (elevated) palette.paperElevated else palette.paperSurface

    val sheetModifier = modifier
        .clip(shape)
        .background(bgColor, shape)
        .border(BorderStroke(1.dp, palette.paperBorder), shape)
        .let { base ->
            if (onClick != null) {
                base.clickable(onClick = onClick)
            } else {
                base
            }
        }
        .padding(contentPadding)

    Column(
        modifier = sheetModifier,
        content = content
    )
}

@Composable
fun PorcelainManuscriptCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    chamfered: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    PorcelainManuscriptSurface(
        modifier = modifier.fillMaxWidth(),
        elevated = elevated,
        chamfered = chamfered,
        onClick = onClick,
        contentPadding = contentPadding,
        content = content
    )
}

@Composable
fun PorcelainSpecimenCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    chamfered: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    PorcelainManuscriptSurface(
        modifier = modifier.fillMaxWidth(),
        elevated = elevated,
        chamfered = chamfered,
        onClick = onClick,
        contentPadding = contentPadding,
        content = content
    )
}

@Composable
fun InstrumentSectionHeader(
    eyebrow: String,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = trailing
) {
    val palette = LoreMasterThemeTokens.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = eyebrow.uppercase(),
                style = InstrumentTypeScale.MonoBadge,
                color = palette.accentCopper
            )
            Text(
                text = title,
                style = InstrumentTypeScale.ScreenHeader,
                color = palette.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = InstrumentTypeScale.BodyUi,
                    color = palette.textSecondary
                )
            }
        }
        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingContent()
        }
    }
}

/**
 * Tactile Project Sleeve Card used in 01 Vault and 02 Desk Hero.
 * Features left spine accent bar, asymmetric bottom-right chamfer, and warm subtle gradient.
 */
@Composable
fun TactileProjectSleeve(
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    spineColor: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    val effectiveSpine = spineColor ?: if (isActive) palette.accentCopper else palette.accentSage
    val borderColor = if (isActive) palette.accentCopper.copy(alpha = 0.55f) else palette.borderStrong

    Box(
        modifier = modifier
            .clip(InstrumentSleeveShape)
            .background(
                brush = Brush.linearGradient(
                    colors = if (isActive) {
                        listOf(
                            palette.surface2,
                            palette.surface1
                        )
                    } else {
                        listOf(
                            palette.surface1,
                            palette.bgShell
                        )
                    }
                ),
                shape = InstrumentSleeveShape
            )
            .border(BorderStroke(1.dp, borderColor), InstrumentSleeveShape)
            .drawBehind {
                // Left spine rule
                drawRect(
                    color = effectiveSpine,
                    topLeft = Offset.Zero,
                    size = androidx.compose.ui.geometry.Size(4.dp.toPx(), size.height)
                )
                // Top specular line
                drawLine(
                    color = palette.topHighlight,
                    start = Offset(8.dp.toPx(), 1.dp.toPx()),
                    end = Offset(size.width - 12.dp.toPx(), 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .let { base ->
                if (onClick != null) base.clickable(onClick = onClick) else base
            }
            .padding(contentPadding)
    ) {
        Column(content = content)
    }
}

/**
 * State Semantics Badge for Lorebook Activation & Audit Severity:
 * - CONSTANT -> Warm Brass
 * - SELECTIVE -> Muted Eucalyptus
 * - VECTOR -> Oxidized Copper
 * - DISABLED -> Muted Stone
 * - CRITICAL / DANGER -> Crimson Rust
 */
enum class InstrumentBadgeTone {
    COPPER,
    SAGE,
    BRASS,
    DANGER,
    INFO,
    MUTED,
    INK_ON_PAPER
}

enum class StateSemanticsKind(val tone: InstrumentBadgeTone) {
    CONSTANT(InstrumentBadgeTone.BRASS),
    SELECTIVE(InstrumentBadgeTone.SAGE),
    VECTOR(InstrumentBadgeTone.COPPER),
    DISABLED(InstrumentBadgeTone.MUTED),
    READY(InstrumentBadgeTone.SAGE),
    ATTENTION(InstrumentBadgeTone.COPPER),
    WARN(InstrumentBadgeTone.BRASS),
    ALERT(InstrumentBadgeTone.DANGER)
}

@Composable
fun StateSemanticsBadge(
    label: String,
    tone: InstrumentBadgeTone,
    modifier: Modifier = Modifier
) {
    val palette = LoreMasterThemeTokens.colors
    val (bgColor, textColor, borderColor) = when (tone) {
        InstrumentBadgeTone.COPPER -> Triple(
            palette.accentCopperSoft,
            palette.accentCopper,
            palette.accentCopper.copy(alpha = 0.35f)
        )
        InstrumentBadgeTone.SAGE -> Triple(
            palette.accentSageSoft,
            palette.accentSage,
            palette.accentSage.copy(alpha = 0.35f)
        )
        InstrumentBadgeTone.BRASS -> Triple(
            palette.accentBrassSoft,
            palette.accentBrass,
            palette.accentBrass.copy(alpha = 0.35f)
        )
        InstrumentBadgeTone.DANGER -> Triple(
            palette.semanticDangerSoft,
            palette.semanticDanger,
            palette.semanticDanger.copy(alpha = 0.4f)
        )
        InstrumentBadgeTone.INFO -> Triple(
            palette.semanticInfo.copy(alpha = 0.16f),
            palette.semanticInfo,
            palette.semanticInfo.copy(alpha = 0.35f)
        )
        InstrumentBadgeTone.MUTED -> Triple(
            palette.surface2,
            palette.textMuted,
            palette.borderSubtle
        )
        InstrumentBadgeTone.INK_ON_PAPER -> Triple(
            palette.paperMuted,
            palette.inkSecondary,
            palette.paperBorder
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.uppercase(),
            style = InstrumentTypeScale.MonoBadge,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun StateSemanticsBadge(
    label: String,
    kind: StateSemanticsKind,
    modifier: Modifier = Modifier
) {
    StateSemanticsBadge(
        label = label,
        tone = kind.tone,
        modifier = modifier
    )
}

/**
 * Tactile Monospace Trigger Key / Macro Chip
 */
@Composable
fun TriggerKeyChip(
    text: String,
    modifier: Modifier = Modifier,
    isSecondaryKey: Boolean = false,
    onPaperSurface: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val palette = LoreMasterThemeTokens.colors
    val bgColor = when {
        onPaperSurface && isSecondaryKey -> palette.accentSage.copy(alpha = 0.18f)
        onPaperSurface -> palette.paperMuted
        isSecondaryKey -> palette.accentSageSoft
        else -> palette.surface2
    }
    val borderColor = when {
        onPaperSurface -> palette.paperBorder
        isSecondaryKey -> palette.accentSage.copy(alpha = 0.35f)
        else -> palette.borderSubtle
    }
    val textColor = when {
        onPaperSurface -> palette.inkPrimary
        isSecondaryKey -> palette.accentSage
        else -> palette.textSecondary
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(6.dp))
            .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = InstrumentTypeScale.MonoBadge,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Segmented Switcher for Station Modes:
 * - Codex: Entries | Cards
 * - Editor: Writing | Activation | Connections
 * - AI Forge: New Lorebook | Expand Existing
 * - Trace: Map | Audit
 */
@Composable
fun <T> InstrumentSegmentedControl(
    options: List<T>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    labelProvider: (T) -> String,
    modifier: Modifier = Modifier,
    onPaperSurface: Boolean = false,
    testTagPrefix: String = "seg"
) {
    val palette = LoreMasterThemeTokens.colors
    val containerBg = if (onPaperSurface) palette.paperMuted else palette.surface1
    val containerBorder = if (onPaperSurface) palette.paperBorder else palette.borderSubtle

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(containerBg)
            .border(BorderStroke(1.dp, containerBorder), RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { option ->
            val isSelected = option == selectedOption
            val itemBg by animateColorAsState(
                targetValue = when {
                    isSelected && onPaperSurface -> palette.inkPrimary
                    isSelected -> palette.accentCopper
                    else -> Color.Transparent
                },
                label = "segBg"
            )
            val itemText by animateColorAsState(
                targetValue = when {
                    isSelected && onPaperSurface -> palette.paperElevated
                    isSelected -> palette.inkPrimary
                    onPaperSurface -> palette.inkSecondary
                    else -> palette.textSecondary
                },
                label = "segText"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(itemBg)
                    .clickable { onOptionSelected(option) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("${testTagPrefix}_${labelProvider(option).lowercase().replace(" ", "_")}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelProvider(option),
                    style = InstrumentTypeScale.CaptionLabel.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = itemText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Progressive Disclosure Accordion so every advanced SillyTavern V2/V3 & CHARX parameter
 * stays 100% accessible without cluttering the primary surface.
 */
@Composable
fun ProgressiveDisclosureAccordion(
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onPaperSurface: Boolean = false,
    testTag: String = "accordion",
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "accordionChevron"
    )

    val containerBg = if (onPaperSurface) palette.paperMuted.copy(alpha = 0.55f) else palette.surface1
    val borderColor = if (onPaperSurface) palette.paperBorder else palette.borderSubtle
    val titleColor = if (onPaperSurface) palette.inkPrimary else palette.textPrimary
    val subColor = if (onPaperSurface) palette.inkSecondary else palette.textSecondary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerBg)
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = InstrumentTypeScale.SectionTitle,
                        color = titleColor
                    )
                    if (!badgeText.isNullOrBlank()) {
                        StateSemanticsBadge(
                            label = badgeText,
                            tone = if (onPaperSurface) InstrumentBadgeTone.INK_ON_PAPER else InstrumentBadgeTone.COPPER
                        )
                    }
                }
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = InstrumentTypeScale.CaptionLabel,
                        color = subColor
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = subColor,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(rotation)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
    }
}

/**
 * Self-stateful overload of ProgressiveDisclosureAccordion for convenient inline usage.
 */
@Composable
fun ProgressiveDisclosureAccordion(
    title: String,
    subtitle: String? = null,
    summary: String? = null,
    badgeText: String? = summary,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier,
    onPaperSurface: Boolean = false,
    testTag: String = "accordion",
    content: @Composable ColumnScope.() -> Unit
) {
    var isExpanded = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(initiallyExpanded) }
    ProgressiveDisclosureAccordion(
        title = title,
        subtitle = subtitle,
        badgeText = badgeText,
        expanded = isExpanded.value,
        onToggle = { isExpanded.value = !isExpanded.value },
        modifier = modifier,
        onPaperSurface = onPaperSurface,
        testTag = testTag,
        content = content
    )
}

/**
 * Compact Technical Metric Readout Pill (used on Desk 4-metric strip & Specimen headers)
 */
@Composable
fun InstrumentMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    onClick: (() -> Unit)? = null
) {
    val palette = LoreMasterThemeTokens.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base },
        color = palette.surface1,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, palette.borderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = InstrumentTypeScale.MonoMetricLarge,
                color = accentColor ?: palette.textPrimary,
                maxLines = 1
            )
            Text(
                text = label.uppercase(),
                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                color = palette.textMuted,
                maxLines = 1
            )
        }
    }
}

/**
 * Tactile Copper Primary Action Button & Secondary Surface Button
 */
@Composable
fun InstrumentActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isPrimaryCopper: Boolean = true,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val palette = LoreMasterThemeTokens.colors
    val bgColor = when {
        !enabled -> palette.surface2.copy(alpha = 0.5f)
        isPrimaryCopper -> palette.accentCopper
        else -> palette.surface2
    }
    val contentColor = when {
        !enabled -> palette.textMuted
        isPrimaryCopper -> if (palette.isDark) palette.inkPrimary else palette.paperElevated
        else -> palette.textPrimary
    }
    val borderColor = if (isPrimaryCopper) palette.accentCopperStrong else palette.borderStrong

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .let { base -> if (testTag != null) base.testTag(testTag) else base },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
            color = contentColor,
            maxLines = 1
        )
    }
}
