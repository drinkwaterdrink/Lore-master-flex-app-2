package com.example.viewmodel

import android.net.Uri
import com.example.data.DocumentExportStore
import com.example.data.DocumentImportRequest
import com.example.data.readImportBytes
import com.example.data.resolveSafDisplayName
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiReasoningTelemetry
import com.example.ai.AuditReview
import com.example.ai.AuditPhase
import com.example.domain.LorebookOrganization
import com.example.domain.OrganizationReview
import com.example.domain.FolderSuggestion
import com.example.ai.GeminiLoreService
import com.example.ai.isFirebaseAvailable
import com.example.data.ExportValidationReport
import com.example.data.LorebookAndCardCodec
import com.example.data.ProjectSaveCoordinator
import com.example.data.AssetRepository
import com.example.data.ByokCredentialVault
import com.example.data.ReviewReceiptRepository
import com.example.data.UniverseDatabase
import com.example.data.UniverseRepository
import com.example.data.WorldCheckpointStore
import com.example.model.WorldCheckpoint
import java.io.File
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.example.domain.ActivationSimulatorEngine
import com.example.domain.CrossRefAndAuditEngine
import java.util.UUID
import com.example.model.CustomForgeModule
import com.example.model.AiPhaseStep
import com.example.model.AiProviderType
import com.example.model.AiTaskProgress
import com.example.model.ArchitectActionType
import com.example.model.ArchitectContextBuilder
import com.example.model.ArchitectContextPreview
import com.example.model.ArchitectContextScope
import com.example.model.ArchitectMessage
import com.example.model.ArchitectPersonaPreset
import com.example.model.ArchitectPrefillPlacement
import com.example.model.ArchitectPromptSettings
import com.example.model.ArchitectProposal
import com.example.model.AuditAiFixDraft
import com.example.model.AuditBookHealthSummary
import com.example.model.AuditFixSafety
import com.example.model.AuditOptions
import com.example.model.AuditRuntimeProfile
import com.example.model.BlueprintEntryPlan
import com.example.model.CanonIssue
import com.example.model.CanonProfile
import com.example.model.CardConceptType
import com.example.model.CharacterCardV2
import com.example.model.CustomQuickPrompt
import com.example.model.DEFAULT_AI_AUDITOR_SYSTEM_PROMPT
import com.example.model.DEFAULT_ARCHITECT_SYSTEM_INSTRUCTIONS
import com.example.model.DEFAULT_BATCH_FORGER_SYSTEM_PROMPT
import com.example.model.DEFAULT_BLUEPRINT_ARCHITECT_SYSTEM_PROMPT
import com.example.model.DEFAULT_CANON_EXPANDER_SYSTEM_PROMPT
import com.example.model.DEFAULT_SAVED_PERSONA_TEMPLATES
import com.example.model.DEFAULT_SAVED_SYSTEM_TEMPLATES
import com.example.model.DEFAULT_SEED_READER_SYSTEM_PROMPT
import com.example.model.LumiverseCustomAction
import com.example.model.ConnectionProfile
import com.example.model.CrossRefMention
import com.example.model.EntryTemplateType
import com.example.model.EventOutcomeItem
import com.example.model.ForgeBlueprint
import com.example.model.ForgeConfig
import com.example.model.ForgeGenerationTarget
import com.example.model.ForgeModule
import com.example.model.DreamWeaverBook
import com.example.model.IssueCategory
import com.example.model.IssueSeverity
import com.example.model.PremiseExpansionMode
import com.example.model.PremiseSnapshot
import com.example.model.PremiseWizardState
import com.example.model.ProceduralDensity
import com.example.model.ProceduralPersistence
import com.example.model.ProceduralSystemType
import com.example.model.ProceduralWeightMode
import com.example.model.SavedArchitectPromptTemplate
import com.example.model.SpeculativeMode
import com.example.model.StoryPillar
import com.example.model.STEntry
import com.example.model.STLorebookRoot
import com.example.model.SimulationResult
import com.example.model.ActivationTestRunResult
import com.example.model.PromptAssemblyTrace
import com.example.model.SavedActivationTestCase
import com.example.model.SavedCodexSearch
import com.example.model.SmartCollectionKind
import com.example.model.UniverseProject
import com.example.model.WorldOverviewApproval
import com.example.model.WorldOverviewDraft
import com.example.model.WorldOverviewExtractor
import com.example.model.WritingSelectionEdit
import com.example.model.WritingStudioEngine
import com.example.model.WritingStudioPass
import com.example.model.LorebookTableReadApproval
import com.example.model.LorebookTableReadDraft
import com.example.model.LorebookTableReadQuestion
import com.example.model.ProjectReviewBase
import com.example.model.ProjectReviewReceipt
import com.example.model.ReviewOrigin
import com.example.model.ReviewOutcome
import com.example.model.TableReadDraft
import com.example.model.TableReadQuestion
import com.example.model.WorldDnaAnalysis
import com.example.model.WorldDnaEntity
import com.example.data.UniversalExportResult
import com.example.data.UniversalExporter
import com.example.domain.MultiTurnSimulatorEngine
import com.example.domain.RecursionLinterEngine
import com.example.model.CreationWizardConfig
import com.example.model.CardSlimDownResult
import com.example.model.CanonTimelineEngine
import com.example.model.CanonTimelineEvent
import com.example.model.DeltaLorebookProposal
import com.example.model.DeltaUpdateType
import com.example.model.ExportHistoryRecord
import com.example.model.ImportConflictStrategy
import com.example.model.PendingSmartImportPreview
import com.example.model.ProposalQueueEngine
import com.example.model.ProposalQueueStatus
import com.example.model.ProposalSource
import com.example.model.QueuedProposalItem
import com.example.model.SmartImportEngine
import com.example.model.StagedBatchExportItem
import com.example.model.StagedExportStatus
import com.example.model.TimelineConflictState
import com.example.model.TimelineEventKind
import com.example.model.KanbanPriorityTier
import com.example.model.LoreCategoryTag
import com.example.model.LorebookSortOption
import com.example.model.LorebookStatusFilter
import com.example.model.MultiTurnSimulationResult
import com.example.model.NamingTaxonomyStyle
import com.example.model.NanoGptModelFilter
import com.example.model.RecursionLinterAlert
import com.example.model.RemoteModelInfo
import com.example.model.SimulatorTurn
import com.example.model.TargetPlatform
import com.example.model.UniversalExportTarget
import com.example.service.AiBackgroundService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger
import org.json.JSONArray
import org.json.JSONObject

enum class MainWorkspaceTab(val label: String) {
    DESK("Workbench"),
    STUDIO("Codex"),
    CREATE("Create"),
    FORGE("AI Forge"),
    EXPANDER("Canon Expander"),
    ARCHITECT("Architect"),
    CANON_GRAPH("Trace"),
    SIMULATOR("Test lab"),
    SETTINGS("Settings");

    companion object {
        val primaryStations: List<MainWorkspaceTab> = listOf(
            DESK,
            STUDIO,
            FORGE,
            ARCHITECT,
            CANON_GRAPH
        )
    }
}

enum class StudioSubMode(val label: String) {
    LOREBOOK_ENTRIES("Entries"),
    CHARACTER_CARDS("Cards")
}

data class PreparedUniversalExport(
    val source: UniverseProject,
    val result: UniversalExportResult
) {
    fun matches(project: UniverseProject?): Boolean =
        project != null && source.id == project.id &&
            source.revision == project.revision && source.lorebook == project.lorebook
}

data class AuditReport(
    val project: UniverseProject,
    val runtime: AuditRuntimeProfile,
    val providerId: String,
    val issues: List<CanonIssue>,
    val failedBatches: Set<Int>,
    val summary: String
)

data class LoreMasterUiState(
    val projects: List<UniverseProject> = emptyList(),
    val activeProjectId: String = "",
    val activeTab: MainWorkspaceTab = MainWorkspaceTab.DESK,
    val tabBackStack: List<MainWorkspaceTab> = emptyList(),
    val isDarkTheme: Boolean = true,
    val hasEmergencyBackup: Boolean = false,
    val studioSubMode: StudioSubMode = StudioSubMode.LOREBOOK_ENTRIES,
    val selectedEntryUid: Int? = null,
    val selectedCardId: String? = null,
    // Master-Detail Full-Screen Editor Navigation & Worlds Home Launchpad
    val showWorldsHome: Boolean = true,
    val isEditingEntryFullScreen: Boolean = false,
    val isEditingCardFullScreen: Boolean = false,
    val multiSelectedEntryUids: Set<Int> = emptySet(),
    val searchQuery: String = "",
    val selectedGroupFilter: String = "ALL",
    val selectedDreamWeaverBook: DreamWeaverBook = DreamWeaverBook.ALL,
    // Naming & Visual Organization Toggles + Native Lumiverse Sort & Filter
    val enableColorCards: Boolean = true,
    val selectedCategoryFilter: LoreCategoryTag? = null,
    val lorebookSortOption: LorebookSortOption = LorebookSortOption.CATEGORY_AND_PRIORITY,
    val lorebookStatusFilter: LorebookStatusFilter = LorebookStatusFilter.ALL,
    val studioEntryViewMode: String = "CARDS", // "CARDS", "COMPACT", or "DETAILED"
    val codexDensity: String = "DETAILED",     // "DETAILED", "DENSE", or "COMPACT" (persisted U05)
    // Semantic / Keyword Blind-Spot Tester
    val blindSpotSuggestions: Map<Int, List<String>> = emptyMap(),
    // Chat History to Delta Lorebook Updater
    val chatHistoryDeltaInput: String = "Seraphina Vance reveals she is secretly allied with the Iron Syndicate and hands over the broken Obsidian Seal inside Hangar 18.",
    val chatHistoryDeltaSourceRef: String = "",
    val deltaProposals: List<DeltaLorebookProposal> = emptyList(),
    // Character Card Slim-Down Extractor Preview
    val lastCardSlimDownResult: CardSlimDownResult? = null,
    // Creation Wizard (Progressive Disclosure)
    val isCreationWizardOpen: Boolean = false,
    val creationWizardConfig: CreationWizardConfig = CreationWizardConfig(),
    // AI / Mock Mode, Connection Profiles & Live Reasoning Telemetry
    val useMockAiMode: Boolean = false,
    val connectionProfiles: List<ConnectionProfile> = emptyList(),
    val activeProfileId: String = "builtin-gemini-default",
    val isConnectionDialogOpen: Boolean = false,
    val connectionTestStatus: String? = null,
    val fetchedProviderModels: List<RemoteModelInfo> = emptyList(),
    val isFetchingModels: Boolean = false,
    val selectedNanoGptFilter: NanoGptModelFilter = NanoGptModelFilter.SUBSCRIPTION_ONLY,
    val modelFetchStatusMessage: String? = null,
    val reasoningTelemetry: AiReasoningTelemetry = AiReasoningTelemetry(),
    val aiTaskProgress: AiTaskProgress? = null,
    val isFullReasoningConsoleOpen: Boolean = false,
    val isBusy: Boolean = false,
    val busyStepLabel: String = "",
    val statusBannerMessage: String? = null,
    val errorBannerMessage: String? = null,
    // Entry AI Enhancement Diff Preview
    val pendingEnhancedEntry: STEntry? = null,
    // 4-Stage Hybrid Forge State (0 = Seed & DNA, 1 = Blueprint, 2 = Batch Forge, 3 = Audit & Compile)
    val forgeStage: Int = 0,
    val rawIdeaInput: String = "",
    val premiseHistory: List<PremiseSnapshot> = emptyList(),
    val generatedSeedMarkdown: String = "",
    val forgeProgressFraction: Float = 0f,
    // PRD §8 Existing Lorebook Expander State
    val canonProfile: CanonProfile? = null,
    // Cross-Ref & Canon Auditor computed state
    val crossRefMentions: List<CrossRefMention> = emptyList(),
    val canonIssues: List<CanonIssue> = emptyList(),
    val recursionAlerts: List<RecursionLinterAlert> = emptyList(),
    val auditReport: AuditReport? = null,
    val organizationReview: OrganizationReview? = null,
    val auditProfile: AuditRuntimeProfile = AuditRuntimeProfile.SILLYTAVERN,
    val auditIncludeStyleChecks: Boolean = false,
    val auditBatchCountOverride: Int = 0, // 0 = Auto, 1..12 = Manual batch count
    val auditBookHealth: AuditBookHealthSummary? = null,
    val dismissedAuditKeys: Set<String> = emptySet(),
    val canUndoAuditFix: Boolean = false,
    val lastAuditActionLabel: String? = null,
    // Activation Simulator & Multi-Turn Sandbox state
    val simulatorInput: String = "Seraphina Vance steps into the Sunken Ward carrying a contraband chime as the Eclipse Bell tolls.",
    val simulatorMaxDepth: Int = 3,
    val simulationResult: SimulationResult? = null,
    val multiTurnSimulatorHistory: List<SimulatorTurn> = listOf(
        SimulatorTurn(turnNumber = 1, role = "user", content = "Seraphina Vance steps into the Sunken Ward carrying a contraband chime as the Eclipse Bell tolls."),
        SimulatorTurn(turnNumber = 2, role = "assistant", content = "The shadows lengthen against the basalt walls as an inquisitor patrol turns the corner.")
    ),
    val multiTurnSimulationResult: MultiTurnSimulationResult? = null,
    val preparedUniversalExport: PreparedUniversalExport? = null,
    // Live Architect Co-Pilot Sheet & Custom Prompt Studio
    val isArchitectOpen: Boolean = false,
    val architectPromptSettings: ArchitectPromptSettings = ArchitectPromptSettings(),
    val architectMessages: List<ArchitectMessage> = listOf(
        ArchitectMessage(
            isUser = false,
            text = "Ready on your world. Ask a question, tap ✦ (or type /) for quick commands, or open ⚙ to customize prompts and text size."
        )
    ),
    // Undo / Redo availability
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val reviewReceipts: List<ProjectReviewReceipt> = emptyList(),
    val worldCheckpoints: List<WorldCheckpoint> = emptyList(),
    val pendingSmartImport: PendingSmartImportPreview? = null,
    val exportHistory: List<ExportHistoryRecord> = emptyList(),
    val stagedBatchExports: List<StagedBatchExportItem> = emptyList(),
    val proposalQueue: List<QueuedProposalItem> = emptyList(),
    val pendingTimelineSuggestions: List<CanonTimelineEvent> = emptyList(),
    // Test Lab saved regression tests & Prompt Inspector
    val simulatorSeed: Long = 0L,
    val savedActivationTests: List<SavedActivationTestCase> = emptyList(),
    val activationTestResults: Map<String, ActivationTestRunResult> = emptyMap(),
    val inspectedPromptTrace: PromptAssemblyTrace? = null,
    // Draft World Overview
    val worldOverviewDraft: WorldOverviewDraft? = null,
    val isDraftingWorldOverview: Boolean = false,
    // World Architect Scope & Context Preview
    val architectScope: ArchitectContextScope = ArchitectContextScope.WORLD_INDEX,
    // Codex Smart Collections & Saved Searches
    val activeSmartCollection: SmartCollectionKind? = null,
    val savedCodexSearches: List<SavedCodexSearch> = emptyList(),
    // Writing Studio selection/prose editing
    val pendingWritingEdit: WritingSelectionEdit? = null,
    val isRunningWritingStudio: Boolean = false
) {
    val activeProject: UniverseProject?
        get() = projects.find { it.id == activeProjectId }
            ?: if (!showWorldsHome) projects.firstOrNull() else null

    val activeEntry: STEntry?
        get() = activeProject?.lorebook?.entries?.find { it.uid == selectedEntryUid }
            ?: activeProject?.lorebook?.entries?.firstOrNull()

    val activeCard: CharacterCardV2?
        get() = activeProject?.characterCards?.find { it.id == selectedCardId }
            ?: activeProject?.characterCards?.firstOrNull()

    val activeConnectionProfile: ConnectionProfile
        get() = connectionProfiles.find { it.id == activeProfileId }
            ?: connectionProfiles.firstOrNull()
            ?: ConnectionProfile()
}

private data class AuditScanResults(
    val mentions: List<CrossRefMention>,
    val issues: List<CanonIssue>,
    val alerts: List<RecursionLinterAlert>,
    val sim: SimulationResult,
    val bookHealth: AuditBookHealthSummary
)

class LoreMasterViewModel(application: Application) : AndroidViewModel(application) {

    private val database = UniverseDatabase.getInstance(application)
    private val repository = UniverseRepository(database.universeDao())
    private val reviewReceiptRepository = ReviewReceiptRepository(database.reviewReceiptDao())
    private val saveCoordinator = ProjectSaveCoordinator(
        application,
        repository,
        viewModelScope
    )
    private val assetRepository = AssetRepository(application)
    private val worldCheckpointStore = WorldCheckpointStore(File(application.filesDir, "world_checkpoints"))
    private val documentExportStore = DocumentExportStore(application.cacheDir.resolve("document-exports"))
    private val prefs = application.getSharedPreferences("loremaster_profiles_prefs", Context.MODE_PRIVATE)
    private val credentialVault = ByokCredentialVault.createAndroid(application)

    private val _uiState = MutableStateFlow(LoreMasterUiState())
    val uiState: StateFlow<LoreMasterUiState> = _uiState.asStateFlow()

    private var recoveryJob: Job? = null
    private var reviewReceiptsJob: Job? = null
    private var tableReadAiJob: Job? = null
    private var lorebookTableReadAiJob: Job? = null
    private var worldOverviewAiJob: Job? = null
    private var writingStudioJob: Job? = null
    private val undoStack = ArrayDeque<UniverseProject>()
    private val redoStack = ArrayDeque<UniverseProject>()
    private val auditUndoStack = ArrayDeque<Pair<UniverseProject, String>>()

    private var activeAiJob: Job? = null
    private var debouncedSaveJob: Job? = null
    private var debouncedAuditJob: Job? = null
    @Volatile
    private var lastLocalMutationEpochMs: Long = 0L
    @Volatile
    private var lastAnalyzedProjectKey: String? = null

    init {
        viewModelScope.launch {
            _uiState.map { it.activeProject?.id }.distinctUntilChanged().collect { worldId ->
                observeReviewReceiptsForWorld(worldId)
            }
        }
        val savedDarkTheme = prefs.getBoolean("is_dark_theme", true)
        val savedAuditProfileName = prefs.getString("audit_runtime_profile", AuditRuntimeProfile.SILLYTAVERN.name)
            ?: AuditRuntimeProfile.SILLYTAVERN.name
        val savedAuditProfile = runCatching { AuditRuntimeProfile.valueOf(savedAuditProfileName) }
            .getOrDefault(AuditRuntimeProfile.SILLYTAVERN)
        val savedAuditStyleChecks = prefs.getBoolean("audit_include_style_checks", false)
        val savedAuditBatchCount = prefs.getInt("audit_batch_count_override", 0).coerceIn(0, 12)
        _uiState.update {
            it.copy(
                auditProfile = savedAuditProfile,
                auditIncludeStyleChecks = savedAuditStyleChecks,
                auditBatchCountOverride = savedAuditBatchCount
            )
        }
        val savedDensity = prefs.getString("codex_density", "DETAILED") ?: "DETAILED"
        val savedPresetName = prefs.getString("architect_persona_preset_v2", ArchitectPersonaPreset.WORLDBUILDER_ENGINEER.name)
            ?: ArchitectPersonaPreset.WORLDBUILDER_ENGINEER.name
        val savedPreset = runCatching { ArchitectPersonaPreset.valueOf(savedPresetName) }
            .getOrDefault(ArchitectPersonaPreset.WORLDBUILDER_ENGINEER)
        val savedPersonaPrompt = prefs.getString("architect_persona_prompt_v2", null)
            ?: savedPreset.defaultPersonaPrompt
        val savedSysInstructions = prefs.getString("architect_system_instructions_v2", null)
            ?: DEFAULT_ARCHITECT_SYSTEM_INSTRUCTIONS.trimIndent()
        val savedPrefillText = prefs.getString("architect_prefill_text", "") ?: ""
        val savedPlacementName = prefs.getString("architect_prefill_placement", ArchitectPrefillPlacement.END_OF_SYSTEM.name)
            ?: ArchitectPrefillPlacement.END_OF_SYSTEM.name
        val savedPlacement = runCatching { ArchitectPrefillPlacement.valueOf(savedPlacementName) }
            .getOrDefault(ArchitectPrefillPlacement.END_OF_SYSTEM)
        val savedPersonaTemplates = deserializeSavedPromptTemplates(
            prefs.getString("architect_saved_persona_templates_json", null),
            "PERSONA",
            DEFAULT_SAVED_PERSONA_TEMPLATES
        )
        val savedSystemTemplates = deserializeSavedPromptTemplates(
            prefs.getString("architect_saved_system_templates_json", null),
            "SYSTEM",
            DEFAULT_SAVED_SYSTEM_TEMPLATES
        )
        val savedSeedReaderPrompt = prefs.getString("stage_prompt_seed_reader", null)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_SEED_READER_SYSTEM_PROMPT.trimIndent()
        val savedBlueprintArchitectPrompt = prefs.getString("stage_prompt_blueprint_architect", null)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_BLUEPRINT_ARCHITECT_SYSTEM_PROMPT.trimIndent()
        val savedBatchForgerPrompt = prefs.getString("stage_prompt_batch_forger", null)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_BATCH_FORGER_SYSTEM_PROMPT.trimIndent()
        val savedAiAuditorPrompt = prefs.getString("stage_prompt_ai_auditor", null)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_AI_AUDITOR_SYSTEM_PROMPT.trimIndent()
        val savedCanonExpanderPrompt = prefs.getString("stage_prompt_canon_expander", null)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_CANON_EXPANDER_SYSTEM_PROMPT.trimIndent()
        val savedFontSizeScale = prefs.getFloat("architect_font_size_scale", 1.08f)
        val savedStartCollapsed = prefs.getBoolean("architect_start_reasoning_collapsed", true)
        val savedAutoFollow = prefs.getBoolean("architect_auto_follow_reasoning", true)
        val savedKeepAwake = prefs.getBoolean("architect_keep_screen_awake_ai", true)
        val savedCustomQuickPrompts = deserializeCustomQuickPrompts(
            prefs.getString("architect_custom_quick_prompts_json", null)
        )
        val loadedPromptSettings = ArchitectPromptSettings(
            personaPreset = savedPreset,
            personaPrompt = savedPersonaPrompt,
            systemPromptInstructions = savedSysInstructions,
            prefillText = savedPrefillText,
            prefillPlacement = savedPlacement,
            fontSizeScale = savedFontSizeScale,
            reasoningFontSizeScale = savedFontSizeScale,
            startReasoningCollapsed = savedStartCollapsed,
            autoFollowReasoning = savedAutoFollow,
            keepScreenAwakeDuringAi = savedKeepAwake,
            customQuickPrompts = savedCustomQuickPrompts,
            seedReaderPrompt = savedSeedReaderPrompt,
            blueprintArchitectPrompt = savedBlueprintArchitectPrompt,
            batchForgerPrompt = savedBatchForgerPrompt,
            aiAuditorPrompt = savedAiAuditorPrompt,
            canonExpanderPrompt = savedCanonExpanderPrompt,
            savedPersonaTemplates = savedPersonaTemplates,
            savedSystemTemplates = savedSystemTemplates
        )
        GeminiLoreService.activePromptSettings = loadedPromptSettings
        _uiState.update {
            it.copy(
                isDarkTheme = savedDarkTheme,
                codexDensity = savedDensity,
                enableColorCards = savedDensity != "COMPACT",
                studioEntryViewMode = if (savedDensity == "COMPACT") "COMPACT" else "CARDS",
                architectPromptSettings = loadedPromptSettings
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val pendingSnapshots = saveCoordinator.loadPendingEmergencySnapshots()
            if (pendingSnapshots.isNotEmpty()) {
                _uiState.update { it.copy(hasEmergencyBackup = true) }
            }
        }
        loadSavedConnectionProfiles()

        // Forward live reasoning telemetry from GeminiLoreService to UI state
        viewModelScope.launch {
            GeminiLoreService.reasoningTelemetry.collect { telemetry ->
                _uiState.update { it.copy(reasoningTelemetry = telemetry) }
            }
        }

        viewModelScope.launch {
            repository.ensureSeededIfEmpty()
            repository.allProjectsFlow.collect { loadedProjects ->
                if (loadedProjects.isNotEmpty()) {
                    val elapsedSinceLocalEdit = System.currentTimeMillis() - lastLocalMutationEpochMs
                    _uiState.update { current ->
                        // If the user is actively typing or dragging a slider (< 600ms ago) and projects are already loaded,
                        // preserve the in-memory activeProject so asynchronous SQLite emissions never scramble characters!
                        val inMemoryActive = current.projects.find { it.id == current.activeProjectId }
                        val mergedProjects = if (inMemoryActive != null) {
                            loadedProjects.map { dbProj ->
                                if (dbProj.id == inMemoryActive.id &&
                                    (elapsedSinceLocalEdit < 2000L || inMemoryActive.revision >= dbProj.revision)
                                ) {
                                    inMemoryActive
                                } else {
                                    dbProj
                                }
                            }
                        } else {
                            loadedProjects
                        }
                        val savedCustomModules = deserializeCustomModules(prefs.getString("global_custom_forge_modules_json", null))
                        val projectsWithCustomModules = if (savedCustomModules.isNotEmpty()) {
                            mergedProjects.map { proj ->
                                if (proj.forgeConfig.customModules.isEmpty()) {
                                    proj.copy(forgeConfig = proj.forgeConfig.copy(customModules = savedCustomModules))
                                } else proj
                            }
                        } else {
                            mergedProjects
                        }
                        val explicitActive = projectsWithCustomModules.find { it.id == current.activeProjectId }
                        val resolvedActive = explicitActive ?: if (!current.showWorldsHome) projectsWithCustomModules.firstOrNull() else null
                        if (resolvedActive == null) {
                            current.copy(
                                projects = projectsWithCustomModules,
                                canUndo = undoStack.isNotEmpty(),
                                canRedo = redoStack.isNotEmpty()
                            )
                        } else {
                            val selEntryUid = current.selectedEntryUid?.takeIf { uid -> resolvedActive.lorebook.entries.any { it.uid == uid } }
                                ?: resolvedActive.lorebook.entries.firstOrNull()?.uid
                            val selCardId = current.selectedCardId?.takeIf { cid -> resolvedActive.characterCards.any { it.id == cid } }
                                ?: resolvedActive.characterCards.firstOrNull()?.id
                            val initialArchitectMessages = if (current.projects.isEmpty()) {
                                loadWorldArchitectHistory(resolvedActive.id)
                            } else {
                                current.architectMessages
                            }
                            current.copy(
                                projects = projectsWithCustomModules,
                                activeProjectId = resolvedActive.id,
                                selectedEntryUid = selEntryUid,
                                selectedCardId = selCardId,
                                architectMessages = initialArchitectMessages,
                                canUndo = undoStack.isNotEmpty(),
                                canRedo = redoStack.isNotEmpty()
                            )
                        }
                    }
                    // Schedule background analysis strictly off the main thread when the active project changed
                    val activeAfterUpdate = _uiState.value.activeProject
                    if (activeAfterUpdate != null) {
                        scheduleBackgroundAnalysis(activeAfterUpdate, delayMs = 250L, force = false)
                    }
                }
            }
        }
    }

    private fun scheduleBackgroundAnalysis(
        project: UniverseProject,
        delayMs: Long = 400L,
        force: Boolean = false
    ) {
        val profile = _uiState.value.auditProfile
        val includeStyle = _uiState.value.auditIncludeStyleChecks
        val analysisKey = "${project.id}_${project.revision}_${project.lorebook.entries.size}_${project.characterCards.size}_${profile.name}_$includeStyle"
        if (!force && lastAnalyzedProjectKey == analysisKey) return

        debouncedAuditJob?.cancel()
        debouncedAuditJob = viewModelScope.launch {
            if (delayMs > 0L) {
                delay(delayMs)
            }
            val currentSimInput = _uiState.value.simulatorInput
            val currentSimDepth = _uiState.value.simulatorMaxDepth
            val options = AuditOptions(profile = profile, includeStyleChecks = includeStyle)
            val results = withContext(Dispatchers.Default) {
                val m = CrossRefAndAuditEngine.scanCrossReferences(project)
                val i = CrossRefAndAuditEngine.runCanonAudit(project, options)
                val r = RecursionLinterEngine.auditRecursionAlerts(project, profile)
                val s = ActivationSimulatorEngine.simulateActivation(
                    project,
                    currentSimInput,
                    currentSimDepth
                )
                val h = CrossRefAndAuditEngine.evaluateBookHealth(project, options)
                AuditScanResults(m, i, r, s, h)
            }
            lastAnalyzedProjectKey = analysisKey
            _uiState.update { current ->
                if (current.activeProjectId != project.id) return@update current
                current.copy(
                    crossRefMentions = results.mentions,
                    canonIssues = results.issues,
                    recursionAlerts = results.alerts,
                    simulationResult = results.sim,
                    auditBookHealth = results.bookHealth
                )
            }
        }
    }

    /**
     * Synchronously updates `_uiState` on the main thread for zero-latency typing, slider dragging,
     * and chip selection, then persists to Room in the background with debouncing.
     */
    private fun commitProjectMutation(
        mutated: UniverseProject,
        toastMessage: String? = null,
        recordUndo: Boolean = true,
        immediatePersist: Boolean = false
    ): Pair<Long, Job>? {
        if (saveCoordinator.isBlocked(mutated.id)) return null
        lastLocalMutationEpochMs = System.currentTimeMillis()
        val previousRevision = _uiState.value.projects.firstOrNull { it.id == mutated.id }?.revision
        val nextRevision = maxOf(previousRevision ?: 0L, mutated.revision) + 1L
        val versionedProject = mutated.copy(
            updatedAt = System.currentTimeMillis(),
            revision = nextRevision
        )
        val currentActive = _uiState.value.activeProject
        if (recordUndo && currentActive?.id == mutated.id) {
            if (undoStack.size >= 12) undoStack.removeFirst()
            undoStack.addLast(currentActive)
            redoStack.clear()
        }

        // 1. Synchronous in-memory state update so UI never drops keystrokes or slider/chip selections
        _uiState.update { current ->
            val exists = current.projects.any { it.id == versionedProject.id }
            val updatedProjects = if (exists) {
                current.projects.map { if (it.id == versionedProject.id) versionedProject else it }
            } else {
                listOf(versionedProject) + current.projects
            }
            current.copy(
                projects = updatedProjects,
                statusBannerMessage = toastMessage ?: current.statusBannerMessage,
                errorBannerMessage = if (toastMessage != null) null else current.errorBannerMessage,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }

        // 2. Coordinated background Room write + Multi-World Emergency Cache (F-15)
        val saveJob = saveCoordinator.scheduleSave(
            project = versionedProject,
            revision = nextRevision,
            immediate = immediatePersist
        ) ?: return null

        // 3. Debounced Cross-Ref, Canon Audit, Recursion & Simulation refresh on background dispatcher
        scheduleBackgroundAnalysis(versionedProject, delayMs = 450L, force = true)
        return nextRevision to saveJob
    }

    fun setFullReasoningConsoleOpen(open: Boolean) {
        _uiState.update { it.copy(isFullReasoningConsoleOpen = open) }
    }

    /**
     * Cancels any active AI generation immediately when the user clicks Stop & Save / Cancel,
     * preserving checkpoint progress when available so the user can resume later.
     */
    fun cancelActiveGeneration() {
        val currentProgress = _uiState.value.aiTaskProgress
        activeAiJob?.cancel()
        activeAiJob = null
        writingStudioJob?.cancel()
        writingStudioJob = null
        worldOverviewAiJob?.cancel()
        worldOverviewAiJob = null
        tableReadAiJob?.cancel()
        tableReadAiJob = null
        lorebookTableReadAiJob?.cancel()
        lorebookTableReadAiJob = null
        stopBackgroundAiTask()
        GeminiLoreService.endTelemetry()
        val pausedProgress = currentProgress?.takeIf { it.canResume || it.taskKey == "AUDIT" || it.taskKey == "ORG" }?.copy(
            isPaused = true,
            canResume = true,
            phaseSteps = currentProgress.phaseSteps.map { it.copy(active = false) }
        )
        _uiState.update {
            it.copy(
                isBusy = false,
                isRunningWritingStudio = false,
                isDraftingWorldOverview = false,
                busyStepLabel = "",
                aiTaskProgress = pausedProgress,
                statusBannerMessage = if (pausedProgress != null) {
                    "Paused & saved progress. Tap Resume anytime to continue."
                } else {
                    "AI generation cancelled by user."
                }
            )
        }
    }

    fun resumeSavedAiCheckpoint() {
        val progress = _uiState.value.aiTaskProgress ?: return
        when (progress.taskKey) {
            "AUDIT" -> runAiDeepAuditScan(retryFailed = true)
            "ORG" -> suggestOrganization()
            else -> _uiState.update { it.copy(aiTaskProgress = null) }
        }
    }

    fun applyAuditAiFixDraft(draft: AuditAiFixDraft) {
        val active = _uiState.value.activeProject ?: return
        val entry = active.lorebook.entries.find { it.uid == draft.entryUid } ?: return
        val updatedEntry = entry.copy(
            content = draft.revisedContent ?: entry.content,
            key = draft.revisedKeys ?: entry.key
        )
        if (updatedEntry == entry) {
            _uiState.update { it.copy(statusBannerMessage = "No changes to apply for #${entry.uid}.") }
            return
        }
        val updatedProject = active.copy(
            lorebook = active.lorebook.copy(
                entries = active.lorebook.entries.map { if (it.uid == entry.uid) updatedEntry else it }
            )
        )
        val label = "AI Fix on #${entry.uid} ${entry.comment}"
        val save = commitProjectMutation(updatedProject, "Applied $label (Undo available)", immediatePersist = true)
        if (save != null) {
            pushAuditUndoSnapshot(active, label)
            recordCommitReceiptWhenConfirmed(
                worldId = active.id,
                baseRevision = active.revision,
                save = save,
                origin = ReviewOrigin.AUDIT,
                summary = label,
                targetIds = listOf(entry.uid.toString()),
                itemCount = 1
            )
            val diffText = buildString {
                if (draft.revisedKeys != null) {
                    appendLine("Keys: ${draft.originalKeys.joinToString(", ")} → ${draft.revisedKeys.joinToString(", ")}")
                }
                if (draft.revisedContent != null) {
                    appendLine("Before: ${draft.originalContent.take(180).replace("\n", " ")}")
                    append("After: ${draft.revisedContent.take(180).replace("\n", " ")}")
                }
            }
            recordAiActionInArchitectHistory(
                projectId = active.id,
                actionTitle = "Applied Audit AI Fix · #${entry.uid}",
                responseSummary = draft.explanation,
                reasoningText = draft.reasoningText,
                diffSummary = diffText
            )
        }
    }

    // --- Connection Profiles (BYOK for OpenRouter, NanoGPT, Google AI Studio, Custom OpenAI) ---
    private fun defaultConnectionProfiles(): List<ConnectionProfile> = listOf(
        ConnectionProfile(
            id = "builtin-gemini-default",
            name = "Built-in Gemini 2.5 Flash",
            providerType = AiProviderType.BUILT_IN_GEMINI,
            baseUrl = "",
            apiKey = "",
            modelId = "gemini-3.8-flash",
            temperature = 0.75f,
            maxTokens = 4096,
            includeReasoning = true
        ),
        ConnectionProfile(
            id = "openrouter-preset",
            name = "OpenRouter (Claude / DeepSeek R1)",
            providerType = AiProviderType.OPENROUTER,
            baseUrl = AiProviderType.OPENROUTER.defaultBaseUrl,
            apiKey = "",
            modelId = "deepseek/deepseek-r1",
            temperature = 0.7f,
            maxTokens = 16384,
            includeReasoning = true
        ),
        ConnectionProfile(
            id = "nanogpt-preset",
            name = "NanoGPT (BYOK All-Models)",
            providerType = AiProviderType.NANOGPT,
            baseUrl = AiProviderType.NANOGPT.defaultBaseUrl,
            apiKey = "",
            modelId = "deepseek-r1",
            temperature = 0.75f,
            maxTokens = 16384,
            includeReasoning = true
        ),
        ConnectionProfile(
            id = "aistudio-preset",
            name = "Google AI Studio (Direct Key)",
            providerType = AiProviderType.GOOGLE_AI_STUDIO,
            baseUrl = AiProviderType.GOOGLE_AI_STUDIO.defaultBaseUrl,
            apiKey = "",
            modelId = "gemini-2.5-pro",
            temperature = 0.7f,
            maxTokens = 8192,
            includeReasoning = true
        )
    )

    private fun loadSavedConnectionProfiles() {
        val rawJson = prefs.getString("profiles_json", null)
        val savedActiveId = prefs.getString("active_profile_id", "builtin-gemini-default") ?: "builtin-gemini-default"
        val loaded = mutableListOf<ConnectionProfile>()
        var hadLegacyPlaintextKey = false
        var allLegacyMigrated = true
        if (!rawJson.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(rawJson)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "profile-$i")
                    val pType = runCatching {
                        AiProviderType.valueOf(o.optString("providerType", AiProviderType.BUILT_IN_GEMINI.name))
                    }.getOrDefault(AiProviderType.BUILT_IN_GEMINI)
                    val sessionOnly = o.optBoolean("sessionOnlyApiKey", false)
                    val legacyKey = o.optString("apiKey", "")
                    if (legacyKey.isNotBlank()) {
                        hadLegacyPlaintextKey = true
                        if (!sessionOnly && !credentialVault.migrateLegacyPlaintextKey(id, legacyKey)) {
                            allLegacyMigrated = false
                        }
                    }
                    val resolvedKey = credentialVault.readKey(id).ifBlank { legacyKey }
                    loaded.add(
                        ConnectionProfile(
                            id = id,
                            name = o.optString("name", pType.label),
                            providerType = pType,
                            baseUrl = o.optString("baseUrl", pType.defaultBaseUrl),
                            apiKey = resolvedKey,
                            modelId = o.optString("modelId", pType.defaultModel),
                            temperature = o.optDouble("temperature", 0.75).toFloat(),
                            maxTokens = o.optInt("maxTokens", 65536),
                            includeReasoning = o.optBoolean("includeReasoning", true),
                            sessionOnlyApiKey = sessionOnly,
                            useAutoMaxTokens = o.optBoolean("useAutoMaxTokens", true),
                            isReasoningOverride = if (o.has("isReasoningOverride") && !o.isNull("isReasoningOverride")) o.optBoolean("isReasoningOverride") else null
                        )
                    )
                }
            }
        }
        val finalProfiles = if (loaded.isEmpty()) defaultConnectionProfiles() else loaded
        val rawActive = finalProfiles.find { it.id == savedActiveId } ?: finalProfiles.first()
        val activeProf = if (rawActive.providerType == AiProviderType.BUILT_IN_GEMINI && !isFirebaseAvailable()) {
            // Standalone APK without Firebase: automatically prefer a configured BYOK profile or NanoGPT preset
            finalProfiles.firstOrNull { it.providerType != AiProviderType.BUILT_IN_GEMINI && it.apiKey.isNotBlank() }
                ?: finalProfiles.firstOrNull { it.providerType == AiProviderType.NANOGPT }
                ?: finalProfiles.firstOrNull { it.providerType != AiProviderType.BUILT_IN_GEMINI }
                ?: rawActive
        } else {
            rawActive
        }
        if (hadLegacyPlaintextKey && allLegacyMigrated) {
            persistConnectionProfiles(finalProfiles, activeProf.id)
        }
        GeminiLoreService.activeProfile = activeProf
        _uiState.update {
            it.copy(
                connectionProfiles = finalProfiles,
                activeProfileId = activeProf.id,
                errorBannerMessage = if (hadLegacyPlaintextKey && !allLegacyMigrated) {
                    "Android Keystore could not encrypt one or more saved keys — existing key kept recoverable for this session."
                } else it.errorBannerMessage
            )
        }
    }

    private fun persistConnectionProfiles(profiles: List<ConnectionProfile>, activeId: String) {
        val arr = JSONArray()
        profiles.forEach { p ->
            val savedOk = credentialVault.saveKey(p.id, p.apiKey, p.sessionOnlyApiKey)
            val fallbackLegacy = if (!savedOk && !p.sessionOnlyApiKey) p.apiKey else ""
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("providerType", p.providerType.name)
                    put("baseUrl", p.baseUrl)
                    put("apiKey", fallbackLegacy)
                    put("modelId", p.modelId)
                    put("temperature", p.temperature.toDouble())
                    put("maxTokens", p.maxTokens)
                    put("includeReasoning", p.includeReasoning)
                    put("sessionOnlyApiKey", p.sessionOnlyApiKey)
                    put("useAutoMaxTokens", p.useAutoMaxTokens)
                    if (p.isReasoningOverride != null) put("isReasoningOverride", p.isReasoningOverride)
                }
            )
        }
        prefs.edit()
            .putString("profiles_json", arr.toString())
            .putString("active_profile_id", activeId)
            .apply()
    }

    fun setConnectionDialogOpen(open: Boolean) {
        _uiState.update { it.copy(isConnectionDialogOpen = open, connectionTestStatus = null) }
    }

    fun selectConnectionProfile(profileId: String) {
        val profiles = _uiState.value.connectionProfiles
        val chosen = profiles.find { it.id == profileId } ?: return
        GeminiLoreService.activeProfile = chosen
        persistConnectionProfiles(profiles, chosen.id)
        _uiState.update {
            it.copy(
                activeProfileId = chosen.id,
                useMockAiMode = false,
                statusBannerMessage = "Switched AI Profile to '${chosen.name}' (${chosen.modelId.ifBlank { chosen.providerType.defaultModel }})"
            )
        }
    }

    fun saveConnectionProfile(profile: ConnectionProfile) {
        val current = _uiState.value.connectionProfiles.toMutableList()
        val idx = current.indexOfFirst { it.id == profile.id }
        if (idx >= 0) {
            current[idx] = profile
        } else {
            current.add(profile)
        }
        GeminiLoreService.activeProfile = profile
        persistConnectionProfiles(current, profile.id)
        _uiState.update {
            it.copy(
                connectionProfiles = current,
                activeProfileId = profile.id,
                useMockAiMode = false,
                statusBannerMessage = "Saved & activated profile '${profile.name}'"
            )
        }
    }

    fun deleteConnectionProfile(profileId: String) {
        if (profileId == "builtin-gemini-default") {
            _uiState.update { it.copy(errorBannerMessage = "Cannot delete the default Built-in Gemini profile.") }
            return
        }
        val remaining = _uiState.value.connectionProfiles.filterNot { it.id == profileId }
            .ifEmpty { defaultConnectionProfiles() }
        credentialVault.deleteKey(profileId)
        val nextActive = remaining.first()
        GeminiLoreService.activeProfile = nextActive
        persistConnectionProfiles(remaining, nextActive.id)
        _uiState.update {
            it.copy(
                connectionProfiles = remaining,
                activeProfileId = nextActive.id,
                statusBannerMessage = "Deleted connection profile"
            )
        }
    }

    fun testConnectionProfile(profile: ConnectionProfile) {
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyStepLabel = "Testing ${profile.name}...",
                    connectionTestStatus = "Testing connection to ${profile.providerType.label}..."
                )
            }
            val res = GeminiLoreService.testConnectionProfile(profile)
            res.fold(
                onSuccess = { msg ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            connectionTestStatus = "✅ $msg"
                        )
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) return@fold
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            connectionTestStatus = "❌ ${err.localizedMessage ?: "Connection failed"}"
                        )
                    }
                }
            )
        }
    }

    fun setNanoGptModelFilter(profile: ConnectionProfile, filter: NanoGptModelFilter) {
        _uiState.update { it.copy(selectedNanoGptFilter = filter) }
        fetchProviderModels(profile = profile, filter = filter)
    }

    fun fetchProviderModels(
        profile: ConnectionProfile,
        filter: NanoGptModelFilter = _uiState.value.selectedNanoGptFilter
    ) {
        viewModelScope.launch {
            val filterLabel = if (profile.providerType == AiProviderType.NANOGPT) {
                " (${filter.label})"
            } else {
                ""
            }
            _uiState.update {
                it.copy(
                    isFetchingModels = true,
                    selectedNanoGptFilter = filter,
                    modelFetchStatusMessage = "Pulling models from ${profile.providerType.label}$filterLabel..."
                )
            }
            val res = GeminiLoreService.fetchProviderModels(
                profile = profile,
                nanoGptFilter = filter
            )
            res.fold(
                onSuccess = { models ->
                    val subCount = models.count { it.isSubscriptionIncluded }
                    val summaryMsg = if (profile.providerType == AiProviderType.NANOGPT) {
                        when (filter) {
                            NanoGptModelFilter.SUBSCRIPTION_ONLY ->
                                "Pulled ${models.size} NanoGPT subscription-included models."
                            NanoGptModelFilter.ALL_MODELS ->
                                "Pulled ${models.size} NanoGPT models ($subCount included in subscription)."
                            NanoGptModelFilter.PERSONALIZED ->
                                "Pulled ${models.size} dashboard-visible NanoGPT models ($subCount subscription)."
                            NanoGptModelFilter.PAID_ONLY ->
                                "Pulled ${models.size} paid-only NanoGPT models."
                        }
                    } else {
                        "Pulled ${models.size} models from ${profile.providerType.label}."
                    }
                    _uiState.update {
                        it.copy(
                            isFetchingModels = false,
                            fetchedProviderModels = models,
                            modelFetchStatusMessage = summaryMsg
                        )
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) return@fold
                    _uiState.update {
                        it.copy(
                            isFetchingModels = false,
                            modelFetchStatusMessage = "⚠️ Could not pull live models: ${err.localizedMessage ?: "Request failed"}"
                        )
                    }
                }
            )
        }
    }

    fun undo() {
        val current = _uiState.value.activeProject ?: return
        if (undoStack.isEmpty()) return
        val previous = undoStack.removeLast()
        redoStack.addLast(current)
        commitProjectMutation(previous, "Undid last change", recordUndo = false, immediatePersist = true)
    }

    fun redo() {
        val current = _uiState.value.activeProject ?: return
        if (redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        undoStack.addLast(current)
        commitProjectMutation(next, "Redid change", recordUndo = false, immediatePersist = true)
    }

    fun dismissBanners() {
        _uiState.update { it.copy(statusBannerMessage = null, errorBannerMessage = null) }
    }

    fun setMainTab(tab: MainWorkspaceTab) {
        _uiState.update {
            val nextBackStack = if (tab != it.activeTab) {
                (it.tabBackStack + it.activeTab).takeLast(20)
            } else {
                it.tabBackStack
            }
            it.copy(
                activeTab = tab,
                tabBackStack = nextBackStack,
                isEditingEntryFullScreen = false,
                isEditingCardFullScreen = false
            )
        }
    }

    fun navigateBackTab(): Boolean {
        val current = _uiState.value
        return when {
            current.tabBackStack.isNotEmpty() -> {
                val previous = current.tabBackStack.last()
                val remaining = current.tabBackStack.dropLast(1)
                _uiState.update {
                    it.copy(
                        activeTab = previous,
                        tabBackStack = remaining,
                        isEditingEntryFullScreen = false,
                        isEditingCardFullScreen = false
                    )
                }
                true
            }
            current.activeTab != MainWorkspaceTab.DESK -> {
                _uiState.update {
                    it.copy(
                        activeTab = MainWorkspaceTab.DESK,
                        isEditingEntryFullScreen = false,
                        isEditingCardFullScreen = false
                    )
                }
                true
            }
            else -> false
        }
    }

    fun setWorldsHomeOpen(open: Boolean) {
        _uiState.update { it.copy(showWorldsHome = open) }
    }

    fun openEntryFullScreenEditor(uid: Int) {
        _uiState.update {
            it.copy(
                selectedEntryUid = uid,
                isEditingEntryFullScreen = true,
                isEditingCardFullScreen = false,
                pendingEnhancedEntry = null
            )
        }
    }

    fun closeEntryFullScreenEditor() {
        _uiState.update { it.copy(isEditingEntryFullScreen = false) }
    }

    fun openCardFullScreenEditor(cardId: String) {
        _uiState.update {
            it.copy(
                selectedCardId = cardId,
                isEditingCardFullScreen = true,
                isEditingEntryFullScreen = false
            )
        }
    }

    fun closeCardFullScreenEditor() {
        _uiState.update { it.copy(isEditingCardFullScreen = false) }
    }

    fun setStudioSubMode(mode: StudioSubMode) {
        _uiState.update {
            it.copy(
                studioSubMode = mode,
                isEditingEntryFullScreen = false,
                isEditingCardFullScreen = false
            )
        }
    }

    fun toggleMockAiMode() {
        _uiState.update {
            val next = !it.useMockAiMode
            it.copy(
                useMockAiMode = next,
                statusBannerMessage = if (next) "Switched to Instant Offline Synthesis Mode" else "Switched to Live AI Mode (${it.activeConnectionProfile.name})"
            )
        }
    }

    fun toggleThemeMode() {
        val nextDark = !_uiState.value.isDarkTheme
        prefs.edit().putBoolean("is_dark_theme", nextDark).apply()
        _uiState.update {
            it.copy(
                isDarkTheme = nextDark,
                statusBannerMessage = if (nextDark) "Theme: Smoked Indigo & Porcelain (Dark)" else "Theme: Warm Archive Studio (Light)"
            )
        }
    }

    fun recoverEmergencyBackup() {
        if (recoveryJob?.isActive == true) return
        recoveryJob = viewModelScope.launch {
            try {
                val snapshots = saveCoordinator.loadPendingEmergencySnapshots()
                var recoveredCount = 0
                snapshots.forEach { snapshot ->
                    val (revision, saveJob) = commitProjectMutation(
                        snapshot,
                        recordUndo = false,
                        immediatePersist = true
                    ) ?: return@forEach
                    saveJob.join()
                    val durableRevision = saveCoordinator.saveStates.value[snapshot.id]?.durableRevision ?: 0L
                    if (durableRevision >= revision && !saveCoordinator.isBlocked(snapshot.id)) {
                        saveCoordinator.retireRecoveredSnapshot(snapshot)
                        recoveredCount++
                    }
                }
                val remaining = saveCoordinator.loadPendingEmergencySnapshots().isNotEmpty()
                _uiState.update {
                    it.copy(
                        hasEmergencyBackup = remaining,
                        statusBannerMessage = if (recoveredCount > 0) {
                            "Recovered $recoveredCount world snapshot(s)"
                        } else null,
                        errorBannerMessage = if (remaining) {
                            "Some snapshots are still available. Review save errors and try Restore again."
                        } else null
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { it.copy(errorBannerMessage = "Could not recover world snapshots: ${error.localizedMessage}") }
            }
        }
    }

    fun dismissEmergencyBackup() {
        if (recoveryJob?.isActive == true) return
        _uiState.update { it.copy(hasEmergencyBackup = false) }
    }

    fun setArchitectOpen(open: Boolean) {
        if (open) {
            _uiState.update { state ->
                val resolvedId = state.activeProjectId ?: state.projects.firstOrNull()?.id
                if (resolvedId == null) {
                    state.copy(errorBannerMessage = "Create or import a world first to open the Live Architect.")
                } else {
                    state.copy(
                        activeProjectId = resolvedId,
                        showWorldsHome = false,
                        activeTab = MainWorkspaceTab.ARCHITECT,
                        isArchitectOpen = true
                    )
                }
            }
        } else {
            _uiState.update { it.copy(isArchitectOpen = false) }
        }
    }

    // --- Universe Project Management ---
    fun selectProject(projectId: String) {
        undoStack.clear()
        redoStack.clear()
        val target = _uiState.value.projects.find { it.id == projectId } ?: return
        val worldArchitectMessages = loadWorldArchitectHistory(projectId)
        _uiState.update {
            it.copy(
                activeProjectId = projectId,
                showWorldsHome = false,
                isArchitectOpen = false,
                isEditingEntryFullScreen = false,
                isEditingCardFullScreen = false,
                selectedEntryUid = target.lorebook.entries.firstOrNull()?.uid,
                selectedCardId = target.characterCards.firstOrNull()?.id,
                multiSelectedEntryUids = emptySet(),
                rawIdeaInput = target.wizardState.freeformScenario,
                generatedSeedMarkdown = "",
                premiseHistory = emptyList(),
                forgeStage = 0,
                canonProfile = null,
                crossRefMentions = emptyList(),
                canonIssues = emptyList(),
                recursionAlerts = emptyList(),
                simulationResult = null,
                multiTurnSimulationResult = null,
                architectMessages = worldArchitectMessages,
                canUndo = false,
                canRedo = false,
                statusBannerMessage = "Switched to '${target.name}'"
            )
        }
        // Compute cross-refs, canon audit, recursion alerts, and simulation off the main thread
        scheduleBackgroundAnalysis(target, delayMs = 0L, force = true)
    }

    /**
     * Creates a 100% Blank World with zero pre-populated entries or cards so the user
     * can build from a clean slate.
     */
    fun createBlankUniverse(
        name: String,
        genre: String = "Custom Universe",
        description: String = ""
    ) {
        undoStack.clear()
        redoStack.clear()
        val cleanName = name.trim().ifBlank { "Untitled World" }
        val cleanGenre = genre.trim().ifBlank { "Custom Universe" }
        val cleanDesc = description.trim().ifBlank { "Blank world ready for custom Lorebook entries and CHARX Character Cards." }

        val blankProject = UniverseProject(
            name = cleanName,
            description = cleanDesc,
            genre = cleanGenre,
            tone = "Custom Atmosphere",
            lorebook = STLorebookRoot(
                name = cleanName,
                description = cleanDesc,
                entries = emptyList()
            ),
            characterCards = emptyList(),
            wizardState = PremiseWizardState(
                genre = cleanGenre,
                subgenre = "",
                era = "",
                vibes = "",
                conflict = cleanDesc,
                freeformScenario = description.trim(),
                strangeFactor = "",
                protagonist = "{{user}}",
                hardRules = ""
            )
        )
        val freshArchitectHistory = loadWorldArchitectHistory(blankProject.id)
        commitProjectMutation(blankProject, "Created blank world '$cleanName'", recordUndo = false, immediatePersist = true)
        _uiState.update {
            it.copy(
                activeProjectId = blankProject.id,
                showWorldsHome = false,
                isArchitectOpen = false,
                isEditingEntryFullScreen = false,
                isEditingCardFullScreen = false,
                selectedEntryUid = null,
                selectedCardId = null,
                rawIdeaInput = description.trim(),
                generatedSeedMarkdown = "",
                premiseHistory = emptyList(),
                forgeStage = 0,
                canonProfile = null,
                crossRefMentions = emptyList(),
                canonIssues = emptyList(),
                recursionAlerts = emptyList(),
                simulationResult = null,
                multiTurnSimulationResult = null,
                architectMessages = freshArchitectHistory,
                canUndo = false,
                canRedo = false,
                activeTab = MainWorkspaceTab.STUDIO
            )
        }
    }

    /**
     * Creates a new world immediately from a user idea spark or locked specifics,
     * switches to the new world right away so the Forge & AI Architect are 100% scoped
     * to the new world, and then runs AI Fleshing Out & World DNA analysis in the background.
     */
    fun createUniverseFromIdeaSpark(
        worldName: String,
        rawIdea: String,
        expansionMode: PremiseExpansionMode = PremiseExpansionMode.FLESH_OUT_CANON
    ) {
        val cleanIdea = rawIdea.trim()
        if (cleanIdea.isBlank()) {
            createBlankUniverse(worldName)
            return
        }
        val cleanName = worldName.trim().ifBlank {
            cleanIdea.split(" ").take(3).joinToString(" ").replaceFirstChar { it.uppercase() }.ifBlank { "New Custom World" }
        }
        activeAiJob?.cancel()
        undoStack.clear()
        redoStack.clear()

        // 1. Immediately construct & switch to the new world synchronously so no previous world data is ever shown
        val initialLocked = GeminiLoreService.extractCanonEntitiesFromText(cleanIdea, cleanName)
        val (initialArch, initialPillars) = GeminiLoreService.inferStoryArchetypeAndPillars(
            worldName = cleanName,
            rawText = cleanIdea,
            genreHint = "",
            lockedEntities = initialLocked
        )
        val initialWizard = PremiseWizardState(
            genre = initialArch,
            subgenre = initialArch,
            era = "Contemporary / Custom Setting",
            vibes = "Grounded, Character-Driven, Immersive",
            conflict = cleanIdea,
            freeformScenario = cleanIdea,
            expansionMode = expansionMode,
            storyArchetype = initialArch,
            lockedCanonEntities = initialLocked,
            storyPillars = initialPillars
        )
        val initialPillarModules = (initialPillars.map { it.targetModule }.toSet() +
            com.example.model.ForgeModule.CHARACTERS +
            com.example.model.ForgeModule.LOCATIONS)
        val initialForgeConfig = if (initialPillars.isNotEmpty()) {
            ForgeConfig(enabledModules = initialPillarModules)
        } else {
            ForgeConfig()
        }
        val initialRule = STEntry(
            uid = 101,
            comment = "RULE: Core Canon of $cleanName",
            key = listOf(cleanName.lowercase(), "world law", "core axiom"),
            content = "RULE: $cleanIdea",
            constant = true,
            position = 4,
            order = 290,
            preventRecursion = true,
            folder = "01. Systems & Rules",
            group = ""
        )
        val initialProj = UniverseProject(
            name = cleanName,
            description = cleanIdea,
            genre = initialArch,
            tone = initialWizard.vibes,
            lorebook = STLorebookRoot(
                name = cleanName,
                description = cleanIdea,
                entries = listOf(initialRule)
            ),
            characterCards = emptyList(),
            wizardState = initialWizard,
            forgeConfig = initialForgeConfig,
            dnaAnalysis = null,
            activeBlueprint = null
        )
        val freshArchitectMessages = loadWorldArchitectHistory(initialProj.id)

        commitProjectMutation(
            initialProj,
            "Created '$cleanName' — AI fleshing out premise & story pillars...",
            recordUndo = false,
            immediatePersist = true
        )
        _uiState.update {
            it.copy(
                activeProjectId = initialProj.id,
                showWorldsHome = false,
                isArchitectOpen = false,
                isEditingEntryFullScreen = false,
                isEditingCardFullScreen = false,
                selectedEntryUid = 101,
                selectedCardId = null,
                multiSelectedEntryUids = emptySet(),
                rawIdeaInput = cleanIdea,
                generatedSeedMarkdown = "",
                premiseHistory = emptyList(),
                forgeStage = 0,
                canonProfile = null,
                crossRefMentions = emptyList(),
                canonIssues = emptyList(),
                recursionAlerts = emptyList(),
                simulationResult = null,
                multiTurnSimulationResult = null,
                architectMessages = freshArchitectMessages,
                canUndo = false,
                canRedo = false,
                activeTab = MainWorkspaceTab.FORGE,
                isBusy = true,
                busyStepLabel = "AI Fleshing Out '$cleanName' (${expansionMode.label})..."
            )
        }

        // 2. Run live AI fleshing out & DNA analysis and update the newly created world in place
        activeAiJob = viewModelScope.launch {
            var liveProviderError: String? = null
            val wizardRes = GeminiLoreService.fleshOutIdeaSpark(
                worldName = cleanName,
                rawIdea = cleanIdea,
                useMockMode = _uiState.value.useMockAiMode,
                expansionMode = expansionMode
            )
            val fleshedWizard = wizardRes.getOrElse { err ->
                if (err is CancellationException) return@launch
                liveProviderError = err.localizedMessage
                initialWizard
            }.copy(
                freeformScenario = cleanIdea,
                expansionMode = expansionMode,
                lockedCanonEntities = (initialLocked + (wizardRes.getOrNull()?.lockedCanonEntities ?: emptyList())).distinct()
            )

            val dna = GeminiLoreService.analyzePremiseDna(fleshedWizard, _uiState.value.useMockAiMode)
                .getOrElse { err ->
                    if (err is CancellationException) return@launch
                    if (liveProviderError == null) liveProviderError = err.localizedMessage
                    GeminiLoreService.analyzePremiseDna(fleshedWizard, useMockMode = true).getOrNull()
                }

            val pillarModules = (fleshedWizard.storyPillars.map { it.targetModule }.toSet() +
                com.example.model.ForgeModule.CHARACTERS +
                com.example.model.ForgeModule.LOCATIONS)
            val updatedForgeConfig = if (fleshedWizard.storyPillars.isNotEmpty()) {
                initialForgeConfig.copy(enabledModules = pillarModules)
            } else {
                initialForgeConfig
            }

            val updatedRule = initialRule.copy(
                comment = "RULE: ${fleshedWizard.hardRules.take(42).ifBlank { "Core Canon of $cleanName" }}",
                content = "RULE: ${fleshedWizard.hardRules.ifBlank { cleanIdea }}. [Setting: ${fleshedWizard.era} — ${fleshedWizard.vibes}]."
            )

            val currentTarget = _uiState.value.projects.find { it.id == initialProj.id } ?: initialProj
            val updatedProj = currentTarget.copy(
                description = fleshedWizard.conflict.ifBlank { cleanIdea },
                genre = fleshedWizard.genre.ifBlank { initialArch },
                tone = fleshedWizard.vibes.ifBlank { initialWizard.vibes },
                lorebook = currentTarget.lorebook.copy(
                    description = fleshedWizard.conflict.ifBlank { cleanIdea },
                    entries = listOf(updatedRule) + currentTarget.lorebook.entries.filterNot { it.uid == 101 }
                ),
                wizardState = fleshedWizard,
                forgeConfig = updatedForgeConfig,
                dnaAnalysis = dna
            )
            commitProjectMutation(
                updatedProj,
                "Fleshed out '$cleanName' (${fleshedWizard.lockedCanonEntities.size} locked names, ${fleshedWizard.storyPillars.size} story pillars)!",
                recordUndo = false,
                immediatePersist = true
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorBannerMessage = liveProviderError?.let { msg ->
                        "Live AI endpoint unreachable ($msg) — extracted your Locked Names & Story Pillars locally so you can continue."
                    }
                )
            }
        }
    }

    /**
     * Fleshes out a raw idea string inside the currently active world's Forge tab,
     * performing a clean, fresh analysis of [rawIdea] so edited ideas never retain
     * stale locked canon entities, old house names, or outdated pillars from prior runs.
     */
    fun fleshOutCurrentWorldIdea(rawIdea: String) {
        val active = _uiState.value.activeProject ?: return
        val effectiveIdea = rawIdea.trim().ifBlank { active.wizardState.freeformScenario.trim() }
        if (effectiveIdea.isBlank()) return
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            val expMode = active.wizardState.expansionMode
            val preservedSpeculativeMode = active.wizardState.speculativeMode
            _uiState.update {
                it.copy(
                    isBusy = true,
                    rawIdeaInput = effectiveIdea,
                    generatedSeedMarkdown = "",
                    busyStepLabel = "Analyzing & Fleshing Out '${active.name}' (${expMode.label})..."
                )
            }
            var liveProviderError: String? = null
            val fleshedWizard = GeminiLoreService.fleshOutIdeaSpark(
                worldName = active.name,
                rawIdea = effectiveIdea,
                useMockMode = _uiState.value.useMockAiMode,
                expansionMode = expMode
            ).getOrElse { err ->
                if (err is CancellationException) return@launch
                liveProviderError = err.localizedMessage
                val freshLocked = GeminiLoreService.extractCanonEntitiesFromText(effectiveIdea, active.name).distinct()
                val (arch, pillars) = GeminiLoreService.inferStoryArchetypeAndPillars(
                    active.name,
                    effectiveIdea,
                    active.wizardState.genre,
                    freshLocked
                )
                active.wizardState.copy(
                    genre = arch,
                    subgenre = arch,
                    freeformScenario = effectiveIdea,
                    conflict = effectiveIdea,
                    storyArchetype = arch,
                    lockedCanonEntities = freshLocked,
                    storyPillars = pillars,
                    mustInclude = if (freshLocked.isNotEmpty()) {
                        "Preserve verbatim: ${freshLocked.joinToString(", ")}"
                    } else {
                        ""
                    }
                )
            }.let { wiz ->
                val freshLocked = wiz.lockedCanonEntities
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                wiz.copy(
                    freeformScenario = effectiveIdea,
                    expansionMode = expMode,
                    speculativeMode = preservedSpeculativeMode,
                    lockedCanonEntities = freshLocked,
                    mustInclude = if (freshLocked.isNotEmpty()) {
                        "Preserve verbatim: ${freshLocked.joinToString(", ")}"
                    } else {
                        ""
                    }
                )
            }

            val dna = GeminiLoreService.analyzePremiseDna(fleshedWizard, _uiState.value.useMockAiMode)
                .getOrElse { err ->
                    if (err is CancellationException) return@launch
                    if (liveProviderError == null) liveProviderError = err.localizedMessage
                    GeminiLoreService.analyzePremiseDna(fleshedWizard, useMockMode = true).getOrNull()
                }

            val unifiedEntities = buildUnifiedCoreEntities(fleshedWizard, dna)
            val enabledNames = unifiedEntities.filter { it.enabled }.map { it.name.trim() }.filter { it.isNotEmpty() }.distinct()
            val syncedWizard = fleshedWizard.copy(
                lockedCanonEntities = enabledNames,
                mustInclude = if (enabledNames.isNotEmpty()) "Preserve verbatim: ${enabledNames.joinToString(", ")}" else ""
            )
            val syncedDna = (dna ?: WorldDnaAnalysis(
                logline = syncedWizard.conflict,
                settingSummary = syncedWizard.vibes,
                coreConflict = syncedWizard.conflict
            )).copy(extractedEntities = unifiedEntities)

            // Pre-align ForgeConfig modules with the fresh story pillars so Stage 2 is immediately tailored
            val pillarModules = (syncedWizard.storyPillars.map { it.targetModule }.toSet() +
                com.example.model.ForgeModule.CHARACTERS +
                com.example.model.ForgeModule.LOCATIONS)
            val updatedCfg = if (syncedWizard.storyPillars.isNotEmpty()) {
                active.forgeConfig.copy(enabledModules = pillarModules)
            } else {
                active.forgeConfig
            }

            // Refresh the auto-seeded Core Canon rule entry (uid == 101) if present so it matches the new analysis
            val refreshedEntries = active.lorebook.entries.map { entry ->
                if (entry.uid == 101 && entry.comment.startsWith("RULE:")) {
                    entry.copy(
                        comment = "RULE: ${syncedWizard.hardRules.take(42).ifBlank { "Core Canon of ${active.name}" }}",
                        content = "RULE: ${syncedWizard.hardRules.ifBlank { effectiveIdea }}. [Setting: ${syncedWizard.era} — ${syncedWizard.vibes}]."
                    )
                } else {
                    entry
                }
            }

            commitProjectMutation(
                active.copy(
                    genre = syncedWizard.genre,
                    tone = syncedWizard.vibes,
                    description = syncedWizard.conflict,
                    lorebook = active.lorebook.copy(
                        description = syncedWizard.conflict.ifBlank { effectiveIdea },
                        entries = refreshedEntries
                    ),
                    wizardState = syncedWizard,
                    forgeConfig = updatedCfg,
                    dnaAnalysis = syncedDna,
                    activeBlueprint = null
                ),
                "Re-analyzed '${active.name}': ${unifiedEntities.size} core entities & ${syncedWizard.storyPillars.size} story pillars ready!",
                immediatePersist = true
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorBannerMessage = liveProviderError?.let { msg ->
                        "Live AI endpoint unreachable ($msg) — extracted your Core Entities & Story Pillars locally so you can continue."
                    }
                )
            }
        }
    }

    private fun buildUnifiedCoreEntities(
        wizard: PremiseWizardState,
        dna: WorldDnaAnalysis?
    ): List<WorldDnaEntity> {
        val contextLower = listOf(wizard.freeformScenario, wizard.conflict, wizard.vibes).joinToString(" ").lowercase()
        val fromDna = dna?.extractedEntities.orEmpty()
            .filter { GeminiLoreService.isGenuineInWorldEntityName(it.name) }
        val existingLower = fromDna.map { it.name.lowercase() }.toSet()
        val fromWizard = wizard.lockedCanonEntities
            .map { it.trim() }
            .filter { it.isNotEmpty() && GeminiLoreService.isGenuineInWorldEntityName(it) && it.lowercase() !in existingLower }
            .map { name ->
                val (_, inferredType) = GeminiLoreService.inferModuleAndTypeForEntityName(name, contextLower)
                WorldDnaEntity(
                    name = name,
                    type = inferredType,
                    importance = "CORE",
                    summary = "Core story entity from your scenario seed.",
                    enabled = true
                )
            }
        return (fromDna + fromWizard).distinctBy { it.name.lowercase() }
    }

    fun updateRawIdeaInput(text: String) {
        _uiState.update { it.copy(rawIdeaInput = text) }
        val active = _uiState.value.activeProject ?: return
        val updatedWizard = active.wizardState.copy(freeformScenario = text)
        commitProjectMutation(active.copy(wizardState = updatedWizard), recordUndo = false)
    }

    fun createNewUniverse(customName: String? = null, customGenre: String? = null) {
        if (!customName.isNullOrBlank()) {
            createBlankUniverse(customName, customGenre ?: "Custom Universe")
            return
        }
        createBlankUniverse("New Blank World", customGenre ?: "Custom Universe")
    }

    fun renameActiveProject(
        newName: String,
        newGenre: String,
        newTone: String,
        newDescription: String = _uiState.value.activeProject?.description.orEmpty()
    ) {
        val active = _uiState.value.activeProject ?: return
        if (newName.isBlank()) return
        val cleanName = newName.trim()
        val cleanDesc = newDescription.trim().ifBlank { active.description }
        commitProjectMutation(
            active.copy(
                name = cleanName,
                genre = newGenre.trim().ifBlank { active.genre },
                tone = newTone.trim().ifBlank { active.tone },
                description = cleanDesc,
                lorebook = active.lorebook.copy(
                    name = cleanName,
                    description = cleanDesc
                )
            ),
            "Updated Universe Metadata",
            immediatePersist = true
        )
    }

    /**
     * P05: Clones an existing UniverseProject with a fresh UUID and selects the copy.
     */
    fun duplicateProject(projectId: String = _uiState.value.activeProjectId) {
        val source = _uiState.value.projects.find { it.id == projectId } ?: _uiState.value.activeProject ?: return
        val copyName = "${source.name} (Copy)"
        val duplicated = source.copy(
            id = "universe-${java.util.UUID.randomUUID().toString().take(8)}",
            name = copyName,
            updatedAt = System.currentTimeMillis(),
            lorebook = source.lorebook.copy(name = copyName)
        )
        commitProjectMutation(
            duplicated,
            toastMessage = "Duplicated '${source.name}' as '$copyName'",
            recordUndo = false,
            immediatePersist = true
        )
        _uiState.update {
            it.copy(
                activeProjectId = duplicated.id,
                selectedEntryUid = duplicated.lorebook.entries.firstOrNull()?.uid,
                selectedCardId = duplicated.characterCards.firstOrNull()?.id
            )
        }
    }

    fun deleteProject(projectId: String) {
        val projects = _uiState.value.projects
        if (projects.none { it.id == projectId } || saveCoordinator.isBlocked(projectId)) return
        if (projects.count { !saveCoordinator.isBlocked(it.id) } <= 1) {
            _uiState.update { it.copy(errorBannerMessage = "Cannot delete the last remaining universe.") }
            return
        }

        viewModelScope.launch {
            try {
                if (!saveCoordinator.deleteProject(projectId)) return@launch
                reviewReceiptRepository.deleteForWorld(projectId)
                withContext(Dispatchers.IO) { worldCheckpointStore.deleteAllForWorld(projectId) }
                prefs.edit().remove("saved_activation_tests_$projectId").apply()
                prefs.edit().remove("saved_codex_searches_$projectId").apply()
                prefs.edit().remove("export_history_$projectId").apply()
                prefs.edit().remove("proposal_queue_$projectId").apply()
                undoStack.removeAll { it.id == projectId }
                redoStack.removeAll { it.id == projectId }
                val hasBackup = saveCoordinator.loadPendingEmergencySnapshots().isNotEmpty()
                _uiState.update {
                    it.copy(
                        hasEmergencyBackup = it.hasEmergencyBackup && hasBackup,
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty(),
                        statusBannerMessage = "Deleted universe project"
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                // A delete failure may have cancelled a pending save. Requeue the
                // current draft when the world is still available for editing.
                val draft = _uiState.value.projects.firstOrNull { it.id == projectId }
                if (draft != null && !saveCoordinator.isBlocked(projectId)) {
                    commitProjectMutation(draft, recordUndo = false, immediatePersist = true)
                }
                _uiState.update { it.copy(errorBannerMessage = "Could not finish deleting the world: ${error.localizedMessage}") }
            }
        }
    }

    /**
     * Updates the Per-Turn Active Trigger Token Budget (`token_budget`) for the active Lorebook.
     * Note: Total Lorebook Archive size is unlimited (entries sit dormant at 0 tokens until triggered).
     * This budget caps how many tokens of Constant + Triggered entries can be injected on a single chat turn.
     */
    fun updateLorebookTokenBudget(newBudget: Int) {
        val active = _uiState.value.activeProject ?: return
        val clamped = newBudget.coerceIn(500, 32000)
        val updatedLorebook = active.lorebook.copy(
            tokenBudget = clamped,
            settings = active.lorebook.settings.copy(tokenBudget = clamped)
        )
        commitProjectMutation(
            active.copy(lorebook = updatedLorebook),
            toastMessage = "Updated Per-Turn Trigger Token Budget to $clamped tokens",
            recordUndo = false
        )
    }

    fun updateLorebookSettings(updatedSettings: com.example.model.STSettings) {
        val active = _uiState.value.activeProject ?: return
        val updatedLorebook = active.lorebook.copy(
            scanDepth = updatedSettings.scanDepth,
            tokenBudget = updatedSettings.tokenBudget,
            recursiveScanning = updatedSettings.recursiveScanning,
            settings = updatedSettings
        )
        commitProjectMutation(
            active.copy(lorebook = updatedLorebook),
            toastMessage = "Updated technical Lorebook configuration",
            recordUndo = false,
            immediatePersist = true
        )
    }

    // --- Lorebook Entry CRUD, Inline Toggle, Bulk Edit & AI Enhancer ---
    fun selectEntry(uid: Int) {
        _uiState.update { it.copy(selectedEntryUid = uid, pendingEnhancedEntry = null) }
    }

    fun toggleEntryEnabled(uid: Int) {
        val active = _uiState.value.activeProject ?: return
        val updatedEntries = active.lorebook.entries.map { entry ->
            if (entry.uid == uid) entry.copy(disable = !entry.disable) else entry
        }
        val toggled = updatedEntries.find { it.uid == uid }
        val statusMsg = if (toggled?.disable == true) {
            "Disabled '${toggled.comment}' in context budget"
        } else {
            "Enabled '${toggled?.comment.orEmpty()}' in context budget"
        }
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = updatedEntries)),
            toastMessage = statusMsg,
            immediatePersist = true
        )
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setGroupFilter(group: String) {
        _uiState.update { it.copy(selectedGroupFilter = group) }
    }

    fun setLorebookSortOption(sortOption: LorebookSortOption) {
        _uiState.update { it.copy(lorebookSortOption = sortOption) }
    }

    fun setLorebookStatusFilter(statusFilter: LorebookStatusFilter) {
        _uiState.update { it.copy(lorebookStatusFilter = statusFilter) }
    }

    fun setSmartCollection(collection: SmartCollectionKind?) {
        _uiState.update { it.copy(activeSmartCollection = collection) }
    }

    fun saveCurrentCodexSearch(name: String) {
        val state = _uiState.value
        val active = state.activeProject ?: return
        val cleanName = name.trim().ifBlank {
            state.activeSmartCollection?.label
                ?: state.searchQuery.trim().takeIf { it.isNotEmpty() }
                ?: "Search ${state.savedCodexSearches.size + 1}"
        }
        val item = SavedCodexSearch(
            name = cleanName,
            query = state.searchQuery,
            statusFilter = state.lorebookStatusFilter,
            sortOption = state.lorebookSortOption,
            smartCollection = state.activeSmartCollection
        )
        val updated = state.savedCodexSearches + item
        prefs.edit().putString("saved_codex_searches_${active.id}", SavedCodexSearch.serializeListToJson(updated)).apply()
        _uiState.update { it.copy(savedCodexSearches = updated, statusBannerMessage = "Saved search '$cleanName'") }
    }

    fun applySavedCodexSearch(search: SavedCodexSearch) {
        _uiState.update {
            it.copy(
                searchQuery = search.query,
                lorebookStatusFilter = search.statusFilter,
                lorebookSortOption = search.sortOption,
                activeSmartCollection = search.smartCollection
            )
        }
    }

    fun deleteSavedCodexSearch(searchId: String) {
        val state = _uiState.value
        val active = state.activeProject ?: return
        val updated = state.savedCodexSearches.filterNot { it.id == searchId }
        prefs.edit().putString("saved_codex_searches_${active.id}", SavedCodexSearch.serializeListToJson(updated)).apply()
        _uiState.update { it.copy(savedCodexSearches = updated) }
    }

    fun toggleMultiSelectEntry(uid: Int) {
        _uiState.update { state ->
            val next = state.multiSelectedEntryUids.toMutableSet()
            if (!next.add(uid)) next.remove(uid)
            state.copy(multiSelectedEntryUids = next)
        }
    }

    fun selectAllFilteredEntries(uids: List<Int>) {
        _uiState.update { it.copy(multiSelectedEntryUids = uids.toSet()) }
    }

    fun clearMultiSelection() {
        _uiState.update { it.copy(multiSelectedEntryUids = emptySet()) }
    }

    fun setDreamWeaverBook(book: DreamWeaverBook) {
        _uiState.update { it.copy(selectedDreamWeaverBook = book) }
    }

    fun insertDreamWeaverDividers() {
        val active = _uiState.value.activeProject ?: return
        val current = active.lorebook.entries
        val hasRules = current.any { it.comment.contains("=== RULES ===", ignoreCase = true) }
        val hasAtlas = current.any { it.comment.contains("=== ATLAS ===", ignoreCase = true) }
        val hasCast = current.any { it.comment.contains("=== CAST ===", ignoreCase = true) }
        val hasDynamics = current.any { it.comment.contains("=== DYNAMICS ===", ignoreCase = true) }

        var maxUid = (current.maxOfOrNull { it.uid } ?: 100)
        val dividersToAdd = mutableListOf<STEntry>()

        if (!hasRules) {
            dividersToAdd.add(
                STEntry(
                    uid = ++maxUid,
                    comment = "=== RULES ===",
                    content = "",
                    disable = true,
                    constant = false,
                    position = 4,
                    order = 999,
                    group = ""
                )
            )
        }
        if (!hasAtlas) {
            dividersToAdd.add(
                STEntry(
                    uid = ++maxUid,
                    comment = "=== ATLAS ===",
                    content = "",
                    disable = true,
                    constant = false,
                    position = 0,
                    order = 999,
                    group = ""
                )
            )
        }
        if (!hasCast) {
            dividersToAdd.add(
                STEntry(
                    uid = ++maxUid,
                    comment = "=== CAST ===",
                    content = "",
                    disable = true,
                    constant = false,
                    position = 1,
                    order = 999,
                    group = ""
                )
            )
        }
        if (!hasDynamics) {
            dividersToAdd.add(
                STEntry(
                    uid = ++maxUid,
                    comment = "=== DYNAMICS ===",
                    content = "",
                    disable = true,
                    constant = false,
                    position = 3,
                    order = 999,
                    group = ""
                )
            )
        }

        if (dividersToAdd.isNotEmpty()) {
            val updated = current + dividersToAdd
            commitProjectMutation(
                active.copy(lorebook = active.lorebook.copy(entries = updated)),
                "Inserted Lumiverse 3-Book Dream Weaver section dividers!",
                immediatePersist = true
            )
        }
    }

    fun splitNpcEntry(entryUid: Int) {
        val active = _uiState.value.activeProject ?: return
        val syntheticIssue = CanonIssue(
            severity = IssueSeverity.MAJOR,
            category = IssueCategory.OVERSIZED_NPC,
            targetTitle = "Split NPC",
            entryUid = entryUid,
            description = "Manual 3-Part Split requested",
            proposedFixSummary = "Split into Identity, Presence & Secrets",
            autoFixAction = "SPLIT_NPC_3_PART"
        )
        val repaired = CrossRefAndAuditEngine.repairCanonIssue(active, syntheticIssue)
        commitProjectMutation(repaired, "Split character entry into 3-Part Architecture (Identity, Presence, Secrets)!", immediatePersist = true)
    }

    fun addNewEntry(templateType: EntryTemplateType = EntryTemplateType.CONCEPT) {
        val active = _uiState.value.activeProject ?: return
        val nextUid = (active.lorebook.entries.maxOfOrNull { it.uid } ?: 100) + 1
        val safeContent = if (templateType.bracketTemplate.startsWith("----")) {
            templateType.bracketTemplate
        } else {
            "----\n${templateType.bracketTemplate}"
        }
        val newEntry = STEntry(
            uid = nextUid,
            comment = "New ${templateType.label} #$nextUid",
            key = listOf("keyword_$nextUid"),
            content = safeContent,
            displayIndex = active.lorebook.entries.size
        ).applyTemplateDefaults(templateType)

        val updatedEntries = active.lorebook.entries + newEntry
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = updatedEntries)),
            "Added '${newEntry.comment}'",
            immediatePersist = true
        )
        _uiState.update {
            it.copy(
                selectedEntryUid = nextUid,
                isEditingEntryFullScreen = true
            )
        }
    }

    fun updateEntry(updated: STEntry) {
        val active = _uiState.value.activeProject ?: return
        val newList = active.lorebook.entries.map { if (it.uid == updated.uid) updated else it }
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = newList)),
            recordUndo = false
        )
    }

    fun duplicateEntry(uid: Int) {
        val active = _uiState.value.activeProject ?: return
        val source = active.lorebook.entries.find { it.uid == uid } ?: return
        val nextUid = (active.lorebook.entries.maxOfOrNull { it.uid } ?: 100) + 1
        val copy = source.copy(
            uid = nextUid,
            comment = "${source.comment} (Copy)",
            displayIndex = active.lorebook.entries.size
        )
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = active.lorebook.entries + copy)),
            "Duplicated entry as #$nextUid",
            immediatePersist = true
        )
        _uiState.update { it.copy(selectedEntryUid = nextUid) }
    }

    fun deleteEntry(uid: Int) {
        val active = _uiState.value.activeProject ?: return
        val remaining = active.lorebook.entries.filterNot { it.uid == uid }
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = remaining)),
            "Deleted Entry #$uid",
            immediatePersist = true
        )
        _uiState.update {
            it.copy(
                selectedEntryUid = remaining.firstOrNull()?.uid,
                multiSelectedEntryUids = it.multiSelectedEntryUids - uid
            )
        }
    }

    fun bulkApplyTemplate(templateType: EntryTemplateType) {
        val active = _uiState.value.activeProject ?: return
        val selected = _uiState.value.multiSelectedEntryUids
        if (selected.isEmpty()) return
        val updated = active.lorebook.entries.map { entry ->
            if (entry.uid in selected) entry.applyTemplateDefaults(templateType) else entry
        }
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = updated)),
            "Applied ${templateType.label} preset to ${selected.size} entries",
            immediatePersist = true
        )
    }

    fun bulkFindAndReplace(findText: String, replaceText: String, ignoreCase: Boolean) {
        if (findText.isEmpty()) return
        val active = _uiState.value.activeProject ?: return
        val selected = _uiState.value.multiSelectedEntryUids
        val targetSet = if (selected.isNotEmpty()) selected else active.lorebook.entries.map { it.uid }.toSet()
        var count = 0
        val updated = active.lorebook.entries.map { entry ->
            if (entry.uid in targetSet && entry.content.contains(findText, ignoreCase = ignoreCase)) {
                count++
                entry.copy(content = entry.content.replace(findText, replaceText, ignoreCase = ignoreCase))
            } else entry
        }
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = updated)),
            "Replaced matches across $count entries",
            immediatePersist = true
        )
    }

    fun bulkDeleteSelectedEntries() {
        val active = _uiState.value.activeProject ?: return
        val selected = _uiState.value.multiSelectedEntryUids
        if (selected.isEmpty()) return
        val remaining = active.lorebook.entries.filterNot { it.uid in selected }
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = remaining)),
            "Deleted ${selected.size} selected entries",
            immediatePersist = true
        )
        _uiState.update {
            it.copy(
                multiSelectedEntryUids = emptySet(),
                selectedEntryUid = remaining.firstOrNull()?.uid
            )
        }
    }

    fun batchSetDisabledSelectedEntries(disable: Boolean) {
        val active = _uiState.value.activeProject ?: return
        val selected = _uiState.value.multiSelectedEntryUids
        if (selected.isEmpty()) return
        val updated = active.lorebook.entries.map { entry ->
            if (entry.uid in selected) entry.copy(disable = disable) else entry
        }
        val verb = if (disable) "Paused/disabled" else "Enabled"
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = updated)),
            "$verb ${selected.size} selected entries",
            immediatePersist = true
        )
    }

    fun batchAssignGroupAndCategory(group: String?, category: LoreCategoryTag?) {
        val active = _uiState.value.activeProject ?: return
        val selected = _uiState.value.multiSelectedEntryUids
        if (selected.isEmpty()) return
        val updated = active.lorebook.entries.map { entry ->
            if (entry.uid in selected) {
                val nextGroup = group?.trim() ?: entry.group
                val nextComment = if (category != null) {
                    val coreName = entry.extractCoreEntityName()
                    "[${category.code}] $coreName"
                } else {
                    entry.comment
                }
                entry.copy(group = nextGroup, comment = nextComment)
            } else entry
        }
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = updated)),
            "Updated group/category on ${selected.size} entries",
            immediatePersist = true
        )
    }

    fun batchAdjustOrderSelected(delta: Int) {
        val active = _uiState.value.activeProject ?: return
        val selected = _uiState.value.multiSelectedEntryUids
        if (selected.isEmpty()) return
        val updated = active.lorebook.entries.map { entry ->
            if (entry.uid in selected) {
                entry.copy(order = (entry.order + delta).coerceIn(0, 999))
            } else entry
        }
        val sign = if (delta >= 0) "+$delta" else "$delta"
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = updated)),
            "Adjusted priority order ($sign) on ${selected.size} entries",
            immediatePersist = true
        )
    }

    fun createWeightedEventGroup(
        groupName: String,
        triggerKeyword: String,
        stickyDuration: Int,
        outcomes: List<EventOutcomeItem>
    ) {
        val active = _uiState.value.activeProject ?: return
        var nextUid = (active.lorebook.entries.maxOfOrNull { it.uid } ?: 100) + 1
        val created = outcomes.mapIndexed { idx, outcome ->
            val uid = nextUid++
            STEntry(
                uid = uid,
                comment = "[$groupName] ${outcome.label}",
                key = listOf(triggerKeyword.trim().ifBlank { groupName }),
                content = outcome.content,
                group = groupName.trim().ifBlank { "event_group" },
                groupWeight = outcome.weight.coerceIn(1, 100),
                probability = outcome.weight.coerceIn(1, 100),
                useProbability = true,
                useGroupScoring = true,
                position = 3,
                order = 100 + idx,
                sticky = stickyDuration,
                preventRecursion = true,
                displayIndex = active.lorebook.entries.size + idx
            )
        }
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = active.lorebook.entries + created)),
            "Created Event Group '$groupName' (${created.size} weighted outcomes)",
            immediatePersist = true
        )
    }

    fun runAiEntryEnhancement(mode: String) {
        val active = _uiState.value.activeProject ?: return
        val entry = _uiState.value.activeEntry ?: return
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            startBackgroundAiTask("Enhancing '${entry.comment}'", "Mode: $mode")
            _uiState.update { it.copy(isBusy = true, busyStepLabel = "AI Refining '${entry.comment}'...") }
            try {
                val result = GeminiLoreService.enhanceEntryContent(active, entry, mode, _uiState.value.useMockAiMode)
                val reasoning = GeminiLoreService.currentReasoningSnapshot()
                result.fold(
                    onSuccess = { enhanced ->
                        val diffText = buildString {
                            if (mode == "FIX_KEYS") {
                                appendLine("Keys: ${entry.key.joinToString(", ")} → ${enhanced.key.joinToString(", ")}")
                            } else {
                                appendLine("Before: ${entry.content.take(180).replace("\n", " ")}")
                                append("After: ${enhanced.content.take(180).replace("\n", " ")}")
                            }
                        }
                        recordAiActionInArchitectHistory(
                            projectId = active.id,
                            actionTitle = "AI Entry Enhancement ($mode) · ${entry.comment}",
                            responseSummary = if (mode == "FIX_KEYS") "Updated trigger keywords for '${entry.comment}'." else "Prepared prose enhancement for '${entry.comment}'.",
                            reasoningText = reasoning,
                            diffSummary = diffText
                        )
                        if (mode == "FIX_KEYS") {
                            updateEntry(enhanced)
                            _uiState.update {
                                it.copy(
                                    isBusy = false,
                                    statusBannerMessage = "Updated trigger keywords for '${entry.comment}'"
                                )
                            }
                        } else {
                            _uiState.update {
                                it.copy(
                                    isBusy = false,
                                    pendingEnhancedEntry = enhanced,
                                    statusBannerMessage = "AI Enhancement ready — review and Accept below"
                                )
                            }
                        }
                    },
                    onFailure = { err ->
                        if (err is CancellationException) return@fold
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                errorBannerMessage = err.localizedMessage ?: "Enhancement failed."
                            )
                        }
                    }
                )
            } finally {
                stopBackgroundAiTask()
            }
        }
    }

    fun acceptPendingEntryEnhancement() {
        val pending = _uiState.value.pendingEnhancedEntry ?: return
        updateEntry(pending)
        _uiState.update {
            it.copy(
                pendingEnhancedEntry = null,
                statusBannerMessage = "Applied AI enhancement to '${pending.comment}'"
            )
        }
    }

    fun rejectPendingEntryEnhancement() {
        _uiState.update { it.copy(pendingEnhancedEntry = null) }
    }

    // --- Character Card V2 / CCV3 / CHARX CRUD & Lorebook Bidirectional Sync ---
    fun selectCharacterCard(cardId: String) {
        _uiState.update { it.copy(selectedCardId = cardId) }
    }

    private fun observeReviewReceiptsForWorld(worldId: String?) {
        reviewReceiptsJob?.cancel()
        worldOverviewAiJob?.cancel()
        worldOverviewAiJob = null
        writingStudioJob?.cancel()
        writingStudioJob = null
        if (worldId == null) {
            _uiState.update {
                it.copy(
                    reviewReceipts = emptyList(),
                    worldCheckpoints = emptyList(),
                    pendingSmartImport = null,
                    exportHistory = emptyList(),
                    stagedBatchExports = emptyList(),
                    proposalQueue = emptyList(),
                    pendingTimelineSuggestions = emptyList(),
                    savedActivationTests = emptyList(),
                    activationTestResults = emptyMap(),
                    inspectedPromptTrace = null,
                    worldOverviewDraft = null,
                    isDraftingWorldOverview = false,
                    activeSmartCollection = null,
                    savedCodexSearches = emptyList(),
                    pendingWritingEdit = null,
                    isRunningWritingStudio = false
                )
            }
            return
        }
        val storedTests = prefs.getString("saved_activation_tests_$worldId", null)
            ?.let { SavedActivationTestCase.deserializeListFromJson(it) }
            .orEmpty()
        val storedSearches = prefs.getString("saved_codex_searches_$worldId", null)
            ?.let { SavedCodexSearch.deserializeListFromJson(it) }
            .orEmpty()
        val storedExports = prefs.getString("export_history_$worldId", null)
            ?.let { ExportHistoryRecord.deserializeListFromJson(it) }
            .orEmpty()
        val storedQueue = prefs.getString("proposal_queue_$worldId", null)
            ?.let { ProposalQueueEngine.deserializeListFromJson(it) }
            .orEmpty()
        _uiState.update {
            it.copy(
                pendingSmartImport = null,
                exportHistory = storedExports,
                stagedBatchExports = emptyList(),
                proposalQueue = storedQueue,
                pendingTimelineSuggestions = emptyList(),
                savedActivationTests = storedTests,
                activationTestResults = emptyMap(),
                inspectedPromptTrace = null,
                worldOverviewDraft = null,
                isDraftingWorldOverview = false,
                activeSmartCollection = null,
                savedCodexSearches = storedSearches,
                pendingWritingEdit = null,
                isRunningWritingStudio = false
            )
        }
        reviewReceiptsJob = viewModelScope.launch {
            reviewReceiptRepository.observeReceipts(worldId).collect { receipts ->
                _uiState.update { state ->
                    if (state.activeProject?.id == worldId) state.copy(reviewReceipts = receipts) else state
                }
            }
        }
        refreshWorldCheckpoints(worldId)
    }

    private fun refreshWorldCheckpoints(worldId: String?) {
        if (worldId == null) {
            _uiState.update { it.copy(worldCheckpoints = emptyList()) }
            return
        }
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { worldCheckpointStore.listForWorld(worldId) }
            _uiState.update { state ->
                if (state.activeProject?.id == worldId) state.copy(worldCheckpoints = loaded) else state
            }
        }
    }

    fun createManualWorldCheckpoint(label: String = "") {
        val active = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            val resolvedLabel = label.trim().ifBlank { "Snapshot · rev ${active.revision}" }
            val snapshotJson = withContext(Dispatchers.Default) {
                LorebookAndCardCodec.serializeProject(active)
            }
            val cp = WorldCheckpoint(
                worldId = active.id,
                label = resolvedLabel,
                origin = "MANUAL",
                revision = active.revision,
                entryCount = active.lorebook.entries.size,
                cardCount = active.characterCards.size,
                timelineCount = active.timelineEvents.size,
                snapshotJson = snapshotJson
            )
            val updated = withContext(Dispatchers.IO) {
                worldCheckpointStore.saveCheckpoint(cp)
            }
            _uiState.update { state ->
                if (state.activeProject?.id == active.id) {
                    state.copy(
                        worldCheckpoints = updated,
                        statusBannerMessage = "Saved checkpoint '$resolvedLabel'"
                    )
                } else state
            }
            recordReviewReceipt(
                ProjectReviewReceipt(
                    worldId = active.id,
                    origin = ReviewOrigin.CHECKPOINT,
                    outcome = ReviewOutcome.APPLIED,
                    summary = "Saved checkpoint '$resolvedLabel' (rev ${active.revision})",
                    targetIds = listOf(cp.id),
                    baseRevision = active.revision,
                    resultRevision = active.revision,
                    itemCount = 1
                )
            )
        }
    }

    fun restoreWorldCheckpointAsRevision(checkpointId: String) {
        val active = _uiState.value.activeProject ?: return
        val cp = _uiState.value.worldCheckpoints.find { it.id == checkpointId } ?: return
        viewModelScope.launch {
            val safetyJson = withContext(Dispatchers.Default) {
                LorebookAndCardCodec.serializeProject(active)
            }
            val safetyCp = WorldCheckpoint(
                worldId = active.id,
                label = "Auto before restore (${cp.label.take(28)})",
                origin = "AUTO_BEFORE_RESTORE",
                revision = active.revision,
                entryCount = active.lorebook.entries.size,
                cardCount = active.characterCards.size,
                timelineCount = active.timelineEvents.size,
                snapshotJson = safetyJson
            )
            val updatedList = withContext(Dispatchers.IO) {
                worldCheckpointStore.saveCheckpoint(safetyCp)
            }
            val restored = withContext(Dispatchers.Default) {
                runCatching { LorebookAndCardCodec.deserializeProject(cp.snapshotJson) }.getOrNull()
            }
            if (restored == null) {
                _uiState.update { it.copy(errorBannerMessage = "Could not parse saved checkpoint snapshot.") }
                return@launch
            }
            val baseRev = active.revision
            val nextProject = restored.copy(
                id = active.id,
                revision = active.revision,
                updatedAt = System.currentTimeMillis()
            )
            commitProjectMutation(
                nextProject,
                "Restored '${cp.label}' (auto-saved current state first)",
                immediatePersist = true
            )
            _uiState.update { state ->
                if (state.activeProject?.id == active.id) state.copy(worldCheckpoints = updatedList) else state
            }
            recordReviewReceipt(
                ProjectReviewReceipt(
                    worldId = active.id,
                    origin = ReviewOrigin.CHECKPOINT,
                    outcome = ReviewOutcome.APPLIED,
                    summary = "Restored checkpoint '${cp.label}' (from rev ${cp.revision})",
                    targetIds = listOf(cp.id),
                    baseRevision = baseRev,
                    resultRevision = baseRev + 1,
                    itemCount = 1
                )
            )
        }
    }

    fun restoreWorldCheckpointAsCopy(checkpointId: String) {
        val active = _uiState.value.activeProject ?: return
        val cp = _uiState.value.worldCheckpoints.find { it.id == checkpointId } ?: return
        viewModelScope.launch {
            val restored = withContext(Dispatchers.Default) {
                runCatching { LorebookAndCardCodec.deserializeProject(cp.snapshotJson) }.getOrNull()
            }
            if (restored == null) {
                _uiState.update { it.copy(errorBannerMessage = "Could not parse saved checkpoint snapshot.") }
                return@launch
            }
            val copyName = "${restored.name} (Restored Copy)"
            val copiedProject = restored.copy(
                id = "universe-${java.util.UUID.randomUUID().toString().take(8)}",
                name = copyName,
                revision = 1L,
                updatedAt = System.currentTimeMillis(),
                lorebook = restored.lorebook.copy(name = copyName)
            )
            commitProjectMutation(
                copiedProject,
                toastMessage = "Created '$copyName' from checkpoint '${cp.label}'",
                recordUndo = false,
                immediatePersist = true
            )
            _uiState.update {
                it.copy(
                    activeProjectId = copiedProject.id,
                    selectedEntryUid = copiedProject.lorebook.entries.firstOrNull()?.uid,
                    selectedCardId = copiedProject.characterCards.firstOrNull()?.id
                )
            }
            recordReviewReceipt(
                ProjectReviewReceipt(
                    worldId = active.id,
                    origin = ReviewOrigin.CHECKPOINT,
                    outcome = ReviewOutcome.APPLIED,
                    summary = "Restored checkpoint '${cp.label}' as copy '$copyName'",
                    targetIds = listOf(cp.id, copiedProject.id),
                    baseRevision = active.revision,
                    resultRevision = active.revision,
                    itemCount = 1
                )
            )
        }
    }

    fun restoreSingleEntryFromCheckpoint(checkpointId: String, entryUid: Int) {
        val active = _uiState.value.activeProject ?: return
        val cp = _uiState.value.worldCheckpoints.find { it.id == checkpointId } ?: return
        viewModelScope.launch {
            val snapshot = withContext(Dispatchers.Default) {
                runCatching { LorebookAndCardCodec.deserializeProject(cp.snapshotJson) }.getOrNull()
            }
            val snapEntry = snapshot?.lorebook?.entries?.find { it.uid == entryUid }
            if (snapEntry == null) {
                _uiState.update { it.copy(errorBannerMessage = "Entry #$entryUid was not found in that checkpoint.") }
                return@launch
            }
            val baseRev = active.revision
            val existed = active.lorebook.entries.any { it.uid == entryUid }
            val nextEntries = if (existed) {
                active.lorebook.entries.map { if (it.uid == entryUid) snapEntry else it }
            } else {
                active.lorebook.entries + snapEntry.copy(displayIndex = active.lorebook.entries.size)
            }
            val label = if (existed) {
                "Reverted #${snapEntry.uid} '${snapEntry.comment}' from '${cp.label}'"
            } else {
                "Restored deleted #${snapEntry.uid} '${snapEntry.comment}' from '${cp.label}'"
            }
            commitProjectMutation(
                active.copy(lorebook = active.lorebook.copy(entries = nextEntries)),
                label,
                immediatePersist = true
            )
            recordReviewReceipt(
                ProjectReviewReceipt(
                    worldId = active.id,
                    origin = ReviewOrigin.CHECKPOINT,
                    outcome = ReviewOutcome.APPLIED,
                    summary = label,
                    targetIds = listOf(cp.id, "entry:${snapEntry.uid}"),
                    baseRevision = baseRev,
                    resultRevision = baseRev + 1,
                    itemCount = 1
                )
            )
        }
    }

    private fun persistProposalQueue(worldId: String, items: List<QueuedProposalItem>) {
        val capped = items.take(60)
        prefs.edit().putString("proposal_queue_$worldId", ProposalQueueEngine.serializeListToJson(capped)).apply()
        _uiState.update { state ->
            if (state.activeProject?.id == worldId) state.copy(proposalQueue = capped) else state
        }
    }

    fun syncActiveProposalsIntoQueue() {
        val state = _uiState.value
        val active = state.activeProject ?: return
        val existingKeys = state.proposalQueue
            .map { Triple(it.source, it.title, it.targetEntryUid) }
            .toMutableSet()
        val additions = mutableListOf<QueuedProposalItem>()
        fun tryAdd(item: QueuedProposalItem) {
            val key = Triple(item.source, item.title, item.targetEntryUid)
            if (existingKeys.add(key)) additions.add(item)
        }

        state.deltaProposals.filterNot { it.isApplied }.forEach { delta ->
            val currentBody = delta.targetEntryUid?.let { uid -> active.lorebook.entries.find { it.uid == uid }?.content }.orEmpty()
            tryAdd(
                QueuedProposalItem(
                    worldId = active.id,
                    source = ProposalSource.CHAT_DELTA,
                    title = delta.targetEntryTitle,
                    summary = delta.changeSummary,
                    targetEntryUid = delta.targetEntryUid,
                    targetEntryTitle = delta.targetEntryTitle,
                    beforeText = currentBody,
                    afterText = delta.proposedFullContent,
                    proposedKeys = delta.proposedKeys,
                    baseRevision = active.revision
                )
            )
        }
        state.canonProfile?.suggestions.orEmpty().forEach { sug ->
            if (sug.draftContent.isNotBlank()) {
                tryAdd(
                    QueuedProposalItem(
                        worldId = active.id,
                        source = ProposalSource.CANON_EXPANDER,
                        title = sug.title,
                        summary = sug.rationale,
                        targetEntryTitle = sug.title,
                        afterText = sug.draftContent,
                        proposedKeys = sug.primaryKeys,
                        baseRevision = active.revision
                    )
                )
            }
        }
        active.activeBlueprint?.plannedEntries.orEmpty()
            .filter { it.isForged && it.forgedContent.isNotBlank() }
            .forEach { plan ->
                tryAdd(
                    QueuedProposalItem(
                        worldId = active.id,
                        source = ProposalSource.FORGE,
                        title = plan.title,
                        summary = plan.briefDirective.take(140),
                        targetEntryTitle = plan.title,
                        afterText = plan.forgedContent,
                        proposedKeys = plan.primaryKeys,
                        baseRevision = active.revision
                    )
                )
            }
        state.auditReport?.takeIf { it.project.id == active.id }?.issues.orEmpty()
            .filter { it.stableDismissKey !in state.dismissedAuditKeys }
            .take(15)
            .forEach { issue ->
                val currentBody = issue.entryUid?.let { uid -> active.lorebook.entries.find { it.uid == uid }?.content }.orEmpty()
                tryAdd(
                    QueuedProposalItem(
                        worldId = active.id,
                        source = if (issue.isAiDetected) ProposalSource.AUDIT_AI else ProposalSource.AUDIT_DETERMINISTIC,
                        title = issue.targetTitle,
                        summary = issue.proposedFixSummary,
                        targetEntryUid = issue.entryUid,
                        targetEntryTitle = issue.targetTitle,
                        beforeText = currentBody,
                        baseRevision = active.revision
                    )
                )
            }

        if (additions.isEmpty()) {
            _uiState.update { it.copy(statusBannerMessage = "Review queue is already up to date.") }
            return
        }
        persistProposalQueue(active.id, additions + state.proposalQueue)
        _uiState.update { it.copy(statusBannerMessage = "Added ${additions.size} proposal(s) to Review Queue.") }
    }

    fun setProposalQueueItemStatus(itemId: String, status: ProposalQueueStatus, dismissalReason: String = "") {
        val active = _uiState.value.activeProject ?: return
        val now = System.currentTimeMillis()
        val updated = _uiState.value.proposalQueue.map { item ->
            if (item.id == itemId) {
                item.copy(status = status, dismissalReason = dismissalReason, updatedAt = now)
            } else item
        }
        persistProposalQueue(active.id, updated)
    }

    fun rebaseConflictedQueueItem(itemId: String) {
        val active = _uiState.value.activeProject ?: return
        val now = System.currentTimeMillis()
        val updated = _uiState.value.proposalQueue.map { item ->
            if (item.id == itemId) {
                val latestBody = item.targetEntryUid?.let { uid -> active.lorebook.entries.find { it.uid == uid }?.content }.orEmpty()
                item.copy(
                    beforeText = latestBody,
                    baseRevision = active.revision,
                    status = ProposalQueueStatus.PENDING,
                    errorDetail = "",
                    updatedAt = now
                )
            } else item
        }
        persistProposalQueue(active.id, updated)
    }

    fun applyAcceptedQueuedProposals() {
        val active = _uiState.value.activeProject ?: return
        val queue = _uiState.value.proposalQueue
        val acceptedCount = queue.count { it.status == ProposalQueueStatus.ACCEPTED }
        if (acceptedCount == 0) return

        viewModelScope.launch {
            val safetyJson = withContext(Dispatchers.Default) {
                LorebookAndCardCodec.serializeProject(active)
            }
            val safetyCp = WorldCheckpoint(
                worldId = active.id,
                label = "Auto before batch review ($acceptedCount items)",
                origin = "AUTO_BEFORE_RESTORE",
                revision = active.revision,
                entryCount = active.lorebook.entries.size,
                cardCount = active.characterCards.size,
                timelineCount = active.timelineEvents.size,
                snapshotJson = safetyJson
            )
            val updatedCheckpoints = withContext(Dispatchers.IO) {
                worldCheckpointStore.saveCheckpoint(safetyCp)
            }
            val (nextProject, nextQueue) = ProposalQueueEngine.applyAcceptedItems(active, queue)
            val appliedNow = nextQueue.count {
                it.status == ProposalQueueStatus.APPLIED &&
                    queue.find { q -> q.id == it.id }?.status == ProposalQueueStatus.ACCEPTED
            }
            val blockedNow = nextQueue.count {
                (it.status == ProposalQueueStatus.CONFLICT || it.status == ProposalQueueStatus.FAILED) &&
                    queue.find { q -> q.id == it.id }?.status == ProposalQueueStatus.ACCEPTED
            }
            persistProposalQueue(active.id, nextQueue)
            val baseRev = active.revision
            if (appliedNow > 0) {
                commitProjectMutation(
                    nextProject,
                    "Applied $appliedNow queued proposal(s)" + if (blockedNow > 0) " ($blockedNow conflicted/failed)" else "",
                    immediatePersist = true
                )
                recordReviewReceipt(
                    ProjectReviewReceipt(
                        worldId = active.id,
                        origin = ReviewOrigin.ARCHITECT,
                        outcome = if (blockedNow == 0) ReviewOutcome.APPLIED else ReviewOutcome.CONFLICT,
                        summary = "Batch review applied $appliedNow item(s), $blockedNow blocked",
                        targetIds = listOf(safetyCp.id),
                        baseRevision = baseRev,
                        resultRevision = baseRev + 1,
                        itemCount = appliedNow
                    )
                )
            } else {
                _uiState.update {
                    it.copy(errorBannerMessage = "$blockedNow proposal(s) could not be applied due to conflicts or missing text.")
                }
            }
            _uiState.update { state ->
                if (state.activeProject?.id == active.id) state.copy(worldCheckpoints = updatedCheckpoints) else state
            }
        }
    }

    fun clearFinishedQueueItems() {
        val active = _uiState.value.activeProject ?: return
        val remaining = _uiState.value.proposalQueue.filterNot {
            it.status == ProposalQueueStatus.APPLIED || it.status == ProposalQueueStatus.SKIPPED
        }
        persistProposalQueue(active.id, remaining)
    }

    fun deleteWorldCheckpoint(checkpointId: String) {
        val active = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) {
                worldCheckpointStore.deleteCheckpoint(active.id, checkpointId)
            }
            _uiState.update { state ->
                if (state.activeProject?.id == active.id) state.copy(worldCheckpoints = updated) else state
            }
        }
    }

    private fun recordReviewReceipt(receipt: ProjectReviewReceipt) {
        viewModelScope.launch {
            runCatching { reviewReceiptRepository.recordReceipt(receipt) }
        }
    }

    private fun recordCommitReceiptWhenConfirmed(
        worldId: String,
        baseRevision: Long,
        save: Pair<Long, Job>,
        origin: ReviewOrigin,
        summary: String,
        targetIds: List<String> = emptyList(),
        itemCount: Int = 1
    ) {
        viewModelScope.launch {
            save.second.join()
            val confirmed = (saveCoordinator.saveStates.value[worldId]?.durableRevision ?: 0L) >= save.first
            recordReviewReceipt(
                ProjectReviewReceipt(
                    worldId = worldId,
                    origin = origin,
                    outcome = if (confirmed) ReviewOutcome.APPLIED else ReviewOutcome.FAILED,
                    summary = summary,
                    targetIds = targetIds,
                    baseRevision = baseRevision,
                    resultRevision = if (confirmed) save.first else null,
                    itemCount = itemCount,
                    errorDetail = if (confirmed) null else "Save could not be confirmed"
                )
            )
        }
    }

    fun loadLorebookTableReadDraft(worldId: String): LorebookTableReadDraft {
        val stored = prefs.getString("lorebook_table_read_$worldId", null) ?: return LorebookTableReadDraft()
        return LorebookTableReadDraft.deserializeFromJson(stored) ?: LorebookTableReadDraft()
    }

    fun saveLorebookTableReadDraft(worldId: String, draft: LorebookTableReadDraft) {
        prefs.edit().putString("lorebook_table_read_$worldId", draft.serializeToJson()).apply()
    }

    fun cancelLorebookTableReadAiAssist() {
        lorebookTableReadAiJob?.cancel()
        lorebookTableReadAiJob = null
    }

    fun requestLorebookTableReadAiAssist(
        worldId: String,
        draft: LorebookTableReadDraft,
        onResult: (Result<LorebookTableReadDraft>) -> Unit
    ) {
        lorebookTableReadAiJob?.cancel()
        val project = _uiState.value.projects.find { it.id == worldId }
        if (project == null) {
            onResult(Result.failure(IllegalStateException("World is no longer available.")))
            return
        }
        lorebookTableReadAiJob = viewModelScope.launch {
            startBackgroundAiTask("Lorebook Table Read AI", "Suggesting world details…")
            try {
                val aiResult = withContext(Dispatchers.IO) {
                    GeminiLoreService.assistLorebookTableReadDraft(project, draft)
                }
                val reasoning = GeminiLoreService.currentReasoningSnapshot()
                if (_uiState.value.activeProject?.id != worldId) {
                    onResult(Result.failure(CancellationException("Active world changed.")))
                    return@launch
                }
                val merged = draft.mergeAiSuggestions(aiResult.suggestions, aiResult.followUpQuestion)
                saveLorebookTableReadDraft(worldId, merged)
                val diffLines = aiResult.suggestions.entries.take(8).joinToString("\n") { (k, v) ->
                    "• ${k.name}: ${v.take(120).replace("\n", " ")}"
                }
                recordAiActionInArchitectHistory(
                    projectId = worldId,
                    actionTitle = "Lorebook Table Read AI Assist",
                    responseSummary = "Generated ${aiResult.suggestions.size} suggestion(s)" +
                        if (aiResult.followUpQuestion.isNotBlank()) "\nFollow-up: ${aiResult.followUpQuestion}" else "",
                    reasoningText = reasoning,
                    diffSummary = diffLines
                )
                onResult(Result.success(merged))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                onResult(Result.failure(error))
            } finally {
                stopBackgroundAiTask()
            }
        }
    }

    fun commitLorebookTableReadToForge(
        base: ProjectReviewBase,
        draft: LorebookTableReadDraft,
        approval: LorebookTableReadApproval? = null,
        onResult: (Boolean) -> Unit
    ) {
        val project = _uiState.value.activeProject
        val handoff = draft.toForgeHandoff()?.let { full ->
            full.filterApproved(approval ?: full.defaultApproval())
        }
        if (project == null || handoff == null || !base.matches(project)) {
            if (project != null && handoff != null && !base.matches(project)) {
                recordReviewReceipt(
                    ProjectReviewReceipt(
                        worldId = project.id,
                        origin = ReviewOrigin.TABLE_READ,
                        outcome = ReviewOutcome.CONFLICT,
                        summary = "Blocked stale Lorebook Table Read handoff",
                        targetIds = listOf(draft.id),
                        baseRevision = base.revision,
                        itemCount = maxOf(1, handoff.pillars.size),
                        errorDetail = "World moved to revision ${project.revision}"
                    )
                )
            }
            _uiState.update { it.copy(errorBannerMessage = "The world changed. Reopen the review before sending to Forge.") }
            onResult(false)
            return
        }

        val alreadyApplied = handoff.applyTo(project) == project
        val persisted = (saveCoordinator.saveStates.value[project.id]?.durableRevision ?: project.revision) >= project.revision
        val save = if (!alreadyApplied) {
            val candidate = base.prepare(project, listOf(handoff)) { world, brief ->
                brief.applyTo(world)
            } ?: run { onResult(false); return }
            commitProjectMutation(candidate, "Prepared Forge draft from Lorebook Table Read", immediatePersist = true)
                ?: run { onResult(false); return }
        } else if (!persisted) {
            commitProjectMutation(project, recordUndo = false, immediatePersist = true)
                ?: run { onResult(false); return }
        } else null

        viewModelScope.launch {
            save?.second?.join()
            val confirmed = if (save != null) {
                (saveCoordinator.saveStates.value[project.id]?.durableRevision ?: 0L) >= save.first
            } else alreadyApplied && persisted
            recordReviewReceipt(
                ProjectReviewReceipt(
                    worldId = project.id,
                    origin = ReviewOrigin.TABLE_READ,
                    outcome = if (confirmed) ReviewOutcome.APPLIED else ReviewOutcome.FAILED,
                    summary = "Sent Lorebook Table Read (${handoff.pillars.size} pillar(s), ${handoff.starterIdeas.size} starter idea(s)) to Forge",
                    targetIds = listOf(draft.id),
                    baseRevision = base.revision,
                    resultRevision = if (confirmed) (save?.first ?: project.revision) else null,
                    itemCount = maxOf(1, handoff.pillars.size + handoff.starterIdeas.size),
                    errorDetail = if (confirmed) null else "Forge handoff save could not be confirmed"
                )
            )
            if (confirmed && loadLorebookTableReadDraft(project.id) == draft) {
                prefs.edit().remove("lorebook_table_read_${project.id}").apply()
            }
            if (confirmed && _uiState.value.activeProject?.id == project.id) {
                _uiState.update {
                    it.copy(
                        rawIdeaInput = handoff.premiseSummary.ifBlank { it.rawIdeaInput },
                        forgeStage = 0
                    )
                }
                setMainTab(MainWorkspaceTab.FORGE)
            } else if (!confirmed) {
                _uiState.update { it.copy(errorBannerMessage = "The Forge handoff could not be confirmed. Your Table Read draft is available to retry.") }
            }
            onResult(confirmed)
        }
    }

    private fun tableReadDraftKey(worldId: String, targetCardId: String?): String =
        if (targetCardId.isNullOrBlank()) "table_read_$worldId" else "table_read_${worldId}_card_$targetCardId"

    fun loadTableReadDraft(worldId: String, targetCardId: String? = null): TableReadDraft {
        val key = tableReadDraftKey(worldId, targetCardId)
        val stored = prefs.getString(key, null)
        if (stored != null) {
            TableReadDraft.deserializeFromJson(stored)?.let { return it }
        }
        if (!targetCardId.isNullOrBlank()) {
            val card = _uiState.value.projects.find { it.id == worldId }?.characterCards?.find { it.id == targetCardId }
            if (card != null) return TableReadDraft.fromExistingCard(card)
            return TableReadDraft(id = targetCardId, targetCardId = targetCardId)
        }
        return TableReadDraft()
    }

    fun saveTableReadDraft(worldId: String, draft: TableReadDraft) {
        prefs.edit().putString(tableReadDraftKey(worldId, draft.targetCardId), draft.serializeToJson()).apply()
    }

    fun cancelTableReadAiAssist() {
        tableReadAiJob?.cancel()
        tableReadAiJob = null
    }

    fun requestTableReadAiAssist(
        worldId: String,
        draft: TableReadDraft,
        onResult: (Result<TableReadDraft>) -> Unit
    ) {
        tableReadAiJob?.cancel()
        val project = _uiState.value.projects.find { it.id == worldId }
        if (project == null) {
            onResult(Result.failure(IllegalStateException("World is no longer available.")))
            return
        }
        tableReadAiJob = viewModelScope.launch {
            startBackgroundAiTask("Character Table Read AI", "Suggesting character details…")
            try {
                val aiResult = withContext(Dispatchers.IO) {
                    GeminiLoreService.assistTableReadDraft(project, draft)
                }
                val reasoning = GeminiLoreService.currentReasoningSnapshot()
                if (_uiState.value.activeProject?.id != worldId) {
                    onResult(Result.failure(CancellationException("Active world changed.")))
                    return@launch
                }
                val merged = draft.mergeAiSuggestions(aiResult.suggestions, aiResult.followUpQuestion)
                saveTableReadDraft(worldId, merged)
                val diffLines = aiResult.suggestions.entries.take(8).joinToString("\n") { (k, v) ->
                    "• ${k.name}: ${v.take(120).replace("\n", " ")}"
                }
                recordAiActionInArchitectHistory(
                    projectId = worldId,
                    actionTitle = "Character Table Read AI Assist",
                    responseSummary = "Generated ${aiResult.suggestions.size} suggestion(s)" +
                        if (aiResult.followUpQuestion.isNotBlank()) "\nFollow-up: ${aiResult.followUpQuestion}" else "",
                    reasoningText = reasoning,
                    diffSummary = diffLines
                )
                onResult(Result.success(merged))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                onResult(Result.failure(error))
            } finally {
                stopBackgroundAiTask()
            }
        }
    }

    fun commitTableReadCard(
        base: ProjectReviewBase,
        draft: TableReadDraft,
        approvedFields: Set<TableReadQuestion>? = null,
        onResult: (Boolean) -> Unit
    ) {
        val project = _uiState.value.activeProject
        val targetCardId = draft.targetCardId
        if (targetCardId != null) {
            if (project == null || !base.matches(project)) {
                if (project != null && !base.matches(project)) {
                    recordReviewReceipt(
                        ProjectReviewReceipt(
                            worldId = project.id,
                            origin = ReviewOrigin.TABLE_READ,
                            outcome = ReviewOutcome.CONFLICT,
                            summary = "Blocked stale Table Read expansion",
                            targetIds = listOf(targetCardId),
                            baseRevision = base.revision,
                            itemCount = 1,
                            errorDetail = "World moved to revision ${project.revision}"
                        )
                    )
                }
                _uiState.update { it.copy(errorBannerMessage = "The world changed. Reopen the review before applying this expansion.") }
                onResult(false)
                return
            }
            val existingCard = project.characterCards.find { it.id == targetCardId }
            if (existingCard == null) {
                recordReviewReceipt(
                    ProjectReviewReceipt(
                        worldId = project.id,
                        origin = ReviewOrigin.TABLE_READ,
                        outcome = ReviewOutcome.CONFLICT,
                        summary = "Blocked Table Read expansion: target card was deleted",
                        targetIds = listOf(targetCardId),
                        baseRevision = base.revision,
                        itemCount = 1,
                        errorDetail = "Target character card no longer exists"
                    )
                )
                _uiState.update { it.copy(errorBannerMessage = "Target character card was deleted.") }
                onResult(false)
                return
            }
            val fields = approvedFields ?: TableReadQuestion.entries.toSet()
            val updatedCard = draft.applyToExistingCard(existingCard, fields)
            val persisted = (saveCoordinator.saveStates.value[project.id]?.durableRevision ?: project.revision) >= project.revision
            val save = if (updatedCard != null) {
                val candidate = base.prepare(project, listOf(updatedCard)) { world, card ->
                    world.copy(characterCards = world.characterCards.map { if (it.id == card.id) card else it })
                } ?: run { onResult(false); return }
                commitProjectMutation(candidate, "Expanded '${updatedCard.name}' via Table Read", immediatePersist = true)
            } else if (!persisted) {
                commitProjectMutation(project, recordUndo = false, immediatePersist = true)
            } else null

            viewModelScope.launch {
                save?.second?.join()
                val confirmed = if (save != null) {
                    (saveCoordinator.saveStates.value[project.id]?.durableRevision ?: 0L) >= save.first
                } else persisted
                val cardName = (updatedCard ?: existingCard).name
                recordReviewReceipt(
                    ProjectReviewReceipt(
                        worldId = project.id,
                        origin = ReviewOrigin.TABLE_READ,
                        outcome = if (confirmed) ReviewOutcome.APPLIED else ReviewOutcome.FAILED,
                        summary = if (confirmed) "Expanded character card '$cardName' via Table Read" else "Failed to confirm Table Read expansion for '$cardName'",
                        targetIds = listOf(targetCardId),
                        baseRevision = base.revision,
                        resultRevision = if (confirmed) (save?.first ?: project.revision) else null,
                        itemCount = maxOf(1, fields.size),
                        errorDetail = if (confirmed) null else "Card expansion save could not be confirmed"
                    )
                )
                if (confirmed && loadTableReadDraft(project.id, targetCardId) == draft) {
                    prefs.edit().remove(tableReadDraftKey(project.id, targetCardId)).apply()
                }
                if (confirmed && _uiState.value.activeProject?.id == project.id) {
                    setMainTab(MainWorkspaceTab.STUDIO)
                    setStudioSubMode(StudioSubMode.CHARACTER_CARDS)
                    openCardFullScreenEditor(targetCardId)
                } else if (!confirmed) {
                    _uiState.update { it.copy(errorBannerMessage = "The card expansion save could not be confirmed. Your Table Read draft is available to retry.") }
                }
                onResult(confirmed)
            }
            return
        }

        val card = draft.toCard()
        if (project == null || card == null || !base.matches(project)) {
            if (project != null && card != null && !base.matches(project)) {
                recordReviewReceipt(
                    ProjectReviewReceipt(
                        worldId = project.id,
                        origin = ReviewOrigin.TABLE_READ,
                        outcome = ReviewOutcome.CONFLICT,
                        summary = "Blocked stale Table Read save for '${card.name}'",
                        targetIds = listOf(card.id),
                        baseRevision = base.revision,
                        itemCount = 1,
                        errorDetail = "World moved to revision ${project.revision}"
                    )
                )
            }
            _uiState.update { it.copy(errorBannerMessage = "The world changed. Reopen the review before saving this draft.") }
            onResult(false)
            return
        }
        val existing = project.characterCards.find { it.id == card.id }
        val persisted = (saveCoordinator.saveStates.value[project.id]?.durableRevision ?: project.revision) >= project.revision
        val save = if (existing == null) {
            val candidate = base.prepare(project, listOf(card)) { world, newCard ->
                world.copy(characterCards = world.characterCards + newCard)
            } ?: run { onResult(false); return }
            commitProjectMutation(candidate, immediatePersist = true)
        } else if (!persisted) {
            commitProjectMutation(project, recordUndo = false, immediatePersist = true)
        } else null

        viewModelScope.launch {
            save?.second?.join()
            val confirmed = if (save != null) {
                (saveCoordinator.saveStates.value[project.id]?.durableRevision ?: 0L) >= save.first
            } else existing != null && persisted
            val current = _uiState.value.projects.find { it.id == project.id }
            val saved = confirmed && current?.characterCards?.any { it.id == card.id } == true
            if (saved) {
                recordReviewReceipt(
                    ProjectReviewReceipt(
                        worldId = project.id,
                        origin = ReviewOrigin.TABLE_READ,
                        outcome = ReviewOutcome.APPLIED,
                        summary = "Created character card '${card.name}' via Table Read",
                        targetIds = listOf(card.id),
                        baseRevision = base.revision,
                        resultRevision = save?.first ?: project.revision,
                        itemCount = 1
                    )
                )
            } else {
                recordReviewReceipt(
                    ProjectReviewReceipt(
                        worldId = project.id,
                        origin = ReviewOrigin.TABLE_READ,
                        outcome = ReviewOutcome.FAILED,
                        summary = "Failed to confirm Table Read card '${card.name}'",
                        targetIds = listOf(card.id),
                        baseRevision = base.revision,
                        itemCount = 1,
                        errorDetail = "Card save could not be confirmed"
                    )
                )
            }
            if (saved && loadTableReadDraft(project.id) == draft) {
                prefs.edit().remove("table_read_${project.id}").apply()
            }
            if (saved && _uiState.value.activeProject?.id == project.id) {
                setMainTab(MainWorkspaceTab.STUDIO)
                setStudioSubMode(StudioSubMode.CHARACTER_CARDS)
                openCardFullScreenEditor(card.id)
            } else if (!saved) {
                _uiState.update { it.copy(errorBannerMessage = "The card save could not be confirmed. Your Table Read draft is available to retry.") }
            }
            onResult(saved)
        }
    }

    fun addNewCharacterCard() {
        val active = _uiState.value.activeProject ?: return
        val newCard = CharacterCardV2(
            name = "New Persona ${active.characterCards.size + 1}",
            roleTitle = "Notable Figure of ${active.name}",
            factionAffiliation = active.lorebook.entries.firstOrNull { it.classifyType() == EntryTemplateType.FACTION }?.comment.orEmpty(),
            description = "{{char}} is a key figure within ${active.name} (${active.genre}).",
            personality = "Observant, strong-willed, and deeply entangled in the central tensions of ${active.name}.",
            scenario = "{{user}} crosses paths with {{char}} inside ${active.name}.",
            firstMes = "*The atmosphere of ${active.name} settles around you as {{char}} regards you with a measured gaze.*\n\n\"You chose an interesting hour to arrive. Tell me what brings you here.\"",
            mesExample = "<START>\n{{user}}: \"Who do you really answer to?\"\n{{char}}: \"In ${active.name}, everyone answers to the ledger eventually.\"",
            tags = listOf(active.genre.lowercase(), "lumiverse", "charx")
        )
        val updatedCards = active.characterCards + newCard
        commitProjectMutation(
            active.copy(characterCards = updatedCards),
            "Created CHARX / CCV3 Character Card '${newCard.name}'",
            immediatePersist = true
        )
        _uiState.update {
            it.copy(
                studioSubMode = StudioSubMode.CHARACTER_CARDS,
                selectedCardId = newCard.id,
                isEditingCardFullScreen = true
            )
        }
    }

    fun updateCharacterCard(updated: CharacterCardV2) {
        val active = _uiState.value.activeProject ?: return
        val stamped = updated.copy(modificationDate = System.currentTimeMillis() / 1000L)
        val newCards = active.characterCards.map { if (it.id == stamped.id) stamped else it }
        commitProjectMutation(active.copy(characterCards = newCards), recordUndo = false)
    }

    fun loadCardPortraitBytes(card: CharacterCardV2): ByteArray? {
        return assetRepository.loadAssetBytes(card.portraitAssetHash)
    }

    fun updateActiveCardPortraitBytes(rawBytes: ByteArray) {
        val active = _uiState.value.activeProject ?: return
        val card = _uiState.value.activeCard ?: return
        if (rawBytes.isEmpty()) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val isPng = rawBytes.size > 8 && rawBytes[0] == 0x89.toByte() && rawBytes[1] == 0x50.toByte()
            val normalizedPng = if (isPng) {
                LorebookAndCardCodec.cleanExistingCardMetadataFromPng(rawBytes)
            } else {
                runCatching {
                    val bmp = android.graphics.BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                    if (bmp != null) {
                        val out = java.io.ByteArrayOutputStream()
                        bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                        out.toByteArray()
                    } else rawBytes
                }.getOrDefault(rawBytes)
            }
            val hash = assetRepository.storeAssetBytes(normalizedPng)
            val updatedCard = card.copy(
                portraitAssetHash = hash,
                modificationDate = System.currentTimeMillis() / 1000L
            )
            val newCards = active.characterCards.map { if (it.id == updatedCard.id) updatedCard else it }
            commitProjectMutation(
                active.copy(characterCards = newCards),
                toastMessage = "Updated custom portrait artwork for '${card.name}' (${normalizedPng.size / 1024} KB preserved)",
                immediatePersist = true
            )
        }
    }

    fun clearActiveCardCustomPortrait() {
        val active = _uiState.value.activeProject ?: return
        val card = _uiState.value.activeCard ?: return
        if (card.portraitAssetHash.isBlank()) return
        val updatedCard = card.copy(
            portraitAssetHash = "",
            modificationDate = System.currentTimeMillis() / 1000L
        )
        val newCards = active.characterCards.map { if (it.id == updatedCard.id) updatedCard else it }
        commitProjectMutation(
            active.copy(characterCards = newCards),
            toastMessage = "Reset '${card.name}' to procedural card portrait",
            immediatePersist = true
        )
    }

    fun deleteCharacterCard(cardId: String) {
        val active = _uiState.value.activeProject ?: return
        val remaining = active.characterCards.filterNot { it.id == cardId }
        commitProjectMutation(
            active.copy(characterCards = remaining),
            "Deleted Character Card",
            immediatePersist = true
        )
        _uiState.update { it.copy(selectedCardId = remaining.firstOrNull()?.id) }
    }

    fun promoteEntryToCharacterCard(entry: STEntry) {
        val active = _uiState.value.activeProject ?: return
        val existingCard = active.characterCards.find { it.linkedLoreEntryUid == entry.uid }
        if (existingCard != null) {
            _uiState.update {
                it.copy(
                    studioSubMode = StudioSubMode.CHARACTER_CARDS,
                    selectedCardId = existingCard.id,
                    statusBannerMessage = "Opened linked Character Card '${existingCard.name}'"
                )
            }
            return
        }
        val promoted = CharacterCardV2.fromLoreEntry(entry, active.name, active.genre)
        commitProjectMutation(
            active.copy(characterCards = active.characterCards + promoted),
            "Promoted '${entry.comment}' to CHARX / CCV3 Character Card!",
            immediatePersist = true
        )
        _uiState.update {
            it.copy(
                studioSubMode = StudioSubMode.CHARACTER_CARDS,
                selectedCardId = promoted.id
            )
        }
    }

    fun syncCharacterCardWithLorebook(card: CharacterCardV2) {
        val active = _uiState.value.activeProject ?: return
        val entries = active.lorebook.entries.toMutableList()
        // M-CC-02: Match strictly by linkedLoreEntryUid so name prefixes (e.g. "Finch" vs "Finch (bird)") never collide.
        val existingIdx = card.linkedLoreEntryUid?.let { uid -> entries.indexOfFirst { it.uid == uid } } ?: -1

        val syncedUid: Int
        if (existingIdx >= 0) {
            val existing = entries[existingIdx]
            syncedUid = existing.uid
            entries[existingIdx] = card.toLoreEntry(syncedUid, existing)
        } else {
            syncedUid = (entries.maxOfOrNull { it.uid } ?: 100) + 1
            entries.add(card.toLoreEntry(syncedUid).copy(displayIndex = entries.size))
        }

        val updatedCards = active.characterCards.map {
            if (it.id == card.id) card.copy(linkedLoreEntryUid = syncedUid) else it
        }
        commitProjectMutation(
            active.copy(
                lorebook = active.lorebook.copy(entries = entries),
                characterCards = updatedCards
            ),
            "Synchronized '${card.name}' ↔ Lorebook Entry #$syncedUid",
            immediatePersist = true
        )
    }

    // --- 4-Stage Hybrid Agentic Forge Pipeline ---
    fun setForgeStage(stage: Int) {
        _uiState.update { it.copy(forgeStage = stage.coerceIn(0, 3)) }
    }

    fun updatePremiseWizard(updated: PremiseWizardState) {
        val active = _uiState.value.activeProject ?: return
        val oldWiz = active.wizardState
        val removedPillars = oldWiz.storyPillars.filter { oldPillar ->
            updated.storyPillars.none { it.id == oldPillar.id }
        }
        val addedPillars = updated.storyPillars.filter { newPillar ->
            oldWiz.storyPillars.none { it.id == newPillar.id }
        }
        val removedLocks = oldWiz.lockedCanonEntities - updated.lockedCanonEntities.toSet()
        val addedLocks = updated.lockedCanonEntities - oldWiz.lockedCanonEntities.toSet()

        val shouldRecordUndo = removedPillars.isNotEmpty() ||
            addedPillars.isNotEmpty() ||
            removedLocks.isNotEmpty() ||
            addedLocks.isNotEmpty()

        val statusMessage = when {
            removedPillars.size == 1 ->
                "Removed Story Pillar '${removedPillars.first().title}' (use Undo to restore)"
            removedPillars.size > 1 ->
                "Removed ${removedPillars.size} Story Pillars (use Undo to restore)"
            removedLocks.size == 1 ->
                "Unlocked '${removedLocks.first()}' (use Undo to restore)"
            removedLocks.size > 1 ->
                "Cleared ${removedLocks.size} locked canon names (use Undo to restore)"
            else -> null
        }

        commitProjectMutation(
            mutated = active.copy(wizardState = updated),
            toastMessage = statusMessage,
            recordUndo = shouldRecordUndo,
            immediatePersist = shouldRecordUndo
        )
    }

    fun updateForgeConfig(updated: ForgeConfig) {
        val active = _uiState.value.activeProject ?: return
        val modulesChanged = active.forgeConfig.enabledModules != updated.enabledModules ||
            active.forgeConfig.enabledCustomModuleIds != updated.enabledCustomModuleIds
        commitProjectMutation(
            mutated = active.copy(forgeConfig = updated),
            recordUndo = modulesChanged
        )
    }

    fun generateScenarioSeedFromWizard() {
        val active = _uiState.value.activeProject ?: return
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyStepLabel = "Synthesizing Scenario Seed...") }
            val res = GeminiLoreService.generatePremiseSeed(active.wizardState, _uiState.value.useMockAiMode)
            res.fold(
                onSuccess = { seedMd ->
                    val snapshot = PremiseSnapshot(
                        title = "${active.wizardState.genre} (${active.wizardState.era})",
                        premiseText = seedMd,
                        wizardState = active.wizardState
                    )
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            generatedSeedMarkdown = seedMd,
                            premiseHistory = (listOf(snapshot) + it.premiseHistory).take(15),
                            statusBannerMessage = "Scenario Seed synthesized!"
                        )
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) return@fold
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorBannerMessage = err.localizedMessage ?: "Failed to generate scenario seed."
                        )
                    }
                }
            )
        }
    }

    fun runWorldDnaAnalysis() {
        val active = _uiState.value.activeProject ?: return
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            val syncedIdea = _uiState.value.rawIdeaInput.ifBlank { active.wizardState.freeformScenario }
            val existingCuratedEntities = active.dnaAnalysis?.extractedEntities.orEmpty()
                .filter { GeminiLoreService.isGenuineInWorldEntityName(it.name) }
            val initialExtracted = if (existingCuratedEntities.isNotEmpty()) {
                existingCuratedEntities.filter { it.enabled }.map { it.name }
            } else {
                GeminiLoreService.extractCanonEntitiesFromText(syncedIdea, active.name).distinct()
            }
            val (inferredArch, inferredPillars) = GeminiLoreService.inferStoryArchetypeAndPillars(
                worldName = active.name,
                rawText = syncedIdea.ifBlank { active.wizardState.conflict },
                genreHint = active.wizardState.genre,
                lockedEntities = initialExtracted
            )
            val cleanWiz = active.wizardState.copy(
                freeformScenario = syncedIdea,
                conflict = syncedIdea.ifBlank { active.wizardState.conflict },
                storyArchetype = inferredArch,
                lockedCanonEntities = initialExtracted,
                storyPillars = inferredPillars,
                mustInclude = if (initialExtracted.isNotEmpty()) {
                    "Preserve verbatim: ${initialExtracted.joinToString(", ")}"
                } else {
                    ""
                }
            )
            _uiState.update { it.copy(isBusy = true, busyStepLabel = "Extracting World DNA & Core Entities...") }
            val res = GeminiLoreService.analyzePremiseDna(cleanWiz, _uiState.value.useMockAiMode)
            val fallbackDna = res.getOrElse { err ->
                if (err is CancellationException) return@launch
                GeminiLoreService.analyzePremiseDna(cleanWiz, useMockMode = true).getOrElse {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorBannerMessage = err.localizedMessage ?: "World DNA extraction failed."
                        )
                    }
                    return@launch
                }
            }
            val unifiedEntities = fallbackDna.extractedEntities
                .filter { GeminiLoreService.isGenuineInWorldEntityName(it.name) }
                .distinctBy { it.name.lowercase() }
            val freshLocked = unifiedEntities
                .filter { it.enabled }
                .map { it.name.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
            val (_, refreshedPillars) = GeminiLoreService.inferStoryArchetypeAndPillars(
                worldName = active.name,
                rawText = syncedIdea.ifBlank { cleanWiz.conflict },
                genreHint = cleanWiz.genre,
                lockedEntities = freshLocked
            )
            val updatedWiz = cleanWiz.copy(
                storyArchetype = inferredArch,
                lockedCanonEntities = freshLocked,
                storyPillars = refreshedPillars,
                mustInclude = if (freshLocked.isNotEmpty()) {
                    "Preserve verbatim: ${freshLocked.joinToString(", ")}"
                } else {
                    ""
                }
            )
            commitProjectMutation(
                active.copy(
                    wizardState = updatedWiz,
                    dnaAnalysis = fallbackDna.copy(extractedEntities = unifiedEntities),
                    activeBlueprint = null
                ),
                "Extracted World DNA (${unifiedEntities.size} core entities, ${updatedWiz.storyPillars.size} story pillars)",
                immediatePersist = true
            )
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    private fun syncWizardWithCoreEntities(
        wizard: PremiseWizardState,
        entities: List<WorldDnaEntity>
    ): PremiseWizardState {
        val enabledNames = entities
            .filter { it.enabled }
            .map { it.name.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        return wizard.copy(
            lockedCanonEntities = enabledNames,
            mustInclude = if (enabledNames.isNotEmpty()) {
                "Preserve verbatim: ${enabledNames.joinToString(", ")}"
            } else {
                ""
            }
        )
    }

    fun addExtractedDnaEntity(
        name: String,
        type: EntryTemplateType,
        importance: String,
        summary: String
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val active = _uiState.value.activeProject ?: return
        val currentDna = active.dnaAnalysis ?: WorldDnaAnalysis(
            logline = active.wizardState.conflict.ifBlank { active.description },
            settingSummary = active.wizardState.vibes.ifBlank { active.tone },
            coreConflict = active.wizardState.conflict,
            extractedEntities = buildUnifiedCoreEntities(active.wizardState, null)
        )
        val newEntity = WorldDnaEntity(
            name = cleanName,
            type = type,
            importance = importance.ifBlank { "CORE" },
            summary = summary.trim().ifBlank { "Author-added core entity." },
            enabled = true
        )
        val updatedEntities = (currentDna.extractedEntities + newEntity)
            .distinctBy { it.name.lowercase() }
        val updatedWiz = syncWizardWithCoreEntities(active.wizardState, updatedEntities)
        commitProjectMutation(
            active.copy(
                wizardState = updatedWiz,
                dnaAnalysis = currentDna.copy(extractedEntities = updatedEntities)
            ),
            "Added core entity '$cleanName' (${type.label})",
            immediatePersist = true
        )
    }

    fun updateExtractedDnaEntity(index: Int, updated: WorldDnaEntity) {
        val cleanName = updated.name.trim()
        if (cleanName.isBlank()) return
        val active = _uiState.value.activeProject ?: return
        val dna = active.dnaAnalysis ?: WorldDnaAnalysis(
            logline = active.wizardState.conflict.ifBlank { active.description },
            settingSummary = active.wizardState.vibes.ifBlank { active.tone },
            coreConflict = active.wizardState.conflict,
            extractedEntities = buildUnifiedCoreEntities(active.wizardState, null)
        )
        if (index !in dna.extractedEntities.indices) return
        val updatedEntities = dna.extractedEntities.toMutableList().apply {
            this[index] = updated.copy(name = cleanName, summary = updated.summary.trim())
        }
        val updatedWiz = syncWizardWithCoreEntities(active.wizardState, updatedEntities)
        commitProjectMutation(
            active.copy(
                wizardState = updatedWiz,
                dnaAnalysis = dna.copy(extractedEntities = updatedEntities)
            ),
            "Updated core entity '$cleanName'",
            immediatePersist = true
        )
    }

    fun toggleExtractedDnaEntity(index: Int) {
        val active = _uiState.value.activeProject ?: return
        val dna = active.dnaAnalysis ?: WorldDnaAnalysis(
            logline = active.wizardState.conflict.ifBlank { active.description },
            settingSummary = active.wizardState.vibes.ifBlank { active.tone },
            coreConflict = active.wizardState.conflict,
            extractedEntities = buildUnifiedCoreEntities(active.wizardState, null)
        )
        if (index !in dna.extractedEntities.indices) return
        val target = dna.extractedEntities[index]
        val nextEnabled = !target.enabled
        val updatedEntities = dna.extractedEntities.toMutableList().apply {
            this[index] = target.copy(enabled = nextEnabled)
        }
        val updatedWiz = syncWizardWithCoreEntities(active.wizardState, updatedEntities)
        val statusMsg = if (nextEnabled) {
            "Included '${target.name}' in Stage 2 Blueprint"
        } else {
            "Excluded '${target.name}' from Stage 2 Blueprint"
        }
        commitProjectMutation(
            active.copy(
                wizardState = updatedWiz,
                dnaAnalysis = dna.copy(extractedEntities = updatedEntities)
            ),
            statusMsg,
            immediatePersist = true
        )
    }

    fun deleteExtractedDnaEntity(index: Int) {
        val active = _uiState.value.activeProject ?: return
        val dna = active.dnaAnalysis ?: WorldDnaAnalysis(
            logline = active.wizardState.conflict.ifBlank { active.description },
            settingSummary = active.wizardState.vibes.ifBlank { active.tone },
            coreConflict = active.wizardState.conflict,
            extractedEntities = buildUnifiedCoreEntities(active.wizardState, null)
        )
        if (index !in dna.extractedEntities.indices) return
        val removed = dna.extractedEntities[index]
        val updatedEntities = dna.extractedEntities.filterIndexed { idx, _ -> idx != index }
        val updatedWiz = syncWizardWithCoreEntities(active.wizardState, updatedEntities)
        commitProjectMutation(
            active.copy(
                wizardState = updatedWiz,
                dnaAnalysis = dna.copy(extractedEntities = updatedEntities)
            ),
            "Removed '${removed.name}' from Core Entities",
            immediatePersist = true
        )
    }

    fun clearDisabledOrAllCoreEntities(onlyDisabled: Boolean = false) {
        val active = _uiState.value.activeProject ?: return
        val dna = active.dnaAnalysis ?: return
        val updatedEntities = if (onlyDisabled) {
            dna.extractedEntities.filter { it.enabled }
        } else {
            emptyList()
        }
        val updatedWiz = syncWizardWithCoreEntities(active.wizardState, updatedEntities)
        commitProjectMutation(
            active.copy(
                wizardState = updatedWiz,
                dnaAnalysis = dna.copy(extractedEntities = updatedEntities)
            ),
            if (onlyDisabled) "Removed unchecked entities" else "Cleared Core Entities list",
            immediatePersist = true
        )
    }

    fun toggleDnaRecommendation(recId: String) {
        val active = _uiState.value.activeProject ?: return
        val dna = active.dnaAnalysis ?: return
        val updatedRecs = dna.recommendations.map { rec ->
            if (rec.id == recId) rec.copy(selected = !rec.selected) else rec
        }
        commitProjectMutation(
            active.copy(dnaAnalysis = dna.copy(recommendations = updatedRecs)),
            recordUndo = false,
            immediatePersist = true
        )
    }

    fun applyDnaRecommendations() {
        val active = _uiState.value.activeProject ?: return
        val syncedIdea = _uiState.value.rawIdeaInput.ifBlank { active.wizardState.freeformScenario }
        var wiz = if (syncedIdea.isNotBlank() && active.wizardState.freeformScenario != syncedIdea) {
            active.wizardState.copy(freeformScenario = syncedIdea)
        } else {
            active.wizardState
        }

        // Unify Core Entities strictly from user-curated DNA list (never re-scraping deleted words)
        val curatedEntities = if (active.dnaAnalysis != null) {
            active.dnaAnalysis.extractedEntities
        } else {
            buildUnifiedCoreEntities(wiz, null)
        }
        wiz = syncWizardWithCoreEntities(wiz, curatedEntities)

        // Ensure story pillars exist even if user clicked Apply directly
        if (wiz.storyPillars.isEmpty() && syncedIdea.isNotBlank()) {
            val (arch, pillars) = GeminiLoreService.inferStoryArchetypeAndPillars(
                active.name,
                syncedIdea,
                wiz.genre,
                wiz.lockedCanonEntities
            )
            wiz = wiz.copy(
                storyArchetype = wiz.storyArchetype.ifBlank { arch },
                storyPillars = pillars
            )
        }

        val currentRecs = active.dnaAnalysis?.recommendations.orEmpty()
        val isLegacySingleFallback = currentRecs.size == 1 && currentRecs.first().title == "Enable Lexicon & Dynamic Triggers"
        val recommendations = if (currentRecs.isNotEmpty() && !isLegacySingleFallback) {
            currentRecs
        } else {
            GeminiLoreService.buildStoryTailoredRecommendations(
                archetype = wiz.storyArchetype,
                rawText = syncedIdea.ifBlank { wiz.conflict },
                genre = wiz.genre,
                pillars = wiz.storyPillars
            )
        }

        var cfg = active.forgeConfig
        val selectedRecs = recommendations.filter { it.selected }
        selectedRecs.forEach { rec ->
            if (rec.recommendedModulesSet != null && rec.recommendedModulesSet.isNotEmpty()) {
                cfg = cfg.copy(enabledModules = rec.recommendedModulesSet)
            }
            if (rec.modulesToDisable.isNotEmpty()) {
                val trimmed = (cfg.enabledModules - rec.modulesToDisable).ifEmpty {
                    setOf(com.example.model.ForgeModule.CHARACTERS, com.example.model.ForgeModule.LOCATIONS)
                }
                cfg = cfg.copy(enabledModules = trimmed)
            }
            if (rec.moduleToEnable != null) {
                cfg = cfg.copy(enabledModules = cfg.enabledModules + rec.moduleToEnable)
            }
            if (rec.recommendedSpeculativeMode != null) {
                wiz = wiz.copy(speculativeMode = rec.recommendedSpeculativeMode)
            }
            if (rec.sliderKey != null && rec.sliderTargetValue != null) {
                val axes = cfg.toneAxes.toMutableMap()
                axes[rec.sliderKey] = rec.sliderTargetValue
                cfg = cfg.copy(toneAxes = axes)
            }
        }
        // If no recommendation explicitly replaced the module set, ensure all Story Pillar target modules are enabled
        if (selectedRecs.none { it.recommendedModulesSet != null } && wiz.storyPillars.isNotEmpty()) {
            val pillarModules = (wiz.storyPillars.map { it.targetModule }.toSet() +
                com.example.model.ForgeModule.CHARACTERS +
                com.example.model.ForgeModule.LOCATIONS)
            cfg = cfg.copy(enabledModules = cfg.enabledModules + pillarModules)
        }

        val updatedDna = (active.dnaAnalysis ?: WorldDnaAnalysis(
            logline = wiz.conflict,
            settingSummary = wiz.vibes,
            coreConflict = wiz.conflict
        )).copy(
            extractedEntities = curatedEntities,
            recommendations = recommendations
        )
        val recCountLabel = if (selectedRecs.isNotEmpty()) "${selectedRecs.size} AI recommendation(s)" else "Story Pillars"
        commitProjectMutation(
            active.copy(
                wizardState = wiz,
                forgeConfig = cfg,
                dnaAnalysis = updatedDna
            ),
            "Applied $recCountLabel (${cfg.enabledModules.size} modules active, ${wiz.lockedCanonEntities.size} active core entities) — Welcome to Stage 2!",
            immediatePersist = true
        )
        _uiState.update { it.copy(forgeStage = 1) }
    }

    fun generateForgeBlueprint() {
        val active = _uiState.value.activeProject ?: return
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            val cfg = active.forgeConfig
            val stepDesc = when (cfg.generationTarget) {
                com.example.model.ForgeGenerationTarget.LOREBOOK_ONLY ->
                    "Architecting Lorebook Blueprint (${cfg.targetEntryCount} entries, ${cfg.lorebookNpcCount} NPCs)..."
                com.example.model.ForgeGenerationTarget.CHARACTER_CARD_ONLY ->
                    "Architecting ${cfg.cardConceptType.label} CHARX Card..."
                com.example.model.ForgeGenerationTarget.CARD_WITH_LOREBOOK ->
                    "Architecting ${cfg.cardConceptType.label} Card + ${cfg.targetEntryCount}-Entry Lorebook (${cfg.lorebookNpcCount} NPCs)..."
            }
            startBackgroundAiTask("AI Forge Blueprint", stepDesc)
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyStepLabel = stepDesc,
                    aiTaskProgress = AiTaskProgress(
                        taskKey = "FORGE_BLUEPRINT",
                        title = "AI Forge Blueprint",
                        phaseIndex = 1,
                        totalPhases = 2,
                        phaseSteps = listOf(
                            AiPhaseStep("Seed", completed = true, active = false),
                            AiPhaseStep("Blueprint", completed = false, active = true)
                        ),
                        rangeLabel = stepDesc,
                        progressFraction = 0.55f
                    )
                )
            }
            try {
                var liveErr: String? = null
                val bp = GeminiLoreService.generateBlueprint(
                    active,
                    active.wizardState,
                    cfg,
                    _uiState.value.useMockAiMode
                ).getOrElse { err ->
                    if (err is CancellationException) return@launch
                    liveErr = err.localizedMessage
                    GeminiLoreService.generateBlueprint(
                        active,
                        active.wizardState,
                        cfg,
                        useMockMode = true
                    ).getOrElse {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                aiTaskProgress = null,
                                errorBannerMessage = err.localizedMessage ?: "Blueprint generation failed."
                            )
                        }
                        return@launch
                    }
                }
                val toast = when (bp.generationTarget) {
                    com.example.model.ForgeGenerationTarget.LOREBOOK_ONLY ->
                        "Generated Lorebook Blueprint (${bp.plannedEntries.size} entries, ${cfg.lorebookNpcCount} NPCs)"
                    com.example.model.ForgeGenerationTarget.CHARACTER_CARD_ONLY ->
                        "Generated ${bp.cardConceptType.label} CHARX Card Blueprint"
                    com.example.model.ForgeGenerationTarget.CARD_WITH_LOREBOOK ->
                        "Generated ${bp.cardConceptType.label} Card + ${bp.plannedEntries.size} Lorebook Entries"
                }
                commitProjectMutation(
                    active.copy(activeBlueprint = bp),
                    toast,
                    immediatePersist = true
                )
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        aiTaskProgress = null,
                        forgeStage = 2,
                        errorBannerMessage = liveErr?.let { msg ->
                            "Live AI endpoint unreachable ($msg) — built Blueprint from your Locked Names & Story Pillars."
                        }
                    )
                }
            } finally {
                stopBackgroundAiTask()
                if (activeAiJob == coroutineContext[Job] || activeAiJob == null) {
                    _uiState.update { it.copy(isBusy = false, aiTaskProgress = null) }
                }
            }
        }
    }

    fun runBatchForgeAll(onlyPendingOrFailed: Boolean = false) {
        val active = _uiState.value.activeProject ?: return
        val bp = active.activeBlueprint ?: return
        val plans = bp.plannedEntries
        if (plans.isEmpty()) {
            _uiState.update { it.copy(forgeProgressFraction = 1f, forgeStage = 3) }
            return
        }
        val targetPlans = if (onlyPendingOrFailed) {
            plans.filter { !it.isForged || !it.lastError.isNullOrBlank() }
        } else {
            plans
        }
        if (targetPlans.isEmpty()) {
            _uiState.update { it.copy(statusBannerMessage = "All blueprint entries are already forged.") }
            return
        }

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            val provider = _uiState.value.activeConnectionProfile
            val cap = com.example.ai.ModelCapabilityRegistry.resolve(
                provider.providerType,
                provider.modelId,
                provider.isReasoningOverride
            )
            val effectiveMaxOut = com.example.ai.ModelCapabilityRegistry.effectiveMaxOutputTokens(provider)
            val autoChunkSize = if (effectiveMaxOut >= 65_536) cap.recommendedForgeBatchSize else if (targetPlans.size > 30) 8 else 4
            val chunks = AuditReview.splitIntoBalancedBatches(
                items = targetPlans,
                autoChunkSize = autoChunkSize,
                forcedBatchCount = active.forgeConfig.forgeBatchCountOverride
            )
            val phaseCount = chunks.size.coerceIn(1, 6)
            fun forgeSteps(activeIdx: Int): List<AiPhaseStep> =
                (0 until phaseCount).map { idx ->
                    AiPhaseStep(
                        label = "B${idx + 1}",
                        completed = idx < activeIdx,
                        active = idx == activeIdx
                    )
                }
            val forgedMap = LinkedHashMap<String, BlueprintEntryPlan>(plans.size).apply {
                plans.forEach { put(it.id, it) }
            }
            var failedCount = 0
            var completedItems = 0
            startBackgroundAiTask("AI Batch Forge", "Forging ${targetPlans.size} entries in ${chunks.size} batches…")
            _uiState.update {
                it.copy(
                    isBusy = true,
                    forgeProgressFraction = 0.05f,
                    busyStepLabel = "Entries 1–${chunks.first().size} of ${targetPlans.size} · Batch 1/${chunks.size}",
                    aiTaskProgress = AiTaskProgress(
                        taskKey = "FORGE_BATCH",
                        title = "AI Batch Forge",
                        phaseIndex = 0,
                        totalPhases = phaseCount,
                        phaseSteps = forgeSteps(0),
                        rangeLabel = "Entries 1–${chunks.first().size} of ${targetPlans.size} · Batch 1/${chunks.size}",
                        progressFraction = 0.05f,
                        completedUnits = 0,
                        totalUnits = targetPlans.size
                    )
                )
            }
            try {
                for ((index, chunk) in chunks.withIndex()) {
                    val startNum = completedItems + 1
                    val endNum = completedItems + chunk.size
                    val activePhaseIdx = ((index * phaseCount) / chunks.size.coerceAtLeast(1)).coerceIn(0, phaseCount - 1)
                    val frac = (completedItems.toFloat() / targetPlans.size.coerceAtLeast(1).toFloat()).coerceIn(0.05f, 0.95f)
                    val label = "Entries $startNum–$endNum of ${targetPlans.size} · Batch ${index + 1}/${chunks.size}"
                    _uiState.update {
                        it.copy(
                            forgeProgressFraction = frac,
                            busyStepLabel = "Forging $label...",
                            aiTaskProgress = AiTaskProgress(
                                taskKey = "FORGE_BATCH",
                                title = "AI Batch Forge",
                                phaseIndex = activePhaseIdx,
                                totalPhases = phaseCount,
                                phaseSteps = forgeSteps(activePhaseIdx),
                                rangeLabel = label,
                                progressFraction = frac,
                                completedUnits = completedItems,
                                totalUnits = targetPlans.size
                            )
                        )
                    }
                    updateBackgroundAiTask("AI Batch Forge", label)
                    val batchResult = GeminiLoreService.forgeBlueprintBatch(
                        active,
                        chunk,
                        _uiState.value.useMockAiMode
                    )
                    batchResult.fold(
                        onSuccess = { items ->
                            items.forEach { item ->
                                forgedMap[item.id] = item.copy(isForged = true, lastError = null)
                            }
                        },
                        onFailure = { err ->
                            if (err is CancellationException) return@launch
                            failedCount += chunk.size
                            val errMsg = err.localizedMessage ?: "Forge request failed"
                            chunk.forEach { item ->
                                forgedMap[item.id] = item.copy(lastError = errMsg)
                            }
                        }
                    )
                    completedItems = endNum
                    val latestActive = _uiState.value.activeProject?.takeIf { it.id == active.id } ?: active
                    val latestBp = latestActive.activeBlueprint ?: bp
                    commitProjectMutation(
                        latestActive.copy(activeBlueprint = latestBp.copy(plannedEntries = forgedMap.values.toList())),
                        recordUndo = false,
                        immediatePersist = true
                    )
                }

                val summaryMsg = if (failedCount == 0) {
                    "Forged ${targetPlans.size} entries! Ready for Canon Audit & Compile."
                } else {
                    "Forged ${targetPlans.size - failedCount}/${targetPlans.size} entries · $failedCount failed (tap Retry to rerun only failed items)."
                }
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        aiTaskProgress = null,
                        forgeProgressFraction = if (failedCount == 0) 1f else 0.9f,
                        forgeStage = if (failedCount == 0) 3 else 2,
                        statusBannerMessage = summaryMsg
                    )
                }
                recordReviewReceipt(
                    ProjectReviewReceipt(
                        worldId = active.id,
                        origin = ReviewOrigin.FORGE,
                        outcome = if (failedCount == 0) ReviewOutcome.APPLIED else ReviewOutcome.FAILED,
                        summary = summaryMsg,
                        targetIds = targetPlans.map { it.id },
                        baseRevision = active.revision,
                        resultRevision = _uiState.value.activeProject?.revision,
                        itemCount = targetPlans.size
                    )
                )
            } finally {
                stopBackgroundAiTask()
                if (activeAiJob == coroutineContext[Job] || activeAiJob == null) {
                    _uiState.update { it.copy(isBusy = false, aiTaskProgress = null) }
                }
            }
        }
    }

    fun forgeSingleBlueprintEntry(planId: String) {
        val active = _uiState.value.activeProject ?: return
        val bp = active.activeBlueprint ?: return
        val plan = bp.plannedEntries.find { it.id == planId } ?: return
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            startBackgroundAiTask("Forge Entry", plan.title)
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyStepLabel = "Forging ${plan.title}…",
                    aiTaskProgress = AiTaskProgress(
                        taskKey = "FORGE_SINGLE",
                        title = "Forge: ${plan.title}",
                        phaseIndex = 1,
                        totalPhases = 2,
                        phaseSteps = listOf(
                            AiPhaseStep("Prep", completed = true, active = false),
                            AiPhaseStep("Forge", completed = false, active = true)
                        ),
                        rangeLabel = "Single entry retry",
                        progressFraction = 0.6f
                    )
                )
            }
            try {
                val res = GeminiLoreService.forgeBlueprintBatch(
                    active,
                    listOf(plan),
                    _uiState.value.useMockAiMode
                )
                val reasoning = GeminiLoreService.currentReasoningSnapshot()
                val latestActive = _uiState.value.activeProject?.takeIf { it.id == active.id } ?: return@launch
                val latestBp = latestActive.activeBlueprint ?: return@launch
                res.fold(
                    onSuccess = { items ->
                        val updated = items.firstOrNull()?.copy(isForged = true, lastError = null)
                            ?: plan.copy(isForged = true, lastError = null)
                        val updatedList = latestBp.plannedEntries.map { if (it.id == planId) updated else it }
                        commitProjectMutation(
                            latestActive.copy(activeBlueprint = latestBp.copy(plannedEntries = updatedList)),
                            toastMessage = "Forged '${plan.title}'!",
                            recordUndo = false,
                            immediatePersist = true
                        )
                        recordAiActionInArchitectHistory(
                            projectId = active.id,
                            actionTitle = "Forge Single Entry · ${plan.title}",
                            responseSummary = "Forged successfully (${updated.forgedContent.length} chars).",
                            reasoningText = reasoning
                        )
                    },
                    onFailure = { err ->
                        if (err is CancellationException) return@fold
                        val msg = err.localizedMessage ?: "Forge request failed"
                        val updatedList = latestBp.plannedEntries.map {
                            if (it.id == planId) it.copy(lastError = msg) else it
                        }
                        commitProjectMutation(
                            latestActive.copy(activeBlueprint = latestBp.copy(plannedEntries = updatedList)),
                            recordUndo = false,
                            immediatePersist = true
                        )
                        _uiState.update { it.copy(errorBannerMessage = "Failed to forge '${plan.title}': $msg") }
                    }
                )
            } finally {
                stopBackgroundAiTask()
                if (activeAiJob == coroutineContext[Job] || activeAiJob == null) {
                    _uiState.update { it.copy(isBusy = false, busyStepLabel = "", aiTaskProgress = null) }
                }
            }
        }
    }

    fun updateBlueprintDraftContent(planId: String, newContent: String) {
        val active = _uiState.value.activeProject ?: return
        val bp = active.activeBlueprint ?: return
        val updatedPlans = bp.plannedEntries.map {
            if (it.id == planId) it.copy(forgedContent = newContent, isForged = true) else it
        }
        commitProjectMutation(active.copy(activeBlueprint = bp.copy(plannedEntries = updatedPlans)), recordUndo = false)
    }

    fun updateBlueprintPrimaryCard(updatedCard: CharacterCardV2) {
        val active = _uiState.value.activeProject ?: return
        val bp = active.activeBlueprint ?: return
        commitProjectMutation(
            active.copy(activeBlueprint = bp.copy(plannedPrimaryCard = updatedCard)),
            recordUndo = false
        )
    }

    private fun normalizeSubjectKey(raw: String): String {
        return raw
            .trim()
            .removePrefix("[")
            .substringAfter("]")
            .substringBefore("—")
            .substringBefore(":")
            .replace(Regex("""\s*\([^)]*\)"""), "")
            .replace(Regex("""^(?:The|A|An)\s+""", RegexOption.IGNORE_CASE), "")
            .trim()
            .lowercase()
    }

    fun compileForgedBlueprintIntoUniverse() {
        val active = _uiState.value.activeProject ?: return
        val bp = active.activeBlueprint ?: return
        var nextUid = (active.lorebook.entries.maxOfOrNull { it.uid } ?: 100) + 1

        val workingEntries = active.lorebook.entries.toMutableList()
        val createdNewEntries = mutableListOf<STEntry>()
        val newCards = mutableListOf<CharacterCardV2>()

        bp.plannedPrimaryCard?.let { primaryCard ->
            newCards.add(
                primaryCard.copy(
                    embedLorebookOnExport = bp.generationTarget.includesLorebook
                )
            )
        }

        val forgeCfg = active.forgeConfig
        var skippedUnforgedCount = 0
        bp.plannedEntries.forEachIndexed { idx, plan ->
            val normPlanSubject = normalizeSubjectKey(plan.title)
            val moduleTag = ForgeModule.resolveModuleTag(plan.module, plan.customModuleName)
            val shouldAssignEventDeckGroup = forgeCfg.enableInclusionGroups &&
                (plan.templateType == EntryTemplateType.SCENE_EVENT || plan.templateType == EntryTemplateType.DYNAMIC_TRIGGER)
            val resolvedGroup = if (shouldAssignEventDeckGroup) {
                plan.customModuleName?.takeIf { it.isNotBlank() } ?: plan.module.id
            } else {
                moduleTag
            }

            val sanitizedPrimaryKeys = GeminiLoreService.sanitizeTriggerKeys(plan.primaryKeys, plan.title)
            val sanitizedSecondaryKeys = GeminiLoreService.sanitizeTriggerKeys(plan.secondaryKeys + plan.shouldMentionEntities)

            // Check if an entry for this subject already exists in existing lorebook
            val existingIndex = workingEntries.indexOfFirst {
                !it.isSectionDivider() && normalizeSubjectKey(it.comment) == normPlanSubject
            }

            if (existingIndex >= 0) {
                // M-FRG-02: Preserve real manual prose — only fill blank or legacy placeholder ("Details:") bodies.
                val existing = workingEntries[existingIndex]
                val enrichedContent = if (plan.forgedContent.isNotBlank() && (existing.content.isBlank() || existing.content.contains("Details:"))) {
                    if (plan.forgedContent.trimStart().startsWith("----")) plan.forgedContent else "----\n${plan.forgedContent}"
                } else {
                    existing.content
                }
                val mergedKeys = (existing.key + sanitizedPrimaryKeys).distinct()
                val mergedSecondary = (existing.keysecondary + sanitizedSecondaryKeys).distinct()
                val updated = existing.copy(
                    key = mergedKeys,
                    keysecondary = mergedSecondary,
                    content = enrichedContent,
                    group = if (existing.group.isBlank()) resolvedGroup else existing.group
                )
                workingEntries[existingIndex] = updated
            } else {
                // Also check if we already created one in createdNewEntries during this compilation
                val alreadyCreatedIndex = createdNewEntries.indexOfFirst {
                    !it.isSectionDivider() && normalizeSubjectKey(it.comment) == normPlanSubject
                }
                if (alreadyCreatedIndex >= 0) {
                    val prev = createdNewEntries[alreadyCreatedIndex]
                    val mergedKeys = (prev.key + sanitizedPrimaryKeys).distinct()
                    val mergedSecondary = (prev.keysecondary + sanitizedSecondaryKeys).distinct()
                    createdNewEntries[alreadyCreatedIndex] = prev.copy(
                        key = mergedKeys,
                        keysecondary = mergedSecondary
                    )
                } else if (plan.forgedContent.isBlank()) {
                    // M-FRG-01: Never fabricate placeholder canon ("Name:/Details:/Connected:") for failed/unforged plans.
                    skippedUnforgedCount++
                    return@forEachIndexed
                } else {
                    val uid = nextUid++
                    val rawContent = plan.forgedContent
                    val content = if (rawContent.trimStart().startsWith("----")) rawContent else "----\n$rawContent"
                    val baseEntry = STEntry(
                        uid = uid,
                        comment = plan.title,
                        key = sanitizedPrimaryKeys.ifEmpty { listOf(plan.title.substringBefore("—").trim()) },
                        keysecondary = sanitizedSecondaryKeys,
                        content = content,
                        folder = plan.customModuleName?.takeIf { it.isNotBlank() } ?: plan.module.label,
                        group = resolvedGroup,
                        displayIndex = workingEntries.size + createdNewEntries.size
                    ).applyTemplateDefaults(plan.templateType)

                    val formattedTitle = baseEntry.formatTitleWithTaxonomy(
                        enableSmartNaming = forgeCfg.enableSmartNaming,
                        style = forgeCfg.namingStyle
                    )
                    val contextualizedBase = baseEntry.copy(comment = formattedTitle).let {
                        if (forgeCfg.enableTokenDiet) {
                            it.copy(content = it.autoContextualizeContent())
                        } else {
                            it
                        }
                    }

                    val npcSticky = if (forgeCfg.enableTemporalTimers) forgeCfg.defaultPresenceSticky else 0
                    val eventSticky = if (forgeCfg.enableTemporalTimers) forgeCfg.defaultCombatSticky else 0
                    val suppressGreeting = forgeCfg.enableLumiverseRouting && forgeCfg.targetPlatform != TargetPlatform.SILLYTAVERN_V2_V3

                    val entry = when (plan.templateType) {
                        EntryTemplateType.CHARACTER -> contextualizedBase.copy(
                            sticky = npcSticky,
                            preventRecursion = true,
                            excludeGreeting = suppressGreeting
                        )
                        EntryTemplateType.LOCATION -> contextualizedBase.copy(
                            excludeGreeting = suppressGreeting
                        )
                        EntryTemplateType.SCENE_EVENT, EntryTemplateType.DYNAMIC_TRIGGER -> contextualizedBase.copy(
                            sticky = eventSticky,
                            cooldown = if (forgeCfg.enableTemporalTimers) 3 else 0,
                            groupOverride = forgeCfg.enableInclusionGroups && forgeCfg.enableStateOverrides,
                            useGroupScoring = forgeCfg.enableInclusionGroups,
                            excludeGreeting = suppressGreeting
                        )
                        EntryTemplateType.WORLD_RULE -> contextualizedBase.copy(
                            order = 290,
                            constant = true,
                            preventRecursion = true
                        )
                        else -> contextualizedBase.copy(
                            excludeGreeting = suppressGreeting
                        )
                    }

                    createdNewEntries.add(entry)
                    if (plan.isCharacterCardCandidate && active.forgeConfig.autoGenerateCharacterCards) {
                        newCards.add(CharacterCardV2.fromLoreEntry(entry, active.name, active.genre))
                    }
                }
            }
        }

        val allEntries = workingEntries + createdNewEntries
        val finalEntries = allEntries.toMutableList()

        // Auto-insert 0-token Visual Folder Dividers when insertSectionHeaders is enabled
        if (forgeCfg.insertSectionHeaders) {
            val existingComments = finalEntries.map { it.comment }.toSet()
            val dividers = STEntry.buildSectionHeaderEntries(nextUid).filter { it.comment !in existingComments }
            nextUid += dividers.size
            finalEntries.addAll(0, dividers)
        }

        // Auto-insert 3-Book Dream Weaver Dividers when enableThreeBookSplit is enabled
        if (forgeCfg.enableThreeBookSplit) {
            val existingComments = finalEntries.map { it.comment }.toSet()
            val bookDividers = STEntry.buildDreamWeaverHeaderEntries(nextUid).filter { it.comment !in existingComments }
            finalEntries.addAll(0, bookDividers)
        }

        val mergedProject = active.copy(
            lorebook = active.lorebook.copy(entries = finalEntries),
            characterCards = active.characterCards + newCards
        )
        val skippedNote = if (skippedUnforgedCount > 0) " · skipped $skippedUnforgedCount unforged plan(s) (retry in Stage 3)" else ""
        commitProjectMutation(
            mergedProject,
            "Compiled ${createdNewEntries.size} new entries (deduplicated against existing) and ${newCards.size} CHARX Cards into '${active.name}'!$skippedNote",
            immediatePersist = true
        )
        _uiState.update {
            it.copy(
                enableColorCards = forgeCfg.enableColorCards,
                studioEntryViewMode = if (forgeCfg.enableColorCards) "CARDS" else "COMPACT",
                activeTab = MainWorkspaceTab.STUDIO,
                studioSubMode = if (createdNewEntries.isEmpty() && newCards.isNotEmpty()) {
                    StudioSubMode.CHARACTER_CARDS
                } else {
                    it.studioSubMode
                },
                selectedEntryUid = createdNewEntries.firstOrNull { !it.isSectionDivider() }?.uid ?: it.selectedEntryUid,
                selectedCardId = newCards.firstOrNull()?.id ?: it.selectedCardId
            )
        }
    }

    // --- Cross-Ref & Real-Time Canon Auditor Actions ---
    fun applySingleCrossRef(mention: CrossRefMention) {
        val active = _uiState.value.activeProject ?: return
        val updated = CrossRefAndAuditEngine.applyCrossRefMention(active, mention)
        val actionLabel = if (mention.targetType == "UNCREATED_ENTITY") {
            "Spawned new Lorebook Stub Entry for '${mention.matchedPhrase}'"
        } else {
            "Linked '${mention.matchedPhrase}' between '${mention.sourceTitle}' and '${mention.targetTitle}'"
        }
        commitProjectMutation(updated, actionLabel, immediatePersist = true)
    }

    fun autoLinkAllCrossReferences() {
        var current = _uiState.value.activeProject ?: return
        val unlinked = _uiState.value.crossRefMentions.filter { !it.isKeywordAlreadyLinked && it.targetType != "UNCREATED_ENTITY" }
        unlinked.forEach { mention ->
            current = CrossRefAndAuditEngine.applyCrossRefMention(current, mention)
        }
        commitProjectMutation(current, "Auto-linked ${unlinked.size} cross-references across entries & cards!", immediatePersist = true)
    }

    private fun pushAuditUndoSnapshot(project: UniverseProject, actionLabel: String) {
        auditUndoStack.addLast(project to actionLabel)
        while (auditUndoStack.size > 10) {
            auditUndoStack.removeFirst()
        }
        _uiState.update {
            it.copy(
                canUndoAuditFix = auditUndoStack.isNotEmpty(),
                lastAuditActionLabel = actionLabel
            )
        }
    }

    fun setAuditRuntimeProfile(profile: AuditRuntimeProfile) {
        prefs.edit().putString("audit_runtime_profile", profile.name).apply()
        _uiState.update { it.copy(auditProfile = profile) }
        val active = _uiState.value.activeProject ?: return
        scheduleBackgroundAnalysis(active, delayMs = 0L, force = true)
    }

    fun setAuditBatchCountOverride(count: Int) {
        val clamped = count.coerceIn(0, 12)
        prefs.edit().putInt("audit_batch_count_override", clamped).apply()
        _uiState.update { it.copy(auditBatchCountOverride = clamped) }
    }

    fun setForgeBatchCountOverride(count: Int) {
        val active = _uiState.value.activeProject ?: return
        val clamped = count.coerceIn(0, 12)
        commitProjectMutation(
            active.copy(forgeConfig = active.forgeConfig.copy(forgeBatchCountOverride = clamped)),
            recordUndo = false
        )
    }

    fun toggleAuditStyleChecks(enabled: Boolean) {
        prefs.edit().putBoolean("audit_include_style_checks", enabled).apply()
        _uiState.update { it.copy(auditIncludeStyleChecks = enabled) }
        val active = _uiState.value.activeProject ?: return
        scheduleBackgroundAnalysis(active, delayMs = 0L, force = true)
    }

    fun dismissAuditIssue(dismissKey: String) {
        _uiState.update { it.copy(dismissedAuditKeys = it.dismissedAuditKeys + dismissKey) }
    }

    fun clearDismissedAuditIssues() {
        _uiState.update { it.copy(dismissedAuditKeys = emptySet()) }
    }

    fun undoLastAuditFix() {
        if (auditUndoStack.isEmpty()) return
        val (snapshot, label) = auditUndoStack.removeLast()
        _uiState.update {
            it.copy(
                canUndoAuditFix = auditUndoStack.isNotEmpty(),
                lastAuditActionLabel = auditUndoStack.lastOrNull()?.second
            )
        }
        commitProjectMutation(
            snapshot,
            toastMessage = "Undid: $label",
            recordUndo = false,
            immediatePersist = true
        )
    }

    fun applyOptimalBookSettings() {
        val active = _uiState.value.activeProject ?: return
        val updated = CrossRefAndAuditEngine.applyOptimalBookSettings(active)
        if (updated == active) {
            _uiState.update { it.copy(statusBannerMessage = "Global lorebook settings are already optimal.") }
            return
        }
        pushAuditUndoSnapshot(active, "Optimal Book Settings")
        val save = commitProjectMutation(
            updated,
            toastMessage = "Applied optimal ${_uiState.value.auditProfile.shortLabel} book settings (Undo available)",
            immediatePersist = true
        )
        if (save != null) {
            recordCommitReceiptWhenConfirmed(
                worldId = active.id,
                baseRevision = active.revision,
                save = save,
                origin = ReviewOrigin.AUDIT,
                summary = "Applied optimal ${_uiState.value.auditProfile.shortLabel} book settings"
            )
        }
    }

    fun repairSingleCanonIssue(issue: CanonIssue) {
        val active = _uiState.value.activeProject ?: return
        val repaired = CrossRefAndAuditEngine.repairCanonIssue(active, issue)
        if (repaired == active) return
        pushAuditUndoSnapshot(active, issue.targetTitle)
        val save = commitProjectMutation(repaired, "Applied fix on '${issue.targetTitle}' (Undo available)", immediatePersist = true)
        if (save != null) {
            recordCommitReceiptWhenConfirmed(
                worldId = active.id,
                baseRevision = active.revision,
                save = save,
                origin = ReviewOrigin.AUDIT,
                summary = "Audit fix on '${issue.targetTitle}'",
                targetIds = listOfNotNull(issue.entryUid?.toString(), issue.cardId)
            )
        }
    }

    fun deleteRedundantAuditEntry(issue: CanonIssue) {
        val active = _uiState.value.activeProject ?: return
        val deleteIssue = issue.copy(autoFixAction = "DELETE_REDUNDANT_ENTRY")
        val repaired = CrossRefAndAuditEngine.repairCanonIssue(active, deleteIssue)
        if (repaired == active) return
        pushAuditUndoSnapshot(active, "Delete duplicate (${issue.targetTitle})")
        val save = commitProjectMutation(repaired, "Deleted redundant duplicate from '${issue.targetTitle}' (Undo available)", immediatePersist = true)
        if (save != null) {
            recordCommitReceiptWhenConfirmed(
                worldId = active.id,
                baseRevision = active.revision,
                save = save,
                origin = ReviewOrigin.AUDIT,
                summary = "Deleted duplicate '${issue.targetTitle}'",
                targetIds = listOfNotNull(issue.entryUid?.toString(), issue.cardId)
            )
        }
    }

    fun suggestOrganization() {
        val state = _uiState.value
        val project = state.activeProject ?: return
        if (state.isBusy || state.useMockAiMode) return
        val profile = state.auditProfile
        val provider = state.activeConnectionProfile
        fun isCurrent(): Boolean {
            val current = _uiState.value
            return current.activeProject == project && current.auditProfile == profile &&
                current.activeConnectionProfile == provider && !current.useMockAiMode
        }
        activeAiJob = viewModelScope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
            startBackgroundAiTask("AI Folder Organization", "Preparing folder review…")
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyStepLabel = "Preparing folder review…",
                    errorBannerMessage = null,
                    aiTaskProgress = AiTaskProgress(
                        taskKey = "ORG",
                        title = "Suggest Folders",
                        phaseIndex = 0,
                        totalPhases = 2,
                        phaseSteps = listOf(
                            AiPhaseStep("Analyze", completed = false, active = true),
                            AiPhaseStep("Preview", completed = false, active = false)
                        ),
                        rangeLabel = "Preparing batches…",
                        progressFraction = 0.05f,
                        canResume = true
                    )
                )
            }
            try {
                val batches = withContext(Dispatchers.Default) {
                    val entries = project.lorebook.entries
                    val counts = entries.groupingBy { it.uid }.eachCount()
                    AuditReview.batches(entries.filter {
                        !it.isSectionDivider() && it.content.isNotBlank() && counts[it.uid] == 1
                    })
                }
                val totalEligible = batches.sumOf { it.size }
                val suggestions = mutableListOf<FolderSuggestion>()
                val reasoningTraces = mutableListOf<String>()
                var incomplete = 0
                var reviewed = 0
                for ((index, batch) in batches.withIndex()) {
                    if (!isCurrent()) return@launch
                    val startNum = reviewed + 1
                    val endNum = (reviewed + batch.size).coerceAtMost(totalEligible)
                    val stepLabel = "Entries $startNum–$endNum of $totalEligible · Batch ${index + 1}/${batches.size}"
                    val frac = if (batches.isEmpty()) 1f else (index.toFloat() / batches.size.toFloat()).coerceIn(0.05f, 0.95f)
                    _uiState.update {
                        it.copy(
                            busyStepLabel = stepLabel,
                            aiTaskProgress = AiTaskProgress(
                                taskKey = "ORG",
                                title = "Suggest Folders",
                                phaseIndex = 0,
                                totalPhases = 2,
                                phaseSteps = listOf(
                                    AiPhaseStep("Analyze", completed = false, active = true),
                                    AiPhaseStep("Preview", completed = false, active = false)
                                ),
                                rangeLabel = stepLabel,
                                progressFraction = frac,
                                completedUnits = reviewed,
                                totalUnits = totalEligible,
                                canResume = true,
                                foundCountLabel = "${suggestions.size} moves"
                            )
                        )
                    }
                    updateBackgroundAiTask("AI Folder Organization", stepLabel)
                    try {
                        suggestions.addAll(GeminiLoreService.suggestLorebookFolders(profile, batch))
                        GeminiLoreService.currentReasoningSnapshot().takeIf { it.isNotBlank() }?.let {
                            reasoningTraces.add("--- Batch ${index + 1} ---\n$it")
                        }
                        reviewed += batch.size
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        incomplete++
                        if (index == 0) {
                            incomplete = batches.size
                            break
                        }
                    }
                }
                if (isCurrent()) {
                    val review = OrganizationReview(project, suggestions.toList(), reviewed, totalEligible, incomplete)
                    _uiState.update {
                        it.copy(
                            organizationReview = review,
                            aiTaskProgress = AiTaskProgress(
                                taskKey = "ORG",
                                title = "Suggest Folders",
                                phaseIndex = 1,
                                totalPhases = 2,
                                phaseSteps = listOf(
                                    AiPhaseStep("Analyze", completed = true, active = false),
                                    AiPhaseStep("Preview", completed = true, active = false)
                                ),
                                rangeLabel = "Reviewed $reviewed of $totalEligible entries",
                                progressFraction = 1f,
                                completedUnits = reviewed,
                                totalUnits = totalEligible,
                                canResume = false,
                                foundCountLabel = "${suggestions.size} moves"
                            )
                        )
                    }
                    val diffLines = suggestions.take(15).joinToString("\n") { s ->
                        "• #${s.entry.uid} ${s.entry.comment}: '${s.entry.folder.ifBlank { "(root)" }}' → '${s.folder.label}'"
                    } + if (suggestions.size > 15) "\n…and ${suggestions.size - 15} more" else ""
                    recordAiActionInArchitectHistory(
                        projectId = project.id,
                        actionTitle = "AI Suggest Organization",
                        responseSummary = "Reviewed $reviewed of $totalEligible entries · ${suggestions.size} folder suggestion(s)" +
                            if (incomplete > 0) " ($incomplete incomplete batch(es))" else "",
                        reasoningText = reasoningTraces.joinToString("\n\n"),
                        diffSummary = diffLines
                    )
                }
            } finally {
                stopBackgroundAiTask()
                if (activeAiJob == coroutineContext[Job] || activeAiJob == null) {
                    _uiState.update { it.copy(isBusy = false, busyStepLabel = "") }
                }
            }
        }
        activeAiJob?.start()
    }

    fun applyOrganizationSuggestions(entryIds: Set<Int>) {
        val state = _uiState.value
        val project = state.activeProject ?: return
        val review = state.organizationReview?.takeIf { it.project == project } ?: return
        if (state.isBusy) return
        val accepted = review.suggestions.filter { it.entry.uid in entryIds }
        val updated = LorebookOrganization.apply(project, accepted)
        if (updated == project) return
        val changed = updated.lorebook.entries.zip(project.lorebook.entries)
            .filter { (after, before) -> after.folder != before.folder }
            .map { it.first.uid }.toSet()
        val label = "Organize ${changed.size} entries"
        val saved = commitProjectMutation(updated, "Updated ${changed.size} folders (Undo available)", immediatePersist = true)
        if (saved != null) {
            pushAuditUndoSnapshot(project, label)
            recordCommitReceiptWhenConfirmed(
                worldId = project.id,
                baseRevision = project.revision,
                save = saved,
                origin = ReviewOrigin.ORGANIZATION,
                summary = label,
                targetIds = changed.map { it.toString() },
                itemCount = changed.size
            )
            _uiState.update { current ->
                current.copy(organizationReview = current.activeProject?.let {
                    review.copy(project = it, suggestions = review.suggestions.filterNot { suggestion -> suggestion.entry.uid in changed })
                })
            }
        }
    }

    fun runAiDeepAuditScan(
        retryFailed: Boolean = false,
        focusedEntryUids: Set<Int>? = null
    ) {
        val state = _uiState.value
        val active = state.activeProject ?: return
        if (state.isBusy) return
        if (state.useMockAiMode) {
            _uiState.update { it.copy(errorBannerMessage = "Local checks are active. Switch to Live AI in Settings for semantic review.") }
            return
        }
        val isFocused = focusedEntryUids != null
        val eligible = active.lorebook.entries
            .filterNot { it.disable || it.isSectionDivider() }
            .let { list -> if (isFocused) list.filter { it.uid in focusedEntryUids!! } else list }
        if (eligible.isEmpty()) {
            _uiState.update {
                it.copy(errorBannerMessage = if (isFocused) "No eligible flagged or selected entries to audit." else "No eligible entries to audit.")
            }
            return
        }
        val taskTitle = if (isFocused) "Focused AI Audit" else "AI Deep Audit"
        val taskKey = if (isFocused) "AUDIT_FOCUSED" else "AUDIT"
        val profile = state.auditProfile
        val provider = state.activeConnectionProfile
        val previous = state.auditReport?.takeIf {
            !isFocused && retryFailed && it.project == active && it.runtime == profile && it.providerId == state.activeProfileId
        }
        activeAiJob = viewModelScope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
            startBackgroundAiTask(taskTitle, "Preparing review…")
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyStepLabel = "Preparing review…",
                    errorBannerMessage = null,
                    aiTaskProgress = AiTaskProgress(
                        taskKey = taskKey,
                        title = taskTitle,
                        phaseIndex = 0,
                        totalPhases = 1,
                        phaseSteps = listOf(AiPhaseStep("Prep", completed = false, active = true)),
                        rangeLabel = "Planning ordered phases…",
                        progressFraction = 0.04f,
                        canResume = !isFocused
                    )
                )
            }
            val modelCap = com.example.ai.ModelCapabilityRegistry.resolve(
                provider.providerType,
                provider.modelId,
                provider.isReasoningOverride
            )
            val effectiveMaxOut = com.example.ai.ModelCapabilityRegistry.effectiveMaxOutputTokens(provider)
            val primary = withContext(Dispatchers.Default) {
                AuditReview.batchesAdaptive(
                    entries = eligible,
                    targetTokensPerBatch = if (effectiveMaxOut >= 65_536) modelCap.recommendedAuditBatchTokens else 4_500,
                    forcedBatchCount = state.auditBatchCountOverride,
                    maxEntriesPerBatch = if (effectiveMaxOut >= 65_536) 60 else 10
                )
            }
            val comparisons = withContext(Dispatchers.Default) { AuditReview.comparisons(primary) }
            val batches = primary + comparisons
            val phases = withContext(Dispatchers.Default) {
                AuditReview.buildAuditPhases(
                    primary = primary,
                    comparisons = comparisons,
                    targetTokensPerPhase = if (effectiveMaxOut >= 65_536) modelCap.recommendedAuditBatchTokens else AuditReview.PHASE_TARGET_TOKENS
                )
            }
            val index = eligible.joinToString("\n") { "#${it.uid} " + JSONObject.quote(it.comment.take(90)) }.take(25_000)
            val failed = mutableSetOf<Int>()
            val findings = previous?.issues.orEmpty().toMutableList()
            val reasoningTraces = mutableListOf<String>()
            fun isCurrent(): Boolean {
                val current = _uiState.value
                return current.activeProject == active && current.auditProfile == profile &&
                    current.activeConnectionProfile == provider && !current.useMockAiMode
            }
            fun buildPhaseSteps(activePhaseIdx: Int, allDone: Boolean = false): List<AiPhaseStep> =
                phases.map { plan ->
                    AiPhaseStep(
                        label = plan.label,
                        completed = allDone || plan.phaseIndex < activePhaseIdx,
                        active = !allDone && plan.phaseIndex == activePhaseIdx
                    )
                }
            fun updateAuditProgress(phaseIdx: Int, rangeLabel: String, doneCount: Int, totalCount: Int, flagsCount: Int) {
                val frac = if (totalCount == 0) 1f else (doneCount.toFloat() / totalCount.toFloat()).coerceIn(0.04f, 0.99f)
                _uiState.update {
                    it.copy(
                        busyStepLabel = rangeLabel,
                        aiTaskProgress = AiTaskProgress(
                            taskKey = taskKey,
                            title = taskTitle,
                            phaseIndex = phaseIdx,
                            totalPhases = phases.size.coerceAtLeast(1),
                            phaseSteps = buildPhaseSteps(phaseIdx),
                            rangeLabel = rangeLabel,
                            progressFraction = frac,
                            completedUnits = doneCount,
                            totalUnits = totalCount,
                            canResume = !isFocused,
                            foundCountLabel = "$flagsCount flags"
                        )
                    )
                }
                updateBackgroundAiTask(taskTitle, rangeLabel)
            }
            val pendingIndices = batches.indices.filter { number ->
                previous == null || number in previous.failedBatches
            }
            val totalPending = pendingIndices.size.coerceAtLeast(1)
            val completedBatches = java.util.Collections.synchronizedSet(mutableSetOf<Int>())
            val completedCount = AtomicInteger(0)
            val lastErrorDetail = java.util.concurrent.atomic.AtomicReference<String?>(null)
            try {
                var fastFail = false
                for (phase in phases) {
                    if (!isCurrent()) return@launch
                    val phasePending = phase.batchIndices.filter { it in pendingIndices }
                    if (phasePending.isEmpty()) continue
                    val phaseNum = phase.phaseIndex + 1
                    val phaseTotal = phases.size
                    val baseLabel = if (phase.isComparison) {
                        "Phase $phaseNum/$phaseTotal · Cross-Check (${phasePending.size} pairs)"
                    } else {
                        "Phase $phaseNum/$phaseTotal · Entries ${phase.startEntry}–${phase.endEntry} of ${eligible.size}"
                    }
                    updateAuditProgress(phase.phaseIndex, baseLabel, completedCount.get(), totalPending, findings.size)

                    val phaseDone = AtomicInteger(0)
                    val canaryIndex = if (phase.phaseIndex == 0 && previous == null && phasePending.firstOrNull() == 0) {
                        0
                    } else {
                        null
                    }
                    if (canaryIndex != null) {
                        try {
                            findings.addAll(GeminiLoreService.reviewAuditBatch(active, profile, batches[canaryIndex], index, AuditPhase.ENTRY_REVIEW))
                            completedBatches.add(canaryIndex)
                            val doneTotal = completedCount.incrementAndGet()
                            val doneInPhase = phaseDone.incrementAndGet()
                            if (!isFocused) {
                                saveAuditCheckpoint(active.id, profile, (pendingIndices - completedBatches).toSet(), "In progress: batch $doneTotal/$totalPending complete")
                            }
                            GeminiLoreService.currentReasoningSnapshot().takeIf { it.isNotBlank() }?.let {
                                reasoningTraces.add("--- Phase $phaseNum Batch 1/${batches.size} ---\n$it")
                            }
                            updateAuditProgress(
                                phase.phaseIndex,
                                "$baseLabel · $doneInPhase/${phasePending.size} calls",
                                doneTotal,
                                totalPending,
                                findings.size
                            )
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (e: Exception) {
                            lastErrorDetail.compareAndSet(null, e.message?.take(140) ?: e.javaClass.simpleName)
                            failed.addAll(pendingIndices)
                            fastFail = true
                        }
                    }
                    if (fastFail) break

                    val remainingInPhase = if (canaryIndex != null) phasePending.drop(1) else phasePending
                    if (remainingInPhase.isNotEmpty()) {
                        val semaphore = Semaphore(3)
                        val phaseResults = coroutineScope {
                            remainingInPhase.map { number ->
                                async<Triple<Int, List<CanonIssue>?, String>> {
                                    semaphore.withPermit {
                                        if (!isCurrent()) return@withPermit Triple(number, emptyList<CanonIssue>(), "")
                                        val reviewPhase = if (phase.isComparison) AuditPhase.COMPARISON else AuditPhase.ENTRY_REVIEW
                                        try {
                                            val batchIssues = GeminiLoreService.reviewAuditBatch(active, profile, batches[number], index, reviewPhase)
                                            completedBatches.add(number)
                                            if (!isFocused) {
                                                saveAuditCheckpoint(active.id, profile, (pendingIndices - completedBatches).toSet(), "In progress: ${completedBatches.size}/$totalPending complete")
                                            }
                                            val trace = GeminiLoreService.currentReasoningSnapshot()
                                            val doneTotal = completedCount.incrementAndGet()
                                            val doneInPhase = phaseDone.incrementAndGet()
                                            val callLabel = if (phase.isComparison) {
                                                "Phase $phaseNum/$phaseTotal · Cross-Check $doneInPhase/${phasePending.size}"
                                            } else {
                                                "Phase $phaseNum/$phaseTotal · Entries ${phase.startEntry}–${phase.endEntry} of ${eligible.size} · $doneInPhase/${phasePending.size} calls"
                                            }
                                            updateAuditProgress(phase.phaseIndex, callLabel, doneTotal, totalPending, findings.size + batchIssues.size)
                                            Triple(number, batchIssues, trace)
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (e: Exception) {
                                            lastErrorDetail.compareAndSet(null, e.message?.take(140) ?: e.javaClass.simpleName)
                                            completedCount.incrementAndGet()
                                            phaseDone.incrementAndGet()
                                            Triple(number, null, "")
                                        }
                                    }
                                }
                            }.awaitAll()
                        }
                        phaseResults.sortedBy { it.first }.forEach { (number, batchIssues, trace) ->
                            if (batchIssues == null) {
                                failed.add(number)
                            } else {
                                findings.addAll(batchIssues)
                                if (trace.isNotBlank()) {
                                    reasoningTraces.add("--- Phase $phaseNum Batch ${number + 1}/${batches.size} ---\n$trace")
                                }
                            }
                        }
                    }
                }

                if (!isCurrent()) return@launch
                val dedupedFindings = findings.distinctBy { finding -> finding.stableDismissKey }
                val reviewed = eligible.size - failed.filter { it < primary.size }.sumOf { batches[it].size }
                val skipped = if (isFocused) 0 else active.lorebook.entries.size - eligible.size
                val prefix = if (isFocused) "Focused (${eligible.size} entries) · " else ""
                val reasonNote = lastErrorDetail.get()?.takeIf { it.isNotBlank() }?.let { " Last error: $it" }.orEmpty()
                val summary = "$prefix${provider.providerType.shortTag} · $reviewed of ${eligible.size} eligible entries reviewed · $skipped disabled or dividers · ${comparisons.size - failed.count { it >= primary.size }} of ${comparisons.size} comparison batches · ${dedupedFindings.size} AI suggestions" +
                    if (failed.isEmpty()) "" else "\n${failed.size} batches incomplete. Check provider access, context limits or response format, then retry.$reasonNote"
                if (!isFocused) {
                    saveAuditCheckpoint(active.id, profile, failed, summary)
                }
                val pausedSteps = phases.map { plan ->
                    val phaseFailed = plan.batchIndices.any { it in failed }
                    AiPhaseStep(label = plan.label, completed = !phaseFailed, active = false)
                }
                _uiState.update {
                    val reportIssues = if (isFocused && it.auditReport?.project == active && it.auditReport?.runtime == profile) {
                        (it.auditReport.issues + dedupedFindings).distinctBy { f -> f.stableDismissKey }
                    } else {
                        dedupedFindings
                    }
                    it.copy(
                        auditReport = AuditReport(active, profile, state.activeProfileId, reportIssues, if (isFocused) emptySet() else failed, summary),
                        aiTaskProgress = if (failed.isEmpty() || isFocused) null else AiTaskProgress(
                            taskKey = taskKey,
                            title = taskTitle,
                            phaseIndex = phases.indexOfFirst { p -> p.batchIndices.any { it in failed } }.coerceAtLeast(0),
                            totalPhases = phases.size.coerceAtLeast(1),
                            phaseSteps = pausedSteps,
                            rangeLabel = "$reviewed of ${eligible.size} reviewed · ${failed.size} remaining",
                            progressFraction = if (eligible.isEmpty()) 1f else (reviewed.toFloat() / eligible.size.toFloat()).coerceIn(0f, 0.99f),
                            isPaused = true,
                            canResume = true,
                            resumeLabel = "Resume (${failed.size} left)",
                            foundCountLabel = "${dedupedFindings.size} flags"
                        )
                    )
                }

                val diffSummary = if (dedupedFindings.isEmpty()) {
                    "No issues flagged."
                } else {
                    dedupedFindings.take(12).joinToString("\n") { issue ->
                        "• [${issue.category.name}] ${issue.targetTitle}: ${issue.proposedFixSummary.take(140)}"
                    } + if (dedupedFindings.size > 12) "\n…and ${dedupedFindings.size - 12} more" else ""
                }
                recordAiActionInArchitectHistory(
                    projectId = active.id,
                    actionTitle = "$taskTitle (${profile.label})",
                    responseSummary = summary,
                    reasoningText = reasoningTraces.joinToString("\n\n"),
                    diffSummary = diffSummary
                )
            } catch (cancelled: CancellationException) {
                val remainingFailed = pendingIndices.filterNot { it in completedBatches }.toSet()
                val dedupedFindings = findings.distinctBy { finding -> finding.stableDismissKey }
                val reviewed = eligible.size - remainingFailed.filter { it < primary.size }.sumOf { batches[it].size }
                val summary = "${provider.providerType.shortTag} · Paused at $reviewed of ${eligible.size} entries · ${dedupedFindings.size} AI suggestions saved"
                if (!isFocused && remainingFailed.isNotEmpty()) {
                    saveAuditCheckpoint(active.id, profile, remainingFailed, summary)
                    _uiState.update {
                        it.copy(
                            auditReport = AuditReport(active, profile, state.activeProfileId, dedupedFindings, remainingFailed, summary)
                        )
                    }
                }
                throw cancelled
            } finally {
                stopBackgroundAiTask()
                if (activeAiJob == coroutineContext[Job] || activeAiJob == null) {
                    _uiState.update { it.copy(isBusy = false, busyStepLabel = "") }
                }
            }
        }
        activeAiJob?.start()
    }

    fun runFocusedAiAuditScan() {
        val state = _uiState.value
        val active = state.activeProject ?: return
        val dismissed = state.dismissedAuditKeys
        val flaggedUids = state.canonIssues
            .filter { it.stableDismissKey !in dismissed }
            .mapNotNull { it.entryUid }
        val targetUids = (flaggedUids + state.multiSelectedEntryUids)
            .filter { uid -> active.lorebook.entries.any { it.uid == uid && !it.disable && !it.isSectionDivider() } }
            .toSet()
        if (targetUids.isEmpty()) {
            _uiState.update {
                it.copy(errorBannerMessage = "No flagged or selected entries to run Focused Audit on.")
            }
            return
        }
        runAiDeepAuditScan(retryFailed = false, focusedEntryUids = targetUids)
    }

    /**
     * Strictly applies ONLY non-destructive Safe Settings (`AuditFixSafety.SAFE_SETTING` + safe
     * `PREVENT_RECURSION`/`EXCLUDE_RECURSION` flags) in a single atomic pass with Undo support.
     * Never auto-edits entry prose, renames titles, or merges/deletes entries.
     */
    fun repairAllSafeAuditIssues() {
        val initial = _uiState.value.activeProject ?: return
        val dismissed = _uiState.value.dismissedAuditKeys
        val safeIssues = _uiState.value.canonIssues.filter {
            it.fixSafety == AuditFixSafety.SAFE_SETTING && it.stableDismissKey !in dismissed
        }
        val safeAlerts = _uiState.value.recursionAlerts.filter { alert ->
            (alert.quickFixAction == "PREVENT_RECURSION" || alert.quickFixAction == "EXCLUDE_RECURSION") &&
                "REC_${alert.issueType.name}_${alert.sourceUid}_${alert.targetUid}" !in dismissed
        }
        if (safeIssues.isEmpty() && safeAlerts.isEmpty()) {
            _uiState.update {
                it.copy(statusBannerMessage = "No safe setting fixes queued. Text edits & merges require individual diff review.")
            }
            return
        }
        viewModelScope.launch {
            val (repaired, appliedCount) = withContext(Dispatchers.Default) {
                var current = initial
                var count = 0
                safeAlerts.forEach { alert ->
                    val next = when (alert.quickFixAction) {
                        "EXCLUDE_RECURSION" -> RecursionLinterEngine.applyExcludeRecursion(current, alert.targetUid)
                        else -> RecursionLinterEngine.applyPreventRecursion(current, alert.targetUid)
                    }
                    if (next != current) {
                        current = next
                        count++
                    }
                }
                safeIssues.forEach { issue ->
                    val next = CrossRefAndAuditEngine.repairCanonIssue(current, issue)
                    if (next != current) {
                        current = next
                        count++
                    }
                }
                current to count
            }
            if (appliedCount > 0) {
                pushAuditUndoSnapshot(initial, "$appliedCount Safe Setting Fix(es)")
                val save = commitProjectMutation(
                    repaired,
                    "Applied $appliedCount safe setting fix(es) — entry prose untouched (Undo available)",
                    immediatePersist = true
                )
                if (save != null) {
                    recordCommitReceiptWhenConfirmed(
                        worldId = initial.id,
                        baseRevision = initial.revision,
                        save = save,
                        origin = ReviewOrigin.AUDIT,
                        summary = "Applied $appliedCount safe Audit fix(es)",
                        itemCount = appliedCount
                    )
                }
            } else {
                _uiState.update { it.copy(statusBannerMessage = "All safe settings are already applied.") }
            }
        }
    }

    @Deprecated("Use repairAllSafeAuditIssues() — bulk auto-repair only applies safe settings.")
    fun repairAllCriticalAndMajorIssues() {
        repairAllSafeAuditIssues()
    }

    // --- Activation & Roleplay Simulator ---
    fun updateSimulatorInput(input: String) {
        _uiState.update { it.copy(simulatorInput = input) }
    }

    fun updateSimulatorMaxDepth(depth: Int) {
        _uiState.update { it.copy(simulatorMaxDepth = depth.coerceIn(0, 5)) }
        runActivationSimulation()
    }

    fun runActivationSimulation() {
        val active = _uiState.value.activeProject ?: return
        val input = _uiState.value.simulatorInput
        val depth = _uiState.value.simulatorMaxDepth
        val seed = _uiState.value.simulatorSeed
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                ActivationSimulatorEngine.simulateActivation(active, input, depth, seed = seed)
            }
            _uiState.update { it.copy(simulationResult = result) }
        }
    }

    fun rerollSimulatorSeed() {
        val nextSeed = (System.nanoTime() and 0x7FFF_FFFFL)
        _uiState.update { it.copy(simulatorSeed = nextSeed) }
        runActivationSimulation()
    }

    fun saveCurrentSimulationAsTestCase(name: String) {
        val state = _uiState.value
        val active = state.activeProject ?: return
        val result = state.simulationResult ?: return
        val cleanName = name.trim().ifBlank { "Case ${state.savedActivationTests.size + 1}" }
        val expectedActivated = (result.constantEntries.map { it.uid } + result.activatedSteps.map { it.entry.uid }).distinct()
        val expectedBlocked = result.suppressedEntries.map { it.entry.uid }.distinct()
        val testCase = SavedActivationTestCase(
            name = cleanName,
            sampleInput = state.simulatorInput,
            maxRecursionDepth = state.simulatorMaxDepth,
            seed = state.simulatorSeed,
            expectedActivatedUids = expectedActivated,
            expectedBlockedUids = expectedBlocked
        )
        val updatedList = state.savedActivationTests + testCase
        prefs.edit().putString("saved_activation_tests_${active.id}", SavedActivationTestCase.serializeListToJson(updatedList)).apply()
        _uiState.update { it.copy(savedActivationTests = updatedList, statusBannerMessage = "Saved test '$cleanName'") }
        runSavedActivationTest(testCase.id)
    }

    fun runSavedActivationTest(testCaseId: String, rerollSeed: Boolean = false) {
        val state = _uiState.value
        val active = state.activeProject ?: return
        val testCase = state.savedActivationTests.find { it.id == testCaseId } ?: return
        val seedOverride = if (rerollSeed) (System.nanoTime() and 0x7FFF_FFFFL) else null
        viewModelScope.launch {
            val runResult = withContext(Dispatchers.Default) {
                testCase.evaluate(active, seedOverride)
            }
            _uiState.update { current ->
                if (current.activeProject?.id != active.id) current
                else current.copy(activationTestResults = current.activationTestResults + (testCase.id to runResult))
            }
        }
    }

    fun runAllSavedActivationTests() {
        val state = _uiState.value
        val active = state.activeProject ?: return
        val cases = state.savedActivationTests
        if (cases.isEmpty()) return
        viewModelScope.launch {
            val results = withContext(Dispatchers.Default) {
                cases.associate { it.id to it.evaluate(active) }
            }
            _uiState.update { current ->
                if (current.activeProject?.id != active.id) current
                else current.copy(activationTestResults = results)
            }
        }
    }

    fun deleteSavedActivationTest(testCaseId: String) {
        val state = _uiState.value
        val active = state.activeProject ?: return
        val updatedList = state.savedActivationTests.filterNot { it.id == testCaseId }
        prefs.edit().putString("saved_activation_tests_${active.id}", SavedActivationTestCase.serializeListToJson(updatedList)).apply()
        _uiState.update {
            it.copy(
                savedActivationTests = updatedList,
                activationTestResults = it.activationTestResults - testCaseId
            )
        }
    }

    fun openPromptInspector(trace: PromptAssemblyTrace? = null) {
        val state = _uiState.value
        val resolved = trace ?: state.simulationResult?.let { sim ->
            PromptAssemblyTrace.fromSimulation(sim, state.simulatorSeed, "Local Simulation Trace")
        } ?: return
        _uiState.update { it.copy(inspectedPromptTrace = resolved) }
    }

    fun closePromptInspector() {
        _uiState.update { it.copy(inspectedPromptTrace = null) }
    }

    // --- Writing Studio ---
    fun requestWritingStudioPass(
        entryUid: Int,
        pass: WritingStudioPass,
        customInstruction: String = "",
        rangeStart: Int? = null,
        rangeEnd: Int? = null
    ) {
        val active = _uiState.value.activeProject ?: return
        val entry = active.lorebook.entries.find { it.uid == entryUid } ?: return
        val start = (rangeStart ?: 0).coerceIn(0, entry.content.length)
        val end = (rangeEnd ?: entry.content.length).coerceIn(start, entry.content.length)
        if (start >= end) {
            _uiState.update { it.copy(errorBannerMessage = "Entry text is empty. Write something before running Writing Studio.") }
            return
        }
        val selectedText = entry.content.substring(start, end)
        writingStudioJob?.cancel()
        _uiState.update { it.copy(isRunningWritingStudio = true, pendingWritingEdit = null, errorBannerMessage = null) }
        writingStudioJob = viewModelScope.launch {
            startBackgroundAiTask("Writing Studio (${pass.label})", "Refining '${entry.comment}'…")
            _uiState.update {
                it.copy(
                    aiTaskProgress = AiTaskProgress(
                        taskKey = "WRITING_STUDIO",
                        title = "Writing Studio (${pass.label})",
                        phaseIndex = 1,
                        totalPhases = 2,
                        phaseSteps = listOf(
                            AiPhaseStep("Analyze", completed = true, active = false),
                            AiPhaseStep("Rewrite", completed = false, active = true)
                        ),
                        rangeLabel = "Refining #${entry.uid} ${entry.comment}",
                        progressFraction = 0.55f
                    )
                )
            }
            try {
                val (revised, summary) = withContext(Dispatchers.IO) {
                    GeminiLoreService.runWritingStudioPass(active, entry, selectedText, pass, customInstruction)
                }
                val reasoning = GeminiLoreService.currentReasoningSnapshot()
                val current = _uiState.value.activeProject
                if (current?.id != active.id) {
                    _uiState.update { it.copy(isRunningWritingStudio = false) }
                    return@launch
                }
                val currentEntry = current.lorebook.entries.find { it.uid == entryUid }
                if (currentEntry == null || current.revision != active.revision) {
                    _uiState.update {
                        it.copy(
                            isRunningWritingStudio = false,
                            errorBannerMessage = "The entry changed while Writing Studio was running. Please run the pass again."
                        )
                    }
                    return@launch
                }
                val edit = WritingStudioEngine.buildEditProposal(
                    worldId = active.id,
                    baseRevision = active.revision,
                    entryUid = entryUid,
                    pass = pass,
                    customInstruction = customInstruction,
                    fullContent = currentEntry.content,
                    rangeStart = start,
                    rangeEnd = end,
                    proposedText = revised,
                    changeSummary = summary
                )
                recordAiActionInArchitectHistory(
                    projectId = active.id,
                    actionTitle = "Writing Studio (${pass.label}) · #${entry.uid} ${entry.comment}",
                    responseSummary = if (edit == null) "No edits needed." else summary,
                    reasoningText = reasoning,
                    diffSummary = if (edit == null) "" else "Before: ${selectedText.take(180).replace("\n", " ")}\nAfter: ${revised.take(180).replace("\n", " ")}"
                )
                if (edit == null) {
                    _uiState.update {
                        it.copy(
                            isRunningWritingStudio = false,
                            statusBannerMessage = "Writing Studio found no edits needed."
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isRunningWritingStudio = false,
                            pendingWritingEdit = edit
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                _uiState.update { it.copy(isRunningWritingStudio = false) }
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isRunningWritingStudio = false,
                        errorBannerMessage = error.localizedMessage ?: "Writing Studio request failed."
                    )
                }
            } finally {
                stopBackgroundAiTask()
                _uiState.update {
                    if (it.aiTaskProgress?.taskKey == "WRITING_STUDIO") it.copy(aiTaskProgress = null) else it
                }
            }
        }
    }

    fun cancelWritingStudioPass() {
        writingStudioJob?.cancel()
        writingStudioJob = null
        _uiState.update { it.copy(isRunningWritingStudio = false) }
    }

    fun dismissWritingStudioEdit() {
        cancelWritingStudioPass()
        _uiState.update { it.copy(pendingWritingEdit = null) }
    }

    fun applyPendingWritingStudioEdit(onResult: (Boolean) -> Unit = {}) {
        val edit = _uiState.value.pendingWritingEdit ?: run { onResult(false); return }
        val project = _uiState.value.activeProject ?: run { onResult(false); return }
        val base = ProjectReviewBase(edit.worldId, edit.baseRevision)
        if (!base.matches(project)) {
            recordReviewReceipt(
                ProjectReviewReceipt(
                    worldId = project.id,
                    origin = ReviewOrigin.WRITING_STUDIO,
                    outcome = ReviewOutcome.CONFLICT,
                    summary = "Blocked stale Writing Studio edit on #${edit.entryUid}",
                    targetIds = listOf(edit.entryUid.toString()),
                    baseRevision = edit.baseRevision,
                    itemCount = 1,
                    errorDetail = "World moved to revision ${project.revision}"
                )
            )
            _uiState.update {
                it.copy(
                    pendingWritingEdit = null,
                    errorBannerMessage = "This world changed since the Writing Studio preview. Run the pass again."
                )
            }
            onResult(false)
            return
        }
        val entry = project.lorebook.entries.find { it.uid == edit.entryUid }
        val updatedContent = entry?.let { WritingStudioEngine.applySelectionIfUnchanged(it.content, edit) }
        if (entry == null || updatedContent == null) {
            recordReviewReceipt(
                ProjectReviewReceipt(
                    worldId = project.id,
                    origin = ReviewOrigin.WRITING_STUDIO,
                    outcome = ReviewOutcome.CONFLICT,
                    summary = "Blocked Writing Studio edit on #${edit.entryUid}: text changed",
                    targetIds = listOf(edit.entryUid.toString()),
                    baseRevision = edit.baseRevision,
                    itemCount = 1,
                    errorDetail = "Target entry was deleted or modified"
                )
            )
            _uiState.update {
                it.copy(
                    pendingWritingEdit = null,
                    errorBannerMessage = "The selected text changed or was deleted. Nothing was overwritten."
                )
            }
            onResult(false)
            return
        }
        val candidate = base.prepare(project, listOf(updatedContent)) { world, nextText ->
            world.copy(
                lorebook = world.lorebook.copy(
                    entries = world.lorebook.entries.map { item ->
                        if (item.uid == edit.entryUid) item.copy(content = nextText) else item
                    }
                )
            )
        } ?: run { onResult(false); return }
        val save = commitProjectMutation(candidate, "Applied Writing Studio (${edit.pass.label})", immediatePersist = true)
            ?: run { onResult(false); return }
        viewModelScope.launch {
            save.second.join()
            val confirmed = (saveCoordinator.saveStates.value[project.id]?.durableRevision ?: 0L) >= save.first
            recordReviewReceipt(
                ProjectReviewReceipt(
                    worldId = project.id,
                    origin = ReviewOrigin.WRITING_STUDIO,
                    outcome = if (confirmed) ReviewOutcome.APPLIED else ReviewOutcome.FAILED,
                    summary = "Writing Studio ${edit.pass.label} on #${edit.entryUid}: ${edit.changeSummary}",
                    targetIds = listOf(edit.entryUid.toString()),
                    baseRevision = edit.baseRevision,
                    resultRevision = if (confirmed) save.first else null,
                    itemCount = 1,
                    errorDetail = if (confirmed) null else "Edit save could not be confirmed"
                )
            )
            if (confirmed) {
                _uiState.update { it.copy(pendingWritingEdit = null) }
            }
            onResult(confirmed)
        }
    }

    fun setArchitectScope(scope: ArchitectContextScope) {
        _uiState.update { it.copy(architectScope = scope) }
    }

    fun buildArchitectContextPreview(): ArchitectContextPreview? {
        val state = _uiState.value
        val active = state.activeProject ?: return null
        return ArchitectContextBuilder.buildPreview(
            project = active,
            scope = state.architectScope,
            activeEntry = state.activeEntry,
            activeCard = state.activeCard,
            selectedEntryUids = state.multiSelectedEntryUids,
            profile = state.activeConnectionProfile,
            useMockAiMode = state.useMockAiMode
        )
    }

    fun askArchitectWhy(question: String) {
        val state = _uiState.value
        val prompt = ArchitectContextBuilder.buildAskWhyPrompt(
            question = question,
            activeCard = state.activeCard,
            activeEntry = state.activeEntry
        )
        sendArchitectPrompt(prompt)
    }

    // --- Draft World Overview ---
    fun buildLocalWorldOverview() {
        val active = _uiState.value.activeProject ?: return
        worldOverviewAiJob?.cancel()
        viewModelScope.launch {
            val draft = withContext(Dispatchers.Default) {
                WorldOverviewExtractor.buildLocalOverview(active)
            }
            _uiState.update { current ->
                if (current.activeProject?.id != active.id) current
                else current.copy(worldOverviewDraft = draft, isDraftingWorldOverview = false)
            }
        }
    }

    fun reconcileWorldOverviewWithAi() {
        val state = _uiState.value
        val active = state.activeProject ?: return
        val localDraft = state.worldOverviewDraft ?: return
        worldOverviewAiJob?.cancel()
        _uiState.update { it.copy(isDraftingWorldOverview = true, errorBannerMessage = null) }
        worldOverviewAiJob = viewModelScope.launch {
            startBackgroundAiTask("World Overview AI", "Reconciling world overview…")
            _uiState.update {
                it.copy(
                    aiTaskProgress = AiTaskProgress(
                        taskKey = "WORLD_OVERVIEW",
                        title = "World Overview AI",
                        phaseIndex = 1,
                        totalPhases = 2,
                        phaseSteps = listOf(
                            AiPhaseStep("Extract", completed = true, active = false),
                            AiPhaseStep("Reconcile", completed = false, active = true)
                        ),
                        rangeLabel = "Reconciling premise & Story Pillars",
                        progressFraction = 0.55f
                    )
                )
            }
            try {
                val reconciled = withContext(Dispatchers.IO) {
                    GeminiLoreService.reconcileWorldOverview(active, localDraft)
                }
                val reasoning = GeminiLoreService.currentReasoningSnapshot()
                _uiState.update { current ->
                    if (current.activeProject?.id != active.id) current
                    else current.copy(worldOverviewDraft = reconciled, isDraftingWorldOverview = false)
                }
                recordAiActionInArchitectHistory(
                    projectId = active.id,
                    actionTitle = "AI Reconcile World Overview",
                    responseSummary = "Reconciled premise, tone, and ${reconciled.pillars.size} Story Pillar(s).",
                    reasoningText = reasoning,
                    diffSummary = "Premise: ${reconciled.premise.take(200).replace("\n", " ")}\nPillars: ${reconciled.pillars.take(5).joinToString("; ") { it.title }}"
                )
            } catch (cancelled: CancellationException) {
                _uiState.update { it.copy(isDraftingWorldOverview = false) }
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isDraftingWorldOverview = false,
                        errorBannerMessage = error.localizedMessage ?: "AI overview failed. Local draft is still available."
                    )
                }
            } finally {
                stopBackgroundAiTask()
                _uiState.update {
                    if (it.aiTaskProgress?.taskKey == "WORLD_OVERVIEW") it.copy(aiTaskProgress = null) else it
                }
            }
        }
    }

    fun cancelWorldOverviewAi() {
        worldOverviewAiJob?.cancel()
        worldOverviewAiJob = null
        _uiState.update { it.copy(isDraftingWorldOverview = false) }
    }

    fun dismissWorldOverviewDraft() {
        cancelWorldOverviewAi()
        _uiState.update { it.copy(worldOverviewDraft = null) }
    }

    fun applyWorldOverviewDraft(
        base: ProjectReviewBase,
        draft: WorldOverviewDraft,
        approval: WorldOverviewApproval,
        openForgeAfter: Boolean = false,
        onResult: (Boolean) -> Unit
    ) {
        val project = _uiState.value.activeProject
        if (project == null || !base.matches(project)) {
            if (project != null && !base.matches(project)) {
                recordReviewReceipt(
                    ProjectReviewReceipt(
                        worldId = project.id,
                        origin = ReviewOrigin.OVERVIEW,
                        outcome = ReviewOutcome.CONFLICT,
                        summary = "Blocked stale World Overview apply",
                        baseRevision = base.revision,
                        itemCount = 1,
                        errorDetail = "World moved to revision ${project.revision}"
                    )
                )
            }
            _uiState.update { it.copy(errorBannerMessage = "This world changed. Rebuild World Overview before applying.") }
            onResult(false)
            return
        }

        val candidate = base.prepare(project, listOf(approval)) { world, sel ->
            draft.applyApprovedTo(world, sel)
        }
        val persisted = (saveCoordinator.saveStates.value[project.id]?.durableRevision ?: project.revision) >= project.revision
        val save = if (candidate != null) {
            commitProjectMutation(candidate, "Applied World Overview draft", immediatePersist = true)
                ?: run { onResult(false); return }
        } else if (!persisted) {
            commitProjectMutation(project, recordUndo = false, immediatePersist = true)
                ?: run { onResult(false); return }
        } else null

        viewModelScope.launch {
            save?.second?.join()
            val confirmed = if (save != null) {
                (saveCoordinator.saveStates.value[project.id]?.durableRevision ?: 0L) >= save.first
            } else persisted
            recordReviewReceipt(
                ProjectReviewReceipt(
                    worldId = project.id,
                    origin = ReviewOrigin.OVERVIEW,
                    outcome = if (confirmed) ReviewOutcome.APPLIED else ReviewOutcome.FAILED,
                    summary = if (confirmed) "Applied World Overview (${approval.approvedPillarIds.size} pillar(s))" else "Failed to confirm World Overview save",
                    baseRevision = base.revision,
                    resultRevision = if (confirmed) (save?.first ?: project.revision) else null,
                    itemCount = maxOf(1, approval.approvedPillarIds.size),
                    errorDetail = if (confirmed) null else "World Overview save could not be confirmed"
                )
            )
            if (confirmed && _uiState.value.activeProject?.id == project.id) {
                val targetScenario = (candidate ?: project).wizardState.freeformScenario
                _uiState.update {
                    it.copy(
                        worldOverviewDraft = null,
                        rawIdeaInput = if (openForgeAfter) targetScenario else it.rawIdeaInput,
                        forgeStage = if (openForgeAfter) 0 else it.forgeStage
                    )
                }
                if (openForgeAfter) setMainTab(MainWorkspaceTab.FORGE)
            }
            onResult(confirmed)
        }
    }

    // --- Live Architect Co-Pilot & Prompt Studio ---
    private fun serializeSavedPromptTemplates(list: List<SavedArchitectPromptTemplate>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("targetSlot", item.targetSlot)
                    put("content", item.content)
                    put("updatedAt", item.updatedAt)
                }
            )
        }
        return arr.toString()
    }

    private fun deserializeSavedPromptTemplates(
        rawJson: String?,
        defaultSlot: String,
        builtinDefaults: List<SavedArchitectPromptTemplate>
    ): List<SavedArchitectPromptTemplate> {
        if (rawJson.isNullOrBlank()) return builtinDefaults
        return runCatching {
            val arr = JSONArray(rawJson)
            val loaded = mutableListOf<SavedArchitectPromptTemplate>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { "tpl_$i" }
                val name = obj.optString("name").trim()
                val content = obj.optString("content")
                if (name.isNotBlank() && content.isNotBlank()) {
                    // Always keep built-in master templates synced to the latest code defaults unless customized under a new ID
                    val builtinMatch = builtinDefaults.find { it.id == id }
                    loaded.add(
                        SavedArchitectPromptTemplate(
                            id = id,
                            name = name,
                            targetSlot = obj.optString("targetSlot", defaultSlot),
                            content = builtinMatch?.content ?: content,
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            val missingBuiltins = builtinDefaults.filter { b -> loaded.none { it.id == b.id } }
            missingBuiltins + loaded
        }.getOrDefault(builtinDefaults)
    }

    private fun startBackgroundAiTask(title: String, detail: String = "") {
        AiBackgroundService.start(getApplication<Application>(), title, detail)
    }

    private fun updateBackgroundAiTask(title: String, detail: String = "") {
        AiBackgroundService.update(getApplication<Application>(), title, detail)
    }

    private fun stopBackgroundAiTask() {
        AiBackgroundService.stop(getApplication<Application>())
    }

    private fun recordAiActionInArchitectHistory(
        projectId: String,
        actionTitle: String,
        responseSummary: String,
        reasoningText: String,
        diffSummary: String = ""
    ) {
        val body = buildString {
            appendLine("**[$actionTitle]**")
            if (responseSummary.isNotBlank()) {
                appendLine(responseSummary.trim())
            }
            if (diffSummary.isNotBlank()) {
                appendLine()
                appendLine("**Diff / Changes:**")
                append(diffSummary.trim())
            }
        }.trim()
        val msg = ArchitectMessage(
            isUser = false,
            text = body,
            reasoningText = reasoningText.trim()
        )
        if (_uiState.value.activeProjectId == projectId) {
            val updated = _uiState.value.architectMessages + msg
            saveWorldArchitectHistory(projectId, updated)
            _uiState.update { it.copy(architectMessages = updated) }
        } else {
            val existing = loadWorldArchitectHistory(projectId)
            saveWorldArchitectHistory(projectId, existing + msg)
        }
    }

    private fun saveWorldArchitectHistory(projectId: String, messages: List<ArchitectMessage>) {
        if (projectId.isBlank()) return
        val arr = JSONArray()
        // Save the last 40 messages to keep persistence fast and lightweight
        messages.takeLast(40).forEach { msg ->
            arr.put(
                JSONObject().apply {
                    put("id", msg.id)
                    put("isUser", msg.isUser)
                    put("text", msg.text)
                    put("reasoningText", msg.reasoningText)
                    put("timestamp", msg.timestamp)
                    if (!msg.proposalProjectId.isNullOrBlank()) put("proposalProjectId", msg.proposalProjectId)
                    if (msg.proposalRevision != null) put("proposalRevision", msg.proposalRevision)
                    if (msg.proposals.isNotEmpty()) {
                        val propArr = JSONArray()
                        msg.proposals.forEach { p ->
                            propArr.put(
                                JSONObject().apply {
                                    put("id", p.id)
                                    put("actionType", p.actionType.name)
                                    put("title", p.title)
                                    put("summary", p.summary)
                                    if (p.targetEntryUid != null) put("targetEntryUid", p.targetEntryUid)
                                    if (!p.targetCardId.isNullOrBlank()) put("targetCardId", p.targetCardId)
                                    put("isApplied", p.isApplied)
                                    put("isRejected", p.isRejected)
                                }
                            )
                        }
                        put("proposals", propArr)
                    }
                }
            )
        }
        prefs.edit().putString("architect_history_world_$projectId", arr.toString()).apply()
    }

    private fun serializeCustomQuickPrompts(list: List<CustomQuickPrompt>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("slashCommand", item.slashCommand)
                    put("label", item.label)
                    put("promptTemplate", item.promptTemplate)
                }
            )
        }
        return arr.toString()
    }

    private fun deserializeCustomQuickPrompts(raw: String?): List<CustomQuickPrompt> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val cmd = obj.optString("slashCommand").trim()
                    val template = obj.optString("promptTemplate").trim()
                    if (cmd.isNotEmpty() && template.isNotEmpty()) {
                        add(
                            CustomQuickPrompt(
                                id = obj.optString("id", UUID.randomUUID().toString()),
                                slashCommand = if (cmd.startsWith("/")) cmd else "/$cmd",
                                label = obj.optString("label", cmd).trim(),
                                promptTemplate = template
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveAuditCheckpoint(worldId: String, profile: AuditRuntimeProfile, failedBatches: Set<Int>, summary: String) {
        if (failedBatches.isEmpty()) {
            prefs.edit().remove("audit_checkpoint_$worldId").apply()
            return
        }
        val obj = JSONObject().apply {
            put("profile", profile.name)
            put("summary", summary)
            put("failed", JSONArray(failedBatches.sorted()))
            put("savedAt", System.currentTimeMillis())
        }
        prefs.edit().putString("audit_checkpoint_$worldId", obj.toString()).apply()
    }

    private fun loadWorldArchitectHistory(projectId: String): List<ArchitectMessage> {
        val raw = prefs.getString("architect_history_world_$projectId", null)
        val defaultMsg = listOf(
            ArchitectMessage(
                isUser = false,
                text = "Ready on your world. Ask a question, tap ✦ (or type /) for quick commands, or open ⚙ to customize prompts and text size."
            )
        )
        if (raw.isNullOrBlank()) return defaultMsg
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<ArchitectMessage>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val restoredProposals = obj.optJSONArray("proposals")?.let { propArr ->
                    buildList {
                        for (j in 0 until propArr.length()) {
                            val pObj = propArr.optJSONObject(j) ?: continue
                            val action = runCatching { ArchitectActionType.valueOf(pObj.optString("actionType")) }.getOrNull() ?: continue
                            add(
                                ArchitectProposal(
                                    id = pObj.optString("id", UUID.randomUUID().toString()),
                                    actionType = action,
                                    title = pObj.optString("title", action.label),
                                    summary = pObj.optString("summary", ""),
                                    targetEntryUid = if (pObj.has("targetEntryUid") && !pObj.isNull("targetEntryUid")) pObj.optInt("targetEntryUid") else null,
                                    targetCardId = pObj.optString("targetCardId").takeIf { it.isNotBlank() },
                                    isApplied = pObj.optBoolean("isApplied", false),
                                    isRejected = pObj.optBoolean("isRejected", false)
                                )
                            )
                        }
                    }
                }.orEmpty()
                list.add(
                    ArchitectMessage(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        isUser = obj.optBoolean("isUser", false),
                        text = obj.optString("text", ""),
                        reasoningText = obj.optString("reasoningText", ""),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        proposalProjectId = obj.optString("proposalProjectId").takeIf { it.isNotBlank() },
                        proposalRevision = if (obj.has("proposalRevision") && !obj.isNull("proposalRevision")) obj.optLong("proposalRevision") else null,
                        proposals = restoredProposals
                    )
                )
            }
            if (list.isEmpty()) defaultMsg else list
        }.getOrDefault(defaultMsg)
    }

    // --- Global Custom World-Building Modules ---
    private fun serializeCustomModules(list: List<CustomForgeModule>): String {
        val arr = JSONArray()
        list.forEach { mod ->
            arr.put(
                JSONObject().apply {
                    put("id", mod.id)
                    put("name", mod.name)
                    put("description", mod.description)
                    put("defaultType", mod.defaultType.name)
                }
            )
        }
        return arr.toString()
    }

    private fun deserializeCustomModules(rawJson: String?): List<CustomForgeModule> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            val list = mutableListOf<CustomForgeModule>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                if (name.isNotBlank()) {
                    val typeName = obj.optString("defaultType", EntryTemplateType.CONCEPT.name)
                    val defType = runCatching { EntryTemplateType.valueOf(typeName) }.getOrDefault(EntryTemplateType.CONCEPT)
                    list.add(
                        CustomForgeModule(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            name = name,
                            description = obj.optString("description", ""),
                            defaultType = defType
                        )
                    )
                }
            }
            list
        }.getOrDefault(emptyList())
    }

    fun addCustomWorldModule(name: String, description: String = "", defaultType: EntryTemplateType = EntryTemplateType.CONCEPT) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val active = _uiState.value.activeProject ?: return
        val currentCustom = active.forgeConfig.customModules
        if (currentCustom.any { it.name.equals(cleanName, ignoreCase = true) }) {
            _uiState.update { it.copy(statusBannerMessage = "Module '$cleanName' already exists.") }
            return
        }
        val newMod = CustomForgeModule(name = cleanName, description = description.trim(), defaultType = defaultType)
        val updatedCustom = currentCustom + newMod
        val updatedEnabled = active.forgeConfig.enabledCustomModuleIds + newMod.id
        prefs.edit().putString("global_custom_forge_modules_json", serializeCustomModules(updatedCustom)).apply()
        
        val updatedConfig = active.forgeConfig.copy(
            customModules = updatedCustom,
            enabledCustomModuleIds = updatedEnabled
        )
        commitProjectMutation(
            active.copy(forgeConfig = updatedConfig),
            "Added custom module '${newMod.name}'",
            immediatePersist = true
        )
    }

    fun toggleCustomWorldModule(moduleId: String) {
        val active = _uiState.value.activeProject ?: return
        val currentEnabled = active.forgeConfig.enabledCustomModuleIds
        val nextEnabled = if (moduleId in currentEnabled) currentEnabled - moduleId else currentEnabled + moduleId
        val updatedConfig = active.forgeConfig.copy(enabledCustomModuleIds = nextEnabled)
        commitProjectMutation(
            active.copy(forgeConfig = updatedConfig),
            recordUndo = false,
            immediatePersist = true
        )
    }

    fun deleteCustomWorldModule(moduleId: String) {
        val active = _uiState.value.activeProject ?: return
        val updatedCustom = active.forgeConfig.customModules.filterNot { it.id == moduleId }
        val updatedEnabled = active.forgeConfig.enabledCustomModuleIds - moduleId
        prefs.edit().putString("global_custom_forge_modules_json", serializeCustomModules(updatedCustom)).apply()
        val updatedConfig = active.forgeConfig.copy(
            customModules = updatedCustom,
            enabledCustomModuleIds = updatedEnabled
        )
        commitProjectMutation(
            active.copy(forgeConfig = updatedConfig),
            "Deleted custom module",
            immediatePersist = true
        )
    }

    fun updateArchitectPromptSettings(settings: ArchitectPromptSettings) {
        val unified = settings.copy(reasoningFontSizeScale = settings.fontSizeScale)
        GeminiLoreService.activePromptSettings = unified
        prefs.edit()
            .putString("architect_persona_preset_v2", unified.personaPreset.name)
            .putString("architect_persona_prompt_v2", unified.personaPrompt)
            .putString("architect_system_instructions_v2", unified.systemPromptInstructions)
            .putString("architect_prefill_text", unified.prefillText)
            .putString("architect_prefill_placement", unified.prefillPlacement.name)
            .putFloat("architect_font_size_scale", unified.fontSizeScale)
            .putFloat("architect_reasoning_font_size_scale", unified.fontSizeScale)
            .putBoolean("architect_start_reasoning_collapsed", unified.startReasoningCollapsed)
            .putBoolean("architect_auto_follow_reasoning", unified.autoFollowReasoning)
            .putBoolean("architect_keep_screen_awake_ai", unified.keepScreenAwakeDuringAi)
            .putString("architect_custom_quick_prompts_json", serializeCustomQuickPrompts(unified.customQuickPrompts))
            .putString("stage_prompt_seed_reader", unified.seedReaderPrompt)
            .putString("stage_prompt_blueprint_architect", unified.blueprintArchitectPrompt)
            .putString("stage_prompt_batch_forger", unified.batchForgerPrompt)
            .putString("stage_prompt_ai_auditor", unified.aiAuditorPrompt)
            .putString("stage_prompt_canon_expander", unified.canonExpanderPrompt)
            .putString("architect_saved_persona_templates_json", serializeSavedPromptTemplates(unified.savedPersonaTemplates))
            .putString("architect_saved_system_templates_json", serializeSavedPromptTemplates(unified.savedSystemTemplates))
            .apply()
        _uiState.update {
            it.copy(
                architectPromptSettings = unified,
                statusBannerMessage = "Saved Agent Settings."
            )
        }
    }

    fun resetArchitectPromptSettingsToDefault() {
        val current = _uiState.value.architectPromptSettings
        val customPersonas = current.savedPersonaTemplates.filterNot { tpl ->
            DEFAULT_SAVED_PERSONA_TEMPLATES.any { it.id == tpl.id }
        }
        val customSystems = current.savedSystemTemplates.filterNot { tpl ->
            DEFAULT_SAVED_SYSTEM_TEMPLATES.any { it.id == tpl.id }
        }
        val defaults = ArchitectPromptSettings(
            savedPersonaTemplates = DEFAULT_SAVED_PERSONA_TEMPLATES + customPersonas,
            savedSystemTemplates = DEFAULT_SAVED_SYSTEM_TEMPLATES + customSystems
        )
        updateArchitectPromptSettings(defaults)
    }

    fun clearArchitectHistory() {
        val activeProjId = _uiState.value.activeProjectId
        val defaultMsg = listOf(
            ArchitectMessage(
                isUser = false,
                text = "Ready on your world. Ask a question, tap ✦ (or type /) for quick commands, or open ⚙ to customize prompts and text size."
            )
        )
        prefs.edit().remove("architect_history_world_$activeProjId").apply()
        _uiState.update {
            it.copy(
                architectMessages = defaultMsg,
                statusBannerMessage = "Cleared Architect conversation history."
            )
        }
    }

    fun regenerateLatestArchitectMessage() {
        val messages = _uiState.value.architectMessages
        if (messages.isEmpty() || _uiState.value.isBusy) return
        val lastUserIdx = messages.indexOfLast { it.isUser }
        if (lastUserIdx == -1) return
        val lastUserPrompt = messages[lastUserIdx].text
        // Trim messages back to just before the last assistant response
        val truncatedMessages = messages.subList(0, lastUserIdx + 1)
        _uiState.update { it.copy(architectMessages = truncatedMessages) }
        sendArchitectPromptInternal(lastUserPrompt, isRegeneration = true)
    }

    fun sendArchitectPrompt(prompt: String) {
        if (prompt.isBlank()) return
        val userMsg = ArchitectMessage(isUser = true, text = prompt.trim())
        _uiState.update {
            it.copy(
                architectMessages = it.architectMessages + userMsg
            )
        }
        sendArchitectPromptInternal(prompt.trim(), isRegeneration = false)
    }

    private fun sendArchitectPromptInternal(prompt: String, isRegeneration: Boolean) {
        val active = _uiState.value.activeProject ?: return
        val activeProjId = active.id
        val isMockMode = _uiState.value.useMockAiMode
        val promptSettings = _uiState.value.architectPromptSettings
        _uiState.update {
            it.copy(
                isBusy = true,
                busyStepLabel = if (isRegeneration) "Architect regenerating universe synthesis..." else "Architect analyzing universe graph & surfaces..."
            )
        }

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            startBackgroundAiTask("World Architect", "Thinking…")
            try {
                val currentScope = _uiState.value.architectScope
                val selectedEntriesList = active.lorebook.entries.filter { it.uid in _uiState.value.multiSelectedEntryUids }
                val res = GeminiLoreService.askArchitectCoPilot(
                    project = active,
                    activeEntry = _uiState.value.activeEntry,
                    activeCard = _uiState.value.activeCard,
                    userPrompt = prompt,
                    useMockMode = isMockMode,
                    promptSettings = promptSettings,
                    scope = currentScope,
                    selectedEntries = selectedEntriesList
                )
                ensureActive()
                res.fold(
                    onSuccess = { replyMsg ->
                        _uiState.update {
                            if (it.activeProject?.id != activeProjId) return@update it.copy(isBusy = false)
                            val updated = it.architectMessages + replyMsg.copy(
                                proposalProjectId = activeProjId,
                                proposalRevision = active.revision
                            )
                            saveWorldArchitectHistory(activeProjId, updated)
                            it.copy(
                                isBusy = false,
                                architectMessages = updated
                            )
                        }
                    },
                    onFailure = { err ->
                        if (err is CancellationException) return@fold
                        if (isMockMode) {
                            val fallback = GeminiLoreService.askArchitectCoPilot(
                                project = active,
                                activeEntry = _uiState.value.activeEntry,
                                activeCard = _uiState.value.activeCard,
                                userPrompt = prompt,
                                useMockMode = true,
                                promptSettings = promptSettings,
                                scope = currentScope,
                                selectedEntries = selectedEntriesList
                            ).getOrNull()
                            ensureActive()
                            _uiState.update {
                                if (it.activeProject?.id != activeProjId) return@update it.copy(isBusy = false)
                                val updated = if (fallback != null) {
                                    it.architectMessages + fallback.copy(
                                        proposalProjectId = activeProjId,
                                        proposalRevision = active.revision
                                    )
                                } else it.architectMessages
                                saveWorldArchitectHistory(activeProjId, updated)
                                it.copy(
                                    isBusy = false,
                                    architectMessages = updated,
                                    errorBannerMessage = err.localizedMessage
                                )
                            }
                        } else {
                            val errMsg = err.localizedMessage ?: "Live AI provider request failed."
                            val errorReply = ArchitectMessage(
                                isUser = false,
                                text = "⚠️ **Live AI Provider Error**: $errMsg\n\nNo changes were proposed or applied. Check your API key/model in **Connection Profiles**, retry your prompt, or toggle **Synth** mode if you want offline deterministic proposals.",
                                reasoningText = "Provider call failed in Live AI mode; preserved user prompt without substituting synthetic mock output."
                            )
                            _uiState.update {
                                if (it.activeProject?.id != activeProjId) return@update it.copy(isBusy = false)
                                val updated = it.architectMessages + errorReply
                                saveWorldArchitectHistory(activeProjId, updated)
                                it.copy(
                                    isBusy = false,
                                    architectMessages = updated,
                                    errorBannerMessage = errMsg
                                )
                            }
                        }
                    }
                )
            } finally {
                stopBackgroundAiTask()
            }
        }
    }

    fun updateArchitectProposalDraft(messageId: String, updatedProposal: ArchitectProposal) {
        val activeProjId = _uiState.value.activeProject?.id
        _uiState.update { state ->
            val updatedMsgs = state.architectMessages.map { msg ->
                if (msg.id == messageId) {
                    msg.copy(
                        proposals = msg.proposals.map { p ->
                            if (p.id == updatedProposal.id) updatedProposal else p
                        }
                    )
                } else msg
            }
            if (activeProjId != null) {
                saveWorldArchitectHistory(activeProjId, updatedMsgs)
            }
            state.copy(
                architectMessages = updatedMsgs,
                statusBannerMessage = "Saved draft edits for proposal: ${updatedProposal.title}"
            )
        }
    }

    fun rejectArchitectProposal(messageId: String, proposalId: String) {
        val activeProjId = _uiState.value.activeProject?.id
        _uiState.update { state ->
            val updatedMsgs = state.architectMessages.map { msg ->
                if (msg.id == messageId) {
                    msg.copy(
                        proposals = msg.proposals.map { p ->
                            if (p.id == proposalId) p.copy(isRejected = true) else p
                        }
                    )
                } else msg
            }
            if (activeProjId != null) {
                saveWorldArchitectHistory(activeProjId, updatedMsgs)
            }
            state.copy(
                architectMessages = updatedMsgs,
                statusBannerMessage = "Proposal rejected — canon unchanged."
            )
        }
    }

    fun applyAllArchitectProposals(messageId: String) {
        val message = _uiState.value.architectMessages.find { it.id == messageId } ?: return
        applyArchitectSelection(message, message.proposals.filter { !it.isApplied && !it.isRejected })
    }

    fun rejectAllArchitectProposals(messageId: String) {
        val activeProjId = _uiState.value.activeProject?.id
        _uiState.update { state ->
            val updatedMsgs = state.architectMessages.map { msg ->
                if (msg.id == messageId) {
                    msg.copy(
                        proposals = msg.proposals.map { p ->
                            if (!p.isApplied) p.copy(isRejected = true) else p
                        }
                    )
                } else msg
            }
            if (activeProjId != null) {
                saveWorldArchitectHistory(activeProjId, updatedMsgs)
            }
            state.copy(
                architectMessages = updatedMsgs,
                statusBannerMessage = "Rejected all pending proposals in message."
            )
        }
    }

    fun undoLastMutation() = undo()

    private fun applyEntryFieldUpdatesToEntry(base: STEntry, updates: Map<String, String>): STEntry {
        var mutated = base
        fun parseCsv(raw: String): List<String> =
            raw.split(",", "\n").map { it.trim() }.filter { it.isNotEmpty() }
        updates.forEach { (k, v) ->
            mutated = when (k) {
                "comment", "title" -> mutated.copy(comment = v)
                "content" -> mutated.copy(content = v)
                "key", "keys" -> mutated.copy(key = parseCsv(v))
                "keysecondary", "secondaryKeys" -> mutated.copy(keysecondary = parseCsv(v))
                "constant" -> mutated.copy(constant = v.toBooleanStrictOrNull() ?: mutated.constant)
                "disable" -> mutated.copy(disable = v.toBooleanStrictOrNull() ?: mutated.disable)
                "selective" -> mutated.copy(selective = v.toBooleanStrictOrNull() ?: mutated.selective)
                "selectiveLogic" -> mutated.copy(selectiveLogic = v.toIntOrNull()?.coerceIn(0, 3) ?: mutated.selectiveLogic)
                "useRegex", "use_regex" -> mutated.copy(useRegex = v.toBooleanStrictOrNull() ?: mutated.useRegex)
                "folder" -> mutated.copy(folder = v)
                "tags" -> mutated.copy(tags = parseCsv(v))
                "order", "insertion_order", "order_value" -> mutated.copy(order = v.toIntOrNull()?.coerceIn(0, 1000) ?: mutated.order)
                "position" -> mutated.copy(position = v.toIntOrNull()?.coerceIn(0, 7) ?: mutated.position)
                "depth" -> mutated.copy(depth = v.toIntOrNull()?.coerceIn(0, 999) ?: mutated.depth)
                "role" -> mutated.copy(role = v)
                "probability" -> mutated.copy(probability = v.toIntOrNull()?.coerceIn(1, 100) ?: mutated.probability)
                "useProbability" -> mutated.copy(useProbability = v.toBooleanStrictOrNull() ?: mutated.useProbability)
                "sticky" -> mutated.copy(sticky = v.toIntOrNull()?.coerceAtLeast(0) ?: mutated.sticky)
                "cooldown" -> mutated.copy(cooldown = v.toIntOrNull()?.coerceAtLeast(0) ?: mutated.cooldown)
                "delay" -> mutated.copy(delay = v.toIntOrNull()?.coerceAtLeast(0) ?: mutated.delay)
                "group", "group_name" -> mutated.copy(group = v)
                "groupOverride", "group_override" -> mutated.copy(groupOverride = v.toBooleanStrictOrNull() ?: mutated.groupOverride)
                "groupWeight", "group_weight" -> mutated.copy(groupWeight = v.toIntOrNull()?.coerceIn(1, 1000) ?: mutated.groupWeight)
                "useGroupScoring", "use_group_scoring" -> mutated.copy(useGroupScoring = v.toBooleanStrictOrNull() ?: mutated.useGroupScoring)
                "preventRecursion", "prevent_recursion" -> mutated.copy(preventRecursion = v.toBooleanStrictOrNull() ?: mutated.preventRecursion)
                "excludeRecursion", "exclude_recursion" -> mutated.copy(excludeRecursion = v.toBooleanStrictOrNull() ?: mutated.excludeRecursion)
                "delayUntilRecursion", "delay_until_recursion" -> mutated.copy(delayUntilRecursion = v.toBooleanStrictOrNull() ?: mutated.delayUntilRecursion)
                "scanDepth" -> mutated.copy(scanDepth = v.toIntOrNull())
                "caseSensitive" -> mutated.copy(caseSensitive = v.toBooleanStrictOrNull() ?: mutated.caseSensitive)
                "matchWholeWords" -> mutated.copy(matchWholeWords = v.toBooleanStrictOrNull())
                "outletName", "outlet", "wi_marker" -> mutated.copy(outletName = v)
                "vectorized" -> mutated.copy(vectorized = v.toBooleanStrictOrNull() ?: mutated.vectorized)
                "triggers" -> mutated.copy(triggers = parseCsv(v))
                "addMemo" -> mutated.copy(addMemo = v.toBooleanStrictOrNull() ?: mutated.addMemo)
                "characterFilterNames" -> mutated.copy(
                    characterFilter = mutated.characterFilter.copy(names = parseCsv(v))
                )
                "characterFilterTags" -> mutated.copy(
                    characterFilter = mutated.characterFilter.copy(tags = parseCsv(v))
                )
                "characterFilterIsExclude" -> mutated.copy(
                    characterFilter = mutated.characterFilter.copy(
                        isExclude = v.toBooleanStrictOrNull() ?: mutated.characterFilter.isExclude
                    )
                )
                "sceneEventType" -> mutated.copy(sceneEventType = v)
                "sceneSeverity" -> mutated.copy(sceneSeverity = v)
                "activeInstructionEnabled" -> mutated.copy(
                    activeInstructionEnabled = v.toBooleanStrictOrNull() ?: mutated.activeInstructionEnabled
                )
                "ignoreBudget" -> mutated.copy(ignoreBudget = v.toBooleanStrictOrNull() ?: mutated.ignoreBudget)
                "excludeGreeting" -> mutated.copy(excludeGreeting = v.toBooleanStrictOrNull() ?: mutated.excludeGreeting)
                else -> mutated
            }
        }
        return mutated
    }

    fun applyArchitectProposal(messageId: String, proposal: ArchitectProposal) {
        val message = _uiState.value.architectMessages.find { it.id == messageId } ?: return
        val pending = message.proposals.find { it.id == proposal.id } ?: return
        if (pending.isApplied || pending.isRejected || pending.actionType != proposal.actionType) return
        applyArchitectSelection(message, listOf(proposal))
    }

    private fun applyArchitectSelection(message: ArchitectMessage, proposals: List<ArchitectProposal>) {
        if (proposals.isEmpty()) return
        val active = _uiState.value.activeProject ?: return
        val targetIds = proposals.mapNotNull {
            it.targetCardId ?: it.proposedCard?.id ?: it.targetEntryUid?.toString() ?: it.proposedEntry?.uid?.toString()
        }.distinct()
        if (!message.matchesProposalBase(active)) {
            recordReviewReceipt(
                ProjectReviewReceipt(
                    worldId = active.id,
                    origin = ReviewOrigin.ARCHITECT,
                    outcome = ReviewOutcome.CONFLICT,
                    summary = "Blocked stale Architect selection (${proposals.size})",
                    targetIds = targetIds,
                    baseRevision = message.proposalRevision ?: active.revision,
                    itemCount = proposals.size,
                    errorDetail = "World moved to revision ${active.revision}"
                )
            )
            _uiState.update {
                it.copy(errorBannerMessage = "This world changed since review. Ask Architect for a fresh proposal.")
            }
            return
        }
        val candidate = message.reviewBase?.prepare(active, proposals, ::prepareArchitectChange)
        if (candidate == null) {
            recordReviewReceipt(
                ProjectReviewReceipt(
                    worldId = active.id,
                    origin = ReviewOrigin.ARCHITECT,
                    outcome = ReviewOutcome.FAILED,
                    summary = "Rejected invalid Architect selection (${proposals.size})",
                    targetIds = targetIds,
                    baseRevision = active.revision,
                    itemCount = proposals.size,
                    errorDetail = "Selection had a missing, unchanged, or unsupported change"
                )
            )
            _uiState.update {
                it.copy(errorBannerMessage = "The selection has a missing, unchanged or unsupported change. Nothing was applied. Use Audit or Forge directly for automatic repairs or recommendations.")
            }
            return
        }
        val selectedIds = proposals.map { it.id }.toSet()
        val label = if (proposals.size == 1) "Applied ${proposals.single().title}"
            else "Applied ${proposals.size} Architect proposals"
        val (revision, saveJob) = commitProjectMutation(candidate, label, immediatePersist = true) ?: return
        viewModelScope.launch {
            saveJob.join()
            val confirmed = (saveCoordinator.saveStates.value[active.id]?.durableRevision ?: 0L) >= revision
            recordReviewReceipt(
                ProjectReviewReceipt(
                    worldId = active.id,
                    origin = ReviewOrigin.ARCHITECT,
                    outcome = if (confirmed) ReviewOutcome.APPLIED else ReviewOutcome.FAILED,
                    summary = label,
                    targetIds = targetIds,
                    baseRevision = active.revision,
                    resultRevision = if (confirmed) revision else null,
                    itemCount = proposals.size,
                    errorDetail = if (confirmed) null else "Save could not be confirmed"
                )
            )
        }
        _uiState.update { state ->
            val updatedMsgs = state.architectMessages.map { msg ->
                if (msg.id != message.id) msg else msg.copy(
                    proposalRevision = revision,
                    proposals = msg.proposals.map { p ->
                        if (p.id in selectedIds) p.copy(isApplied = true, isRejected = false) else p
                    }
                )
            }
            saveWorldArchitectHistory(active.id, updatedMsgs)
            state.copy(architectMessages = updatedMsgs)
        }
    }

    private fun prepareArchitectChange(active: UniverseProject, proposal: ArchitectProposal): UniverseProject? {
        var candidate: UniverseProject? = null
        fun stage(project: UniverseProject) {
            candidate = project
        }
        when (proposal.actionType) {
            ArchitectActionType.UPDATE_ENTRY -> {
                val existingEntry = active.lorebook.entries.find { it.uid == proposal.targetEntryUid }
                if (existingEntry != null) {
                    val updated = applyEntryFieldUpdatesToEntry(existingEntry, proposal.entryFieldUpdates)
                    val newList = active.lorebook.entries.map { if (it.uid == updated.uid) updated else it }
                    stage(
                        active.copy(lorebook = active.lorebook.copy(entries = newList))
                    )
                }
            }
            ArchitectActionType.CREATE_ENTRY -> {
                proposal.proposedEntry?.let { newEntry ->
                    if (active.lorebook.entries.any { it.uid == newEntry.uid }) return null
                    val updated = applyEntryFieldUpdatesToEntry(newEntry, proposal.entryFieldUpdates)
                    stage(
                        active.copy(lorebook = active.lorebook.copy(entries = active.lorebook.entries + updated))
                    )
                }
            }
            ArchitectActionType.DELETE_ENTRY -> {
                val uidToDelete = proposal.targetEntryUid ?: proposal.proposedEntry?.uid
                if (uidToDelete != null) {
                    val remaining = active.lorebook.entries.filterNot { it.uid == uidToDelete }
                    stage(
                        active.copy(lorebook = active.lorebook.copy(entries = remaining))
                    )
                }
            }
            ArchitectActionType.CREATE_CHARACTER_CARD -> {
                proposal.proposedCard?.let { newCard ->
                    if (active.characterCards.any { it.id == newCard.id }) return null
                    stage(
                        active.copy(characterCards = active.characterCards + newCard)
                    )
                }
            }
            ArchitectActionType.UPDATE_CHARACTER_CARD -> {
                val cardId = proposal.targetCardId ?: proposal.proposedCard?.id
                val targetCard = active.characterCards.find { it.id == cardId }
                if (targetCard != null) {
                    var mutatedCard: CharacterCardV2 = targetCard
                    fun parseCsv(raw: String): List<String> =
                        raw.split(",", "\n").map { it.trim() }.filter { it.isNotEmpty() }
                    proposal.cardFieldUpdates.forEach { (k, v) ->
                        mutatedCard = when (k) {
                            "name" -> mutatedCard.copy(name = v)
                            "nickname" -> mutatedCard.copy(nickname = v)
                            "description" -> mutatedCard.copy(description = v)
                            "personality" -> mutatedCard.copy(personality = v)
                            "scenario" -> mutatedCard.copy(scenario = v)
                            "firstMes", "first_mes" -> mutatedCard.copy(firstMes = v)
                            "mesExample", "mes_example" -> mutatedCard.copy(mesExample = v)
                            "creatorNotes", "creator_notes" -> mutatedCard.copy(creatorNotes = v)
                            "systemPrompt", "system_prompt" -> mutatedCard.copy(systemPrompt = v)
                            "postHistoryInstructions", "post_history_instructions" -> mutatedCard.copy(postHistoryInstructions = v)
                            "depthPrompt", "depth_prompt" -> mutatedCard.copy(depthPrompt = v)
                            "depthPromptDepth", "depth_prompt_depth" -> mutatedCard.copy(
                                depthPromptDepth = v.toIntOrNull()?.coerceIn(0, 999) ?: mutatedCard.depthPromptDepth
                            )
                            "depthPromptRole", "depth_prompt_role" -> mutatedCard.copy(depthPromptRole = v)
                            "worldBookName", "world" -> mutatedCard.copy(worldBookName = v)
                            "talkativeness" -> mutatedCard.copy(
                                talkativeness = v.toFloatOrNull()?.coerceIn(0f, 1f) ?: mutatedCard.talkativeness
                            )
                            "roleTitle" -> mutatedCard.copy(roleTitle = v)
                            "factionAffiliation" -> mutatedCard.copy(factionAffiliation = v)
                            "creator" -> mutatedCard.copy(creator = v)
                            "characterVersion", "character_version" -> mutatedCard.copy(characterVersion = v)
                            "specVersion" -> mutatedCard.copy(specVersion = v)
                            "avatarColorHex" -> mutatedCard.copy(avatarColorHex = v)
                            "archetype" -> mutatedCard.copy(archetype = v)
                            "voiceCadence" -> mutatedCard.copy(voiceCadence = v)
                            "hiddenAgenda" -> mutatedCard.copy(hiddenAgenda = v)
                            "tags" -> mutatedCard.copy(tags = parseCsv(v))
                            "groupOnlyGreetings", "group_only_greetings" -> mutatedCard.copy(
                                groupOnlyGreetings = v.split("\n---\n", "\n\n").map { it.trim() }.filter { it.isNotEmpty() }
                            )
                            "lumiversePresetName", "moduleName" -> mutatedCard.copy(
                                lumiverseModules = mutatedCard.lumiverseModules.copy(moduleName = v)
                            )
                            "enableEmotionPack", "expressionPackEnabled" -> mutatedCard.copy(
                                lumiverseModules = mutatedCard.lumiverseModules.copy(
                                    expressionPackEnabled = v.toBooleanStrictOrNull() ?: mutatedCard.lumiverseModules.expressionPackEnabled
                                )
                            )
                            "enableStatusHud", "immersiveHudEnabled" -> mutatedCard.copy(
                                lumiverseModules = mutatedCard.lumiverseModules.copy(
                                    immersiveHudEnabled = v.toBooleanStrictOrNull() ?: mutatedCard.lumiverseModules.immersiveHudEnabled
                                )
                            )
                            "customQuickReplies", "quickReplies" -> mutatedCard.copy(
                                lumiverseModules = mutatedCard.lumiverseModules.copy(
                                    customActions = parseCsv(v).map { label ->
                                        LumiverseCustomAction(label = label, macroCommand = "*{{user}} performs $label.*")
                                    }
                                )
                            )
                            "statusHudTemplate", "hudFields", "stateTrackerFields" -> mutatedCard.copy(
                                lumiverseModules = mutatedCard.lumiverseModules.copy(
                                    stateTrackerFields = parseCsv(v)
                                )
                            )
                            "systemExtensionScript" -> mutatedCard.copy(
                                lumiverseModules = mutatedCard.lumiverseModules.copy(
                                    systemExtensionScript = v
                                )
                            )
                            else -> mutatedCard
                        }
                    }
                    if (proposal.newAlternateGreetings.isNotEmpty()) {
                        mutatedCard = mutatedCard.copy(
                            alternateGreetings = (mutatedCard.alternateGreetings + proposal.newAlternateGreetings).distinct()
                        )
                    }
                    val finalCard: CharacterCardV2 = mutatedCard
                    val exists = active.characterCards.any { it.id == finalCard.id }
                    val updatedCards: List<CharacterCardV2> = if (exists) {
                        active.characterCards.map { if (it.id == finalCard.id) finalCard else it }
                    } else {
                        active.characterCards + finalCard
                    }
                    stage(
                        active.copy(characterCards = updatedCards)
                    )
                }
            }
            ArchitectActionType.ADD_ALTERNATE_GREETINGS -> {
                val cardId = proposal.targetCardId ?: proposal.proposedCard?.id
                val targetCard = active.characterCards.find { it.id == cardId }
                if (targetCard != null) {
                    val mergedGreetings = if (proposal.newAlternateGreetings.isNotEmpty()) {
                        (targetCard.alternateGreetings + proposal.newAlternateGreetings).distinct()
                    } else {
                        proposal.proposedCard?.alternateGreetings ?: targetCard.alternateGreetings
                    }
                    val updatedCard = targetCard.copy(alternateGreetings = mergedGreetings)
                    val exists = active.characterCards.any { it.id == updatedCard.id }
                    val updatedCards = if (exists) {
                        active.characterCards.map { if (it.id == updatedCard.id) updatedCard else it }
                    } else {
                        active.characterCards + updatedCard
                    }
                    stage(
                        active.copy(characterCards = updatedCards)
                    )
                }
            }
            ArchitectActionType.REPLACE_ALTERNATE_GREETINGS -> {
                val cardId = proposal.targetCardId ?: proposal.proposedCard?.id
                val targetCard = active.characterCards.find { it.id == cardId }
                if (targetCard != null) {
                    val nextGreetings = proposal.newAlternateGreetings.ifEmpty {
                        proposal.proposedCard?.alternateGreetings ?: targetCard.alternateGreetings
                    }
                    val updatedCard = targetCard.copy(alternateGreetings = nextGreetings)
                    val updatedCards = active.characterCards.map { if (it.id == updatedCard.id) updatedCard else it }
                    stage(
                        active.copy(characterCards = updatedCards)
                    )
                }
            }
            ArchitectActionType.BATCH_FORMAT_TITLES -> {
                val styleCode = proposal.cardFieldUpdates["namingStyle"] ?: "BRACKETED"
                val enableSmart = styleCode != "PLAIN"
                val style = runCatching { NamingTaxonomyStyle.valueOf(styleCode) }.getOrDefault(NamingTaxonomyStyle.BRACKETED)
                val entries = active.lorebook.entries.map { entry ->
                    if (entry.isSectionDivider()) entry
                    else entry.copy(comment = entry.formatTitleWithTaxonomy(enableSmart, style))
                }
                stage(active.copy(
                    lorebook = active.lorebook.copy(entries = entries),
                    forgeConfig = active.forgeConfig.copy(enableSmartNaming = enableSmart, namingStyle = style)
                ))
            }
            ArchitectActionType.AUTO_LINK_UNIVERSE -> {
                return null
            }
            ArchitectActionType.REPAIR_CANON_ISSUES -> {
                return null
            }
            ArchitectActionType.TUNE_FORGE_CONFIG -> {
                if (proposal.forgeConfigUpdates.isNotEmpty()) {
                    var cfg = active.forgeConfig
                    var lb = active.lorebook
                    fun parseCsv(raw: String): List<String> =
                        raw.split(",", "\n").map { it.trim() }.filter { it.isNotEmpty() }
                    proposal.forgeConfigUpdates.forEach { (k, v) ->
                        val normalizedToneKey = k.removePrefix("tone_").replaceFirstChar { it.uppercase() }
                        if (normalizedToneKey in cfg.toneAxes) {
                            val axisVal = v.toIntOrNull()?.coerceIn(0, 100)
                            if (axisVal != null) {
                                cfg = cfg.copy(toneAxes = cfg.toneAxes + (normalizedToneKey to axisVal))
                            }
                        } else {
                            when (k) {
                                "generationTarget" -> {
                                    runCatching { ForgeGenerationTarget.valueOf(v.uppercase()) }.getOrNull()?.let {
                                        cfg = cfg.copy(generationTarget = it)
                                    }
                                }
                                "cardConceptType" -> {
                                    runCatching { CardConceptType.valueOf(v.uppercase()) }.getOrNull()?.let {
                                        cfg = cfg.copy(cardConceptType = it)
                                    }
                                }
                                "targetEntryCount" -> cfg = cfg.copy(targetEntryCount = v.toIntOrNull()?.coerceIn(4, 250) ?: cfg.targetEntryCount)
                                "lorebookNpcCount", "castSize" -> cfg = cfg.copy(
                                    lorebookNpcCount = v.toIntOrNull()?.coerceIn(0, 24) ?: cfg.lorebookNpcCount,
                                    castSize = v.toIntOrNull()?.coerceIn(0, 24) ?: cfg.castSize
                                )
                                "enableInclusionGroups" -> cfg = cfg.copy(enableInclusionGroups = v.toBooleanStrictOrNull() ?: cfg.enableInclusionGroups)
                                "enableStateOverrides" -> cfg = cfg.copy(enableStateOverrides = v.toBooleanStrictOrNull() ?: cfg.enableStateOverrides)
                                "enableLocationLockBypass" -> cfg = cfg.copy(enableLocationLockBypass = v.toBooleanStrictOrNull() ?: cfg.enableLocationLockBypass)
                                "enableWeightedRandom" -> cfg = cfg.copy(enableWeightedRandom = v.toBooleanStrictOrNull() ?: cfg.enableWeightedRandom)
                                "enableTemporalTimers" -> cfg = cfg.copy(enableTemporalTimers = v.toBooleanStrictOrNull() ?: cfg.enableTemporalTimers)
                                "defaultPresenceSticky" -> cfg = cfg.copy(defaultPresenceSticky = v.toIntOrNull()?.coerceIn(0, 50) ?: cfg.defaultPresenceSticky)
                                "defaultCombatSticky" -> cfg = cfg.copy(defaultCombatSticky = v.toIntOrNull()?.coerceIn(0, 50) ?: cfg.defaultCombatSticky)
                                "enableThreeBookSplit" -> cfg = cfg.copy(enableThreeBookSplit = v.toBooleanStrictOrNull() ?: cfg.enableThreeBookSplit)
                                "enableNpcSplit" -> cfg = cfg.copy(enableNpcSplit = v.toBooleanStrictOrNull() ?: cfg.enableNpcSplit)
                                "enableTokenDiet" -> cfg = cfg.copy(enableTokenDiet = v.toBooleanStrictOrNull() ?: cfg.enableTokenDiet)
                                "enableSmartNaming" -> cfg = cfg.copy(enableSmartNaming = v.toBooleanStrictOrNull() ?: cfg.enableSmartNaming)
                                "insertSectionHeaders" -> cfg = cfg.copy(insertSectionHeaders = v.toBooleanStrictOrNull() ?: cfg.insertSectionHeaders)
                                "enableColorCards" -> cfg = cfg.copy(enableColorCards = v.toBooleanStrictOrNull() ?: cfg.enableColorCards)
                                "enableMacros" -> cfg = cfg.copy(enableMacros = v.toBooleanStrictOrNull() ?: cfg.enableMacros)
                                "enableLumiverseRouting" -> cfg = cfg.copy(enableLumiverseRouting = v.toBooleanStrictOrNull() ?: cfg.enableLumiverseRouting)
                                "targetPlatform" -> {
                                    runCatching { TargetPlatform.valueOf(v.uppercase()) }.getOrNull()?.let {
                                        cfg = cfg.copy(targetPlatform = it)
                                    }
                                }
                                "namingStyle" -> {
                                    runCatching { NamingTaxonomyStyle.valueOf(v.uppercase()) }.getOrNull()?.let {
                                        cfg = cfg.copy(namingStyle = it)
                                    }
                                }
                                "randomnessLevel" -> cfg = cfg.copy(randomnessLevel = v.toIntOrNull()?.coerceIn(0, 100) ?: cfg.randomnessLevel)
                                "contentDensity" -> {
                                    runCatching { ProceduralDensity.valueOf(v.uppercase()) }.getOrNull()?.let {
                                        cfg = cfg.copy(contentDensity = it)
                                    }
                                }
                                "persistenceMode" -> {
                                    runCatching { ProceduralPersistence.valueOf(v.uppercase()) }.getOrNull()?.let {
                                        cfg = cfg.copy(persistenceMode = it)
                                    }
                                }
                                "weightDistribution" -> {
                                    runCatching { ProceduralWeightMode.valueOf(v.uppercase()) }.getOrNull()?.let {
                                        cfg = cfg.copy(weightDistribution = it)
                                    }
                                }
                                "temperature" -> cfg = cfg.copy(temperature = v.toFloatOrNull()?.coerceIn(0.1f, 1.5f) ?: cfg.temperature)
                                "relationshipDensity" -> cfg = cfg.copy(relationshipDensity = v)
                                "secretDensity" -> cfg = cfg.copy(secretDensity = v)
                                "keyStrategy" -> cfg = cfg.copy(keyStrategy = v)
                                "keyStrictness" -> cfg = cfg.copy(keyStrictness = v)
                                "enabledModules" -> {
                                    val parsedMods = parseCsv(v).mapNotNull { modName ->
                                        runCatching { ForgeModule.valueOf(modName.uppercase()) }.getOrNull()
                                    }.toSet()
                                    if (parsedMods.isNotEmpty()) cfg = cfg.copy(enabledModules = parsedMods)
                                }
                                "enabledProcedural", "enabledGenerators" -> {
                                    val parsedProc = parseCsv(v).mapNotNull { pName ->
                                        runCatching { ProceduralSystemType.valueOf(pName.uppercase()) }.getOrNull()
                                    }.toSet()
                                    if (parsedProc.isNotEmpty()) {
                                        cfg = cfg.copy(enabledProcedural = parsedProc, enabledGenerators = parsedProc)
                                    }
                                }
                                "tokenBudget" -> {
                                    val newBudget = v.toIntOrNull()?.coerceIn(256, 64000)
                                    if (newBudget != null) {
                                        lb = lb.copy(tokenBudget = newBudget, settings = lb.settings.copy(tokenBudget = newBudget))
                                    }
                                }
                                "scanDepth" -> {
                                    val newDepth = v.toIntOrNull()?.coerceIn(1, 100)
                                    if (newDepth != null) {
                                        lb = lb.copy(scanDepth = newDepth, settings = lb.settings.copy(scanDepth = newDepth))
                                    }
                                }
                                "contextPercent" -> {
                                    val newPct = v.toIntOrNull()?.coerceIn(5, 100)
                                    if (newPct != null) {
                                        lb = lb.copy(settings = lb.settings.copy(contextPercent = newPct))
                                    }
                                }
                                "budgetCap" -> {
                                    val newCap = v.toIntOrNull()?.coerceAtLeast(0)
                                    if (newCap != null) {
                                        lb = lb.copy(settings = lb.settings.copy(budgetCap = newCap))
                                    }
                                }
                                "recursiveScanning" -> {
                                    val rec = v.toBooleanStrictOrNull()
                                    if (rec != null) {
                                        lb = lb.copy(recursiveScanning = rec, settings = lb.settings.copy(recursiveScanning = rec))
                                    }
                                }
                            }
                        }
                    }
                    stage(
                        active.copy(forgeConfig = cfg, lorebook = lb)
                    )
                } else {
                    return null
                }
            }
            ArchitectActionType.ADD_STORY_PILLARS -> {
                if (proposal.proposedStoryPillars.isNotEmpty()) {
                    val existingByTitle = active.wizardState.storyPillars.associateBy { it.title.lowercase() }
                    val mergedPillars = active.wizardState.storyPillars.toMutableList()
                    proposal.proposedStoryPillars.forEach { newPillar ->
                        val existingIdx = mergedPillars.indexOfFirst {
                            it.title.equals(newPillar.title, ignoreCase = true)
                        }
                        if (existingIdx >= 0) {
                            mergedPillars[existingIdx] = newPillar
                        } else if (!existingByTitle.containsKey(newPillar.title.lowercase())) {
                            mergedPillars.add(newPillar)
                        }
                    }
                    val enabledMods = (active.forgeConfig.enabledModules +
                        mergedPillars.map { it.targetModule }).toSet()
                    stage(
                        active.copy(
                            wizardState = active.wizardState.copy(storyPillars = mergedPillars),
                            forgeConfig = active.forgeConfig.copy(enabledModules = enabledMods)
                        )
                    )
                }
            }
            ArchitectActionType.REPLACE_STORY_PILLARS -> {
                if (proposal.proposedStoryPillars.isNotEmpty()) {
                    val enabledMods = proposal.proposedStoryPillars
                        .map { it.targetModule }
                        .toSet()
                        .ifEmpty { active.forgeConfig.enabledModules }
                    stage(
                        active.copy(
                            wizardState = active.wizardState.copy(storyPillars = proposal.proposedStoryPillars),
                            forgeConfig = active.forgeConfig.copy(enabledModules = enabledMods)
                        )
                    )
                }
            }
            ArchitectActionType.UPDATE_PREMISE_SETTINGS -> {
                var wiz = active.wizardState
                proposal.premiseFieldUpdates.forEach { (k, v) ->
                    wiz = when (k) {
                        "genre" -> wiz.copy(genre = v)
                        "subgenre" -> wiz.copy(subgenre = v)
                        "era" -> wiz.copy(era = v)
                        "vibes" -> wiz.copy(vibes = v)
                        "conflict" -> wiz.copy(conflict = v)
                        "strangeFactor" -> wiz.copy(strangeFactor = v)
                        "hardRules" -> wiz.copy(hardRules = v)
                        "mustInclude" -> wiz.copy(mustInclude = v)
                        "avoid" -> wiz.copy(avoid = v)
                        "protagonist" -> wiz.copy(protagonist = v)
                        "speculativeMode" -> {
                            val mode = runCatching { SpeculativeMode.valueOf(v.uppercase()) }
                                .getOrDefault(wiz.speculativeMode)
                            wiz.copy(speculativeMode = mode)
                        }
                        "expansionMode" -> {
                            val mode = runCatching { PremiseExpansionMode.valueOf(v.uppercase()) }
                                .getOrDefault(wiz.expansionMode)
                            wiz.copy(expansionMode = mode)
                        }
                        else -> wiz
                    }
                }
                if (proposal.lockedEntitiesToAdd.isNotEmpty()) {
                    val mergedLocks = (wiz.lockedCanonEntities + proposal.lockedEntitiesToAdd)
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                    wiz = wiz.copy(lockedCanonEntities = mergedLocks)
                }
                stage(
                    active.copy(
                        genre = wiz.genre.ifBlank { active.genre },
                        wizardState = wiz
                    )
                )
            }
            ArchitectActionType.ADD_BLUEPRINT_PLANS -> {
                if (proposal.proposedBlueprintPlans.isNotEmpty()) {
                    val currentBp = active.activeBlueprint ?: ForgeBlueprint(
                        universeTitle = active.name,
                        linkingStrategySummary = "Cross-linked keyword graph",
                        plannedEntries = emptyList()
                    )
                    val mergedPlans = currentBp.plannedEntries + proposal.proposedBlueprintPlans
                    stage(
                        active.copy(activeBlueprint = currentBp.copy(plannedEntries = mergedPlans))
                    )
                }
            }
            ArchitectActionType.CREATE_INCLUSION_GROUP_SYSTEM -> {
                val batch = proposal.proposedEntriesBatch.ifEmpty {
                    listOfNotNull(proposal.proposedEntry)
                }
                if (batch.isNotEmpty()) {
                    val nextBaseUid = (active.lorebook.entries.maxOfOrNull { it.uid } ?: 100) + 1
                    val normalizedBatch = batch.mapIndexed { idx, entry ->
                        entry.copy(
                            uid = nextBaseUid + idx,
                            displayIndex = active.lorebook.entries.size + idx
                        )
                    }
                    stage(
                        active.copy(
                            lorebook = active.lorebook.copy(entries = active.lorebook.entries + normalizedBatch),
                            forgeConfig = active.forgeConfig.copy(
                                enableInclusionGroups = true,
                                enableWeightedRandom = true,
                                enableTemporalTimers = true
                            )
                        )
                    )
                }
            }
            ArchitectActionType.EXPAND_ENTRY_KEYWORDS -> {
                val targetEntry = active.lorebook.entries.find { it.uid == proposal.targetEntryUid }
                if (targetEntry != null && proposal.keywordAdditions.isNotEmpty()) {
                    val mergedKeys = (targetEntry.key + proposal.keywordAdditions)
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                    val updatedEntry = targetEntry.copy(key = mergedKeys)
                    val updatedList = active.lorebook.entries.map {
                        if (it.uid == updatedEntry.uid) updatedEntry else it
                    }
                    stage(
                        active.copy(lorebook = active.lorebook.copy(entries = updatedList))
                    )
                }
            }
        }

        return candidate
    }

    // --- Import / Export Helpers (Supports .charx ZIP, Polyglot JPEG/PNG+ZIP, PNG ccv3/chara, and JSON) ---
    fun getExportValidationReport(): ExportValidationReport? {
        val active = _uiState.value.activeProject ?: return null
        return LorebookAndCardCodec.validateForExport(active.lorebook)
    }

    fun autoFixForExport() {
        val active = _uiState.value.activeProject ?: return
        val repairedBook = LorebookAndCardCodec.repairForExport(active.lorebook)
        commitProjectMutation(active.copy(lorebook = repairedBook), "Auto-repaired Lorebook for SillyTavern V2 & Lumiverse export", immediatePersist = true)
    }

    suspend fun stageDocumentExport(bytes: ByteArray): String = withContext(Dispatchers.IO) {
        documentExportStore.stage(bytes)
    }

    fun finishDocumentExport(uri: Uri?, exportId: String?, fallbackName: String) {
        viewModelScope.launch {
            if (exportId == null) {
                if (uri != null) notifySafExportOutcome(false, fallbackName, "Prepare the export again and retry.")
                return@launch
            }
            var displayName = fallbackName
            try {
                withContext(Dispatchers.IO) {
                    if (uri != null) {
                        val context = getApplication<Application>()
                        displayName = resolveSafDisplayName(context, uri, fallbackName)
                        documentExportStore.open(exportId).use { input ->
                            val output = context.contentResolver.openOutputStream(uri, "wt")
                                ?: error("Could not open the selected destination.")
                            output.use { input.copyTo(it) }
                        }
                    }
                }
                if (uri != null) notifySafExportOutcome(true, displayName)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                notifySafExportOutcome(false, displayName, error.localizedMessage)
            } finally {
                withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) {
                    documentExportStore.discard(exportId)
                }
            }
        }
    }

    fun finishDocumentImport(uri: Uri?, savedRequest: String?) {
        if (uri == null) return
        val request = DocumentImportRequest.decode(savedRequest)
        if (request == null) {
            notifySafImportFailure("selected file", "The import destination was lost. Open Import and choose the file again.")
            return
        }
        viewModelScope.launch {
            var displayName = "selected file"
            try {
                val bytes = withContext(Dispatchers.IO) {
                    val context = getApplication<Application>()
                    displayName = resolveSafDisplayName(context, uri, displayName)
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: error("Could not read the selected file.")
                    stream.use { it.readImportBytes() }
                }
                importFromBytes(bytes, displayName, request.worldId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                notifySafImportFailure(displayName, error.localizedMessage)
            }
        }
    }

    private fun validateImportedPortrait(bytes: ByteArray) {
        require(bytes.size <= com.example.data.MAX_CARD_PORTRAIT_BYTES) {
            "The bundled portrait exceeds the 16 MiB limit."
        }
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "The bundled portrait is not a readable image." }
        require(bounds.outWidth <= 8192 && bounds.outHeight <= 8192 &&
            bounds.outWidth.toLong() * bounds.outHeight <= 16_000_000) {
            "The bundled portrait exceeds the 16 megapixel or 8,192 pixel side limit."
        }
    }

    private fun importFromBytes(
        bytes: ByteArray,
        fileName: String,
        destinationWorldId: String?
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyStepLabel = "Importing '$fileName'...",
                    errorBannerMessage = null
                )
            }
            val parsedResult = withContext(Dispatchers.Default) {
                runCatching {
                    val (importedLorebook, importedCardRaw, extractedPortrait) =
                        LorebookAndCardCodec.importCardDocument(bytes, fileName)
                    if (extractedPortrait != null) validateImportedPortrait(extractedPortrait)
                    val importedCard = if (importedCardRaw != null && extractedPortrait != null && extractedPortrait.isNotEmpty()) {
                        val hash = assetRepository.storeAssetBytes(extractedPortrait)
                        importedCardRaw.copy(portraitAssetHash = hash)
                    } else {
                        importedCardRaw
                    }
                    Triple(importedLorebook, importedCard, bytes.size)
                }
            }

            parsedResult.onSuccess { (importedLorebook, importedCard, _) ->
                val entryCount = importedLorebook?.entries?.size ?: 0
                if (entryCount == 0 && importedCard == null) {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyStepLabel = "",
                            errorBannerMessage = "Import failed: '$fileName' did not contain recognizable SillyTavern/Lumiverse Lorebook entries or a Character Card."
                        )
                    }
                    return@onSuccess
                }

                if (destinationWorldId != null && _uiState.value.projects.isEmpty()) {
                    withTimeoutOrNull(5_000L) { _uiState.first { it.projects.isNotEmpty() } }
                }
                val active = destinationWorldId?.let { id ->
                    _uiState.value.projects.firstOrNull { it.id == id && !saveCoordinator.isBlocked(id) }
                }
                if (destinationWorldId != null && active == null) {
                    _uiState.update { it.copy(isBusy = false, busyStepLabel = "") }
                    notifySafImportFailure(fileName, "The selected world is unavailable. Choose a destination and try again.")
                    return@onSuccess
                }
                val shouldCreateNew = destinationWorldId == null

                val cardMsg = if (importedCard != null) {
                    val artLabel = if (importedCard.portraitAssetHash.isNotBlank()) " + original portrait preserved" else ""
                    "CHARX/CCV3 Card '${importedCard.name}' (${importedCard.expressions.size} expressions, ${importedCard.lumiverseModules.customActions.size} Lumiverse actions$artLabel)"
                } else "0 cards"
                val entryLabel = if (entryCount == 1) "1 entry" else "$entryCount entries"

                if (shouldCreateNew) {
                    createNewWorldFromImport(fileName, importedLorebook, importedCard)
                } else {
                    val preview = SmartImportEngine.analyzeMergeConflicts(
                        target = active!!,
                        fileName = fileName,
                        importedLorebook = importedLorebook,
                        importedCard = importedCard
                    )
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyStepLabel = "",
                            pendingSmartImport = preview
                        )
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyStepLabel = "",
                        errorBannerMessage = "Import failed: ${err.localizedMessage ?: "Unsupported or malformed file"}"
                    )
                }
            }
        }
    }

    private fun createNewWorldFromImport(
        fileName: String,
        importedLorebook: STLorebookRoot?,
        importedCard: CharacterCardV2?
    ) {
        val entryCount = importedLorebook?.entries?.size ?: 0
        val cardMsg = if (importedCard != null) {
            val artLabel = if (importedCard.portraitAssetHash.isNotBlank()) " + original portrait preserved" else ""
            "CHARX/CCV3 Card '${importedCard.name}' (${importedCard.expressions.size} expressions, ${importedCard.lumiverseModules.customActions.size} Lumiverse actions$artLabel)"
        } else "0 cards"
        val entryLabel = if (entryCount == 1) "1 entry" else "$entryCount entries"
        val derivedName = importedCard?.name?.takeIf { it.isNotBlank() }
            ?: importedLorebook?.name?.takeIf { it.isNotBlank() && !it.equals("Imported Lorebook", ignoreCase = true) }
            ?: fileName
                .substringAfterLast("/")
                .substringAfterLast("\\")
                .substringBeforeLast(".")
                .replace("_", " ")
                .replace("-", " ")
                .trim()
                .ifBlank { "Imported World" }

        val derivedDesc = importedLorebook?.description?.takeIf { it.isNotBlank() }
            ?: importedCard?.scenario?.takeIf { it.isNotBlank() }
            ?: importedCard?.description?.take(220)?.takeIf { it.isNotBlank() }
            ?: "Imported from $fileName"

        val newLorebook = (importedLorebook ?: STLorebookRoot(name = derivedName, description = derivedDesc))
            .copy(name = derivedName)

        val newProject = UniverseProject(
            name = derivedName,
            description = derivedDesc,
            genre = importedCard?.tags?.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Imported Universe",
            tone = "Imported Archive",
            lorebook = newLorebook,
            characterCards = listOfNotNull(importedCard),
            wizardState = PremiseWizardState(
                genre = importedCard?.tags?.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Imported Universe",
                freeformScenario = derivedDesc,
                conflict = derivedDesc,
                hardRules = ""
            )
        )
        undoStack.clear()
        redoStack.clear()
        val freshArchitectHistory = loadWorldArchitectHistory(newProject.id)
        commitProjectMutation(
            newProject,
            "Imported new world '$derivedName' ($entryLabel & $cardMsg)",
            recordUndo = false,
            immediatePersist = true
        )
        _uiState.update {
            it.copy(
                isBusy = false,
                busyStepLabel = "",
                activeProjectId = newProject.id,
                showWorldsHome = false,
                isArchitectOpen = false,
                isEditingEntryFullScreen = false,
                isEditingCardFullScreen = false,
                selectedEntryUid = newProject.lorebook.entries.firstOrNull()?.uid,
                selectedCardId = newProject.characterCards.firstOrNull()?.id,
                activeTab = MainWorkspaceTab.STUDIO,
                architectMessages = freshArchitectHistory
            )
        }
        recordReviewReceipt(
            ProjectReviewReceipt(
                worldId = newProject.id,
                origin = ReviewOrigin.IMPORT,
                outcome = ReviewOutcome.APPLIED,
                summary = "Imported '$fileName' as new world '$derivedName' ($entryLabel)",
                targetIds = listOf(newProject.id),
                baseRevision = 1L,
                resultRevision = 1L,
                itemCount = entryCount + if (importedCard != null) 1 else 0
            )
        )
    }

    fun dismissPendingSmartImport() {
        _uiState.update { it.copy(pendingSmartImport = null) }
    }

    fun importPendingAsNewWorld() {
        val preview = _uiState.value.pendingSmartImport ?: return
        _uiState.update { it.copy(pendingSmartImport = null) }
        createNewWorldFromImport(preview.fileName, preview.importedLorebook, preview.importedCard)
    }

    fun confirmPendingSmartImport(
        entryStrategies: Map<Int, ImportConflictStrategy>,
        cardStrategy: ImportConflictStrategy,
        defaultStrategy: ImportConflictStrategy
    ) {
        val preview = _uiState.value.pendingSmartImport ?: return
        val active = _uiState.value.projects.firstOrNull { it.id == preview.targetWorldId } ?: return
        if (active.revision != preview.baseRevision) {
            _uiState.update {
                it.copy(
                    pendingSmartImport = null,
                    errorBannerMessage = "World changed while reviewing import. Please re-select the file."
                )
            }
            return
        }
        viewModelScope.launch {
            val safetyJson = withContext(Dispatchers.Default) {
                LorebookAndCardCodec.serializeProject(active)
            }
            val safetyCp = WorldCheckpoint(
                worldId = active.id,
                label = "Auto before import (${preview.fileName.take(22)})",
                origin = "AUTO_BEFORE_RESTORE",
                revision = active.revision,
                entryCount = active.lorebook.entries.size,
                cardCount = active.characterCards.size,
                timelineCount = active.timelineEvents.size,
                snapshotJson = safetyJson
            )
            val updatedCheckpoints = withContext(Dispatchers.IO) {
                worldCheckpointStore.saveCheckpoint(safetyCp)
            }
            val merged = withContext(Dispatchers.Default) {
                SmartImportEngine.applyMerge(active, preview, entryStrategies, cardStrategy, defaultStrategy)
            }
            val entryDelta = merged.lorebook.entries.size - active.lorebook.entries.size
            val baseRev = active.revision
            commitProjectMutation(
                merged,
                "Smart Import merged '${preview.fileName}' (+$entryDelta new entries, ${preview.entryConflicts.size} conflicts resolved)",
                immediatePersist = true
            )
            _uiState.update {
                it.copy(
                    pendingSmartImport = null,
                    worldCheckpoints = if (it.activeProject?.id == active.id) updatedCheckpoints else it.worldCheckpoints,
                    showWorldsHome = if (it.activeProjectId == active.id) false else it.showWorldsHome,
                    activeTab = if (it.activeProjectId == active.id) MainWorkspaceTab.STUDIO else it.activeTab
                )
            }
            recordReviewReceipt(
                ProjectReviewReceipt(
                    worldId = active.id,
                    origin = ReviewOrigin.IMPORT,
                    outcome = ReviewOutcome.APPLIED,
                    summary = "Merged '${preview.fileName}' into '${active.name}'",
                    targetIds = listOf(safetyCp.id),
                    baseRevision = baseRev,
                    resultRevision = baseRev + 1,
                    itemCount = (preview.importedLorebook?.entries?.size ?: 0) + if (preview.importedCard != null) 1 else 0
                )
            )
        }
    }

    private fun recordExportHistory(formatLabel: String, fileName: String, byteSize: Int) {
        val active = _uiState.value.activeProject ?: return
        val record = ExportHistoryRecord(
            worldId = active.id,
            formatLabel = formatLabel,
            fileName = fileName,
            sourceRevision = active.revision,
            byteSize = byteSize
        )
        val updated = (listOf(record) + _uiState.value.exportHistory).take(20)
        prefs.edit().putString("export_history_${active.id}", ExportHistoryRecord.serializeListToJson(updated)).apply()
        _uiState.update { state ->
            if (state.activeProject?.id == active.id) state.copy(exportHistory = updated) else state
        }
        recordReviewReceipt(
            ProjectReviewReceipt(
                worldId = active.id,
                origin = ReviewOrigin.EXPORT,
                outcome = ReviewOutcome.APPLIED,
                summary = "Exported '$fileName' ($formatLabel · rev ${active.revision})",
                targetIds = listOf(record.id),
                baseRevision = active.revision,
                resultRevision = active.revision,
                itemCount = 1
            )
        )
    }

    fun notifySafExportOutcome(success: Boolean, fileName: String, errorDetail: String? = null) {
        if (success && (fileName.endsWith(".charx", ignoreCase = true) || fileName.endsWith(".png", ignoreCase = true))) {
            recordExportHistory(
                formatLabel = if (fileName.endsWith(".charx", ignoreCase = true)) "CHARX Bundle" else "PNG Card",
                fileName = fileName,
                byteSize = 0
            )
        }
        _uiState.update {
            if (success) {
                it.copy(statusBannerMessage = "Saved '$fileName' to device storage.")
            } else {
                it.copy(errorBannerMessage = "Failed to save '$fileName': ${errorDetail ?: "Storage stream error"}")
            }
        }
    }

    fun notifySafImportFailure(fileName: String, errorDetail: String? = null) {
        _uiState.update {
            it.copy(errorBannerMessage = "Failed to read '$fileName': ${errorDetail ?: "Could not open file stream"}")
        }
    }

    // --- PRD §8: Existing Lorebook Canon Profile & Gap Expander ---
    fun analyzeCanonProfile() {
        val active = _uiState.value.activeProject ?: return
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyStepLabel = "Extracting Canon Profile & Grounded Gap Suggestions..."
                )
            }
            val res = GeminiLoreService.extractCanonProfileAndSuggestions(active, _uiState.value.useMockAiMode)
            res.fold(
                onSuccess = { profile ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            canonProfile = profile,
                            statusBannerMessage = "Extracted Canon Profile (${profile.suggestions.size} canon-grounded suggestions)"
                        )
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) return@fold
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorBannerMessage = err.localizedMessage ?: "Canon extraction failed."
                        )
                    }
                }
            )
        }
    }

    fun toggleCanonSuggestion(suggestionId: String) {
        val currentProfile = _uiState.value.canonProfile ?: return
        val updated = currentProfile.suggestions.map {
            if (it.id == suggestionId) it.copy(selected = !it.selected) else it
        }
        _uiState.update { it.copy(canonProfile = currentProfile.copy(suggestions = updated)) }
    }

    fun applySelectedCanonSuggestions() {
        val active = _uiState.value.activeProject ?: return
        val profile = _uiState.value.canonProfile ?: return
        val selected = profile.suggestions.filter { it.selected }
        if (selected.isEmpty()) return

        var nextUid = (active.lorebook.entries.maxOfOrNull { it.uid } ?: 100) + 1
        val createdEntries = selected.mapIndexed { idx, sugg ->
            val uid = nextUid++
            STEntry(
                uid = uid,
                comment = sugg.title,
                key = sugg.primaryKeys.ifEmpty { listOf(sugg.title.lowercase()) },
                keysecondary = sugg.secondaryKeys,
                content = sugg.draftContent,
                displayIndex = active.lorebook.entries.size + idx
            ).applyTemplateDefaults(sugg.category)
        }

        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = active.lorebook.entries + createdEntries)),
            "Expanded '${active.name}' with ${createdEntries.size} canon-grounded entries!",
            immediatePersist = true
        )
    }

    // --- Progressive Creation Wizard ---
    fun setCreationWizardOpen(open: Boolean) {
        _uiState.update { it.copy(isCreationWizardOpen = open) }
    }

    fun updateCreationWizardConfig(transform: (CreationWizardConfig) -> CreationWizardConfig) {
        _uiState.update { it.copy(creationWizardConfig = transform(it.creationWizardConfig)) }
    }

    fun runCreationWizard() {
        val active = _uiState.value.activeProject ?: return
        val config = _uiState.value.creationWizardConfig
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyStepLabel = "Synthesizing Lorebook (${config.targetPlatform.label})..."
                )
            }
            val res = GeminiLoreService.generateLorebookFromWizard(
                config = config,
                project = active,
                useMock = _uiState.value.useMockAiMode
            )
            res.fold(
                onSuccess = { generatedEntries ->
                    val formattedEntries = generatedEntries.map { raw ->
                        if (raw.isSectionDivider()) raw
                        else {
                            val title = raw.formatTitleWithTaxonomy(
                                enableSmartNaming = config.enableSmartNaming,
                                style = config.namingStyle
                            )
                            raw.copy(comment = title).let { it.copy(content = it.autoContextualizeContent()) }
                        }
                    }.toMutableList()
                    if (config.insertSectionHeaders) {
                        val nextUid = ((active.lorebook.entries + formattedEntries).maxOfOrNull { it.uid } ?: 100) + 1
                        val existingTitles = (active.lorebook.entries + formattedEntries).map { it.comment.trim() }.toSet()
                        val dividers = STEntry.buildSectionHeaderEntries(nextUid).filter { it.comment !in existingTitles }
                        formattedEntries.addAll(0, dividers)
                    }
                    val merged = active.copy(
                        lorebook = active.lorebook.copy(
                            entries = active.lorebook.entries + formattedEntries
                        )
                    )
                    commitProjectMutation(
                        merged,
                        "Generated ${formattedEntries.size} entries for '${active.name}' via Creation Wizard!",
                        immediatePersist = true
                    )
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isCreationWizardOpen = false,
                            enableColorCards = config.enableColorCards,
                            studioEntryViewMode = if (config.enableColorCards) "CARDS" else "COMPACT",
                            selectedEntryUid = formattedEntries.firstOrNull { !it.isSectionDivider() }?.uid ?: it.selectedEntryUid
                        )
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) return@fold
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorBannerMessage = err.localizedMessage ?: "Wizard synthesis failed."
                        )
                    }
                }
            )
        }
    }

    // --- Visual Recursion Graph & Linter ---
    fun runRecursionLinterAudit() {
        val active = _uiState.value.activeProject ?: return
        val profile = _uiState.value.auditProfile
        viewModelScope.launch {
            val alerts = withContext(Dispatchers.Default) {
                RecursionLinterEngine.auditRecursionAlerts(active, profile)
            }
            _uiState.update { current ->
                if (current.activeProjectId != active.id) current
                else current.copy(recursionAlerts = alerts)
            }
        }
    }

    fun applyRecursionFix(alert: RecursionLinterAlert) {
        val active = _uiState.value.activeProject ?: return
        val updated = when (alert.quickFixAction) {
            "PREVENT_RECURSION" -> RecursionLinterEngine.applyPreventRecursion(active, alert.targetUid)
            "EXCLUDE_RECURSION" -> RecursionLinterEngine.applyExcludeRecursion(active, alert.targetUid)
            "WI_EXCLUDE" -> RecursionLinterEngine.applyWiExcludeWrap(active, alert.sourceUid, alert.triggeringKeyword)
            else -> RecursionLinterEngine.applyPreventRecursion(active, alert.targetUid)
        }
        if (updated == active) return
        pushAuditUndoSnapshot(active, "Recursion fix (${alert.targetTitle})")
        val save = commitProjectMutation(updated, "Applied recursion fix on '${alert.targetTitle}' (Undo available)", immediatePersist = true)
        if (save != null) {
            recordCommitReceiptWhenConfirmed(
                worldId = active.id,
                baseRevision = active.revision,
                save = save,
                origin = ReviewOrigin.AUDIT,
                summary = "Applied recursion fix on '${alert.targetTitle}'",
                targetIds = listOf(alert.targetUid.toString())
            )
        }
    }

    // --- Multi-Turn Trigger Sandbox & Simulator Drawer ---
    fun addSimulatorTurn(role: String, content: String) {
        if (content.isBlank()) return
        val history = _uiState.value.multiTurnSimulatorHistory
        val nextTurnNumber = (history.maxOfOrNull { it.turnNumber } ?: 0) + 1
        val newTurn = SimulatorTurn(turnNumber = nextTurnNumber, role = role, content = content.trim())
        _uiState.update { it.copy(multiTurnSimulatorHistory = history + newTurn) }
        runMultiTurnSimulation()
    }

    fun clearSimulatorTurns() {
        _uiState.update {
            it.copy(
                multiTurnSimulatorHistory = emptyList(),
                multiTurnSimulationResult = null
            )
        }
    }

    fun runMultiTurnSimulation() {
        val active = _uiState.value.activeProject ?: return
        val history = _uiState.value.multiTurnSimulatorHistory
        if (history.isEmpty()) {
            _uiState.update { it.copy(multiTurnSimulationResult = null) }
            return
        }
        val result = MultiTurnSimulatorEngine.runMultiTurnSimulation(
            project = active,
            turns = history,
            maxRecursionDepth = _uiState.value.simulatorMaxDepth
        )
        _uiState.update { it.copy(multiTurnSimulationResult = result) }
    }

    fun stepNextSimulatorTurn() {
        val active = _uiState.value.activeProject ?: return
        val history = _uiState.value.multiTurnSimulatorHistory
        val activeCard = active.characterCards.firstOrNull()
        val nextNum = (history.maxOfOrNull { it.turnNumber } ?: 0) + 1
        val sampleNextPhrases = listOf(
            "Seraphina Vance whispers a counter-phrase as the ward lanterns flicker violet.",
            "Inside the Great Pendulum sanctuary, an acolyte drops an amber resonant cylinder.",
            "The Obsidian Synod courier demands immediate access to the sealed ledger.",
            "Curfew sirens wail in the Sunken Ward as brass hounds pace the canal bridge."
        )
        val nextText = sampleNextPhrases.getOrElse(nextNum % sampleNextPhrases.size) { sampleNextPhrases.first() }
        val newTurn = SimulatorTurn(turnNumber = nextNum, role = if (nextNum % 2 == 1) "user" else "assistant", content = nextText)
        _uiState.update { it.copy(multiTurnSimulatorHistory = history + newTurn) }
        runMultiTurnSimulation()
    }

    // --- Universal Exporter & Databank Triage ---
    fun exportWithUniversalTarget(target: UniversalExportTarget) {
        val active = _uiState.value.activeProject ?: return
        val result = UniversalExporter.export(active.lorebook, target)
        _uiState.update {
            it.copy(
                preparedUniversalExport = PreparedUniversalExport(active, result),
                statusBannerMessage = "Prepared ${target.label} export (${result.fileName})"
            )
        }
    }

    fun confirmPreparedExport(prepared: PreparedUniversalExport): Boolean {
        val state = _uiState.value
        if (state.preparedUniversalExport === prepared && prepared.matches(state.activeProject)) {
            recordExportHistory(
                formatLabel = prepared.result.target.label,
                fileName = prepared.result.fileName,
                byteSize = prepared.result.payloadString.toByteArray(Charsets.UTF_8).size
            )
            return true
        }
        _uiState.update { it.copy(errorBannerMessage = "Prepare an export for the current world.") }
        return false
    }

    fun stageMultiFormatExportBatch(
        targets: List<UniversalExportTarget> = listOf(
            UniversalExportTarget.LUMIVERSE_WORLDBOOK_DTO,
            UniversalExportTarget.SILLYTAVERN_V2_DICT,
            UniversalExportTarget.LUMIVERSE_DATABANK_MD
        )
    ) {
        val active = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            val staged = withContext(Dispatchers.Default) {
                targets.map { target ->
                    runCatching {
                        val res = UniversalExporter.export(active.lorebook, target)
                        StagedBatchExportItem(
                            target = target,
                            fileName = res.fileName,
                            mimeType = res.mimeType,
                            payloadString = res.payloadString,
                            byteSize = res.payloadString.toByteArray(Charsets.UTF_8).size,
                            status = StagedExportStatus.READY
                        )
                    }.getOrElse { err ->
                        StagedBatchExportItem(
                            target = target,
                            fileName = "failed.${target.formatExtension}",
                            mimeType = "application/octet-stream",
                            payloadString = "",
                            byteSize = 0,
                            status = StagedExportStatus.FAILED,
                            errorDetail = err.localizedMessage ?: "Export failed"
                        )
                    }
                }
            }
            _uiState.update { state ->
                if (state.activeProject?.id == active.id) {
                    state.copy(
                        stagedBatchExports = staged,
                        statusBannerMessage = "Staged ${staged.count { it.status == StagedExportStatus.READY }}/${staged.size} export formats."
                    )
                } else state
            }
        }
    }

    fun retryStagedBatchExportItem(target: UniversalExportTarget) {
        val active = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            val rebuilt = withContext(Dispatchers.Default) {
                runCatching {
                    val res = UniversalExporter.export(active.lorebook, target)
                    StagedBatchExportItem(
                        target = target,
                        fileName = res.fileName,
                        mimeType = res.mimeType,
                        payloadString = res.payloadString,
                        byteSize = res.payloadString.toByteArray(Charsets.UTF_8).size,
                        status = StagedExportStatus.READY
                    )
                }.getOrElse { err ->
                    StagedBatchExportItem(
                        target = target,
                        fileName = "failed.${target.formatExtension}",
                        mimeType = "application/octet-stream",
                        payloadString = "",
                        byteSize = 0,
                        status = StagedExportStatus.FAILED,
                        errorDetail = err.localizedMessage ?: "Retry failed"
                    )
                }
            }
            _uiState.update { state ->
                if (state.activeProject?.id != active.id) state
                else state.copy(
                    stagedBatchExports = state.stagedBatchExports.map { if (it.target == target) rebuilt else it }
                )
            }
        }
    }

    fun markStagedBatchExportSaved(target: UniversalExportTarget) {
        val item = _uiState.value.stagedBatchExports.find { it.target == target } ?: return
        recordExportHistory(item.target.label, item.fileName, item.byteSize)
        _uiState.update { state ->
            state.copy(
                stagedBatchExports = state.stagedBatchExports.map {
                    if (it.target == target) it.copy(status = StagedExportStatus.SAVED) else it
                }
            )
        }
    }

    fun clearStagedBatchExports() {
        _uiState.update { it.copy(stagedBatchExports = emptyList()) }
    }

    fun autoSplitOversizedEntry(
        uid: Int,
        splitIndex: Int? = null,
        part1Title: String? = null,
        part2Title: String? = null,
        preserveActivationRules: Boolean = true
    ) {
        val active = _uiState.value.activeProject ?: return
        val entry = active.lorebook.entries.find { it.uid == uid } ?: return
        if (UniversalExporter.previewEntrySplit(entry, splitIndex, preserveActivationRules) == null) {
            _uiState.update {
                it.copy(statusBannerMessage = "Entry needs at least 2 paragraphs, sentences, or lines to split safely.")
            }
            return
        }
        val nextUid = (active.lorebook.entries.maxOfOrNull { it.uid } ?: 100) + 1
        val splitEntries = UniversalExporter.autoSplitOversizedEntry(
            entry = entry,
            nextAvailableUid = nextUid,
            splitIndex = splitIndex,
            part1Title = part1Title,
            part2Title = part2Title,
            preserveActivationRules = preserveActivationRules
        )
        val remaining = active.lorebook.entries.filter { it.uid != uid }
        val updatedProject = active.copy(lorebook = active.lorebook.copy(entries = remaining + splitEntries))
        commitProjectMutation(updatedProject, "Split '${entry.comment}' into 2 entries", immediatePersist = true)
    }

    // --- Toggleable Entry Naming Taxonomy & Color-Coded Entry Card UI ---
    fun toggleColorCards(enabled: Boolean) {
        _uiState.update {
            it.copy(
                enableColorCards = enabled,
                studioEntryViewMode = if (enabled && it.studioEntryViewMode == "COMPACT") "CARDS"
                else if (!enabled && it.studioEntryViewMode == "CARDS") "COMPACT"
                else it.studioEntryViewMode,
                creationWizardConfig = it.creationWizardConfig.copy(enableColorCards = enabled)
            )
        }
    }

    fun setSelectedCategoryFilter(category: LoreCategoryTag?) {
        _uiState.update { it.copy(selectedCategoryFilter = category) }
    }

    fun setStudioEntryViewMode(mode: String) {
        val density = when (mode.uppercase()) {
            "DETAILED", "SPECIMEN" -> "DETAILED"
            "COMPACT" -> "COMPACT"
            else -> "DENSE"
        }
        prefs.edit().putString("codex_density", density).apply()
        _uiState.update {
            it.copy(
                codexDensity = density,
                studioEntryViewMode = if (density == "COMPACT") "COMPACT" else "CARDS",
                enableColorCards = density != "COMPACT"
            )
        }
    }

    fun setCodexDensity(density: String) {
        val normalized = when (density.uppercase()) {
            "DETAILED" -> "DETAILED"
            "DENSE" -> "DENSE"
            "COMPACT" -> "COMPACT"
            else -> "DETAILED"
        }
        prefs.edit().putString("codex_density", normalized).apply()
        _uiState.update {
            it.copy(
                codexDensity = normalized,
                studioEntryViewMode = if (normalized == "COMPACT") "COMPACT" else "CARDS",
                enableColorCards = normalized != "COMPACT"
            )
        }
    }

    fun cycleEntryActivationMode(uid: Int) {
        val active = _uiState.value.activeProject ?: return
        val updatedEntries = active.lorebook.entries.map { entry ->
            if (entry.uid == uid) entry.cycleActivationMode() else entry
        }
        val target = updatedEntries.find { it.uid == uid }
        val modeLabel = when {
            target?.constant == true -> "🔵 Constant"
            target?.vectorized == true -> "🔗 Vector"
            else -> "🟢 Keyword"
        }
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = updatedEntries)),
            "Switched '${target?.comment.orEmpty()}' to $modeLabel mode",
            immediatePersist = true
        )
    }

    /**
     * Non-Destructive "Format Existing Titles" Action:
     * Batch-converts all existing `entry.comment` titles in the active Lorebook between
     * Bracketed (`[NPC]`), Emoji (`👤 NPC:`), Tree (`NPC /`), or Plain (`enableSmartNaming = false`)
     * without altering any entry content or triggers.
     */
    fun batchFormatAllEntryTitles(enableSmartNaming: Boolean, style: NamingTaxonomyStyle = NamingTaxonomyStyle.BRACKETED) {
        val active = _uiState.value.activeProject ?: return
        val updatedEntries = active.lorebook.entries.map { entry ->
            if (entry.isSectionDivider()) entry
            else entry.copy(comment = entry.formatTitleWithTaxonomy(enableSmartNaming, style))
        }
        val label = if (!enableSmartNaming) "Plain Titles (No Prefix)" else style.label
        commitProjectMutation(
            active.copy(
                lorebook = active.lorebook.copy(entries = updatedEntries),
                forgeConfig = active.forgeConfig.copy(enableSmartNaming = enableSmartNaming, namingStyle = style)
            ),
            "Formatted ${updatedEntries.count { !it.isSectionDivider() }} entry titles → $label",
            immediatePersist = true
        )
        _uiState.update {
            it.copy(
                creationWizardConfig = it.creationWizardConfig.copy(
                    enableSmartNaming = enableSmartNaming,
                    namingStyle = style
                )
            )
        }
    }

    /**
     * Auto-Insert Visual Folder Dividers (`insertSectionHeaders`):
     * Generates 5 disabled, 0-token blank divider entries (`disable: true`, `key: []`, `content: ""`)
     * with tiered `order` values (`100`, `80`, `60`, `40`, `20`).
     */
    fun insertSectionHeaderDividers() {
        val active = _uiState.value.activeProject ?: return
        val current = active.lorebook.entries
        val nextUid = (current.maxOfOrNull { it.uid } ?: 100) + 1
        val existingTitles = current.map { it.comment.trim() }.toSet()
        val headersToAdd = STEntry.buildSectionHeaderEntries(nextUid).filter { it.comment !in existingTitles }
        if (headersToAdd.isEmpty()) {
            _uiState.update { it.copy(statusBannerMessage = "All 5 Visual Folder Dividers are already present.") }
            return
        }
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = headersToAdd + current)),
            "Inserted ${headersToAdd.size} 0-token Visual Folder Dividers (═══ 01..05 ═══)!",
            immediatePersist = true
        )
    }

    /**
     * Retroactively applies all configured Creation Wizard options (Smart Category Naming & Style,
     * Visual Folder Dividers, 3-Book Dream Weaver Dividers, Color-Coded Card View, Token Diet /
     * Auto-Contextualizer, Temporal State Timers, and Lumiverse Scan Exclusions) to the
     * ALREADY-CREATED active Lorebook without requiring AI regeneration.
     */
    fun applyWizardOptionsToExistingLorebook(closeWizardAfter: Boolean = true) {
        val active = _uiState.value.activeProject ?: return
        val config = _uiState.value.creationWizardConfig
        val appliedActions = mutableListOf<String>()

        // 1. Filter out old auto-inserted section dividers if the user turned them OFF
        val sectionHeaderTitles = STEntry.buildSectionHeaderEntries(0).map { it.comment.trim() }.toSet()
        val dreamWeaverTitles = STEntry.buildDreamWeaverHeaderEntries(0).map { it.comment.trim() }.toSet()

        var workingEntries = active.lorebook.entries.filterNot { entry ->
            (!config.insertSectionHeaders && entry.comment.trim() in sectionHeaderTitles) ||
                (!config.enableThreeBookSplit && entry.comment.trim() in dreamWeaverTitles)
        }.toMutableList()

        // 2. Rename all non-divider entries using enableSmartNaming + namingStyle
        var renamedCount = 0
        workingEntries = workingEntries.map { entry ->
            if (entry.isSectionDivider()) {
                entry
            } else {
                val formattedTitle = entry.formatTitleWithTaxonomy(
                    enableSmartNaming = config.enableSmartNaming,
                    style = config.namingStyle
                )
                if (formattedTitle != entry.comment) renamedCount++

                // 3. Token Diet / Auto-Contextualize [Entity: Name]
                val nextContent = if (config.enableTokenDiet) {
                    entry.copy(comment = formattedTitle).autoContextualizeContent()
                } else {
                    entry.content
                }

                // 4. Temporal State Timers (if enabled)
                val cat = entry.detectCategoryTag()
                val nextSticky = if (config.enableTemporalTimers) {
                    when (cat) {
                        LoreCategoryTag.NPC -> if (entry.sticky == 0) config.defaultPresenceSticky else entry.sticky
                        LoreCategoryTag.EVT, LoreCategoryTag.STATE -> if (entry.sticky == 0) config.defaultCombatSticky else entry.sticky
                        else -> entry.sticky
                    }
                } else entry.sticky

                // 5. Lumiverse Routing & Scan Exclusions (if enabled)
                val nextExcludeGreeting = if (config.enableLumiverseRouting && !entry.constant) true else entry.excludeGreeting

                entry.copy(
                    comment = formattedTitle,
                    content = nextContent,
                    sticky = nextSticky,
                    excludeGreeting = nextExcludeGreeting
                )
            }
        }.toMutableList()

        val styleDesc = if (config.enableSmartNaming) config.namingStyle.label else "Plain Proper Nouns"
        appliedActions.add("Titles → $styleDesc")

        // 6. Insert 0-token Visual Folder Dividers (═══ 01..05 ═══) if enabled
        if (config.insertSectionHeaders) {
            val nextUid = (workingEntries.maxOfOrNull { it.uid } ?: 100) + 1
            val existingTitles = workingEntries.map { it.comment.trim() }.toSet()
            val dividers = STEntry.buildSectionHeaderEntries(nextUid).filter { it.comment !in existingTitles }
            if (dividers.isNotEmpty()) {
                workingEntries.addAll(0, dividers)
            }
            appliedActions.add("5 Folder Dividers")
        }

        // 7. Insert 3-Book Dream Weaver Dividers (=== BOOK I..III ===) if enabled
        if (config.enableThreeBookSplit) {
            val nextUid = (workingEntries.maxOfOrNull { it.uid } ?: 200) + 1
            val existingTitles = workingEntries.map { it.comment.trim() }.toSet()
            val bookDividers = STEntry.buildDreamWeaverHeaderEntries(nextUid).filter { it.comment !in existingTitles }
            if (bookDividers.isNotEmpty()) {
                workingEntries.addAll(0, bookDividers)
            }
            appliedActions.add("3-Book Split")
        }

        if (config.enableTokenDiet) {
            appliedActions.add("Token Diet & [Entity] Headers")
        }

        val updatedProject = active.copy(
            lorebook = active.lorebook.copy(entries = workingEntries),
            forgeConfig = active.forgeConfig.copy(
                enableSmartNaming = config.enableSmartNaming,
                namingStyle = config.namingStyle,
                insertSectionHeaders = config.insertSectionHeaders,
                enableColorCards = config.enableColorCards
            )
        )

        commitProjectMutation(
            updatedProject,
            "Applied Wizard Settings to '${active.name}' (${appliedActions.joinToString(" • ")})",
            immediatePersist = true
        )

        _uiState.update { state ->
            state.copy(
                isCreationWizardOpen = if (closeWizardAfter) false else state.isCreationWizardOpen,
                enableColorCards = config.enableColorCards,
                studioEntryViewMode = if (config.enableColorCards) {
                    if (state.studioEntryViewMode == "COMPACT") "CARDS" else state.studioEntryViewMode
                } else {
                    "COMPACT"
                },
                statusBannerMessage = "Applied to '${active.name}': ${appliedActions.joinToString(", ")}!"
            )
        }
    }

    fun toggleEntryPreventRecursion(uid: Int) {
        val active = _uiState.value.activeProject ?: return
        val updatedEntries = active.lorebook.entries.map { entry ->
            if (entry.uid == uid) entry.copy(preventRecursion = !entry.preventRecursion) else entry
        }
        val target = updatedEntries.find { it.uid == uid }
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = updatedEntries)),
            "Set preventRecursion=${target?.preventRecursion} on '${target?.comment.orEmpty()}'",
            immediatePersist = true
        )
        runRecursionLinterAudit()
    }

    fun repairAllGraphAndAuditIssues() {
        repairAllSafeAuditIssues()
    }

    // --- Feature 1: "Stop Sending Anonymous Entries" Auto-Contextualizer ---
    fun autoContextualizeSingleEntry(uid: Int) {
        val active = _uiState.value.activeProject ?: return
        val updatedEntries = active.lorebook.entries.map { entry ->
            if (entry.uid == uid) entry.copy(content = entry.autoContextualizeContent()) else entry
        }
        val target = updatedEntries.find { it.uid == uid }
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = updatedEntries)),
            "Auto-contextualized '${target?.comment.orEmpty()}' with [Entity: Name] header!",
            immediatePersist = true
        )
    }

    fun autoContextualizeAllAnonymousEntries() {
        val active = _uiState.value.activeProject ?: return
        var fixedCount = 0
        val updatedEntries = active.lorebook.entries.map { entry ->
            if (!entry.isSectionDivider() && entry.content.isNotBlank()) {
                val nextContent = entry.autoContextualizeContent()
                if (nextContent != entry.content) fixedCount++
                entry.copy(content = nextContent)
            } else entry
        }
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = updatedEntries)),
            "Auto-contextualized $fixedCount entries with [Entity: Name (Category)] headers!",
            immediatePersist = true
        )
    }

    // --- Feature 2: "6-Tier Priority" Kanban Board ---
    fun moveEntryToKanbanTier(uid: Int, tier: KanbanPriorityTier) {
        val active = _uiState.value.activeProject ?: return
        val updatedEntries = active.lorebook.entries.map { entry ->
            if (entry.uid == uid) {
                entry.copy(
                    order = tier.defaultOrder,
                    position = tier.defaultPosition,
                    depth = tier.defaultDepth,
                    constant = if (tier == KanbanPriorityTier.TIER_6_NUCLEAR_RULES) true else entry.constant
                )
            } else entry
        }
        val target = updatedEntries.find { it.uid == uid }
        commitProjectMutation(
            active.copy(lorebook = active.lorebook.copy(entries = updatedEntries)),
            "Moved '${target?.comment.orEmpty()}' to ${tier.label} (Order ${tier.defaultOrder}, @D${tier.defaultDepth})",
            immediatePersist = true
        )
    }

    // --- Feature 3: "Chat History to Delta Lorebook" Updater + Canon Timeline ---
    fun updateChatHistoryDeltaInput(input: String) {
        _uiState.update { it.copy(chatHistoryDeltaInput = input) }
    }

    fun updateChatHistoryDeltaSourceRef(ref: String) {
        _uiState.update { it.copy(chatHistoryDeltaSourceRef = ref) }
    }

    fun addOrUpdateTimelineEvent(event: CanonTimelineEvent) {
        val active = _uiState.value.activeProject ?: return
        val existingIdx = active.timelineEvents.indexOfFirst { it.id == event.id }
        val now = System.currentTimeMillis()
        val resolvedUids = if (event.involvedEntryUids.isEmpty()) {
            CanonTimelineEngine.detectInvolvedEntryUids("${event.title} ${event.summary}", active.lorebook.entries)
        } else {
            event.involvedEntryUids.distinct()
        }
        val nextEvents = if (existingIdx >= 0) {
            active.timelineEvents.map {
                if (it.id == event.id) event.copy(involvedEntryUids = resolvedUids, updatedAt = now) else it
            }
        } else {
            val nextOrder = (active.timelineEvents.maxOfOrNull { it.sequenceOrder } ?: -1) + 1
            active.timelineEvents + event.copy(
                sequenceOrder = nextOrder,
                involvedEntryUids = resolvedUids,
                createdAt = now,
                updatedAt = now
            )
        }
        val normalized = CanonTimelineEngine.normalizeSequence(nextEvents)
        val label = if (existingIdx >= 0) "Updated timeline event '${event.title}'" else "Added timeline event '${event.title}'"
        val baseRev = active.revision
        val nextProject = active.copy(timelineEvents = normalized)
        commitProjectMutation(nextProject, label, immediatePersist = true)
        recordReviewReceipt(
            ProjectReviewReceipt(
                worldId = active.id,
                origin = ReviewOrigin.TIMELINE,
                outcome = ReviewOutcome.APPLIED,
                summary = label,
                targetIds = listOf(event.id),
                baseRevision = baseRev,
                resultRevision = baseRev + 1,
                itemCount = 1
            )
        )
    }

    fun deleteTimelineEvent(eventId: String) {
        val active = _uiState.value.activeProject ?: return
        val target = active.timelineEvents.find { it.id == eventId } ?: return
        val normalized = CanonTimelineEngine.normalizeSequence(active.timelineEvents.filterNot { it.id == eventId })
        commitProjectMutation(
            active.copy(timelineEvents = normalized),
            "Removed timeline event '${target.title}'",
            immediatePersist = true
        )
    }

    fun moveTimelineEvent(eventId: String, delta: Int) {
        val active = _uiState.value.activeProject ?: return
        val moved = CanonTimelineEngine.moveEvent(active.timelineEvents, eventId, delta)
        if (moved == active.timelineEvents) return
        commitProjectMutation(
            active.copy(timelineEvents = moved),
            "Reordered Canon Timeline",
            immediatePersist = true
        )
    }

    fun cycleTimelineConflictState(eventId: String) {
        val active = _uiState.value.activeProject ?: return
        val now = System.currentTimeMillis()
        var nextStateLabel = ""
        val updated = active.timelineEvents.map { event ->
            if (event.id == eventId) {
                val next = when (event.conflictState) {
                    TimelineConflictState.CLEAR -> TimelineConflictState.CONFLICT
                    TimelineConflictState.CONFLICT -> TimelineConflictState.EXPIRED
                    TimelineConflictState.EXPIRED -> TimelineConflictState.CLEAR
                }
                nextStateLabel = "${event.title} → ${next.label}"
                event.copy(conflictState = next, updatedAt = now)
            } else event
        }
        if (nextStateLabel.isBlank()) return
        commitProjectMutation(
            active.copy(timelineEvents = updated),
            "Timeline status: $nextStateLabel",
            immediatePersist = true
        )
    }

    fun launchArchitectWithSelectedSources() {
        val state = _uiState.value
        val active = state.activeProject ?: return
        val selected = state.multiSelectedEntryUids
        if (selected.isEmpty()) {
            _uiState.update { it.copy(errorBannerMessage = "Select at least one entry first to use as AI source context.") }
            return
        }
        val labels = active.lorebook.entries
            .filter { it.uid in selected }
            .take(5)
            .joinToString(", ") { "#${it.uid} ${it.comment.take(24)}" }
        _uiState.update {
            it.copy(
                architectScope = ArchitectContextScope.SELECTED_ENTRIES,
                isArchitectOpen = true,
                statusBannerMessage = "Attached ${selected.size} source entries ($labels) to World Architect."
            )
        }
    }

    fun loadGuidedSampleWorld() {
        val sampleId = "universe-sample-${java.util.UUID.randomUUID().toString().take(8)}"
        val entries = listOf(
            STEntry(
                uid = 101,
                comment = "[RULE] Harbor Curfew",
                key = listOf("curfew", "lantern bell", "after dark"),
                content = "At dusk the lantern bell tolls three times. Anyone on Lantern Wharf without a harbor seal is detained until sunrise.",
                order = 90
            ),
            STEntry(
                uid = 102,
                comment = "[NPC] Captain Mireille",
                key = listOf("mireille", "captain mireille", "harbor captain"),
                content = "Harbor watch captain who carries the brass seal ledger. Calm, observant, and suspicious of forged transit papers.",
                order = 80
            ),
            STEntry(
                uid = 103,
                comment = "[LOC] Lantern Wharf",
                key = listOf("lantern wharf", "wharf"),
                content = "Fog-bound stone pier ringed by amber oil lamps. Smugglers use the sunken stair beneath berth four.",
                order = 75,
                preventRecursion = true
            ),
            STEntry(
                uid = 104,
                comment = "[ENV] Amber Fog",
                key = listOf("fog", "amber fog"),
                keysecondary = listOf("wharf", "curfew"),
                selective = true,
                content = "Salt mist stained yellow by oil lanterns, cutting visibility to ten paces and muffling footsteps.",
                order = 70
            )
        )
        val card = CharacterCardV2(
            id = "card-mireille-${java.util.UUID.randomUUID().toString().take(6)}",
            name = "Captain Mireille",
            roleTitle = "Harbor Watch Captain",
            description = "Watch captain of Lantern Harbor guarding the night ledger and curfew seals.",
            scenario = "Lantern Wharf after dusk during curfew check.",
            firstMes = "Three bells already rang. Show your harbor seal before you step onto Lantern Wharf.",
            alternateGreetings = listOf("The amber fog swallowed the northern beacon. Did your boat pass it?"),
            linkedLoreEntryUid = 102
        )
        val timeline = listOf(
            CanonTimelineEvent(
                title = "Curfew bell rings at dusk",
                summary = "All unsealed boats ordered to tie up at Lantern Wharf.",
                storyTimeLabel = "Night 1 · Dusk",
                sequenceOrder = 0,
                kind = TimelineEventKind.EVENT,
                involvedEntryUids = listOf(101, 103)
            ),
            CanonTimelineEvent(
                title = "Rumor of forged harbor seals",
                summary = "Dockhands suspect smugglers copied Captain Mireille's brass stamp.",
                storyTimeLabel = "Night 1 · Late",
                sequenceOrder = 1,
                kind = TimelineEventKind.BELIEF,
                involvedEntryUids = listOf(102)
            )
        )
        val sampleProject = UniverseProject(
            id = sampleId,
            name = "Lantern Harbor (Guided Sample)",
            description = "Compact sample world with 4 linked entries, 1 character card, a timeline, and a saved activation test.",
            genre = "Coastal Mystery",
            tone = "Atmospheric, Tense, Grounded",
            lorebook = STLorebookRoot(name = "Lantern Harbor (Guided Sample)", entries = entries, tokenBudget = 4096),
            characterCards = listOf(card),
            timelineEvents = timeline
        )
        val sampleTest = SavedActivationTestCase(
            name = "Curfew + Wharf Trigger Check",
            sampleInput = "At Lantern Wharf after curfew, Captain Mireille checks the seal.",
            expectedActivatedUids = listOf(101, 102, 103),
            expectedBlockedUids = emptyList()
        )
        prefs.edit().putString(
            "saved_activation_tests_$sampleId",
            SavedActivationTestCase.serializeListToJson(listOf(sampleTest))
        ).apply()
        commitProjectMutation(
            sampleProject,
            "Loaded Guided Sample 'Lantern Harbor' — try Codex, Trace Timeline, and Test Lab!",
            recordUndo = false,
            immediatePersist = true
        )
        _uiState.update {
            it.copy(
                activeProjectId = sampleId,
                showWorldsHome = false,
                activeTab = MainWorkspaceTab.DESK,
                selectedEntryUid = 101,
                selectedCardId = card.id,
                savedActivationTests = listOf(sampleTest)
            )
        }
    }

    fun suggestTimelineChangesFromTranscript() {
        val active = _uiState.value.activeProject ?: return
        val transcript = _uiState.value.chatHistoryDeltaInput
        val sourceRef = _uiState.value.chatHistoryDeltaSourceRef.trim()
        if (transcript.isBlank()) return
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            startBackgroundAiTask("Suggest Timeline Events", "Reading transcript…")
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyStepLabel = "Extracting timeline events from transcript…",
                    aiTaskProgress = AiTaskProgress(
                        taskKey = "TIMELINE_SUGGEST",
                        title = "Suggest Timeline Events",
                        phaseIndex = 0,
                        totalPhases = 2,
                        phaseSteps = listOf(
                            AiPhaseStep("Parse", completed = false, active = true),
                            AiPhaseStep("Timeline", completed = false, active = false)
                        ),
                        rangeLabel = "Scanning scene turns…",
                        progressFraction = 0.45f
                    )
                )
            }
            try {
                val res = GeminiLoreService.suggestTimelineEvents(
                    project = active,
                    transcript = transcript,
                    sourceTurnRef = sourceRef,
                    useMockMode = _uiState.value.useMockAiMode
                )
                val reasoning = GeminiLoreService.currentReasoningSnapshot()
                res.fold(
                    onSuccess = { events ->
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                pendingTimelineSuggestions = events,
                                statusBannerMessage = "Suggested ${events.size} timeline event(s) for review."
                            )
                        }
                        recordAiActionInArchitectHistory(
                            projectId = active.id,
                            actionTitle = "Suggest Timeline Events",
                            responseSummary = "Extracted ${events.size} candidate timeline event(s).",
                            reasoningText = reasoning,
                            diffSummary = events.take(6).joinToString("\n") { "• [${it.kind.label}] ${it.title}" }
                        )
                    },
                    onFailure = { err ->
                        if (err is CancellationException) return@fold
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                errorBannerMessage = err.localizedMessage ?: "Timeline extraction failed."
                            )
                        }
                    }
                )
            } finally {
                stopBackgroundAiTask()
                _uiState.update {
                    if (it.aiTaskProgress?.taskKey == "TIMELINE_SUGGEST") it.copy(aiTaskProgress = null) else it
                }
            }
        }
    }

    fun approveSuggestedTimelineEvent(eventId: String) {
        val suggestion = _uiState.value.pendingTimelineSuggestions.find { it.id == eventId } ?: return
        addOrUpdateTimelineEvent(suggestion)
        _uiState.update { state ->
            state.copy(pendingTimelineSuggestions = state.pendingTimelineSuggestions.filterNot { it.id == eventId })
        }
    }

    fun dismissSuggestedTimelineEvent(eventId: String) {
        _uiState.update { state ->
            state.copy(pendingTimelineSuggestions = state.pendingTimelineSuggestions.filterNot { it.id == eventId })
        }
    }

    fun runChatHistoryDeltaAnalysis() {
        val active = _uiState.value.activeProject ?: return
        val chatLog = _uiState.value.chatHistoryDeltaInput
        if (chatLog.isBlank()) return
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            startBackgroundAiTask("Chat-to-Delta Analysis", "Parsing RP chat log…")
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyStepLabel = "Analyzing RP Chat Log against Lorebook for Delta State Updates...",
                    aiTaskProgress = AiTaskProgress(
                        taskKey = "CHAT_DELTA",
                        title = "Chat-to-Delta Analysis",
                        phaseIndex = 0,
                        totalPhases = 2,
                        phaseSteps = listOf(
                            AiPhaseStep("Parse", completed = false, active = true),
                            AiPhaseStep("Extract", completed = false, active = false)
                        ),
                        rangeLabel = "Scanning chat transcript for canon changes…",
                        progressFraction = 0.35f
                    )
                )
            }
            try {
                _uiState.update {
                    it.copy(
                        aiTaskProgress = it.aiTaskProgress?.copy(
                            phaseIndex = 1,
                            phaseSteps = listOf(
                                AiPhaseStep("Parse", completed = true, active = false),
                                AiPhaseStep("Extract", completed = false, active = true)
                            ),
                            rangeLabel = "Matching deltas against ${active.lorebook.entries.size} entries",
                            progressFraction = 0.7f
                        )
                    )
                }
                val res = GeminiLoreService.analyzeChatHistoryDelta(
                    project = active,
                    chatLogText = chatLog,
                    useMockMode = _uiState.value.useMockAiMode
                )
                val reasoning = GeminiLoreService.currentReasoningSnapshot()
                res.fold(
                    onSuccess = { proposals ->
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                deltaProposals = proposals,
                                statusBannerMessage = "Extracted ${proposals.size} Lorebook Delta Update(s) from Chat Log!"
                            )
                        }
                        if (proposals.isNotEmpty()) {
                            syncActiveProposalsIntoQueue()
                        }
                        recordAiActionInArchitectHistory(
                            projectId = active.id,
                            actionTitle = "Chat-to-Delta Analysis",
                            responseSummary = "Extracted ${proposals.size} candidate update(s) for review.",
                            reasoningText = reasoning,
                            diffSummary = proposals.take(8).joinToString("\n") { p ->
                                "• [${p.updateType.label}] ${p.targetEntryTitle}: ${p.changeSummary.take(140)}"
                            }
                        )
                    },
                    onFailure = { err ->
                        if (err is CancellationException) return@fold
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                errorBannerMessage = err.localizedMessage ?: "Delta analysis failed."
                            )
                        }
                    }
                )
            } finally {
                stopBackgroundAiTask()
                _uiState.update {
                    if (it.aiTaskProgress?.taskKey == "CHAT_DELTA") it.copy(aiTaskProgress = null) else it
                }
            }
        }
    }

    fun applyDeltaProposal(proposalId: String) {
        val active = _uiState.value.activeProject ?: return
        val proposal = _uiState.value.deltaProposals.find { it.id == proposalId } ?: return
        if (proposal.isApplied) return

        val currentEntries = active.lorebook.entries
        var linkedUid: Int? = proposal.targetEntryUid
        val updatedEntries = if (proposal.updateType == DeltaUpdateType.CREATE_NEW_ENTRY || proposal.targetEntryUid == null) {
            val nextUid = (currentEntries.maxOfOrNull { it.uid } ?: 100) + 1
            linkedUid = nextUid
            val newEntry = STEntry(
                uid = nextUid,
                comment = proposal.targetEntryTitle,
                key = proposal.proposedKeys.ifEmpty {
                    listOf(proposal.targetEntryTitle.substringAfter("]").substringBefore("—").trim().lowercase())
                },
                content = if (proposal.proposedFullContent.trimStart().startsWith("----")) {
                    proposal.proposedFullContent
                } else {
                    "----\n${proposal.proposedFullContent}"
                },
                order = 75,
                sticky = 3,
                displayIndex = currentEntries.size
            )
            currentEntries + newEntry
        } else {
            currentEntries.map { entry ->
                if (entry.uid == proposal.targetEntryUid) {
                    entry.copy(
                        content = proposal.proposedFullContent.ifBlank { entry.content },
                        key = (entry.key + proposal.proposedKeys).distinct()
                    )
                } else entry
            }
        }

        val sourceRef = _uiState.value.chatHistoryDeltaSourceRef.trim()
        val nextOrder = (active.timelineEvents.maxOfOrNull { it.sequenceOrder } ?: -1) + 1
        val timelineEvent = CanonTimelineEngine.fromDeltaProposal(
            proposal = proposal,
            sourceTurnRef = sourceRef,
            nextOrder = nextOrder,
            linkedEntryUid = linkedUid
        )
        val baseRev = active.revision

        commitProjectMutation(
            active.copy(
                lorebook = active.lorebook.copy(entries = updatedEntries),
                timelineEvents = CanonTimelineEngine.normalizeSequence(active.timelineEvents + timelineEvent)
            ),
            "Applied Chat Delta & logged to Canon Timeline: '${proposal.targetEntryTitle}'!",
            immediatePersist = true
        )
        recordReviewReceipt(
            ProjectReviewReceipt(
                worldId = active.id,
                origin = ReviewOrigin.TIMELINE,
                outcome = ReviewOutcome.APPLIED,
                summary = "Applied Chat Delta '${proposal.targetEntryTitle}'" + if (sourceRef.isNotBlank()) " ($sourceRef)" else "",
                targetIds = listOfNotNull(linkedUid?.let { "entry:$it" }, timelineEvent.id),
                baseRevision = baseRev,
                resultRevision = baseRev + 1,
                itemCount = 1
            )
        )
        _uiState.update { state ->
            state.copy(
                deltaProposals = state.deltaProposals.map {
                    if (it.id == proposalId) it.copy(isApplied = true) else it
                }
            )
        }
    }

    // --- Feature 4: Character Card "Slim-Down" Extractor ---
    fun runCharacterCardSlimDown(cardId: String) {
        val active = _uiState.value.activeProject ?: return
        val card = active.characterCards.find { it.id == cardId } ?: _uiState.value.activeCard ?: return
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyStepLabel = "Extracting secondary lore bloat from '${card.name}' into triggered Lorebook entries..."
                )
            }
            val res = GeminiLoreService.slimDownCharacterCard(
                project = active.copy(
                    forgeConfig = active.forgeConfig.copy(
                        enableSmartNaming = _uiState.value.creationWizardConfig.enableSmartNaming,
                        namingStyle = _uiState.value.creationWizardConfig.namingStyle
                    )
                ),
                card = card,
                useMockMode = _uiState.value.useMockAiMode
            )
            res.fold(
                onSuccess = { slimResult ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            lastCardSlimDownResult = slimResult,
                            statusBannerMessage = "Ready to slim '${card.name}' (${slimResult.originalCardTokens}t → ${slimResult.slimmedCardTokens}t + ${slimResult.extractedEntries.size} Lore Entries)"
                        )
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) return@fold
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorBannerMessage = err.localizedMessage ?: "Card Slim-Down failed."
                        )
                    }
                }
            )
        }
    }

    fun applyCardSlimDownResult() {
        val active = _uiState.value.activeProject ?: return
        val result = _uiState.value.lastCardSlimDownResult ?: return
        val targetCard = _uiState.value.activeCard ?: active.characterCards.firstOrNull() ?: return

        val updatedCard = targetCard.copy(
            description = result.slimmedDescription,
            scenario = result.slimmedScenario.ifBlank { targetCard.scenario }
        )
        val updatedCards = active.characterCards.map { if (it.id == updatedCard.id) updatedCard else it }
        val updatedEntries = active.lorebook.entries + result.extractedEntries

        commitProjectMutation(
            active.copy(
                characterCards = updatedCards,
                lorebook = active.lorebook.copy(entries = updatedEntries)
            ),
            "Slimmed '${updatedCard.name}' (${result.originalCardTokens}t → ${result.slimmedCardTokens}t) & spawned ${result.extractedEntries.size} Lorebook entries!",
            immediatePersist = true
        )
        _uiState.update { it.copy(lastCardSlimDownResult = null) }
    }

    fun dismissCardSlimDownResult() {
        _uiState.update { it.copy(lastCardSlimDownResult = null) }
    }

    // --- Feature 5: Semantic / Keyword "Blind-Spot" Tester ---
    fun generateBlindSpotSynonymsForEntry(uid: Int) {
        val active = _uiState.value.activeProject ?: return
        val entry = active.lorebook.entries.find { it.uid == uid } ?: return
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyStepLabel = "Scanning '${entry.comment}' for Synonym & Inflection Blind-Spots..."
                )
            }
            val res = GeminiLoreService.generateSynonymAndInflectionKeys(
                entry = entry,
                project = active,
                useMockMode = _uiState.value.useMockAiMode
            )
            res.fold(
                onSuccess = { suggestions ->
                    _uiState.update { state ->
                        val nextMap = state.blindSpotSuggestions.toMutableMap()
                        nextMap[uid] = suggestions
                        state.copy(
                            isBusy = false,
                            blindSpotSuggestions = nextMap,
                            statusBannerMessage = "Suggested ${suggestions.size} synonym & inflection keys for '${entry.comment}'"
                        )
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) return@fold
                    _uiState.update { it.copy(isBusy = false) }
                }
            )
        }
    }

    fun addBlindSpotKeywordToEntry(uid: Int, keyword: String) {
        val active = _uiState.value.activeProject ?: return
        val entry = active.lorebook.entries.find { it.uid == uid } ?: return
        val nextKeys = (entry.key + keyword.trim()).distinct()
        updateEntry(entry.copy(key = nextKeys))
        _uiState.update { state ->
            val currentList = state.blindSpotSuggestions[uid].orEmpty().filterNot { it.equals(keyword, ignoreCase = true) }
            val nextMap = state.blindSpotSuggestions.toMutableMap()
            nextMap[uid] = currentList
            state.copy(
                blindSpotSuggestions = nextMap,
                statusBannerMessage = "Added trigger key '$keyword' to '${entry.comment}'"
            )
        }
    }
}
