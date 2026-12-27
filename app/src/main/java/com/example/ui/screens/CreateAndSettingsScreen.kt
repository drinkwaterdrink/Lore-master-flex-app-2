package com.example.ui.screens

import com.example.BuildConfig
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EntryTemplateType
import com.example.model.NamingTaxonomyStyle
import com.example.ui.components.InstrumentBadgeTone
import com.example.ui.components.InstrumentSectionHeader
import com.example.ui.components.InstrumentSurfaceCard
import com.example.ui.components.ProgressiveDisclosureAccordion
import com.example.ui.components.StateSemanticsBadge
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.LoreMasterThemeTokens
import com.example.viewmodel.LoreMasterUiState
import com.example.viewmodel.LoreMasterViewModel
import com.example.viewmodel.MainWorkspaceTab
import com.example.viewmodel.StudioSubMode
import kotlin.math.roundToInt

/**
 * Station 04: WORKSPACE / CREATE — "Give an idea a body."
 * Strictly aligned with `createView()` in LoreMaster_Approved_Interactive_Prototype.html
 * and Screen 05 in LoreMaster_Approved_Design_Overview.png.
 */
@Composable
fun CreateCompositionScreen(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LoreMasterThemeTokens.colors
    val project = uiState.activeProject
    var showTableRead by rememberSaveable(project?.id) { mutableStateOf(false) }
    var showLorebookTableRead by rememberSaveable(project?.id) { mutableStateOf(false) }
    if (project != null && showTableRead) {
        TableReadDialog(project, viewModel) { showTableRead = false }
    }
    if (project != null && showLorebookTableRead) {
        LorebookTableReadDialog(project, viewModel) { showLorebookTableRead = false }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgCanvas)
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Editorial Page Header (`WORKSPACE / CREATE` — "Give an idea a body.")
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        text = "WORKSPACE / CREATE",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentCopper
                    )
                }
                Text(
                    text = "Give an idea a body.",
                    style = InstrumentTypeScale.DisplayProjectTitle.copy(fontSize = 32.sp, lineHeight = 35.sp),
                    color = palette.textPrimary
                )
                Text(
                    text = "Start with the result you want. Technical machinery appears when it becomes useful.",
                    style = InstrumentTypeScale.BodyUi,
                    color = palette.textSecondary
                )
            }
        }

        // 2. Eucalyptus `.create-intro` Hero Card ("THE COMPOSITION ROOM" / "Make something belong.")
        item {
            val introBg = if (palette.isDark) Color(0xFF2C4742) else Color(0xFFD4E0D5)
            val introFg = if (palette.isDark) Color(0xFFB6CEBC) else Color(0xFF2C4742)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 148.dp)
                    .clip(RoundedCornerShape(topStart = 11.dp, topEnd = 28.dp, bottomEnd = 12.dp, bottomStart = 12.dp))
                    .background(introBg)
                    .border(
                        1.dp,
                        introFg.copy(alpha = 0.25f),
                        RoundedCornerShape(topStart = 11.dp, topEnd = 28.dp, bottomEnd = 12.dp, bottomStart = 12.dp)
                    )
                    .testTag("create_composition_hero")
            ) {
                // Decorative orbital contour on the top-right (.create-intro:after)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = introFg.copy(alpha = 0.12f),
                        radius = 82.dp.toPx(),
                        center = Offset(size.width - 18.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawCircle(
                        color = introFg.copy(alpha = 0.07f),
                        radius = 118.dp.toPx(),
                        center = Offset(size.width - 10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "THE COMPOSITION ROOM",
                        style = InstrumentTypeScale.MonoBadge,
                        color = introFg.copy(alpha = 0.9f)
                    )
                    Text(
                        text = "Make something\nbelong.",
                        style = InstrumentTypeScale.DisplayProjectTitle.copy(
                            fontSize = 29.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = introFg
                    )
                    Text(
                        text = "One concept can become a lore entry, a full cast member or an entire connected universe.",
                        style = InstrumentTypeScale.CaptionLabel,
                        color = introFg.copy(alpha = 0.88f),
                        modifier = Modifier.fillMaxWidth(0.82f)
                    )
                }
            }
        }

        // 3. Four Numbered `.create-line` Action Rows (`01` .. `04`)
        item {
            CreateActionLineCard(
                indexNumber = "01",
                title = "New lore entry",
                subtitle = "Write manually with templates",
                icon = Icons.Default.Edit,
                testTag = "create_line_new_entry",
                onClick = {
                    viewModel.setStudioSubMode(StudioSubMode.LOREBOOK_ENTRIES)
                    viewModel.addNewEntry(EntryTemplateType.CONCEPT)
                    viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                    val uid = viewModel.uiState.value.selectedEntryUid
                    if (uid != null) {
                        viewModel.openEntryFullScreenEditor(uid)
                    }
                }
            )
        }

        item {
            CreateActionLineCard(
                indexNumber = "02",
                title = "New character card",
                subtitle = "Character details, greetings and traits",
                icon = Icons.Default.MenuBook,
                testTag = "create_line_new_card",
                onClick = {
                    viewModel.setStudioSubMode(StudioSubMode.CHARACTER_CARDS)
                    viewModel.addNewCharacterCard()
                    viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                    val cid = viewModel.uiState.value.selectedCardId
                    if (cid != null) {
                        viewModel.openCardFullScreenEditor(cid)
                    }
                }
            )
        }

        if (project != null) item {
            CreateActionLineCard(
                indexNumber = "03",
                title = "Character Table Read",
                subtitle = "Answer guided questions, then review and create a card",
                icon = Icons.Default.Edit,
                testTag = "create_line_table_read",
                onClick = { showTableRead = true }
            )
        }

        if (project != null) item {
            CreateActionLineCard(
                indexNumber = "04",
                title = "Lorebook Table Read",
                subtitle = "Answer guided worldbuilding questions, then send pillars & ideas to Forge",
                icon = Icons.Default.AutoAwesome,
                testTag = "create_line_lorebook_table_read",
                onClick = { showLorebookTableRead = true }
            )
        }

        item {
            CreateActionLineCard(
                indexNumber = "05",
                title = "Build with AI Forge",
                subtitle = "Seed → Blueprint → Batch → Compile",
                icon = Icons.Default.AutoAwesome,
                testTag = "create_line_ai_forge",
                onClick = {
                    viewModel.setMainTab(MainWorkspaceTab.FORGE)
                }
            )
        }

        item {
            CreateActionLineCard(
                indexNumber = "05",
                title = "Expand existing canon",
                subtitle = "Find world gaps and propose grounded additions",
                icon = Icons.Default.Layers,
                testTag = "create_line_canon_expander",
                onClick = {
                    viewModel.setMainTab(MainWorkspaceTab.EXPANDER)
                }
            )
        }
    }
}

@Composable
private fun CreateActionLineCard(
    indexNumber: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    Surface(
        color = palette.surface1,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, palette.borderStrong),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 83.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Text(
                text = indexNumber,
                style = InstrumentTypeScale.MonoIndex,
                color = palette.accentCopper
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(palette.borderStrong)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = InstrumentTypeScale.SectionTitle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = subtitle,
                    style = InstrumentTypeScale.CaptionLabel,
                    color = palette.textSecondary
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = palette.accentCopper,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Station 09: SYSTEM / PREFERENCES — "Make it yours."
 * Strictly aligned with `settingsView()` in LoreMaster_Approved_Interactive_Prototype.html
 * and Screens 11 & 12 in LoreMaster_Approved_Design_Overview.png.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsPreferencesScreen(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    onOpenConnectionProfiles: () -> Unit,
    onOpenExportImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LoreMasterThemeTokens.colors
    val activeProject = uiState.activeProject
    val settings = activeProject?.lorebook?.settings
    var showTechConfigDrawer by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgCanvas)
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 1. Editorial Header (`SYSTEM / PREFERENCES` — "Make it yours.")
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        text = "SYSTEM / PREFERENCES",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentCopper
                    )
                }
                Text(
                    text = "Make it yours.",
                    style = InstrumentTypeScale.DisplayProjectTitle.copy(fontSize = 32.sp, lineHeight = 35.sp),
                    color = palette.textPrimary
                )
                Text(
                    text = "Two carefully calibrated modes, and an interface that remembers your working density.",
                    style = InstrumentTypeScale.BodyUi,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        item {
            PrototypeSectionCut(label = "ABOUT")
            Text(
                text = "Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                style = InstrumentTypeScale.BodyUi,
                color = palette.textSecondary,
                modifier = Modifier.padding(vertical = 8.dp).testTag("settings_app_version")
            )
        }

        // 2. Section Cut: APPEARANCE
        item {
            PrototypeSectionCut(label = "APPEARANCE")
        }

        // Row 1: Light mode switch
        item {
            val isLightMode = !uiState.isDarkTheme
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.borderStrong)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 68.dp)
                        .clickable { viewModel.toggleThemeMode() }
                        .padding(vertical = 13.dp)
                        .testTag("settings_light_mode_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Light mode",
                            style = InstrumentTypeScale.BodyUi.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Warm porcelain surfaces, deep ink, copper accents",
                            style = InstrumentTypeScale.CaptionLabel,
                            color = palette.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    // Prototype `.switch` pill
                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(30.dp)
                            .clip(CircleShape)
                            .background(if (isLightMode) palette.accentSageSoft else palette.surface2)
                            .border(
                                1.dp,
                                if (isLightMode) palette.accentSage else palette.borderStrong,
                                CircleShape
                            )
                            .padding(horizontal = 4.dp),
                        contentAlignment = if (isLightMode) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (isLightMode) palette.accentSage else palette.textSecondary)
                        )
                    }
                }
            }
        }

        // Row 2: Codex density selector
        item {
            val densityModes = listOf("DETAILED", "DENSE", "COMPACT")
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.borderStrong)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 68.dp)
                        .clickable {
                            val nextIdx = (densityModes.indexOf(uiState.codexDensity.uppercase()) + 1) % densityModes.size
                            viewModel.setCodexDensity(densityModes[nextIdx])
                        }
                        .padding(vertical = 13.dp)
                        .testTag("settings_codex_density_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Codex density",
                            style = InstrumentTypeScale.BodyUi.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Detailed, dense or compact (tap to cycle)",
                            style = InstrumentTypeScale.CaptionLabel,
                            color = palette.textSecondary
                        )
                    }
                    Text(
                        text = uiState.codexDensity.uppercase(),
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentSage
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.borderStrong)
                )
            }
        }

        // 3. Section Cut: WORKSPACE TOOLS
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PrototypeSectionCut(label = "WORKSPACE TOOLS")
        }

        // Row 3: Provider connections
        item {
            SettingsActionRow(
                title = "Provider connections",
                subtitle = "Manage existing text-generation connection profiles (${uiState.activeConnectionProfile.name})",
                testTag = "settings_provider_connections_row",
                onClick = onOpenConnectionProfiles
            )
        }

        // Row 4: Import and export
        item {
            SettingsActionRow(
                title = "Import and export",
                subtitle = "Compatible lorebooks and character-card formats (ST V2, CCV3, .charx, PNG)",
                testTag = "settings_import_export_row",
                onClick = onOpenExportImport
            )
        }

        // Row 5: Technical configuration
        item {
            Column {
                SettingsActionRow(
                    title = "Technical configuration",
                    subtitle = "Trigger logic, recursion, field maps, connection control",
                    testTag = "settings_technical_config_row",
                    showBottomRule = true,
                    onClick = { showTechConfigDrawer = !showTechConfigDrawer }
                )

                if (showTechConfigDrawer && activeProject != null && settings != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    InstrumentSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "GLOBAL LOREBOOK & ENGINE SETTINGS",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.accentCopper
                                )
                                StateSemanticsBadge(
                                    label = if (uiState.useMockAiMode) "OFFLINE SYNTHESIS" else "LIVE AI",
                                    tone = if (uiState.useMockAiMode) InstrumentBadgeTone.BRASS else InstrumentBadgeTone.SAGE
                                )
                            }

                            // Offline vs Live AI toggle
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.surface2)
                                    .clickable { viewModel.toggleMockAiMode() }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Instant Offline Synthesis Mode",
                                        style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "When off, uses active Live AI connection profile",
                                        style = InstrumentTypeScale.CaptionLabel,
                                        color = palette.textSecondary
                                    )
                                }
                                Checkbox(
                                    checked = uiState.useMockAiMode,
                                    onCheckedChange = { viewModel.toggleMockAiMode() }
                                )
                            }

                            // Token Budget Slider
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Per-Turn Trigger Token Budget",
                                        style = InstrumentTypeScale.CaptionLabel,
                                        color = palette.textSecondary
                                    )
                                    Text(
                                        text = "${settings.tokenBudget} TOK",
                                        style = InstrumentTypeScale.MonoBadge,
                                        color = palette.accentCopper
                                    )
                                }
                                Slider(
                                    value = settings.tokenBudget.toFloat().coerceIn(500f, 16000f),
                                    onValueChange = {
                                        viewModel.updateLorebookSettings(settings.copy(tokenBudget = it.roundToInt()))
                                    },
                                    valueRange = 500f..16000f
                                )
                            }

                            // Global Scan Depth Slider
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Default Scan Depth (Messages)",
                                        style = InstrumentTypeScale.CaptionLabel,
                                        color = palette.textSecondary
                                    )
                                    Text(
                                        text = "${settings.scanDepth} MSGS",
                                        style = InstrumentTypeScale.MonoBadge,
                                        color = palette.accentSage
                                    )
                                }
                                Slider(
                                    value = settings.scanDepth.toFloat().coerceIn(1f, 100f),
                                    onValueChange = {
                                        viewModel.updateLorebookSettings(settings.copy(scanDepth = it.roundToInt()))
                                    },
                                    valueRange = 1f..100f
                                )
                            }

                            // Boolean flags
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = settings.recursiveScanning,
                                    onClick = {
                                        viewModel.updateLorebookSettings(
                                            settings.copy(recursiveScanning = !settings.recursiveScanning)
                                        )
                                    },
                                    label = { Text("Recursive Scanning", style = InstrumentTypeScale.MonoBadge) }
                                )
                                FilterChip(
                                    selected = settings.matchWholeWords,
                                    onClick = {
                                        viewModel.updateLorebookSettings(
                                            settings.copy(matchWholeWords = !settings.matchWholeWords)
                                        )
                                    },
                                    label = { Text("Match Whole Words", style = InstrumentTypeScale.MonoBadge) }
                                )
                                FilterChip(
                                    selected = settings.caseInsensitiveKeys,
                                    onClick = {
                                        viewModel.updateLorebookSettings(
                                            settings.copy(caseInsensitiveKeys = !settings.caseInsensitiveKeys)
                                        )
                                    },
                                    label = { Text("Case-Insensitive Keys", style = InstrumentTypeScale.MonoBadge) }
                                )
                            }

                            // Naming Taxonomy Style
                            Text(
                                text = "3-LAYER ENTRY NAMING TAXONOMY",
                                style = InstrumentTypeScale.MonoBadge,
                                color = palette.textMuted
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                NamingTaxonomyStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = activeProject.forgeConfig.namingStyle == style,
                                        onClick = {
                                            viewModel.updateForgeConfig(
                                                activeProject.forgeConfig.copy(namingStyle = style)
                                            )
                                        },
                                        label = { Text(style.label, style = InstrumentTypeScale.MonoBadge) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Notice & Footer (matching `settingsView()` in prototype)
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 10.dp, bottomEnd = 10.dp, bottomStart = 4.dp))
                    .background(palette.surface2)
                    .padding(start = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(palette.surface2)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = palette.borderSubtle,
                            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 10.dp, bottomEnd = 10.dp, bottomStart = 4.dp)
                        )
                        .padding(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(54.dp)
                            .background(palette.accentSage)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "The native implementation retains the current Room database, codecs, Undo/Redo system, existing Firebase/Gemini provider integrations and every technical field.",
                        style = InstrumentTypeScale.CaptionLabel,
                        color = palette.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "LOREMASTER FLEX / SYSTEM PREFERENCES",
                style = InstrumentTypeScale.MonoBadge,
                color = palette.textMuted
            )
        }
    }
}

@Composable
fun PrototypeSectionCut(
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LoreMasterThemeTokens.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = InstrumentTypeScale.MonoBadge.copy(letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold),
            color = palette.textSecondary
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(palette.borderStrong)
        )
    }
}

@Composable
fun PrototypeSectionCut(
    kicker: String,
    title: String,
    subtitle: String,
    indexNumber: String = "",
    modifier: Modifier = Modifier
) {
    val palette = LoreMasterThemeTokens.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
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
                    text = kicker.uppercase(),
                    style = InstrumentTypeScale.MonoBadge,
                    color = palette.accentCopper
                )
            }
            if (indexNumber.isNotBlank()) {
                Text(
                    text = indexNumber,
                    style = InstrumentTypeScale.MonoIndex.copy(fontSize = 11.sp),
                    color = palette.textMuted
                )
            }
        }
        Text(
            text = title,
            style = InstrumentTypeScale.DisplayProjectTitle.copy(fontSize = 28.sp, lineHeight = 31.sp),
            color = palette.textPrimary
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = InstrumentTypeScale.BodyUi,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    testTag: String,
    showBottomRule: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.borderStrong)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .clickable(onClick = onClick)
                .padding(vertical = 13.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = InstrumentTypeScale.BodyUi.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = subtitle,
                    style = InstrumentTypeScale.CaptionLabel,
                    color = palette.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surface1),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = title,
                    tint = palette.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (showBottomRule) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.borderStrong)
            )
        }
    }
}
