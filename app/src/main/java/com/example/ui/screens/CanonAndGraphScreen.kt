package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.model.CanonIssue
import com.example.model.CrossRefMention
import com.example.model.IssueCategory
import com.example.model.IssueSeverity
import com.example.model.LoreCategoryTag
import com.example.model.RecursionIssueType
import com.example.model.RecursionLinterAlert
import com.example.model.RecursionNode
import com.example.model.UniverseProject
import com.example.ui.components.ArcaneSectionCard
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
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.RoseError
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.LoreMasterUiState
import com.example.viewmodel.LoreMasterViewModel
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.CrossRefAndAuditEngine
import com.example.viewmodel.MainWorkspaceTab
import com.example.viewmodel.StudioSubMode
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.roundToInt

/**
 * Lens mode for the single Unified Interactive Universe Graph.
 */
private enum class UnifiedGraphLens(
    val label: String,
    val subtitle: String
) {
    ALL_CONNECTIONS(
        label = "🌌 Unified Map",
        subtitle = "Shows all Lore Entries + CHARX Cards with both Entity Mentions and Keyword Trigger chains"
    ),
    ENTITY_MENTIONS(
        label = "🕸️ Entity Mentions",
        subtitle = "Shows which entries mention each other in story prose (Green = Co-Linked, Gold = Needs Trigger Key)"
    ),
    RECURSION_FLOW(
        label = "🔄 Trigger & Recursion",
        subtitle = "Shows how entries trigger one another's keywords during recursive scanning (Red = Circular Loop, Amber = 3+ Hops)"
    )
}

private data class UnifiedGraphNode(
    val id: String,
    val label: String,
    val fullTitle: String,
    val subtitle: String,
    val categoryCode: String,
    val color: Color,
    val isCard: Boolean,
    val entryUid: Int? = null,
    val cardId: String? = null,
    val preventRecursion: Boolean = false,
    val hasCircularLoop: Boolean = false,
    val normalizedX: Float,
    val normalizedY: Float,
    val degree: Int
)

private data class UnifiedGraphEdge(
    val from: UnifiedGraphNode,
    val to: UnifiedGraphNode,
    val edgeKind: String, // "MENTION_LINKED", "MENTION_UNLINKED", "RECURSION_SAFE", "RECURSION_CASCADE", "RECURSION_CIRCULAR", "CARD_LINK"
    val keywordOrPhrase: String
)

private data class FixDiffPreviewState(
    val title: String,
    val badgeLabel: String,
    val badgeColor: Color,
    val description: String,
    val proposedSummary: String,
    val whyItMatters: String,
    val beforeSnapshot: String,
    val afterSnapshot: String,
    val entryUidToOpenInCodex: Int? = null,
    val cardIdToOpenInCodex: String? = null,
    val onApplyFix: () -> Unit
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CanonAndGraphScreen(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    modifier: Modifier = Modifier
) {
    val project = uiState.activeProject ?: return
    val mentions = uiState.crossRefMentions
    val issues = uiState.canonIssues
    var activeDiffPreview by remember { mutableStateOf<FixDiffPreviewState?>(null) }
    val recursionAlerts = uiState.recursionAlerts
    val unlinkedMentions = remember(mentions) { mentions.filter { !it.isKeywordAlreadyLinked } }
    val linkedMentions = remember(mentions) { mentions.filter { it.isKeywordAlreadyLinked } }
    val totalHealthIssues = issues.size + recursionAlerts.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // =========================================================================
        // 1. TOP KPI HEALTH & QUICK-FIX OVERVIEW STRIP
        // =========================================================================
        val entries = remember(project.lorebook.entries) {
            project.lorebook.entries.filterNot { it.isSectionDivider() }
        }
        val totalTokens = remember(entries) { entries.sumOf { it.estimateTokens() } }
        val constantTokens = remember(entries) { entries.filter { it.constant }.sumOf { it.estimateTokens() } }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            StatSummaryPill(
                label = "Audit Health",
                value = if (totalHealthIssues == 0) "100% Clean" else "$totalHealthIssues Alerts",
                sub = "${recursionAlerts.size} recursion • ${issues.size} lint",
                color = if (totalHealthIssues == 0) EmeraldSuccess else AmberWarning,
                modifier = Modifier.weight(1f)
            )
            StatSummaryPill(
                label = "Co-Activation Keys",
                value = "${linkedMentions.size}/${mentions.size}",
                sub = if (unlinkedMentions.isEmpty()) "All mentions linked" else "${unlinkedMentions.size} can be linked",
                color = if (unlinkedMentions.isEmpty()) EmeraldSuccess else IrisLight,
                modifier = Modifier.weight(1f)
            )
            StatSummaryPill(
                label = "Per-Turn Cap",
                value = "${constantTokens}/${project.lorebook.tokenBudget}t",
                sub = "Total Archive: ${totalTokens}t",
                color = LuminaCyan,
                modifier = Modifier.weight(1f)
            )
        }

        // =========================================================================
        // 2. UNIFIED INTERACTIVE UNIVERSE GRAPH (3 LENS MODES IN ONE GRAPH!)
        // =========================================================================
        UnifiedUniverseGraphCard(
            project = project,
            mentions = mentions,
            recursionAlerts = recursionAlerts,
            onTogglePreventRecursion = viewModel::toggleEntryPreventRecursion,
            onInspectEntry = { uid ->
                viewModel.selectEntry(uid)
                viewModel.setStudioSubMode(StudioSubMode.LOREBOOK_ENTRIES)
                viewModel.openEntryFullScreenEditor(uid)
                viewModel.setMainTab(MainWorkspaceTab.STUDIO)
            },
            onInspectCard = { cardId ->
                viewModel.selectCharacterCard(cardId)
                viewModel.setStudioSubMode(StudioSubMode.CHARACTER_CARDS)
                viewModel.setMainTab(MainWorkspaceTab.STUDIO)
            }
        )

        // =========================================================================
        // 3. UNIFIED 1-STOP AUDIT & AUTO-FIX CENTER (RECURSION + CANON + LINTER)
        // =========================================================================
        var selectedAuditFilter by remember { mutableStateOf("ALL") } // "ALL", "RECURSION", "ANONYMOUS", "KEYS", "CANON"

        ArcaneSectionCard(
            title = "Unified Audit & Auto-Fix Center ($totalHealthIssues)",
            subtitle = "One-stop health check combining Recursion Loops, Anonymous Entries, Trigger Keys & Canon Linter",
            accentColor = if (totalHealthIssues == 0) EmeraldSuccess else AmberWarning,
            trailingHeader = {
                if (totalHealthIssues > 0) {
                    Button(
                        onClick = viewModel::repairAllGraphAndAuditIssues,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberWarning),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("repair_all_canon_issues_button")
                    ) {
                        Icon(
                            Icons.Default.AutoFixHigh,
                            contentDescription = "Auto-Fix All",
                            tint = ObsidianCanvas,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Auto-Fix All ($totalHealthIssues)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianCanvas,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        ) {
            // Filter Strip for Audit Categories
            val anonymousCount = issues.count { it.category == IssueCategory.ANONYMOUS_ENTRY }
            val keyIssueCount = issues.count {
                it.category == IssueCategory.BROAD_KEY ||
                    it.category == IssueCategory.NO_KEYWORDS ||
                    it.category == IssueCategory.DUPLICATE_ENTRY ||
                    it.category == IssueCategory.ORPHAN_ENTRY
            }
            val canonFormatCount = issues.size - anonymousCount - keyIssueCount

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    "ALL" to "All ($totalHealthIssues)",
                    "RECURSION" to "🔄 Recursion (${recursionAlerts.size})",
                    "ANONYMOUS" to "🎭 Anonymous ($anonymousCount)",
                    "KEYS" to "🔑 Trigger Keys ($keyIssueCount)",
                    "CANON" to "📜 Canon & Format ($canonFormatCount)"
                ).forEach { (code, label) ->
                    val selected = selectedAuditFilter == code
                    FilterChip(
                        selected = selected,
                        onClick = { selectedAuditFilter = code },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IrisPrimary.copy(alpha = 0.25f),
                            selectedLabelColor = IrisLight
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (totalHealthIssues == 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(EmeraldSuccess.copy(alpha = 0.14f))
                        .padding(12.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Clean Canon", tint = EmeraldSuccess)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "100% Healthy! Zero circular recursion loops, anonymous entries, or canon lint issues detected.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldSuccess
                    )
                }
            } else {
                // Show Recursion Alerts when ALL or RECURSION is selected
                if (selectedAuditFilter == "ALL" || selectedAuditFilter == "RECURSION") {
                    recursionAlerts.forEach { alert ->
                        val (beforeSnap, afterSnap) = remember(project, alert) {
                            RecursionLinterEngine.buildRecursionAlertDiffPreview(project, alert)
                        }
                        val alertColor = when (alert.issueType) {
                            RecursionIssueType.CIRCULAR_BOMB -> RoseError
                            RecursionIssueType.DEEP_CASCADE -> AmberWarning
                            RecursionIssueType.UNPROTECTED_CHILD -> LuminaCyan
                        }
                        val rationale = remember(alert) {
                            RecursionLinterEngine.explainRecursionAlertRationale(alert)
                        }
                        UnifiedRecursionAlertCard(
                            alert = alert,
                            whyItMatters = rationale,
                            beforeSnapshot = beforeSnap,
                            afterSnapshot = afterSnap,
                            onApplyFix = { viewModel.applyRecursionFix(alert) },
                            onPreviewDiff = {
                                activeDiffPreview = FixDiffPreviewState(
                                    title = "${alert.sourceTitle} ↔ ${alert.targetTitle}",
                                    badgeLabel = "RECURSION • ${alert.issueType.label.uppercase()}",
                                    badgeColor = alertColor,
                                    description = alert.description,
                                    proposedSummary = when (alert.quickFixAction) {
                                        "PREVENT_RECURSION" -> "Sets preventRecursion = true on '${alert.targetTitle}' so it stops cascading."
                                        "WI_EXCLUDE" -> "Wraps '${alert.triggeringKeyword}' in <wi-exclude> inside '${alert.sourceTitle}'."
                                        else -> "Enables Selective Logic on '${alert.targetTitle}'."
                                    },
                                    whyItMatters = rationale,
                                    beforeSnapshot = beforeSnap,
                                    afterSnapshot = afterSnap,
                                    entryUidToOpenInCodex = if (alert.quickFixAction == "WI_EXCLUDE") alert.sourceUid else alert.targetUid,
                                    onApplyFix = { viewModel.applyRecursionFix(alert) }
                                )
                            }
                        )
                    }
                }

                // Show Canon & Linter Issues filtered by selected chip
                val filteredIssues = issues.filter { issue ->
                    when (selectedAuditFilter) {
                        "RECURSION" -> false
                        "ANONYMOUS" -> issue.category == IssueCategory.ANONYMOUS_ENTRY
                        "KEYS" -> issue.category in setOf(
                            IssueCategory.BROAD_KEY,
                            IssueCategory.NO_KEYWORDS,
                            IssueCategory.DUPLICATE_ENTRY,
                            IssueCategory.ORPHAN_ENTRY
                        )
                        "CANON" -> issue.category !in setOf(
                            IssueCategory.ANONYMOUS_ENTRY,
                            IssueCategory.BROAD_KEY,
                            IssueCategory.NO_KEYWORDS,
                            IssueCategory.DUPLICATE_ENTRY,
                            IssueCategory.ORPHAN_ENTRY
                        )
                        else -> true
                    }
                }

                filteredIssues.forEach { issue ->
                    val (beforeSnap, afterSnap) = remember(project, issue) {
                        CrossRefAndAuditEngine.buildIssueDiffPreview(project, issue)
                    }
                    val rationale = remember(issue) {
                        CrossRefAndAuditEngine.explainCanonIssueRationale(issue)
                    }
                    val sevColor = when (issue.severity) {
                        IssueSeverity.CRITICAL -> RoseError
                        IssueSeverity.MAJOR -> AmberWarning
                        IssueSeverity.MINOR -> LuminaCyan
                    }
                    CanonIssueItemCard(
                        issue = issue,
                        whyItMatters = rationale,
                        beforeSnapshot = beforeSnap,
                        afterSnapshot = afterSnap,
                        onRepair = { viewModel.repairSingleCanonIssue(issue) },
                        onPreviewDiff = {
                            activeDiffPreview = FixDiffPreviewState(
                                title = issue.targetTitle,
                                badgeLabel = "${issue.severity.label.uppercase()} • ${issue.category.label}",
                                badgeColor = sevColor,
                                description = issue.description,
                                proposedSummary = issue.proposedFixSummary,
                                whyItMatters = rationale,
                                beforeSnapshot = beforeSnap,
                                afterSnapshot = afterSnap,
                                entryUidToOpenInCodex = issue.entryUid,
                                cardIdToOpenInCodex = issue.cardId,
                                onApplyFix = { viewModel.repairSingleCanonIssue(issue) }
                            )
                        }
                    )
                }
            }
        }

        // =========================================================================
        // 4. SMART KEYWORD CROSS-LINKER (WITH CLEAR EXPLANATION OF "LINK KEY"!)
        // =========================================================================
        var showWhatIsLinkKeyHelp by remember { mutableStateOf(true) }
        var showAlreadyLinkedTab by remember { mutableStateOf(false) }

        ArcaneSectionCard(
            title = "Smart Keyword Cross-Linker (${unlinkedMentions.size} Suggestions)",
            subtitle = "Automatically connects entries that mention each other in story prose",
            accentColor = IrisPrimary,
            trailingHeader = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { showWhatIsLinkKeyHelp = !showWhatIsLinkKeyHelp },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Default.HelpOutline,
                            contentDescription = "What does Link Key do?",
                            tint = LuminaCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (unlinkedMentions.isNotEmpty()) {
                        Button(
                            onClick = viewModel::autoLinkAllCrossReferences,
                            colors = ButtonDefaults.buttonColors(containerColor = IrisPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("auto_link_all_button")
                        ) {
                            Icon(Icons.Default.Link, contentDescription = "Auto-Link All", modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Link All (${unlinkedMentions.size})", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        ) {
            // Plain-English Explainer Banner for "What does Link Key do?"
            AnimatedVisibility(visible = showWhatIsLinkKeyHelp) {
                Surface(
                    color = ObsidianAbyss,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LuminaCyan.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "💡 WHAT DO '+ ADD TRIGGER KEY' & '+ CREATE STUB' (SPAWN STUB) DO?",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = LuminaCyan
                            )
                            Text(
                                text = "Got it ✕",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.clickable { showWhatIsLinkKeyHelp = false }
                            )
                        }
                        Text(
                            text = "• 🔗 '+ Add Trigger Key' (Cross-Link): When Entry A mentions Entry B by name, clicking this adds Entry A's name into Entry B's secondary trigger keywords (keysecondary) so both entries activate together when relevant.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "• ✨ '+ Create Stub' (Spawn Stub): When an entry's story text mentions a capitalized proper noun (like a person, faction, or landmark) that DOES NOT have its own Lorebook entry yet, clicking '+ Create Stub' creates a ready-to-edit starter Lorebook entry for that entity (with '----' delimiter, '[Entity: ...]' header, trigger keys, and the sentence where it was mentioned) so you can flesh it out later!",
                            style = MaterialTheme.typography.bodySmall,
                            color = LuminaGold
                        )
                    }
                }
            }

            // Sub-tabs: Actionable Suggestions vs Already Linked
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                FilterChip(
                    selected = !showAlreadyLinkedTab,
                    onClick = { showAlreadyLinkedTab = false },
                    label = { Text("Needs Action (${unlinkedMentions.size})", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = IrisPrimary.copy(alpha = 0.25f),
                        selectedLabelColor = IrisLight
                    )
                )
                FilterChip(
                    selected = showAlreadyLinkedTab,
                    onClick = { showAlreadyLinkedTab = true },
                    label = { Text("Already Co-Linked (${linkedMentions.size})", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldSuccess.copy(alpha = 0.2f),
                        selectedLabelColor = EmeraldSuccess
                    )
                )
            }

            val displayedMentions = if (showAlreadyLinkedTab) linkedMentions else unlinkedMentions

            if (displayedMentions.isEmpty()) {
                Text(
                    text = if (showAlreadyLinkedTab) {
                        "No linked cross-references yet. Click '+ Add Trigger Key' on suggestions to link related entries."
                    } else {
                        "All detected entity mentions are already linked! Switch to 'Already Co-Linked' to inspect them."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldSuccess
                )
            } else {
                displayedMentions.take(16).forEach { mention ->
                    val isStub = mention.targetType == "UNCREATED_ENTITY"
                    var showCrossRefInlineDiff by remember(mention.id) { mutableStateOf(false) }
                    val (beforeCrossSnap, afterCrossSnap) = remember(project, mention) {
                        CrossRefAndAuditEngine.buildCrossRefDiffPreview(project, mention)
                    }
                    val crossRefRationale = remember(mention) {
                        CrossRefAndAuditEngine.explainCrossRefRationale(mention)
                    }
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            when {
                                isStub -> LuminaGold.copy(alpha = 0.55f)
                                mention.isKeywordAlreadyLinked -> EmeraldSuccess.copy(alpha = 0.35f)
                                else -> IrisPrimary.copy(alpha = 0.5f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = if (isStub) LuminaGold.copy(alpha = 0.16f) else IrisPrimary.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (isStub) "✨ UNCREATED ENTITY • SPAWN STUB ENTRY" else "🔗 CROSS-REFERENCE • ADD TRIGGER KEY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isStub) LuminaGold else IrisLight,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "${mention.sourceTitle}  ➔  ${mention.targetTitle}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Found mention '${mention.matchedPhrase}': \"${mention.contextSnippet}\"",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    isStub -> "What this does: Creates a new Lorebook starter entry for '${mention.matchedPhrase}' (with '----' & '[Entity: ...]') so you can expand it later."
                                    mention.isKeywordAlreadyLinked -> "Status: '${mention.targetTitle}' already includes trigger key for '${mention.sourceTitle}'"
                                    else -> "What this does: Adds '${mention.sourceTitle.substringBefore("—").trim()}' to secondary keys of '${mention.targetTitle}'."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isStub) LuminaGold else if (mention.isKeywordAlreadyLinked) EmeraldSuccess else LuminaCyan
                            )

                            AnimatedVisibility(visible = showCrossRefInlineDiff) {
                                InlineBeforeAfterDiffBox(
                                    beforeText = beforeCrossSnap,
                                    afterText = afterCrossSnap,
                                    whyItMatters = crossRefRationale
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (mention.isKeywordAlreadyLinked && !isStub) {
                                    Surface(
                                        color = EmeraldSuccess.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "✓ LINKED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldSuccess,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { viewModel.applySingleCrossRef(mention) },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (isStub) LuminaGold else IrisLight)
                                    ) {
                                        Icon(
                                            imageVector = if (isStub) Icons.Default.AddCircleOutline else Icons.Default.Link,
                                            contentDescription = "Apply Cross-Ref",
                                            tint = if (isStub) LuminaGold else IrisLight,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isStub) "+ Create Stub" else "+ Add Trigger Key",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isStub) LuminaGold else IrisLight
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        val targetUidInt = mention.targetUidOrId.toIntOrNull()
                                            ?: mention.sourceUidOrId.toIntOrNull()
                                        activeDiffPreview = FixDiffPreviewState(
                                            title = "${mention.sourceTitle} ➔ ${mention.targetTitle}",
                                            badgeLabel = if (isStub) "SPAWN NEW STUB ENTRY" else "CROSS-LINK TRIGGER KEY",
                                            badgeColor = if (isStub) LuminaGold else IrisLight,
                                            description = "Source entry '${mention.sourceTitle}' mentions '${mention.matchedPhrase}' in prose: \"${mention.contextSnippet}\"",
                                            proposedSummary = if (isStub) {
                                                "Creates a new Lorebook entry for '${mention.matchedPhrase}'."
                                            } else {
                                                "Adds '${mention.sourceTitle.substringBefore("—").trim()}' to secondary trigger keys of '${mention.targetTitle}'."
                                            },
                                            whyItMatters = crossRefRationale,
                                            beforeSnapshot = beforeCrossSnap,
                                            afterSnapshot = afterCrossSnap,
                                            entryUidToOpenInCodex = targetUidInt,
                                            onApplyFix = { viewModel.applySingleCrossRef(mention) }
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, LuminaCyan.copy(alpha = 0.55f))
                                ) {
                                    Icon(Icons.Default.Visibility, contentDescription = null, tint = LuminaCyan, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Preview Change", style = MaterialTheme.typography.labelSmall, color = LuminaCyan)
                                }

                                OutlinedButton(
                                    onClick = { showCrossRefInlineDiff = !showCrossRefInlineDiff },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, ObsidianBorder)
                                ) {
                                    Text(
                                        text = if (showCrossRefInlineDiff) "▴ Hide Diff" else "▾ Quick Diff",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 5. PER-TURN TOKEN BUDGET ADJUSTER & 8-CATEGORY TAXONOMY DISTRIBUTION
        // =========================================================================
        ArcaneSectionCard(
            title = "Per-Turn Lorebook Token Budget & Category Breakdown",
            subtitle = "Adjust how many tokens of lore can be injected on a single chat turn vs total dormant archive size",
            accentColor = LuminaCyan,
            collapsible = true,
            initiallyExpanded = true
        ) {
            val budget = maxOf(500, project.lorebook.tokenBudget)
            val ratio = (constantTokens.toFloat() / budget.toFloat()).coerceIn(0f, 1f)
            val remainingForTriggers = maxOf(0, budget - constantTokens)

            // Educational Card: Per-Turn Budget vs Total Lorebook Archive
            Surface(
                color = ObsidianAbyss,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, LuminaCyan.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "💡 WHAT IS THE LOREBOOK TOKEN BUDGET?",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = LuminaCyan
                    )
                    Text(
                        text = "• Per-Turn Active Trigger Cap (${budget}t): This is the maximum number of lorebook tokens that can be injected into the AI prompt on a SINGLE chat turn (Constant entries + Keyword-triggered entries combined). If 10 entries trigger at once and exceed ${budget}t, lower-priority entries (by Insertion Order) are skipped for that turn.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "• Total Lorebook Archive (${totalTokens}t across ${entries.size} entries): Your whole Lorebook can be as large as you want (10,000+ or 100,000+ tokens)! Dormant entries sitting in your Lorebook cost 0 context tokens until their keywords are triggered in chat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldSuccess
                    )
                }
            }

            // Metrics Breakdown Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                StatSummaryPill(
                    label = "🔵 Always-On (Constant)",
                    value = "${constantTokens}t",
                    sub = "${(ratio * 100).toInt()}% of per-turn cap",
                    color = if (ratio > 0.65f) AmberWarning else LuminaCyan,
                    modifier = Modifier.weight(1f)
                )
                StatSummaryPill(
                    label = "🟢 Room for Triggers",
                    value = "${remainingForTriggers}t",
                    sub = "Available per turn",
                    color = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
                StatSummaryPill(
                    label = "📚 Total Archive",
                    value = "${totalTokens}t",
                    sub = "Dormant = 0t cost",
                    color = IrisLight,
                    modifier = Modifier.weight(1f)
                )
            }

            LinearProgressIndicator(
                progress = { ratio },
                color = if (ratio > 0.65f) AmberWarning else EmeraldSuccess,
                trackColor = ObsidianElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive Per-Turn Token Budget Slider + Quick Presets
            Surface(
                color = ObsidianElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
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
                            text = "Adjust Per-Turn Active Token Budget",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$budget tokens / turn",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = LuminaGold,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Slider(
                        value = budget.toFloat().coerceIn(500f, 16000f),
                        onValueChange = { newVal ->
                            val snapped = ((newVal / 250f).roundToInt() * 250).coerceIn(500, 16000)
                            viewModel.updateLorebookTokenBudget(snapped)
                        },
                        valueRange = 500f..16000f,
                        colors = SliderDefaults.colors(
                            thumbColor = LuminaCyan,
                            activeTrackColor = LuminaCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("per_turn_token_budget_slider")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(
                            1500 to "1,500t (8k Ctx)",
                            3000 to "3,000t (16k–32k Ctx)",
                            4500 to "4,500t (64k Ctx)",
                            8000 to "8,000t (128k Ctx)",
                            16000 to "16,000t (200k+ Ctx)"
                        ).forEach { (presetVal, label) ->
                            val isSelected = budget == presetVal
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.updateLorebookTokenBudget(presetVal) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LuminaCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = LuminaCyan
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LoreCategoryTag.entries.forEach { cat ->
                    val count = entries.count { it.detectCategoryTag() == cat }
                    if (count > 0) {
                        val catColor = Color(cat.borderColorHex)
                        Surface(
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, catColor.copy(alpha = 0.55f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "[${cat.code}] ${cat.label}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = catColor,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Dialog showing exact Before -> After changes when clicking "View / Preview Fix"
    activeDiffPreview?.let { diffState ->
        AuditFixDiffPreviewDialog(
            state = diffState,
            onDismiss = { activeDiffPreview = null },
            onOpenInCodex = {
                activeDiffPreview = null
                if (diffState.entryUidToOpenInCodex != null) {
                    viewModel.selectEntry(diffState.entryUidToOpenInCodex)
                    viewModel.setStudioSubMode(StudioSubMode.LOREBOOK_ENTRIES)
                    viewModel.openEntryFullScreenEditor(diffState.entryUidToOpenInCodex)
                    viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                } else if (diffState.cardIdToOpenInCodex != null) {
                    viewModel.selectCharacterCard(diffState.cardIdToOpenInCodex)
                    viewModel.setStudioSubMode(StudioSubMode.CHARACTER_CARDS)
                    viewModel.openCardFullScreenEditor(diffState.cardIdToOpenInCodex)
                    viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                }
            },
            onApplyFix = {
                diffState.onApplyFix()
                activeDiffPreview = null
            }
        )
    }
}

/**
 * Single Unified Interactive Universe Graph combining:
 * - Mode 1: Unified Map (All entries, cards, mentions & triggers)
 * - Mode 2: Entity Mentions (Who references whom in prose)
 * - Mode 3: Trigger & Recursion (How entries trigger each other's keywords + circular bomb detection)
 */
@Composable
private fun UnifiedUniverseGraphCard(
    project: UniverseProject,
    mentions: List<CrossRefMention>,
    recursionAlerts: List<RecursionLinterAlert>,
    onTogglePreventRecursion: (Int) -> Unit,
    onInspectEntry: (Int) -> Unit,
    onInspectCard: (String) -> Unit
) {
    var activeLens by remember { mutableStateOf(UnifiedGraphLens.ALL_CONNECTIONS) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var selectedNodeId by remember { mutableStateOf<String?>(null) }

    val recursionNodes: List<RecursionNode> = remember(project.lorebook.entries) {
        RecursionLinterEngine.buildRecursionGraph(project)
    }

    val circularUids = remember(recursionAlerts) {
        recursionAlerts
            .filter { it.issueType == RecursionIssueType.CIRCULAR_BOMB }
            .flatMap { listOf(it.sourceUid, it.targetUid) }
            .toSet()
    }

    val graphModel = remember(project, mentions, recursionNodes, circularUids, activeLens) {
        val entries = project.lorebook.entries.filterNot { it.isSectionDivider() }
        val cards = project.characterCards
        val nodeList = mutableListOf<UnifiedGraphNode>()
        val totalEntries = maxOf(1, entries.size)

        entries.forEachIndexed { idx, entry ->
            val angle = (2.0 * Math.PI * idx) / totalEntries
            val cat = entry.detectCategoryTag()
            val radius = when {
                entry.constant -> 0.21f
                cat == LoreCategoryTag.NPC || cat == LoreCategoryTag.LOC -> 0.34f
                else -> 0.41f
            }
            val nx = 0.5f + (cos(angle) * radius).toFloat()
            val ny = 0.5f + (sin(angle) * radius).toFloat()
            val recNode = recursionNodes.find { it.uid == entry.uid }
            val mentionDeg = mentions.count {
                it.sourceUidOrId == entry.uid.toString() || it.targetUidOrId == entry.uid.toString()
            }
            val recDeg = recNode?.outgoingLinks?.size ?: 0

            nodeList.add(
                UnifiedGraphNode(
                    id = "E_${entry.uid}",
                    label = entry.extractCoreEntityName().take(16),
                    fullTitle = entry.comment,
                    subtitle = "[${cat.code}] #${entry.uid} • ${entry.estimateTokens()}t • Order ${entry.order}",
                    categoryCode = cat.code,
                    color = Color(cat.borderColorHex),
                    isCard = false,
                    entryUid = entry.uid,
                    preventRecursion = entry.preventRecursion,
                    hasCircularLoop = entry.uid in circularUids,
                    normalizedX = nx,
                    normalizedY = ny,
                    degree = mentionDeg + recDeg
                )
            )
        }

        if (activeLens != UnifiedGraphLens.RECURSION_FLOW) {
            cards.forEachIndexed { idx, card ->
                val angle = (2.0 * Math.PI * idx) / maxOf(1, cards.size) + 0.4
                val nx = 0.5f + (cos(angle) * 0.12f).toFloat()
                val ny = 0.5f + (sin(angle) * 0.12f).toFloat()
                nodeList.add(
                    UnifiedGraphNode(
                        id = "C_${card.id}",
                        label = "★ ${card.name.take(14)}",
                        fullTitle = "CHARX Card: ${card.name}",
                        subtitle = "Character Card • ${card.roleTitle} (${card.estimateCardTokens()}t)",
                        categoryCode = "CARD",
                        color = LuminaCyan,
                        isCard = true,
                        cardId = card.id,
                        normalizedX = nx,
                        normalizedY = ny,
                        degree = 4
                    )
                )
            }
        }

        val edgeList = mutableListOf<UnifiedGraphEdge>()

        // Add Mention Edges if in ALL_CONNECTIONS or ENTITY_MENTIONS
        if (activeLens == UnifiedGraphLens.ALL_CONNECTIONS || activeLens == UnifiedGraphLens.ENTITY_MENTIONS) {
            mentions.forEach { m ->
                val src = nodeList.find { it.entryUid?.toString() == m.sourceUidOrId || it.cardId == m.sourceUidOrId }
                val dst = nodeList.find { it.entryUid?.toString() == m.targetUidOrId || it.cardId == m.targetUidOrId }
                if (src != null && dst != null && src.id != dst.id) {
                    edgeList.add(
                        UnifiedGraphEdge(
                            from = src,
                            to = dst,
                            edgeKind = if (m.isKeywordAlreadyLinked) "MENTION_LINKED" else "MENTION_UNLINKED",
                            keywordOrPhrase = m.matchedPhrase
                        )
                    )
                }
            }
            cards.forEach { card ->
                if (card.linkedLoreEntryUid != null) {
                    val src = nodeList.find { it.cardId == card.id }
                    val dst = nodeList.find { it.entryUid == card.linkedLoreEntryUid }
                    if (src != null && dst != null) {
                        edgeList.add(
                            UnifiedGraphEdge(
                                from = src,
                                to = dst,
                                edgeKind = "CARD_LINK",
                                keywordOrPhrase = card.name
                            )
                        )
                    }
                }
            }
        }

        // Add Recursion Trigger Edges if in ALL_CONNECTIONS or RECURSION_FLOW
        if (activeLens == UnifiedGraphLens.ALL_CONNECTIONS || activeLens == UnifiedGraphLens.RECURSION_FLOW) {
            recursionNodes.forEach { rNode ->
                val src = nodeList.find { it.entryUid == rNode.uid } ?: return@forEach
                rNode.outgoingLinks.forEach { link ->
                    val dst = nodeList.find { it.entryUid == link.targetUid } ?: return@forEach
                    if (src.id != dst.id) {
                        val kind = when {
                            link.isCircular -> "RECURSION_CIRCULAR"
                            link.chainDepth >= 3 -> "RECURSION_CASCADE"
                            else -> "RECURSION_SAFE"
                        }
                        edgeList.add(
                            UnifiedGraphEdge(
                                from = src,
                                to = dst,
                                edgeKind = kind,
                                keywordOrPhrase = link.matchedKeyword
                            )
                        )
                    }
                }
            }
        }

        nodeList to edgeList
    }

    val (nodes, edges) = graphModel
    val activeNode = nodes.find { it.id == selectedNodeId } ?: nodes.firstOrNull()

    ArcaneSectionCard(
        title = "Unified Interactive Universe Graph",
        subtitle = activeLens.subtitle,
        accentColor = ArcaneViolet,
        trailingHeader = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { zoom = (zoom * 1.25f).coerceAtMost(2.8f) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { zoom = (zoom / 1.25f).coerceAtLeast(0.55f) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = {
                        zoom = 1f
                        panOffset = Offset.Zero
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(Icons.Default.CenterFocusStrong, contentDescription = "Reset graph view", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
    ) {
        // 3-Mode Lens Selector inside the single graph
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianAbyss, RoundedCornerShape(10.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            UnifiedGraphLens.entries.forEach { lens ->
                val selected = activeLens == lens
                Surface(
                    color = if (selected) IrisPrimary.copy(alpha = 0.28f) else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    border = if (selected) BorderStroke(1.dp, IrisLight) else null,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { activeLens = lens }
                        .testTag("graph_lens_${lens.name.lowercase()}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)
                    ) {
                        Text(
                            text = lens.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) IrisLight else TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Unified Interactive Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(265.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianCanvas)
                .pointerInput(nodes, zoom, panOffset) {
                    detectTapGestures { tapOffset ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val center = Offset(w / 2f, h / 2f)
                        val hit = nodes.minByOrNull { node ->
                            val rawPos = Offset(node.normalizedX * w, node.normalizedY * h)
                            val screenPos = center + (rawPos - center) * zoom + panOffset
                            hypot(tapOffset.x - screenPos.x, tapOffset.y - screenPos.y)
                        }
                        if (hit != null) {
                            val rawPos = Offset(hit.normalizedX * w, hit.normalizedY * h)
                            val screenPos = center + (rawPos - center) * zoom + panOffset
                            if (hypot(tapOffset.x - screenPos.x, tapOffset.y - screenPos.y) <= 48f) {
                                selectedNodeId = hit.id
                            }
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        panOffset += dragAmount
                    }
                }
                .testTag("interactive_lore_graph_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val center = Offset(w / 2f, h / 2f)

                fun toScreen(node: UnifiedGraphNode): Offset {
                    val raw = Offset(node.normalizedX * w, node.normalizedY * h)
                    return center + (raw - center) * zoom + panOffset
                }

                // Draw Edges
                edges.forEach { edge ->
                    val p1 = toScreen(edge.from)
                    val p2 = toScreen(edge.to)
                    val isSelectedEdge = activeNode?.id == edge.from.id || activeNode?.id == edge.to.id
                    val baseColor = when (edge.edgeKind) {
                        "RECURSION_CIRCULAR" -> RoseError
                        "RECURSION_CASCADE" -> AmberWarning
                        "MENTION_LINKED", "CARD_LINK" -> EmeraldSuccess
                        "MENTION_UNLINKED" -> LuminaGold
                        else -> IrisLight
                    }
                    val alpha = if (isSelectedEdge) 0.9f else 0.34f
                    val width = when {
                        edge.edgeKind == "RECURSION_CIRCULAR" -> 3.6f
                        isSelectedEdge -> 3.2f
                        else -> 1.6f
                    }
                    drawLine(
                        color = baseColor.copy(alpha = alpha),
                        start = p1,
                        end = p2,
                        strokeWidth = width,
                        cap = StrokeCap.Round
                    )
                }

                // Draw Nodes
                nodes.forEach { node ->
                    val pos = toScreen(node)
                    val isSelected = activeNode?.id == node.id
                    val radius = (if (node.isCard) 17f else 12f + (node.degree * 1.2f).coerceAtMost(7f)) * zoom.coerceIn(0.8f, 1.4f)

                    if (node.hasCircularLoop) {
                        drawCircle(
                            color = RoseError.copy(alpha = 0.42f),
                            radius = radius + 13f,
                            center = pos
                        )
                    } else if (isSelected) {
                        drawCircle(
                            color = LuminaCyan.copy(alpha = 0.35f),
                            radius = radius + 11f,
                            center = pos
                        )
                    }

                    // Outer shield halo if preventRecursion is enabled
                    if (node.preventRecursion) {
                        drawCircle(
                            color = EmeraldSuccess.copy(alpha = 0.45f),
                            radius = radius + 5f,
                            center = pos
                        )
                    } else {
                        drawCircle(
                            color = node.color.copy(alpha = 0.25f),
                            radius = radius + 4f,
                            center = pos
                        )
                    }

                    drawCircle(
                        color = node.color,
                        radius = radius,
                        center = pos
                    )
                }
            }

            // Dynamic Legend Overlay at Bottom-Start of Canvas
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .background(ObsidianAbyss.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeLens) {
                    UnifiedGraphLens.ENTITY_MENTIONS -> {
                        GraphLegendDot("Co-Linked", EmeraldSuccess)
                        GraphLegendDot("Unlinked Mention", LuminaGold)
                        GraphLegendDot("CHARX Card", LuminaCyan)
                    }
                    UnifiedGraphLens.RECURSION_FLOW -> {
                        GraphLegendDot("Circular Bomb", RoseError)
                        GraphLegendDot("3+ Hop Cascade", AmberWarning)
                        GraphLegendDot("Shielded (No Recursion)", EmeraldSuccess)
                    }
                    UnifiedGraphLens.ALL_CONNECTIONS -> {
                        GraphLegendDot("Co-Linked", EmeraldSuccess)
                        GraphLegendDot("Needs Key", LuminaGold)
                        GraphLegendDot("Recursion Loop", RoseError)
                    }
                }
            }
        }

        // Quick Node Selection Strip
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            nodes.forEach { node ->
                val isSelected = activeNode?.id == node.id
                Surface(
                    color = if (isSelected) node.color.copy(alpha = 0.22f) else ObsidianElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            node.hasCircularLoop -> RoseError
                            isSelected -> node.color
                            else -> ObsidianBorder
                        }
                    ),
                    modifier = Modifier.clickable { selectedNodeId = node.id }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "[${node.categoryCode}]",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = node.color,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = node.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) TextPrimary else TextSecondary,
                            maxLines = 1
                        )
                        if (node.preventRecursion) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("🛡️", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Unified Selected Node Inspector Card
        if (activeNode != null) {
            Spacer(modifier = Modifier.height(8.dp))
            val outgoingEdges = edges.filter { it.from.id == activeNode.id }
            val incomingEdges = edges.filter { it.to.id == activeNode.id }

            Surface(
                color = ObsidianElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, activeNode.color.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(activeNode.color)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = activeNode.fullTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activeNode.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (activeNode.isCard && activeNode.cardId != null) {
                                    onInspectCard(activeNode.cardId)
                                } else if (activeNode.entryUid != null) {
                                    onInspectEntry(activeNode.entryUid)
                                }
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Edit in Studio", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    // Outgoing / Incoming Summary
                    Text(
                        text = "Outgoing Links (${outgoingEdges.size}): ${
                            outgoingEdges.take(4).joinToString { "${it.to.label} ('${it.keywordOrPhrase}')" }.ifBlank { "None" }
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "Incoming Links (${incomingEdges.size}): ${
                            incomingEdges.take(4).joinToString { "${it.from.label} ('${it.keywordOrPhrase}')" }.ifBlank { "None" }
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    // 1-Tap preventRecursion Shield Toggle for Lore Entries
                    if (!activeNode.isCard && activeNode.entryUid != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(ObsidianCard)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "🛡️ Prevent Recursion Shield (preventRecursion)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (activeNode.preventRecursion) EmeraldSuccess else TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "When ON, this entry will never trigger child entries or cause circular loops",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Switch(
                                checked = activeNode.preventRecursion,
                                onCheckedChange = { onTogglePreventRecursion(activeNode.entryUid) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianAbyss,
                                    checkedTrackColor = EmeraldSuccess
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnifiedRecursionAlertCard(
    alert: RecursionLinterAlert,
    whyItMatters: String,
    beforeSnapshot: String,
    afterSnapshot: String,
    onApplyFix: () -> Unit,
    onPreviewDiff: () -> Unit
) {
    var showInlineDiff by remember { mutableStateOf(false) }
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
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = borderColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "RECURSION • ${alert.issueType.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = borderColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    color = ObsidianAbyss,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Text(
                        text = "trigger key: '${alert.triggeringKeyword}'",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = IrisLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = "${alert.sourceTitle} ↔ ${alert.targetTitle}",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = alert.description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            AnimatedVisibility(visible = showInlineDiff) {
                InlineBeforeAfterDiffBox(
                    beforeText = beforeSnapshot,
                    afterText = afterSnapshot,
                    whyItMatters = whyItMatters
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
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
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (alert.quickFixAction) {
                            "PREVENT_RECURSION" -> "Fix: Enable preventRecursion"
                            "WI_EXCLUDE" -> "Fix: Wrap <wi-exclude>"
                            else -> "Fix: Selective Logic"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianAbyss
                    )
                }
                OutlinedButton(
                    onClick = onPreviewDiff,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, LuminaCyan.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, tint = LuminaCyan, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("View & Preview Fix", style = MaterialTheme.typography.labelSmall, color = LuminaCyan)
                }
                OutlinedButton(
                    onClick = { showInlineDiff = !showInlineDiff },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Text(
                        text = if (showInlineDiff) "▴ Hide Diff" else "▾ Quick Diff",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CanonIssueItemCard(
    issue: CanonIssue,
    whyItMatters: String,
    beforeSnapshot: String,
    afterSnapshot: String,
    onRepair: () -> Unit,
    onPreviewDiff: () -> Unit
) {
    var showInlineDiff by remember { mutableStateOf(false) }
    val sevColor = when (issue.severity) {
        IssueSeverity.CRITICAL -> RoseError
        IssueSeverity.MAJOR -> AmberWarning
        IssueSeverity.MINOR -> LuminaCyan
    }
    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, sevColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = sevColor.copy(alpha = 0.18f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = "${issue.severity.label.uppercase()} • ${issue.category.label}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = sevColor,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }

            Text(
                text = issue.targetTitle,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )

            Text(issue.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(
                text = "Proposed Fix: ${issue.proposedFixSummary}",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldSuccess
            )

            AnimatedVisibility(visible = showInlineDiff) {
                InlineBeforeAfterDiffBox(
                    beforeText = beforeSnapshot,
                    afterText = afterSnapshot,
                    whyItMatters = whyItMatters
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onRepair,
                    colors = ButtonDefaults.buttonColors(containerColor = sevColor),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = ObsidianAbyss, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Auto-Fix", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ObsidianAbyss)
                }
                OutlinedButton(
                    onClick = onPreviewDiff,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, LuminaCyan.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, tint = LuminaCyan, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("View & Preview Fix", style = MaterialTheme.typography.labelSmall, color = LuminaCyan)
                }
                OutlinedButton(
                    onClick = { showInlineDiff = !showInlineDiff },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Text(
                        text = if (showInlineDiff) "▴ Hide Diff" else "▾ Quick Diff",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

/**
 * Highlights key added/removed tokens inside a line for easy visual scanning in the diff box.
 */
private fun highlightDiffTokens(
    text: String,
    isAddition: Boolean
): AnnotatedString {
    val highlightBg = if (isAddition) EmeraldSuccess.copy(alpha = 0.28f) else RoseError.copy(alpha = 0.28f)
    val highlightFg = if (isAddition) EmeraldSuccess else RoseError
    val tokenRegex = Regex(
        """(<wi-exclude>.*?</wi-exclude>|^----|\[Entity:[^\]]+\]|NoRecursion=true|NoRecursion=false|ExcludeGreeting=true|ExcludeGreeting=false|Selective=true|Logic=\d+)""",
        RegexOption.MULTILINE
    )
    return buildAnnotatedString {
        var lastIndex = 0
        for (match in tokenRegex.findAll(text)) {
            if (match.range.first > lastIndex) {
                append(text.substring(lastIndex, match.range.first))
            }
            withStyle(
                SpanStyle(
                    color = highlightFg,
                    background = highlightBg,
                    fontWeight = FontWeight.Bold
                )
            ) {
                append(match.value)
            }
            lastIndex = match.range.last + 1
        }
        if (lastIndex < text.length) {
            append(text.substring(lastIndex))
        }
    }
}

@Composable
private fun InlineBeforeAfterDiffBox(
    beforeText: String,
    afterText: String,
    whyItMatters: String? = null
) {
    val beforeLines = remember(beforeText) { beforeText.lines() }
    val afterLines = remember(afterText) { afterText.lines() }
    val removedLines = remember(beforeLines, afterLines) {
        beforeLines.filter { it.isNotBlank() && it !in afterLines }
    }
    val addedLines = remember(beforeLines, afterLines) {
        afterLines.filter { it.isNotBlank() && it !in beforeLines }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        // 1. Educational Rationale Box ("Why This Fix Is Suggested & What It Does")
        if (!whyItMatters.isNullOrBlank()) {
            Surface(
                color = LuminaCyan.copy(alpha = 0.1f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, LuminaCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "💡 WHY THIS FIX IS SUGGESTED & HOW IT WORKS:",
                        style = MaterialTheme.typography.labelSmall,
                        color = LuminaCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = whyItMatters,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }
        }

        // 2. Highlighted Exact Change Summary (- Removed / + Added lines)
        if (removedLines.isNotEmpty() || addedLines.isNotEmpty()) {
            Surface(
                color = ObsidianAbyss,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, LuminaGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "✨ HIGHLIGHTED CHANGES (EXACT LINES MODIFIED):",
                        style = MaterialTheme.typography.labelSmall,
                        color = LuminaGold,
                        fontWeight = FontWeight.Bold
                    )
                    removedLines.forEach { rem ->
                        Surface(
                            color = RoseError.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, RoseError.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = highlightDiffTokens("- $rem", isAddition = false),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = Color(0xFFFFB4C0),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    addedLines.forEach { add ->
                        Surface(
                            color = EmeraldSuccess.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = highlightDiffTokens("+ $add", isAddition = true),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = Color(0xFFA7F3D0),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Full Entry Snapshot Comparison (Before vs After with inline token highlights)
        Surface(
            color = ObsidianAbyss,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, RoseError.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = "FULL SNAPSHOT BEFORE (CURRENT):",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoseError,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = highlightDiffTokens(beforeText, isAddition = false),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = TextSecondary
                )
            }
        }
        Surface(
            color = ObsidianAbyss,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = "FULL SNAPSHOT AFTER (WITH HIGHLIGHTED FIX):",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldSuccess,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = highlightDiffTokens(afterText, isAddition = true),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun AuditFixDiffPreviewDialog(
    state: FixDiffPreviewState,
    onDismiss: () -> Unit,
    onOpenInCodex: () -> Unit,
    onApplyFix: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ObsidianElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, state.badgeColor.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .padding(vertical = 8.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Pinned Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianCard)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = state.badgeColor.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = state.badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = state.badgeColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Close", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }

                HorizontalDivider(color = ObsidianBorder)

                // Scrollable Before / After Comparison Body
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
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Surface(
                        color = EmeraldSuccess.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "What this fix changes: ${state.proposedSummary}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldSuccess,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    InlineBeforeAfterDiffBox(
                        beforeText = state.beforeSnapshot,
                        afterText = state.afterSnapshot,
                        whyItMatters = state.whyItMatters
                    )
                }

                HorizontalDivider(color = ObsidianBorder)

                // Pinned Bottom Action Bar
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianCard)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    if (state.entryUidToOpenInCodex != null || state.cardIdToOpenInCodex != null) {
                        OutlinedButton(
                            onClick = onOpenInCodex,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, LuminaCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Edit in Codex", color = LuminaCyan, maxLines = 1)
                        }
                    }
                    Button(
                        onClick = onApplyFix,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = ObsidianAbyss, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Apply Fix Now",
                            color = ObsidianAbyss,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GraphLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun StatSummaryPill(
    label: String,
    value: String,
    sub: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
