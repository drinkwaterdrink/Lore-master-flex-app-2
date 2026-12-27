package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DensityMedium
import androidx.compose.material.icons.filled.DensitySmall
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.UniversalExporter
import com.example.model.LoreKeywordValidator
import com.example.model.CrossRefMention
import com.example.model.DreamWeaverBook
import com.example.model.EntryTemplateType
import com.example.model.EventGroupPreset
import com.example.model.EventOutcomeItem
import com.example.model.KanbanPriorityTier
import com.example.model.LoreCategoryTag
import com.example.model.LorebookSortOption
import com.example.model.LorebookStatusFilter
import com.example.model.NamingTaxonomyStyle
import com.example.model.STCharacterFilter
import com.example.model.STEntry
import com.example.model.SelectiveLogicType
import com.example.model.SmartCollectionKind
import com.example.model.WritingSelectionEdit
import com.example.model.WritingStudioPass
import com.example.ui.components.EntityTypeBadge
import com.example.ui.components.InstrumentSectionHeader
import com.example.ui.components.InstrumentSurfaceCard
import com.example.ui.components.KeywordTagEditor
import com.example.ui.components.PorcelainSpecimenCard
import com.example.ui.components.ProgressiveDisclosureAccordion
import com.example.ui.components.StateSemanticsBadge
import com.example.ui.components.StateSemanticsKind
import com.example.ui.components.accentColor
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoreMasterThemeTokens
import com.example.viewmodel.LoreMasterUiState
import com.example.viewmodel.LoreMasterViewModel
import com.example.viewmodel.MainWorkspaceTab
import com.example.viewmodel.StudioSubMode

/**
 * 03 CODEX & 04 ENTRY EDITOR — Tactile Instrument Implementation
 * Strictly modeled on LoreMaster_Approved_Interactive_Prototype.html & LoreMaster_Repository_Feature_Audit.md:
 * - Preserves 100% of C01–C27 & K01–K13 features and all 39 STEntry fields.
 * - Supports 3 persisted density modes: Detailed (Porcelain Specimen + Numbered Index Shelf), Dense, and Compact.
 * - Adapts to 2-column Specimen + Index Shelf layout on medium/expanded screens (>= 700.dp).
 */
private val LeadingEmojiRegex = Regex("^[\\s\\p{So}\\p{Sk}\\p{Sm}\\uFE0F\\u20E3•·\\-*]+")

private fun String.cleanDisplayTitle(fallbackUid: Int): String {
    val cleaned = this.replace(LeadingEmojiRegex, "").trim()
    return cleaned.ifBlank { "Untitled Entry #$fallbackUid" }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LoreMasterThemeTokens.colors
    val project = uiState.activeProject ?: return
    val entries = project.lorebook.entries
    val folders = remember(entries) {
        entries.filterNot { it.isSectionDivider() }.map { it.folder.trim() }
            .filter { it.isNotEmpty() }.distinct().sorted()
    }
    var folderSelection by remember(project.id) { mutableStateOf<String?>(null) }
    val selectedFolder = folderSelection?.takeIf { it in folders }

    var showAddTemplateMenu by remember { mutableStateOf(false) }
    var showFindReplaceDialog by remember { mutableStateOf(false) }
    var showEventGroupDialog by remember { mutableStateOf(false) }
    var showBatchGroupAssignDialog by remember { mutableStateOf(false) }
    var showConfirmBulkDeleteDialog by remember { mutableStateOf(false) }
    var isMultiSelectMode by remember { mutableStateOf(false) }
    var showFilterAndToolsSheet by remember { mutableStateOf(false) }
    var showTokenBudgetEditor by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showStatusMenu by remember { mutableStateOf(false) }

    val selectedSortOption = uiState.lorebookSortOption
    val selectedStatusFilter = uiState.lorebookStatusFilter

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgCanvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ====================================================================
        // 04 FULL-SCREEN ENTRY EDITOR (When an entry is opened for editing)
        // ====================================================================
        val activeEntry = uiState.activeEntry
        if (uiState.studioSubMode == StudioSubMode.LOREBOOK_ENTRIES &&
            uiState.isEditingEntryFullScreen &&
            activeEntry != null
        ) {
            BackHandler { viewModel.closeEntryFullScreenEditor() }
            FullScreenEntryDetailEditor(
                entry = activeEntry,
                allEntries = entries,
                pendingEnhancedEntry = uiState.pendingEnhancedEntry,
                crossRefMentions = uiState.crossRefMentions.filter {
                    it.sourceUidOrId == activeEntry.uid.toString() || it.targetUidOrId == activeEntry.uid.toString()
                },
                blindSpotSuggestions = uiState.blindSpotSuggestions[activeEntry.uid].orEmpty(),
                canUndo = uiState.canUndo,
                onUndo = viewModel::undo,
                onBack = viewModel::closeEntryFullScreenEditor,
                onUpdateEntry = viewModel::updateEntry,
                onDuplicate = { viewModel.duplicateEntry(activeEntry.uid) },
                onDelete = {
                    viewModel.deleteEntry(activeEntry.uid)
                    viewModel.closeEntryFullScreenEditor()
                },
                onPromoteToCard = { viewModel.promoteEntryToCharacterCard(activeEntry) },
                onAiEnhance = viewModel::runAiEntryEnhancement,
                onOpenArchitect = { viewModel.setArchitectOpen(true) },
                onAcceptPending = viewModel::acceptPendingEntryEnhancement,
                onRejectPending = viewModel::rejectPendingEntryEnhancement,
                onApplyCrossRef = viewModel::applySingleCrossRef,
                onOpenLinkedEntry = { targetUid -> viewModel.openEntryFullScreenEditor(targetUid) },
                onOpenTraceStation = {
                    viewModel.closeEntryFullScreenEditor()
                    viewModel.setMainTab(MainWorkspaceTab.CANON_GRAPH)
                },
                onSplitNpc = { viewModel.splitNpcEntry(activeEntry.uid) },
                pendingWritingEdit = uiState.pendingWritingEdit,
                isRunningWritingStudio = uiState.isRunningWritingStudio,
                onRunWritingPass = { pass, customInstruction ->
                    viewModel.requestWritingStudioPass(activeEntry.uid, pass, customInstruction)
                },
                onCancelWritingPass = viewModel::cancelWritingStudioPass,
                onApplyWritingEdit = { viewModel.applyPendingWritingStudioEdit() },
                onDismissWritingEdit = viewModel::dismissWritingStudioEdit,
                onAutoSplitOversized = { splitIndex, p1, p2, preserve ->
                    viewModel.autoSplitOversizedEntry(activeEntry.uid, splitIndex, p1, p2, preserve)
                },
                onGenerateBlindSpotSynonyms = { viewModel.generateBlindSpotSynonymsForEntry(activeEntry.uid) },
                onAddBlindSpotKey = { kw -> viewModel.addBlindSpotKeywordToEntry(activeEntry.uid, kw) },
                onAutoContextualize = { viewModel.autoContextualizeSingleEntry(activeEntry.uid) },
                onMoveToKanbanTier = { tier -> viewModel.moveEntryToKanbanTier(activeEntry.uid, tier) }
            )
            return@Column
        }

        // ====================================================================
        // FULL-SCREEN CHARACTER CARD EDITOR (When a card is opened)
        // ====================================================================
        if (uiState.studioSubMode == StudioSubMode.CHARACTER_CARDS &&
            uiState.isEditingCardFullScreen &&
            uiState.activeCard != null
        ) {
            CharacterCardStudioSection(
                project = project,
                activeCard = uiState.activeCard,
                isEditingFullScreen = true,
                onSelectCard = viewModel::selectCharacterCard,
                onOpenCardFullScreen = viewModel::openCardFullScreenEditor,
                onCloseCardFullScreen = viewModel::closeCardFullScreenEditor,
                onAddCard = viewModel::addNewCharacterCard,
                onUpdateCard = viewModel::updateCharacterCard,
                onDeleteCard = viewModel::deleteCharacterCard,
                onSyncWithLorebook = viewModel::syncCharacterCardWithLorebook,
                onJumpToLoreEntry = { uid ->
                    viewModel.setStudioSubMode(StudioSubMode.LOREBOOK_ENTRIES)
                    viewModel.openEntryFullScreenEditor(uid)
                },
                slimDownResult = uiState.lastCardSlimDownResult,
                onRunSlimDown = viewModel::runCharacterCardSlimDown,
                onApplySlimDown = viewModel::applyCardSlimDownResult,
                onDismissSlimDown = viewModel::dismissCardSlimDownResult,
                onReplaceCardPortraitBytes = viewModel::updateActiveCardPortraitBytes,
                onResetCardPortrait = viewModel::clearActiveCardCustomPortrait
            )
            return@Column
        }

        // ====================================================================
        // 03 CODEX — PROTOTYPE HEADER (.codex-head)
        // ====================================================================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(21.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(palette.accentCopper)
                    )
                    Text(
                        text = "WORKSPACE / CODEX",
                        style = InstrumentTypeScale.MonoBadge.copy(letterSpacing = 1.0.sp),
                        color = palette.accentCopper
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "The cabinet.",
                    style = InstrumentTypeScale.DisplayHero.copy(
                        fontSize = 31.sp,
                        lineHeight = 33.sp,
                        letterSpacing = (-1.6).sp
                    ),
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Entries and character cards. Full detail when you need it; one tap to compact.",
                    style = InstrumentTypeScale.CaptionLabel.copy(fontSize = 12.sp, lineHeight = 19.sp),
                    color = palette.textSecondary
                )
            }

            // Right Quick Add Button (.codex-head .icon button)
            Box {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable {
                            if (uiState.studioSubMode == StudioSubMode.CHARACTER_CARDS) {
                                viewModel.addNewCharacterCard()
                            } else {
                                showAddTemplateMenu = true
                            }
                        }
                        .testTag("add_entry_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add new entry",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                DropdownMenu(
                    expanded = showAddTemplateMenu,
                    onDismissRequest = { showAddTemplateMenu = false }
                ) {
                    EntryTemplateType.entries.forEach { tpl ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EntityTypeBadge(type = tpl)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(tpl.label)
                                }
                            },
                            onClick = {
                                showAddTemplateMenu = false
                                viewModel.addNewEntry(tpl)
                            }
                        )
                    }
                }
            }
        }

        val nonDividerEntries = remember(entries) { entries.filterNot { it.isSectionDivider() } }
        val constantTokens = remember(nonDividerEntries) {
            nonDividerEntries.filter { it.constant && !it.disable }.sumOf { it.estimateTokens() }
        }
        val totalArchiveTokens = remember(nonDividerEntries) {
            nonDividerEntries.sumOf { it.estimateTokens() }
        }
        val availableGroups = remember(nonDividerEntries) {
            listOf("ALL") + nonDividerEntries.mapNotNull { it.group.trim().takeIf { g -> g.isNotBlank() } }.distinct().sorted()
        }

        val flaggedEntryUids = remember(uiState.canonIssues, uiState.recursionAlerts) {
            (uiState.canonIssues.mapNotNull { it.entryUid } + uiState.recursionAlerts.map { it.targetUid }).toSet()
        }
        val activeFilterCount = (if (uiState.selectedCategoryFilter != null) 1 else 0) +
            (if (selectedStatusFilter != LorebookStatusFilter.ALL) 1 else 0) +
            (if (uiState.selectedGroupFilter != "ALL") 1 else 0) +
            (if (uiState.selectedDreamWeaverBook != DreamWeaverBook.ALL) 1 else 0) +
            (if (selectedFolder != null) 1 else 0) +
            (if (uiState.activeSmartCollection != null) 1 else 0) +
            (if (isMultiSelectMode) 1 else 0)

        // ====================================================================
        // 1. SEARCH FIELD (.index-field) — 45dp height, #212733 surface, 8dp radius
        // ====================================================================
        Surface(
            color = palette.surface1,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier
                .fillMaxWidth()
                .height(45.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 13.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search entries",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (uiState.searchQuery.isEmpty()) {
                        Text(
                            text = "Search names, trigger keys, lore...",
                            style = InstrumentTypeScale.BodyStandard.copy(fontSize = 14.sp),
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        singleLine = true,
                        textStyle = InstrumentTypeScale.BodyStandard.copy(
                            fontSize = 14.sp,
                            color = palette.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("entry_search_input")
                    )
                }
                if (uiState.searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = palette.textSecondary,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { viewModel.setSearchQuery("") }
                    )
                }
            }
        }

        // ====================================================================
        // 2. CODEX OPTIONS (.codex-options) — .type-tabs on left, .density-toggle on right
        // ====================================================================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: .type-tabs (Entries | Cards)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val entriesSelected = uiState.studioSubMode == StudioSubMode.LOREBOOK_ENTRIES
                Surface(
                    color = if (entriesSelected) palette.accentSageSoft else palette.surface1,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(
                        1.dp,
                        if (entriesSelected) palette.accentSage.copy(alpha = 0.45f) else palette.borderStrong
                    ),
                    modifier = Modifier
                        .height(34.dp)
                        .clickable { viewModel.setStudioSubMode(StudioSubMode.LOREBOOK_ENTRIES) }
                        .testTag("studio_submode_lorebook")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = "Entries",
                            style = InstrumentTypeScale.CaptionLabel.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (entriesSelected) palette.accentSage else palette.textSecondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${nonDividerEntries.size}",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 11.sp),
                            color = if (entriesSelected) palette.accentSage else palette.textMuted
                        )
                    }
                }

                val cardsSelected = uiState.studioSubMode == StudioSubMode.CHARACTER_CARDS
                Surface(
                    color = if (cardsSelected) palette.accentSageSoft else palette.surface1,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(
                        1.dp,
                        if (cardsSelected) palette.accentSage.copy(alpha = 0.45f) else palette.borderStrong
                    ),
                    modifier = Modifier
                        .height(34.dp)
                        .clickable { viewModel.setStudioSubMode(StudioSubMode.CHARACTER_CARDS) }
                        .testTag("studio_submode_cards")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = "Cards",
                            style = InstrumentTypeScale.CaptionLabel.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (cardsSelected) palette.accentSage else palette.textSecondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${project.characterCards.size}",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 11.sp),
                            color = if (cardsSelected) palette.accentSage else palette.textMuted
                        )
                    }
                }
            }

            // Right: .density-toggle (Detailed | Compact | Dense) + Filter/Tools Icon
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val densities = listOf(
                    Triple("DETAILED", Icons.Default.Layers, "Detailed Specimen + Shelf"),
                    Triple("COMPACT", Icons.Default.DensityMedium, "Compact Index List"),
                    Triple("DENSE", Icons.Default.DensitySmall, "Dense Instrument Cards")
                )
                densities.forEach { (modeKey, icon, desc) ->
                    val isCurrent = uiState.codexDensity == modeKey
                    Surface(
                        color = if (isCurrent) palette.accentCopperSoft else palette.surface1,
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) palette.accentCopper else palette.borderStrong
                        ),
                        modifier = Modifier
                            .size(width = 39.dp, height = 36.dp)
                            .clickable { viewModel.setCodexDensity(modeKey) }
                            .testTag("codex_density_${modeKey.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = desc,
                                tint = if (isCurrent) palette.accentCopper else palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Filter & Tools Drawer Toggle Icon Button
                Surface(
                    color = if (showFilterAndToolsSheet || activeFilterCount > 0) palette.accentCopperSoft else palette.surface1,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(
                        1.dp,
                        if (showFilterAndToolsSheet || activeFilterCount > 0) palette.accentCopper else palette.borderStrong
                    ),
                    modifier = Modifier
                        .size(width = 39.dp, height = 36.dp)
                        .clickable { showFilterAndToolsSheet = !showFilterAndToolsSheet }
                        .testTag("codex_filter_sheet_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Filters and Batch Tools",
                            tint = if (showFilterAndToolsSheet || activeFilterCount > 0) palette.accentCopper else palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // If Character Cards mode is active, render the Character Card Studio Section
        if (uiState.studioSubMode == StudioSubMode.CHARACTER_CARDS) {
            CharacterCardStudioSection(
                project = project,
                activeCard = uiState.activeCard,
                isEditingFullScreen = false,
                onSelectCard = viewModel::selectCharacterCard,
                onOpenCardFullScreen = viewModel::openCardFullScreenEditor,
                onCloseCardFullScreen = viewModel::closeCardFullScreenEditor,
                onAddCard = viewModel::addNewCharacterCard,
                onUpdateCard = viewModel::updateCharacterCard,
                onDeleteCard = viewModel::deleteCharacterCard,
                onSyncWithLorebook = viewModel::syncCharacterCardWithLorebook,
                onJumpToLoreEntry = { uid ->
                    viewModel.setStudioSubMode(StudioSubMode.LOREBOOK_ENTRIES)
                    viewModel.openEntryFullScreenEditor(uid)
                },
                slimDownResult = uiState.lastCardSlimDownResult,
                onRunSlimDown = viewModel::runCharacterCardSlimDown,
                onApplySlimDown = viewModel::applyCardSlimDownResult,
                onDismissSlimDown = viewModel::dismissCardSlimDownResult,
                onReplaceCardPortraitBytes = viewModel::updateActiveCardPortraitBytes,
                onResetCardPortrait = viewModel::clearActiveCardCustomPortrait
            )
            return@Column
        }

        // ====================================================================
        // LOREBOOK ENTRIES FILTERING & SORTING PIPELINE
        // ====================================================================
        val filteredEntries = remember(
            entries,
            uiState.searchQuery,
            uiState.selectedCategoryFilter,
            uiState.selectedGroupFilter,
            uiState.selectedDreamWeaverBook,
            selectedStatusFilter,
            selectedFolder,
            selectedSortOption,
            uiState.activeSmartCollection,
            flaggedEntryUids
        ) {
            val baseFiltered = entries.filter { entry ->
                if (selectedFolder != null && (entry.isSectionDivider() || entry.folder.trim() != selectedFolder)) {
                    return@filter false
                }
                if (entry.isSectionDivider()) {
                    if (uiState.searchQuery.isNotBlank() ||
                        selectedStatusFilter != LorebookStatusFilter.ALL ||
                        uiState.selectedGroupFilter != "ALL"
                    ) {
                        return@filter false
                    }
                    val catFilter = uiState.selectedCategoryFilter
                    if (catFilter != null) {
                        val targetFolder = when (catFilter) {
                            LoreCategoryTag.SYS, LoreCategoryTag.STATE -> 1
                            LoreCategoryTag.NPC -> 2
                            LoreCategoryTag.LOC -> 3
                            LoreCategoryTag.FAC, LoreCategoryTag.ITEM -> 4
                            LoreCategoryTag.LORE, LoreCategoryTag.EVT -> 5
                        }
                        return@filter entry.folderSectionIndex() == targetFolder
                    }
                    return@filter true
                }

                val matchesSearch = uiState.searchQuery.isBlank() ||
                    entry.comment.contains(uiState.searchQuery, ignoreCase = true) ||
                    entry.key.any { it.contains(uiState.searchQuery, ignoreCase = true) } ||
                    entry.keysecondary.any { it.contains(uiState.searchQuery, ignoreCase = true) } ||
                    entry.content.contains(uiState.searchQuery, ignoreCase = true)

                val matchesCategory = uiState.selectedCategoryFilter == null ||
                    entry.detectCategoryTag() == uiState.selectedCategoryFilter

                val matchesGroup = uiState.selectedGroupFilter == "ALL" ||
                    entry.group.equals(uiState.selectedGroupFilter, ignoreCase = true)

                val matchesBook = when (uiState.selectedDreamWeaverBook) {
                    DreamWeaverBook.ALL -> true
                    DreamWeaverBook.RULES -> entry.detectCategoryTag() in setOf(LoreCategoryTag.SYS, LoreCategoryTag.STATE)
                    DreamWeaverBook.ATLAS -> entry.detectCategoryTag() in setOf(LoreCategoryTag.LOC, LoreCategoryTag.FAC, LoreCategoryTag.ITEM, LoreCategoryTag.LORE)
                    DreamWeaverBook.CAST -> entry.detectCategoryTag() == LoreCategoryTag.NPC
                    DreamWeaverBook.DYNAMICS -> entry.detectCategoryTag() == LoreCategoryTag.EVT || entry.sticky > 0
                }

                val matchesStatus = when (selectedStatusFilter) {
                    LorebookStatusFilter.ALL -> true
                    LorebookStatusFilter.ENABLED_ONLY -> !entry.disable
                    LorebookStatusFilter.DISABLED_ONLY -> entry.disable
                    LorebookStatusFilter.CONSTANT_ONLY -> entry.constant && !entry.disable
                    LorebookStatusFilter.KEYWORD_ONLY -> !entry.constant && !entry.vectorized && !entry.disable
                    LorebookStatusFilter.VECTOR_ONLY -> entry.vectorized && !entry.disable
                }

                val matchesSmart = uiState.activeSmartCollection?.matches(entry, flaggedEntryUids) ?: true

                matchesSearch && matchesCategory && matchesGroup && matchesBook && matchesStatus && matchesSmart
            }

            when (selectedSortOption) {
                LorebookSortOption.CATEGORY_AND_PRIORITY -> {
                    baseFiltered.sortedWith(
                        compareBy<STEntry> { it.folderSectionIndex() }
                            .thenBy { if (it.isSectionDivider()) 0 else 1 }
                            .thenByDescending { it.order }
                            .thenBy { it.comment.lowercase() }
                    )
                }
                LorebookSortOption.PRIORITY_DESC -> {
                    baseFiltered.sortedWith(
                        compareByDescending<STEntry> { it.order }
                            .thenBy { if (it.isSectionDivider()) 0 else 1 }
                            .thenBy { it.uid }
                    )
                }
                LorebookSortOption.PRIORITY_ASC -> {
                    baseFiltered.sortedWith(
                        compareBy<STEntry> { it.order }
                            .thenBy { if (it.isSectionDivider()) 0 else 1 }
                            .thenBy { it.uid }
                    )
                }
                LorebookSortOption.TITLE_ASC -> {
                    baseFiltered.sortedWith(
                        compareBy<STEntry> { if (it.isSectionDivider()) 0 else 1 }
                            .thenBy { it.extractCoreEntityName().lowercase() }
                    )
                }
                LorebookSortOption.TITLE_DESC -> {
                    baseFiltered.sortedWith(
                        compareBy<STEntry> { if (it.isSectionDivider()) 0 else 1 }
                            .thenByDescending { it.extractCoreEntityName().lowercase() }
                    )
                }
                LorebookSortOption.TOKENS_DESC -> baseFiltered.sortedByDescending { it.estimateTokens() }
                LorebookSortOption.TOKENS_ASC -> baseFiltered.sortedBy { it.estimateTokens() }
                LorebookSortOption.UID_ASC -> baseFiltered.sortedBy { it.uid }
            }
        }

        if (folders.isNotEmpty()) {
            Text("Folders", style = InstrumentTypeScale.CaptionLabel, color = palette.textSecondary)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                FilterChip(selected = selectedFolder == null, onClick = { folderSelection = null },
                    label = { Text("All folders") })
                folders.forEach { folder ->
                    FilterChip(selected = selectedFolder == folder, onClick = { folderSelection = folder },
                        label = { Text(folder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.widthIn(max = 232.dp))
                }
            }
        }

        // ====================================================================
        // 3. CATEGORY & TOKEN TELEMETRY STRIP (.action-strip) — 29dp height, 6dp radius
        // ====================================================================
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            val allSelected = uiState.selectedCategoryFilter == null
            Surface(
                color = if (allSelected) palette.accentCopperSoft else palette.surface2,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(
                    1.dp,
                    if (allSelected) palette.accentCopper.copy(alpha = 0.55f) else palette.borderStrong
                ),
                modifier = Modifier
                    .height(29.dp)
                    .clickable { viewModel.setSelectedCategoryFilter(null) }
                    .testTag("category_filter_all")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 9.dp)
                ) {
                    Text(
                        text = "All",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                        color = if (allSelected) palette.accentCopper else palette.textSecondary
                    )
                }
            }

            LoreCategoryTag.entries.forEach { cat ->
                val count = nonDividerEntries.count { it.detectCategoryTag() == cat }
                if (count > 0 || uiState.selectedCategoryFilter == cat) {
                    val isSelected = uiState.selectedCategoryFilter == cat
                    Surface(
                        color = if (isSelected) palette.accentCopperSoft else palette.surface2,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) palette.accentCopper.copy(alpha = 0.55f) else palette.borderStrong
                        ),
                        modifier = Modifier
                            .height(29.dp)
                            .clickable {
                                viewModel.setSelectedCategoryFilter(if (isSelected) null else cat)
                            }
                            .testTag("category_filter_${cat.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 9.dp)
                        ) {
                            Text(
                                text = cat.label,
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                                color = if (isSelected) palette.accentCopper else palette.textSecondary
                            )
                        }
                    }
                }
            }

            // Token Budget Summary Chip (C24)
            Surface(
                color = palette.surface1,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(
                    1.dp,
                    if (constantTokens > project.lorebook.tokenBudget * 0.65) palette.accentBrass else palette.borderStrong
                ),
                modifier = Modifier
                    .height(29.dp)
                    .clickable { showTokenBudgetEditor = true }
                    .testTag("codex_token_budget_chip")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 9.dp)
                ) {
                    Text(
                        text = "⚡ ${constantTokens}/${project.lorebook.tokenBudget}T",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                        color = if (constantTokens > project.lorebook.tokenBudget * 0.65) palette.accentBrass else palette.textSecondary
                    )
                }
            }
        }

        // Smart Collections & Saved Searches Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmartCollectionKind.entries.forEach { collection ->
                val count = collection.countIn(entries, flaggedEntryUids)
                val selected = uiState.activeSmartCollection == collection
                if (count > 0 || selected) {
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setSmartCollection(if (selected) null else collection) },
                        label = {
                            Text(
                                text = "${collection.label} ($count)",
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp)
                            )
                        }
                    )
                }
            }
            uiState.savedCodexSearches.forEach { saved ->
                val isCurrent = uiState.searchQuery == saved.query &&
                    selectedStatusFilter == saved.statusFilter &&
                    selectedSortOption == saved.sortOption &&
                    uiState.activeSmartCollection == saved.smartCollection
                FilterChip(
                    selected = isCurrent,
                    onClick = { viewModel.applySavedCodexSearch(saved) },
                    label = {
                        Text(
                            text = "★ ${saved.name}",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp)
                        )
                    },
                    trailingIcon = {
                        Text(
                            text = "×",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 11.sp),
                            modifier = Modifier.clickable { viewModel.deleteSavedCodexSearch(saved.id) }
                        )
                    }
                )
            }
            if (uiState.searchQuery.isNotBlank() ||
                selectedStatusFilter != LorebookStatusFilter.ALL ||
                uiState.activeSmartCollection != null
            ) {
                TextButton(onClick = { viewModel.saveCurrentCodexSearch("") }) {
                    Text("+ Save search", style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp))
                }
            }
        }

        // ====================================================================
        // COLLAPSIBLE ADVANCED FILTERS, TAXONOMY & ORGANIZE SHEET
        // ====================================================================
        AnimatedVisibility(visible = showFilterAndToolsSheet) {
            InstrumentSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                accentStripeColor = palette.accentCopper
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "FILTERS, SORT, GROUPS & ORGANIZER TOOLS",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentCopper
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (activeFilterCount > 0) {
                            Text(
                                text = "RESET ALL",
                                style = InstrumentTypeScale.MonoBadge,
                                color = palette.accentBrass,
                                modifier = Modifier.clickable {
                                    viewModel.setSelectedCategoryFilter(null)
                                    viewModel.setLorebookStatusFilter(LorebookStatusFilter.ALL)
                                    viewModel.setGroupFilter("ALL")
                                    viewModel.setDreamWeaverBook(DreamWeaverBook.ALL)
                                    viewModel.setSmartCollection(null)
                                    folderSelection = null
                                    isMultiSelectMode = false
                                    viewModel.clearMultiSelection()
                                }
                            )
                        }
                        Text(
                            text = "CLOSE ▴",
                            style = InstrumentTypeScale.MonoBadge,
                            color = palette.textSecondary,
                            modifier = Modifier.clickable { showFilterAndToolsSheet = false }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Row 1: Sort Dropdown + Creation Wizard + Status Filter + Group Filter + DreamWeaver Book Filter
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    // Sort Dropdown Pill (C04)
                    Box {
                        FilterChip(
                            selected = selectedSortOption != LorebookSortOption.CATEGORY_AND_PRIORITY,
                            onClick = { showSortMenu = true },
                            label = {
                                Text(
                                    text = "Sort: ${selectedSortOption.shortLabel} ▾",
                                    style = InstrumentTypeScale.MonoBadge
                                )
                            },
                            modifier = Modifier.testTag("codex_sort_dropdown_button")
                        )
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            LorebookSortOption.entries.forEach { opt ->
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (selectedSortOption == opt) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = palette.accentCopper,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = opt.label,
                                                fontWeight = if (selectedSortOption == opt) FontWeight.Bold else FontWeight.Normal,
                                                color = if (selectedSortOption == opt) palette.accentCopper else palette.textPrimary
                                            )
                                        }
                                    },
                                    onClick = {
                                        viewModel.setLorebookSortOption(opt)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // Guided Creation Wizard Trigger (C06)
                    FilterChip(
                        selected = uiState.isCreationWizardOpen,
                        onClick = { viewModel.setCreationWizardOpen(true) },
                        label = {
                            Text(
                                text = "✨ Creation Wizard",
                                style = InstrumentTypeScale.MonoBadge
                            )
                        },
                        modifier = Modifier.testTag("open_creation_wizard_button")
                    )

                    // Status Filter Dropdown (C05)
                    Box {
                        FilterChip(
                            selected = selectedStatusFilter != LorebookStatusFilter.ALL,
                            onClick = { showStatusMenu = true },
                            label = {
                                Text(
                                    text = "Status: ${selectedStatusFilter.shortLabel} ▾",
                                    style = InstrumentTypeScale.MonoBadge
                                )
                            },
                            modifier = Modifier.testTag("codex_status_filter_dropdown_button")
                        )
                        DropdownMenu(
                            expanded = showStatusMenu,
                            onDismissRequest = { showStatusMenu = false }
                        ) {
                            LorebookStatusFilter.entries.forEach { statusOpt ->
                                DropdownMenuItem(
                                    text = { Text(statusOpt.label) },
                                    onClick = {
                                        viewModel.setLorebookStatusFilter(statusOpt)
                                        showStatusMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // Inclusion Group Filter (C03)
                    var showGroupMenu by remember { mutableStateOf(false) }
                    Box {
                        FilterChip(
                            selected = uiState.selectedGroupFilter != "ALL",
                            onClick = { showGroupMenu = true },
                            label = {
                                Text(
                                    text = "Group: ${uiState.selectedGroupFilter} ▾",
                                    style = InstrumentTypeScale.MonoBadge
                                )
                            }
                        )
                        DropdownMenu(
                            expanded = showGroupMenu,
                            onDismissRequest = { showGroupMenu = false }
                        ) {
                            availableGroups.forEach { grp ->
                                DropdownMenuItem(
                                    text = { Text(grp) },
                                    onClick = {
                                        viewModel.setGroupFilter(grp)
                                        showGroupMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // Dream Weaver 3-Book Filter (C22)
                    DreamWeaverBook.entries.forEach { book ->
                        FilterChip(
                            selected = uiState.selectedDreamWeaverBook == book,
                            onClick = { viewModel.setDreamWeaverBook(book) },
                            label = { Text(book.badge, style = InstrumentTypeScale.MonoBadge) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Row 2: Batch Tools, Find/Replace, Event Group, Dividers, Taxonomy Formatting (C19–C23)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = isMultiSelectMode,
                        onClick = {
                            isMultiSelectMode = !isMultiSelectMode
                            if (!isMultiSelectMode) viewModel.clearMultiSelection()
                        },
                        label = {
                            Text(
                                if (isMultiSelectMode) "Batch Select (${uiState.multiSelectedEntryUids.size})" else "Batch Select",
                                style = InstrumentTypeScale.CaptionLabel
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isMultiSelectMode) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    )

                    FilterChip(
                        selected = false,
                        onClick = { showFindReplaceDialog = true },
                        label = { Text("Find & Replace", style = InstrumentTypeScale.CaptionLabel) },
                        leadingIcon = {
                            Icon(Icons.Default.FindReplace, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    )

                    FilterChip(
                        selected = false,
                        onClick = { showEventGroupDialog = true },
                        label = { Text("Event Group", style = InstrumentTypeScale.CaptionLabel) },
                        leadingIcon = {
                            Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(15.dp))
                        },
                        modifier = Modifier.testTag("open_event_group_creator_button")
                    )

                    FilterChip(
                        selected = false,
                        onClick = { viewModel.autoContextualizeAllAnonymousEntries() },
                        label = { Text("Batch +[Entity] Headers", style = InstrumentTypeScale.CaptionLabel) }
                    )

                    FilterChip(
                        selected = false,
                        onClick = { viewModel.insertSectionHeaderDividers() },
                        label = { Text("Insert 5 Section Dividers", style = InstrumentTypeScale.CaptionLabel) }
                    )

                    FilterChip(
                        selected = false,
                        onClick = { viewModel.insertDreamWeaverDividers() },
                        label = { Text("Insert 3-Book Dividers", style = InstrumentTypeScale.CaptionLabel) }
                    )

                    var showTaxonomyMenu by remember { mutableStateOf(false) }
                    Box {
                        FilterChip(
                            selected = false,
                            onClick = { showTaxonomyMenu = true },
                            label = { Text("Format Titles ▾", style = InstrumentTypeScale.CaptionLabel) }
                        )
                        DropdownMenu(
                            expanded = showTaxonomyMenu,
                            onDismissRequest = { showTaxonomyMenu = false }
                        ) {
                            NamingTaxonomyStyle.entries.forEach { style ->
                                DropdownMenuItem(
                                    text = { Text("Format as ${style.label} (${style.example})") },
                                    onClick = {
                                        showTaxonomyMenu = false
                                        viewModel.batchFormatAllEntryTitles(true, style)
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Strip Prefixes (Plain Proper Nouns)") },
                                onClick = {
                                    showTaxonomyMenu = false
                                    viewModel.batchFormatAllEntryTitles(false)
                                }
                            )
                        }
                    }
                }
            }
        }

        // ====================================================================
        // MULTI-SELECT BATCH ACTION BAR (C08, C13–C17)
        // ====================================================================
        AnimatedVisibility(visible = isMultiSelectMode) {
            InstrumentSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                accentStripeColor = palette.accentSage
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "BATCH OPERATIONS · ${uiState.multiSelectedEntryUids.size} SELECTED",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentSage
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "SELECT ALL (${filteredEntries.count { !it.isSectionDivider() }})",
                            style = InstrumentTypeScale.MonoBadge,
                            color = palette.accentCopper,
                            modifier = Modifier.clickable {
                                viewModel.selectAllFilteredEntries(
                                    filteredEntries.filterNot { it.isSectionDivider() }.map { it.uid }
                                )
                            }
                        )
                        Text(
                            text = "CLEAR",
                            style = InstrumentTypeScale.MonoBadge,
                            color = palette.textSecondary,
                            modifier = Modifier.clickable { viewModel.clearMultiSelection() }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    OutlinedButton(
                        onClick = { viewModel.batchSetDisabledSelectedEntries(false) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Enable", style = InstrumentTypeScale.CaptionLabel)
                    }
                    OutlinedButton(
                        onClick = { viewModel.batchSetDisabledSelectedEntries(true) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Pause / Disable", style = InstrumentTypeScale.CaptionLabel)
                    }
                    OutlinedButton(
                        onClick = { showBatchGroupAssignDialog = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Group / Category", style = InstrumentTypeScale.CaptionLabel)
                    }
                    OutlinedButton(
                        onClick = { viewModel.batchAdjustOrderSelected(10) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Order +10", style = InstrumentTypeScale.CaptionLabel)
                    }
                    OutlinedButton(
                        onClick = { viewModel.batchAdjustOrderSelected(-10) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Order -10", style = InstrumentTypeScale.CaptionLabel)
                    }
                    OutlinedButton(
                        onClick = { viewModel.bulkApplyTemplate(EntryTemplateType.CHARACTER) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("CHAR Preset", style = InstrumentTypeScale.CaptionLabel)
                    }
                    OutlinedButton(
                        onClick = { viewModel.bulkApplyTemplate(EntryTemplateType.WORLD_RULE) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("RULE Preset", style = InstrumentTypeScale.CaptionLabel)
                    }
                    OutlinedButton(
                        onClick = { viewModel.launchArchitectWithSelectedSources() },
                        border = BorderStroke(1.dp, palette.accentCopper),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("batch_use_as_sources_button")
                    ) {
                        Text("Use as Sources (AI)", style = InstrumentTypeScale.CaptionLabel, color = palette.accentCopper)
                    }
                    Button(
                        onClick = {
                            if (uiState.multiSelectedEntryUids.isNotEmpty()) {
                                showConfirmBulkDeleteDialog = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.semanticDanger),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Bulk Delete", modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete (${uiState.multiSelectedEntryUids.size})", style = InstrumentTypeScale.CaptionLabel)
                    }
                    val hiddenSelectedCount = uiState.multiSelectedEntryUids.count { uid ->
                        filteredEntries.none { it.uid == uid }
                    }
                    if (hiddenSelectedCount > 0) {
                        Text(
                            text = "$hiddenSelectedCount selected item(s) hidden by active filters",
                            style = InstrumentTypeScale.CaptionLabel,
                            color = palette.accentBrass
                        )
                    }
                }
            }
        }

        // ====================================================================
        // EMPTY STATE OR SPECIMEN + NUMBERED INDEX SHELF (.codex-desktop)
        // ====================================================================
        if (entries.isEmpty()) {
            InstrumentSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                accentStripeColor = palette.accentCopper
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp, horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NoteAdd,
                        contentDescription = null,
                        tint = palette.accentCopper,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "'${project.name}' is an Empty Cabinet",
                        style = InstrumentTypeScale.SectionHeader,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Write your first SillyTavern V2 / Lumiverse entry manually, or launch AI Forge to synthesize world laws, factions, and cast.",
                        style = InstrumentTypeScale.BodyStandard,
                        color = palette.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { viewModel.addNewEntry(EntryTemplateType.WORLD_RULE) },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accentCopper),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF201D20), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add First Entry", color = Color(0xFF201D20), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { viewModel.setMainTab(MainWorkspaceTab.FORGE) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.accentSage),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.accentSage, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Forge", color = palette.accentSage)
                        }
                    }
                }
            }
        } else {
            val nonDividerFiltered = remember(filteredEntries) {
                filteredEntries.filterNot { it.isSectionDivider() }
            }
            val selectedSpecimenEntry = remember(nonDividerFiltered, uiState.selectedEntryUid) {
                nonDividerFiltered.find { it.uid == uiState.selectedEntryUid }
                    ?: nonDividerFiltered.firstOrNull()
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isTwoColumn = maxWidth >= 700.dp && uiState.codexDensity == "DETAILED"

                if (isTwoColumn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(1.35f)) {
                            if (selectedSpecimenEntry != null) {
                                CodexPorcelainSpecimenPanel(
                                    entry = selectedSpecimenEntry,
                                    onToggleEnabled = { viewModel.toggleEntryEnabled(selectedSpecimenEntry.uid) },
                                    onCycleActivation = { viewModel.cycleEntryActivationMode(selectedSpecimenEntry.uid) },
                                    onOpenEditor = { viewModel.openEntryFullScreenEditor(selectedSpecimenEntry.uid) }
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            CodexIndexShelfList(
                                filteredEntries = filteredEntries,
                                selectedSpecimenUid = selectedSpecimenEntry?.uid,
                                codexDensity = uiState.codexDensity,
                                isMultiSelectMode = isMultiSelectMode,
                                multiSelectedUids = uiState.multiSelectedEntryUids,
                                onSelectSpecimen = { uid -> viewModel.selectEntry(uid) },
                                onOpenEditor = { uid -> viewModel.openEntryFullScreenEditor(uid) },
                                onToggleMultiSelect = { uid -> viewModel.toggleMultiSelectEntry(uid) },
                                onCycleActivation = { uid -> viewModel.cycleEntryActivationMode(uid) },
                                onToggleEnabled = { uid -> viewModel.toggleEntryEnabled(uid) },
                                onDeleteDivider = { uid -> viewModel.deleteEntry(uid) }
                            )
                        }
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (uiState.codexDensity == "DETAILED" && selectedSpecimenEntry != null) {
                            CodexPorcelainSpecimenPanel(
                                entry = selectedSpecimenEntry,
                                onToggleEnabled = { viewModel.toggleEntryEnabled(selectedSpecimenEntry.uid) },
                                onCycleActivation = { viewModel.cycleEntryActivationMode(selectedSpecimenEntry.uid) },
                                onOpenEditor = { viewModel.openEntryFullScreenEditor(selectedSpecimenEntry.uid) }
                            )
                        }

                        CodexIndexShelfList(
                            filteredEntries = filteredEntries,
                            selectedSpecimenUid = selectedSpecimenEntry?.uid,
                            codexDensity = uiState.codexDensity,
                            isMultiSelectMode = isMultiSelectMode,
                            multiSelectedUids = uiState.multiSelectedEntryUids,
                            onSelectSpecimen = { uid ->
                                if (uiState.selectedEntryUid == uid) {
                                    viewModel.openEntryFullScreenEditor(uid)
                                } else {
                                    viewModel.selectEntry(uid)
                                }
                            },
                            onOpenEditor = { uid -> viewModel.openEntryFullScreenEditor(uid) },
                            onToggleMultiSelect = { uid -> viewModel.toggleMultiSelectEntry(uid) },
                            onCycleActivation = { uid -> viewModel.cycleEntryActivationMode(uid) },
                            onToggleEnabled = { uid -> viewModel.toggleEntryEnabled(uid) },
                            onDeleteDivider = { uid -> viewModel.deleteEntry(uid) }
                        )
                    }
                }
            }
        }

        // ====================================================================
        // BOTTOM QUICK ACTION ROW (From Prototype codexView: + New entry | Batch tools | Create with AI)
        // ====================================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.addNewEntry(EntryTemplateType.CONCEPT) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.borderStrong),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("New entry", style = InstrumentTypeScale.CaptionLabel)
            }

            OutlinedButton(
                onClick = {
                    isMultiSelectMode = !isMultiSelectMode
                    if (!isMultiSelectMode) viewModel.clearMultiSelection()
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (isMultiSelectMode) palette.accentCopper else palette.borderStrong
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Batch tools", style = InstrumentTypeScale.CaptionLabel)
            }

            OutlinedButton(
                onClick = { viewModel.setMainTab(MainWorkspaceTab.FORGE) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.accentSage),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.accentSage, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI Forge", style = InstrumentTypeScale.CaptionLabel, color = palette.accentSage)
            }
        }
    }

    // ========================================================================
    // MODALS (Token Budget, Find & Replace, Event Group, Batch Group, Wizard)
    // ========================================================================
    if (showTokenBudgetEditor) {
        val budget = project.lorebook.tokenBudget.coerceIn(500, 16000)
        val nonDividers = entries.filterNot { it.isSectionDivider() }
        val constToks = nonDividers.filter { it.constant && !it.disable }.sumOf { it.estimateTokens() }
        val archiveToks = nonDividers.sumOf { it.estimateTokens() }
        val remaining = maxOf(0, budget - constToks)

        AlertDialog(
            onDismissRequest = { showTokenBudgetEditor = false },
            containerColor = palette.surface1,
            title = {
                Text(
                    text = "⚡ Per-Turn Lorebook Token Budget",
                    style = InstrumentTypeScale.SectionHeader,
                    color = palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = palette.bgCanvas,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.accentSage.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "• Per-Turn Trigger Cap (${budget}t): Max tokens injected on a single turn (Constant: ${constToks}t + Keyword Headroom: ${remaining}t).",
                                style = InstrumentTypeScale.CaptionLabel,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "• Total Lorebook Archive (${archiveToks}t): Dormant entries cost 0 tokens until triggered.",
                                style = InstrumentTypeScale.CaptionLabel,
                                color = palette.accentSage
                            )
                        }
                    }

                    Text(
                        text = "Active Per-Turn Budget: $budget tokens",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentBrass
                    )

                    Slider(
                        value = budget.toFloat(),
                        onValueChange = { v ->
                            val snapped = ((v / 250f).toInt() * 250).coerceIn(500, 16000)
                            viewModel.updateLorebookTokenBudget(snapped)
                        },
                        valueRange = 500f..16000f
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1500, 3000, 4500, 8000, 16000).forEach { preset ->
                            FilterChip(
                                selected = budget == preset,
                                onClick = { viewModel.updateLorebookTokenBudget(preset) },
                                label = { Text("${preset}t", style = InstrumentTypeScale.MonoBadge) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showTokenBudgetEditor = false }) {
                    Text("Done")
                }
            }
        )
    }

    if (showFindReplaceDialog) {
        FindAndReplaceModal(
            onDismiss = { showFindReplaceDialog = false },
            onApply = { find, rep, ignoreCase ->
                viewModel.bulkFindAndReplace(find, rep, ignoreCase)
                showFindReplaceDialog = false
            }
        )
    }

    if (showEventGroupDialog) {
        EventGroupCreatorModal(
            onDismiss = { showEventGroupDialog = false },
            onCreateGroup = { groupName, triggerKey, sticky, outcomes ->
                viewModel.createWeightedEventGroup(groupName, triggerKey, sticky, outcomes)
                showEventGroupDialog = false
            }
        )
    }

    if (showBatchGroupAssignDialog) {
        var groupInput by remember { mutableStateOf("") }
        var chosenCategory by remember { mutableStateOf<LoreCategoryTag?>(null) }
        AlertDialog(
            onDismissRequest = { showBatchGroupAssignDialog = false },
            containerColor = palette.surface1,
            title = { Text("Assign Inclusion Group & Category", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = groupInput,
                        onValueChange = { groupInput = it },
                        label = { Text("Inclusion Group ID (leave blank to keep)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Optional Category Tag Prefix:", style = InstrumentTypeScale.CaptionLabel, color = palette.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LoreCategoryTag.entries.forEach { cat ->
                            FilterChip(
                                selected = chosenCategory == cat,
                                onClick = { chosenCategory = if (chosenCategory == cat) null else cat },
                                label = { Text("[${cat.code}] ${cat.label}", style = InstrumentTypeScale.MonoBadge) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.batchAssignGroupAndCategory(
                            group = groupInput.takeIf { it.isNotBlank() },
                            category = chosenCategory
                        )
                        showBatchGroupAssignDialog = false
                    }
                ) {
                    Text("Apply to ${uiState.multiSelectedEntryUids.size} Entries")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchGroupAssignDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showConfirmBulkDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmBulkDeleteDialog = false },
            containerColor = palette.surface1,
            title = { Text("Delete ${uiState.multiSelectedEntryUids.size} Selected Entries?", color = palette.textPrimary) },
            text = {
                Text(
                    "This will remove ${uiState.multiSelectedEntryUids.size} entries from '${project.name}'. You can undo this action from the top command bar.",
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.bulkDeleteSelectedEntries()
                        showConfirmBulkDeleteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.semanticDanger)
                ) {
                    Text("Delete Selected")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmBulkDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (uiState.isCreationWizardOpen) {
        CreationWizardDialog(
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { viewModel.setCreationWizardOpen(false) }
        )
    }
}

// ============================================================================
// WARM PORCELAIN SPECIMEN SHEET (.specimen in LoreMaster_Approved_Interactive_Prototype.html)
// ============================================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CodexPorcelainSpecimenPanel(
    entry: STEntry,
    onToggleEnabled: () -> Unit,
    onCycleActivation: () -> Unit,
    onOpenEditor: () -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    val categoryTag = remember(entry) { entry.detectCategoryTag() }
    val cleanPreview = remember(entry.content) {
        entry.stripDelimiterPreview().ifBlank { "No content written yet. Tap Open Editor to draft this lore entry." }
    }
    val activationStrategy = when {
        entry.disable -> "PAUSED"
        entry.constant -> "CONSTANT"
        entry.vectorized -> "VECTOR"
        else -> "SELECTIVE"
    }

    Surface(
        color = palette.paperSurface,
        contentColor = palette.inkPrimary,
        shape = RoundedCornerShape(
            topStart = 9.dp,
            topEnd = 25.dp,
            bottomEnd = 9.dp,
            bottomStart = 9.dp
        ),
        border = BorderStroke(1.dp, palette.paperBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("codex_specimen_card_${entry.uid}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Specimen Bar (.specimen-top)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.paperMuted)
                    .padding(horizontal = 15.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FILE / #${entry.uid}",
                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                    color = palette.inkSecondary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "MODE: $activationStrategy",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                        color = Color(0xFF9C4A32),
                        modifier = Modifier
                            .clickable(onClick = onCycleActivation)
                            .testTag("cycle_activation_mode_${entry.uid}")
                    )
                    Text(
                        text = "ACTIVE CANON / ${if (!entry.disable) "YES" else "PAUSED"}",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = if (!entry.disable) Color(0xFF2E5C4E) else Color(0xFF9E3A34),
                        modifier = Modifier.clickable(onClick = onToggleEnabled)
                    )
                }
            }

            // Specimen Copy (.specimen-copy)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 19.dp, vertical = 18.dp)
            ) {
                // Subtle watermark glyph in top-right (.specimen-glyph)
                Text(
                    text = (entry.uid % 10).toString(),
                    style = InstrumentTypeScale.DisplayHero.copy(fontSize = 72.sp, fontWeight = FontWeight.Black),
                    color = palette.paperBorder.copy(alpha = 0.45f),
                    modifier = Modifier.align(Alignment.TopEnd)
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${categoryTag.code} · ${categoryTag.label.uppercase()}",
                        style = InstrumentTypeScale.MonoBadge,
                        color = Color(0xFFA05542)
                    )
                    Text(
                        text = entry.comment.cleanDisplayTitle(entry.uid),
                        style = InstrumentTypeScale.SpecimenTitle,
                        color = palette.inkPrimary
                    )
                    Text(
                        text = cleanPreview,
                        style = InstrumentTypeScale.BodyProse,
                        color = palette.inkSecondary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Specimen Metadata Strip (.specimen-meta)
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(BorderStroke(1.dp, palette.paperBorder))
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SpecimenMetaChip("~${entry.estimateTokens()} TOKENS")
                SpecimenMetaChip("DEPTH @D${entry.depth}")
                SpecimenMetaChip("ORDER ${entry.order}")
                if (entry.key.isNotEmpty()) {
                    SpecimenMetaChip(entry.key.take(4).joinToString(", "))
                }
                if (entry.sticky > 0) {
                    SpecimenMetaChip("STICKY ${entry.sticky}T")
                }
                if (entry.group.isNotBlank()) {
                    SpecimenMetaChip("GRP: ${entry.group}")
                }
                if (entry.preventRecursion) {
                    SpecimenMetaChip("NO RECURSION")
                }
            }

            // Specimen Bottom Action Bar (.specimen-actions)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ENTRY / ACTIONS",
                    style = InstrumentTypeScale.MonoBadge,
                    color = palette.inkMuted
                )
                Button(
                    onClick = onOpenEditor,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF293D43),
                        contentColor = Color(0xFFF5F1E9)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("open_specimen_editor_button")
                ) {
                    Text(
                        text = "Open editor",
                        style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecimenMetaChip(text: String) {
    val palette = LoreMasterThemeTokens.colors
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(5.dp),
        border = BorderStroke(1.dp, palette.paperBorder)
    ) {
        Text(
            text = text,
            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
            color = palette.inkSecondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        )
    }
}

// ============================================================================
// NUMBERED INDEX SHELF (.shelf-label + .shelf-entry)
// ============================================================================
@Composable
private fun CodexIndexShelfList(
    filteredEntries: List<STEntry>,
    selectedSpecimenUid: Int?,
    codexDensity: String,
    isMultiSelectMode: Boolean,
    multiSelectedUids: Set<Int>,
    onSelectSpecimen: (Int) -> Unit,
    onOpenEditor: (Int) -> Unit,
    onToggleMultiSelect: (Int) -> Unit,
    onCycleActivation: (Int) -> Unit,
    onToggleEnabled: (Int) -> Unit,
    onDeleteDivider: (Int) -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    val nonDividerCount = filteredEntries.count { !it.isSectionDivider() }

    Column(modifier = Modifier.fillMaxWidth()) {
        // .shelf-label
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "INDEX / $nonDividerCount FILES",
                style = InstrumentTypeScale.MonoBadge,
                color = palette.textSecondary
            )
            Text(
                text = "$codexDensity VIEW",
                style = InstrumentTypeScale.MonoBadge,
                color = palette.textMuted
            )
        }

        if (filteredEntries.isEmpty()) {
            InstrumentSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No matching files. Clear search/filters or create a new entry.",
                    style = InstrumentTypeScale.BodyStandard,
                    color = palette.textSecondary
                )
            }
            return@Column
        }

        var displayLimit by remember(filteredEntries.size) { androidx.compose.runtime.mutableIntStateOf(35) }
        val inlineExpandStates = remember { mutableStateMapOf<Int, Int>() }
        val displayedEntries = if (filteredEntries.size > displayLimit) {
            filteredEntries.take(displayLimit)
        } else {
            filteredEntries
        }

        var runningIndex = 0
        displayedEntries.forEach { entry ->
            if (entry.isSectionDivider()) {
                Surface(
                    color = palette.surface2,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.borderStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderSpecial,
                                contentDescription = null,
                                tint = palette.accentCopper,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = entry.comment,
                                style = InstrumentTypeScale.MonoBadge,
                                color = palette.accentCopper,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onDeleteDivider(entry.uid) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove divider",
                                tint = palette.textMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                return@forEach
            }

            runningIndex++
            val indexNumber = runningIndex.toString().padStart(2, '0')
            val isSelectedSpecimen = entry.uid == selectedSpecimenUid && codexDensity == "DETAILED"
            val isChecked = entry.uid in multiSelectedUids
            val expandState = inlineExpandStates[entry.uid] ?: 0
            val cycleExpand: () -> Unit = {
                inlineExpandStates[entry.uid] = (expandState + 1) % 3
            }

            if (codexDensity == "DENSE") {
                DenseInstrumentEntryCard(
                    indexNumber = indexNumber,
                    entry = entry,
                    isMultiSelectMode = isMultiSelectMode,
                    isChecked = isChecked,
                    onClick = {
                        if (isMultiSelectMode) onToggleMultiSelect(entry.uid)
                        else cycleExpand()
                    },
                    onToggleChecked = { onToggleMultiSelect(entry.uid) },
                    onCycleActivationMode = { onCycleActivation(entry.uid) },
                    onToggleEnabled = { onToggleEnabled(entry.uid) }
                )
                AnimatedVisibility(visible = expandState > 0) {
                    CodexInlineEntryPreview(
                        entry = entry,
                        expandState = expandState,
                        onExpandFull = { inlineExpandStates[entry.uid] = 2 },
                        onSemiView = { inlineExpandStates[entry.uid] = 1 },
                        onCollapse = { inlineExpandStates[entry.uid] = 0 },
                        onOpenFullEditor = { onOpenEditor(entry.uid) }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                ShelfIndexRow(
                    indexNumber = indexNumber,
                    entry = entry,
                    isSelected = isSelectedSpecimen,
                    isCompact = codexDensity == "COMPACT",
                    isMultiSelectMode = isMultiSelectMode,
                    isChecked = isChecked,
                    expandState = expandState,
                    onRowClick = {
                        if (isMultiSelectMode) {
                            onToggleMultiSelect(entry.uid)
                        } else {
                            if (codexDensity == "DETAILED") {
                                onSelectSpecimen(entry.uid)
                            }
                            cycleExpand()
                        }
                    },
                    onEditClick = { onOpenEditor(entry.uid) },
                    onToggleChecked = { onToggleMultiSelect(entry.uid) },
                    onToggleEnabled = { onToggleEnabled(entry.uid) }
                )
                AnimatedVisibility(visible = expandState > 0) {
                    CodexInlineEntryPreview(
                        entry = entry,
                        expandState = expandState,
                        onExpandFull = { inlineExpandStates[entry.uid] = 2 },
                        onSemiView = { inlineExpandStates[entry.uid] = 1 },
                        onCollapse = { inlineExpandStates[entry.uid] = 0 },
                        onOpenFullEditor = { onOpenEditor(entry.uid) }
                    )
                }
            }
        }

        if (filteredEntries.size > displayedEntries.size) {
            Surface(
                color = palette.surface2,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.borderStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Showing ${displayedEntries.size} of ${filteredEntries.size} entries",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "LOAD +35",
                            style = InstrumentTypeScale.MonoBadge,
                            color = palette.accentCopper,
                            modifier = Modifier
                                .clickable { displayLimit += 35 }
                                .padding(4.dp)
                        )
                        Text(
                            text = "SHOW ALL (${filteredEntries.size})",
                            style = InstrumentTypeScale.MonoBadge,
                            color = palette.accentSage,
                            modifier = Modifier
                                .clickable { displayLimit = filteredEntries.size }
                                .padding(4.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CodexInlineEntryPreview(
    entry: STEntry,
    expandState: Int,
    onExpandFull: () -> Unit,
    onSemiView: () -> Unit,
    onCollapse: () -> Unit,
    onOpenFullEditor: () -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    val isFull = expandState >= 2
    val cat = remember(entry) { entry.detectCategoryTag() }
    val tokens = entry.estimateTokens()
    val flags = remember(entry) {
        buildList {
            if (entry.constant) add("CONSTANT")
            if (entry.disable) add("PAUSED")
            if (entry.vectorized) add("VECTOR")
            if (entry.selective) add("SELECTIVE")
            if (entry.preventRecursion) add("NO-OUT-REC")
            if (entry.excludeRecursion) add("NO-IN-REC")
            if (entry.delayUntilRecursion) add("DELAY-REC")
            if (entry.useRegex) add("REGEX")
            if (entry.excludeGreeting) add("EXCL-GREET")
        }
    }

    Surface(
        color = palette.surface1,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (isFull) palette.accentCopper.copy(alpha = 0.65f) else palette.borderStrong
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 10.dp)
            .testTag("entry_inline_preview_${entry.uid}_state_$expandState")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = if (isFull) palette.accentCopper.copy(alpha = 0.16f) else palette.surface2,
                    shape = RoundedCornerShape(5.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isFull) palette.accentCopper.copy(alpha = 0.6f) else palette.borderStrong
                    )
                ) {
                    Text(
                        text = if (isFull) "FULL INLINE" else "SEMI-EXPANDED",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                        color = if (isFull) palette.accentCopper else palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "${cat.code} · $tokens TOK · D${entry.depth} / ORD ${entry.order}",
                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                    color = palette.textMuted,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
                if (isFull) {
                    flags.forEach { flag ->
                        Surface(
                            color = palette.surface2,
                            shape = RoundedCornerShape(5.dp),
                            border = BorderStroke(1.dp, palette.borderStrong)
                        ) {
                            Text(
                                text = flag,
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                color = palette.accentSage,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Keys display
            if (entry.key.isNotEmpty() || (isFull && entry.keysecondary.isNotEmpty())) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (entry.key.isNotEmpty()) {
                        val keysText = if (isFull) {
                            entry.key.joinToString(", ")
                        } else {
                            val head = entry.key.take(6).joinToString(", ")
                            if (entry.key.size > 6) "$head (+${entry.key.size - 6} more)" else head
                        }
                        Text(
                            text = "KEYS: $keysText",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                            color = palette.textSecondary,
                            maxLines = if (isFull) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isFull && entry.keysecondary.isNotEmpty()) {
                        Text(
                            text = "SECONDARY: ${entry.keysecondary.joinToString(", ")}",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                            color = palette.textMuted
                        )
                    }
                }
            }

            // Body content
            val bodyText = entry.content.ifBlank { "(Empty entry)" }
            if (isFull) {
                SelectionContainer {
                    Text(
                        text = bodyText,
                        style = InstrumentTypeScale.BodyStandard.copy(lineHeight = 20.sp),
                        color = palette.textPrimary
                    )
                }
            } else {
                Text(
                    text = bodyText,
                    style = InstrumentTypeScale.BodyStandard.copy(lineHeight = 19.sp),
                    color = palette.textPrimary,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Action bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isFull) {
                    OutlinedButton(
                        onClick = onSemiView,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text("Semi-View", style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp))
                    }
                } else {
                    OutlinedButton(
                        onClick = onExpandFull,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text("Expand Full", style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp))
                    }
                }
                TextButton(
                    onClick = onCollapse,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text(
                        "Collapse",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                        color = palette.textMuted
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = onOpenFullEditor,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentCopper,
                        contentColor = Color(0xFF201D20)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text(
                        text = if (isFull) "Open Full Editor" else "Edit",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShelfIndexRow(
    indexNumber: String,
    entry: STEntry,
    isSelected: Boolean,
    isCompact: Boolean,
    isMultiSelectMode: Boolean,
    isChecked: Boolean,
    expandState: Int = 0,
    onRowClick: () -> Unit,
    onEditClick: () -> Unit,
    onToggleChecked: () -> Unit,
    onToggleEnabled: () -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    val cat = remember(entry) { entry.detectCategoryTag() }
    val tokens = entry.estimateTokens()
    val statusText = when {
        entry.disable -> "PAUSED"
        entry.constant -> "CONSTANT"
        entry.vectorized -> "VECTOR"
        else -> "ACTIVE"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRowClick)
            .testTag("entry_card_${entry.uid}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.borderStrong)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = if (isCompact) 9.dp else 12.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isMultiSelectMode) {
                Checkbox(
                    checked = isChecked,
                    onCheckedChange = { onToggleChecked() },
                    modifier = Modifier.size(20.dp)
                )
            }

            // .shelf-no
            Box(
                modifier = Modifier
                    .size(if (isCompact) 30.dp else 34.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(
                        when {
                            isSelected -> palette.accentCopper
                            expandState > 0 -> palette.accentCopper.copy(alpha = 0.14f)
                            else -> Color.Transparent
                        }
                    )
                    .border(
                        1.dp,
                        when {
                            isSelected -> palette.accentCopper
                            expandState > 0 -> palette.accentCopper.copy(alpha = 0.7f)
                            else -> palette.borderStrong
                        },
                        RoundedCornerShape(7.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = indexNumber,
                    style = InstrumentTypeScale.MonoBadge,
                    color = when {
                        isSelected -> Color(0xFF201D20)
                        expandState > 0 -> palette.accentCopper
                        else -> palette.textSecondary
                    }
                )
            }

            // .shelf-info
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.comment.cleanDisplayTitle(entry.uid),
                        style = InstrumentTypeScale.ItemTitle.copy(
                            fontSize = if (isCompact) 13.sp else 14.sp
                        ),
                        color = if (entry.disable) palette.textMuted else palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (expandState > 0) {
                        Text(
                            text = if (expandState >= 2) "FULL" else "OPEN",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 8.5.sp),
                            color = palette.accentCopper
                        )
                    }
                }
                if (!isCompact) {
                    Spacer(modifier = Modifier.height(3.dp))
                    val keysSummary = entry.key.take(3).joinToString(", ").ifBlank { "no keys" }
                    Text(
                        text = "${cat.code} · $tokens TOK · D${entry.depth} / ORD ${entry.order} · $statusText · $keysSummary",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Quick ON/OFF Pill
            Surface(
                color = if (!entry.disable) palette.accentSageSoft else palette.surface2,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(
                    1.dp,
                    if (!entry.disable) palette.accentSage else palette.borderStrong
                ),
                modifier = Modifier
                    .clickable(onClick = onToggleEnabled)
                    .testTag("toggle_entry_enabled_${entry.uid}")
            ) {
                Text(
                    text = if (!entry.disable) "ON" else "OFF",
                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                    color = if (!entry.disable) palette.accentSage else palette.textMuted,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                )
            }

            // Direct Edit Button (ensures 1-tap opening even in Detailed mode)
            IconButton(
                onClick = onEditClick,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Edit ${entry.comment}",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DenseInstrumentEntryCard(
    indexNumber: String,
    entry: STEntry,
    isMultiSelectMode: Boolean,
    isChecked: Boolean,
    onClick: () -> Unit,
    onToggleChecked: () -> Unit,
    onCycleActivationMode: () -> Unit,
    onToggleEnabled: () -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    val categoryTag = remember(entry) { entry.detectCategoryTag() }
    val catColor = Color(categoryTag.borderColorHex)
    val tokens = entry.estimateTokens()

    val activationKind = when {
        entry.disable -> StateSemanticsKind.DISABLED
        entry.constant -> StateSemanticsKind.CONSTANT
        entry.vectorized -> StateSemanticsKind.VECTOR
        else -> StateSemanticsKind.SELECTIVE
    }
    val activationLabel = when {
        entry.disable -> "DISABLED"
        entry.constant -> "CONSTANT"
        entry.vectorized -> "VECTOR"
        else -> "SELECTIVE"
    }

    InstrumentSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("entry_card_${entry.uid}"),
        accentStripeColor = if (entry.disable) palette.borderStrong else catColor,
        isSelected = isChecked,
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isMultiSelectMode) {
                Checkbox(
                    checked = isChecked,
                    onCheckedChange = { onToggleChecked() },
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = indexNumber,
                style = InstrumentTypeScale.MonoBadge,
                color = palette.accentCopper
            )

            Surface(
                color = catColor.copy(alpha = 0.16f),
                shape = RoundedCornerShape(5.dp),
                border = BorderStroke(1.dp, catColor.copy(alpha = 0.5f))
            ) {
                Text(
                    text = categoryTag.code,
                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                    color = catColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Text(
                text = entry.comment.cleanDisplayTitle(entry.uid),
                style = InstrumentTypeScale.ItemTitle,
                color = if (entry.disable) palette.textMuted else palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier
                    .clickable(onClick = onCycleActivationMode)
                    .testTag("cycle_activation_mode_${entry.uid}")
            ) {
                StateSemanticsBadge(label = activationLabel, kind = activationKind)
            }

            Surface(
                color = if (!entry.disable) palette.accentSageSoft else palette.surface2,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, if (!entry.disable) palette.accentSage else palette.borderStrong),
                modifier = Modifier
                    .clickable(onClick = onToggleEnabled)
                    .testTag("toggle_entry_enabled_${entry.uid}")
            ) {
                Text(
                    text = if (!entry.disable) "ON" else "OFF",
                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                    color = if (!entry.disable) palette.accentSage else palette.textMuted,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        if (entry.key.isNotEmpty() || entry.keysecondary.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                entry.key.take(5).forEach { keyStr ->
                    Surface(
                        color = palette.surface2,
                        shape = RoundedCornerShape(5.dp),
                        border = BorderStroke(1.dp, palette.borderSubtle)
                    ) {
                        Text(
                            text = keyStr,
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "~${tokens} TOK · ORD ${entry.order} · DEPTH @D${entry.depth}" +
                (if (entry.sticky > 0) " · STICKY ${entry.sticky}T" else "") +
                (if (entry.group.isNotBlank()) " · GRP ${entry.group}" else ""),
            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
            color = palette.textMuted
        )
    }
}

// ============================================================================
// 04 ENTRY EDITOR — WARM PORCELAIN MANUSCRIPT SHEET + FULL 39-FIELD COVERAGE
// Strictly modeled on editorView() in LoreMaster_Approved_Interactive_Prototype.html
// ============================================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullScreenEntryDetailEditor(
    entry: STEntry,
    allEntries: List<STEntry>,
    pendingEnhancedEntry: STEntry?,
    crossRefMentions: List<CrossRefMention>,
    blindSpotSuggestions: List<String> = emptyList(),
    canUndo: Boolean,
    onUndo: () -> Unit,
    onBack: () -> Unit,
    onUpdateEntry: (STEntry) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onPromoteToCard: () -> Unit,
    onAiEnhance: (String) -> Unit,
    onOpenArchitect: () -> Unit,
    onAcceptPending: () -> Unit,
    onRejectPending: () -> Unit,
    onApplyCrossRef: (CrossRefMention) -> Unit,
    onOpenLinkedEntry: (Int) -> Unit,
    onOpenTraceStation: () -> Unit,
    onSplitNpc: () -> Unit = {},
    pendingWritingEdit: WritingSelectionEdit? = null,
    isRunningWritingStudio: Boolean = false,
    onRunWritingPass: (WritingStudioPass, String) -> Unit = { _, _ -> },
    onCancelWritingPass: () -> Unit = {},
    onApplyWritingEdit: () -> Unit = {},
    onDismissWritingEdit: () -> Unit = {},
    onAutoSplitOversized: (Int, String, String, Boolean) -> Unit = { _, _, _, _ -> },
    onGenerateBlindSpotSynonyms: () -> Unit = {},
    onAddBlindSpotKey: (String) -> Unit = {},
    onAutoContextualize: () -> Unit = {},
    onMoveToKanbanTier: (KanbanPriorityTier) -> Unit = {}
) {
    val palette = LoreMasterThemeTokens.colors
    val detectedType = entry.classifyType()
    // 0 = Writing, 1 = Activation, 2 = Connections, 3 = AI & Refactor
    var editorSubTab by remember { mutableIntStateOf(0) }
    var showTemplateInsertMenu by remember { mutableStateOf(false) }
    var showConfirmDeleteDialog by remember { mutableStateOf(false) }
    var showSplitPreviewDialog by remember { mutableStateOf(false) }

    val wordCount = remember(entry.content) {
        entry.content.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
    }
    val keywordWarnings = remember(entry.key) {
        LoreKeywordValidator.validateKeywords(entry.key)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // ====================================================================
        // PROTOTYPE .edit-head (← Codex | LIVE CANON / #UID | Actions | Save)
        // ====================================================================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.borderStrong),
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .testTag("back_to_codex_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Codex",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Codex", style = InstrumentTypeScale.CaptionLabel, color = palette.textPrimary)
            }

            StateSemanticsBadge(
                label = "UID #${entry.uid} · ${if (entry.disable) "PAUSED" else "ACTIVE"}",
                kind = if (entry.disable) StateSemanticsKind.DISABLED else StateSemanticsKind.SELECTIVE
            )

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onPromoteToCard,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("promote_to_card_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = "Promote to Character Card",
                        tint = palette.accentSage,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDuplicate,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Duplicate Entry",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = { showConfirmDeleteDialog = true },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Entry",
                        tint = palette.semanticDanger,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentCopper,
                        contentColor = Color(0xFF201D20)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                ) {
                    Text("Save", style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold))
                }
            }
        }

        // Eyebrow & Headline from Prototype
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(21.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(palette.accentCopper)
                )
                Text(
                    text = "EDITOR / ${detectedType.label.uppercase()}",
                    style = InstrumentTypeScale.MonoBadge,
                    color = palette.accentCopper
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "One file, ",
                    style = InstrumentTypeScale.DisplayHero.copy(fontSize = 26.sp),
                    color = palette.textPrimary
                )
                Text(
                    text = "fully in hand.",
                    style = InstrumentTypeScale.DisplayHero.copy(fontSize = 26.sp),
                    color = palette.accentCopper
                )
            }
        }

        // ====================================================================
        // EDITOR TABS (.editor-tabs: Writing | Activation | Connections | AI Tools)
        // ====================================================================
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf(
                0 to "Writing",
                1 to "Activation (${entry.key.size})",
                2 to "Connections (${crossRefMentions.size})",
                3 to "AI & Refactor"
            ).forEach { (idx, label) ->
                val selected = editorSubTab == idx
                Surface(
                    color = if (selected) palette.accentCopperSoft else palette.surface2,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selected) palette.accentCopper else palette.borderStrong
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 42.dp)
                        .clickable { editorSubTab = idx }
                        .testTag("entry_subtab_$idx")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            style = InstrumentTypeScale.CaptionLabel.copy(
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                            ),
                            color = if (selected) palette.accentCopper else palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // ====================================================================
        // AI ENHANCEMENT BEFORE / AFTER DIFF REVIEW CARD (When pending)
        // ====================================================================
        if (pendingEnhancedEntry != null && pendingEnhancedEntry.uid == entry.uid) {
            InstrumentSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                accentStripeColor = palette.accentCopper
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StateSemanticsBadge(label = "PROPOSED · NOT SAVED", kind = StateSemanticsKind.ATTENTION)
                    Text(
                        text = "${entry.estimateTokens()}T → ${pendingEnhancedEntry.estimateTokens()}T",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentSage
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Review AI Enhancement for '${entry.comment}'",
                    style = InstrumentTypeScale.SectionHeader,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = palette.bgCanvas,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, palette.borderStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 80.dp, max = 220.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        Text(
                            text = pendingEnhancedEntry.content,
                            style = InstrumentTypeScale.CodeBlock,
                            color = palette.accentSage
                        )
                    }
                }
                if (pendingEnhancedEntry.key != entry.key && pendingEnhancedEntry.key.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Proposed Keys: ${pendingEnhancedEntry.key.joinToString(", ")}",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentCopper
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAcceptPending,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentCopper,
                            contentColor = Color(0xFF201D20)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("accept_ai_enhancement_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Accept")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apply Enhancement", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onRejectPending,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Reject")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reject")
                    }
                }
            }
        }

        // ====================================================================
        // TAB CONTENT
        // ====================================================================
        when (editorSubTab) {
            0 -> {
                // TAB 0: WRITING — Warm Porcelain Manuscript Sheet (.edit-sheet)
                Surface(
                    color = palette.paperSurface,
                    contentColor = palette.inkPrimary,
                    shape = RoundedCornerShape(
                        topStart = 8.dp,
                        topEnd = 22.dp,
                        bottomEnd = 8.dp,
                        bottomStart = 8.dp
                    ),
                    border = BorderStroke(1.dp, palette.paperBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        // Left 3dp copper-rose manuscript rule (.edit-sheet:before)
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .background(Color(0xFFDDA38C))
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${detectedType.label.uppercase()} / UID #${entry.uid}",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = Color(0xFF8C766C)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    var showWritingStudioDialog by remember(entry.uid) { mutableStateOf(false) }
                                    var selectedPass by remember(entry.uid) { mutableStateOf(WritingStudioPass.CLARITY) }
                                    var customPassInstruction by remember(entry.uid) { mutableStateOf("") }
                                    Surface(
                                        color = palette.accentCopperSoft,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, palette.accentCopper.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .clickable { showWritingStudioDialog = true }
                                            .testTag("entry_writing_studio_button")
                                    ) {
                                        Text(
                                            text = "WRITING STUDIO",
                                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                                            color = palette.accentCopper,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (showWritingStudioDialog) {
                                        val entryEdit = pendingWritingEdit?.takeIf { it.entryUid == entry.uid }
                                        AlertDialog(
                                            onDismissRequest = {
                                                if (!isRunningWritingStudio) {
                                                    showWritingStudioDialog = false
                                                }
                                            },
                                            title = { Text("Writing Studio") },
                                            text = {
                                                Column(
                                                    modifier = Modifier.verticalScroll(rememberScrollState()),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        "Run a safe prose pass on this entry. Macros like {{char}} and <wi-exclude> are checked automatically.",
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                    Row(
                                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        WritingStudioPass.entries.forEach { pass ->
                                                            FilterChip(
                                                                selected = selectedPass == pass,
                                                                onClick = { selectedPass = pass },
                                                                label = { Text(pass.label) }
                                                            )
                                                        }
                                                    }
                                                    if (selectedPass == WritingStudioPass.CUSTOM) {
                                                        OutlinedTextField(
                                                            value = customPassInstruction,
                                                            onValueChange = { customPassInstruction = it },
                                                            label = { Text("Custom editing instruction") },
                                                            minLines = 2,
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                    }
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        if (isRunningWritingStudio) {
                                                            TextButton(onClick = onCancelWritingPass) {
                                                                Text("Stop")
                                                            }
                                                        } else {
                                                            TextButton(
                                                                onClick = { onRunWritingPass(selectedPass, customPassInstruction) }
                                                            ) {
                                                                Text("Run ${selectedPass.label}")
                                                            }
                                                        }
                                                    }
                                                    if (entryEdit != null) {
                                                        Text(
                                                            "Summary: ${entryEdit.changeSummary}",
                                                            style = MaterialTheme.typography.labelLarge
                                                        )
                                                        if (!entryEdit.preservedMacros) {
                                                            Text(
                                                                "Warning: missing protected token(s): ${entryEdit.missingMacros.joinToString(", ")}",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.error
                                                            )
                                                        }
                                                        Text("Before:", style = MaterialTheme.typography.labelSmall)
                                                        Text(entryEdit.originalText.take(300), style = MaterialTheme.typography.bodySmall)
                                                        Text("After:", style = MaterialTheme.typography.labelSmall)
                                                        Text(entryEdit.proposedText.take(400), style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                            },
                                            confirmButton = {
                                                val entryEdit = pendingWritingEdit?.takeIf { it.entryUid == entry.uid }
                                                if (entryEdit != null) {
                                                    TextButton(onClick = {
                                                        onApplyWritingEdit()
                                                        showWritingStudioDialog = false
                                                    }) {
                                                        Text("Apply Edit")
                                                    }
                                                }
                                            },
                                            dismissButton = {
                                                TextButton(
                                                    enabled = !isRunningWritingStudio,
                                                    onClick = {
                                                        onDismissWritingEdit()
                                                        showWritingStudioDialog = false
                                                    }
                                                ) {
                                                    Text("Close")
                                                }
                                            }
                                        )
                                    }
                                    Box {
                                        Surface(
                                            color = palette.paperMuted,
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, palette.paperBorder),
                                            modifier = Modifier.clickable { showTemplateInsertMenu = true }
                                        ) {
                                            Text(
                                                text = "TEMPLATES ▾",
                                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                                                color = palette.inkSecondary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showTemplateInsertMenu,
                                            onDismissRequest = { showTemplateInsertMenu = false }
                                        ) {
                                            EntryTemplateType.entries.forEach { tpl ->
                                                DropdownMenuItem(
                                                    text = { Text("${tpl.label} Template") },
                                                    onClick = {
                                                        showTemplateInsertMenu = false
                                                        val combined = if (entry.content.isBlank()) tpl.bracketTemplate else "${entry.content}\n${tpl.bracketTemplate}"
                                                        onUpdateEntry(entry.copy(content = combined))
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Entry Title Input (#entry-title)
                            OutlinedTextField(
                                value = entry.comment,
                                onValueChange = { onUpdateEntry(entry.copy(comment = it)) },
                                label = { Text("Entry Title (comment)", color = palette.inkMuted) },
                                singleLine = true,
                                textStyle = InstrumentTypeScale.SectionHeader.copy(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.inkPrimary
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFFAA4933),
                                    unfocusedBorderColor = palette.paperBorder,
                                    focusedContainerColor = palette.paperElevated,
                                    unfocusedContainerColor = palette.paperElevated,
                                    focusedTextColor = palette.inkPrimary,
                                    unfocusedTextColor = palette.inkPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("entry_title_input")
                            )

                            // Entry Content Textarea (#entry-body)
                            OutlinedTextField(
                                value = entry.content,
                                onValueChange = { onUpdateEntry(entry.copy(content = it)) },
                                label = {
                                    Text(
                                        "Lore Content (Prose, W++ `[ key(val); ]`, or Markdown)",
                                        color = palette.inkMuted
                                    )
                                },
                                minLines = 10,
                                maxLines = 22,
                                textStyle = InstrumentTypeScale.BodyProse.copy(color = palette.inkPrimary),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFFAA4933),
                                    unfocusedBorderColor = palette.paperBorder,
                                    focusedContainerColor = palette.paperElevated,
                                    unfocusedContainerColor = palette.paperElevated,
                                    focusedTextColor = palette.inkPrimary,
                                    unfocusedTextColor = palette.inkPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("entry_content_input")
                            )

                            // Manuscript Footer (.edit-meta: WORDS | ~TOKENS)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$wordCount WORDS · ${entry.content.length} CHARS",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.inkMuted
                                )
                                Text(
                                    text = "~${entry.estimateTokens()} TOKENS",
                                    style = InstrumentTypeScale.MonoBadge.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF586467)
                                )
                            }
                        }
                    }
                }

                // Prototype Action Row right below Manuscript (.between: Ask Architect / AI Enhance | Undo)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onAiEnhance("EXPAND") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentCopper,
                            contentColor = Color(0xFF201D20)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_expand_entry_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Enhance", fontWeight = FontWeight.Bold, style = InstrumentTypeScale.CaptionLabel)
                    }

                    OutlinedButton(
                        onClick = onOpenArchitect,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.accentSage),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Ask Architect", style = InstrumentTypeScale.CaptionLabel, color = palette.accentSage)
                    }

                    OutlinedButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.borderStrong)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Undo", style = InstrumentTypeScale.CaptionLabel)
                    }
                }

                // Lumiverse & SillyTavern Quick Macro & Delimiter Toolbar (C31)
                InstrumentSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "MACRO & DELIMITER SNIPPETS",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Surface(
                            color = palette.accentCopperSoft,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, palette.accentCopper),
                            modifier = Modifier.clickable {
                                val current = entry.content.trimStart()
                                val updated = if (current.startsWith("----")) current else "----\n$current"
                                onUpdateEntry(entry.copy(content = updated))
                            }
                        ) {
                            Text(
                                text = "---- Delimiter",
                                style = InstrumentTypeScale.MonoBadge,
                                color = palette.accentCopper,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        listOf(
                            "<wi-exclude>" to "<wi-exclude>classified</wi-exclude>",
                            "<WI exclude>" to "<WI exclude>",
                            "{{@var}}" to "{{@state_var}}",
                            "{{if @var}}" to "\n{{if @var >= 1}}\nSensory cue when condition met\n{{/if}}",
                            "{{pick::A::B}}" to "{{pick::Branch A::Branch B::Branch C}}",
                            "{{roll::1d20}}" to "{{roll::1d20}}",
                            "{{char}} reacts" to "{{char}} will instantly react by "
                        ).forEach { (label, snippet) ->
                            Surface(
                                color = palette.surface2,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, palette.borderStrong),
                                modifier = Modifier.clickable {
                                    val updatedContent = if (entry.content.isBlank()) snippet else "${entry.content.trimEnd()} $snippet"
                                    onUpdateEntry(entry.copy(content = updatedContent))
                                }
                            ) {
                                Text(
                                    text = label,
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                // ============================================================
                // TAB 1: ACTIVATION — Primary Controls + All 39 STEntry Fields
                // ============================================================
                InstrumentSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentStripeColor = palette.accentCopper
                ) {
                    Text(
                        text = "TRIGGER CONFIGURATION",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentCopper
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Primary keys, scan depth, priority order, and progressive disclosure for every SillyTavern V2 & Lumiverse field.",
                        style = InstrumentTypeScale.BodyStandard,
                        color = palette.textSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Enable / Disable Entry Switch (.settings-row in Prototype)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enable entry in simulation & prompt",
                                style = InstrumentTypeScale.ItemTitle,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (!entry.disable) "Active in worldbook context budget" else "Paused (disable = true; content preserved)",
                                style = InstrumentTypeScale.CaptionLabel,
                                color = palette.textSecondary
                            )
                        }
                        Switch(
                            checked = !entry.disable,
                            onCheckedChange = { enabled -> onUpdateEntry(entry.copy(disable = !enabled)) }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Activation Mode Strategy Selector (Constant / Selective / Vector)
                    Text(
                        text = "ACTIVATION STRATEGY",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(
                            Triple("Constant", entry.constant, { onUpdateEntry(entry.copy(constant = true, vectorized = false)) }),
                            Triple("Keyword / Selective", !entry.constant && !entry.vectorized, { onUpdateEntry(entry.copy(constant = false, vectorized = false)) }),
                            Triple("Vectorized", entry.vectorized, { onUpdateEntry(entry.copy(constant = false, vectorized = true)) })
                        ).forEach { (modeTitle, isSelected, onSelect) ->
                            FilterChip(
                                selected = isSelected,
                                onClick = onSelect,
                                label = { Text(modeTitle, style = InstrumentTypeScale.CaptionLabel) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Primary Trigger Keys (key)
                    KeywordTagEditor(
                        label = "Primary Trigger Keys (key)",
                        keys = entry.key,
                        onKeysChanged = { onUpdateEntry(entry.copy(key = it)) }
                    )

                    if (keywordWarnings.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        keywordWarnings.forEach { warn ->
                            Text(
                                text = "⚠ ${warn.keyword}: ${warn.reason}",
                                style = InstrumentTypeScale.CaptionLabel,
                                color = palette.accentBrass
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Blind-Spot Synonym & Inflection Generator (C17)
                    OutlinedButton(
                        onClick = onGenerateBlindSpotSynonyms,
                        border = BorderStroke(1.dp, palette.accentSage),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_blind_spot_synonyms_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.accentSage, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Suggest Blind-Spot Synonym & Inflection Keys",
                            style = InstrumentTypeScale.CaptionLabel,
                            color = palette.accentSage
                        )
                    }

                    if (blindSpotSuggestions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Suggested Synonyms & Plurals (Tap to Add):",
                            style = InstrumentTypeScale.MonoBadge,
                            color = palette.accentBrass
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            blindSpotSuggestions.forEach { suggKey ->
                                Surface(
                                    color = palette.surface2,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, palette.accentBrass),
                                    modifier = Modifier
                                        .clickable { onAddBlindSpotKey(suggKey) }
                                        .testTag("blind_spot_suggestion_$suggKey")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, tint = palette.accentBrass, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = suggKey,
                                            style = InstrumentTypeScale.MonoBadge,
                                            color = palette.accentBrass
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Scan Depth & Priority Order Row (from Prototype Activation tab)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = entry.depth.toString(),
                            onValueChange = { v -> v.toIntOrNull()?.let { onUpdateEntry(entry.copy(depth = it.coerceIn(0, 100))) } },
                            label = { Text("Injection Depth (@D)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = entry.order.toString(),
                            onValueChange = { v -> v.toIntOrNull()?.let { onUpdateEntry(entry.copy(order = it.coerceIn(0, 999))) } },
                            label = { Text("Order / Priority (0-999)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Insertion Position (0..4) + Kanban Tier Quick Presets (C07)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("INSERTION POSITION", style = InstrumentTypeScale.MonoBadge, color = palette.textSecondary)
                        TextButton(onClick = { onUpdateEntry(entry.applyTemplateDefaults(detectedType)) }) {
                            Text("Reset to ${detectedType.badgeCode} Defaults", style = InstrumentTypeScale.CaptionLabel)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        EntryTemplateType.fromPositionLabels().forEach { (posInt, label) ->
                            val selected = entry.position == posInt
                            Surface(
                                color = if (selected) palette.accentCopperSoft else palette.surface2,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) palette.accentCopper else palette.borderStrong),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onUpdateEntry(entry.copy(position = posInt)) }
                            ) {
                                Text(
                                    text = label,
                                    style = InstrumentTypeScale.CaptionLabel,
                                    color = if (selected) palette.accentCopper else palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("6-TIER PRIORITY KANBAN PRESET (C07):", style = InstrumentTypeScale.MonoBadge, color = palette.textMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        KanbanPriorityTier.entries.forEach { tier ->
                            FilterChip(
                                selected = entry.order in tier.orderRange,
                                onClick = { onMoveToKanbanTier(tier) },
                                label = { Text(tier.shortBadge, style = InstrumentTypeScale.MonoBadge) }
                            )
                        }
                    }
                }

                // ============================================================
                // PROGRESSIVE DISCLOSURE ACCORDIONS FOR ALL 39 STEntry FIELDS
                // ============================================================

                // 1. Secondary Keys & Selective Logic Gates
                ProgressiveDisclosureAccordion(
                    title = "Secondary Keys & Selective Logic Gate",
                    badgeText = if (entry.selective) SelectiveLogicType.fromCode(entry.selectiveLogic).label else "OFF",
                    initiallyExpanded = entry.selective || entry.keysecondary.isNotEmpty()
                ) {
                    KeywordTagEditor(
                        label = "Secondary / Cross-Reference Keys (keysecondary)",
                        keys = entry.keysecondary,
                        onKeysChanged = { onUpdateEntry(entry.copy(keysecondary = it)) },
                        warnBroadKeys = false,
                        placeholder = "Add secondary key..."
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Enable Selective Logic Gate (selective)",
                            style = InstrumentTypeScale.CaptionLabel,
                            color = palette.textPrimary
                        )
                        Switch(
                            checked = entry.selective,
                            onCheckedChange = { onUpdateEntry(entry.copy(selective = it)) }
                        )
                    }
                    if (entry.selective) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SelectiveLogicType.entries.forEach { gate ->
                                FilterChip(
                                    selected = entry.selectiveLogic == gate.code,
                                    onClick = { onUpdateEntry(entry.copy(selectiveLogic = gate.code)) },
                                    label = { Text(gate.label, style = InstrumentTypeScale.MonoBadge) }
                                )
                            }
                        }
                        Text(
                            text = SelectiveLogicType.fromCode(entry.selectiveLogic).description,
                            style = InstrumentTypeScale.CaptionLabel,
                            color = palette.textSecondary
                        )
                    }
                }

                // 2. Inclusion Groups, Weight, Probability & Scoring
                ProgressiveDisclosureAccordion(
                    title = "Inclusion Groups, Weight & Trigger Probability",
                    badgeText = "${entry.probability}% · ${entry.group.ifBlank { "ungrouped" }}"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = entry.group,
                            onValueChange = { onUpdateEntry(entry.copy(group = it)) },
                            label = { Text("Inclusion Group (group)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = entry.groupWeight.toString(),
                            onValueChange = { v -> v.toIntOrNull()?.let { onUpdateEntry(entry.copy(groupWeight = it.coerceIn(1, 1000))) } },
                            label = { Text("Group Weight") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = entry.groupOverride,
                            onClick = { onUpdateEntry(entry.copy(groupOverride = !entry.groupOverride)) },
                            label = { Text("Prioritize Inclusion (groupOverride)") }
                        )
                        FilterChip(
                            selected = entry.useGroupScoring,
                            onClick = { onUpdateEntry(entry.copy(useGroupScoring = !entry.useGroupScoring)) },
                            label = { Text("Use Group Scoring") }
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Use Probability Gate (${entry.probability}%)",
                            style = InstrumentTypeScale.CaptionLabel,
                            color = palette.textPrimary
                        )
                        Switch(
                            checked = entry.useProbability,
                            onCheckedChange = { onUpdateEntry(entry.copy(useProbability = it)) }
                        )
                    }
                    Slider(
                        value = entry.probability.toFloat(),
                        onValueChange = { onUpdateEntry(entry.copy(probability = it.toInt().coerceIn(1, 100))) },
                        valueRange = 1f..100f
                    )
                }

                // 3. Temporal State Timers & Recursion Controls
                ProgressiveDisclosureAccordion(
                    title = "Temporal Timers & Recursion Guards",
                    badgeText = "Sticky ${entry.sticky} · CD ${entry.cooldown} · Delay ${entry.delay}"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = entry.sticky.toString(),
                            onValueChange = { v -> v.toIntOrNull()?.let { onUpdateEntry(entry.copy(sticky = it.coerceAtLeast(0))) } },
                            label = { Text("Sticky Turns") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = entry.cooldown.toString(),
                            onValueChange = { v -> v.toIntOrNull()?.let { onUpdateEntry(entry.copy(cooldown = it.coerceAtLeast(0))) } },
                            label = { Text("Cooldown") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = entry.delay.toString(),
                            onValueChange = { v -> v.toIntOrNull()?.let { onUpdateEntry(entry.copy(delay = it.coerceAtLeast(0))) } },
                            label = { Text("Delay Turns") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = entry.preventRecursion,
                            onClick = { onUpdateEntry(entry.copy(preventRecursion = !entry.preventRecursion)) },
                            label = { Text("Prevent Further Recursion") }
                        )
                        FilterChip(
                            selected = entry.excludeRecursion,
                            onClick = { onUpdateEntry(entry.copy(excludeRecursion = !entry.excludeRecursion)) },
                            label = { Text("Non-Recursable (excludeRecursion)") }
                        )
                        FilterChip(
                            selected = entry.delayUntilRecursion,
                            onClick = { onUpdateEntry(entry.copy(delayUntilRecursion = !entry.delayUntilRecursion)) },
                            label = { Text("Delay Until Recursion") }
                        )
                    }
                }

                // 4. Scan Overrides, Character Filter, Outlet & Scene Metadata (Remaining STEntry fields)
                ProgressiveDisclosureAccordion(
                    title = "Scan Scope, Character Filter, Outlet & Scene Metadata",
                    badgeText = "All 39 STEntry Fields"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = entry.scanDepth?.toString().orEmpty(),
                            onValueChange = { v ->
                                val parsed = v.trim().toIntOrNull()
                                onUpdateEntry(entry.copy(scanDepth = parsed))
                            },
                            label = { Text("Custom Scan Depth (blank=global)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = entry.displayIndex.toString(),
                            onValueChange = { v -> v.toIntOrNull()?.let { onUpdateEntry(entry.copy(displayIndex = it)) } },
                            label = { Text("Display Index") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = entry.caseSensitive,
                            onClick = { onUpdateEntry(entry.copy(caseSensitive = !entry.caseSensitive)) },
                            label = { Text("Case Sensitive") }
                        )
                        FilterChip(
                            selected = entry.matchWholeWords == true,
                            onClick = {
                                val next = when (entry.matchWholeWords) {
                                    null -> true
                                    true -> false
                                    false -> null
                                }
                                onUpdateEntry(entry.copy(matchWholeWords = next))
                            },
                            label = {
                                Text(
                                    "Whole Words: ${entry.matchWholeWords?.toString() ?: "Default"}"
                                )
                            }
                        )
                        FilterChip(
                            selected = entry.ignoreBudget,
                            onClick = { onUpdateEntry(entry.copy(ignoreBudget = !entry.ignoreBudget)) },
                            label = { Text("Ignore Token Budget") }
                        )
                        FilterChip(
                            selected = entry.excludeGreeting,
                            onClick = { onUpdateEntry(entry.copy(excludeGreeting = !entry.excludeGreeting)) },
                            label = { Text("Exclude Turn-1 Greeting") }
                        )
                        FilterChip(
                            selected = entry.addMemo,
                            onClick = { onUpdateEntry(entry.copy(addMemo = !entry.addMemo)) },
                            label = { Text("Add Memo Comment") }
                        )
                        FilterChip(
                            selected = entry.activeInstructionEnabled,
                            onClick = { onUpdateEntry(entry.copy(activeInstructionEnabled = !entry.activeInstructionEnabled)) },
                            label = { Text("Active Instruction") }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = entry.outletName,
                            onValueChange = { onUpdateEntry(entry.copy(outletName = it)) },
                            label = { Text("Outlet Name (outletName)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = entry.role,
                            onValueChange = { onUpdateEntry(entry.copy(role = it)) },
                            label = { Text("Injection Role (system/user/assistant)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Generation Triggers Array (triggers)
                    KeywordTagEditor(
                        label = "Generation Trigger Types (triggers: normal, continue, swipe...)",
                        keys = entry.triggers,
                        onKeysChanged = { onUpdateEntry(entry.copy(triggers = it)) },
                        warnBroadKeys = false,
                        placeholder = "Add generation trigger..."
                    )

                    // Character Filter (characterFilter: isExclude, names, tags)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Character Filter Mode: ${if (entry.characterFilter.isExclude) "Exclude Listed" else "Include Only Listed"}",
                            style = InstrumentTypeScale.CaptionLabel,
                            color = palette.textPrimary
                        )
                        Switch(
                            checked = entry.characterFilter.isExclude,
                            onCheckedChange = {
                                onUpdateEntry(
                                    entry.copy(
                                        characterFilter = entry.characterFilter.copy(isExclude = it)
                                    )
                                )
                            }
                        )
                    }
                    KeywordTagEditor(
                        label = "Character Filter Names (characterFilter.names)",
                        keys = entry.characterFilter.names,
                        onKeysChanged = {
                            onUpdateEntry(
                                entry.copy(
                                    characterFilter = entry.characterFilter.copy(names = it)
                                )
                            )
                        },
                        warnBroadKeys = false,
                        placeholder = "Add character name..."
                    )
                    KeywordTagEditor(
                        label = "Character Filter Tags (characterFilter.tags)",
                        keys = entry.characterFilter.tags,
                        onKeysChanged = {
                            onUpdateEntry(
                                entry.copy(
                                    characterFilter = entry.characterFilter.copy(tags = it)
                                )
                            )
                        },
                        warnBroadKeys = false,
                        placeholder = "Add character tag..."
                    )

                    // Scene Event Metadata (sceneEventType, sceneSeverity)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = entry.sceneEventType,
                            onValueChange = { onUpdateEntry(entry.copy(sceneEventType = it)) },
                            label = { Text("Scene Event Type") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = entry.sceneSeverity,
                            onValueChange = { onUpdateEntry(entry.copy(sceneSeverity = it)) },
                            label = { Text("Scene Severity") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            2 -> {
                // ============================================================
                // TAB 2: CONNECTIONS — Prototype .create-line Relationship Rows
                // ============================================================
                InstrumentSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentStripeColor = palette.accentSage
                ) {
                    Text(
                        text = "KNOWN REFERENCES (${crossRefMentions.size})",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentCopper
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Follow relationships without leaving your editing context, or bind missing trigger keys in one tap.",
                        style = InstrumentTypeScale.BodyStandard,
                        color = palette.textSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (crossRefMentions.isEmpty()) {
                        Text(
                            text = "No linked entries detected yet. Mention other characters, factions, or locations inside this entry's prose to surface cross-references.",
                            style = InstrumentTypeScale.BodyStandard,
                            color = palette.textMuted
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            crossRefMentions.forEach { mention ->
                                val otherUid = if (mention.sourceUidOrId == entry.uid.toString()) {
                                    mention.targetUidOrId.toIntOrNull()
                                } else {
                                    mention.sourceUidOrId.toIntOrNull()
                                }
                                Surface(
                                    color = palette.surface2,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, palette.borderStrong),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = otherUid != null) {
                                            if (otherUid != null && allEntries.any { it.uid == otherUid }) {
                                                onOpenLinkedEntry(otherUid)
                                            }
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "↗",
                                            style = InstrumentTypeScale.SectionHeader,
                                            color = palette.accentCopper
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${mention.sourceTitle} → ${mention.targetTitle}",
                                                style = InstrumentTypeScale.ItemTitle,
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = "Phrase: \"${mention.matchedPhrase}\" · ${mention.targetType}",
                                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                                                color = palette.textSecondary
                                            )
                                        }
                                        if (!mention.isKeywordAlreadyLinked) {
                                            Button(
                                                onClick = { onApplyCrossRef(mention) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = palette.accentCopper,
                                                    contentColor = Color(0xFF201D20)
                                                ),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = if (mention.targetType == "UNCREATED_ENTITY") "Create Stub" else "Bind Key",
                                                    style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        } else {
                                            StateSemanticsBadge(
                                                label = "LINKED ✓",
                                                kind = StateSemanticsKind.SELECTIVE
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onOpenTraceStation,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.accentCopper)
                    ) {
                        Text("Open relationship map", color = palette.accentCopper)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = palette.accentCopper,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            3 -> {
                // ============================================================
                // TAB 3: AI & REFACTOR TOOLS (C14, C15, C16, K08)
                // ============================================================
                InstrumentSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentStripeColor = palette.accentCopper
                ) {
                    Text(
                        text = "AI CO-WRITER & PROSE REFINEMENT",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentCopper
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { onAiEnhance("EXPAND") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentCopper,
                                contentColor = Color(0xFF201D20)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_expand_entry_button")
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("AI Enhance", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onAiEnhance("CONTINUE") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("AI Continue")
                        }
                        OutlinedButton(
                            onClick = { onAiEnhance("FIX_KEYS") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("AI Fix Keys")
                        }
                    }
                }

                InstrumentSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentStripeColor = palette.accentSage
                ) {
                    Text(
                        text = "CONTEXT HEADER & ENTITY DECOMPOSITION",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentSage
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onAutoContextualize,
                        border = BorderStroke(1.dp, palette.accentSage),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("entry_auto_contextualize_button")
                    ) {
                        Text(
                            "Prepend + [Entity: Name] Context Header",
                            style = InstrumentTypeScale.CaptionLabel,
                            color = palette.accentSage
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onSplitNpc,
                            border = BorderStroke(1.dp, palette.accentCopper),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("3-Part NPC Split", style = InstrumentTypeScale.CaptionLabel, color = palette.accentCopper)
                        }
                        OutlinedButton(
                            onClick = { showSplitPreviewDialog = true },
                            border = BorderStroke(1.dp, palette.accentBrass),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Split Oversized (2x)", style = InstrumentTypeScale.CaptionLabel, color = palette.accentBrass)
                        }
                        OutlinedButton(
                            onClick = onPromoteToCard,
                            border = BorderStroke(1.dp, palette.accentSage),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Promote to Card", style = InstrumentTypeScale.CaptionLabel, color = palette.accentSage)
                        }
                    }
                }
            }
        }
    }

    if (showSplitPreviewDialog) {
        EntrySplitPreviewDialog(
            entry = entry,
            onDismiss = { showSplitPreviewDialog = false },
            onConfirmSplit = { splitIndex, p1, p2, preserve ->
                showSplitPreviewDialog = false
                onAutoSplitOversized(splitIndex, p1, p2, preserve)
            }
        )
    }

    if (showConfirmDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteDialog = false },
            containerColor = palette.surface1,
            title = { Text("Delete '${entry.comment}'?", color = palette.textPrimary) },
            text = {
                Text(
                    "Entry #${entry.uid} will be removed from the active worldbook. You can Undo this from the top bar.",
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteDialog = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.semanticDanger)
                ) {
                    Text("Delete Entry")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FindAndReplaceModal(
    onDismiss: () -> Unit,
    onApply: (String, String, Boolean) -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    var findText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var ignoreCase by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface1,
        title = { Text("Bulk Find & Replace Across Lorebook", color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = findText,
                    onValueChange = { findText = it },
                    label = { Text("Find phrase or entity name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = replaceText,
                    onValueChange = { replaceText = it },
                    label = { Text("Replace with") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = ignoreCase, onCheckedChange = { ignoreCase = it })
                    Text("Case-insensitive matching", style = InstrumentTypeScale.BodyStandard, color = palette.textSecondary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(findText, replaceText, ignoreCase) },
                enabled = findText.isNotEmpty()
            ) {
                Text("Replace All")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
@Composable
private fun EventGroupCreatorModal(
    onDismiss: () -> Unit,
    onCreateGroup: (String, String, Int, List<EventOutcomeItem>) -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    var selectedPreset by remember { mutableStateOf(EventGroupPreset.COMBAT_ROLL) }
    var groupName by remember { mutableStateOf(selectedPreset.groupName) }
    var triggerKey by remember { mutableStateOf(selectedPreset.triggerKey) }
    var stickyDuration by remember { mutableIntStateOf(selectedPreset.stickyDuration) }
    var outcomes by remember { mutableStateOf(selectedPreset.defaultOutcomes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface1,
        title = { Text("Weighted Event Group Creator", color = palette.textPrimary) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Creates weighted random outcome entries sharing a trigger keyword so SillyTavern rolls one dynamic outcome.",
                    style = InstrumentTypeScale.BodyStandard,
                    color = palette.textSecondary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    EventGroupPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = {
                                selectedPreset = preset
                                groupName = preset.groupName
                                triggerKey = preset.triggerKey
                                stickyDuration = preset.stickyDuration
                                outcomes = preset.defaultOutcomes
                            },
                            label = { Text(preset.title) }
                        )
                    }
                }
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text("Inclusion Group ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = triggerKey,
                    onValueChange = { triggerKey = it },
                    label = { Text("Shared Trigger Keyword") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Outcomes (${outcomes.size})", style = InstrumentTypeScale.ItemTitle, color = palette.textPrimary)
                    TextButton(
                        onClick = {
                            val eq = (100 / maxOf(1, outcomes.size))
                            outcomes = outcomes.map { it.copy(weight = eq) }
                        }
                    ) {
                        Text("Equalize Weights")
                    }
                }
                outcomes.forEachIndexed { idx, item ->
                    Surface(
                        color = palette.surface2,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.borderStrong),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = "${item.label} (${item.weight}%)",
                                style = InstrumentTypeScale.CaptionLabel,
                                color = palette.accentBrass
                            )
                            Text(
                                text = item.content,
                                style = InstrumentTypeScale.BodyStandard,
                                color = palette.textSecondary
                            )
                            Slider(
                                value = item.weight.toFloat(),
                                onValueChange = { w ->
                                    outcomes = outcomes.mapIndexed { i, o ->
                                        if (i == idx) o.copy(weight = w.toInt()) else o
                                    }
                                },
                                valueRange = 5f..100f
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreateGroup(groupName, triggerKey, stickyDuration, outcomes) },
                modifier = Modifier.testTag("confirm_create_event_group_button")
            ) {
                Text("Compile ${outcomes.size} Weighted Entries")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EntrySplitPreviewDialog(
    entry: STEntry,
    onDismiss: () -> Unit,
    onConfirmSplit: (splitIndex: Int, part1Title: String, part2Title: String, preserveRules: Boolean) -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    val initialPlan = remember(entry.content) { UniversalExporter.previewEntrySplit(entry) }
    val unitCount = initialPlan?.units?.size ?: 0
    var splitIdx by remember(entry.uid, unitCount) { mutableIntStateOf((unitCount / 2).coerceAtLeast(1)) }
    var preserveRules by remember(entry.uid) { mutableStateOf(true) }
    val baseTitle = remember(entry.comment, entry.uid) { entry.comment.ifBlank { "Entry #${entry.uid}" } }
    var part1Title by remember(entry.uid) { mutableStateOf("$baseTitle (Part 1: Overview)") }
    var part2Title by remember(entry.uid) { mutableStateOf("$baseTitle (Part 2: Deep Chronicles)") }
    val plan = remember(entry, splitIdx, preserveRules) {
        UniversalExporter.previewEntrySplit(entry, splitIdx, preserveRules)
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
                        text = "Preview Entry Split",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                if (plan == null) {
                    Text(
                        text = "This entry needs at least 2 paragraphs, sentences, or lines so neither split side is empty.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = onDismiss) { Text("Close") }
                    }
                } else {
                    Text(
                        text = "Splitting on ${plan.unitKind} · After #${plan.splitIndex} of ${plan.units.size} (Original ~${plan.originalTokens}t)",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                        color = palette.accentBrass
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { splitIdx = (splitIdx - 1).coerceAtLeast(1) },
                            enabled = splitIdx > 1
                        ) { Text("◀ Earlier") }
                        Spacer(modifier = Modifier.weight(1f))
                        OutlinedButton(
                            onClick = { splitIdx = (splitIdx + 1).coerceAtMost(plan.units.lastIndex) },
                            enabled = splitIdx < plan.units.lastIndex
                        ) { Text("Later ▶") }
                    }
                    if (plan.units.size > 2) {
                        Slider(
                            value = splitIdx.toFloat(),
                            onValueChange = { splitIdx = it.toInt().coerceIn(1, plan.units.lastIndex) },
                            valueRange = 1f..plan.units.lastIndex.toFloat(),
                            steps = (plan.units.size - 3).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = palette.accentCopper,
                                activeTrackColor = palette.accentCopper
                            )
                        )
                    }

                    OutlinedTextField(
                        value = part1Title,
                        onValueChange = { part1Title = it },
                        label = { Text("Part 1 title (~${plan.part1Tokens}t)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        color = palette.surface1,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = plan.part1Body.take(360) + if (plan.part1Body.length > 360) "…" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    OutlinedTextField(
                        value = part2Title,
                        onValueChange = { part2Title = it },
                        label = { Text("Part 2 title (~${plan.part2Tokens}t)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        color = palette.surface1,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = plan.part2Body.take(360) + if (plan.part2Body.length > 360) "…" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { preserveRules = !preserveRules }
                    ) {
                        Checkbox(checked = preserveRules, onCheckedChange = { preserveRules = it })
                        Text(
                            text = "Preserve activation rules (recommended)",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                    }
                    Surface(
                        color = palette.accentBrassSoft,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = plan.activationImpactNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = { onConfirmSplit(plan.splitIndex, part1Title, part2Title, preserveRules) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentCopper,
                                contentColor = palette.inkPrimary
                            )
                        ) {
                            Text("Split into 2 Entries", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
