package com.example

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.LorebookAndCardCodec
import com.example.ui.screens.ActivationSimulatorScreen
import com.example.ui.screens.CanonAndGraphScreen
import com.example.ui.screens.CanonExpanderScreen
import com.example.ui.screens.ConnectionProfilesModal
import com.example.ui.screens.CreateCompositionScreen
import com.example.ui.screens.DeskScreen
import com.example.ui.screens.ForgeWizardScreen
import com.example.ui.screens.LiveArchitectCoPilotDialog
import com.example.ui.screens.SettingsPreferencesScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.UniversalExporterModal
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.LoreMasterTheme
import com.example.ui.theme.LoreMasterThemeTokens
import com.example.viewmodel.LoreMasterUiState
import com.example.viewmodel.LoreMasterViewModel
import com.example.viewmodel.MainWorkspaceTab

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: LoreMasterViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LoreMasterTheme(darkTheme = uiState.isDarkTheme) {
                val palette = LoreMasterThemeTokens.colors
                Surface(
                    color = palette.bgCanvas,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LoreMasterFlexApp(
                        viewModel = viewModel,
                        uiState = uiState
                    )
                }
            }
        }
    }
}

private fun MainWorkspaceTab.icon(): ImageVector = when (this) {
    MainWorkspaceTab.DESK -> Icons.Default.Layers
    MainWorkspaceTab.STUDIO -> Icons.AutoMirrored.Filled.MenuBook
    MainWorkspaceTab.CREATE -> Icons.Default.Add
    MainWorkspaceTab.FORGE -> Icons.Default.AutoAwesome
    MainWorkspaceTab.EXPANDER -> Icons.Default.Inventory2
    MainWorkspaceTab.CANON_GRAPH -> Icons.Default.Hub
    MainWorkspaceTab.SIMULATOR -> Icons.Default.Science
    MainWorkspaceTab.SETTINGS -> Icons.Default.Tune
    MainWorkspaceTab.ARCHITECT -> Icons.Default.AutoAwesome
}

private fun MainWorkspaceTab.stationIndexCode(): String = when (this) {
    MainWorkspaceTab.DESK -> "02"
    MainWorkspaceTab.STUDIO -> "03"
    MainWorkspaceTab.CREATE -> "04"
    MainWorkspaceTab.FORGE -> "05"
    MainWorkspaceTab.EXPANDER -> "06"
    MainWorkspaceTab.CANON_GRAPH -> "07"
    MainWorkspaceTab.SIMULATOR -> "08"
    MainWorkspaceTab.SETTINGS -> "09"
    MainWorkspaceTab.ARCHITECT -> "AI"
}

private fun MainWorkspaceTab.stationSubtitle(): String = when (this) {
    MainWorkspaceTab.DESK -> "Current project"
    MainWorkspaceTab.STUDIO -> "Entries & cards"
    MainWorkspaceTab.CREATE -> "Entry · card · AI"
    MainWorkspaceTab.FORGE -> "Guided generation"
    MainWorkspaceTab.EXPANDER -> "World gaps"
    MainWorkspaceTab.CANON_GRAPH -> "Graph & audit"
    MainWorkspaceTab.SIMULATOR -> "Activation simulator"
    MainWorkspaceTab.SETTINGS -> "Personalize"
    MainWorkspaceTab.ARCHITECT -> "World-aware writing partner"
}

private data class PrototypeStationSpec(
    val number: String,
    val name: String,
    val desc: String,
    val icon: ImageVector,
    val isVaultStation: Boolean = false,
    val tab: MainWorkspaceTab? = null
)

private val AllPrototypeStations = listOf(
    PrototypeStationSpec("01", "Worlds", "Project library", Icons.Default.Language, isVaultStation = true),
    PrototypeStationSpec("02", "Workbench", "Current project", Icons.Default.Layers, tab = MainWorkspaceTab.DESK),
    PrototypeStationSpec("03", "Codex", "Entries & cards", Icons.AutoMirrored.Filled.MenuBook, tab = MainWorkspaceTab.STUDIO),
    PrototypeStationSpec("04", "Create", "Entry · card · AI", Icons.Default.Add, tab = MainWorkspaceTab.CREATE),
    PrototypeStationSpec("05", "AI Forge", "Guided generation", Icons.Default.AutoAwesome, tab = MainWorkspaceTab.FORGE),
    PrototypeStationSpec("06", "Canon Expander", "World gaps", Icons.Default.Inventory2, tab = MainWorkspaceTab.EXPANDER),
    PrototypeStationSpec("07", "Trace", "Graph & audit", Icons.Default.Hub, tab = MainWorkspaceTab.CANON_GRAPH),
    PrototypeStationSpec("08", "Test lab", "Activation simulator", Icons.Default.Science, tab = MainWorkspaceTab.SIMULATOR),
    PrototypeStationSpec("09", "Settings", "Personalize", Icons.Default.Tune, tab = MainWorkspaceTab.SETTINGS)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoreMasterFlexApp(
    viewModel: LoreMasterViewModel = viewModel(),
    uiState: LoreMasterUiState = viewModel.uiState.collectAsStateWithLifecycle().value
) {
    val palette = LoreMasterThemeTokens.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val activeProject = uiState.activeProject

    var showImportExportDialog by remember { mutableStateOf(false) }
    var importDialogFocusImport by remember { mutableStateOf(false) }
    var pendingImportCreatesNewWorld by remember { mutableStateOf(false) }
    var showStationSelectorSheet by remember { mutableStateOf(false) }
    var pendingExportBytes by remember { mutableStateOf<ByteArray?>(null) }

    val isWorldsOpen = uiState.showWorldsHome
    val isEditingFullScreen = uiState.isEditingEntryFullScreen || uiState.isEditingCardFullScreen

    // BackHandler for Vault overlay (only when an active project already exists) or secondary stations
    BackHandler(enabled = isWorldsOpen && activeProject != null) {
        viewModel.setWorldsHomeOpen(false)
    }

    BackHandler(
        enabled = !isWorldsOpen &&
            !isEditingFullScreen &&
            uiState.activeTab != MainWorkspaceTab.DESK
    ) {
        viewModel.setMainTab(MainWorkspaceTab.DESK)
    }

    // SAF Document Creation & Import Launchers (with explicit write verification & error feedback, F-16)
    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val bytes = pendingExportBytes
        if (uri != null && bytes != null) {
            coroutineScope.launch {
                val displayName = resolveSafDisplayName(context, uri, "export.json")
                runCatching {
                    withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openOutputStream(uri)
                            ?: throw IllegalStateException("Could not open output stream for selected URI")
                        stream.use { it.write(bytes) }
                    }
                    viewModel.notifySafExportOutcome(true, displayName)
                }.onFailure { err ->
                    viewModel.notifySafExportOutcome(false, displayName, err.localizedMessage)
                }
            }
        }
    }

    val createMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val bytes = pendingExportBytes
        if (uri != null && bytes != null) {
            coroutineScope.launch {
                val displayName = resolveSafDisplayName(context, uri, "databank.md")
                runCatching {
                    withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openOutputStream(uri)
                            ?: throw IllegalStateException("Could not open output stream for Markdown file")
                        stream.use { it.write(bytes) }
                    }
                    viewModel.notifySafExportOutcome(true, displayName)
                }.onFailure { err ->
                    viewModel.notifySafExportOutcome(false, displayName, err.localizedMessage)
                }
            }
        }
    }

    val createPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val bytes = pendingExportBytes
        if (uri != null && bytes != null) {
            coroutineScope.launch {
                val displayName = resolveSafDisplayName(context, uri, "card.png")
                runCatching {
                    withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openOutputStream(uri)
                            ?: throw IllegalStateException("Could not open output stream for PNG card")
                        stream.use { it.write(bytes) }
                    }
                    viewModel.notifySafExportOutcome(true, displayName)
                }.onFailure { err ->
                    viewModel.notifySafExportOutcome(false, displayName, err.localizedMessage)
                }
            }
        }
    }

    val createCharxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val bytes = pendingExportBytes
        if (uri != null && bytes != null) {
            coroutineScope.launch {
                val displayName = resolveSafDisplayName(context, uri, "card.charx")
                runCatching {
                    withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openOutputStream(uri)
                            ?: throw IllegalStateException("Could not open output stream for CHARX archive")
                        stream.use { it.write(bytes) }
                    }
                    viewModel.notifySafExportOutcome(true, displayName)
                }.onFailure { err ->
                    viewModel.notifySafExportOutcome(false, displayName, err.localizedMessage)
                }
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val createNewWorld = pendingImportCreatesNewWorld
            coroutineScope.launch {
                val displayName = resolveSafDisplayName(context, uri, "imported_file.json")
                runCatching {
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: throw IllegalStateException("Could not read selected file stream")
                    }
                    viewModel.importFromBytes(bytes, displayName, createNewWorld = createNewWorld)
                }.onFailure { err ->
                    viewModel.notifySafImportFailure(displayName, err.localizedMessage)
                }
            }
        }
    }

    val activeProfile = uiState.activeConnectionProfile
    val activeProfileShortLabel = when {
        uiState.useMockAiMode -> "OFFLINE"
        else -> activeProfile.providerType.shortTag
    }

    var stationBeforeArchitect by remember { mutableStateOf<MainWorkspaceTab?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isExpandedScreen = maxWidth >= 840.dp

        Scaffold(
            containerColor = palette.bgCanvas,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopInstrumentBar(
                    universeName = activeProject?.name ?: "LoreMaster Flex",
                    isVaultOpen = isWorldsOpen,
                    canUndo = uiState.canUndo,
                    canRedo = uiState.canRedo,
                    useMockAiMode = uiState.useMockAiMode,
                    activeProfileShortLabel = activeProfileShortLabel,
                    isDarkTheme = uiState.isDarkTheme,
                    isBusy = uiState.isBusy,
                    busyLabel = uiState.busyStepLabel,
                    onToggleVault = {
                        viewModel.setWorldsHomeOpen(!isWorldsOpen)
                    },
                    onUndo = viewModel::undo,
                    onRedo = viewModel::redo,
                    onSearchEntries = {
                        viewModel.setWorldsHomeOpen(false)
                        viewModel.closeEntryFullScreenEditor()
                        viewModel.closeCardFullScreenEditor()
                        viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                    },
                    onOpenConnectionProfiles = { viewModel.setConnectionDialogOpen(true) },
                    onToggleTheme = viewModel::toggleThemeMode,
                    onOpenExportImport = {
                        importDialogFocusImport = isWorldsOpen
                        showImportExportDialog = true
                    },
                    onOpenSettings = {
                        viewModel.setWorldsHomeOpen(false)
                        viewModel.closeEntryFullScreenEditor()
                        viewModel.closeCardFullScreenEditor()
                        viewModel.setMainTab(MainWorkspaceTab.SETTINGS)
                    },
                    onCancelGeneration = viewModel::cancelActiveGeneration
                )
            },
            bottomBar = {
                if (!isExpandedScreen) {
                    BottomStationDock(
                        activeTab = uiState.activeTab,
                        isWorldsOpen = isWorldsOpen,
                        isEditingFullScreen = isEditingFullScreen,
                        isBusy = uiState.isBusy,
                        canonIssueCount = uiState.canonIssues.size,
                        onOpenStationSelector = { showStationSelectorSheet = true },
                        onOpenArchitect = {
                            if (uiState.activeTab != MainWorkspaceTab.ARCHITECT) {
                                stationBeforeArchitect = uiState.activeTab
                            }
                            viewModel.setArchitectOpen(true)
                        },
                        onSelectTab = { tab ->
                            viewModel.setWorldsHomeOpen(false)
                            viewModel.setMainTab(tab)
                        }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpandedScreen && !isWorldsOpen) {
                    NavigationRail(
                        containerColor = palette.bgShell,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        MainWorkspaceTab.primaryStations.forEach { tab ->
                            val selected = uiState.activeTab == tab ||
                                (tab == MainWorkspaceTab.FORGE && uiState.activeTab == MainWorkspaceTab.EXPANDER)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.setMainTab(tab) },
                                icon = { Icon(tab.icon(), contentDescription = tab.label) },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = InstrumentTypeScale.MonoBadge
                                    )
                                },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    // Status / Error Toast Banner
                    AnimatedVisibility(
                        visible = uiState.statusBannerMessage != null || uiState.errorBannerMessage != null
                    ) {
                        val isError = uiState.errorBannerMessage != null
                        val bannerColor = if (isError) palette.semanticDanger else palette.semanticSuccess
                        val bannerText = uiState.errorBannerMessage ?: uiState.statusBannerMessage.orEmpty()
                        Surface(
                            color = palette.surface2,
                            border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clickable { viewModel.dismissBanners() }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isError) Icons.Default.Warning else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = bannerColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = bannerText,
                                    style = InstrumentTypeScale.CaptionLabel,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss notification",
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        if (isWorldsOpen) {
                            VaultScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                onOpenImportSheet = {
                                    importDialogFocusImport = true
                                    showImportExportDialog = true
                                },
                                onCloseVault = {
                                    viewModel.setWorldsHomeOpen(false)
                                }
                            )
                        } else {
                            when (uiState.activeTab) {
                                MainWorkspaceTab.DESK -> DeskScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenVault = {
                                        viewModel.setWorldsHomeOpen(true)
                                    },
                                    onOpenExportImport = {
                                        importDialogFocusImport = false
                                        showImportExportDialog = true
                                    }
                                )
                                MainWorkspaceTab.STUDIO -> StudioScreen(
                                    uiState = uiState,
                                    viewModel = viewModel
                                )
                                MainWorkspaceTab.CREATE -> CreateCompositionScreen(
                                    uiState = uiState,
                                    viewModel = viewModel
                                )
                                MainWorkspaceTab.FORGE -> ForgeWizardScreen(
                                    uiState = uiState,
                                    viewModel = viewModel
                                )
                                MainWorkspaceTab.EXPANDER -> CanonExpanderScreen(
                                    uiState = uiState,
                                    viewModel = viewModel
                                )
                                MainWorkspaceTab.ARCHITECT -> DeskScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenVault = {
                                        viewModel.setWorldsHomeOpen(true)
                                    },
                                    onOpenExportImport = {
                                        importDialogFocusImport = false
                                        showImportExportDialog = true
                                    }
                                )
                                MainWorkspaceTab.CANON_GRAPH -> CanonAndGraphScreen(
                                    uiState = uiState,
                                    viewModel = viewModel
                                )
                                MainWorkspaceTab.SIMULATOR -> ActivationSimulatorScreen(
                                    uiState = uiState,
                                    viewModel = viewModel
                                )
                                MainWorkspaceTab.SETTINGS -> SettingsPreferencesScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenConnectionProfiles = { viewModel.setConnectionDialogOpen(true) },
                                    onOpenExportImport = {
                                        importDialogFocusImport = false
                                        showImportExportDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.isArchitectOpen || (!isWorldsOpen && uiState.activeTab == MainWorkspaceTab.ARCHITECT)) {
            LiveArchitectCoPilotDialog(
                uiState = uiState,
                viewModel = viewModel,
                onDismiss = {
                    viewModel.setArchitectOpen(false)
                    if (uiState.activeTab == MainWorkspaceTab.ARCHITECT) {
                        viewModel.setMainTab(stationBeforeArchitect ?: MainWorkspaceTab.DESK)
                    }
                }
            )
        }

        if (uiState.isConnectionDialogOpen) {
            ConnectionProfilesModal(
                uiState = uiState,
                viewModel = viewModel,
                onDismiss = { viewModel.setConnectionDialogOpen(false) }
            )
        }
    }

    // 10 Navigation — Station Selector Sheet (`stationsSheet()` in prototype & Screen 10 in overview)
    if (showStationSelectorSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showStationSelectorSheet = false },
            sheetState = sheetState,
            containerColor = palette.surface1,
            contentColor = palette.textPrimary,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 14.dp)
                        .width(51.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.borderSubtle)
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp)
            ) {
                // `.sheet-head` with bottom 1dp border and `×` close button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 16.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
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
                                text = "NAVIGATION / 09 STATIONS",
                                style = InstrumentTypeScale.MonoBadge.copy(letterSpacing = 1.1.sp),
                                color = palette.accentCopper
                            )
                        }
                        Text(
                            text = "Choose a station.",
                            style = InstrumentTypeScale.DisplayProjectTitle.copy(
                                fontSize = 24.sp,
                                lineHeight = 26.sp,
                                letterSpacing = (-1.1).sp
                            ),
                            color = palette.textPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { showStationSelectorSheet = false }
                            .testTag("station_sheet_close"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close selector",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.borderSubtle)
                )

                // `.sheet-body`
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 19.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 2-Column `.station-list` matching `stationsSheet()` in prototype
                    val pairs = AllPrototypeStations.chunked(2)
                    pairs.forEach { rowSpecs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowSpecs.forEach { spec ->
                                val isSelected = if (spec.isVaultStation) {
                                    isWorldsOpen
                                } else {
                                    !isWorldsOpen && uiState.activeTab == spec.tab
                                }
                                val cardShape = RoundedCornerShape(11.dp)
                                val ornamentColor = palette.borderSubtle
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 111.dp)
                                        .clip(cardShape)
                                        .background(
                                            if (isSelected) palette.accentCopperSoft else palette.surface2
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) palette.accentCopper else palette.borderSubtle,
                                            cardShape
                                        )
                                        .drawBehind {
                                            // `.station-button:after` rotated square ornament in bottom-right
                                            val sq = 56.dp.toPx()
                                            val cx = size.width + 16.dp.toPx() - sq / 2f
                                            val cy = size.height + 16.dp.toPx() - sq / 2f
                                            rotate(degrees = 36f, pivot = Offset(cx, cy)) {
                                                drawRect(
                                                    color = ornamentColor,
                                                    topLeft = Offset(cx - sq / 2f, cy - sq / 2f),
                                                    size = Size(sq, sq),
                                                    style = Stroke(width = 1.dp.toPx())
                                                )
                                            }
                                        }
                                        .clickable {
                                            showStationSelectorSheet = false
                                            viewModel.closeEntryFullScreenEditor()
                                            viewModel.closeCardFullScreenEditor()
                                            if (spec.isVaultStation) {
                                                viewModel.setWorldsHomeOpen(true)
                                            } else if (spec.tab != null) {
                                                viewModel.setWorldsHomeOpen(false)
                                                if (spec.tab == MainWorkspaceTab.ARCHITECT) {
                                                    if (uiState.activeTab != MainWorkspaceTab.ARCHITECT) {
                                                        stationBeforeArchitect = uiState.activeTab
                                                    }
                                                    viewModel.setArchitectOpen(true)
                                                } else {
                                                    viewModel.setMainTab(spec.tab)
                                                }
                                            }
                                        }
                                        .padding(13.dp)
                                        .testTag("station_sheet_item_${spec.number}"),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = spec.number,
                                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                                            color = palette.accentCopper
                                        )
                                        Icon(
                                            imageVector = spec.icon,
                                            contentDescription = null,
                                            tint = palette.accentSage,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = spec.name,
                                            style = InstrumentTypeScale.SectionTitle.copy(
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = (-0.5).sp
                                            ),
                                            color = palette.textPrimary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = spec.desc,
                                            style = InstrumentTypeScale.CaptionLabel.copy(
                                                fontSize = 11.sp,
                                                lineHeight = 14.sp
                                            ),
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (rowSpecs.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Bottom `.notice` tip box with 3dp mint left border
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 4.dp,
                                    topEnd = 10.dp,
                                    bottomEnd = 10.dp,
                                    bottomStart = 4.dp
                                )
                            )
                            .background(palette.surface2)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(palette.accentSage)
                        )
                        Text(
                            text = "Tip: the current world name in the header takes you straight back to your project library.",
                            style = InstrumentTypeScale.CaptionLabel.copy(
                                fontSize = 12.sp,
                                lineHeight = 19.sp
                            ),
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp)
                        )
                    }
                }
            }
        }
    }

    if (showImportExportDialog) {
        val activeCard = uiState.activeCard
        UniversalExporterModal(
            uiState = uiState,
            viewModel = viewModel,
            validationReport = if (activeProject != null) viewModel.getExportValidationReport() else null,
            initialFocusImport = importDialogFocusImport,
            onAutoFixForExport = viewModel::autoFixForExport,
            onSaveBytesToFile = { bytes, fileName, mimeType ->
                pendingExportBytes = bytes
                if (mimeType.contains("markdown", ignoreCase = true) || fileName.endsWith(".md", ignoreCase = true)) {
                    createMarkdownLauncher.launch(fileName)
                } else {
                    createJsonLauncher.launch(fileName)
                }
            },
            onExportCharacterCardCharx = {
                if (activeProject != null && activeCard != null) {
                    val safeName = activeCard.name.replace(" ", "_").lowercase() + ".charx"
                    coroutineScope.launch {
                        pendingExportBytes = withContext(Dispatchers.Default) {
                            val preservedPortrait = viewModel.loadCardPortraitBytes(activeCard)
                            LorebookAndCardCodec.exportCharxArchiveBytes(
                                card = activeCard,
                                lorebook = activeProject.lorebook,
                                sourceImageBytes = preservedPortrait
                            )
                        }
                        createCharxLauncher.launch(safeName)
                    }
                }
            },
            onExportCharacterCardPng = {
                if (activeProject != null && activeCard != null) {
                    val safeName = activeCard.name.replace(" ", "_").lowercase() + "_card.png"
                    coroutineScope.launch {
                        pendingExportBytes = withContext(Dispatchers.Default) {
                            val preservedPortrait = viewModel.loadCardPortraitBytes(activeCard)
                            LorebookAndCardCodec.exportCharacterCardPngBytes(
                                card = activeCard,
                                lorebook = activeProject.lorebook,
                                sourceImageBytes = preservedPortrait
                            )
                        }
                        createPngLauncher.launch(safeName)
                    }
                }
            },
            onImportFile = { createNewWorld ->
                pendingImportCreatesNewWorld = createNewWorld
                showImportExportDialog = false
                openDocumentLauncher.launch(arrayOf("*/*"))
            },
            onDismiss = { showImportExportDialog = false }
        )
    }
}

private fun resolveSafDisplayName(context: Context, uri: Uri, fallback: String): String {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0 && cursor.moveToFirst()) {
                val displayName = cursor.getString(nameIdx)
                if (!displayName.isNullOrBlank()) return displayName
            }
        }
    }
    val segment = uri.lastPathSegment?.substringAfterLast("/")?.substringAfterLast(":")
    return segment?.takeIf { it.isNotBlank() && it.contains(".") } ?: fallback
}

/**
 * Top Instrument Bar — `mainHead()` in LoreMaster_Approved_Interactive_Prototype.html
 * and all 12 screens in LoreMaster_Approved_Design_Overview.png:
 * - Left (`top_vault_pill`):
 *   - `.brand-button`: 43dp x 43dp chamfered box (`12dp 4dp 12dp 4dp`) with custom `ML` SVG paths + angled `-26deg` copper slash
 *   - `.brand-type`: `LOREMASTER /` (12sp ExtraBold, letter-spacing 2.4sp, never truncated) + active world name (`YOUR WORLD LIBRARY` on Worlds)
 * - Right (`.top-quick`):
 *   - Clean borderless icon buttons matching the mockup (`Undo`/`Redo` when active, `Search` icon, and `Settings` sliders icon)
 */
@Composable
fun TopInstrumentBar(
    universeName: String,
    isVaultOpen: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    useMockAiMode: Boolean,
    activeProfileShortLabel: String,
    isDarkTheme: Boolean,
    isBusy: Boolean,
    busyLabel: String,
    onToggleVault: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSearchEntries: () -> Unit = {},
    onOpenConnectionProfiles: () -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onOpenExportImport: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onCancelGeneration: () -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    val brandButtonShape = RoundedCornerShape(
        topStart = 12.dp,
        topEnd = 4.dp,
        bottomEnd = 12.dp,
        bottomStart = 4.dp
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.bgCanvas)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(59.dp)
                .padding(start = 16.dp, end = 12.dp, top = 5.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: `.brand-button` + `.brand-type`
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleVault)
                    .testTag("top_vault_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // `.brand-button` (43dp x 43dp with custom M + copper L + rotated -26deg copper corner slash)
                Box(
                    modifier = Modifier
                        .size(43.dp)
                        .border(1.dp, palette.borderSubtle, brandButtonShape),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val sx = w / 34f
                        val sy = h / 34f

                        // M path: M6 26V8l7 9 7-9v18
                        val mPath = Path().apply {
                            moveTo(6f * sx, 26f * sy)
                            lineTo(6f * sx, 8f * sy)
                            lineTo(13f * sx, 17f * sy)
                            lineTo(20f * sx, 8f * sy)
                            lineTo(20f * sx, 26f * sy)
                        }
                        drawPath(
                            path = mPath,
                            color = palette.textPrimary,
                            style = Stroke(
                                width = 2.4.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        // L path: M24 8v18h6
                        val lPath = Path().apply {
                            moveTo(24f * sx, 8f * sy)
                            lineTo(24f * sx, 26f * sy)
                            lineTo(29.5f * sx, 26f * sy)
                        }
                        drawPath(
                            path = lPath,
                            color = palette.accentCopper,
                            style = Stroke(
                                width = 2.6.dp.toPx(),
                                cap = StrokeCap.Square,
                                join = StrokeJoin.Miter
                            )
                        )

                        // `.brand-button:after` angled copper slash at bottom-right
                        val slashW = 16.dp.toPx()
                        val slashH = 4.5.dp.toPx()
                        val cx = w - 2.dp.toPx()
                        val cy = h - 7.dp.toPx()
                        rotate(degrees = -26f, pivot = Offset(cx, cy)) {
                            drawRect(
                                color = palette.accentCopper,
                                topLeft = Offset(cx - slashW / 2f, cy - slashH / 2f),
                                size = Size(slashW, slashH)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = buildAnnotatedString {
                            append("LOREMASTER")
                            withStyle(SpanStyle(color = palette.accentCopper)) {
                                append(" /")
                            }
                        },
                        style = InstrumentTypeScale.SectionTitle.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 2.4.sp
                        ),
                        color = palette.textPrimary,
                        softWrap = false,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isVaultOpen) "YOUR WORLD LIBRARY" else universeName,
                        style = InstrumentTypeScale.MonoBadge.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.2.sp
                        ),
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right: `.top-quick` Clean borderless icon buttons matching the mockup
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (canUndo) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable(onClick = onUndo)
                            .testTag("top_undo_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (canRedo) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable(onClick = onRedo)
                            .testTag("top_redo_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Search button (Prototype `.top-quick` button 1)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(onClick = onSearchEntries)
                        .testTag("top_search_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search entries",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Export creations button (1-tap universal export)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(onClick = onOpenExportImport)
                        .testTag("top_export_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = "Export creations",
                        tint = palette.accentCopper,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Settings sliders button (Prototype `.top-quick` button 2)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(onClick = onOpenSettings)
                        .testTag("top_settings_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Settings",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Busy AI Telemetry Strip
        AnimatedVisibility(visible = isBusy) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface2)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = busyLabel.ifBlank { "Synthesizing..." },
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentCopper,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onCancelGeneration)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.StopCircle,
                            contentDescription = "Cancel AI generation",
                            tint = palette.semanticDanger,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "STOP",
                            style = InstrumentTypeScale.MonoBadge,
                            color = palette.semanticDanger
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    color = palette.accentCopper,
                    trackColor = palette.surface1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                )
            }
        }

        // Bottom Hairline Rule
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.borderSubtle)
        )
    }
}

/**
 * Bottom Command Rail (`navRail()` — `.command-rail`)
 * Strictly aligned with LoreMaster_Approved_Interactive_Prototype.html
 * and all 12 screens in LoreMaster_Approved_Design_Overview.png:
 * Single-row docked command rail:
 * - Left (`.rail-index`): 66dp x 52dp solid action button (`10dp 10dp 10dp 3dp`) with 2x2 grid icon + `STATIONS`
 * - Middle (`.rail-middle`): 52dp height (`10dp` radius) showing 2-digit copper station number, vertical divider, bold station name + mono subtitle, chevron `›`
 * - Right (`.rail-ai`): 55dp x 52dp eucalyptus button (`10dp 3dp 10dp 10dp`) with sparkle icon + copper dot at top-right
 */
@Composable
fun BottomStationDock(
    activeTab: MainWorkspaceTab,
    isWorldsOpen: Boolean = false,
    isEditingFullScreen: Boolean = false,
    isBusy: Boolean = false,
    canonIssueCount: Int = 0,
    onOpenStationSelector: () -> Unit = {},
    onOpenArchitect: () -> Unit = {},
    onSelectTab: (MainWorkspaceTab) -> Unit = {}
) {
    val palette = LoreMasterThemeTokens.colors

    val currentStationNumber = when {
        isWorldsOpen -> "01"
        isEditingFullScreen -> "03"
        else -> activeTab.stationIndexCode()
    }
    val currentStationTitle = when {
        isWorldsOpen -> "Worlds"
        isEditingFullScreen -> "Entry editor"
        else -> when (activeTab) {
            MainWorkspaceTab.DESK -> "Workbench"
            MainWorkspaceTab.STUDIO -> "Codex"
            MainWorkspaceTab.CREATE -> "Create"
            MainWorkspaceTab.FORGE -> "AI Forge"
            MainWorkspaceTab.EXPANDER -> "Canon Expander"
            MainWorkspaceTab.CANON_GRAPH -> "Trace"
            MainWorkspaceTab.SIMULATOR -> "Test lab"
            MainWorkspaceTab.SETTINGS -> "Settings"
            MainWorkspaceTab.ARCHITECT -> "AI Architect"
        }
    }
    val currentStationSub = when {
        isWorldsOpen -> "Project library"
        isEditingFullScreen -> "Codex / currently editing"
        else -> activeTab.stationSubtitle()
    }

    val railIndexShape = RoundedCornerShape(
        topStart = 10.dp,
        topEnd = 10.dp,
        bottomEnd = 10.dp,
        bottomStart = 3.dp
    )
    val railMiddleShape = RoundedCornerShape(10.dp)
    val railAiShape = RoundedCornerShape(
        topStart = 10.dp,
        topEnd = 3.dp,
        bottomEnd = 10.dp,
        bottomStart = 10.dp
    )

    val actionBg = if (palette.isDark) Color(0xFFEC977B) else Color(0xFF293D47)
    val onActionFg = if (palette.isDark) Color(0xFF23232A) else Color(0xFFFCF9F2)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.bgCanvas)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.borderSubtle)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: `.rail-index` (66dp x 52dp)
            Column(
                modifier = Modifier
                    .width(66.dp)
                    .height(52.dp)
                    .clip(railIndexShape)
                    .background(actionBg)
                    .clickable(onClick = onOpenStationSelector)
                    .testTag("rail_stations_button"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.GridView,
                    contentDescription = "Open station index",
                    tint = onActionFg,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "STATIONS",
                    style = InstrumentTypeScale.CaptionLabel.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                        lineHeight = 10.sp
                    ),
                    color = onActionFg
                )
            }

            // Middle: `.rail-middle` (52dp height)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(railMiddleShape)
                    .background(palette.surface1)
                    .border(1.dp, palette.borderSubtle, railMiddleShape)
                    .clickable(onClick = onOpenStationSelector)
                    .padding(horizontal = 13.dp)
                    .testTag("rail_current_station_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Text(
                    text = currentStationNumber,
                    style = InstrumentTypeScale.MonoIndex.copy(fontSize = 11.sp),
                    color = palette.accentCopper
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(palette.borderSubtle)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = currentStationTitle,
                        style = InstrumentTypeScale.SectionTitle.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 16.sp
                        ),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = currentStationSub,
                        style = InstrumentTypeScale.MonoBadge.copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp
                        ),
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open destinations",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Right: `.rail-ai` (55dp x 52dp) with live orbital thinking animation when isBusy is true
            val aiInfiniteTransition = rememberInfiniteTransition(label = "rail_ai_busy_transition")
            val aiPulseScale by aiInfiniteTransition.animateFloat(
                initialValue = 0.92f,
                targetValue = 1.18f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "ai_icon_scale"
            )
            val aiGlowAlpha by aiInfiniteTransition.animateFloat(
                initialValue = 0.35f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "ai_glow_alpha"
            )
            val aiIconRotation by aiInfiniteTransition.animateFloat(
                initialValue = -10f,
                targetValue = 10f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "ai_icon_rotation"
            )

            val aiButtonBorderBrush = if (isBusy) {
                Brush.linearGradient(
                    colors = listOf(
                        palette.accentCopper.copy(alpha = aiGlowAlpha),
                        palette.accentSage,
                        palette.accentCopper.copy(alpha = aiGlowAlpha)
                    )
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(palette.accentSage, palette.accentSage)
                )
            }

            Box(
                modifier = Modifier
                    .width(55.dp)
                    .height(52.dp)
                    .clip(railAiShape)
                    .background(
                        if (isBusy) {
                            palette.accentCopper.copy(alpha = 0.16f * aiGlowAlpha + 0.08f)
                        } else {
                            palette.accentSageSoft
                        }
                    )
                    .border(
                        width = if (isBusy) 1.8.dp else 1.dp,
                        brush = aiButtonBorderBrush,
                        shape = railAiShape
                    )
                    .clickable(onClick = onOpenArchitect)
                    .testTag("rail_architect_button"),
                contentAlignment = Alignment.Center
            ) {
                if (isBusy) {
                    // Expanding orbital halo ring behind the sparkle icon while thinking
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .graphicsLayer {
                                scaleX = aiPulseScale
                                scaleY = aiPulseScale
                                alpha = 0.32f * aiGlowAlpha
                            }
                            .clip(CircleShape)
                            .border(1.5.dp, palette.accentCopper, CircleShape)
                    )
                }
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = if (isBusy) "AI Architect (Thinking...)" else "Open AI Architect",
                    tint = if (isBusy) palette.accentCopper else palette.accentSage,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            if (isBusy) {
                                scaleX = aiPulseScale
                                scaleY = aiPulseScale
                                rotationZ = aiIconRotation
                            }
                        }
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                        .size(if (isBusy) 8.dp else 6.dp)
                        .graphicsLayer {
                            if (isBusy) {
                                scaleX = aiPulseScale
                                scaleY = aiPulseScale
                            }
                        }
                        .clip(CircleShape)
                        .background(if (isBusy) palette.accentCopper else palette.accentCopper.copy(alpha = 0.85f))
                )
                if (isBusy) {
                    Text(
                        text = "THINKING",
                        style = InstrumentTypeScale.MonoBadge.copy(
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp
                        ),
                        color = palette.accentCopper,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp)
                    )
                }
            }
        }
    }
}
