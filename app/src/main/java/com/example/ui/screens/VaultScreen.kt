package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Lock
import com.example.model.PremiseExpansionMode
import com.example.model.UniverseProject
import com.example.ui.components.InstrumentActionButton
import com.example.ui.components.InstrumentBadgeTone
import com.example.ui.components.PorcelainManuscriptSurface
import com.example.ui.components.StateSemanticsBadge
import com.example.ui.components.TactileProjectSleeve
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.LoreMasterThemeTokens
import com.example.viewmodel.LoreMasterUiState
import com.example.viewmodel.LoreMasterViewModel
import com.example.viewmodel.MainWorkspaceTab

/**
 * 01 Worlds (`worldsView()`) — Project Library & Tactile World Covers
 * Strictly aligned with LoreMaster_Approved_Interactive_Prototype.html
 * and Screen 01 in LoreMaster_Approved_Design_Overview.png:
 * - Editorial Header: `PROJECT / LIBRARY` — "Worlds, not files."
 * - Warm Porcelain `.world-hero` Card: `LOREMASTER / INDEX NO. 01` — "Make worlds that hold."
 * - Active Universe Featured Sleeve + Search Bar + Import / New actions
 * - `YOUR COLLECTION` Topographic `.world-cover` Cards (`ash`, `berry`, `ocean`) with wave contours,
 *   orbital rings, Duplicate (P05), Edit Meta (P07), and Delete (P06)
 * - Dashed `+ Begin a new world` launch row & Settings Import/Export link
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultScreen(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    onOpenImportSheet: () -> Unit,
    onCloseVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LoreMasterThemeTokens.colors
    val activeProject = uiState.activeProject

    var searchQuery by remember { mutableStateOf("") }
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<UniverseProject?>(null) }
    var projectToDelete by remember { mutableStateOf<UniverseProject?>(null) }

    val filteredProjects = remember(uiState.projects, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            uiState.projects
        } else {
            uiState.projects.filter { proj ->
                proj.name.lowercase().contains(q) ||
                    proj.genre.lowercase().contains(q) ||
                    proj.description.lowercase().contains(q) ||
                    proj.tone.lowercase().contains(q)
            }
        }
    }

    val coverColors = remember {
        listOf(
            Color(0xFF32403E), // .world-cover.ash
            Color(0xFF633C4B), // .world-cover.berry
            Color(0xFF27475A)  // .world-cover.ocean
        )
    }

    Surface(
        color = palette.bgCanvas,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            // 1. Prototype Editorial Header (`PROJECT / LIBRARY` — "Worlds, not files.")
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                    text = "PROJECT / LIBRARY",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.accentCopper
                                )
                            }
                            Text(
                                text = "Worlds, not files.",
                                style = InstrumentTypeScale.DisplayProjectTitle.copy(
                                    fontSize = 32.sp,
                                    lineHeight = 35.sp
                                ),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Pick up a universe where you left it. Each world is a self-contained workspace.",
                                style = InstrumentTypeScale.BodyUi,
                                color = palette.textSecondary
                            )
                        }

                        if (activeProject != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = onCloseVault,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.surface1)
                                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
                                    .testTag("vault_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Return to workspace",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InstrumentActionButton(
                            text = "Import",
                            icon = Icons.Default.FileUpload,
                            isPrimaryCopper = false,
                            onClick = onOpenImportSheet,
                            modifier = Modifier.weight(1f),
                            testTag = "vault_import_button"
                        )
                        InstrumentActionButton(
                            text = "New World",
                            icon = Icons.Default.Add,
                            isPrimaryCopper = true,
                            onClick = { showCreateSheet = true },
                            modifier = Modifier.weight(1f),
                            testTag = "vault_new_project_button"
                        )
                    }
                }
            }

            // 2. Warm Porcelain `.world-hero` Card (`LOREMASTER / INDEX NO. 01` — "Make worlds that hold.")
            item {
                val heroShape = RoundedCornerShape(
                    topStart = 5.dp,
                    topEnd = 26.dp,
                    bottomEnd = 5.dp,
                    bottomStart = 5.dp
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .clip(heroShape)
                        .background(palette.paperSurface)
                        .border(1.dp, palette.paperBorder, heroShape)
                ) {
                    // Concentric orbital arcs on top-right (.world-hero:after)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width - 18.dp.toPx(), 16.dp.toPx())
                        drawCircle(
                            color = Color(0xFF3C4A58).copy(alpha = 0.22f),
                            radius = 74.dp.toPx(),
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawCircle(
                            color = Color(0xFF3C4A58).copy(alpha = 0.08f),
                            radius = 104.dp.toPx(),
                            center = center,
                            style = Stroke(width = 24.dp.toPx())
                        )
                        drawCircle(
                            color = Color(0xFF3C4A58).copy(alpha = 0.05f),
                            radius = 138.dp.toPx(),
                            center = center,
                            style = Stroke(width = 28.dp.toPx())
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 17.dp, vertical = 15.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "LOREMASTER / INDEX NO. 01",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                            color = Color(0xFF59616A)
                        )
                        Text(
                            text = "Make worlds\nthat hold.",
                            style = InstrumentTypeScale.DisplayProjectTitle.copy(
                                fontSize = 29.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "${uiState.projects.size} WORLDS ON THE SHELF",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                            color = Color(0xFF59616A)
                        )
                    }
                }
            }

            // 3. Search Bar (P03)
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search saved worlds by title, genre, or premise...",
                            style = InstrumentTypeScale.BodyUi,
                            color = palette.textMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search projects",
                            tint = palette.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.surface1,
                        unfocusedContainerColor = palette.surface1,
                        focusedBorderColor = palette.accentCopper,
                        unfocusedBorderColor = palette.borderStrong,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_search_input")
                )
            }

            // 4. Active Project Featured Sleeve (P01 / P02)
            if (activeProject != null) {
                item {
                    val totalTokens = remember(activeProject.lorebook.entries) {
                        activeProject.lorebook.entries.sumOf { it.estimateTokens() }
                    }
                    TactileProjectSleeve(
                        isActive = true,
                        spineColor = palette.accentCopper,
                        onClick = onCloseVault,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vault_active_sleeve")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StateSemanticsBadge(
                                    label = "ACTIVE WORLD",
                                    tone = InstrumentBadgeTone.COPPER
                                )
                                StateSemanticsBadge(
                                    label = activeProject.genre.ifBlank { "SPECULATIVE" },
                                    tone = InstrumentBadgeTone.SAGE
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = { editingProject = activeProject },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("vault_edit_active_project")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit project metadata",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.duplicateProject(activeProject.id) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("vault_duplicate_active_project")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Duplicate active project",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = activeProject.name,
                            style = InstrumentTypeScale.SectionHeader,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StateSemanticsBadge(
                                label = "${activeProject.lorebook.entries.size} ENTRIES",
                                tone = InstrumentBadgeTone.MUTED
                            )
                            StateSemanticsBadge(
                                label = "${activeProject.characterCards.size} CARDS",
                                tone = InstrumentBadgeTone.MUTED
                            )
                            StateSemanticsBadge(
                                label = "$totalTokens TOKENS",
                                tone = InstrumentBadgeTone.BRASS
                            )
                        }
                    }
                }
            }

            // 5. Section Cut: YOUR COLLECTION
            item {
                PrototypeSectionCut(label = "YOUR COLLECTION")
            }

            // 6. Topographic `.world-cover` Shelf Cards (01..N)
            itemsIndexed(
                items = filteredProjects,
                key = { _, proj -> proj.id }
            ) { idx, proj ->
                val isCurrent = proj.id == activeProject?.id
                val indexLabel = (idx + 1).toString().padStart(3, '0')
                val entryCount = proj.lorebook.entries.size
                val cardCount = proj.characterCards.size
                val coverBg = coverColors[idx % coverColors.size]
                val coverShape = RoundedCornerShape(
                    topStart = 10.dp,
                    topEnd = 27.dp,
                    bottomEnd = 9.dp,
                    bottomStart = 9.dp
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 186.dp)
                        .clip(coverShape)
                        .background(coverBg)
                        .border(
                            width = if (isCurrent) 2.dp else 1.dp,
                            color = if (isCurrent) palette.accentCopper else Color.White.copy(alpha = 0.14f),
                            shape = coverShape
                        )
                        .clickable {
                            viewModel.selectProject(proj.id)
                            onCloseVault()
                        }
                        .testTag("vault_shelf_row_${proj.id}")
                ) {
                    // Topographic wave lines & orbital circles (`cover(w)` in prototype)
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val waveHeights = listOf(0.75f, 0.83f, 0.92f)
                        waveHeights.forEachIndexed { wIdx, ratio ->
                            val path = Path().apply {
                                moveTo(-20f, h * ratio)
                                quadraticTo(w * 0.25f, h * (ratio - 0.35f), w * 0.52f, h * (ratio - 0.12f))
                                quadraticTo(w * 0.78f, h * (ratio + 0.08f), w + 30f, h * (ratio - 0.45f))
                            }
                            drawPath(
                                path = path,
                                color = Color.White.copy(alpha = 0.24f - wIdx * 0.05f),
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                        }

                        val orbCenter = Offset(w * 0.76f, h * 0.34f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.24f),
                            radius = 44.dp.toPx(),
                            center = orbCenter,
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.12f),
                            radius = 66.dp.toPx(),
                            center = orbCenter,
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.8f),
                            radius = 4.dp.toPx(),
                            center = orbCenter
                        )

                        // Rotated corner frame (.world-corner)
                        rotate(degrees = 38f, pivot = Offset(w, 0f)) {
                            drawRect(
                                color = Color.White.copy(alpha = 0.20f),
                                topLeft = Offset(w - 70.dp.toPx(), -70.dp.toPx()),
                                size = androidx.compose.ui.geometry.Size(140.dp.toPx(), 140.dp.toPx()),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 186.dp)
                            .padding(horizontal = 17.dp, vertical = 15.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top Row: WORLD 00X / GENRE + Edit/Duplicate/Delete controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "WORLD $indexLabel / ${proj.genre.ifBlank { "LOREBOOK" }.uppercase()}",
                                style = InstrumentTypeScale.MonoBadge,
                                color = Color(0xFFF8F5EE).copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        viewModel.selectProject(proj.id)
                                        editingProject = proj
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("vault_edit_${proj.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit ${proj.name}",
                                        tint = Color(0xFFF8F5EE).copy(alpha = 0.8f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.duplicateProject(proj.id) },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("vault_duplicate_${proj.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Duplicate ${proj.name}",
                                        tint = Color(0xFFF8F5EE).copy(alpha = 0.8f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                if (uiState.projects.size > 1) {
                                    IconButton(
                                        onClick = { projectToDelete = proj },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("vault_delete_${proj.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete ${proj.name}",
                                            tint = Color(0xFFFFA49E),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(28.dp))

                        // Bottom Row: Large World Name + Metadata + Circular Open Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = proj.name,
                                    style = InstrumentTypeScale.DisplayProjectTitle.copy(
                                        fontSize = 27.sp,
                                        lineHeight = 29.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFFF8F5EE),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                val entryCountLabel = if (entryCount == 1) "1 entry" else "$entryCount entries"
                                val cardCountLabel = if (cardCount == 1) "1 card" else "$cardCount cards"
                                Text(
                                    text = "$entryCountLabel  ·  $cardCountLabel",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = Color(0xFFF8F5EE).copy(alpha = 0.84f)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(37.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Open ${proj.name}",
                                    tint = Color(0xFFF8F5EE),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 7. Prototype `.project-new` Button ("Begin a new world — Start blank or explore guided creation")
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 66.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surface1.copy(alpha = 0.6f))
                        .border(1.dp, palette.borderStrong, RoundedCornerShape(10.dp))
                        .clickable { showCreateSheet = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("vault_begin_new_world_card"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = palette.accentCopper,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Begin a new world",
                            style = InstrumentTypeScale.BodyUi.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Start blank or explore guided creation",
                            style = InstrumentTypeScale.CaptionLabel,
                            color = palette.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { viewModel.loadGuidedSampleWorld() },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.accentSage.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_load_guided_sample_button")
                ) {
                    Text(
                        text = "Try Guided Sample: Lantern Harbor",
                        style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentSage
                    )
                }
            }

            // 8. Bottom Import / Export & Settings Bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "IMPORT / EXPORT IS IN SETTINGS",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.textMuted
                    )
                    InstrumentActionButton(
                        text = "Manage →",
                        isPrimaryCopper = false,
                        onClick = {
                            onCloseVault()
                            viewModel.setMainTab(MainWorkspaceTab.SETTINGS)
                        },
                        testTag = "vault_manage_settings_button"
                    )
                }
            }
        }
    }

    // Create New Project Modal (Flesh Out My Idea vs Quick Idea Spark vs Blank Archive)
    if (showCreateSheet) {
        var newName by remember { mutableStateOf("") }
        var newGenre by remember { mutableStateOf("Magic Academy / Fantasy") }
        var newDescriptionOrIdea by remember { mutableStateOf("") }
        // 0 = Flesh Out My Idea (Lock Specifics), 1 = Quick Idea Spark, 2 = Blank Archive
        var createMode by remember { mutableStateOf(0) }

        AlertDialog(
            onDismissRequest = { showCreateSheet = false },
            containerColor = palette.bgShell,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Initialize New Universe",
                        style = InstrumentTypeScale.ScreenHeader
                    )
                    Text(
                        text = "Choose how you want to start building your world.",
                        style = InstrumentTypeScale.CaptionMeta,
                        color = palette.textSecondary
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // 3 Clear Creation Mode Cards
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val modeOptions = listOf(
                            Triple(
                                0,
                                "Flesh Out My Idea (Lock My Specifics)",
                                "Preserves every Academy, House, Faction & Character name you write and builds story-tailored pillars around them."
                            ),
                            Triple(
                                1,
                                "Quick Idea Spark (AI Invents Names)",
                                "Enter a short 1–2 sentence hook or vibe and let the AI invent names, factions, and lore."
                            ),
                            Triple(
                                2,
                                "Blank Archive (Start Empty)",
                                "Create a 100% clean slate with 0 entries and build manually at your own pace."
                            )
                        )
                        modeOptions.forEach { (idx, titleText, subText) ->
                            val isSelected = createMode == idx
                            val accent = when (idx) {
                                0 -> palette.eucalyptusReady
                                1 -> palette.accentCopper
                                else -> palette.brassConstant
                            }
                            Surface(
                                color = if (isSelected) accent.copy(alpha = 0.15f) else palette.surface1,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) accent else palette.borderStroke
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { createMode = idx }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = when (idx) {
                                                0 -> Icons.Default.Lock
                                                1 -> Icons.Default.AutoAwesome
                                                else -> Icons.Default.Add
                                            },
                                            contentDescription = null,
                                            tint = if (isSelected) accent else palette.textMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = titleText,
                                            style = InstrumentTypeScale.SubsectionTitle,
                                            color = if (isSelected) palette.textPrimary else palette.textSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = subText,
                                        style = InstrumentTypeScale.CaptionMeta,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Universe / Academy / Story Title") },
                        placeholder = { Text("e.g., Astralith Academy, The Ashen Concordat") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (createMode == 2) {
                        OutlinedTextField(
                            value = newGenre,
                            onValueChange = { newGenre = it },
                            label = { Text("Genre / Classification") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = newDescriptionOrIdea,
                        onValueChange = { newDescriptionOrIdea = it },
                        label = {
                            Text(
                                when (createMode) {
                                    0 -> "Your Idea & Specific Names (Locked Verbatim)"
                                    1 -> "Quick 1–2 Sentence Concept Spark"
                                    else -> "Premise Summary (Optional)"
                                }
                            )
                        },
                        placeholder = {
                            Text(
                                when (createMode) {
                                    0 -> "Paste your idea with any specific names, houses, factions, or rules. The AI will keep every name you write and build story-specific pillars around them..."
                                    1 -> "e.g., A cozy slice-of-life bakery in a seaside town where customers trade secrets for pastries..."
                                    else -> "Optional summary for your blank world..."
                                },
                                style = InstrumentTypeScale.CaptionMeta
                            )
                        },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                InstrumentActionButton(
                    text = when (createMode) {
                        0 -> "Lock Specifics & Open Guided Forge →"
                        1 -> "Spark & Open Guided Forge →"
                        else -> "Create Blank World"
                    },
                    isPrimaryCopper = true,
                    onClick = {
                        when (createMode) {
                            0 -> {
                                viewModel.createUniverseFromIdeaSpark(
                                    worldName = newName.ifBlank { "New Custom World" },
                                    rawIdea = newDescriptionOrIdea.ifBlank { newName },
                                    expansionMode = PremiseExpansionMode.FLESH_OUT_CANON
                                )
                            }
                            1 -> {
                                viewModel.createUniverseFromIdeaSpark(
                                    worldName = newName.ifBlank { "New Spark World" },
                                    rawIdea = newDescriptionOrIdea.ifBlank { newName },
                                    expansionMode = PremiseExpansionMode.IDEA_SPARK
                                )
                            }
                            else -> {
                                viewModel.createBlankUniverse(
                                    name = newName.ifBlank { "Untitled Universe" },
                                    genre = newGenre.ifBlank { "Custom Universe" },
                                    description = newDescriptionOrIdea
                                )
                                viewModel.setMainTab(MainWorkspaceTab.DESK)
                            }
                        }
                        showCreateSheet = false
                        onCloseVault()
                    },
                    testTag = "vault_confirm_create_project"
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreateSheet = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }

    // Edit Project Metadata Modal (P07)
    editingProject?.let { target ->
        var editName by remember(target.id) { mutableStateOf(target.name) }
        var editGenre by remember(target.id) { mutableStateOf(target.genre) }
        var editTone by remember(target.id) { mutableStateOf(target.tone) }
        var editDescription by remember(target.id) { mutableStateOf(target.description) }

        AlertDialog(
            onDismissRequest = { editingProject = null },
            containerColor = palette.bgShell,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = {
                Text(
                    text = "Edit Universe Metadata",
                    style = InstrumentTypeScale.ScreenHeader
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Universe Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editGenre,
                        onValueChange = { editGenre = it },
                        label = { Text("Genre") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editTone,
                        onValueChange = { editTone = it },
                        label = { Text("Tone & Atmosphere") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editDescription,
                        onValueChange = { editDescription = it },
                        label = { Text("Synopsis / Description") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                InstrumentActionButton(
                    text = "Save Metadata",
                    isPrimaryCopper = true,
                    onClick = {
                        viewModel.selectProject(target.id)
                        viewModel.renameActiveProject(
                            newName = editName,
                            newGenre = editGenre,
                            newTone = editTone,
                            newDescription = editDescription
                        )
                        editingProject = null
                    },
                    testTag = "vault_save_metadata_button"
                )
            },
            dismissButton = {
                TextButton(onClick = { editingProject = null }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }

    // Delete Project Confirmation Modal (P06)
    projectToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { projectToDelete = null },
            containerColor = palette.bgShell,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = {
                Text(
                    text = "Delete '${target.name}'?",
                    style = InstrumentTypeScale.ScreenHeader
                )
            },
            text = {
                PorcelainManuscriptSurface(
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        text = "This will permanently remove '${target.name}' (${target.lorebook.entries.size} entries, ${target.characterCards.size} character cards) from local storage.",
                        style = InstrumentTypeScale.BodyUi,
                        color = palette.inkPrimary
                    )
                }
            },
            confirmButton = {
                InstrumentActionButton(
                    text = "Delete Archive",
                    isPrimaryCopper = true,
                    onClick = {
                        viewModel.deleteProject(target.id)
                        projectToDelete = null
                    },
                    testTag = "vault_confirm_delete_button"
                )
            },
            dismissButton = {
                TextButton(onClick = { projectToDelete = null }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}
