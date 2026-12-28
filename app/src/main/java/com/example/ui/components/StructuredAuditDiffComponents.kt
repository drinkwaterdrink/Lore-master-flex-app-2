package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.ContentDiffLine
import com.example.domain.CrossRefAndAuditEngine
import com.example.domain.DiffLineKind
import com.example.domain.FieldDiff
import com.example.domain.RecursionLinterEngine
import com.example.domain.StructuredAuditDiff
import com.example.domain.StructuredDiffEngine
import com.example.model.AuditBookHealthSummary
import com.example.model.AuditFixSafety
import com.example.model.AuditImpactTier
import com.example.model.AuditRuntimeProfile
import com.example.model.AuditSubgroup
import com.example.model.CanonIssue
import com.example.model.CrossRefMention
import com.example.model.IssueCategory
import com.example.model.RecursionIssueType
import com.example.model.RecursionLinterAlert
import com.example.model.UniverseProject
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalInstrumentColors

/**
 * Unified presentation model merging deterministic/AI [CanonIssue] and [RecursionLinterAlert]
 * so the Auditor renders a single, de-duplicated, impact-tiered queue with zero duplicate alerts.
 */
data class UnifiedAuditRow(
    val dismissKey: String,
    val title: String,
    val categoryLabel: String,
    val description: String,
    val fixSummary: String,
    val rationale: String,
    val impactTier: AuditImpactTier,
    val subgroup: AuditSubgroup,
    val fixSafety: AuditFixSafety,
    val isAiDetected: Boolean,
    val entryUidToOpen: Int? = null,
    val cardIdToOpen: String? = null,
    val canonIssue: CanonIssue? = null,
    val recursionAlert: RecursionLinterAlert? = null
)

data class StructuredReviewDialogState(
    val title: String,
    val impactTier: AuditImpactTier,
    val fixSafety: AuditFixSafety,
    val categoryLabel: String,
    val description: String,
    val fixSummary: String,
    val rationale: String,
    val diff: StructuredAuditDiff,
    val entryUidToOpen: Int? = null,
    val cardIdToOpen: String? = null,
    val onApplyFix: (() -> Unit)? = null,
    val secondaryActionLabel: String? = null,
    val onSecondaryAction: (() -> Unit)? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedAuditDashboard(
    project: UniverseProject,
    canonIssues: List<CanonIssue>,
    recursionAlerts: List<RecursionLinterAlert>,
    crossRefMentions: List<CrossRefMention>,
    auditProfile: AuditRuntimeProfile,
    includeStyleChecks: Boolean,
    auditBatchCountOverride: Int = 0,
    bookHealth: AuditBookHealthSummary?,
    dismissedKeys: Set<String>,
    canUndoAuditFix: Boolean,
    lastAuditActionLabel: String?,
    isBusy: Boolean,
    onSelectProfile: (AuditRuntimeProfile) -> Unit,
    onToggleStyleChecks: (Boolean) -> Unit,
    onAuditBatchCountChange: (Int) -> Unit = {},
    onRunAiDeepAudit: () -> Unit,
    flaggedOrSelectedCount: Int = 0,
    onRunFocusedAiAudit: () -> Unit = {},
    onSuggestOrganization: () -> Unit,
    onGreetingTest: () -> Unit,
    auditSummary: String?,
    onRetryAudit: (() -> Unit)?,
    providerLabel: String,
    onApplyAllSafeSettings: () -> Unit,
    onApplyOptimalBookSettings: () -> Unit,
    onUndoLastAuditFix: () -> Unit,
    onApplyCanonIssue: (CanonIssue) -> Unit,
    onDeleteRedundantIssue: (CanonIssue) -> Unit,
    onApplyRecursionAlert: (RecursionLinterAlert) -> Unit,
    onApplyCrossRef: (CrossRefMention) -> Unit,
    onDismissIssue: (String) -> Unit,
    onClearDismissed: () -> Unit,
    onAskAudit: (UnifiedAuditRow) -> Unit,
    onOpenEntryInCodex: (Int) -> Unit,
    onOpenCardInCodex: (String) -> Unit,
    onOpenReviewDialog: (StructuredReviewDialogState) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalInstrumentColors.current

    // Merge CanonIssues + RecursionAlerts into one de-duplicated, impact-sorted queue
    val allRows = remember(canonIssues, recursionAlerts, auditProfile, dismissedKeys) {
        val merged = mutableListOf<UnifiedAuditRow>()

        recursionAlerts.forEach { alert ->
            val dismissKey = "REC_${alert.issueType.name}_${alert.sourceUid}_${alert.targetUid}"
            if (dismissKey in dismissedKeys) return@forEach
            val isWiExclude = alert.quickFixAction == "WI_EXCLUDE"
            val tier = when (alert.issueType) {
                RecursionIssueType.CIRCULAR_BOMB, RecursionIssueType.DEEP_CASCADE -> AuditImpactTier.HIGH
                RecursionIssueType.UNPROTECTED_CHILD -> AuditImpactTier.MEDIUM
            }
            val safety = if (isWiExclude) AuditFixSafety.TEXT_EDIT else AuditFixSafety.SAFE_SETTING
            merged.add(
                UnifiedAuditRow(
                    dismissKey = dismissKey,
                    title = if (alert.sourceUid == alert.targetUid) alert.sourceTitle else "${alert.sourceTitle} → ${alert.targetTitle}",
                    categoryLabel = when (alert.issueType) {
                        RecursionIssueType.CIRCULAR_BOMB -> "Circular Loop"
                        RecursionIssueType.DEEP_CASCADE -> "3+ Hop Cascade"
                        RecursionIssueType.UNPROTECTED_CHILD -> if (isWiExclude) "Lumiverse Child Guard" else "High Fan-Out Hub"
                    },
                    description = alert.description,
                    fixSummary = when (alert.quickFixAction) {
                        "WI_EXCLUDE" -> "Wrap '${alert.triggeringKeyword}' in <wi-exclude> inside '${alert.sourceTitle}' (text edit — review first)."
                        "EXCLUDE_RECURSION" -> "Enable excludeRecursion = true on '${alert.targetTitle}'."
                        else -> "Enable preventRecursion = true on '${alert.targetTitle}'."
                    },
                    rationale = RecursionLinterEngine.explainRecursionAlertRationale(alert, auditProfile),
                    impactTier = tier,
                    subgroup = AuditSubgroup.RECURSION_SAFETY,
                    fixSafety = safety,
                    isAiDetected = false,
                    entryUidToOpen = if (isWiExclude) alert.sourceUid else alert.targetUid,
                    recursionAlert = alert
                )
            )
        }

        canonIssues.forEach { issue ->
            if (issue.stableDismissKey in dismissedKeys) return@forEach
            merged.add(
                UnifiedAuditRow(
                    dismissKey = issue.stableDismissKey,
                    title = issue.targetTitle,
                    categoryLabel = issue.category.label,
                    description = issue.description,
                    fixSummary = issue.proposedFixSummary,
                    rationale = CrossRefAndAuditEngine.explainCanonIssueRationale(issue, auditProfile),
                    impactTier = issue.impactTier,
                    subgroup = issue.subgroup,
                    fixSafety = issue.fixSafety,
                    isAiDetected = issue.isAiDetected,
                    entryUidToOpen = issue.entryUid,
                    cardIdToOpen = issue.cardId,
                    canonIssue = issue
                )
            )
        }

        merged.sortedWith(compareBy({ it.impactTier.rank }, { it.subgroup.ordinal }))
    }

    val highRows = remember(allRows) { allRows.filter { it.impactTier == AuditImpactTier.HIGH } }
    val mediumRows = remember(allRows) { allRows.filter { it.impactTier == AuditImpactTier.MEDIUM } }
    val lowRows = remember(allRows) { allRows.filter { it.impactTier == AuditImpactTier.LOW } }
    val safeSettingsCount = remember(allRows) { allRows.count { it.fixSafety == AuditFixSafety.SAFE_SETTING } }

    var selectedTierFilter by remember { mutableStateOf<AuditImpactTier?>(null) }
    var highExpanded by remember(highRows.size) { mutableStateOf(highRows.isNotEmpty()) }
    var mediumExpanded by remember(highRows.size, mediumRows.size) { mutableStateOf(highRows.isEmpty() && mediumRows.isNotEmpty()) }
    var lowExpanded by remember(includeStyleChecks) { mutableStateOf(false) }
    var crossRefExpanded by remember { mutableStateOf(false) }

    val unlinkedMentions = remember(crossRefMentions) { crossRefMentions.filter { !it.isKeywordAlreadyLinked } }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // =========================================================================
        // ZONE 1: AUDITOR CONTROL HEADER (Profile Switch + Style Toggle + Actions)
        // =========================================================================
        Surface(
            color = palette.surface1,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LOREBOOK AUDITOR",
                            style = InstrumentTypeScale.MonoBadge,
                            color = palette.accentCopper
                        )
                        Text(
                            text = "${auditProfile.label} Ruleset",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                    }
                    if (canUndoAuditFix) {
                        OutlinedButton(
                            onClick = onUndoLastAuditFix,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.accentBrass),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("audit_undo_fix_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo last audit fix",
                                tint = palette.accentBrass,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Undo",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentBrass
                            )
                        }
                    }
                }

                // Runtime Profile Segmented Switch (SillyTavern vs Lumiverse)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surface2)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AuditRuntimeProfile.entries.forEach { profile ->
                        val isSelected = profile == auditProfile
                        Surface(
                            color = if (isSelected) palette.accentCopper else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("audit_profile_${profile.id}")
                                .clickable { onSelectProfile(profile) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp, horizontal = 8.dp)
                            ) {
                                Text(
                                    text = profile.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        if (palette.isDark) palette.inkPrimary else palette.paperElevated
                                    } else {
                                        palette.textSecondary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Text(
                    text = auditProfile.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )

                HorizontalDivider(color = palette.borderSubtle)

                // Opt-In Style Checks Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Optional Style Checks",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Checks '----' dividers, [Entity:] headers, and very thin stubs. Off by default for clean imports.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                    Switch(
                        checked = includeStyleChecks,
                        onCheckedChange = onToggleStyleChecks,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = if (palette.isDark) palette.inkPrimary else palette.paperElevated,
                            checkedTrackColor = palette.accentCopper
                        ),
                        modifier = Modifier.testTag("audit_style_checks_switch")
                    )
                }

                // Adaptive / Manual Deep Audit Batch Count Slider (0 = Auto, 1..12 = Manual)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val estTotalBatches = remember(project.lorebook.entries, auditBatchCountOverride) {
                        val elig = project.lorebook.entries.filterNot { it.disable || it.isSectionDivider() }
                        com.example.ai.AuditReview.batchesAdaptive(
                            entries = elig,
                            targetTokensPerBatch = 18_000,
                            forcedBatchCount = auditBatchCountOverride,
                            maxEntriesPerBatch = 60
                        ).size
                    }
                    Text(
                        text = if (auditBatchCountOverride == 0) {
                            "Audit Batches: Auto (~$estTotalBatches)"
                        } else {
                            "Audit Batches: $auditBatchCountOverride"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        modifier = Modifier.width(136.dp)
                    )
                    Slider(
                        value = auditBatchCountOverride.toFloat(),
                        onValueChange = { onAuditBatchCountChange(kotlin.math.round(it).toInt().coerceIn(0, 12)) },
                        valueRange = 0f..12f,
                        steps = 11,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accentCopper,
                            activeTrackColor = palette.accentCopper
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("audit_batch_count_slider")
                    )
                }

                // Primary Action Buttons (Safe Settings Only + AI Deep Audit)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onApplyAllSafeSettings,
                        enabled = safeSettingsCount > 0 && !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentSage,
                            contentColor = if (palette.isDark) palette.inkPrimary else palette.paperElevated
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("repair_all_canon_issues_button")
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (safeSettingsCount > 0) "Fix Safe Settings ($safeSettingsCount)" else "Safe Settings Clean",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onRunAiDeepAudit,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.accentCopper),
                        modifier = Modifier.testTag("run_ai_deep_audit_button")
                    ) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = palette.accentCopper,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBusy) "Scanning..." else "Run AI Deep Audit",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentCopper
                        )
                    }

                    if (flaggedOrSelectedCount > 0) {
                        OutlinedButton(
                            onClick = onRunFocusedAiAudit,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.accentSage),
                            modifier = Modifier.testTag("run_focused_ai_audit_button")
                        ) {
                            Text(
                                text = "Focused AI ($flaggedOrSelectedCount)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentSage
                            )
                        }
                    }

                    if (dismissedKeys.isNotEmpty()) {
                        TextButton(
                            onClick = onClearDismissed,
                            modifier = Modifier.testTag("audit_restore_dismissed_button")
                        ) {
                            Text(
                                text = "Restore ${dismissedKeys.size} dismissed",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                Text("Deep Audit sends eligible entries and author rules to $providerLabel in multiple requests. Related entries may be compared again.",
                    style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                auditSummary?.let { Text(it, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium) }
                if (onRetryAudit != null) {
                    TextButton(onClick = onRetryAudit, enabled = !isBusy) { Text("Retry incomplete batches") }
                }
                TextButton(onClick = onGreetingTest) { Text("Test opening greeting") }
                TextButton(onClick = onSuggestOrganization, modifier = Modifier.testTag("suggest_organization")) {
                    Text("Suggest Organization")
                }

                if (lastAuditActionLabel != null && canUndoAuditFix) {
                    Text(
                        text = "Last change: $lastAuditActionLabel • Text edits & merges are always review-gated.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }
        }

        // =========================================================================
        // ZONE 2: 3 IMPACT TIER FILTER CARDS (High / Medium / Low Style)
        // =========================================================================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ImpactFilterCard(
                label = "High Impact",
                count = highRows.size,
                subtitle = "Broken / Urgent",
                accent = if (highRows.isEmpty()) palette.accentSage else palette.semanticDanger,
                selected = selectedTierFilter == AuditImpactTier.HIGH,
                onClick = {
                    selectedTierFilter = if (selectedTierFilter == AuditImpactTier.HIGH) null else AuditImpactTier.HIGH
                    highExpanded = true
                },
                modifier = Modifier.weight(1f).testTag("audit_filter_high")
            )
            ImpactFilterCard(
                label = "Medium",
                count = mediumRows.size,
                subtitle = "Tuning / Budget",
                accent = if (mediumRows.isEmpty()) palette.accentSage else palette.semanticWarning,
                selected = selectedTierFilter == AuditImpactTier.MEDIUM,
                onClick = {
                    selectedTierFilter = if (selectedTierFilter == AuditImpactTier.MEDIUM) null else AuditImpactTier.MEDIUM
                    mediumExpanded = true
                },
                modifier = Modifier.weight(1f).testTag("audit_filter_medium")
            )
            ImpactFilterCard(
                label = "Style",
                count = if (includeStyleChecks) lowRows.size else -1,
                subtitle = if (includeStyleChecks) "Optional Polish" else "Off by default",
                accent = if (!includeStyleChecks || lowRows.isEmpty()) palette.textMuted else palette.semanticInfo,
                selected = selectedTierFilter == AuditImpactTier.LOW,
                onClick = {
                    if (includeStyleChecks) {
                        selectedTierFilter = if (selectedTierFilter == AuditImpactTier.LOW) null else AuditImpactTier.LOW
                        lowExpanded = true
                    } else {
                        onToggleStyleChecks(true)
                    }
                },
                modifier = Modifier.weight(1f).testTag("audit_filter_low")
            )
        }

        // =========================================================================
        // ZONE 3: OPTIMAL LOREBOOK SETTINGS ADVISOR
        // =========================================================================
        if (bookHealth != null) {
            OptimalBookSettingsCard(
                project = project,
                bookHealth = bookHealth,
                onApplyOptimal = onApplyOptimalBookSettings,
                onPreviewOptimal = {
                    val afterProj = CrossRefAndAuditEngine.applyOptimalBookSettings(project)
                    val fields = StructuredDiffEngine.diffBookSettings(project, afterProj)
                    onOpenReviewDialog(
                        StructuredReviewDialogState(
                            title = "${project.lorebook.name.ifBlank { project.name }} — Global Settings",
                            impactTier = AuditImpactTier.MEDIUM,
                            fixSafety = AuditFixSafety.SAFE_SETTING,
                            categoryLabel = "Optimal Book Settings",
                            description = "Tunes global ${auditProfile.label} defaults (Scan Depth, Whole Words, Case Sensitivity, Budget Headroom) without touching any entry text.",
                            fixSummary = "Apply recommended global World Info settings.",
                            rationale = "Optimal SillyTavern/Lumiverse defaults prevent missed triggers, partial-word false positives, stale scan history, and constant-entry budget exhaustion.",
                            diff = StructuredAuditDiff(
                                subjectLabel = "Global Lorebook Settings",
                                fieldChanges = fields
                            ),
                            onApplyFix = onApplyOptimalBookSettings
                        )
                    )
                }
            )
        }

        // =========================================================================
        // ZONE 4: CLEAN HEALTH BANNER OR IMPACT TIER ACCORDIONS WITH SUBGROUPS
        // =========================================================================
        if (allRows.isEmpty()) {
            Surface(
                color = palette.accentSageSoft,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.accentSage.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "All clear",
                        tint = palette.accentSage,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "No ${auditProfile.shortLabel} issues detected",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Triggers, inclusion groups, recursion guards, and token settings look healthy. Run AI Deep Audit anytime for semantic canon checks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        } else {
            val showHigh = selectedTierFilter == null || selectedTierFilter == AuditImpactTier.HIGH
            val showMedium = selectedTierFilter == null || selectedTierFilter == AuditImpactTier.MEDIUM
            val showLow = includeStyleChecks && (selectedTierFilter == null || selectedTierFilter == AuditImpactTier.LOW)

            if (showHigh && highRows.isNotEmpty()) {
                ImpactTierAccordion(
                    tier = AuditImpactTier.HIGH,
                    rows = highRows,
                    accent = palette.semanticDanger,
                    expanded = highExpanded || selectedTierFilter == AuditImpactTier.HIGH,
                    onToggle = { highExpanded = !highExpanded },
                    project = project,
                    onApplyCanonIssue = onApplyCanonIssue,
                    onDeleteRedundantIssue = onDeleteRedundantIssue,
                    onApplyRecursionAlert = onApplyRecursionAlert,
                    onDismissIssue = onDismissIssue,
                    onAskAudit = onAskAudit,
                    onOpenEntryInCodex = onOpenEntryInCodex,
                    onOpenCardInCodex = onOpenCardInCodex,
                    onOpenReviewDialog = onOpenReviewDialog
                )
            }

            if (showMedium && mediumRows.isNotEmpty()) {
                ImpactTierAccordion(
                    tier = AuditImpactTier.MEDIUM,
                    rows = mediumRows,
                    accent = palette.semanticWarning,
                    expanded = mediumExpanded || selectedTierFilter == AuditImpactTier.MEDIUM,
                    onToggle = { mediumExpanded = !mediumExpanded },
                    project = project,
                    onApplyCanonIssue = onApplyCanonIssue,
                    onDeleteRedundantIssue = onDeleteRedundantIssue,
                    onApplyRecursionAlert = onApplyRecursionAlert,
                    onDismissIssue = onDismissIssue,
                    onAskAudit = onAskAudit,
                    onOpenEntryInCodex = onOpenEntryInCodex,
                    onOpenCardInCodex = onOpenCardInCodex,
                    onOpenReviewDialog = onOpenReviewDialog
                )
            }

            if (showLow && lowRows.isNotEmpty()) {
                ImpactTierAccordion(
                    tier = AuditImpactTier.LOW,
                    rows = lowRows,
                    accent = palette.semanticInfo,
                    expanded = lowExpanded || selectedTierFilter == AuditImpactTier.LOW,
                    onToggle = { lowExpanded = !lowExpanded },
                    project = project,
                    onApplyCanonIssue = onApplyCanonIssue,
                    onDeleteRedundantIssue = onDeleteRedundantIssue,
                    onApplyRecursionAlert = onApplyRecursionAlert,
                    onDismissIssue = onDismissIssue,
                    onAskAudit = onAskAudit,
                    onOpenEntryInCodex = onOpenEntryInCodex,
                    onOpenCardInCodex = onOpenCardInCodex,
                    onOpenReviewDialog = onOpenReviewDialog
                )
            }
        }

        // =========================================================================
        // OPTIONAL COLLAPSIBLE CROSS-REFERENCE SUGGESTIONS
        // =========================================================================
        if (unlinkedMentions.isNotEmpty()) {
            Surface(
                color = palette.surface1,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { crossRefExpanded = !crossRefExpanded }
                            .padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = null,
                            tint = palette.accentCopper,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cross-Reference Opportunities (${unlinkedMentions.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Optional secondary-key links and uncreated entity stubs",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                        Icon(
                            imageVector = if (crossRefExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (crossRefExpanded) "Collapse" else "Expand",
                            tint = palette.textSecondary
                        )
                    }

                    AnimatedVisibility(visible = crossRefExpanded) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                        ) {
                            HorizontalDivider(color = palette.borderSubtle)
                            unlinkedMentions.take(15).forEach { mention ->
                                val isStub = mention.targetType == "UNCREATED_ENTITY"
                                Surface(
                                    color = palette.surface2,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, palette.borderSubtle),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${mention.sourceTitle} → ${mention.targetTitle}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "\"${mention.contextSnippet}\"",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = palette.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    val diff = StructuredDiffEngine.diffForCrossRefMention(project, mention)
                                                    onOpenReviewDialog(
                                                        StructuredReviewDialogState(
                                                            title = "${mention.sourceTitle} → ${mention.targetTitle}",
                                                            impactTier = AuditImpactTier.LOW,
                                                            fixSafety = if (isStub) AuditFixSafety.TEXT_EDIT else AuditFixSafety.SAFE_SETTING,
                                                            categoryLabel = if (isStub) "Create Lore Stub" else "Cross-Link Secondary Key",
                                                            description = "Matched '${mention.matchedPhrase}' inside '${mention.sourceTitle}'.",
                                                            fixSummary = if (isStub) "Create new starter entry for '${mention.matchedPhrase}'." else "Add '${mention.matchedPhrase}' to secondary trigger keys.",
                                                            rationale = CrossRefAndAuditEngine.explainCrossRefRationale(mention),
                                                            diff = diff,
                                                            entryUidToOpen = mention.targetUidOrId.toIntOrNull() ?: mention.sourceUidOrId.toIntOrNull(),
                                                            onApplyFix = { onApplyCrossRef(mention) }
                                                        )
                                                    )
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, palette.accentCopper)
                                            ) {
                                                Icon(
                                                    imageVector = if (isStub) Icons.Default.AddCircleOutline else Icons.Default.Visibility,
                                                    contentDescription = null,
                                                    tint = palette.accentCopper,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = if (isStub) "Review New Stub" else "Review Link",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.accentCopper,
                                                    fontWeight = FontWeight.Bold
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

@Composable
private fun ImpactFilterCard(
    label: String,
    count: Int,
    subtitle: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalInstrumentColors.current
    Surface(
        color = if (selected) accent.copy(alpha = 0.16f) else palette.surface1,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else palette.borderSubtle),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (count < 0) "Off" else "$count",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OptimalBookSettingsCard(
    project: UniverseProject,
    bookHealth: AuditBookHealthSummary,
    onApplyOptimal: () -> Unit,
    onPreviewOptimal: () -> Unit
) {
    val palette = LocalInstrumentColors.current
    var expanded by remember { mutableStateOf(false) }
    val nonOptimal = bookHealth.nonOptimalCount

    Surface(
        color = palette.surface1,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (nonOptimal == 0) palette.accentSage.copy(alpha = 0.45f) else palette.accentBrass.copy(alpha = 0.55f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = if (nonOptimal == 0) Icons.Default.CheckCircle else Icons.Default.Tune,
                    contentDescription = null,
                    tint = if (nonOptimal == 0) palette.accentSage else palette.accentBrass,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (nonOptimal == 0) {
                            "Global Book Settings: Optimal"
                        } else {
                            "Global Book Settings: $nonOptimal recommendation(s)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Scan Depth ${project.lorebook.settings.scanDepth} • Constants ${bookHealth.constantPercentOfBudget}% of ${bookHealth.effectiveBudget}t cap",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = palette.textSecondary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                ) {
                    HorizontalDivider(color = palette.borderSubtle)
                    bookHealth.recommendations.forEach { rec ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = if (rec.isOptimal) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = if (rec.isOptimal) palette.accentSage else palette.semanticWarning,
                                modifier = Modifier.padding(top = 2.dp).size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = rec.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = if (rec.isOptimal) rec.currentValue else "${rec.currentValue} → ${rec.recommendedValue}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (rec.isOptimal) palette.accentSage else palette.accentBrass,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = rec.rationale,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }

                    if (nonOptimal > 0) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Button(
                                onClick = onApplyOptimal,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accentSage,
                                    contentColor = if (palette.isDark) palette.inkPrimary else palette.paperElevated
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("apply_optimal_book_settings_button")
                            ) {
                                Text("Apply Safe Defaults", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onPreviewOptimal,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.borderStrong)
                            ) {
                                Text("Preview Diff", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImpactTierAccordion(
    tier: AuditImpactTier,
    rows: List<UnifiedAuditRow>,
    accent: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    project: UniverseProject,
    onApplyCanonIssue: (CanonIssue) -> Unit,
    onDeleteRedundantIssue: (CanonIssue) -> Unit,
    onApplyRecursionAlert: (RecursionLinterAlert) -> Unit,
    onDismissIssue: (String) -> Unit,
    onAskAudit: (UnifiedAuditRow) -> Unit,
    onOpenEntryInCodex: (Int) -> Unit,
    onOpenCardInCodex: (String) -> Unit,
    onOpenReviewDialog: (StructuredReviewDialogState) -> Unit
) {
    val palette = LocalInstrumentColors.current
    val grouped = remember(rows) { rows.groupBy { it.subgroup } }

    Surface(
        color = palette.surface1,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Tier Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(14.dp)
            ) {
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = when (tier) {
                                AuditImpactTier.HIGH -> Icons.Default.ErrorOutline
                                AuditImpactTier.MEDIUM -> Icons.Default.WarningAmber
                                AuditImpactTier.LOW -> Icons.Default.Info
                            },
                            contentDescription = tier.label,
                            tint = accent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tier.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Surface(
                            color = accent.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${rows.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = tier.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = palette.textSecondary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 14.dp)
                ) {
                    HorizontalDivider(color = palette.borderSubtle)
                    grouped.forEach { (subgroup, subgroupRows) ->
                        var showAllInSubgroup by remember(subgroup, subgroupRows.size) { mutableStateOf(false) }
                        val visibleRows = if (showAllInSubgroup) subgroupRows else subgroupRows.take(6)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Subgroup header
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
                            ) {
                                Text(
                                    text = "${subgroup.label.uppercase()} (${subgroupRows.size})",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.textSecondary
                                )
                            }

                            visibleRows.forEach { row ->
                                CleanAuditIssueCard(
                                    onAskAudit = { onAskAudit(row) },
                                    row = row,
                                    accent = accent,
                                    project = project,
                                    onApplyDirect = {
                                        when {
                                            row.canonIssue != null -> onApplyCanonIssue(row.canonIssue)
                                            row.recursionAlert != null -> onApplyRecursionAlert(row.recursionAlert)
                                        }
                                    },
                                    onOpenReview = {
                                        val diff = when {
                                            row.canonIssue != null -> StructuredDiffEngine.diffForCanonIssue(project, row.canonIssue)
                                            row.recursionAlert != null -> StructuredDiffEngine.diffForRecursionAlert(project, row.recursionAlert)
                                            else -> StructuredAuditDiff(row.title)
                                        }
                                        val isRedundant = row.canonIssue?.category == IssueCategory.REDUNDANT_ENTRY ||
                                            row.canonIssue?.autoFixAction == "MERGE_REDUNDANT_ENTRIES"
                                        onOpenReviewDialog(
                                            StructuredReviewDialogState(
                                                title = row.title,
                                                impactTier = row.impactTier,
                                                fixSafety = row.fixSafety,
                                                categoryLabel = row.categoryLabel,
                                                description = row.description,
                                                fixSummary = row.fixSummary,
                                                rationale = row.rationale,
                                                diff = diff,
                                                entryUidToOpen = row.entryUidToOpen,
                                                cardIdToOpen = row.cardIdToOpen,
                                                onApplyFix = if (row.fixSafety != AuditFixSafety.ADVISORY) {
                                                    {
                                                        when {
                                                            row.canonIssue != null -> onApplyCanonIssue(row.canonIssue)
                                                            row.recursionAlert != null -> onApplyRecursionAlert(row.recursionAlert)
                                                        }
                                                    }
                                                } else null,
                                                secondaryActionLabel = if (isRedundant && row.canonIssue != null) "Delete Duplicate" else null,
                                                onSecondaryAction = if (isRedundant && row.canonIssue != null) {
                                                    { onDeleteRedundantIssue(row.canonIssue) }
                                                } else null
                                            )
                                        )
                                    },
                                    onOpenInCodex = {
                                        when {
                                            row.entryUidToOpen != null -> onOpenEntryInCodex(row.entryUidToOpen)
                                            row.cardIdToOpen != null -> onOpenCardInCodex(row.cardIdToOpen)
                                        }
                                    },
                                    onDismiss = { onDismissIssue(row.dismissKey) }
                                )
                            }

                            if (subgroupRows.size > 6 && !showAllInSubgroup) {
                                TextButton(
                                    onClick = { showAllInSubgroup = true },
                                    modifier = Modifier.align(Alignment.Start)
                                ) {
                                    Text(
                                        text = "Show ${subgroupRows.size - 6} more in ${subgroup.shortLabel}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.accentCopper,
                                        fontWeight = FontWeight.Bold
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CleanAuditIssueCard(
    onAskAudit: () -> Unit,
    row: UnifiedAuditRow,
    accent: Color,
    project: UniverseProject,
    onApplyDirect: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenInCodex: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalInstrumentColors.current
    val safetyColor = when (row.fixSafety) {
        AuditFixSafety.SAFE_SETTING -> palette.accentSage
        AuditFixSafety.TEXT_EDIT -> palette.accentCopper
        AuditFixSafety.DESTRUCTIVE -> palette.semanticDanger
        AuditFixSafety.ADVISORY -> palette.textMuted
    }
    var showInlinePreview by remember(row.dismissKey) { mutableStateOf(false) }

    Surface(
        color = palette.surface2,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, palette.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top badges + dismiss button (48.dp touch target via unsized IconButton)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = row.categoryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        color = safetyColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = row.fixSafety.shortBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = safetyColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (row.isAiDetected) {
                        Surface(
                            color = palette.semanticInfo.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "AI",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.semanticInfo,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss issue",
                        tint = palette.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = row.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = row.description,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            Text(
                text = "Fix: ${row.fixSummary}",
                style = MaterialTheme.typography.labelMedium,
                color = safetyColor
            )

            AnimatedVisibility(visible = showInlinePreview) {
                val inlineDiff = remember(project, row.dismissKey) {
                    when {
                        row.canonIssue != null -> StructuredDiffEngine.diffForCanonIssue(project, row.canonIssue)
                        row.recursionAlert != null -> StructuredDiffEngine.diffForRecursionAlert(project, row.recursionAlert)
                        else -> StructuredAuditDiff(row.title)
                    }
                }
                StructuredDiffPreviewView(
                    diff = inlineDiff,
                    whyItMatters = row.rationale,
                    compact = true
                )
            }

            // Safety-enforced action row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                when (row.fixSafety) {
                    AuditFixSafety.SAFE_SETTING -> {
                        Button(
                            onClick = onApplyDirect,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentSage,
                                contentColor = if (palette.isDark) palette.inkPrimary else palette.paperElevated
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Apply Safe Fix", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenReview,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.borderStrong)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Preview", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                        }
                    }

                    AuditFixSafety.TEXT_EDIT, AuditFixSafety.DESTRUCTIVE -> {
                        Button(
                            onClick = onOpenReview,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (row.fixSafety == AuditFixSafety.DESTRUCTIVE) palette.semanticDanger else palette.accentCopper,
                                contentColor = if (palette.isDark) palette.inkPrimary else palette.paperElevated
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Review Diff", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        if (row.entryUidToOpen != null || row.cardIdToOpen != null) {
                            OutlinedButton(
                                onClick = onOpenInCodex,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.borderStrong)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Codex", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                            }
                        }
                    }

                    AuditFixSafety.ADVISORY -> {
                        if (row.entryUidToOpen != null || row.cardIdToOpen != null) {
                            Button(
                                onClick = onOpenInCodex,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accentCopper,
                                    contentColor = if (palette.isDark) palette.inkPrimary else palette.paperElevated
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = row.entryUidToOpen?.let { "Open #$it" } ?: "Open in Codex",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            }
                        }
                    }
                }

                if (row.fixSafety == AuditFixSafety.ADVISORY && row.entryUidToOpen != null) {
                    TextButton(onClick = onAskAudit) { Text("Draft AI Fix") }
                }
                if (row.fixSafety != AuditFixSafety.ADVISORY) {
                    TextButton(onClick = { showInlinePreview = !showInlinePreview }) {
                        Text(
                            text = if (showInlinePreview) "Hide Quick Diff" else "Quick Diff",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Rebuilt Structured Diff Viewer:
 * 1. Changed-only Settings/Field deltas (clean `Before → After` badges + key chips)
 * 2. True LCS Line & Word-Level Content Diff hunks (collapsed unchanged context + Full Entry toggle)
 * Fully themed for both Light and Dark modes using [LocalInstrumentColors].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StructuredDiffPreviewView(
    diff: StructuredAuditDiff,
    whyItMatters: String? = null,
    compact: Boolean = false
) {
    val palette = LocalInstrumentColors.current
    var showFullEntry by remember(diff.subjectLabel) { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // 1. Plain-English Rationale
        if (!whyItMatters.isNullOrBlank()) {
            Surface(
                color = palette.surface1,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.semanticInfo.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "WHY THIS MATTERS",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.semanticInfo
                    )
                    Text(
                        text = whyItMatters,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary
                    )
                }
            }
        }

        // 2. Advisory or informational note
        if (!diff.note.isNullOrBlank()) {
            Surface(
                color = palette.surface1,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = diff.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // 3. Entry Deletion Warning Banner
        if (!diff.removedEntrySummary.isNullOrBlank()) {
            Surface(
                color = palette.semanticDangerSoft,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.semanticDanger.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        tint = palette.semanticDanger,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = diff.removedEntrySummary,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.semanticDanger
                    )
                }
            }
        }

        // 4. Spawned Entries Banner
        if (diff.spawnedEntrySummaries.isNotEmpty()) {
            Surface(
                color = palette.accentSageSoft,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.accentSage.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "NEW ENTRIES CREATED",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentSage
                    )
                    diff.spawnedEntrySummaries.forEach { summary ->
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }

        // 5. Settings / Field Delta Table (ONLY modified fields!)
        if (diff.fieldChanges.isNotEmpty()) {
            Surface(
                color = palette.surface1,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.borderStrong),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "SETTINGS CHANGES (${diff.fieldChanges.size})",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentBrass
                    )
                    diff.fieldChanges.forEachIndexed { idx, field ->
                        if (idx > 0) HorizontalDivider(color = palette.borderSubtle)
                        FieldDiffRow(field = field)
                    }
                }
            }
        }

        // 6. True LCS Word-Level Content Diff (ONLY shown when prose actually changes!)
        if (diff.hasContentChanges) {
            Surface(
                color = palette.surface1,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.borderStrong),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CONTENT CHANGES (WORD DIFF)",
                            style = InstrumentTypeScale.MonoBadge,
                            color = palette.accentCopper
                        )
                        if (!compact && diff.fullAfterContent != null) {
                            TextButton(
                                onClick = { showFullEntry = !showFullEntry },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (showFullEntry) "Show Changes Only" else "Show Full Entry",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accentCopper
                                )
                            }
                        }
                    }

                    if (showFullEntry && diff.fullAfterContent != null) {
                        Surface(
                            color = palette.surface2,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = diff.fullAfterContent.ifBlank { "(empty)" },
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = palette.textPrimary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        diff.contentHunks.forEachIndexed { hunkIdx, hunk ->
                            if (hunk.skippedLinesBefore > 0) {
                                Text(
                                    text = "⋯ ${hunk.skippedLinesBefore} unchanged line(s) collapsed ⋯",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = palette.textMuted,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            } else if (hunkIdx > 0) {
                                HorizontalDivider(color = palette.borderSubtle)
                            }
                            hunk.lines.forEach { line ->
                                DiffLineRow(line = line)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldDiffRow(field: FieldDiff) {
    val palette = LocalInstrumentColors.current
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = field.fieldName,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )

        if (field.removedItems.isNotEmpty() || field.addedItems.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                field.removedItems.forEach { item ->
                    Surface(
                        color = palette.semanticDangerSoft,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, palette.semanticDanger.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "− $item",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                textDecoration = TextDecoration.LineThrough
                            ),
                            color = palette.semanticDanger,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                field.addedItems.forEach { item ->
                    Surface(
                        color = palette.accentSageSoft,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, palette.accentSage.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "+ $item",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = palette.accentSage,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = palette.semanticDangerSoft,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.semanticDanger.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = field.beforeValue,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            textDecoration = TextDecoration.LineThrough
                        ),
                        color = palette.semanticDanger,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "changed to",
                    tint = palette.textMuted,
                    modifier = Modifier
                        .size(14.dp)
                        .align(Alignment.CenterVertically)
                )
                Surface(
                    color = palette.accentSageSoft,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.accentSage.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = field.afterValue,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = palette.accentSage,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DiffLineRow(line: ContentDiffLine) {
    val palette = LocalInstrumentColors.current
    val rowBg = when (line.kind) {
        DiffLineKind.UNCHANGED -> Color.Transparent
        DiffLineKind.REMOVED -> palette.semanticDangerSoft.copy(alpha = if (palette.isDark) 0.55f else 0.7f)
        DiffLineKind.ADDED -> palette.accentSageSoft.copy(alpha = if (palette.isDark) 0.55f else 0.7f)
    }
    val prefix = when (line.kind) {
        DiffLineKind.UNCHANGED -> " "
        DiffLineKind.REMOVED -> "−"
        DiffLineKind.ADDED -> "+"
    }
    val prefixColor = when (line.kind) {
        DiffLineKind.UNCHANGED -> palette.textMuted
        DiffLineKind.REMOVED -> palette.semanticDanger
        DiffLineKind.ADDED -> palette.accentSage
    }
    val lineNum = (line.afterLineNumber ?: line.beforeLineNumber)?.toString().orEmpty()

    val annotated: AnnotatedString = remember(line, palette) {
        buildAnnotatedString {
            line.spans.forEach { span ->
                when {
                    !span.isHighlighted -> append(span.text)
                    line.kind == DiffLineKind.REMOVED -> withStyle(
                        SpanStyle(
                            color = palette.semanticDanger,
                            background = palette.semanticDanger.copy(alpha = 0.22f),
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.LineThrough
                        )
                    ) { append(span.text) }
                    line.kind == DiffLineKind.ADDED -> withStyle(
                        SpanStyle(
                            color = palette.accentSage,
                            background = palette.accentSage.copy(alpha = 0.24f),
                            fontWeight = FontWeight.Bold
                        )
                    ) { append(span.text) }
                    else -> append(span.text)
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(rowBg)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = lineNum.padStart(3, ' '),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = palette.textMuted
        )
        Text(
            text = prefix,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            fontWeight = FontWeight.Bold,
            color = prefixColor
        )
        Text(
            text = annotated,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = if (line.kind == DiffLineKind.UNCHANGED) palette.textSecondary else palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun AuditReviewDiffDialog(
    state: StructuredReviewDialogState,
    onDismiss: () -> Unit,
    onOpenInCodex: () -> Unit,
    onConfirmApply: () -> Unit,
    onSecondaryAction: (() -> Unit)? = null
) {
    val palette = LocalInstrumentColors.current
    val tierColor = when (state.impactTier) {
        AuditImpactTier.HIGH -> palette.semanticDanger
        AuditImpactTier.MEDIUM -> palette.semanticWarning
        AuditImpactTier.LOW -> palette.semanticInfo
    }
    val safetyColor = when (state.fixSafety) {
        AuditFixSafety.SAFE_SETTING -> palette.accentSage
        AuditFixSafety.TEXT_EDIT -> palette.accentCopper
        AuditFixSafety.DESTRUCTIVE -> palette.semanticDanger
        AuditFixSafety.ADVISORY -> palette.textMuted
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.bgShell,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .padding(vertical = 8.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface1)
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(color = tierColor.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "${state.impactTier.shortLabel.uppercase()} • ${state.categoryLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tierColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Surface(color = safetyColor.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = state.fixSafety.shortBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = safetyColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = state.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close diff review",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(color = palette.borderSubtle)

                // Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = state.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    StructuredDiffPreviewView(
                        diff = state.diff,
                        whyItMatters = state.rationale
                    )
                }

                HorizontalDivider(color = palette.borderSubtle)

                // Pinned Footer Actions
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface1)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.secondaryActionLabel != null && onSecondaryAction != null) {
                        OutlinedButton(
                            onClick = onSecondaryAction,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.semanticDanger),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = palette.semanticDanger, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = state.secondaryActionLabel,
                                color = palette.semanticDanger,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.entryUidToOpen != null || state.cardIdToOpen != null) {
                            OutlinedButton(
                                onClick = onOpenInCodex,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, palette.borderStrong),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Edit in Codex", color = palette.textPrimary, maxLines = 1)
                            }
                        }
                        if (state.onApplyFix != null) {
                            Button(
                                onClick = onConfirmApply,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.fixSafety == AuditFixSafety.DESTRUCTIVE) palette.semanticDanger else palette.accentSage,
                                    contentColor = if (palette.isDark) palette.inkPrimary else palette.paperElevated
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1.3f).testTag("confirm_apply_audit_fix_button")
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Confirm & Apply",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Close", color = palette.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
