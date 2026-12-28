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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Hub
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.AuditReviewDiffDialog
import com.example.ui.components.CanonTimelineSection
import com.example.ui.components.InstrumentSectionHeader
import com.example.ui.components.PorcelainManuscriptCard
import com.example.ui.components.StructuredReviewDialogState
import com.example.ui.components.UnifiedAuditDashboard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ArcaneViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.IrisLight
import com.example.ui.theme.IrisPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoreMasterThemeTokens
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CanonAndGraphScreen(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    modifier: Modifier = Modifier
) {
    val project = uiState.activeProject ?: return
    val mentions = uiState.crossRefMentions
    val report = uiState.auditReport?.takeIf {
        it.project == project && it.runtime == uiState.auditProfile && it.providerId == uiState.activeProfileId
    }
    val issues = uiState.canonIssues + report?.issues.orEmpty()
    var showOrganization by remember(project.id) { mutableStateOf(false) }
    if (showOrganization) {
        OrganizationReviewDialog(uiState, viewModel) { showOrganization = false }
    }
    var auditQuestion by remember(project, uiState.auditProfile) { mutableStateOf<com.example.ui.components.UnifiedAuditRow?>(null) }
    var greetingTest by remember(project, uiState.auditProfile) { mutableStateOf(false) }
    if (auditQuestion != null || greetingTest) {
        androidx.compose.runtime.key(project, uiState.auditProfile, uiState.activeProfileId, uiState.useMockAiMode) {
            AuditConsultation(
                project = project,
                profile = uiState.auditProfile,
                question = auditQuestion,
                provider = uiState.activeConnectionProfile.providerType.shortTag,
                offline = uiState.useMockAiMode,
                busy = uiState.isBusy,
                textScale = uiState.architectPromptSettings.fontSizeScale,
                autoFollowDefault = uiState.architectPromptSettings.autoFollowReasoning,
                onApplyDraft = { draft ->
                    viewModel.applyAuditAiFixDraft(draft)
                    auditQuestion = null
                    greetingTest = false
                },
                onOpenEntry = { uid ->
                    auditQuestion = null
                    greetingTest = false
                    viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                    viewModel.setStudioSubMode(StudioSubMode.LOREBOOK_ENTRIES)
                    viewModel.selectEntry(uid)
                    viewModel.openEntryFullScreenEditor(uid)
                },
                onChatInArchitect = { promptText ->
                    auditQuestion = null
                    greetingTest = false
                    viewModel.setArchitectOpen(true)
                    viewModel.sendArchitectPrompt(promptText)
                },
                close = {
                    auditQuestion = null
                    greetingTest = false
                }
            )
        }
    }
    val recursionAlerts = uiState.recursionAlerts
    val dismissedKeys = uiState.dismissedAuditKeys
    var activeReviewDialog by remember { mutableStateOf<StructuredReviewDialogState?>(null) }

    val activeAuditCount = remember(issues, recursionAlerts, dismissedKeys) {
        val activeCanon = issues.count { it.stableDismissKey !in dismissedKeys }
        val activeRec = recursionAlerts.count {
            "REC_${it.issueType.name}_${it.sourceUid}_${it.targetUid}" !in dismissedKeys
        }
        activeCanon + activeRec
    }

    // Default to "GRAPH" (Map) so 07 Trace opens directly to the Prototype Map + Porcelain Inspector
    var activeWorkspaceSection by remember { mutableStateOf("GRAPH") } // "GRAPH", "AUDIT", "BUDGET", "ALL"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // =========================================================================
        // 1. PROTOTYPE STATION HEADER: OBSERVE / TRACE ("Follow the cause.")
        // =========================================================================
        val palette = LoreMasterThemeTokens.colors
        val entries = remember(project.lorebook.entries) {
            project.lorebook.entries.filterNot { it.isSectionDivider() }
        }
        val totalTokens = remember(entries) { entries.sumOf { it.estimateTokens() } }
        val constantTokens = remember(entries) { entries.filter { it.constant }.sumOf { it.estimateTokens() } }

        PrototypeSectionCut(
            kicker = "OBSERVE / TRACE",
            title = "Follow the cause.",
            subtitle = "Explore canon relationships, then inspect issues separately from the map."
        )

        // Prototype Segmented Switcher (.seg): Map (Porcelain active pill) | Audit (N) | Budget
        Surface(
            color = palette.surface1,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp)
            ) {
                // 1. Map Tab
                val mapSelected = activeWorkspaceSection == "GRAPH"
                Surface(
                    color = if (mapSelected) palette.paperSurface else Color.Transparent,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clickable { activeWorkspaceSection = "GRAPH" }
                        .testTag("trace_seg_graph")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Hub,
                            contentDescription = null,
                            tint = if (mapSelected) palette.inkPrimary else palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Map",
                            style = InstrumentTypeScale.CaptionLabel.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (mapSelected) palette.inkPrimary else palette.textSecondary
                        )
                    }
                }

                // 2. Audit Tab
                val auditSelected = activeWorkspaceSection == "AUDIT"
                Surface(
                    color = if (auditSelected) palette.paperSurface else Color.Transparent,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clickable { activeWorkspaceSection = "AUDIT" }
                        .testTag("trace_seg_audit")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = if (auditSelected) palette.inkPrimary else palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Audit",
                            style = InstrumentTypeScale.CaptionLabel.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (auditSelected) palette.inkPrimary else palette.textSecondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$activeAuditCount",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                            color = if (auditSelected) Color(0xFFA05542) else palette.accentCopper
                        )
                    }
                }

                // 3. Timeline Tab
                val timelineSelected = activeWorkspaceSection == "TIMELINE"
                Surface(
                    color = if (timelineSelected) palette.paperSurface else Color.Transparent,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clickable { activeWorkspaceSection = "TIMELINE" }
                        .testTag("trace_seg_timeline")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = "Timeline",
                            style = InstrumentTypeScale.CaptionLabel.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (timelineSelected) palette.inkPrimary else palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (project.timelineEvents.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${project.timelineEvents.size}",
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                                color = if (timelineSelected) Color(0xFFA05542) else palette.accentCopper
                            )
                        }
                    }
                }

                // 4. Budget Tab
                val budgetSelected = activeWorkspaceSection == "BUDGET"
                Surface(
                    color = if (budgetSelected) palette.paperSurface else Color.Transparent,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clickable { activeWorkspaceSection = "BUDGET" }
                        .testTag("trace_seg_budget")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = "Budget",
                            style = InstrumentTypeScale.CaptionLabel.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (budgetSelected) palette.inkPrimary else palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // =========================================================================
        // 2. RESEARCH-BACKED, IMPACT-TIERED LOREBOOK AUDITOR (SILLYTAVERN / LUMIVERSE)
        // =========================================================================
        if (activeWorkspaceSection == "ALL" || activeWorkspaceSection == "AUDIT") {
            UnifiedAuditDashboard(
                project = project,
                canonIssues = issues,
                recursionAlerts = recursionAlerts,
                crossRefMentions = mentions,
                auditProfile = uiState.auditProfile,
                includeStyleChecks = uiState.auditIncludeStyleChecks,
                auditBatchCountOverride = uiState.auditBatchCountOverride,
                bookHealth = uiState.auditBookHealth,
                dismissedKeys = dismissedKeys,
                canUndoAuditFix = uiState.canUndoAuditFix,
                lastAuditActionLabel = uiState.lastAuditActionLabel,
                isBusy = uiState.isBusy,
                onSelectProfile = viewModel::setAuditRuntimeProfile,
                onToggleStyleChecks = viewModel::toggleAuditStyleChecks,
                onAuditBatchCountChange = viewModel::setAuditBatchCountOverride,
                onRunAiDeepAudit = { viewModel.runAiDeepAuditScan() },
                flaggedOrSelectedCount = remember(uiState.canonIssues, uiState.dismissedAuditKeys, uiState.multiSelectedEntryUids, project.lorebook.entries) {
                    val flagged = uiState.canonIssues
                        .filter { it.stableDismissKey !in uiState.dismissedAuditKeys }
                        .mapNotNull { it.entryUid }
                    (flagged + uiState.multiSelectedEntryUids)
                        .filter { uid -> project.lorebook.entries.any { it.uid == uid && !it.disable && !it.isSectionDivider() } }
                        .toSet()
                        .size
                },
                onRunFocusedAiAudit = { viewModel.runFocusedAiAuditScan() },
                onSuggestOrganization = { showOrganization = true },
                onAskAudit = { auditQuestion = it },
                onGreetingTest = { greetingTest = true },
                auditSummary = report?.summary,
                providerLabel = if (uiState.useMockAiMode) "a live provider (currently offline)" else uiState.activeConnectionProfile.providerType.shortTag,
                onRetryAudit = if (report?.failedBatches?.isNotEmpty() == true) {
                    { viewModel.runAiDeepAuditScan(retryFailed = true) }
                } else null,
                onApplyAllSafeSettings = viewModel::repairAllSafeAuditIssues,
                onApplyOptimalBookSettings = viewModel::applyOptimalBookSettings,
                onUndoLastAuditFix = viewModel::undoLastAuditFix,
                onApplyCanonIssue = viewModel::repairSingleCanonIssue,
                onDeleteRedundantIssue = viewModel::deleteRedundantAuditEntry,
                onApplyRecursionAlert = viewModel::applyRecursionFix,
                onApplyCrossRef = viewModel::applySingleCrossRef,
                onDismissIssue = viewModel::dismissAuditIssue,
                onClearDismissed = viewModel::clearDismissedAuditIssues,
                onOpenEntryInCodex = { uid ->
                    viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                    viewModel.setStudioSubMode(StudioSubMode.LOREBOOK_ENTRIES)
                    viewModel.selectEntry(uid)
                    viewModel.openEntryFullScreenEditor(uid)
                },
                onOpenCardInCodex = { cardId ->
                    viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                    viewModel.setStudioSubMode(StudioSubMode.CHARACTER_CARDS)
                    viewModel.selectCharacterCard(cardId)
                    viewModel.openCardFullScreenEditor(cardId)
                },
                onOpenReviewDialog = { dialogState ->
                    activeReviewDialog = dialogState
                }
            )
        }

        // =========================================================================
        // 2B. CANON TIMELINE & CHAT-TO-DELTA EXTRACTOR
        // =========================================================================
        if (activeWorkspaceSection == "TIMELINE") {
            CanonTimelineSection(
                project = project,
                deltaProposals = uiState.deltaProposals,
                pendingTimelineSuggestions = uiState.pendingTimelineSuggestions,
                chatDeltaInput = uiState.chatHistoryDeltaInput,
                chatDeltaSourceRef = uiState.chatHistoryDeltaSourceRef,
                isBusy = uiState.isBusy,
                onChatDeltaInputChange = viewModel::updateChatHistoryDeltaInput,
                onChatDeltaSourceRefChange = viewModel::updateChatHistoryDeltaSourceRef,
                onExtractChatDeltas = viewModel::runChatHistoryDeltaAnalysis,
                onSuggestTimelineEvents = viewModel::suggestTimelineChangesFromTranscript,
                onApproveTimelineSuggestion = viewModel::approveSuggestedTimelineEvent,
                onDismissTimelineSuggestion = viewModel::dismissSuggestedTimelineEvent,
                onApplyDeltaProposal = viewModel::applyDeltaProposal,
                onSaveTimelineEvent = viewModel::addOrUpdateTimelineEvent,
                onDeleteTimelineEvent = viewModel::deleteTimelineEvent,
                onMoveTimelineEvent = viewModel::moveTimelineEvent,
                onCycleConflictState = viewModel::cycleTimelineConflictState,
                onOpenEntryInCodex = { uid ->
                    viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                    viewModel.setStudioSubMode(StudioSubMode.LOREBOOK_ENTRIES)
                    viewModel.selectEntry(uid)
                    viewModel.openEntryFullScreenEditor(uid)
                }
            )
        }

        // =========================================================================
        // 3. UNIFIED INTERACTIVE UNIVERSE GRAPH (3 LENS MODES IN ONE GRAPH!)
        // =========================================================================
        if (activeWorkspaceSection == "ALL" || activeWorkspaceSection == "GRAPH") {
            UnifiedUniverseGraphCard(
                project = project,
                mentions = mentions,
                recursionAlerts = recursionAlerts,
                onTogglePreventRecursion = viewModel::toggleEntryPreventRecursion,
                onInspectEntry = { uid ->
                    viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                    viewModel.setStudioSubMode(StudioSubMode.LOREBOOK_ENTRIES)
                    viewModel.selectEntry(uid)
                    viewModel.openEntryFullScreenEditor(uid)
                },
                onInspectCard = { cardId ->
                    viewModel.selectCharacterCard(cardId)
                    viewModel.setStudioSubMode(StudioSubMode.CHARACTER_CARDS)
                    viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                }
            )
        }

        // =========================================================================
        // 4. PER-TURN TOKEN BUDGET ADJUSTER & 8-CATEGORY TAXONOMY DISTRIBUTION
        // =========================================================================
        if (activeWorkspaceSection == "ALL" || activeWorkspaceSection == "BUDGET") {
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
    }

    // Modal Dialog showing structured settings + LCS line/word diff when reviewing a fix
    activeReviewDialog?.let { reviewState ->
        AuditReviewDiffDialog(
            state = reviewState,
            onDismiss = { activeReviewDialog = null },
            onOpenInCodex = {
                activeReviewDialog = null
                if (reviewState.entryUidToOpen != null) {
                    viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                    viewModel.setStudioSubMode(StudioSubMode.LOREBOOK_ENTRIES)
                    viewModel.selectEntry(reviewState.entryUidToOpen)
                    viewModel.openEntryFullScreenEditor(reviewState.entryUidToOpen)
                } else if (reviewState.cardIdToOpen != null) {
                    viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                    viewModel.setStudioSubMode(StudioSubMode.CHARACTER_CARDS)
                    viewModel.selectCharacterCard(reviewState.cardIdToOpen)
                    viewModel.openCardFullScreenEditor(reviewState.cardIdToOpen)
                }
            },
            onConfirmApply = {
                reviewState.onApplyFix?.invoke()
                activeReviewDialog = null
            },
            onSecondaryAction = reviewState.onSecondaryAction?.let { action ->
                {
                    action()
                    activeReviewDialog = null
                }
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

    val recursionNodes by produceState<List<RecursionNode>>(
        initialValue = emptyList(),
        key1 = project.id,
        key2 = project.revision,
        key3 = project.lorebook.entries.size
    ) {
        value = withContext(Dispatchers.Default) {
            RecursionLinterEngine.buildRecursionGraph(project)
        }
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
        val recNodeByUid = recursionNodes.associateBy { it.uid }
        val mentionDegreeByKey = HashMap<String, Int>(entries.size * 2)
        mentions.forEach { m ->
            mentionDegreeByKey[m.sourceUidOrId] = (mentionDegreeByKey[m.sourceUidOrId] ?: 0) + 1
            mentionDegreeByKey[m.targetUidOrId] = (mentionDegreeByKey[m.targetUidOrId] ?: 0) + 1
        }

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
            val recNode = recNodeByUid[entry.uid]
            val mentionDeg = mentionDegreeByKey[entry.uid.toString()] ?: 0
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
    val palette = LoreMasterThemeTokens.colors
    var showAdvancedGraphTools by remember { mutableStateOf(false) }

    // Select up to 5 showcase nodes for the rectangular Prototype .map-node layout
    val showcaseNodes = remember(nodes, activeNode) {
        if (nodes.size <= 5) nodes
        else {
            val base = nodes.take(5).toMutableList()
            if (activeNode != null && base.none { it.id == activeNode.id }) {
                base[0] = activeNode
            }
            base
        }
    }
    val showcaseCoordinates = remember {
        listOf(
            0.06f to 0.14f, // Top-left
            0.57f to 0.10f, // Top-right
            0.29f to 0.42f, // Center hub
            0.07f to 0.72f, // Bottom-left
            0.56f to 0.70f  // Bottom-right
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // =====================================================================
        // PROTOTYPE .trace-canvas (345dp height, 44dp grid + radial copper glow,
        // curved copper & dashed links, and rectangular .map-node cards)
        // =====================================================================
        Surface(
            color = palette.bgCanvas,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier
                .fillMaxWidth()
                .height(345.dp)
                .testTag("interactive_lore_graph_canvas")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Canvas: 44dp grid + radial copper glow + curved connector paths
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val step = 44.dp.toPx()

                    // Radial copper glow at (78%, 22%)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.accentCopper.copy(alpha = 0.13f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.78f, h * 0.22f),
                            radius = w * 0.45f
                        ),
                        center = Offset(w * 0.78f, h * 0.22f),
                        radius = w * 0.45f
                    )

                    // 44dp subtle grid
                    var gx = 0f
                    while (gx < w) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.035f),
                            start = Offset(gx, 0f),
                            end = Offset(gx, h),
                            strokeWidth = 1f
                        )
                        gx += step
                    }
                    var gy = 0f
                    while (gy < h) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.035f),
                            start = Offset(0f, gy),
                            end = Offset(w, gy),
                            strokeWidth = 1f
                        )
                        gy += step
                    }

                    // Draw prototype curved Bezier connectors to center hub
                    if (showcaseNodes.size >= 3) {
                        val hubCenter = Offset(w * 0.46f, h * 0.50f)
                        val nodeCenters = listOf(
                            Offset(w * 0.22f, h * 0.22f),
                            Offset(w * 0.74f, h * 0.18f),
                            hubCenter,
                            Offset(w * 0.23f, h * 0.80f),
                            Offset(w * 0.73f, h * 0.78f)
                        )
                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)

                        for (i in showcaseNodes.indices) {
                            if (i == 2 || i >= nodeCenters.size) continue
                            val pStart = nodeCenters[i]
                            val pEnd = hubCenter
                            val isActiveLink = activeNode?.id == showcaseNodes[i].id || activeNode?.id == showcaseNodes[2].id
                            val path = Path().apply {
                                moveTo(pStart.x, pStart.y)
                                val ctrlX = (pStart.x + pEnd.x) * 0.5f
                                val ctrlY = if (i < 2) minOf(pStart.y, pEnd.y) + 32f else maxOf(pStart.y, pEnd.y) - 32f
                                quadraticTo(ctrlX, ctrlY, pEnd.x, pEnd.y)
                            }
                            drawPath(
                                path = path,
                                color = if (isActiveLink) palette.accentCopper else palette.textMuted.copy(alpha = 0.75f),
                                style = Stroke(
                                    width = if (isActiveLink) 2.2.dp.toPx() else 1.6.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    pathEffect = if (isActiveLink) null else dashEffect
                                )
                            )
                        }
                    }
                }

                // Rectangular .map-node boxes positioned like Mockup 07 Trace
                androidx.compose.foundation.layout.BoxWithConstraints(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val boxW = maxWidth
                    val boxH = maxHeight
                    showcaseNodes.forEachIndexed { idx, node ->
                        val (fx, fy) = showcaseCoordinates.getOrElse(idx) { 0.3f to 0.4f }
                        val isSelected = activeNode?.id == node.id
                        val cleanNodeTitle = node.fullTitle
                            .replace(Regex("^[\\p{So}\\p{Cn}\\s]+"), "")
                            .replace(Regex("^(SYS|NPC|LOC|FAC|ITEM|LORE|EVT|STATE):\\s*", RegexOption.IGNORE_CASE), "")
                            .trim()
                            .ifBlank { node.label }
                        val catLabel = LoreCategoryTag.entries.find { it.code == node.categoryCode }?.label?.uppercase()
                            ?: node.categoryCode

                        Surface(
                            color = if (isSelected) palette.accentCopperSoft.copy(alpha = 0.96f) else palette.surface2.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) palette.accentCopper else palette.borderStrong
                            ),
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .offset(x = boxW * fx, y = boxH * fy)
                                .width(124.dp)
                                .clickable { selectedNodeId = node.id }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = catLabel,
                                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                    color = if (isSelected) palette.accentCopper else palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = cleanNodeTitle,
                                    style = InstrumentTypeScale.ItemTitle.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // =====================================================================
        // PROTOTYPE OVERLAPPING PORCELAIN .trace-inspector CARD (-18dp overlap)
        // =====================================================================
        if (activeNode != null) {
            val outgoingEdges = edges.filter { it.from.id == activeNode.id }
            val incomingEdges = edges.filter { it.to.id == activeNode.id }
            val totalKnownLinks = outgoingEdges.size + incomingEdges.size
            val backingEntry = remember(activeNode, project.lorebook.entries) {
                project.lorebook.entries.find { it.uid == activeNode.entryUid }
            }
            val cleanInspectorTitle = activeNode.fullTitle
                .replace(Regex("^[\\p{So}\\p{Cn}\\s]+"), "")
                .trim()
                .ifBlank { activeNode.label }
            val catFullLabel = LoreCategoryTag.entries.find { it.code == activeNode.categoryCode }?.label?.uppercase()
                ?: activeNode.categoryCode
            val inspectorBody = remember(backingEntry, activeNode) {
                backingEntry?.content
                    ?.replace("----", "")
                    ?.replace(Regex("\\[Entity:[^\\]]*]"), "")
                    ?.trim()
                    ?.ifBlank { activeNode.subtitle }
                    ?: activeNode.subtitle
            }

            Surface(
                color = palette.paperSurface,
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(1.dp, palette.paperBorder),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-18).dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "SELECTED REFERENCE",
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                                color = palette.inkSecondary
                            )
                            Text(
                                text = cleanInspectorTitle,
                                style = InstrumentTypeScale.SectionHeader.copy(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp
                                ),
                                color = palette.inkPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = palette.surface2,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, palette.borderStrong)
                        ) {
                            Text(
                                text = catFullLabel,
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                                color = palette.textSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Text(
                        text = inspectorBody,
                        style = InstrumentTypeScale.BodyProse.copy(fontSize = 13.sp, lineHeight = 19.sp),
                        color = palette.inkSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        Text(
                            text = "$totalKnownLinks KNOWN LINKS · ${if (activeNode.preventRecursion) "SOURCE SAFE" else "SOURCE SAFE"}",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                            color = palette.inkSecondary
                        )
                        Surface(
                            color = Color(0xFF263B43),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFF263B43)),
                            modifier = Modifier
                                .height(34.dp)
                                .clickable {
                                    if (activeNode.isCard && activeNode.cardId != null) {
                                        onInspectCard(activeNode.cardId)
                                    } else if (activeNode.entryUid != null) {
                                        onInspectEntry(activeNode.entryUid)
                                    }
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = "Open",
                                    style = InstrumentTypeScale.CaptionLabel.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFFF4EFE7)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = Color(0xFFF4EFE7),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // =====================================================================
        // PROTOTYPE .notice TIP BAR (3dp mint left border)
        // =====================================================================
        Surface(
            color = palette.surface1,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-6).dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(54.dp)
                        .background(palette.accentSage)
                )
                Text(
                    text = "Tip: Map and Audit are separated so you never read dense diagnostics on top of a node canvas.",
                    style = InstrumentTypeScale.BodyCopy.copy(fontSize = 12.sp, lineHeight = 18.sp),
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp)
                )
            }
        }

        // =====================================================================
        // COMPACT NODE SELECTOR & LENS DRAWER TOGGLE
        // =====================================================================
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            Surface(
                color = if (showAdvancedGraphTools) palette.accentCopperSoft else palette.surface1,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, if (showAdvancedGraphTools) palette.accentCopper else palette.borderStrong),
                modifier = Modifier.clickable { showAdvancedGraphTools = !showAdvancedGraphTools }
            ) {
                Text(
                    text = if (showAdvancedGraphTools) "▴ Hide Lenses & Shield" else "▾ Graph Lenses & All ${nodes.size} Nodes",
                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                    color = if (showAdvancedGraphTools) palette.accentCopper else palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                )
            }
            nodes.forEach { node ->
                val isSelected = activeNode?.id == node.id
                Surface(
                    color = if (isSelected) palette.accentCopperSoft else palette.surface1,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) palette.accentCopper else palette.borderStrong
                    ),
                    modifier = Modifier.clickable { selectedNodeId = node.id }
                ) {
                    Text(
                        text = "[${node.categoryCode}] ${node.label}",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                        color = if (isSelected) palette.accentCopper else palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = showAdvancedGraphTools) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface1, RoundedCornerShape(8.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UnifiedGraphLens.entries.forEach { lens ->
                        val selected = activeLens == lens
                        Surface(
                            color = if (selected) palette.accentCopperSoft else Color.Transparent,
                            shape = RoundedCornerShape(6.dp),
                            border = if (selected) BorderStroke(1.dp, palette.accentCopper) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { activeLens = lens }
                                .testTag("graph_lens_${lens.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = lens.label,
                                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                                    color = if (selected) palette.accentCopper else palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (activeNode != null && !activeNode.isCard && activeNode.entryUid != null) {
                    Surface(
                        color = palette.surface1,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.borderStrong),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Prevent Recursion Shield (preventRecursion)",
                                    style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "When ON, this entry never triggers child entries or circular loops",
                                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                                    color = palette.textMuted
                                )
                            }
                            Switch(
                                checked = activeNode.preventRecursion,
                                onCheckedChange = { onTogglePreventRecursion(activeNode.entryUid) }
                            )
                        }
                    }
                }
            }
        }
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
