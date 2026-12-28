package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CardConceptType
import com.example.model.CharacterCardV2
import com.example.model.EntryTemplateType
import com.example.model.ForgeBlueprint
import com.example.model.ForgeConfig
import com.example.model.ForgeGenerationTarget
import com.example.model.ForgeModule
import com.example.model.NamingTaxonomyStyle
import com.example.model.PremiseExpansionMode
import com.example.model.PremiseWizardState
import com.example.model.ProceduralDensity
import com.example.model.ProceduralPersistence
import com.example.model.ProceduralSystemType
import com.example.model.ProceduralWeightMode
import com.example.model.SpeculativeIntensity
import com.example.model.SpeculativeMode
import com.example.model.StoryPillar
import com.example.model.TargetPlatform
import com.example.model.WorldDnaAnalysis
import com.example.model.WorldDnaEntity
import com.example.ui.components.EntityTypeBadge
import com.example.ui.components.InstrumentSurfaceCard
import com.example.ui.components.PorcelainManuscriptCard
import com.example.ui.components.ProgressiveDisclosureAccordion
import com.example.ui.components.StateSemanticsBadge
import com.example.ui.components.StateSemanticsKind
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.LoreMasterThemeTokens
import com.example.viewmodel.LoreMasterUiState
import com.example.viewmodel.LoreMasterViewModel

@Composable
fun ForgeWizardScreen(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    modifier: Modifier = Modifier
) {
    val c = LoreMasterThemeTokens.colors
    val project = uiState.activeProject ?: return
    val stageNames = listOf("Seed & DNA", "Blueprint", "Batch Forge", "Compile")
    val stageSubtitles = listOf(
        "01 / PREMISE",
        "02 / CONFIGURE",
        "03 / GENERATE",
        "04 / EXPORT"
    )
    val currentStage = uiState.forgeStage.coerceIn(0, 3)
    val scrollState = rememberScrollState()
    var isStagePromptModalOpen by remember { mutableStateOf(false) }

    if (isStagePromptModalOpen) {
        ArchitectPromptStudioModal(
            currentSettings = uiState.architectPromptSettings,
            onSave = { updated ->
                viewModel.updateArchitectPromptSettings(updated)
                isStagePromptModalOpen = false
            },
            onResetDefaults = {
                viewModel.resetArchitectPromptSettingsToDefault()
            },
            onDismiss = { isStagePromptModalOpen = false },
            initialSectionTab = 4
        )
    }

    // Always scroll smoothly to the top when advancing stages (e.g. clicking Apply AI Recommendations & Continue)
    LaunchedEffect(currentStage) {
        scrollState.animateScrollTo(0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ====================================================================
        // PROTOTYPE HEADER: CREATE / AI FORGE ("A guided build.")
        // ====================================================================
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.weight(1f)) {
                PrototypeSectionCut(
                    kicker = "CREATE / AI FORGE",
                    title = "A guided build.",
                    subtitle = "A four-stage flow. No need to face every form field at once."
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = c.surface1,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, c.accentCopper.copy(alpha = 0.6f)),
                modifier = Modifier
                    .clickable { isStagePromptModalOpen = true }
                    .testTag("open_stage_prompts_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = "Customize Stage System Prompts",
                        tint = c.accentCopper,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Stage Prompts",
                        style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                        color = c.accentCopper
                    )
                }
            }
        }

        // ====================================================================
        // PROTOTYPE STAGE HEADER + 4-SEGMENT .step-track
        // ====================================================================
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "STAGE 0${currentStage + 1} / 04",
                    style = InstrumentTypeScale.MonoBadge,
                    color = c.accentCopper
                )
                Text(
                    text = stageNames[currentStage].uppercase(),
                    style = InstrumentTypeScale.MonoBadge,
                    color = c.textMuted
                )
            }

            // 4-Bar Step Track (.step-track) with active 1.7x width & 11dp circular copper dot
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                stageNames.forEachIndexed { idx, _ ->
                    val active = currentStage == idx
                    val completed = currentStage > idx
                    Box(
                        modifier = Modifier
                            .weight(if (active) 1.7f else 1f)
                            .height(14.dp)
                            .clickable { viewModel.setForgeStage(idx) }
                            .testTag("forge_stage_tab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    when {
                                        active -> c.accentCopper
                                        completed -> c.accentSage
                                        else -> c.surface2
                                    }
                                )
                        )
                        if (active) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(c.accentCopper)
                            )
                        }
                    }
                }
            }
        }

        // ====================================================================
        // STAGE BODY (.forge-panel)
        // ====================================================================
        when (currentStage) {
            0 -> ForgeStageOneSeedAndDna(
                worldName = project.name,
                onUpdateWorldName = { newTitle ->
                    viewModel.renameActiveProject(
                        newName = newTitle,
                        newGenre = project.genre,
                        newTone = project.tone,
                        newDescription = project.description
                    )
                },
                rawIdeaInput = uiState.rawIdeaInput.ifBlank { project.wizardState.freeformScenario },
                onUpdateRawIdea = viewModel::updateRawIdeaInput,
                onFleshOutIdea = {
                    val effectiveText = uiState.rawIdeaInput.ifBlank { project.wizardState.freeformScenario }
                    viewModel.fleshOutCurrentWorldIdea(effectiveText)
                },
                wizard = project.wizardState,
                dna = project.dnaAnalysis,
                seedMarkdown = uiState.generatedSeedMarkdown,
                premiseHistory = uiState.premiseHistory,
                onUpdateWizard = viewModel::updatePremiseWizard,
                onSynthesizeSeed = viewModel::generateScenarioSeedFromWizard,
                onAnalyzeDna = viewModel::runWorldDnaAnalysis,
                onToggleRecommendation = viewModel::toggleDnaRecommendation,
                onApplyRecommendations = viewModel::applyDnaRecommendations,
                onAddExtractedEntity = viewModel::addExtractedDnaEntity,
                onUpdateExtractedEntity = viewModel::updateExtractedDnaEntity,
                onToggleExtractedEntity = viewModel::toggleExtractedDnaEntity,
                onDeleteExtractedEntity = viewModel::deleteExtractedDnaEntity,
                onClearCoreEntities = viewModel::clearDisabledOrAllCoreEntities,
                onBackStage = { if (currentStage > 0) viewModel.setForgeStage(currentStage - 1) },
                onNextStage = { viewModel.setForgeStage(1) }
            )
            1 -> ForgeStageTwoConfigAndBlueprint(
                config = project.forgeConfig,
                blueprint = project.activeBlueprint,
                onUpdateConfig = viewModel::updateForgeConfig,
                onAddCustomModule = { name, desc -> viewModel.addCustomWorldModule(name, desc) },
                onToggleCustomModule = viewModel::toggleCustomWorldModule,
                onDeleteCustomModule = viewModel::deleteCustomWorldModule,
                onGenerateBlueprint = viewModel::generateForgeBlueprint,
                onBackToStageOne = { viewModel.setForgeStage(0) },
                onProceedToBatchForge = { viewModel.setForgeStage(2) }
            )
            2 -> ForgeStageThreeBatchForge(
                blueprint = project.activeBlueprint,
                progressFraction = uiState.forgeProgressFraction,
                forgeBatchCountOverride = project.forgeConfig.forgeBatchCountOverride,
                onForgeBatchCountChange = viewModel::setForgeBatchCountOverride,
                isBusy = uiState.isBusy,
                onForgeAllBatches = { viewModel.runBatchForgeAll(onlyPendingOrFailed = false) },
                onRetryFailedBatches = { viewModel.runBatchForgeAll(onlyPendingOrFailed = true) },
                onForgeSingleEntry = viewModel::forgeSingleBlueprintEntry,
                onUpdateDraftContent = viewModel::updateBlueprintDraftContent,
                onUpdatePrimaryCard = viewModel::updateBlueprintPrimaryCard,
                onGenerateBlueprintFirst = viewModel::generateForgeBlueprint,
                onProceedToReview = { viewModel.setForgeStage(3) }
            )
            else -> ForgeStageFourReviewAndCompile(
                blueprint = project.activeBlueprint,
                autoGenerateCards = project.forgeConfig.autoGenerateCharacterCards,
                onCompileIntoUniverse = viewModel::compileForgedBlueprintIntoUniverse,
                onBackToBatchForge = { viewModel.setForgeStage(2) }
            )
        }

        // Only show the outer Back/Continue bar on Stage 3 (Batch Forge -> Stage 4)
        // Stages 1, 2, and 4 have their own dedicated single bottom action bar so there are never duplicate Continue buttons!
        if (currentStage == 2) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Surface(
                    color = c.surface1,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, c.borderStrong),
                    modifier = Modifier
                        .height(42.dp)
                        .clickable { viewModel.setForgeStage(1) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Text("←", style = InstrumentTypeScale.CaptionLabel, color = c.textPrimary)
                        Text(
                            text = "Back to Stage 2",
                            style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                            color = c.textPrimary
                        )
                    }
                }

                Surface(
                    color = c.accentCopper,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, c.accentCopper),
                    modifier = Modifier
                        .height(42.dp)
                        .clickable { viewModel.setForgeStage(3) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "Continue to Stage 4 (Compile)",
                            style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF201B1D)
                        )
                        Text("→", style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold), color = Color(0xFF201B1D))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ForgeStageOneSeedAndDna(
    worldName: String,
    onUpdateWorldName: (String) -> Unit,
    rawIdeaInput: String,
    onUpdateRawIdea: (String) -> Unit,
    onFleshOutIdea: () -> Unit,
    wizard: PremiseWizardState,
    dna: WorldDnaAnalysis?,
    seedMarkdown: String,
    premiseHistory: List<com.example.model.PremiseSnapshot>,
    onUpdateWizard: (PremiseWizardState) -> Unit,
    onSynthesizeSeed: () -> Unit,
    onAnalyzeDna: () -> Unit,
    onToggleRecommendation: (String) -> Unit,
    onApplyRecommendations: () -> Unit,
    onAddExtractedEntity: (String, EntryTemplateType, String, String) -> Unit,
    onUpdateExtractedEntity: (Int, WorldDnaEntity) -> Unit,
    onToggleExtractedEntity: (Int) -> Unit,
    onDeleteExtractedEntity: (Int) -> Unit,
    onClearCoreEntities: (Boolean) -> Unit,
    onBackStage: () -> Unit,
    onNextStage: () -> Unit
) {
    val c = LoreMasterThemeTokens.colors
    var editingPillarId by remember { mutableStateOf<String?>(null) }
    var showAllExtractedEntities by remember { mutableStateOf(false) }
    var editingEntityIndex by remember { mutableStateOf<Int?>(null) }
    var showAddEntityForm by remember { mutableStateOf(false) }
    var newEntName by remember { mutableStateOf("") }
    var newEntType by remember { mutableStateOf(EntryTemplateType.CHARACTER) }
    var newEntImportance by remember { mutableStateOf("CORE") }
    var newEntSummary by remember { mutableStateOf("") }
    var isScenarioSeedExpanded by remember { mutableStateOf(false) }
    var pillarPendingDelete by remember { mutableStateOf<Pair<Int, StoryPillar>?>(null) }
    var lastRemovedPillar by remember { mutableStateOf<Pair<Int, StoryPillar>?>(null) }
    var confirmClearAllLocked by remember { mutableStateOf(false) }

    val unifiedCoreEntities = remember(dna?.extractedEntities, wizard.lockedCanonEntities) {
        if (dna != null) {
            dna.extractedEntities
        } else {
            wizard.lockedCanonEntities.map { name ->
                WorldDnaEntity(
                    name = name,
                    type = EntryTemplateType.CONCEPT,
                    importance = "CORE",
                    summary = "Core story entity from your scenario seed.",
                    enabled = true
                )
            }
        }
    }
    val activeCoreEntityCount = unifiedCoreEntities.count { it.enabled }

    // Confirmation dialog before deleting a Story Pillar
    pillarPendingDelete?.let { (pillarIdx, targetPillar) ->
        AlertDialog(
            onDismissRequest = { pillarPendingDelete = null },
            containerColor = c.surface1,
            title = {
                Text(
                    text = "Remove Story Pillar?",
                    style = InstrumentTypeScale.SubsectionTitle,
                    color = c.textPrimary
                )
            },
            text = {
                Text(
                    text = "Remove \"${targetPillar.title}\" (${targetPillar.categoryHint}) from your Story Pillars? You can restore it anytime using Undo.",
                    style = InstrumentTypeScale.BodyCopy,
                    color = c.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        lastRemovedPillar = pillarIdx to targetPillar
                        if (editingPillarId == targetPillar.id) editingPillarId = null
                        onUpdateWizard(
                            wizard.copy(
                                storyPillars = wizard.storyPillars.filterNot { it.id == targetPillar.id }
                            )
                        )
                        pillarPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accentCopper,
                        contentColor = Color(0xFF17120E)
                    ),
                    modifier = Modifier.testTag("confirm_remove_pillar_button")
                ) {
                    Text("Remove Pillar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pillarPendingDelete = null },
                    modifier = Modifier.testTag("cancel_remove_pillar_button")
                ) {
                    Text("Cancel", color = c.textSecondary)
                }
            }
        )
    }

    // Confirmation dialog before clearing all Core Entities
    if (confirmClearAllLocked) {
        AlertDialog(
            onDismissRequest = { confirmClearAllLocked = false },
            containerColor = c.surface1,
            title = {
                Text(
                    text = "Clear Core Entities List?",
                    style = InstrumentTypeScale.SubsectionTitle,
                    color = c.textPrimary
                )
            },
            text = {
                Text(
                    text = "Remove all ${unifiedCoreEntities.size} entities from the Core Entities list? Deleted items will never be re-locked automatically. You can restore them anytime using Undo.",
                    style = InstrumentTypeScale.BodyCopy,
                    color = c.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearCoreEntities(false)
                        confirmClearAllLocked = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accentCopper,
                        contentColor = Color(0xFF17120E)
                    )
                ) {
                    Text("Clear All", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAllLocked = false }) {
                    Text("Cancel", color = c.textSecondary)
                }
            }
        )
    }

    // Primary Stage 01 Panel (.forge-panel — Streamlined Unified Workflow)
    Surface(
        color = c.surface1,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, c.borderStrong),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "01 / PREMISE",
                    style = InstrumentTypeScale.MonoBadge,
                    color = c.accentCopper
                )
                Text(
                    text = "Seed & Story Pillars",
                    style = InstrumentTypeScale.SectionHeader.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.55).sp
                    ),
                    color = c.textPrimary
                )
                Text(
                    text = "Step 1: Enter your world premise or idea spark below. Step 2: Tap Analyze to extract your Core Entities & Story Pillars into one unified, editable list.",
                    style = InstrumentTypeScale.BodyCopy.copy(fontSize = 13.sp, lineHeight = 19.sp),
                    color = c.textSecondary
                )
            }

            // 2-Mode Toggle: Flesh Out My Idea (Lock Specifics) vs. Quick Idea Spark
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "HOW SHOULD AI HANDLE YOUR IDEA?",
                    style = InstrumentTypeScale.MonoBadge,
                    color = c.textSecondary
                )
                Surface(
                    color = c.bgPrimary,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, c.borderStrong),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PremiseExpansionMode.entries.forEach { mode ->
                            val selected = wizard.expansionMode == mode
                            Surface(
                                color = if (selected) Color(0xFFF2ECE0) else Color.Transparent,
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onUpdateWizard(wizard.copy(expansionMode = mode)) }
                                    .testTag("premise_expansion_mode_${mode.name}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                                ) {
                                    Icon(
                                        imageVector = if (mode == PremiseExpansionMode.FLESH_OUT_CANON) Icons.Default.Lock else Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (selected) Color(0xFF222931) else c.textSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = mode.label,
                                        style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) Color(0xFF222931) else c.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = wizard.expansionMode.subtitle,
                    style = InstrumentTypeScale.CaptionMeta,
                    color = if (wizard.expansionMode == PremiseExpansionMode.FLESH_OUT_CANON) c.eucalyptusReady else c.accentCopper
                )
            }

            // .field 0: UNIVERSE / ACADEMY / STORY TITLE
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = "UNIVERSE / ACADEMY / STORY TITLE",
                    style = InstrumentTypeScale.MonoBadge,
                    color = c.textSecondary
                )
                OutlinedTextField(
                    value = worldName,
                    onValueChange = onUpdateWorldName,
                    placeholder = {
                        Text(
                            text = "e.g., Solomons Academy, The Ashen Concordat",
                            style = InstrumentTypeScale.BodyStandard,
                            color = c.textMuted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forge_world_title_input")
                )
            }

            // .field 1: WORLD SEED / RAW IDEA
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = if (wizard.expansionMode == PremiseExpansionMode.FLESH_OUT_CANON) {
                        "YOUR PREMISE & SPECIFICS (NAMES, HOUSES & LORE)"
                    } else {
                        "WORLD SEED / QUICK IDEA SPARK"
                    },
                    style = InstrumentTypeScale.MonoBadge,
                    color = c.textSecondary
                )
                OutlinedTextField(
                    value = rawIdeaInput,
                    onValueChange = onUpdateRawIdea,
                    placeholder = {
                        Text(
                            text = if (wizard.expansionMode == PremiseExpansionMode.FLESH_OUT_CANON) {
                                "Describe your world and any specific names (e.g., 'Astralith Academy has four houses: House Ignis, House Vesper, House Solis, and House Thalassa...')."
                            } else {
                                "A coastal city-state built around an underground tram network where every tunnel crosses an older ritual boundary..."
                            },
                            style = InstrumentTypeScale.BodyStandard,
                            color = c.textMuted
                        )
                    },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forge_raw_idea_input")
                )
            }

            // .field 2: TONE / GENRE + REALISM GATE
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = "TONE / GENRE",
                    style = InstrumentTypeScale.MonoBadge,
                    color = c.textSecondary
                )
                OutlinedTextField(
                    value = wizard.genre,
                    onValueChange = { onUpdateWizard(wizard.copy(genre = it)) },
                    placeholder = {
                        Text(
                            text = "Magic Academy / Slice of Life / Dark Fantasy",
                            style = InstrumentTypeScale.BodyStandard,
                            color = c.textMuted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Speculative Realism Gate (Inline pill bar so users don't have to hunt for it)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "WORLD REALISM GATE",
                    style = InstrumentTypeScale.MonoBadge,
                    color = c.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SpeculativeMode.entries.forEach { mode ->
                        val isSelected = wizard.speculativeMode == mode
                        Surface(
                            color = if (isSelected) c.copperPrimary.copy(alpha = 0.18f) else c.bgSecondary,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isSelected) c.copperPrimary else c.borderStroke),
                            modifier = Modifier
                                .clickable { onUpdateWizard(wizard.copy(speculativeMode = mode)) }
                                .testTag("speculative_mode_${mode.name}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = c.copperPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = mode.label,
                                    style = InstrumentTypeScale.CaptionLabel,
                                    color = if (isSelected) c.textPrimary else c.textSecondary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            // ONE Unified Primary Action Button
            Button(
                onClick = onFleshOutIdea,
                enabled = rawIdeaInput.isNotBlank() || wizard.freeformScenario.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.copperPrimary,
                    contentColor = Color(0xFF17120E)
                ),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("flesh_out_idea_button")
            ) {
                Icon(
                    imageVector = if (wizard.expansionMode == PremiseExpansionMode.FLESH_OUT_CANON) Icons.Default.Lock else Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (wizard.expansionMode == PremiseExpansionMode.FLESH_OUT_CANON) {
                        "Analyze & Flesh Out My Idea (Extract Core Entities)"
                    } else {
                        "Spark & Expand into Story Pillars + Core Entities"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Uses your Stage 1 Seed Reader prompt to extract genuine in-world Core Entities (ignoring author names & meta notes), build Story Pillars, and prepare Stage 2 recommendations.",
                style = InstrumentTypeScale.CaptionMeta,
                color = c.textMuted
            )
        }
    }

    // STEP 2: Story-Tailored Dynamic Pillars Card
    if (wizard.storyPillars.isNotEmpty()) {
        InstrumentSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            accentStripeColor = c.eucalyptusReady
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STEP 2 / STORY-TAILORED PILLARS",
                        style = InstrumentTypeScale.KickerLabel,
                        color = c.eucalyptusReady
                    )
                    Text(
                        text = wizard.storyArchetype.ifBlank { "Custom Story Structure" },
                        style = InstrumentTypeScale.SubsectionTitle,
                        color = c.textPrimary
                    )
                }
                Surface(
                    color = c.eucalyptusReady.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, c.eucalyptusReady.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "${wizard.storyPillars.size} PILLARS",
                        style = InstrumentTypeScale.MonoBadge,
                        color = c.eucalyptusReady,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = c.borderStroke)
            Spacer(modifier = Modifier.height(10.dp))

            // Compact, Expand-on-Tap Story-Tailored Pillars List
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "STORY-TAILORED PILLAR CATEGORIES (${wizard.storyPillars.size}):",
                    style = InstrumentTypeScale.MonoBadge,
                    color = c.eucalyptusReady,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Restore Missing Pillars",
                    style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                    color = c.eucalyptusReady,
                    modifier = Modifier
                        .clickable {
                            val (_, defaultPillars) = com.example.ai.GeminiLoreService.inferStoryArchetypeAndPillars(
                                worldName = worldName,
                                rawText = rawIdeaInput.ifBlank { wizard.freeformScenario.ifBlank { wizard.conflict } },
                                genreHint = wizard.genre,
                                lockedEntities = wizard.lockedCanonEntities
                            )
                            val existingCategories = wizard.storyPillars.map { it.categoryHint.uppercase() }.toSet()
                            val existingTitles = wizard.storyPillars.map { it.title.lowercase() }.toSet()
                            val missingToRestore = defaultPillars.filter { candidate ->
                                candidate.categoryHint.uppercase() !in existingCategories &&
                                    candidate.title.lowercase() !in existingTitles
                            }
                            if (missingToRestore.isNotEmpty()) {
                                onUpdateWizard(
                                    wizard.copy(storyPillars = wizard.storyPillars + missingToRestore)
                                )
                            } else if (lastRemovedPillar != null) {
                                val (restoreIdx, restorePillar) = lastRemovedPillar!!
                                val mut = wizard.storyPillars.toMutableList()
                                mut.add(restoreIdx.coerceIn(0, mut.size), restorePillar)
                                onUpdateWizard(wizard.copy(storyPillars = mut))
                                lastRemovedPillar = null
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("restore_missing_pillars_button")
                )
            }
            Text(
                text = "Tailored to your story archetype (tap any pillar to edit its title or canon notes).",
                style = InstrumentTypeScale.CaptionMeta,
                color = c.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Inline Undo Restore Banner if a pillar was just removed
            lastRemovedPillar?.let { (removedIdx, removedPillar) ->
                if (wizard.storyPillars.none { it.id == removedPillar.id }) {
                    Surface(
                        color = c.eucalyptusReady.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, c.eucalyptusReady.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Removed \"${removedPillar.title}\"",
                                style = InstrumentTypeScale.CaptionLabel,
                                color = c.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Undo Restore",
                                style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                color = c.eucalyptusReady,
                                modifier = Modifier
                                    .clickable {
                                        val mut = wizard.storyPillars.toMutableList()
                                        mut.add(removedIdx.coerceIn(0, mut.size), removedPillar)
                                        onUpdateWizard(wizard.copy(storyPillars = mut))
                                        lastRemovedPillar = null
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("undo_restore_pillar_button")
                            )
                        }
                    }
                }
            }

            wizard.storyPillars.forEachIndexed { idx, pillar ->
                val isEditing = editingPillarId == pillar.id
                Surface(
                    color = c.bgSecondary,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (isEditing) c.eucalyptusReady else c.borderStroke),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .clickable { editingPillarId = if (isEditing) null else pillar.id }
                ) {
                    Column(
                        modifier = Modifier.padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = c.copperPrimary.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(5.dp),
                                    border = BorderStroke(1.dp, c.copperPrimary.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = pillar.categoryHint,
                                        style = InstrumentTypeScale.MonoBadge,
                                        color = c.copperPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = pillar.title,
                                    style = InstrumentTypeScale.SubsectionTitle,
                                    color = c.textPrimary,
                                    maxLines = 1
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isEditing) "Done" else "Edit",
                                    style = InstrumentTypeScale.CaptionMeta,
                                    color = c.eucalyptusReady,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                IconButton(
                                    onClick = {
                                        pillarPendingDelete = idx to pillar
                                    },
                                    modifier = Modifier
                                        .size(26.dp)
                                        .testTag("remove_pillar_button_${pillar.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove pillar",
                                        tint = c.textMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        if (!isEditing) {
                            Text(
                                text = pillar.content,
                                style = InstrumentTypeScale.CaptionMeta,
                                color = c.textSecondary,
                                maxLines = 2
                            )
                        } else {
                            OutlinedTextField(
                                value = pillar.title,
                                onValueChange = { newTitle ->
                                    val updatedList = wizard.storyPillars.toMutableList()
                                    updatedList[idx] = pillar.copy(title = newTitle)
                                    onUpdateWizard(wizard.copy(storyPillars = updatedList))
                                },
                                label = { Text("Pillar Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = pillar.content,
                                onValueChange = { newContent ->
                                    val updatedList = wizard.storyPillars.toMutableList()
                                    updatedList[idx] = pillar.copy(content = newContent)
                                    onUpdateWizard(wizard.copy(storyPillars = updatedList))
                                },
                                label = { Text("Pillar Details & Canon Notes") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    val nextNum = wizard.storyPillars.size + 1
                    val newPillar = StoryPillar(
                        title = "Custom Story Pillar #$nextNum",
                        categoryHint = "CUSTOM",
                        content = "Describe the specific characters, locations, or rules for this pillar...",
                        targetModule = ForgeModule.LOCATIONS
                    )
                    onUpdateWizard(wizard.copy(storyPillars = wizard.storyPillars + newPillar))
                    editingPillarId = newPillar.id
                },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Custom Story Pillar")
            }
        }
    }

    // STEP 3: Unified Core Entities & Stage 2 Recommendations Card
    if (dna != null || unifiedCoreEntities.isNotEmpty() || wizard.storyPillars.isNotEmpty()) {
        InstrumentSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            accentStripeColor = c.brassConstant
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STEP 3 / UNIFIED CORE ENTITIES & RECOMMENDATIONS",
                        style = InstrumentTypeScale.KickerLabel,
                        color = c.brassConstant
                    )
                    Text(
                        text = dna?.logline?.takeIf { it.isNotBlank() } ?: "Curate the exact Core Entities to build in Stage 2.",
                        style = InstrumentTypeScale.BodyCopy,
                        color = c.textPrimary
                    )
                }
                IconButton(
                    onClick = onAnalyzeDna,
                    modifier = Modifier.testTag("extract_world_dna_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Re-scan World DNA",
                        tint = c.brassConstant
                    )
                }
            }

            // Unified Core Entities List (Single Source of Truth — Check/Uncheck, Add, Edit, Delete)
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = c.borderStroke)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Core Entities ($activeCoreEntityCount/${unifiedCoreEntities.size} included):",
                        style = InstrumentTypeScale.SubsectionTitle,
                        color = c.textPrimary
                    )
                    Text(
                        text = "Only checked (✓) entities below become dedicated Blueprint entries in Stage 2. Unchecked or deleted items are never re-locked.",
                        style = InstrumentTypeScale.CaptionMeta,
                        color = c.textSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (unifiedCoreEntities.any { !it.enabled }) {
                        TextButton(
                            onClick = { onClearCoreEntities(true) },
                            modifier = Modifier.testTag("clear_unchecked_entities_button")
                        ) {
                            Text(
                                text = "Remove Unchecked",
                                style = InstrumentTypeScale.CaptionLabel,
                                color = c.amberWarn
                            )
                        }
                    }
                    if (unifiedCoreEntities.isNotEmpty()) {
                        TextButton(
                            onClick = { confirmClearAllLocked = true },
                            modifier = Modifier.testTag("clear_all_locked_canon_button")
                        ) {
                            Text(
                                text = "Clear All",
                                style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                color = c.accentCopper
                            )
                        }
                    }
                    if (unifiedCoreEntities.size > 8) {
                        TextButton(onClick = { showAllExtractedEntities = !showAllExtractedEntities }) {
                            Text(
                                text = if (showAllExtractedEntities) "Collapse ▴" else "Show All ${unifiedCoreEntities.size} ▾",
                                style = InstrumentTypeScale.CaptionLabel,
                                color = c.accentCopper
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            val visibleIndexedEntities = if (showAllExtractedEntities) {
                unifiedCoreEntities.mapIndexed { i, e -> i to e }
            } else {
                unifiedCoreEntities.take(8).mapIndexed { i, e -> i to e }
            }

            visibleIndexedEntities.forEach { (realIdx, ent) ->
                val isEditingEnt = editingEntityIndex == realIdx
                var editName by remember(realIdx, ent.name) { mutableStateOf(ent.name) }
                var editType by remember(realIdx, ent.type) { mutableStateOf(ent.type) }
                var editImp by remember(realIdx, ent.importance) { mutableStateOf(ent.importance) }
                var editSum by remember(realIdx, ent.summary) { mutableStateOf(ent.summary) }

                Surface(
                    color = if (ent.enabled) c.bgSecondary else c.bgSecondary.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            isEditingEnt -> c.eucalyptusReady
                            ent.enabled -> c.borderStroke
                            else -> c.borderStroke.copy(alpha = 0.4f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .clickable { editingEntityIndex = if (isEditingEnt) null else realIdx }
                        .testTag("extracted_entity_card_$realIdx")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = ent.enabled,
                                onCheckedChange = { onToggleExtractedEntity(realIdx) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("toggle_extracted_entity_$realIdx")
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            EntityTypeBadge(type = ent.type)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${ent.name} (${ent.importance})",
                                    style = InstrumentTypeScale.SubsectionTitle,
                                    color = if (ent.enabled) c.textPrimary else c.textMuted
                                )
                                if (!isEditingEnt && ent.summary.isNotBlank()) {
                                    Text(
                                        text = ent.summary,
                                        style = InstrumentTypeScale.CaptionMeta,
                                        color = c.textMuted,
                                        maxLines = 2
                                    )
                                }
                            }
                            Text(
                                text = if (isEditingEnt) "Close" else "Edit",
                                style = InstrumentTypeScale.CaptionMeta,
                                color = c.eucalyptusReady,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            IconButton(
                                onClick = {
                                    if (editingEntityIndex == realIdx) editingEntityIndex = null
                                    onDeleteExtractedEntity(realIdx)
                                },
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("delete_extracted_entity_$realIdx")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove core entity ${ent.name}",
                                    tint = c.textMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        if (isEditingEnt) {
                            OutlinedTextField(
                                value = editName,
                                onValueChange = { editName = it },
                                label = { Text("Entity Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Category / Module Tag:", style = InstrumentTypeScale.CaptionMeta, color = c.textSecondary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(
                                    EntryTemplateType.CHARACTER,
                                    EntryTemplateType.LOCATION,
                                    EntryTemplateType.FACTION,
                                    EntryTemplateType.WORLD_RULE,
                                    EntryTemplateType.ITEM,
                                    EntryTemplateType.CONCEPT
                                ).forEach { t ->
                                    FilterChip(
                                        selected = editType == t,
                                        onClick = { editType = t },
                                        label = { Text(t.label, style = InstrumentTypeScale.CaptionLabel) }
                                    )
                                }
                            }
                            Text("Importance:", style = InstrumentTypeScale.CaptionMeta, color = c.textSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("CORE", "MAJOR", "SUPPORTING").forEach { imp ->
                                    FilterChip(
                                        selected = editImp.equals(imp, ignoreCase = true),
                                        onClick = { editImp = imp },
                                        label = { Text(imp, style = InstrumentTypeScale.CaptionLabel) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = editSum,
                                onValueChange = { editSum = it },
                                label = { Text("Role / Canon Summary") },
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                horizontalArrangement = Arrangement.End,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                TextButton(onClick = { editingEntityIndex = null }) {
                                    Text("Cancel", color = c.textSecondary)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    onClick = {
                                        onUpdateExtractedEntity(
                                            realIdx,
                                            WorldDnaEntity(
                                                name = editName.trim().ifBlank { ent.name },
                                                type = editType,
                                                importance = editImp,
                                                summary = editSum,
                                                enabled = ent.enabled
                                            )
                                        )
                                        editingEntityIndex = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = c.eucalyptusReady),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("save_extracted_entity_$realIdx")
                                ) {
                                    Text("Save Entity", color = Color(0xFF0F1915), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            if (showAddEntityForm) {
                Surface(
                    color = c.bgSecondary,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, c.copperPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Add Core Canon Entity",
                            style = InstrumentTypeScale.SubsectionTitle,
                            color = c.copperPrimary
                        )
                        OutlinedTextField(
                            value = newEntName,
                            onValueChange = { newEntName = it },
                            label = { Text("Entity Name (e.g. Dean Thorne, The Undercroft)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_extracted_entity_name_input")
                        )
                        Text("Category / Module Tag:", style = InstrumentTypeScale.CaptionMeta, color = c.textSecondary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                EntryTemplateType.CHARACTER,
                                EntryTemplateType.LOCATION,
                                EntryTemplateType.FACTION,
                                EntryTemplateType.WORLD_RULE,
                                EntryTemplateType.ITEM,
                                EntryTemplateType.CONCEPT
                            ).forEach { t ->
                                FilterChip(
                                    selected = newEntType == t,
                                    onClick = { newEntType = t },
                                    label = { Text(t.label, style = InstrumentTypeScale.CaptionLabel) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = newEntSummary,
                            onValueChange = { newEntSummary = it },
                            label = { Text("Brief Summary / Role in Story") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_extracted_entity_summary_input")
                        )
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(onClick = { showAddEntityForm = false }) {
                                Text("Cancel", color = c.textSecondary)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    if (newEntName.isNotBlank()) {
                                        onAddExtractedEntity(
                                            newEntName.trim(),
                                            newEntType,
                                            newEntImportance,
                                            newEntSummary.trim()
                                        )
                                        newEntName = ""
                                        newEntSummary = ""
                                        showAddEntityForm = false
                                    }
                                },
                                enabled = newEntName.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = c.copperPrimary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("confirm_add_extracted_entity_button")
                            ) {
                                Text("Add Core Entity", color = Color(0xFF17120E), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { showAddEntityForm = true },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_extracted_entity_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Core Entity")
                }
            }

            if (dna != null) {
                // Story & Module Recommendations
                if (dna.recommendations.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = c.borderStroke)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "AI Story & Module Recommendations (${dna.recommendations.count { it.selected }}/${dna.recommendations.size} active):",
                        style = InstrumentTypeScale.SubsectionTitle,
                        color = c.eucalyptusReady
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    dna.recommendations.forEach { rec ->
                        Surface(
                            color = if (rec.selected) c.eucalyptusReady.copy(alpha = 0.12f) else c.bgSecondary,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (rec.selected) c.eucalyptusReady else c.borderStroke),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clickable { onToggleRecommendation(rec.id) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Checkbox(
                                    checked = rec.selected,
                                    onCheckedChange = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rec.title,
                                        style = InstrumentTypeScale.SubsectionTitle,
                                        color = c.textPrimary
                                    )
                                    Text(
                                        text = rec.rationale,
                                        style = InstrumentTypeScale.CaptionMeta,
                                        color = c.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                val metrics = listOf(
                    "Darkness" to dna.darkness,
                    "Complexity" to dna.complexity,
                    "Mystery" to dna.mystery,
                    "Danger" to dna.danger,
                    "Originality" to dna.originality,
                    "Conflict Density" to dna.conflictDensity
                )
                metrics.chunked(3).forEach { rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                    ) {
                        rowItems.forEach { (name, score) ->
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(name, style = InstrumentTypeScale.CaptionMeta, color = c.textSecondary, maxLines = 1)
                                    Text("$score%", style = InstrumentTypeScale.MonoCode, color = c.brassConstant)
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                LinearProgressIndicator(
                                    progress = { score / 100f },
                                    color = if (score >= 75) c.copperPrimary else c.eucalyptusReady,
                                    trackColor = c.surface2,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }
                }

                if (dna.missingPillars.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Suggested World-Building Additions:", style = InstrumentTypeScale.KickerLabel, color = c.amberWarn)
                    dna.missingPillars.take(4).forEach { gap ->
                        Text("• $gap", style = InstrumentTypeScale.CaptionMeta, color = c.textSecondary, modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
        }
    }

    // Optional Accordion: Prose Scenario Seed & Extra Constraints (Must Include / Avoid / Hard Rules)
    ProgressiveDisclosureAccordion(
        title = "Optional: Prose Scenario Overview & Extra Canon Constraints",
        summary = "Hard Rules, Must-Include/Avoid & Optional Narrative Seed",
        initiallyExpanded = false,
        testTag = "forge_premise_pillars_accordion"
    ) {
        Text(
            text = "Need quick inspiration? Tap a sample starter:",
            style = InstrumentTypeScale.CaptionMeta,
            color = c.textSecondary
        )
        val quickSparks = listOf(
            "Arcane Noir" to "A rain-slicked clockwork metropolis where memories are bottled as legal tender and private investigators hunt memory-forgers.",
            "Starfall Sanctum" to "An orbital monastic archive circling a dying white dwarf where rival houses duel with relic-code.",
            "Hollow Crown" to "A gothic plague-quarantined kingdom where immortal regents lease their royal bloodline to mercenary knights."
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            quickSparks.forEach { (label, sparkText) ->
                FilterChip(
                    selected = rawIdeaInput == sparkText,
                    onClick = { onUpdateRawIdea(sparkText) },
                    label = { Text(label, style = InstrumentTypeScale.CaptionLabel) }
                )
            }
        }

        OutlinedTextField(
            value = wizard.vibes,
            onValueChange = { onUpdateWizard(wizard.copy(vibes = it)) },
            label = { Text("ATMOSPHERE / VIBES") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = wizard.protagonist,
            onValueChange = { onUpdateWizard(wizard.copy(protagonist = it)) },
            label = { Text("Player / {{user}} Role") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = wizard.hardRules,
            onValueChange = { onUpdateWizard(wizard.copy(hardRules = it)) },
            label = { Text("Hard Non-Negotiable World Rules") },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = wizard.mustInclude,
                onValueChange = { onUpdateWizard(wizard.copy(mustInclude = it)) },
                label = { Text("Must Include") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = wizard.avoid,
                onValueChange = { onUpdateWizard(wizard.copy(avoid = it)) },
                label = { Text("Strictly Avoid") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(color = c.borderStroke)

        // Optional Prose Scenario Overview Generator
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Optional: Prose Scenario Overview",
                    style = InstrumentTypeScale.SubsectionTitle,
                    color = c.textPrimary
                )
                Text(
                    text = "Generates a narrative world bible essay for reading reference (not required for Blueprint).",
                    style = InstrumentTypeScale.CaptionMeta,
                    color = c.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onSynthesizeSeed,
                border = BorderStroke(1.dp, c.eucalyptusReady),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.testTag("synthesize_seed_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "Synthesize Seed", tint = c.eucalyptusReady, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Write Prose Overview", color = c.eucalyptusReady, style = InstrumentTypeScale.CaptionLabel)
            }
        }

        if (seedMarkdown.isNotBlank()) {
            val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
            var showCopyFeedback by remember { mutableStateOf(false) }

            PorcelainManuscriptCard {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "SYNTHESIZED SCENARIO SEED / WORLD BIBLE",
                        style = InstrumentTypeScale.KickerLabel,
                        color = c.paperSub
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = if (showCopyFeedback) c.eucalyptusReady.copy(alpha = 0.2f) else c.surface1,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, if (showCopyFeedback) c.eucalyptusReady else c.borderStrong),
                            modifier = Modifier
                                .clickable {
                                    clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(seedMarkdown))
                                    showCopyFeedback = true
                                }
                                .testTag("copy_scenario_seed_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = if (showCopyFeedback) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = "Copy Whole World Bible",
                                    tint = if (showCopyFeedback) c.eucalyptusReady else c.paperSub,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (showCopyFeedback) "Copied!" else "Copy All",
                                    style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                    color = if (showCopyFeedback) c.eucalyptusReady else c.paperSub
                                )
                            }
                        }

                        TextButton(onClick = { isScenarioSeedExpanded = !isScenarioSeedExpanded }) {
                            Text(
                                text = if (isScenarioSeedExpanded) "Collapse Essay ▴" else "Read Full Essay ▾",
                                style = InstrumentTypeScale.CaptionLabel,
                                color = c.accentCopper
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(
                        text = if (isScenarioSeedExpanded) seedMarkdown else seedMarkdown.take(420) + if (seedMarkdown.length > 420) "…" else "",
                        style = InstrumentTypeScale.BodyProse,
                        color = c.paperInk
                    )
                }
            }
        }
    }

    // Single Unified Stage 01 Bottom Action Bar (Apply AI Recommendations & Continue to Stage 2 | Skip)
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedButton(
            onClick = onNextStage,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .height(46.dp)
                .testTag("skip_to_stage_2_button")
        ) {
            Text(
                text = "Skip to Stage 2",
                style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.SemiBold),
                color = c.textSecondary
            )
        }

        Button(
            onClick = onApplyRecommendations,
            colors = ButtonDefaults.buttonColors(
                containerColor = c.eucalyptusReady,
                contentColor = Color(0xFF0F1915)
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .testTag("apply_dna_recommendations_button")
        ) {
            Text(
                text = "Apply AI Recommendations & Continue to Stage 2 →",
                style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.ExtraBold),
                color = Color(0xFF0F1915)
            )
        }
    }
}

private data class SwitchInfoDetails(
    val title: String,
    val subtitle: String,
    val explanation: String,
    val recommendation: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ForgeStageTwoConfigAndBlueprint(
    config: ForgeConfig,
    blueprint: ForgeBlueprint?,
    onUpdateConfig: (ForgeConfig) -> Unit,
    onAddCustomModule: (String, String) -> Unit,
    onToggleCustomModule: (String) -> Unit,
    onDeleteCustomModule: (String) -> Unit,
    onGenerateBlueprint: () -> Unit,
    onBackToStageOne: () -> Unit,
    onProceedToBatchForge: () -> Unit
) {
    val c = LoreMasterThemeTokens.colors
    var activeSwitchInfoDialog by remember { mutableStateOf<SwitchInfoDetails?>(null) }
    var showAddCustomModuleDialog by remember { mutableStateOf(false) }
    var newCustomModuleName by remember { mutableStateOf("") }
    var newCustomModuleDesc by remember { mutableStateOf("") }

    if (activeSwitchInfoDialog != null) {
        val details = activeSwitchInfoDialog!!
        AlertDialog(
            onDismissRequest = { activeSwitchInfoDialog = null },
            title = {
                Text(
                    text = details.title,
                    style = InstrumentTypeScale.SectionHeader,
                    color = c.copperPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = details.subtitle.uppercase(),
                        style = InstrumentTypeScale.MonoBadge,
                        color = c.accentCopper
                    )
                    Text(
                        text = details.explanation,
                        style = InstrumentTypeScale.BodyCopy,
                        color = c.textPrimary
                    )
                    Surface(
                        color = c.surface2,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, c.copperPrimary.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "PRO-TIP: ${details.recommendation}",
                            style = InstrumentTypeScale.CaptionMeta,
                            color = c.eucalyptusReady,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeSwitchInfoDialog = null }) {
                    Text("Got it", style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold), color = c.copperPrimary)
                }
            }
        )
    }

    if (showAddCustomModuleDialog) {
        AlertDialog(
            onDismissRequest = { showAddCustomModuleDialog = false },
            title = {
                Text(
                    text = "Add Custom World-Building Module",
                    style = InstrumentTypeScale.SectionHeader,
                    color = c.copperPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Custom modules are persisted globally across all worlds. The AI Architect will generate matching lorebook entries tailored to this category.",
                        style = InstrumentTypeScale.CaptionLabel,
                        color = c.textSecondary
                    )
                    OutlinedTextField(
                        value = newCustomModuleName,
                        onValueChange = { newCustomModuleName = it },
                        label = { Text("Module Name (e.g. Fauna, Spells, Cyberware)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_module_name_input")
                    )
                    OutlinedTextField(
                        value = newCustomModuleDesc,
                        onValueChange = { newCustomModuleDesc = it },
                        label = { Text("What kinds of entries to generate") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("custom_module_desc_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newCustomModuleName.trim()
                        if (clean.isNotBlank()) {
                            onAddCustomModule(clean, newCustomModuleDesc.trim())
                            newCustomModuleName = ""
                            newCustomModuleDesc = ""
                            showAddCustomModuleDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.copperPrimary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("confirm_add_custom_module_button")
                ) {
                    Text("Add Module", color = Color(0xFF17120E), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCustomModuleDialog = false }) {
                    Text("Cancel", color = c.textSecondary)
                }
            }
        )
    }

    // Primary Stage 02 Panel (.forge-panel + .choice-stack)
    InstrumentSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        accentStripeColor = c.copperPrimary
    ) {
        Text(
            text = "02 / CONFIGURE",
            style = InstrumentTypeScale.KickerLabel,
            color = c.copperPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Blueprint",
            style = InstrumentTypeScale.SectionHeader,
            color = c.textPrimary
        )
        Text(
            text = "Choose what to generate and the scope of the blueprint. Advanced modules, tone axes, and naming taxonomy remain accessible below.",
            style = InstrumentTypeScale.BodyCopy,
            color = c.textSecondary
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Prototype .choice-stack for Generation Target Mode
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ForgeGenerationTarget.entries.forEach { target ->
                val selected = config.generationTarget == target
                Surface(
                    color = if (selected) c.copperPrimary.copy(alpha = 0.16f) else c.bgSecondary,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selected) c.copperPrimary else c.borderStroke),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUpdateConfig(config.copy(generationTarget = target)) }
                        .testTag("gen_target_${target.name}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        // Prototype .radio-dot
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (selected) c.copperPrimary else Color.Transparent)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = target.title,
                                style = InstrumentTypeScale.SubsectionTitle,
                                color = if (selected) c.textPrimary else c.textSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                            )
                            Text(
                                text = target.subtitle,
                                style = InstrumentTypeScale.CaptionMeta,
                                color = c.textMuted
                            )
                        }
                    }
                }
            }
        }

        // Roleplay & Card Concept Types (Types A–E) when generating a Character Card or Card + Lorebook
        if (config.generationTarget.includesCard) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "ROLEPLAY & CARD CONCEPT TYPE (${config.cardConceptType.shortCode})",
                style = InstrumentTypeScale.KickerLabel,
                color = c.eucalyptusReady
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CardConceptType.entries.forEach { concept ->
                    val selected = config.cardConceptType == concept
                    Surface(
                        color = if (selected) c.eucalyptusReady.copy(alpha = 0.16f) else c.bgSecondary,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) c.eucalyptusReady else c.borderStroke),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateConfig(config.copy(cardConceptType = concept)) }
                            .testTag("card_concept_${concept.name}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = if (selected) c.eucalyptusReady else c.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = concept.title,
                                    style = InstrumentTypeScale.SubsectionTitle,
                                    color = if (selected) c.eucalyptusReady else c.textPrimary
                                )
                                Text(
                                    text = concept.description,
                                    style = InstrumentTypeScale.CaptionMeta,
                                    color = c.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Entry Count (10–250) & NPC Count
        if (config.generationTarget.includesLorebook) {
            Spacer(modifier = Modifier.height(14.dp))
            val safeEntryCount = config.targetEntryCount.coerceIn(10, 250)
            var entryInputText by remember(safeEntryCount) { mutableStateOf(safeEntryCount.toString()) }

            Surface(
                color = c.bgSecondary,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, c.borderStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lorebook Entry Count (10–250 Entries)",
                                style = InstrumentTypeScale.SubsectionTitle,
                                color = c.textPrimary
                            )
                            Text(
                                text = "No Context Token Cap — entries trigger dynamically via keywords",
                                style = InstrumentTypeScale.CaptionMeta,
                                color = c.eucalyptusReady
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedTextField(
                            value = entryInputText,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(3)
                                entryInputText = digits
                                digits.toIntOrNull()?.let { parsed ->
                                    val clamped = parsed.coerceIn(10, 250)
                                    onUpdateConfig(
                                        config.copy(
                                            targetEntryCount = clamped,
                                            lorebookNpcCount = config.lorebookNpcCount.coerceAtMost(clamped)
                                        )
                                    )
                                }
                            },
                            label = { Text("Entries") },
                            singleLine = true,
                            textStyle = InstrumentTypeScale.MonoCode,
                            modifier = Modifier
                                .width(92.dp)
                                .testTag("lorebook_entry_count_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Slider(
                        value = safeEntryCount.toFloat(),
                        onValueChange = { v ->
                            val nextCount = v.toInt().coerceIn(10, 250)
                            entryInputText = nextCount.toString()
                            onUpdateConfig(
                                config.copy(
                                    targetEntryCount = nextCount,
                                    lorebookNpcCount = config.lorebookNpcCount.coerceAtMost(nextCount)
                                )
                            )
                        },
                        valueRange = 10f..250f,
                        colors = SliderDefaults.colors(thumbColor = c.copperPrimary, activeTrackColor = c.copperPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("entry_count_slider")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(-10 to "-10", -1 to "-1", 1 to "+1", 10 to "+10").forEach { (delta, label) ->
                            OutlinedButton(
                                onClick = {
                                    val next = (safeEntryCount + delta).coerceIn(10, 250)
                                    entryInputText = next.toString()
                                    onUpdateConfig(
                                        config.copy(
                                            targetEntryCount = next,
                                            lorebookNpcCount = config.lorebookNpcCount.coerceAtMost(next)
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(label, style = InstrumentTypeScale.MonoCode)
                            }
                        }
                        listOf(10, 25, 50, 100, 150, 250).forEach { presetCount ->
                            FilterChip(
                                selected = safeEntryCount == presetCount,
                                onClick = {
                                    entryInputText = presetCount.toString()
                                    onUpdateConfig(
                                        config.copy(
                                            targetEntryCount = presetCount,
                                            lorebookNpcCount = config.lorebookNpcCount.coerceAtMost(presetCount)
                                        )
                                    )
                                },
                                label = { Text("$presetCount") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val maxNpcs = safeEntryCount.coerceAtMost(120)
                    val safeNpcCount = config.lorebookNpcCount.coerceIn(0, maxNpcs)
                    var npcInputText by remember(safeNpcCount) { mutableStateOf(safeNpcCount.toString()) }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NPCs inside Lorebook ($safeNpcCount NPC entries)",
                                style = InstrumentTypeScale.SubsectionTitle,
                                color = c.brassConstant
                            )
                            Text(
                                text = "Individual NPC entries triggered by character names & roles",
                                style = InstrumentTypeScale.CaptionMeta,
                                color = c.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedTextField(
                            value = npcInputText,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(3)
                                npcInputText = digits
                                digits.toIntOrNull()?.let { parsed ->
                                    val clamped = parsed.coerceIn(0, maxNpcs)
                                    onUpdateConfig(config.copy(lorebookNpcCount = clamped))
                                }
                            },
                            label = { Text("NPCs") },
                            singleLine = true,
                            textStyle = InstrumentTypeScale.MonoCode,
                            modifier = Modifier
                                .width(92.dp)
                                .testTag("lorebook_npc_count_input")
                        )
                    }

                    Slider(
                        value = safeNpcCount.toFloat(),
                        onValueChange = { v ->
                            val nextNpc = v.toInt().coerceIn(0, maxNpcs)
                            npcInputText = nextNpc.toString()
                            onUpdateConfig(config.copy(lorebookNpcCount = nextNpc))
                        },
                        valueRange = 0f..maxNpcs.coerceAtLeast(1).toFloat(),
                        colors = SliderDefaults.colors(thumbColor = c.brassConstant, activeTrackColor = c.brassConstant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("npc_count_slider")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(-5 to "-5", -1 to "-1", 1 to "+1", 5 to "+5").forEach { (delta, label) ->
                            OutlinedButton(
                                onClick = {
                                    val next = (safeNpcCount + delta).coerceIn(0, maxNpcs)
                                    npcInputText = next.toString()
                                    onUpdateConfig(config.copy(lorebookNpcCount = next))
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(label, style = InstrumentTypeScale.MonoCode)
                            }
                        }
                        listOf(0, 4, 8, 12, 20, 35, 50).filter { it <= maxNpcs }.forEach { presetNpc ->
                            FilterChip(
                                selected = safeNpcCount == presetNpc,
                                onClick = {
                                    npcInputText = presetNpc.toString()
                                    onUpdateConfig(config.copy(lorebookNpcCount = presetNpc))
                                },
                                label = { Text("$presetNpc NPCs") }
                            )
                        }
                    }
                }
            }
        }

    }

    // Step 3: World-Building Modules (15 Modules + Custom Modules) & 8 Procedural Systems (Expanded so user configures modules before generating!)
    ProgressiveDisclosureAccordion(
        title = "Step 3 · 15 World-Building Modules, Custom Modules & 8 Procedural Systems",
        summary = "${config.enabledModules.size}/15 modules · ${config.customModules.count { it.id in config.enabledCustomModuleIds }} custom · ${config.enabledGenerators.size}/8 proc",
        initiallyExpanded = true,
        testTag = "forge_modules_procedural_accordion"
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "15 World-Building Modules (${config.enabledModules.size} active):",
                style = InstrumentTypeScale.SubsectionTitle,
                color = c.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "All 15",
                    style = InstrumentTypeScale.MonoCode,
                    color = c.copperPrimary,
                    modifier = Modifier.clickable {
                        onUpdateConfig(config.copy(enabledModules = ForgeModule.entries.toSet()))
                    }
                )
                Text(
                    text = "Core 5",
                    style = InstrumentTypeScale.MonoCode,
                    color = c.eucalyptusReady,
                    modifier = Modifier.clickable {
                        onUpdateConfig(
                            config.copy(
                                enabledModules = setOf(
                                    ForgeModule.FOUNDATION,
                                    ForgeModule.CHARACTERS,
                                    ForgeModule.LOCATIONS,
                                    ForgeModule.FACTIONS,
                                    ForgeModule.DYNAMICS
                                )
                            )
                        )
                    }
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ForgeModule.entries.forEach { mod ->
                val active = mod in config.enabledModules
                FilterChip(
                    selected = active,
                    onClick = {
                        val next = if (active && config.enabledModules.size > 1) {
                            config.enabledModules - mod
                        } else {
                            config.enabledModules + mod
                        }
                        onUpdateConfig(config.copy(enabledModules = next))
                    },
                    label = { Text(mod.label) }
                )
            }

            // Custom modules chips (persisted globally across all worlds)
            config.customModules.forEach { mod ->
                val active = mod.id in config.enabledCustomModuleIds
                FilterChip(
                    selected = active,
                    onClick = { onToggleCustomModule(mod.id) },
                    label = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(mod.name)
                            Text("★", fontSize = 10.sp, color = c.copperPrimary)
                        }
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Delete custom module ${mod.name}",
                            tint = c.textMuted,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { onDeleteCustomModule(mod.id) }
                                .testTag("delete_custom_module_${mod.id}")
                        )
                    }
                )
            }

            // "+ Custom Module" creation action button
            OutlinedButton(
                onClick = { showAddCustomModuleDialog = true },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, c.copperPrimary.copy(alpha = 0.65f)),
                modifier = Modifier.testTag("add_custom_module_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = c.copperPrimary, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("+ Custom Module", style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold), color = c.copperPrimary)
            }
        }

        HorizontalDivider(color = c.borderStroke)

        Text(
            text = "8 Procedural Event Systems (${config.enabledGenerators.size} active):",
            style = InstrumentTypeScale.SubsectionTitle,
            color = c.textPrimary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ProceduralSystemType.entries.forEach { proc ->
                val active = proc in config.enabledGenerators
                FilterChip(
                    selected = active,
                    onClick = {
                        val next = if (active) config.enabledGenerators - proc else config.enabledGenerators + proc
                        onUpdateConfig(config.copy(enabledGenerators = next))
                    },
                    label = { Text(proc.title) }
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Procedural Randomness Level:", style = InstrumentTypeScale.CaptionMeta, color = c.textSecondary)
            Text("${config.randomnessLevel}%", style = InstrumentTypeScale.MonoCode, color = c.brassConstant)
        }
        Slider(
            value = config.randomnessLevel.toFloat(),
            onValueChange = { v -> onUpdateConfig(config.copy(randomnessLevel = v.toInt())) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(thumbColor = c.brassConstant, activeTrackColor = c.brassConstant),
            modifier = Modifier.fillMaxWidth()
        )

        Text("Procedural Content Density:", style = InstrumentTypeScale.CaptionMeta, color = c.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ProceduralDensity.entries.forEach { density ->
                FilterChip(
                    selected = config.contentDensity == density,
                    onClick = { onUpdateConfig(config.copy(contentDensity = density)) },
                    label = { Text(density.label) }
                )
            }
        }

        Text("Event Persistence Mode:", style = InstrumentTypeScale.CaptionMeta, color = c.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ProceduralPersistence.entries.forEach { persistence ->
                FilterChip(
                    selected = config.persistenceMode == persistence,
                    onClick = { onUpdateConfig(config.copy(persistenceMode = persistence)) },
                    label = { Text(persistence.label) }
                )
            }
        }

        Text("Outcome Weight Distribution:", style = InstrumentTypeScale.CaptionMeta, color = c.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ProceduralWeightMode.entries.forEach { weightMode ->
                FilterChip(
                    selected = config.weightDistribution == weightMode,
                    onClick = { onUpdateConfig(config.copy(weightDistribution = weightMode)) },
                    label = { Text(weightMode.label) }
                )
            }
        }
    }

    ProgressiveDisclosureAccordion(
        title = "Advanced · 9-Axis Tone Matrix & Naming Taxonomy",
        summary = "${config.namingStyle.label} · ${config.targetPlatform.label} · Temp ${String.format(java.util.Locale.US, "%.2f", config.temperature)}",
        initiallyExpanded = false,
        testTag = "forge_tone_taxonomy_accordion"
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "AI Forge Creativity Temperature:",
                style = InstrumentTypeScale.SubsectionTitle,
                color = c.textPrimary
            )
            Text(
                text = String.format(java.util.Locale.US, "%.2f", config.temperature),
                style = InstrumentTypeScale.MonoCode,
                color = c.copperPrimary
            )
        }
        Slider(
            value = config.temperature.coerceIn(0.1f, 1.5f),
            onValueChange = { v ->
                val rounded = (kotlin.math.round(v * 20f) / 20f).coerceIn(0.1f, 1.5f)
                onUpdateConfig(config.copy(temperature = rounded))
            },
            valueRange = 0.1f..1.5f,
            colors = SliderDefaults.colors(thumbColor = c.copperPrimary, activeTrackColor = c.copperPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("forge_temperature_slider")
        )

        HorizontalDivider(color = c.borderStroke)

        Text(
            text = "9-Axis Tone Matrix:",
            style = InstrumentTypeScale.SubsectionTitle,
            color = c.textPrimary
        )
        config.toneAxes.entries.forEach { (axisName, value) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "$axisName: $value%",
                    style = InstrumentTypeScale.MonoCode,
                    color = c.textSecondary,
                    modifier = Modifier.width(120.dp)
                )
                Slider(
                    value = value.toFloat(),
                    onValueChange = { v ->
                        val nextMap = config.toneAxes.toMutableMap()
                        nextMap[axisName] = v.toInt().coerceIn(0, 100)
                        onUpdateConfig(config.copy(toneAxes = nextMap))
                    },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(thumbColor = c.copperPrimary, activeTrackColor = c.copperPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tone_slider_${axisName.lowercase()}")
                )
            }
        }

        if (config.generationTarget.includesLorebook) {
            HorizontalDivider(color = c.borderStroke)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onUpdateConfig(config.copy(autoGenerateCharacterCards = !config.autoGenerateCharacterCards)) }
            ) {
                Checkbox(
                    checked = config.autoGenerateCharacterCards,
                    onCheckedChange = { onUpdateConfig(config.copy(autoGenerateCharacterCards = it)) }
                )
                Text(
                    text = "Also generate standalone CHARX / CCV3 Character Cards for Lorebook NPCs marked as Card Candidates",
                    style = InstrumentTypeScale.CaptionMeta,
                    color = c.textSecondary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enable Smart Category Naming", style = InstrumentTypeScale.SubsectionTitle, color = c.textPrimary)
                    Text(
                        if (config.enableSmartNaming) "ON: [Magic], [Rules], [Locations], [Factions], [NPC], [Lore], [Secrets], [Culture], [Speech], [Flora/Fauna]"
                        else "OFF: Clean, natural proper-noun titles",
                        style = InstrumentTypeScale.CaptionMeta,
                        color = c.textMuted
                    )
                }
                Switch(
                    checked = config.enableSmartNaming,
                    onCheckedChange = { onUpdateConfig(config.copy(enableSmartNaming = it)) }
                )
            }

            if (config.enableSmartNaming) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    NamingTaxonomyStyle.entries.forEach { style ->
                        FilterChip(
                            selected = config.namingStyle == style,
                            onClick = { onUpdateConfig(config.copy(namingStyle = style)) },
                            label = { Text("${style.label} (${style.example.take(16)}…)") }
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-Insert Visual Folder Dividers", style = InstrumentTypeScale.BodyCopy, color = c.textPrimary)
                    Text("Adds 0-token disabled headers (═══ 01. SYSTEMS & RULES ═══ .. 05)", style = InstrumentTypeScale.CaptionMeta, color = c.textMuted)
                }
                Switch(
                    checked = config.insertSectionHeaders,
                    onCheckedChange = { onUpdateConfig(config.copy(insertSectionHeaders = it)) }
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Color-Coded Card View", style = InstrumentTypeScale.BodyCopy, color = c.textPrimary)
                }
                Switch(
                    checked = config.enableColorCards,
                    onCheckedChange = { onUpdateConfig(config.copy(enableColorCards = it)) }
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Contextualize Entries ([Entity: Name])", style = InstrumentTypeScale.BodyCopy, color = c.brassConstant)
                        Text("Prepends '----' and '[Entity: Name]' if content omits its own subject", style = InstrumentTypeScale.CaptionMeta, color = c.textMuted)
                    }
                    IconButton(
                        onClick = {
                            activeSwitchInfoDialog = SwitchInfoDetails(
                                title = "Auto-Contextualize Entries",
                                subtitle = "Entity Header Conditioning",
                                explanation = "When lorebook entries are retrieved by an LLM during conversation, entries that start with pronouns like 'He' or 'The city' can confuse the model. This feature prepends '----\\n[Entity: EntryName]' to anchor the model's attention to the exact entity.",
                                recommendation = "Keep enabled for higher retrieval accuracy and fewer entity-confusion errors."
                            )
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = "Explain Auto-Contextualize", tint = c.copperPrimary, modifier = Modifier.size(16.dp))
                    }
                }
                Switch(
                    checked = config.enableTokenDiet,
                    onCheckedChange = { onUpdateConfig(config.copy(enableTokenDiet = it)) }
                )
            }

            HorizontalDivider(color = c.borderStroke)

            Text("Target Platform:", style = InstrumentTypeScale.KickerLabel, color = c.textSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TargetPlatform.entries.forEach { platform ->
                    FilterChip(
                        selected = config.targetPlatform == platform,
                        onClick = { onUpdateConfig(config.copy(targetPlatform = platform)) },
                        label = { Text(platform.label) }
                    )
                }
            }

            // 1. 3-Part NPC Architecture
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("1. 3-Part NPC Architecture (Identity / Presence / Secrets)", style = InstrumentTypeScale.BodyCopy, color = c.textPrimary, modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            activeSwitchInfoDialog = SwitchInfoDetails(
                                title = "1. 3-Part NPC Architecture",
                                subtitle = "Identity • Presence • Secrets Triad",
                                explanation = "Splits major characters into 3 distinct, keyword-triggered entries:\n• 1. Identity & Core Concept (name trigger)\n• 2. Presence & Demeanor (mannerism & speech triggers)\n• 3. Secrets & Hidden Lore (selective secondary triggers)\n\nThis prevents the model from blurting out a character's secret identity or hidden trauma in casual greetings.",
                                recommendation = "Enable for mystery, drama, complex supporting casts, or long-form RP."
                            )
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = "Explain 3-Part NPC Architecture", tint = c.copperPrimary, modifier = Modifier.size(16.dp))
                    }
                }
                Switch(checked = config.enableNpcSplit, onCheckedChange = { onUpdateConfig(config.copy(enableNpcSplit = it)) })
            }

            // 2. 3-Book 'Dream Weaver' Split
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("2. 3-Book 'Dream Weaver' Split", style = InstrumentTypeScale.BodyCopy, color = c.textPrimary, modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            activeSwitchInfoDialog = SwitchInfoDetails(
                                title = "2. 3-Book 'Dream Weaver' Split",
                                subtitle = "Tri-Modular Architectural Partition",
                                explanation = "Partitions the world's lore into 3 separate, selectively attachable books:\n• Book 1: Axioms & Immutable Reality (Core laws, magic, physics)\n• Book 2: Locations & Factions (Atlas, politics, factions)\n• Book 3: Events, Encounters & Secrets (Weighted tables, complications)\n\nIn Lumiverse and SillyTavern, this lets you attach Book 1 universally while swapping Books 2 and 3 per scenario or chapter.",
                                recommendation = "Best for large universes (30+ entries) and multi-chapter adventures."
                            )
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = "Explain Dream Weaver Split", tint = c.copperPrimary, modifier = Modifier.size(16.dp))
                    }
                }
                Switch(checked = config.enableThreeBookSplit, onCheckedChange = { onUpdateConfig(config.copy(enableThreeBookSplit = it)) })
            }

            // 3. Inclusion Groups & State Machines
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("3. Inclusion Groups & State Machines", style = InstrumentTypeScale.BodyCopy, color = c.textPrimary, modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            activeSwitchInfoDialog = SwitchInfoDetails(
                                title = "3. Inclusion Groups & State Machines",
                                subtitle = "Mutually Exclusive Entry Clusters",
                                explanation = "Assigns related entries to the same group ID (e.g. 'weather_deck' or 'court_faction_mood') with priority ranking. Only 1 entry from the group can inject into the context window at any given moment.\n\nThis prevents contradictory states from firing simultaneously (e.g. 'Blizzard' and 'Scorching Heat') and enables game-like state machine transitions.",
                                recommendation = "Essential for dynamic weather, fluctuating relationships, and narrative chapters."
                            )
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = "Explain Inclusion Groups", tint = c.copperPrimary, modifier = Modifier.size(16.dp))
                    }
                }
                Switch(checked = config.enableInclusionGroups, onCheckedChange = { onUpdateConfig(config.copy(enableInclusionGroups = it)) })
            }

            // 4. Temporal State Timers (Sticky & Cooldown)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("4. Temporal State Timers (Sticky & Cooldown)", style = InstrumentTypeScale.BodyCopy, color = c.textPrimary, modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            activeSwitchInfoDialog = SwitchInfoDetails(
                                title = "4. Temporal State Timers",
                                subtitle = "Sticky Duration & Cooldown Delays",
                                explanation = "Controls how long entries stay in memory:\n• Sticky: When triggered, the entry remains pinned in context for N consecutive turns, even if its trigger keyword isn't repeated.\n• Cooldown: Once expired, the entry is locked from re-triggering for N turns to prevent repetitive lore spam.\n\nProvides fluid continuity for environmental hazards, injuries, or lingering moods.",
                                recommendation = "Highly recommended for combat states, weather, and active spells."
                            )
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = "Explain Temporal Timers", tint = c.copperPrimary, modifier = Modifier.size(16.dp))
                    }
                }
                Switch(checked = config.enableTemporalTimers, onCheckedChange = { onUpdateConfig(config.copy(enableTemporalTimers = it)) })
            }

            // 5. Dynamic Macros & Variable Scripting
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("5. Dynamic Macros & Variable Scripting", style = InstrumentTypeScale.BodyCopy, color = c.textPrimary, modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            activeSwitchInfoDialog = SwitchInfoDetails(
                                title = "5. Dynamic Macros & Variable Scripting",
                                subtitle = "Engine Placeholders & Dynamic Variables",
                                explanation = "Embeds runtime engine macros into entries and keys:\n• {{user}} and {{char}} (dynamic names)\n• {{random::entry1,entry2,entry3}} (procedural table rolls)\n• {{getvar::gold}}, {{setvar::reputation+1}} (in engines supporting variable arithmetic)\n\nAllows character cards and lorebooks to adapt to the player's custom persona name and stats automatically.",
                                recommendation = "Enable if you share character cards with other users or use stat trackers."
                            )
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = "Explain Dynamic Macros", tint = c.copperPrimary, modifier = Modifier.size(16.dp))
                    }
                }
                Switch(checked = config.enableMacros, onCheckedChange = { onUpdateConfig(config.copy(enableMacros = it)) })
            }

            if (config.targetPlatform != TargetPlatform.SILLYTAVERN_V2_V3) {
                // 6. Greeting Scan Suppression & <wi-exclude> Guard
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("6. Greeting Scan Suppression & <wi-exclude> Guard", style = InstrumentTypeScale.BodyCopy, color = c.textPrimary, modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = {
                                activeSwitchInfoDialog = SwitchInfoDetails(
                                    title = "6. Greeting Scan Suppression",
                                    subtitle = "<wi-exclude> Opening Protection",
                                    explanation = "Opening greetings (`first_mes`) are often descriptive and mention dozens of cities, deities, or historical figures. Without protection, all those lorebook entries activate on Turn 1 and waste 2,000+ tokens before the user types a single word!\n\nThis wraps casual opening mentions in `<wi-exclude>` tags, ensuring lore only activates when the user or AI actually enters that location or initiates a topic.",
                                    recommendation = "Essential for Lumiverse cards with atmospheric first messages."
                                )
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.HelpOutline, contentDescription = "Explain Greeting Scan Guard", tint = c.copperPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                    Switch(checked = config.enableLumiverseRouting, onCheckedChange = { onUpdateConfig(config.copy(enableLumiverseRouting = it)) })
                }
            }
        }
    }

    // Single Unified Stage 02 Bottom Action Card (At the very bottom after all modules & switches are configured!)
    InstrumentSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        accentStripeColor = c.copperPrimary
    ) {
        Text(
            text = "READY TO ARCHITECT BLUEPRINT",
            style = InstrumentTypeScale.KickerLabel,
            color = c.copperPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "All selected modules (${config.enabledModules.size} built-in + ${config.customModules.count { it.id in config.enabledCustomModuleIds }} custom), entry counts, and switches above will be compiled into your Stage 3 Blueprint.",
            style = InstrumentTypeScale.CaptionMeta,
            color = c.textSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onGenerateBlueprint,
            colors = ButtonDefaults.buttonColors(
                containerColor = c.copperPrimary,
                contentColor = Color(0xFF17120E)
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("generate_blueprint_button")
        ) {
            Icon(Icons.Default.Hub, contentDescription = "Generate Blueprint")
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = when (config.generationTarget) {
                    ForgeGenerationTarget.LOREBOOK_ONLY ->
                        "Architect Lorebook Blueprint (${config.targetEntryCount} Entries, ${config.lorebookNpcCount} NPCs) →"
                    ForgeGenerationTarget.CHARACTER_CARD_ONLY ->
                        "Architect ${config.cardConceptType.shortCode} Character Card →"
                    ForgeGenerationTarget.CARD_WITH_LOREBOOK ->
                        "Architect ${config.cardConceptType.shortCode} Card + ${config.targetEntryCount}-Entry Lorebook →"
                },
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onBackToStageOne,
                shape = RoundedCornerShape(9.dp)
            ) {
                Text("← Back to Stage 1", color = c.textSecondary)
            }

            if (blueprint != null && (blueprint.plannedEntries.isNotEmpty() || blueprint.plannedPrimaryCard != null)) {
                OutlinedButton(
                    onClick = onProceedToBatchForge,
                    shape = RoundedCornerShape(9.dp)
                ) {
                    Text(
                        "Skip to Stage 3 (${blueprint.plannedEntries.size} entries) →",
                        color = c.eucalyptusReady,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ForgeStageThreeBatchForge(
    blueprint: ForgeBlueprint?,
    progressFraction: Float,
    forgeBatchCountOverride: Int = 0,
    onForgeBatchCountChange: (Int) -> Unit = {},
    isBusy: Boolean = false,
    onForgeAllBatches: () -> Unit,
    onRetryFailedBatches: () -> Unit = {},
    onForgeSingleEntry: (String) -> Unit = {},
    onUpdateDraftContent: (String, String) -> Unit,
    onUpdatePrimaryCard: (CharacterCardV2) -> Unit,
    onGenerateBlueprintFirst: () -> Unit,
    onProceedToReview: () -> Unit
) {
    val c = LoreMasterThemeTokens.colors

    if (blueprint == null || (blueprint.plannedEntries.isEmpty() && blueprint.plannedPrimaryCard == null)) {
        InstrumentSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            accentStripeColor = c.amberWarn
        ) {
            Text(
                text = "03 / GENERATE",
                style = InstrumentTypeScale.KickerLabel,
                color = c.amberWarn
            )
            Text(
                text = "Batch Forge",
                style = InstrumentTypeScale.SectionHeader,
                color = c.textPrimary
            )
            Text(
                text = "No active Blueprint yet — generate a structural Blueprint first to review the proposed batch before dispatching.",
                style = InstrumentTypeScale.BodyCopy,
                color = c.textSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onGenerateBlueprintFirst,
                colors = ButtonDefaults.buttonColors(containerColor = c.copperPrimary, contentColor = Color(0xFF17120E)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Generate Blueprint Now", fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    val forgedCount = blueprint.plannedEntries.count { it.isForged || it.forgedContent.isNotBlank() }
    val pendingOrFailedCount = blueprint.plannedEntries.count { !it.isForged || !it.lastError.isNullOrBlank() }
    val readyToProceed = forgedCount > 0 || blueprint.plannedPrimaryCard != null

    // Primary Concept Card Editor when generating a Character Card or Card + Attached Lorebook
    blueprint.plannedPrimaryCard?.let { primaryCard ->
        val manuscriptTextFieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color(0xFF17120E),
            unfocusedTextColor = Color(0xFF17120E),
            focusedContainerColor = Color(0xFFFAF7F2).copy(alpha = 0.65f),
            unfocusedContainerColor = Color(0xFFFAF7F2).copy(alpha = 0.40f),
            focusedBorderColor = c.copperPrimary,
            unfocusedBorderColor = Color(0xFFD4C8B8),
            focusedLabelColor = c.copperPrimary,
            unfocusedLabelColor = Color(0xFF6B5E52),
            cursorColor = c.copperPrimary,
            selectionColors = androidx.compose.foundation.text.selection.TextSelectionColors(
                handleColor = c.copperPrimary,
                backgroundColor = c.copperPrimary.copy(alpha = 0.35f)
            )
        )
        PorcelainManuscriptCard {
            Text(
                text = "FORGED PRIMARY CARD · ${blueprint.cardConceptType.title.uppercase()}",
                style = InstrumentTypeScale.KickerLabel,
                color = c.paperSub
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = primaryCard.name,
                onValueChange = { onUpdatePrimaryCard(primaryCard.copy(name = it)) },
                label = { Text("Card / World / Engine Name") },
                singleLine = true,
                colors = manuscriptTextFieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = primaryCard.description,
                onValueChange = { onUpdatePrimaryCard(primaryCard.copy(description = it)) },
                label = { Text("Description & Bracketed World/Character Rules") },
                minLines = 3,
                maxLines = 7,
                textStyle = InstrumentTypeScale.MonoCode.copy(color = Color(0xFF17120E)),
                colors = manuscriptTextFieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = primaryCard.scenario,
                onValueChange = { onUpdatePrimaryCard(primaryCard.copy(scenario = it)) },
                label = { Text("Scenario & Active State") },
                minLines = 2,
                maxLines = 5,
                colors = manuscriptTextFieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = primaryCard.firstMes,
                onValueChange = { onUpdatePrimaryCard(primaryCard.copy(firstMes = it)) },
                label = { Text("Opening Greeting (first_mes)") },
                minLines = 3,
                maxLines = 6,
                colors = manuscriptTextFieldColors,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    InstrumentSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        accentStripeColor = c.copperPrimary
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "03 / GENERATE · BATCH PREVIEW",
                style = InstrumentTypeScale.KickerLabel,
                color = c.copperPrimary
            )
            StateSemanticsBadge(
                label = if (forgedCount == blueprint.plannedEntries.size && forgedCount > 0) "FORGED" else "$forgedCount / ${blueprint.plannedEntries.size} READY",
                kind = if (forgedCount > 0) StateSemanticsKind.READY else StateSemanticsKind.ATTENTION
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Batch Forge (${blueprint.generationTarget.title})",
            style = InstrumentTypeScale.SectionHeader,
            color = c.textPrimary
        )
        Text(
            text = blueprint.linkingStrategySummary,
            style = InstrumentTypeScale.BodyCopy,
            color = c.textSecondary
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Adaptive / Manual Forge Batch Count Slider (0 = Auto, 1..12 = Manual)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (forgeBatchCountOverride == 0) "Forge Batches: Auto" else "Forge Batches: $forgeBatchCountOverride",
                style = InstrumentTypeScale.MonoBadge,
                color = c.textSecondary,
                modifier = Modifier.width(136.dp)
            )
            Slider(
                value = forgeBatchCountOverride.toFloat(),
                onValueChange = { onForgeBatchCountChange(kotlin.math.round(it).toInt().coerceIn(0, 12)) },
                valueRange = 0f..12f,
                steps = 11,
                colors = SliderDefaults.colors(
                    thumbColor = c.copperPrimary,
                    activeTrackColor = c.copperPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("forge_batch_count_slider")
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (progressFraction > 0f && progressFraction < 1f) {
            LinearProgressIndicator(
                progress = { progressFraction },
                color = c.copperPrimary,
                trackColor = c.surface2,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            if (blueprint.plannedEntries.isNotEmpty()) {
                Button(
                    onClick = onForgeAllBatches,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.copperPrimary,
                        contentColor = Color(0xFF17120E)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("forge_all_batches_button")
                ) {
                    Icon(Icons.Default.Build, contentDescription = "Forge All")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Forge All ${blueprint.plannedEntries.size} Entries", fontWeight = FontWeight.Bold)
                }
            }
            if (forgedCount > 0 && pendingOrFailedCount > 0) {
                OutlinedButton(
                    onClick = onRetryFailedBatches,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, c.amberWarn),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("forge_retry_pending_button")
                ) {
                    Text("Retry $pendingOrFailedCount Left", color = c.amberWarn, fontWeight = FontWeight.Bold)
                }
            }
            if (readyToProceed) {
                Button(
                    onClick = onProceedToReview,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.eucalyptusReady,
                        contentColor = Color(0xFF0F1915)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("proceed_to_compile_button")
                ) {
                    Text("Stage 4 →", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (blueprint.plannedEntries.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))

            blueprint.plannedEntries.forEach { plan ->
                Surface(
                    color = c.bgSecondary,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            !plan.lastError.isNullOrBlank() -> c.crimsonAlert.copy(alpha = 0.7f)
                            plan.isForged -> c.eucalyptusReady.copy(alpha = 0.6f)
                            else -> c.borderStroke
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                EntityTypeBadge(type = plan.templateType)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = plan.title,
                                    style = InstrumentTypeScale.SubsectionTitle,
                                    color = c.textPrimary
                                )
                            }
                            if (plan.isCharacterCardCandidate) {
                                StateSemanticsBadge(label = "NPC LORE", kind = StateSemanticsKind.SELECTIVE)
                            }
                            TextButton(
                                onClick = { onForgeSingleEntry(plan.id) },
                                enabled = !isBusy
                            ) {
                                Text(
                                    text = if (!plan.lastError.isNullOrBlank() || plan.isForged) "Retry" else "Forge",
                                    color = if (!plan.lastError.isNullOrBlank()) c.crimsonAlert else c.copperPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (!plan.lastError.isNullOrBlank()) {
                            Surface(
                                color = c.dangerSoft,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Last error: ${plan.lastError}",
                                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                                    color = c.crimsonAlert,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Keys: ${plan.primaryKeys.joinToString(", ")} · Cross-Links: ${plan.shouldMentionEntities.joinToString(", ")}",
                            style = InstrumentTypeScale.MonoCode,
                            color = c.copperPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = plan.forgedContent.ifBlank { plan.briefDirective },
                            onValueChange = { onUpdateDraftContent(plan.id, it) },
                            label = {
                                Text(
                                    if (plan.isForged) "Forged Content (Editable)"
                                    else "Blueprint Directive (Tap 'Forge All Entries')"
                                )
                            },
                            minLines = 3,
                            maxLines = 6,
                            textStyle = InstrumentTypeScale.MonoCode.copy(color = c.textPrimary),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = c.textPrimary,
                                unfocusedTextColor = c.textPrimary,
                                focusedBorderColor = c.copperPrimary,
                                unfocusedBorderColor = c.borderStroke,
                                focusedLabelColor = c.copperPrimary,
                                unfocusedLabelColor = c.textSecondary,
                                cursorColor = c.copperPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ForgeStageFourReviewAndCompile(
    blueprint: ForgeBlueprint?,
    autoGenerateCards: Boolean,
    onCompileIntoUniverse: () -> Unit,
    onBackToBatchForge: () -> Unit
) {
    val c = LoreMasterThemeTokens.colors

    if (blueprint == null) {
        InstrumentSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            accentStripeColor = c.amberWarn
        ) {
            Text(
                text = "04 / EXPORT",
                style = InstrumentTypeScale.KickerLabel,
                color = c.amberWarn
            )
            Text(
                text = "Compile",
                style = InstrumentTypeScale.SectionHeader,
                color = c.textPrimary
            )
            Text(
                text = "No forged drafts available yet.",
                style = InstrumentTypeScale.BodyCopy,
                color = c.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = onBackToBatchForge) { Text("Return to Stage 3") }
        }
        return
    }

    val primaryCardCount = if (blueprint.plannedPrimaryCard != null) 1 else 0
    val npcCardCount = if (autoGenerateCards && blueprint.generationTarget.includesLorebook) {
        blueprint.plannedEntries.count { it.isCharacterCardCandidate }
    } else 0
    val totalCardCount = primaryCardCount + npcCardCount

    InstrumentSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        accentStripeColor = c.eucalyptusReady
    ) {
        Text(
            text = "04 / EXPORT · SCHEMA VALIDATED",
            style = InstrumentTypeScale.KickerLabel,
            color = c.eucalyptusReady
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Compile",
            style = InstrumentTypeScale.SectionHeader,
            color = c.textPrimary
        )
        Text(
            text = "Mode: ${blueprint.generationTarget.title} · Concept: ${blueprint.cardConceptType.title}",
            style = InstrumentTypeScale.BodyCopy,
            color = c.textSecondary
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                color = c.bgSecondary,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, c.borderStroke),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${blueprint.plannedEntries.size}", style = InstrumentTypeScale.MonoMetricLarge, color = c.copperPrimary)
                    Text("Lorebook V2/V3 Entries", style = InstrumentTypeScale.CaptionMeta, color = c.textSecondary)
                }
            }
            Surface(
                color = c.bgSecondary,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, c.borderStroke),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("$totalCardCount", style = InstrumentTypeScale.MonoMetricLarge, color = c.eucalyptusReady)
                    Text("CHARX / CCV3 Cards", style = InstrumentTypeScale.CaptionMeta, color = c.textSecondary)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Compiling will populate your Universe Codex with all forged SillyTavern V2/V3 entries, wire recursive cross-references, and generate linked CHARX / CCV3 Character Cards.",
            style = InstrumentTypeScale.BodyCopy,
            color = c.textSecondary
        )

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = onCompileIntoUniverse,
            colors = ButtonDefaults.buttonColors(
                containerColor = c.eucalyptusReady,
                contentColor = Color(0xFF0F1915)
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("compile_into_universe_button")
        ) {
            Icon(Icons.Default.RocketLaunch, contentDescription = "Compile")
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Compile into Active Universe & Open Codex →",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = onBackToBatchForge,
            shape = RoundedCornerShape(9.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("← Back to Stage 3 (Batch Forge)", color = c.textSecondary)
        }
    }
}
