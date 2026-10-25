package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.unit.sp
import com.example.model.DreamWeaverBook
import com.example.model.SelectiveLogicType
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
import com.example.model.CrossRefMention
import com.example.model.EntryTemplateType
import com.example.model.EventGroupPreset
import com.example.model.EventOutcomeItem
import com.example.model.LoreCategoryTag
import com.example.model.LorebookSortOption
import com.example.model.LorebookStatusFilter
import com.example.model.NamingTaxonomyStyle
import com.example.model.STEntry
import com.example.ui.components.ArcaneSectionCard
import com.example.ui.components.EntityTypeBadge
import com.example.ui.components.KeywordTagEditor
import com.example.ui.components.TokenMeterChip
import com.example.ui.components.accentColor
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ArcaneViolet
import com.example.ui.theme.ColorDynamicTrigger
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
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.RoseError
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.LoreMasterUiState
import com.example.viewmodel.LoreMasterViewModel
import com.example.viewmodel.MainWorkspaceTab
import com.example.viewmodel.StudioSubMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    modifier: Modifier = Modifier
) {
    val project = uiState.activeProject ?: return
    val entries = project.lorebook.entries
    var showAddTemplateMenu by remember { mutableStateOf(false) }
    var showFindReplaceDialog by remember { mutableStateOf(false) }
    var showEventGroupDialog by remember { mutableStateOf(false) }
    var isMultiSelectMode by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Focused Full-Screen Entry Editor when an entry is opened
        val activeEntry = uiState.activeEntry
        if (uiState.studioSubMode == StudioSubMode.LOREBOOK_ENTRIES &&
            uiState.isEditingEntryFullScreen &&
            activeEntry != null
        ) {
            BackHandler { viewModel.closeEntryFullScreenEditor() }
            FullScreenEntryDetailEditor(
                entry = activeEntry,
                pendingEnhancedEntry = uiState.pendingEnhancedEntry,
                crossRefMentions = uiState.crossRefMentions.filter {
                    it.sourceUidOrId == activeEntry.uid.toString() || it.targetUidOrId == activeEntry.uid.toString()
                },
                blindSpotSuggestions = uiState.blindSpotSuggestions[activeEntry.uid].orEmpty(),
                onBack = viewModel::closeEntryFullScreenEditor,
                onUpdateEntry = viewModel::updateEntry,
                onDuplicate = { viewModel.duplicateEntry(activeEntry.uid) },
                onDelete = {
                    viewModel.deleteEntry(activeEntry.uid)
                    viewModel.closeEntryFullScreenEditor()
                },
                onPromoteToCard = { viewModel.promoteEntryToCharacterCard(activeEntry) },
                onAiEnhance = viewModel::runAiEntryEnhancement,
                onAcceptPending = viewModel::acceptPendingEntryEnhancement,
                onRejectPending = viewModel::rejectPendingEntryEnhancement,
                onApplyCrossRef = viewModel::applySingleCrossRef,
                onSplitNpc = { viewModel.splitNpcEntry(activeEntry.uid) },
                onGenerateBlindSpotSynonyms = { viewModel.generateBlindSpotSynonymsForEntry(activeEntry.uid) },
                onAddBlindSpotKey = { kw -> viewModel.addBlindSpotKeywordToEntry(activeEntry.uid, kw) },
                onAutoContextualize = { viewModel.autoContextualizeSingleEntry(activeEntry.uid) }
            )
            return@Column
        }

        // Focused Full-Screen Character Card Editor when a card is opened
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
                onDismissSlimDown = viewModel::dismissCardSlimDownResult
            )
            return@Column
        }

        // 1. Clean Linear-Style Segmented Switcher: Lorebook V2 vs Character Cards V2
        Surface(
            color = ObsidianCard,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioSubMode.entries.forEach { mode ->
                    val selected = uiState.studioSubMode == mode
                    val badgeCount = if (mode == StudioSubMode.LOREBOOK_ENTRIES) entries.size else project.characterCards.size
                    Surface(
                        color = if (selected) IrisPrimary.copy(alpha = 0.22f) else ObsidianCard,
                        shape = RoundedCornerShape(9.dp),
                        border = if (selected) BorderStroke(1.dp, IrisPrimary) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.setStudioSubMode(mode) }
                            .testTag("studio_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp)
                        ) {
                            Text(
                                text = "${mode.label} ($badgeCount)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) TextPrimary else TextSecondary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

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
                onDismissSlimDown = viewModel::dismissCardSlimDownResult
            )
            return@Column
        }

        // --- CLEAN LOREBOOK V2 CODEX DIRECTORY ---
        var selectedSortOption by remember { mutableStateOf(LorebookSortOption.CATEGORY_AND_PRIORITY) }
        var selectedStatusFilter by remember { mutableStateOf(LorebookStatusFilter.ALL) }
        var showSortMenu by remember { mutableStateOf(false) }
        var showStatusMenu by remember { mutableStateOf(false) }

        val filteredEntries = remember(
            entries,
            uiState.searchQuery,
            uiState.selectedCategoryFilter,
            selectedStatusFilter,
            selectedSortOption
        ) {
            val baseFiltered = entries.filter { entry ->
                if (entry.isSectionDivider()) {
                    // Only show section dividers when no search query is active and status filter is ALL
                    if (uiState.searchQuery.isNotBlank() || selectedStatusFilter != LorebookStatusFilter.ALL) {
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
                    entry.content.contains(uiState.searchQuery, ignoreCase = true)

                val matchesCategory = uiState.selectedCategoryFilter == null ||
                    entry.detectCategoryTag() == uiState.selectedCategoryFilter

                val matchesStatus = when (selectedStatusFilter) {
                    LorebookStatusFilter.ALL -> true
                    LorebookStatusFilter.ENABLED_ONLY -> !entry.disable
                    LorebookStatusFilter.DISABLED_ONLY -> entry.disable
                    LorebookStatusFilter.CONSTANT_ONLY -> entry.constant && !entry.disable
                    LorebookStatusFilter.KEYWORD_ONLY -> !entry.constant && !entry.vectorized && !entry.disable
                    LorebookStatusFilter.VECTOR_ONLY -> entry.vectorized && !entry.disable
                }

                matchesSearch && matchesCategory && matchesStatus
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
                LorebookSortOption.TOKENS_DESC -> {
                    baseFiltered.sortedByDescending { it.estimateTokens() }
                }
                LorebookSortOption.TOKENS_ASC -> {
                    baseFiltered.sortedBy { it.estimateTokens() }
                }
                LorebookSortOption.UID_ASC -> {
                    baseFiltered.sortedBy { it.uid }
                }
            }
        }

        // 1. Top Search & Action Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::setSearchQuery,
                placeholder = { Text("Search entries, keys, or lore...", style = MaterialTheme.typography.bodySmall, color = TextMuted) },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = "Search entries", tint = TextMuted, modifier = Modifier.size(18.dp))
                },
                trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = TextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                } else null,
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IrisPrimary,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedContainerColor = ObsidianCard,
                    unfocusedContainerColor = ObsidianCard
                ),
                modifier = Modifier.weight(1f).testTag("entry_search_input")
            )

            // Creation & Organization Wizard Button
            Button(
                onClick = { viewModel.setCreationWizardOpen(true) },
                colors = ButtonDefaults.buttonColors(containerColor = LuminaCyan),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(52.dp).testTag("open_creation_wizard_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ObsidianAbyss, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Wizard", color = ObsidianAbyss, fontWeight = FontWeight.Bold)
            }

            // Add Entry Dropdown
            Box {
                Button(
                    onClick = { showAddTemplateMenu = true },
                    colors = ButtonDefaults.buttonColors(containerColor = IrisPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(52.dp).testTag("add_entry_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Entry", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Entry")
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

        // 2. Native Lumiverse / SillyTavern Sort, Status Filter & View Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            // Sort By Dropdown
            Box {
                FilterChip(
                    selected = true,
                    onClick = { showSortMenu = true },
                    label = {
                        Text(
                            text = "Sort: ${selectedSortOption.shortLabel} ▾",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = IrisPrimary.copy(alpha = 0.24f),
                        selectedLabelColor = IrisLight
                    ),
                    border = BorderStroke(1.dp, IrisLight.copy(alpha = 0.5f)),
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
                                        Icon(Icons.Default.Check, contentDescription = null, tint = IrisLight, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = opt.label,
                                        fontWeight = if (selectedSortOption == opt) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedSortOption == opt) IrisLight else TextPrimary
                                    )
                                }
                            },
                            onClick = {
                                selectedSortOption = opt
                                showSortMenu = false
                            }
                        )
                    }
                }
            }

            // Status / Trigger Filter Dropdown
            Box {
                val isStatusFiltered = selectedStatusFilter != LorebookStatusFilter.ALL
                FilterChip(
                    selected = isStatusFiltered,
                    onClick = { showStatusMenu = true },
                    label = {
                        Text(
                            text = "Filter: ${selectedStatusFilter.shortLabel} ▾",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LuminaCyan.copy(alpha = 0.22f),
                        selectedLabelColor = LuminaCyan
                    ),
                    border = BorderStroke(1.dp, if (isStatusFiltered) LuminaCyan else ObsidianBorder),
                    modifier = Modifier.testTag("codex_status_filter_dropdown_button")
                )
                DropdownMenu(
                    expanded = showStatusMenu,
                    onDismissRequest = { showStatusMenu = false }
                ) {
                    LorebookStatusFilter.entries.forEach { statusOpt ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (selectedStatusFilter == statusOpt) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = LuminaCyan, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = statusOpt.label,
                                        fontWeight = if (selectedStatusFilter == statusOpt) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedStatusFilter == statusOpt) LuminaCyan else TextPrimary
                                    )
                                }
                            },
                            onClick = {
                                selectedStatusFilter = statusOpt
                                showStatusMenu = false
                            }
                        )
                    }
                }
            }

            // 2-Way View Mode Toggle: Color Cards vs Compact Rows
            listOf(
                "CARDS" to "🎨 Cards",
                "COMPACT" to "☰ Compact"
            ).forEach { (modeCode, modeLabel) ->
                val selected = (uiState.studioEntryViewMode == modeCode) ||
                    (modeCode == "CARDS" && uiState.studioEntryViewMode == "KANBAN_6_TIER")
                FilterChip(
                    selected = selected,
                    onClick = {
                        viewModel.toggleColorCards(modeCode == "CARDS")
                        viewModel.setStudioEntryViewMode(modeCode)
                    },
                    label = { Text(modeLabel, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = IrisPrimary.copy(alpha = 0.26f),
                        selectedLabelColor = IrisLight
                    ),
                    modifier = Modifier.testTag("studio_view_mode_${modeCode.lowercase()}")
                )
            }

            val nonDivEntries = remember(entries) { entries.filterNot { it.isSectionDivider() } }
            val constantTokens = remember(nonDivEntries) {
                nonDivEntries.filter { it.constant && !it.disable }.sumOf { it.estimateTokens() }
            }
            val totalArchiveTokens = remember(nonDivEntries) {
                nonDivEntries.sumOf { it.estimateTokens() }
            }
            var showTokenBudgetEditor by remember { mutableStateOf(false) }

            FilterChip(
                selected = showTokenBudgetEditor,
                onClick = { showTokenBudgetEditor = !showTokenBudgetEditor },
                label = {
                    Text(
                        text = "⚡ Cap: ${project.lorebook.tokenBudget}t (Const ${constantTokens}t • Book ${totalArchiveTokens}t) ▾",
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = LuminaCyan.copy(alpha = 0.22f),
                    selectedLabelColor = LuminaCyan
                ),
                border = BorderStroke(
                    1.dp,
                    if (constantTokens > project.lorebook.tokenBudget * 0.65) AmberWarning else LuminaCyan.copy(alpha = 0.5f)
                ),
                modifier = Modifier.testTag("codex_token_budget_chip")
            )

            FilterChip(
                selected = false,
                onClick = { showEventGroupDialog = true },
                label = { Text("Event Group", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(Icons.Default.Casino, contentDescription = "Event Group Creator", tint = LuminaGold, modifier = Modifier.size(15.dp))
                },
                modifier = Modifier.testTag("open_event_group_creator_button")
            )

            FilterChip(
                selected = false,
                onClick = { showFindReplaceDialog = true },
                label = { Text("Find & Replace", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(Icons.Default.FindReplace, contentDescription = "Find and Replace", tint = LuminaCyan, modifier = Modifier.size(15.dp))
                }
            )

            FilterChip(
                selected = isMultiSelectMode,
                onClick = {
                    isMultiSelectMode = !isMultiSelectMode
                    if (!isMultiSelectMode) viewModel.clearMultiSelection()
                },
                label = {
                    Text(
                        if (isMultiSelectMode) "Done (${uiState.multiSelectedEntryUids.size})" else "Bulk",
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (isMultiSelectMode) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                        contentDescription = "Bulk Select Mode",
                        modifier = Modifier.size(15.dp)
                    )
                }
            )

            if (showTokenBudgetEditor) {
                AlertDialog(
                    onDismissRequest = { showTokenBudgetEditor = false },
                    containerColor = ObsidianCard,
                    title = {
                        Text(
                            text = "⚡ Per-Turn Lorebook Token Budget",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        val budget = project.lorebook.tokenBudget.coerceIn(500, 16000)
                        val remaining = maxOf(0, budget - constantTokens)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                color = ObsidianAbyss,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, LuminaCyan.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "• Per-Turn Trigger Cap (${budget}t): Maximum tokens of lore injected on a SINGLE chat turn (🔵 Constant: ${constantTokens}t + 🟢 Room for keyword triggers: ${remaining}t).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "• Total Lorebook Archive (${totalArchiveTokens}t): Unlimited! Dormant entries sitting in your Lorebook cost 0 tokens until triggered in chat.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldSuccess
                                    )
                                }
                            }

                            Text(
                                text = "Active Per-Turn Budget: $budget tokens",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = LuminaGold,
                                fontWeight = FontWeight.Bold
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
                                listOf(
                                    1500 to "1,500t",
                                    3000 to "3,000t",
                                    4500 to "4,500t",
                                    8000 to "8,000t",
                                    16000 to "16,000t"
                                ).forEach { (preset, label) ->
                                    FilterChip(
                                        selected = budget == preset,
                                        onClick = { viewModel.updateLorebookTokenBudget(preset) },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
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
        }

        // 3. Clean 8-Category Filter Pills
        val nonDividerEntries = remember(entries) { entries.filterNot { it.isSectionDivider() } }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            val allSelected = uiState.selectedCategoryFilter == null
            Surface(
                color = if (allSelected) IrisPrimary.copy(alpha = 0.28f) else ObsidianCard,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (allSelected) IrisLight else ObsidianBorder),
                modifier = Modifier
                    .clickable { viewModel.setSelectedCategoryFilter(null) }
                    .testTag("category_filter_all")
            ) {
                Text(
                    text = "All (${nonDividerEntries.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (allSelected) TextPrimary else TextSecondary,
                    fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            LoreCategoryTag.entries.forEach { cat ->
                val count = nonDividerEntries.count { it.detectCategoryTag() == cat }
                if (count > 0 || uiState.selectedCategoryFilter == cat) {
                    val isSelected = uiState.selectedCategoryFilter == cat
                    val catColor = Color(cat.borderColorHex)
                    val filterLabel = when (cat) {
                        LoreCategoryTag.NPC -> "🟣 NPCs ($count)"
                        LoreCategoryTag.LOC -> "🟢 Locations ($count)"
                        LoreCategoryTag.SYS -> "🔵 Rules ($count)"
                        LoreCategoryTag.STATE -> "🩵 State ($count)"
                        LoreCategoryTag.FAC -> "🟠 Factions ($count)"
                        LoreCategoryTag.ITEM -> "⚔️ Items ($count)"
                        LoreCategoryTag.LORE -> "📜 Lore ($count)"
                        LoreCategoryTag.EVT -> "🎲 Events ($count)"
                    }
                    Surface(
                        color = if (isSelected) catColor.copy(alpha = 0.24f) else Color(cat.bgTintHex),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) catColor else catColor.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .clickable {
                                viewModel.setSelectedCategoryFilter(if (isSelected) null else cat)
                            }
                            .testTag("category_filter_${cat.name.lowercase()}")
                    ) {
                        Text(
                            text = filterLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) TextPrimary else catColor,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Bulk Edit Bar (only visible when Bulk mode is toggled)
        AnimatedVisibility(visible = isMultiSelectMode) {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, IrisPrimary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(6.dp)
                ) {
                    TextButton(onClick = { viewModel.selectAllFilteredEntries(filteredEntries.map { it.uid }) }) {
                        Text("Select All (${filteredEntries.size})")
                    }
                    TextButton(onClick = { viewModel.clearMultiSelection() }) {
                        Text("Clear")
                    }
                    TextButton(onClick = { viewModel.bulkApplyTemplate(EntryTemplateType.CHARACTER) }) {
                        Text("Set CHAR Preset")
                    }
                    TextButton(onClick = { viewModel.bulkApplyTemplate(EntryTemplateType.WORLD_RULE) }) {
                        Text("Set RULE Preset")
                    }
                    TextButton(
                        onClick = { viewModel.bulkDeleteSelectedEntries() },
                        colors = ButtonDefaults.textButtonColors(contentColor = RoseError)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Bulk Delete", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete (${uiState.multiSelectedEntryUids.size})")
                    }
                }
            }
        }

        // Empty State when World is Blank
        if (entries.isEmpty()) {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NoteAdd,
                        contentDescription = null,
                        tint = IrisLight,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "'${project.name}' is a Blank Canvas",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Start adding custom Lorebook V2 entries manually, or jump to the AI Forge tab to type a raw concept and let the AI flesh out your world's premise, rules, factions, and cast.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { viewModel.addNewEntry(EntryTemplateType.WORLD_RULE) },
                            colors = ButtonDefaults.buttonColors(containerColor = IrisPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add First Entry")
                        }
                        OutlinedButton(
                            onClick = { viewModel.setMainTab(MainWorkspaceTab.FORGE) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, LuminaCyan.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = LuminaCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Forge Idea", color = LuminaCyan)
                        }
                    }
                }
            }
        } else {
            // Directory List of Codex Entries: Color-Coded Entry Cards vs Classic Compact Rows
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                filteredEntries.forEach { entry ->
                    if (entry.isSectionDivider()) {
                        Surface(
                            color = IrisPrimary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, IrisPrimary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.FolderSpecial, contentDescription = null, tint = IrisLight, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = entry.comment,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = IrisLight,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "0t • Section Divider",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deleteEntry(entry.uid) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove folder divider", tint = TextMuted, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                        return@forEach
                    }

                    val isChecked = entry.uid in uiState.multiSelectedEntryUids
                    if (uiState.enableColorCards && uiState.studioEntryViewMode != "COMPACT") {
                        ColorCodedEntryCard(
                            entry = entry,
                            isMultiSelectMode = isMultiSelectMode,
                            isChecked = isChecked,
                            onClick = {
                                if (isMultiSelectMode) {
                                    viewModel.toggleMultiSelectEntry(entry.uid)
                                } else {
                                    viewModel.openEntryFullScreenEditor(entry.uid)
                                }
                            },
                            onToggleChecked = { viewModel.toggleMultiSelectEntry(entry.uid) },
                            onCycleActivationMode = { viewModel.cycleEntryActivationMode(entry.uid) },
                            onToggleEnabled = { viewModel.toggleEntryEnabled(entry.uid) }
                        )
                    } else {
                        ClassicCompactEntryRow(
                            entry = entry,
                            isMultiSelectMode = isMultiSelectMode,
                            isChecked = isChecked,
                            onClick = {
                                if (isMultiSelectMode) {
                                    viewModel.toggleMultiSelectEntry(entry.uid)
                                } else {
                                    viewModel.openEntryFullScreenEditor(entry.uid)
                                }
                            },
                            onToggleChecked = { viewModel.toggleMultiSelectEntry(entry.uid) },
                            onToggleEnabled = { viewModel.toggleEntryEnabled(entry.uid) }
                        )
                    }
                }
            }
        }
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

    if (uiState.isCreationWizardOpen) {
        CreationWizardDialog(
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { viewModel.setCreationWizardOpen(false) }
        )
    }
}

/**
 * Dedicated Full-Screen Entry Editor with 3 clean sub-tabs:
 * - Tab 0: Writing & Keys (Title, Primary Trigger Keys, Content Editor, AI Enhance/Continue/Fix Keys, Bracket Templates)
 * - Tab 1: Triggers & STV2 Config (Secondary Keys, Selective Logic, Position 0–4, Order, Depth, Sticky, Probability, Flags)
 * - Tab 2: Cross-Links (Incoming & Outgoing entity mentions across the universe with 1-tap linking)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullScreenEntryDetailEditor(
    entry: STEntry,
    pendingEnhancedEntry: STEntry?,
    crossRefMentions: List<CrossRefMention>,
    blindSpotSuggestions: List<String> = emptyList(),
    onBack: () -> Unit,
    onUpdateEntry: (STEntry) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onPromoteToCard: () -> Unit,
    onAiEnhance: (String) -> Unit,
    onAcceptPending: () -> Unit,
    onRejectPending: () -> Unit,
    onApplyCrossRef: (CrossRefMention) -> Unit,
    onSplitNpc: () -> Unit = {},
    onGenerateBlindSpotSynonyms: () -> Unit = {},
    onAddBlindSpotKey: (String) -> Unit = {},
    onAutoContextualize: () -> Unit = {}
) {
    val detectedType = entry.classifyType()
    var editorSubTab by remember { mutableIntStateOf(0) } // 0 = Writing & Keys, 1 = Triggers & STV2, 2 = Cross-Links
    var showTemplateInsertMenu by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Top Focused Navigation & Action Header
        Surface(
            color = ObsidianCard,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(36.dp).testTag("back_to_codex_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Codex",
                            tint = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    EntityTypeBadge(type = detectedType)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.comment.ifBlank { "Entry #${entry.uid}" },
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "#${entry.uid} • ${detectedType.label} • ~${entry.estimateTokens()} tokens",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    IconButton(onClick = onPromoteToCard, modifier = Modifier.size(34.dp).testTag("promote_to_card_button")) {
                        Icon(Icons.Default.PersonAdd, contentDescription = "Promote to Character Card", tint = LuminaCyan, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDuplicate, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate Entry", tint = TextSecondary, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Entry", tint = RoseError, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 3 Clean Sub-Tabs
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        0 to "Writing & Keys",
                        1 to "Triggers & STV2",
                        2 to "Cross-Links (${crossRefMentions.size})"
                    ).forEach { (idx, label) ->
                        val selected = editorSubTab == idx
                        Surface(
                            color = if (selected) IrisPrimary.copy(alpha = 0.22f) else ObsidianElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) IrisPrimary else ObsidianBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { editorSubTab = idx }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) TextPrimary else TextSecondary,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        // AI Enhancement Diff Preview Banner
        if (pendingEnhancedEntry != null && pendingEnhancedEntry.uid == entry.uid) {
            ArcaneSectionCard(
                title = "AI Proposed Entry Enhancement",
                subtitle = "Review the enriched bracketed lore before committing",
                accentColor = LuminaGold
            ) {
                Text(
                    text = pendingEnhancedEntry.content,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = EmeraldSuccess,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianElevated)
                        .padding(10.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAcceptPending,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        modifier = Modifier.weight(1f).testTag("accept_ai_enhancement_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Accept", tint = ObsidianAbyss)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Accept Enhancement", color = ObsidianAbyss, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onRejectPending,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Reject")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Discard")
                    }
                }
            }
        }

        when (editorSubTab) {
            0 -> {
                // TAB 0: WRITING & PRIMARY TRIGGER KEYS
                ArcaneSectionCard(
                    title = "Entry Identity & Trigger Keywords",
                    subtitle = "Display title and primary words that activate this entry in chat",
                    accentColor = detectedType.accentColor()
                ) {
                    OutlinedTextField(
                        value = entry.comment,
                        onValueChange = { onUpdateEntry(entry.copy(comment = it)) },
                        label = { Text("Entry Comment / Display Title") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = detectedType.accentColor(),
                            unfocusedBorderColor = ObsidianBorder,
                            focusedContainerColor = ObsidianElevated,
                            unfocusedContainerColor = ObsidianElevated
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("entry_title_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    KeywordTagEditor(
                        label = "Primary Activation Keys",
                        keys = entry.key,
                        onKeysChanged = { onUpdateEntry(entry.copy(key = it)) }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Feature 5: Semantic / Keyword "Blind-Spot" Tester
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onGenerateBlindSpotSynonyms,
                            border = BorderStroke(1.dp, LuminaCyan.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("generate_blind_spot_synonyms_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = LuminaCyan, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Auto-Generate Synonym & Inflection Keys", style = MaterialTheme.typography.labelSmall, color = LuminaCyan)
                        }
                        OutlinedButton(
                            onClick = onAutoContextualize,
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("entry_auto_contextualize_button")
                        ) {
                            Text("+ [Entity: Name]", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                        }
                    }

                    if (blindSpotSuggestions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Suggested Blind-Spot Synonyms & Plurals (Tap to Add):",
                            style = MaterialTheme.typography.labelSmall,
                            color = LuminaGold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            blindSpotSuggestions.forEach { suggKey ->
                                Surface(
                                    color = ObsidianElevated,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, LuminaGold.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .clickable { onAddBlindSpotKey(suggKey) }
                                        .testTag("blind_spot_suggestion_$suggKey")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, tint = LuminaGold, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = suggKey,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LuminaGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ArcaneSectionCard(
                    title = "Lore Content & AI Co-Writer",
                    subtitle = "~${entry.estimateTokens()} tokens • ${entry.content.length} chars",
                    accentColor = IrisPrimary
                ) {
                    // AI Content Toolbar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Button(
                            onClick = { onAiEnhance("EXPAND") },
                            colors = ButtonDefaults.buttonColors(containerColor = IrisPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("ai_expand_entry_button")
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = "AI Enhance", modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("AI Enhance")
                        }
                        OutlinedButton(
                            onClick = { onAiEnhance("CONTINUE") },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("AI Continue")
                        }
                        OutlinedButton(
                            onClick = { onAiEnhance("FIX_KEYS") },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("AI Fix Keys")
                        }
                        Box {
                            OutlinedButton(
                                onClick = { showTemplateInsertMenu = true },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Insert Template")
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

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = entry.content,
                        onValueChange = { onUpdateEntry(entry.copy(content = it)) },
                        label = {
                            Text("Lorebook Content (Bracketed `[ key(val); ]`, NENS v3.0, or Prose)")
                        },
                        minLines = 8,
                        maxLines = 16,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IrisPrimary,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedContainerColor = ObsidianElevated,
                            unfocusedContainerColor = ObsidianElevated
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("entry_content_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Lumiverse & SillyTavern Quick Macro & Delimiter Toolbar:",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Surface(
                            color = ObsidianGlass,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, LuminaCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.clickable {
                                val current = entry.content.trimStart()
                                val updated = if (current.startsWith("----")) current else "----\n$current"
                                onUpdateEntry(entry.copy(content = updated))
                            }
                        ) {
                            Text(
                                text = "---- Delimiter",
                                style = MaterialTheme.typography.labelSmall,
                                color = LuminaCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        if (detectedType == EntryTemplateType.CHARACTER) {
                            Surface(
                                color = IrisPrimary.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, IrisPrimary),
                                modifier = Modifier.clickable {
                                    onSplitNpc()
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, tint = IrisLight, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "3-Part NPC Split",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IrisLight
                                    )
                                }
                            }
                        }

                        listOf(
                            "{{@var}}" to "{{@state_var}}",
                            "{{if @var}}" to "\n{{if @var >= 1}}\nSensory cue when condition met\n{{/if}}",
                            "{{pick::A::B}}" to "{{pick::Branch A::Branch B::Branch C}}",
                            "{{roll::1d20}}" to "{{roll::1d20}}",
                            "<wi-exclude>" to "<wi-exclude>classified</wi-exclude>",
                            "{{char}} will instantly " to "{{char}} will instantly react by "
                        ).forEach { (label, snippet) ->
                            Surface(
                                color = ObsidianGlass,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.clickable {
                                    val updatedContent = if (entry.content.isBlank()) snippet else "${entry.content.trimEnd()} $snippet"
                                    onUpdateEntry(entry.copy(content = updatedContent))
                                }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                // TAB 1: TRIGGERS & SILLYTAVERN V2 / LUMIVERSE PARAMETERS
                ArcaneSectionCard(
                    title = "Secondary Keys & Selective Logic Gates",
                    subtitle = "Filter triggers defensively using SillyTavern & Lumiverse logic gates",
                    accentColor = ArcaneViolet
                ) {
                    KeywordTagEditor(
                        label = "Secondary / Cross-Reference Keys",
                        keys = entry.keysecondary,
                        onKeysChanged = { onUpdateEntry(entry.copy(keysecondary = it)) },
                        warnBroadKeys = false,
                        placeholder = "Add secondary cross-ref key..."
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = entry.selective,
                                onCheckedChange = { onUpdateEntry(entry.copy(selective = it)) }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (entry.selective) "Selective Gate Active" else "Selective Gate Off (Triggers on Primary Alone)",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (entry.selective) TextPrimary else TextSecondary
                            )
                        }
                    }

                    if (entry.selective) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Logic Gate Type:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            SelectiveLogicType.entries.forEach { gate ->
                                val selected = entry.selectiveLogic == gate.code
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateEntry(entry.copy(selectiveLogic = gate.code)) },
                                    label = { Text(gate.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ArcaneViolet.copy(alpha = 0.25f),
                                        selectedLabelColor = IrisLight
                                    )
                                )
                            }
                        }
                        val currentGate = SelectiveLogicType.fromCode(entry.selectiveLogic)
                        Text(
                            text = currentGate.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                ArcaneSectionCard(
                    title = "Injection Position & Priority Order",
                    subtitle = "Position ${entry.position} • Order ${entry.order} • Sticky ${entry.sticky} • Prob ${entry.probability}%",
                    accentColor = LuminaCyan
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Injection Position:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        TextButton(onClick = { onUpdateEntry(entry.applyTemplateDefaults(detectedType)) }) {
                            Text("Reset to ${detectedType.badgeCode} Defaults")
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        EntryTemplateType.fromPositionLabels().forEach { (posInt, label) ->
                            val selected = entry.position == posInt
                            Surface(
                                color = if (selected) IrisPrimary.copy(alpha = 0.22f) else ObsidianElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) IrisPrimary else ObsidianBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onUpdateEntry(entry.copy(position = posInt)) }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) TextPrimary else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = entry.order.toString(),
                            onValueChange = { v -> v.toIntOrNull()?.let { onUpdateEntry(entry.copy(order = it.coerceIn(0, 999))) } },
                            label = { Text("Priority Order (0-999)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = entry.depth.toString(),
                            onValueChange = { v -> v.toIntOrNull()?.let { onUpdateEntry(entry.copy(depth = it.coerceIn(0, 100))) } },
                            label = { Text("Scan Depth") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = entry.group,
                            onValueChange = { onUpdateEntry(entry.copy(group = it)) },
                            label = { Text("Inclusion Group") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (entry.group.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Prioritize Inclusion (Group Override)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Mutually exclusive state machine: only the highest-priority active entry in '${entry.group}' injects.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            Switch(
                                checked = entry.groupOverride,
                                onCheckedChange = { onUpdateEntry(entry.copy(groupOverride = it)) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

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
                            label = { Text("Delay (Turns)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Trigger Probability: ${entry.probability}%", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Slider(
                        value = entry.probability.toFloat(),
                        onValueChange = { onUpdateEntry(entry.copy(probability = it.toInt())) },
                        valueRange = 1f..100f,
                        colors = SliderDefaults.colors(thumbColor = IrisPrimary, activeTrackColor = IrisPrimary)
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = entry.constant,
                            onClick = { onUpdateEntry(entry.copy(constant = !entry.constant)) },
                            label = { Text("Constant (Always On)") }
                        )
                        FilterChip(
                            selected = entry.excludeGreeting,
                            onClick = { onUpdateEntry(entry.copy(excludeGreeting = !entry.excludeGreeting)) },
                            label = { Text("Exclude Greeting Turn") }
                        )
                        FilterChip(
                            selected = entry.preventRecursion,
                            onClick = { onUpdateEntry(entry.copy(preventRecursion = !entry.preventRecursion)) },
                            label = { Text("Prevent Recursion") }
                        )
                        FilterChip(
                            selected = entry.excludeRecursion,
                            onClick = { onUpdateEntry(entry.copy(excludeRecursion = !entry.excludeRecursion)) },
                            label = { Text("Exclude Recursion") }
                        )
                        FilterChip(
                            selected = entry.delayUntilRecursion,
                            onClick = { onUpdateEntry(entry.copy(delayUntilRecursion = !entry.delayUntilRecursion)) },
                            label = { Text("Delay Until Recursion") }
                        )
                        FilterChip(
                            selected = entry.caseSensitive,
                            onClick = { onUpdateEntry(entry.copy(caseSensitive = !entry.caseSensitive)) },
                            label = { Text("Case Sensitive") }
                        )
                        FilterChip(
                            selected = entry.vectorized,
                            onClick = { onUpdateEntry(entry.copy(vectorized = !entry.vectorized)) },
                            label = { Text("Vectorized") }
                        )
                        FilterChip(
                            selected = entry.ignoreBudget,
                            onClick = { onUpdateEntry(entry.copy(ignoreBudget = !entry.ignoreBudget)) },
                            label = { Text("Ignore Budget") }
                        )
                        FilterChip(
                            selected = entry.disable,
                            onClick = { onUpdateEntry(entry.copy(disable = !entry.disable)) },
                            label = { Text("Disabled") }
                        )
                    }
                }
            }

            2 -> {
                // TAB 2: CROSS-LINKS & ENTITY MENTIONS FOR THIS ENTRY
                ArcaneSectionCard(
                    title = "Detected Entity Cross-References (${crossRefMentions.size})",
                    subtitle = "Entities mentioned by or referencing '${entry.comment}'",
                    accentColor = EmeraldSuccess
                ) {
                    if (crossRefMentions.isEmpty()) {
                        Text(
                            text = "No cross-references detected yet. Mention other characters, factions, or locations inside this entry's prose to automatically surface cross-links.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            crossRefMentions.forEach { mention ->
                                Surface(
                                    color = ObsidianElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Link,
                                            contentDescription = null,
                                            tint = if (mention.isKeywordAlreadyLinked) EmeraldSuccess else LuminaCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${mention.sourceTitle} → ${mention.targetTitle}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "Matched phrase: \"${mention.matchedPhrase}\"",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextMuted
                                            )
                                        }
                                        if (!mention.isKeywordAlreadyLinked) {
                                            Button(
                                                onClick = { onApplyCrossRef(mention) },
                                                colors = ButtonDefaults.buttonColors(containerColor = IrisPrimary),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    if (mention.targetType == "UNCREATED_ENTITY") "Create Stub" else "Bind Key",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = "Linked ✓",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldSuccess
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

@Composable
private fun FindAndReplaceModal(
    onDismiss: () -> Unit,
    onApply: (String, String, Boolean) -> Unit
) {
    var findText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var ignoreCase by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = { Text("Bulk Find & Replace Across Lorebook") },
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
                    Text("Case-insensitive matching", style = MaterialTheme.typography.bodySmall)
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
    var selectedPreset by remember { mutableStateOf(EventGroupPreset.COMBAT_ROLL) }
    var groupName by remember { mutableStateOf(selectedPreset.groupName) }
    var triggerKey by remember { mutableStateOf(selectedPreset.triggerKey) }
    var stickyDuration by remember { mutableIntStateOf(selectedPreset.stickyDuration) }
    var outcomes by remember { mutableStateOf(selectedPreset.defaultOutcomes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = { Text("Active Lorebook Event Group Creator") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Creates weighted random outcome entries sharing a trigger keyword so SillyTavern rolls one dynamic outcome.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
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
                    Text("Outcomes (${outcomes.size})", style = MaterialTheme.typography.labelLarge)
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
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${item.label} (${item.weight}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LuminaGold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                text = item.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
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

/**
 * 3. COLOR-CODED ENTRY CARD COMPONENT & AUTO-PARSER
 * Works seamlessly whether `enableSmartNaming` is ON or OFF:
 * - Primary Detection: Parses `[SYS]`, `[STATE]`, `[NPC]`, `[LOC]`, `[FAC]`, `[ITEM]`, `[LORE]`, `[EVT]` or Emoji/Tree equivalents.
 * - Fallback Detection: Infers category color quietly from `constant`, `position`, `group`, or content keywords.
 * - At-a-Glance Card Anatomy:
 *   1. Top Header Row: Category Pill + Bold Title, Quick Activation Mode Toggle (`🔵 Constant`, `🟢 Keyword`, `🔗 Vector`), Live Token Badge (`<250` Green, `250-500` Yellow, `>500` Red), 1-Tap ON/OFF switch.
 *   2. Middle Body Row: Interactive Keyword Pills (Primary `key` solid; Secondary `keysecondary` outlined with Selective Logic badge `AND ANY`, `AND ALL`, `NOT NONE`, `NOT ALL`) + 1-line truncated preview stripping `----`.
 *   3. Bottom Footer Row (Conditional Micro-Badges): Only renders active non-default mechanics (`⚡ Priority`, `📍 Depth`, `⏱️ Sticky`, `❄️ Cooldown`, `⏳ Delay`, `🔗 Group`, `🛑 No Recursion`, `📤 Outlet`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorCodedEntryCard(
    entry: STEntry,
    isMultiSelectMode: Boolean,
    isChecked: Boolean,
    onClick: () -> Unit,
    onToggleChecked: () -> Unit,
    onCycleActivationMode: () -> Unit,
    onToggleEnabled: () -> Unit
) {
    val categoryTag = remember(entry) { entry.detectCategoryTag() }
    val borderColor = Color(categoryTag.borderColorHex)
    val bgTintColor = Color(categoryTag.bgTintHex)
    val tokens = entry.estimateTokens()
    val tokenBadgeColor = when {
        tokens < 250 -> EmeraldSuccess
        tokens <= 500 -> AmberWarning
        else -> RoseError
    }

    val activationModeLabel = when {
        entry.constant -> "🔵 Constant"
        entry.vectorized -> "🔗 Vector"
        else -> "🟢 Keyword"
    }
    val activationModeColor = when {
        entry.constant -> Color(0xFF3B82F6)
        entry.vectorized -> ArcaneViolet
        else -> EmeraldSuccess
    }

    Surface(
        color = if (entry.disable) ObsidianCard.copy(alpha = 0.65f) else bgTintColor,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (isChecked) 2.dp else 1.dp,
            color = if (isChecked) IrisLight else borderColor.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("entry_card_${entry.uid}")
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Left 4dp Category Accent Bar
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .background(if (entry.disable) ObsidianBorder else borderColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // ==========================================
                // 1. TOP HEADER ROW
                // ==========================================
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isMultiSelectMode) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { onToggleChecked() },
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    // Category Pill Badge
                    Surface(
                        color = borderColor.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "${categoryTag.emoji} ${categoryTag.code}",
                            style = MaterialTheme.typography.labelSmall,
                            color = borderColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Entry Title (comment)
                    Text(
                        text = entry.comment.ifBlank { "Untitled Entry #${entry.uid}" },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (entry.disable) TextMuted else TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    // Quick Activation Mode Toggle (Clickable to cycle Constant -> Keyword -> Vector)
                    Surface(
                        color = activationModeColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, activationModeColor.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clickable(onClick = onCycleActivationMode)
                            .testTag("cycle_activation_mode_${entry.uid}")
                    ) {
                        Text(
                            text = activationModeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = activationModeColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Live Token Count Badge (<250 Green, 250-500 Yellow, >500 Red)
                    Surface(
                        color = tokenBadgeColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, tokenBadgeColor.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "~${tokens}t",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = tokenBadgeColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // 1-Tap ON / OFF Switch
                    Surface(
                        color = if (!entry.disable) EmeraldSuccess.copy(alpha = 0.14f) else ObsidianElevated,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(
                            1.dp,
                            if (!entry.disable) EmeraldSuccess.copy(alpha = 0.45f) else ObsidianBorder
                        ),
                        modifier = Modifier
                            .clickable(onClick = onToggleEnabled)
                            .testTag("toggle_entry_enabled_${entry.uid}")
                    ) {
                        Text(
                            text = if (!entry.disable) "ON" else "OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (!entry.disable) EmeraldSuccess else TextMuted,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // ==========================================
                // 2. MIDDLE BODY ROW (Interactive Keyword Pills + Clean Preview)
                // ==========================================
                if (entry.key.isNotEmpty() || entry.keysecondary.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Primary Keys rendered as solid pills
                        entry.key.take(6).forEach { primaryKey ->
                            Surface(
                                color = borderColor.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(
                                    text = primaryKey,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        // Secondary Keys rendered as outlined pills prefixed with Selective Logic badge
                        if (entry.keysecondary.isNotEmpty()) {
                            val logicGateBadge = when (entry.selectiveLogic) {
                                0 -> "AND ANY"
                                1 -> "NOT ALL"
                                2 -> "NOT NONE"
                                3 -> "AND ALL"
                                else -> "AND ANY"
                            }
                            Surface(
                                color = ObsidianAbyss,
                                shape = RoundedCornerShape(5.dp),
                                border = BorderStroke(1.dp, LuminaCyan.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = logicGateBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LuminaCyan,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                            entry.keysecondary.take(4).forEach { secKey ->
                                Surface(
                                    color = Color.Transparent,
                                    shape = RoundedCornerShape(5.dp),
                                    border = BorderStroke(1.dp, ObsidianBorder)
                                ) {
                                    Text(
                                        text = secKey,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = TextSecondary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 1-Line Truncated Preview stripping "----"
                val cleanPreview = remember(entry.content) { entry.stripDelimiterPreview() }
                if (cleanPreview.isNotBlank()) {
                    Text(
                        text = cleanPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // ==========================================
                // 3. BOTTOM FOOTER ROW (Conditional Micro-Badges)
                // ==========================================
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MicroFooterBadge(text = "⚡ Priority: ${entry.order}", tint = LuminaGold)
                    if (entry.position == 4 || entry.depth > 0) {
                        MicroFooterBadge(text = "📍 Depth: @D${entry.depth}", tint = LuminaCyan)
                    } else {
                        MicroFooterBadge(text = "📍 Pos: ${entry.position}", tint = TextSecondary)
                    }
                    if (entry.sticky > 0) {
                        MicroFooterBadge(text = "⏱️ Sticky: ${entry.sticky}t", tint = IrisLight)
                    }
                    if (entry.cooldown > 0) {
                        MicroFooterBadge(text = "❄️ Cooldown: ${entry.cooldown}t", tint = LuminaCyan)
                    }
                    if (entry.delay > 0) {
                        MicroFooterBadge(text = "⏳ Delay: ${entry.delay}", tint = AmberWarning)
                    }
                    if (entry.group.isNotBlank() && !entry.group.equals("ungrouped", ignoreCase = true)) {
                        MicroFooterBadge(text = "🔗 Group: ${entry.group} (w:${entry.groupWeight})", tint = borderColor)
                    }
                    if (entry.preventRecursion) {
                        MicroFooterBadge(text = "🛑 No Recursion", tint = RoseError)
                    }
                    if (entry.outletName.isNotBlank()) {
                        MicroFooterBadge(text = "📤 Outlet: ${entry.outletName}", tint = EmeraldSuccess)
                    }
                    if (entry.useProbability && entry.probability < 100) {
                        MicroFooterBadge(text = "🎲 Prob: ${entry.probability}%", tint = Color(0xFFF43F5E))
                    }
                }
            }
        }
    }
}

@Composable
private fun MicroFooterBadge(text: String, tint: Color) {
    Surface(
        color = ObsidianAbyss.copy(alpha = 0.75f),
        shape = RoundedCornerShape(5.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

/**
 * Classic, neutral, compact rows/table layout without color accents (when `enableColorCards === false`).
 */
@Composable
private fun ClassicCompactEntryRow(
    entry: STEntry,
    isMultiSelectMode: Boolean,
    isChecked: Boolean,
    onClick: () -> Unit,
    onToggleChecked: () -> Unit,
    onToggleEnabled: () -> Unit
) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (isChecked) IrisPrimary else ObsidianBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("entry_card_${entry.uid}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            if (isMultiSelectMode) {
                Checkbox(
                    checked = isChecked,
                    onCheckedChange = { onToggleChecked() },
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = "#${entry.uid}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = TextMuted,
                modifier = Modifier.width(42.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.comment.ifBlank { "Untitled Entry #${entry.uid}" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (entry.disable) TextMuted else TextPrimary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (entry.key.isNotEmpty()) entry.key.joinToString(", ") else "No keys",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Ord ${entry.order} • ${entry.estimateTokens()}t",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = TextSecondary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = if (!entry.disable) ObsidianElevated else ObsidianAbyss,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier
                    .clickable(onClick = onToggleEnabled)
                    .testTag("toggle_entry_enabled_${entry.uid}")
            ) {
                Text(
                    text = if (!entry.disable) "ON" else "OFF",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (!entry.disable) TextPrimary else TextMuted,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}


