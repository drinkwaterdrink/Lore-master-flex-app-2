package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ProjectReviewBase
import com.example.ui.components.InstrumentActionButton
import com.example.ui.components.InstrumentSurfaceCard
import com.example.ui.components.ProposalReviewQueueDialog
import com.example.ui.components.WorldHistoryDialog
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.LoreMasterThemeTokens
import com.example.viewmodel.LoreMasterUiState
import com.example.viewmodel.LoreMasterViewModel
import com.example.viewmodel.MainWorkspaceTab
import com.example.viewmodel.StudioSubMode

/**
 * 02 Workbench — Active Universe Command Desk
 * Strictly aligned with `deskView()` in LoreMaster_Approved_Interactive_Prototype.html
 * and Screen 02 ("02 Workbench") in LoreMaster_Approved_Design_Overview.png:
 * 1. Eyebrow + Page Title + Subtitle (`WORLD / WORKBENCH` -> world short title -> `"Your next move, your call..."`)
 * 2. `.dash-billboard`: 215dp warm gradient plate (`#E7D4B9 -> #EBDDD0 -> #C9D8D0`), corner radius `12dp 10dp 34dp 10dp`,
 *    concentric decorative ring arc on bottom-right, `CURRENT WORLD / 001`, `LIVING CANON`, large grotesk display title,
 *    and frosted `LAST OPENED TODAY` + `LOCAL DRAFT` chips.
 * 3. `.dash-stats`: Unified 3-column counter strip with 1dp vertical dividers (`ENTRIES`, `CARDS`, `REVIEW ITEMS`).
 * 4. `WHERE TO WORK`: 2x2 `.desk-launch` grid (`Codex`, `Create`, `Trace`, `Test lab`) with copper `.glyph` squares and top-right diamond ornament.
 * 5. `NEXT UP`: `.surface` review card (`NEEDS REVIEW`, `AUDIT / XX`, `"Unlinked references detected"`, `"Inspect issues →"`).
 */
@Composable
fun DeskScreen(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    onOpenVault: () -> Unit,
    onOpenExportImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LoreMasterThemeTokens.colors
    val activeProject = uiState.activeProject ?: return
    val entries = activeProject.lorebook.entries
    val cards = activeProject.characterCards
    val issues = uiState.canonIssues
    val issueCountFormatted = issues.size.toString().padStart(2, '0')

    var showEditMetaModal by remember { mutableStateOf(false) }
    var showWorldHistoryDialog by remember { mutableStateOf(false) }
    var showReviewQueueDialog by remember { mutableStateOf(false) }

    val billboardShape = RoundedCornerShape(
        topStart = 12.dp,
        topEnd = 10.dp,
        bottomEnd = 34.dp,
        bottomStart = 10.dp
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgCanvas)
            .padding(horizontal = 19.dp),
        contentPadding = PaddingValues(top = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Emergency Cache Backup Banner (P09) if user wants to inspect/dismiss
        if (uiState.hasEmergencyBackup) {
            item {
                InstrumentSurfaceCard(
                    chamfered = false,
                    accentBorderColor = palette.accentBrass.copy(alpha = 0.5f),
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = null,
                                tint = palette.accentBrass,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "Emergency Session Snapshot Available",
                                    style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Auto-saved local cache ready for instant restore.",
                                    style = InstrumentTypeScale.CaptionLabel,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = viewModel::recoverEmergencyBackup) {
                                Text("Restore", color = palette.accentCopper)
                            }
                            TextButton(onClick = viewModel::dismissEmergencyBackup) {
                                Text("Dismiss", color = palette.textMuted)
                            }
                        }
                    }
                }
            }
        }

        // 1. Prototype Page Header (`WORLD / WORKBENCH`)
        item {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.padding(bottom = 15.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(21.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(palette.accentCopper)
                    )
                    Text(
                        text = "WORLD / WORKBENCH",
                        style = InstrumentTypeScale.MonoBadge.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.0.sp
                        ),
                        color = palette.accentCopper
                    )
                }

                Text(
                    text = activeProject.name,
                    style = InstrumentTypeScale.DisplayProjectTitle.copy(
                        fontSize = 32.sp,
                        lineHeight = 34.sp,
                        letterSpacing = (-1.6).sp
                    ),
                    color = palette.textPrimary
                )

                Text(
                    text = "Your next move, your call. Writing, creating, connecting and testing stay in one world.",
                    style = InstrumentTypeScale.CaptionLabel.copy(
                        fontSize = 12.sp,
                        lineHeight = 19.sp
                    ),
                    color = palette.textSecondary,
                    modifier = Modifier.padding(top = 9.dp, bottom = 20.dp)
                )
            }
        }

        // 2. `.dash-billboard` Warm Porcelain-Sage Hero Plate
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 215.dp)
                    .clip(billboardShape)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFE7D4B9),
                                Color(0xFFEBDDD0),
                                Color(0xFFC9D8D0)
                            )
                        )
                    )
                    .drawBehind {
                        // `.dash-billboard:before` concentric ring ornament at bottom-right
                        val radius = 122.5.dp.toPx()
                        val center = Offset(
                            x = size.width - 61.dp.toPx(),
                            y = size.height + 14.dp.toPx()
                        )
                        drawCircle(
                            color = Color(0x21404F53),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 30.dp.toPx())
                        )
                        drawCircle(
                            color = Color(0x0B404F53),
                            radius = radius + 26.dp.toPx(),
                            center = center,
                            style = Stroke(width = 22.dp.toPx())
                        )
                    }
                    .padding(horizontal = 19.dp, vertical = 18.dp)
                    .testTag("desk_hero_sleeve")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Row: `CURRENT WORLD / 001` & `LIVING CANON`
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CURRENT WORLD / 001",
                            style = InstrumentTypeScale.CaptionLabel.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.6.sp
                            ),
                            color = Color(0xFF293842)
                        )
                        Text(
                            text = "LIVING CANON",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 11.sp),
                            color = Color(0xFF53665F)
                        )
                    }

                    Spacer(modifier = Modifier.height(26.dp))

                    // Large Grotesk Display Title
                    Text(
                        text = activeProject.name,
                        style = InstrumentTypeScale.DisplayProjectTitle.copy(
                            fontSize = 36.sp,
                            lineHeight = 37.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1.9).sp
                        ),
                        color = Color(0xFF293842),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 265.dp)
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // Bottom Row: Frosted Chips + Subtle Utility Icons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xA3FFFFFF))
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "LAST OPENED TODAY",
                                    style = InstrumentTypeScale.MonoBadge.copy(
                                        fontSize = 9.5.sp,
                                        letterSpacing = 0.4.sp
                                    ),
                                    color = Color(0xFF32434B)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xA3FFFFFF))
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "LOCAL DRAFT",
                                    style = InstrumentTypeScale.MonoBadge.copy(
                                        fontSize = 9.5.sp,
                                        letterSpacing = 0.4.sp
                                    ),
                                    color = Color(0xFF32434B)
                                )
                            }
                        }

                        // Compact project utility icons (Edit, Duplicate, Switch Archive, Export/Import)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0x70FFFFFF))
                                    .clickable { showEditMetaModal = true }
                                    .testTag("desk_edit_project_meta"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit project metadata",
                                    tint = Color(0xFF293842),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0x70FFFFFF))
                                    .clickable { viewModel.duplicateProject(activeProject.id) }
                                    .testTag("desk_duplicate_project"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Duplicate project",
                                    tint = Color(0xFF293842),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0x70FFFFFF))
                                    .clickable(onClick = onOpenVault)
                                    .testTag("desk_switch_archive_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = "Switch Archive",
                                    tint = Color(0xFF293842),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0x70FFFFFF))
                                    .clickable(onClick = onOpenExportImport)
                                    .testTag("desk_export_import_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FileDownload,
                                    contentDescription = "Export / Import",
                                    tint = Color(0xFF293842),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. `.dash-stats` Unified 3-Column Counter Strip with 1dp Vertical Dividers
        item {
            Spacer(modifier = Modifier.height(15.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface1)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                    .testTag("desk_metric_strip"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Column 1: ENTRIES
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            viewModel.setStudioSubMode(StudioSubMode.LOREBOOK_ENTRIES)
                            viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                        }
                        .padding(horizontal = 12.dp, vertical = 13.dp)
                ) {
                    Text(
                        text = entries.size.toString(),
                        style = InstrumentTypeScale.MonoMetricLarge.copy(fontSize = 20.sp),
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "ENTRIES",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                        color = palette.textMuted
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(palette.borderSubtle)
                )

                // Column 2: CARDS
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            viewModel.setStudioSubMode(StudioSubMode.CHARACTER_CARDS)
                            viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                        }
                        .padding(horizontal = 12.dp, vertical = 13.dp)
                ) {
                    Text(
                        text = cards.size.toString(),
                        style = InstrumentTypeScale.MonoMetricLarge.copy(fontSize = 20.sp),
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "CARDS",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                        color = palette.textMuted
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(palette.borderSubtle)
                )

                // Column 3: REVIEW ITEMS
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.setMainTab(MainWorkspaceTab.CANON_GRAPH) }
                        .padding(horizontal = 12.dp, vertical = 13.dp)
                ) {
                    Text(
                        text = issueCountFormatted,
                        style = InstrumentTypeScale.MonoMetricLarge.copy(fontSize = 20.sp),
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "REVIEW ITEMS",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                        color = palette.textMuted
                    )
                }
            }
        }

        // 4. `WHERE TO WORK` 2x2 `.desk-launch` Grid
        item {
            PrototypeSectionCut(label = "WHERE TO WORK")

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DeskLaunchButton(
                        title = "Codex",
                        subtitle = "Browse & edit lore",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        onClick = { viewModel.setMainTab(MainWorkspaceTab.STUDIO) },
                        testTag = "desk_quick_codex",
                        modifier = Modifier.weight(1f)
                    )
                    DeskLaunchButton(
                        title = "Create",
                        subtitle = "Generate or write",
                        icon = Icons.Default.Add,
                        onClick = { viewModel.setMainTab(MainWorkspaceTab.CREATE) },
                        testTag = "desk_quick_create",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DeskLaunchButton(
                        title = "Trace",
                        subtitle = "Connections & repairs",
                        icon = Icons.Default.Hub,
                        onClick = { viewModel.setMainTab(MainWorkspaceTab.CANON_GRAPH) },
                        testTag = "desk_quick_trace",
                        modifier = Modifier.weight(1f)
                    )
                    DeskLaunchButton(
                        title = "Test lab",
                        subtitle = "Activation & context",
                        icon = Icons.Default.Science,
                        onClick = { viewModel.setMainTab(MainWorkspaceTab.SIMULATOR) },
                        testTag = "desk_quick_test_lab",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. `NEXT UP` Review Card (`deskView()` exact structure)
        item {
            PrototypeSectionCut(label = "NEXT UP")

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(palette.surface1)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(13.dp))
                    .clickable { viewModel.setMainTab(MainWorkspaceTab.CANON_GRAPH) }
                    .padding(15.dp)
                    .testTag("desk_canon_health_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // `.chip.hot`
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (issues.isNotEmpty()) palette.accentCopperSoft else palette.accentSageSoft
                            )
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (issues.isNotEmpty()) "NEEDS REVIEW" else "CANON NOMINAL",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                            color = if (issues.isNotEmpty()) palette.accentCopper else palette.accentSage
                        )
                    }

                    Text(
                        text = "AUDIT / $issueCountFormatted",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                        color = palette.textMuted
                    )
                }

                Spacer(modifier = Modifier.height(11.dp))
                Text(
                    text = if (issues.isNotEmpty()) {
                        "Unlinked references detected"
                    } else {
                        "Canon & trigger links verified"
                    },
                    style = InstrumentTypeScale.SectionTitle.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    ),
                    color = palette.textPrimary
                )

                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = "Inspect mention chains and recursion warnings before applying any changes.",
                    style = InstrumentTypeScale.CaptionLabel.copy(fontSize = 12.sp, lineHeight = 18.sp),
                    color = palette.textSecondary
                )

                Spacer(modifier = Modifier.height(13.dp))

                // `.btn.small`
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surface2)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
                        .clickable { viewModel.setMainTab(MainWorkspaceTab.CANON_GRAPH) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Inspect issues",
                        style = InstrumentTypeScale.CaptionLabel.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = palette.textPrimary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        if (entries.isNotEmpty()) {
            item {
                PrototypeSectionCut(label = "WORLD OVERVIEW")

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(palette.surface1)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(13.dp))
                        .clickable { viewModel.buildLocalWorldOverview() }
                        .padding(15.dp)
                        .testTag("desk_world_overview_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.accentSageSoft)
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "DRAFT OVERVIEW",
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                                color = palette.accentSage
                            )
                        }
                        Text(
                            text = "${entries.size} ENTRIES",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                            color = palette.textMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Draft World Overview from this book",
                        style = InstrumentTypeScale.SectionTitle.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp
                        ),
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Extract cited premise, rules, Story Pillars, and open questions before expanding in Forge.",
                        style = InstrumentTypeScale.CaptionLabel.copy(fontSize = 12.sp, lineHeight = 18.sp),
                        color = palette.textSecondary
                    )
                }
            }
        }

        // 7. `REVIEW QUEUE` Unified Proposal Queue Card
        item {
            PrototypeSectionCut(label = "REVIEW QUEUE")
            val pendingQ = uiState.proposalQueue.count { it.status == com.example.model.ProposalQueueStatus.PENDING }
            val acceptedQ = uiState.proposalQueue.count { it.status == com.example.model.ProposalQueueStatus.ACCEPTED }
            val conflictQ = uiState.proposalQueue.count {
                it.status == com.example.model.ProposalQueueStatus.CONFLICT || it.status == com.example.model.ProposalQueueStatus.FAILED
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(palette.surface1)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(13.dp))
                    .clickable {
                        if (uiState.proposalQueue.isEmpty()) viewModel.syncActiveProposalsIntoQueue()
                        showReviewQueueDialog = true
                    }
                    .padding(15.dp)
                    .testTag("desk_review_queue_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (conflictQ > 0) palette.dangerSoft else palette.accentCopperSoft)
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (conflictQ > 0) "$conflictQ CONFLICTS" else "BATCH REVIEW",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                            color = if (conflictQ > 0) palette.semanticDanger else palette.accentCopper
                        )
                    }
                    Text(
                        text = "$pendingQ PENDING · $acceptedQ READY",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                        color = palette.textMuted
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Unified Proposal Review Queue",
                    style = InstrumentTypeScale.SectionTitle.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    ),
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Review Audit, Forge, Canon Expander, and Chat-to-Delta proposals side by side with conflict guards.",
                    style = InstrumentTypeScale.CaptionLabel.copy(fontSize = 12.sp, lineHeight = 18.sp),
                    color = palette.textSecondary
                )
            }
        }

        // 8. `WORLD HISTORY` Durable Checkpoints Card
        item {
            PrototypeSectionCut(label = "WORLD HISTORY")

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(palette.surface1)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(13.dp))
                    .clickable { showWorldHistoryDialog = true }
                    .padding(15.dp)
                    .testTag("desk_world_history_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.accentBrassSoft)
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "CHECKPOINTS",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                            color = palette.accentBrass
                        )
                    }
                    Text(
                        text = "${uiState.worldCheckpoints.size} SAVED",
                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.sp),
                        color = palette.textMuted
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = uiState.worldCheckpoints.firstOrNull()?.label ?: "Save snapshots & restore revisions",
                    style = InstrumentTypeScale.SectionTitle.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    ),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Compare changes since any saved checkpoint, restore a revision, or fork as a copy.",
                    style = InstrumentTypeScale.CaptionLabel.copy(fontSize = 12.sp, lineHeight = 18.sp),
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { viewModel.createManualWorldCheckpoint() }) {
                        Text("Save Snapshot", color = palette.accentCopper, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { showWorldHistoryDialog = true }) {
                        Text("Browse History →", color = palette.textPrimary)
                    }
                }
            }
        }
    }

    if (showWorldHistoryDialog) {
        WorldHistoryDialog(
            currentProject = activeProject,
            checkpoints = uiState.worldCheckpoints,
            onDismiss = { showWorldHistoryDialog = false },
            onCreateCheckpoint = { label -> viewModel.createManualWorldCheckpoint(label) },
            onRestoreRevision = { id -> viewModel.restoreWorldCheckpointAsRevision(id) },
            onRestoreAsCopy = { id -> viewModel.restoreWorldCheckpointAsCopy(id) },
            onRestoreSingleEntry = { cpId, uid -> viewModel.restoreSingleEntryFromCheckpoint(cpId, uid) },
            onDeleteCheckpoint = { id -> viewModel.deleteWorldCheckpoint(id) }
        )
    }

    if (showReviewQueueDialog) {
        ProposalReviewQueueDialog(
            items = uiState.proposalQueue,
            onDismiss = { showReviewQueueDialog = false },
            onSync = viewModel::syncActiveProposalsIntoQueue,
            onSetStatus = viewModel::setProposalQueueItemStatus,
            onRebaseConflict = viewModel::rebaseConflictedQueueItem,
            onApplyAccepted = viewModel::applyAcceptedQueuedProposals,
            onClearFinished = viewModel::clearFinishedQueueItems
        )
    }

    val overviewDraft = uiState.worldOverviewDraft
    if (overviewDraft != null) {
        var editPremise by remember(overviewDraft) { mutableStateOf(overviewDraft.premise) }
        var editTone by remember(overviewDraft) { mutableStateOf(overviewDraft.tone) }
        var editRules by remember(overviewDraft) { mutableStateOf(overviewDraft.hardRules) }
        var approval by remember(overviewDraft) { mutableStateOf(overviewDraft.defaultApproval()) }
        var applying by remember { mutableStateOf(false) }

        val editedDraft = overviewDraft.copy(
            premise = editPremise,
            tone = editTone,
            hardRules = editRules
        )

        AlertDialog(
            onDismissRequest = { if (!applying) viewModel.dismissWorldOverviewDraft() },
            containerColor = palette.surface1,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Draft World Overview") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Reviewed ${overviewDraft.reviewedEntryCount}/${overviewDraft.totalEntryCount} entries · ${overviewDraft.sourceLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (uiState.isDraftingWorldOverview) {
                            TextButton(onClick = viewModel::cancelWorldOverviewAi) {
                                Text("Stop AI")
                            }
                        } else {
                            TextButton(
                                enabled = !applying,
                                onClick = viewModel::reconcileWorldOverviewWithAi
                            ) {
                                Text("Enhance with AI")
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(
                            checked = approval.includePremise,
                            onCheckedChange = { approval = approval.copy(includePremise = it) }
                        )
                        OutlinedTextField(
                            value = editPremise,
                            onValueChange = { editPremise = it },
                            label = { Text("Premise") },
                            minLines = 2,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(
                            checked = approval.includeTone,
                            onCheckedChange = { approval = approval.copy(includeTone = it) }
                        )
                        OutlinedTextField(
                            value = editTone,
                            onValueChange = { editTone = it },
                            label = { Text("Tone") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(
                            checked = approval.includeHardRules,
                            onCheckedChange = { approval = approval.copy(includeHardRules = it) }
                        )
                        OutlinedTextField(
                            value = editRules,
                            onValueChange = { editRules = it },
                            label = { Text("Hard rules") },
                            minLines = 2,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (overviewDraft.pillars.isNotEmpty()) {
                        Text(
                            "Story Pillars (${approval.approvedPillarIds.size}/${overviewDraft.pillars.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary
                        )
                        overviewDraft.pillars.forEach { pillar ->
                            val checked = pillar.id in approval.approvedPillarIds
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val next = if (checked) approval.approvedPillarIds - pillar.id else approval.approvedPillarIds + pillar.id
                                        approval = approval.copy(approvedPillarIds = next)
                                    }
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        val next = if (isChecked) approval.approvedPillarIds + pillar.id else approval.approvedPillarIds - pillar.id
                                        approval = approval.copy(approvedPillarIds = next)
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pillar.title, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                                    Text(pillar.content.take(140), style = MaterialTheme.typography.bodySmall)
                                    if (pillar.citations.isNotEmpty()) {
                                        Text(
                                            "Sources: ${pillar.citations.joinToString { "#${it.entryUid}" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accentSage
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (overviewDraft.unresolvedQuestions.isNotEmpty()) {
                        Text(
                            "Unresolved questions (never promoted to locked canon)",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary
                        )
                        overviewDraft.unresolvedQuestions.forEach { q ->
                            Text("• $q", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    if (overviewDraft.baseRevision != activeProject.revision) {
                        Text(
                            "This world changed since analysis. Rebuild overview before applying.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.accentCopper
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        enabled = !applying && overviewDraft.baseRevision == activeProject.revision,
                        onClick = {
                            applying = true
                            viewModel.applyWorldOverviewDraft(
                                base = ProjectReviewBase(overviewDraft.worldId, overviewDraft.baseRevision),
                                draft = editedDraft,
                                approval = approval,
                                openForgeAfter = false
                            ) { applying = false }
                        }
                    ) { Text("Apply") }
                    TextButton(
                        enabled = !applying && overviewDraft.baseRevision == activeProject.revision,
                        onClick = {
                            applying = true
                            viewModel.applyWorldOverviewDraft(
                                base = ProjectReviewBase(overviewDraft.worldId, overviewDraft.baseRevision),
                                draft = editedDraft,
                                approval = approval,
                                openForgeAfter = true
                            ) { applying = false }
                        }
                    ) { Text("Apply & Forge") }
                }
            },
            dismissButton = {
                TextButton(enabled = !applying, onClick = viewModel::dismissWorldOverviewDraft) {
                    Text("Close")
                }
            }
        )
    }

    // Edit Project Metadata Modal (P07)
    if (showEditMetaModal) {
        var editName by remember(activeProject.id) { mutableStateOf(activeProject.name) }
        var editGenre by remember(activeProject.id) { mutableStateOf(activeProject.genre) }
        var editTone by remember(activeProject.id) { mutableStateOf(activeProject.tone) }
        var editDescription by remember(activeProject.id) { mutableStateOf(activeProject.description) }

        AlertDialog(
            onDismissRequest = { showEditMetaModal = false },
            containerColor = palette.surface1,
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
                        viewModel.renameActiveProject(
                            newName = editName,
                            newGenre = editGenre,
                            newTone = editTone,
                            newDescription = editDescription
                        )
                        showEditMetaModal = false
                    },
                    testTag = "desk_save_metadata_button"
                )
            },
            dismissButton = {
                TextButton(onClick = { showEditMetaModal = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}

/**
 * `.desk-button` from `deskView()` in LoreMaster_Approved_Interactive_Prototype.html
 * - `.glyph`: 38dp x 38dp box (`#2A3040`) with copper icon (`#EE9578`)
 * - `.desk-button:before`: 45dp x 45dp rotated square ornament (`rotate(28deg)`) at `right: -18dp, top: -18dp`
 * - Bold 13sp title + 10sp subtitle
 */
@Composable
private fun DeskLaunchButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = LoreMasterThemeTokens.colors
    val cardShape = RoundedCornerShape(12.dp)
    val ornamentColor = palette.borderSubtle

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 133.dp)
            .clip(cardShape)
            .background(palette.surface1)
            .border(1.dp, palette.borderSubtle, cardShape)
            .drawBehind {
                val sq = 45.dp.toPx()
                val cx = size.width + 18.dp.toPx() - sq / 2f
                val cy = -18.dp.toPx() + sq / 2f
                rotate(degrees = 28f, pivot = Offset(cx, cy)) {
                    drawRect(
                        color = ornamentColor,
                        topLeft = Offset(cx - sq / 2f, cy - sq / 2f),
                        size = Size(sq, sq),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 17.dp)
            .testTag(testTag),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.surface2),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accentCopper,
                modifier = Modifier.size(19.dp)
            )
        }

        Column(modifier = Modifier.padding(top = 11.dp)) {
            Text(
                text = title,
                style = InstrumentTypeScale.SectionTitle.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = subtitle,
                style = InstrumentTypeScale.CaptionLabel.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 15.sp
                ),
                color = palette.textSecondary
            )
        }
    }
}
