package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.NamingTaxonomyStyle
import com.example.model.TargetPlatform
import com.example.ui.theme.AmberWarning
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.LoreMasterUiState
import com.example.viewmodel.LoreMasterViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreationWizardDialog(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    onDismiss: () -> Unit
) {
    val config = uiState.creationWizardConfig
    val activeProject = uiState.activeProject
    val existingEntries = activeProject?.lorebook?.entries?.filterNot { it.isSectionDivider() }.orEmpty()
    val sampleEntry = existingEntries.firstOrNull()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            color = ObsidianElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, IrisPrimary.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .padding(vertical = 8.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // =========================================================
                // PINNED TOP HEADER BAR (Never scrolls out of view!)
                // =========================================================
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianCard)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = IrisPrimary.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, IrisLight.copy(alpha = 0.5f)),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Tune, contentDescription = null, tint = IrisLight, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Lorebook Wizard & Bulk Organizer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Apply naming taxonomy & rules to '${activeProject?.name ?: "World"}' (${existingEntries.size} entries) or synthesize new",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("wizard_top_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close Wizard", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Close", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                }

                HorizontalDivider(color = ObsidianBorder)

                // =========================================================
                // SCROLLABLE MIDDLE BODY
                // =========================================================
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // ==========================================
                    // 1. NAMING & VISUAL ORGANIZATION (RETRO-APPLICABLE TO EXISTING LOREBOOKS!)
                    // ==========================================
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, IrisLight.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "NAMING & VISUAL ORGANIZATION",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = IrisLight
                                    )
                                    Text(
                                        text = "Works on both already-created lorebooks and new AI generations",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                            }

                            // Live Before -> After Preview Banner for Current Lorebook
                            if (sampleEntry != null) {
                                val previewAfter = sampleEntry.formatTitleWithTaxonomy(
                                    enableSmartNaming = config.enableSmartNaming,
                                    style = config.namingStyle
                                )
                                Surface(
                                    color = ObsidianAbyss,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, LuminaCyan.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "LIVE PREVIEW ON '${activeProject?.name?.uppercase() ?: "CURRENT LOREBOOK"}':",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LuminaCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Current: ${sampleEntry.comment}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Formatted: $previewAfter",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = EmeraldSuccess,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // 1. [Master Toggle] Enable Smart Category Naming
                            WizardToggleCard(
                                title = "Enable Smart Category Naming",
                                description = if (config.enableSmartNaming) {
                                    "ON: Formats titles with 8-Category Taxonomy ([SYS], [STATE], [NPC], [LOC], [FAC], [ITEM], [LORE], [EVT]), Entity-First clustering, and '>' location breadcrumbs."
                                } else {
                                    "OFF: Uses clean, natural proper-noun titles (e.g., 'John Doe', 'Area 51', 'The Iron Syndicate') without category prefixes."
                                },
                                checked = config.enableSmartNaming,
                                onCheckedChange = { checked ->
                                    viewModel.updateCreationWizardConfig { it.copy(enableSmartNaming = checked) }
                                }
                            ) {
                                // 2. [Sub-Selector] Naming Style Selector (only visible when enableSmartNaming is ON)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Naming Style Format:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LuminaCyan
                                    )
                                    NamingTaxonomyStyle.entries.forEach { style ->
                                        val isSelected = config.namingStyle == style
                                        Surface(
                                            color = if (isSelected) IrisPrimary.copy(alpha = 0.24f) else ObsidianAbyss,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, if (isSelected) IrisLight else ObsidianBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    viewModel.updateCreationWizardConfig { it.copy(namingStyle = style) }
                                                }
                                                .testTag("wizard_naming_style_${style.name.lowercase()}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = style.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isSelected) IrisLight else TextPrimary,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                                Text(
                                                    text = style.example,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                    color = if (isSelected) LuminaCyan else TextMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. [Sub-Toggle] Auto-Insert Visual Folder Dividers
                            WizardToggleCard(
                                title = "Auto-Insert Visual Folder Dividers",
                                description = "Inserts 5 disabled, 0-token blank divider entries (═══ 01. SYSTEMS & RULES ═══, ═══ 02. CAST & NPCS ═══, etc.) with tiered order values (100, 80, 60, 40, 20)",
                                checked = config.insertSectionHeaders,
                                onCheckedChange = { checked ->
                                    viewModel.updateCreationWizardConfig { it.copy(insertSectionHeaders = checked) }
                                }
                            )

                            // 4. [UI View Toggle] Color-Coded Card View
                            WizardToggleCard(
                                title = "Color-Coded Card View",
                                description = if (config.enableColorCards) {
                                    "ON: Renders entries using the rich Color-Coded Entry Card Component (category color borders, keyword pills, token badges & Category Filter Bar)."
                                } else {
                                    "OFF: Renders entries in a classic, neutral, compact rows/table layout without color accents."
                                },
                                checked = config.enableColorCards,
                                onCheckedChange = { checked ->
                                    viewModel.toggleColorCards(checked)
                                }
                            )

                            // 5. Auto-Contextualization ([Entity: Name]) Explainer & Toggle
                            WizardToggleCard(
                                title = "Auto-Contextualize Entries ([Entity: Name])",
                                description = "Automatically prepends '----' and '[Entity: Name (Category)]' to entries whose content doesn't explicitly state their own subject name.",
                                checked = config.enableTokenDiet,
                                onCheckedChange = { checked ->
                                    viewModel.updateCreationWizardConfig { it.copy(enableTokenDiet = checked) }
                                }
                            ) {
                                Surface(
                                    color = ObsidianAbyss,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, LuminaGold.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "💡 What Does Auto-Contextualization Do?",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LuminaGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "In SillyTavern & Lumiverse, an entry's Title (comment) is ONLY visible to you in the editor — it is NEVER sent to the AI when triggered! Only the entry's Content is injected into the prompt.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = "If an entry's content says \"She wears a brass signet ring and commands the Harbor Guard...\" without naming who \"She\" is, the AI receives an anonymous paragraph. Auto-Contextualization checks if the entity name is already in the content, and if missing, adds a compact header:",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMuted
                                        )
                                        Text(
                                            text = "----\n[Entity: Captain Vaelen (NPC)]\nShe wears a brass signet ring and commands the Harbor Guard...",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = EmeraldSuccess
                                        )
                                    }
                                }
                            }

                            // Safe Bulk Quick-Actions (moved here from Codex toolbar to prevent accidental 1-tap triggers)
                            Text(
                                text = "Targeted Bulk Actions for '${activeProject?.name ?: "Current Lorebook"}':",
                                style = MaterialTheme.typography.labelSmall,
                                color = LuminaCyan,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.batchFormatAllEntryTitles(config.enableSmartNaming, config.namingStyle) },
                                    border = BorderStroke(1.dp, IrisLight.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("wizard_format_titles_only_button")
                                ) {
                                    Text("🏷️ Reformat Titles Only", style = MaterialTheme.typography.labelSmall, color = IrisLight)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.autoContextualizeAllAnonymousEntries() },
                                    border = BorderStroke(1.dp, LuminaGold.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("wizard_auto_contextualize_only_button")
                                ) {
                                    Text("🛡️ Auto-Contextualize Missing Headers", style = MaterialTheme.typography.labelSmall, color = LuminaGold)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.insertSectionHeaderDividers() },
                                    border = BorderStroke(1.dp, LuminaCyan.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("wizard_insert_folder_dividers_button")
                                ) {
                                    Text("📁 + Insert 5 Folder Dividers (0t)", style = MaterialTheme.typography.labelSmall, color = LuminaCyan)
                                }
                            }

                            // Inline Quick-Apply Button right inside Naming & Visual Organization
                            Button(
                                onClick = { viewModel.applyWizardOptionsToExistingLorebook(closeWizardAfter = true) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("apply_naming_to_existing_inline_button")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ObsidianAbyss, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Apply All Selected Wizard Options to '${activeProject?.name ?: "Lorebook"}' (${existingEntries.size} Entries)",
                                    fontWeight = FontWeight.Bold,
                                    color = ObsidianAbyss
                                )
                            }
                        }
                    }

                    // ==========================================
                    // 2. COLLAPSIBLE ADVANCED MECHANICS & ARCHITECTURE
                    // ==========================================
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (config.hasActiveAdvancedModules()) LuminaCyan.copy(alpha = 0.5f) else ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.updateCreationWizardConfig { it.copy(showAdvancedPanel = !it.showAdvancedPanel) }
                                    }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "ADVANCED MECHANICS & ARCHITECTURE",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = LuminaCyan
                                    )
                                    if (config.hasActiveAdvancedModules()) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            color = LuminaCyan.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(4.dp),
                                            border = BorderStroke(1.dp, LuminaCyan.copy(alpha = 0.4f))
                                        ) {
                                            Text(
                                                text = "Active",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LuminaCyan,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.updateCreationWizardConfig { it.copy(showAdvancedPanel = !it.showAdvancedPanel) }
                                    }
                                ) {
                                    Icon(
                                        if (config.showAdvancedPanel) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "Toggle advanced panel",
                                        tint = LuminaCyan
                                    )
                                }
                            }

                            Text(
                                text = if (config.showAdvancedPanel) {
                                    "Toggle modular mechanics. Click 'Apply to Existing' below to retro-apply dividers, timers & token diet to your current lorebook, or 'AI Synthesize' to generate new entries."
                                } else {
                                    "Tap to expand 3-Book Split, 3-Part NPC Splitter, Inclusion Groups, Temporal Timers & Macros."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )

                            AnimatedVisibility(visible = config.showAdvancedPanel) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    // Toggle 1: 3-Book "Dream Weaver" Split
                                    WizardToggleCard(
                                        title = "1. 3-Book 'Dream Weaver' Split",
                                        description = "Categorizes entries into 3 modular sections using 0-token dividers (=== BOOK I: WORLD RULES ===, === BOOK II: ATLAS ===, === BOOK III: CAST ===)",
                                        checked = config.enableThreeBookSplit,
                                        onCheckedChange = { checked ->
                                            viewModel.updateCreationWizardConfig { it.copy(enableThreeBookSplit = checked) }
                                        }
                                    )

                                    // Toggle 2: 3-Part NPC Splitter
                                    WizardToggleCard(
                                        title = "2. 3-Part NPC Splitter",
                                        description = "Splits major NPCs into 3 distinct entries: Identity (~50t, Name trigger), Presence (~250t with action triggers + sticky: 3), and Secrets / Deep Lore (selectiveLogic: 2 AND ANY)",
                                        checked = config.enableNpcSplit,
                                        onCheckedChange = { checked ->
                                            viewModel.updateCreationWizardConfig { it.copy(enableNpcSplit = checked) }
                                        }
                                    )

                                    // Toggle 3: Inclusion Groups & State Machines
                                    WizardToggleCard(
                                        title = "3. Inclusion Groups & State Machines",
                                        description = "Enables mutually exclusive state overrides, location-lock bypass, and weighted encounter distributions",
                                        checked = config.enableInclusionGroups,
                                        onCheckedChange = { checked ->
                                            viewModel.updateCreationWizardConfig { it.copy(enableInclusionGroups = checked) }
                                        }
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, top = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            SubOptionCheckbox(
                                                label = "Transformation / State Override (higher order + group_override)",
                                                checked = config.enableStateOverrides,
                                                onCheckedChange = { chk ->
                                                    viewModel.updateCreationWizardConfig { it.copy(enableStateOverrides = chk) }
                                                }
                                            )
                                            SubOptionCheckbox(
                                                label = "Location-Lock Bypass (duplicate entry for traveling NPCs)",
                                                checked = config.enableLocationLockBypass,
                                                onCheckedChange = { chk ->
                                                    viewModel.updateCreationWizardConfig { it.copy(enableLocationLockBypass = chk) }
                                                }
                                            )
                                            SubOptionCheckbox(
                                                label = "Weighted Random Encounters (group_weight values 50, 30, 20)",
                                                checked = config.enableWeightedRandom,
                                                onCheckedChange = { chk ->
                                                    viewModel.updateCreationWizardConfig { it.copy(enableWeightedRandom = chk) }
                                                }
                                            )
                                        }
                                    }

                                    // Toggle 4: Temporal State Timers
                                    WizardToggleCard(
                                        title = "4. Temporal State Timers",
                                        description = "Assigns sticky persistence (scenes/combat), anti-spam cooldown, and platform-aware delay (ST: message count; Lumiverse: sustained theme filter)",
                                        checked = config.enableTemporalTimers,
                                        onCheckedChange = { checked ->
                                            viewModel.updateCreationWizardConfig { it.copy(enableTemporalTimers = checked) }
                                        }
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, top = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Presence Sticky: ${config.defaultPresenceSticky} turns", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                                Slider(
                                                    value = config.defaultPresenceSticky.toFloat(),
                                                    onValueChange = { v ->
                                                        viewModel.updateCreationWizardConfig { it.copy(defaultPresenceSticky = v.toInt()) }
                                                    },
                                                    valueRange = 1f..6f,
                                                    steps = 4,
                                                    colors = SliderDefaults.colors(thumbColor = IrisLight, activeTrackColor = IrisPrimary),
                                                    modifier = Modifier.width(160.dp)
                                                )
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Combat/Scene Sticky: ${config.defaultCombatSticky} turns", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                                Slider(
                                                    value = config.defaultCombatSticky.toFloat(),
                                                    onValueChange = { v ->
                                                        viewModel.updateCreationWizardConfig { it.copy(defaultCombatSticky = v.toInt()) }
                                                    },
                                                    valueRange = 4f..15f,
                                                    steps = 10,
                                                    colors = SliderDefaults.colors(thumbColor = AmberWarning, activeTrackColor = AmberWarning),
                                                    modifier = Modifier.width(160.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Toggle 5: Dynamic Macros & Variable Scripting
                                    WizardToggleCard(
                                        title = "5. Dynamic Macros & Variable Scripting",
                                        description = "Embeds dynamic logic (${if (config.targetPlatform == TargetPlatform.SILLYTAVERN_V2_V3) "{{setvar}}, {{getvar}}, {{pick}}" else "{{@var}}, {{if}}, {{roll::1d20}}"}) and tracks variables in the Registry",
                                        checked = config.enableMacros,
                                        onCheckedChange = { checked ->
                                            viewModel.updateCreationWizardConfig { it.copy(enableMacros = checked) }
                                        }
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, top = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text("Active Variable Registry:", style = MaterialTheme.typography.labelSmall, color = LuminaGold)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                config.macroVariables.forEach { variable ->
                                                    Surface(
                                                        color = ObsidianAbyss,
                                                        shape = RoundedCornerShape(6.dp),
                                                        border = BorderStroke(1.dp, LuminaGold.copy(alpha = 0.4f))
                                                    ) {
                                                        Text(
                                                            text = "@$variable",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                            color = LuminaGold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Toggle 6: Advanced Routing (Lumiverse Only)
                                    if (config.targetPlatform != TargetPlatform.SILLYTAVERN_V2_V3) {
                                        WizardToggleCard(
                                            title = "6. Advanced Routing & Scan Exclusions",
                                            description = "Enables export to Named Outlets ({{outlet::name}}), excludes greeting bloat (exclude_greeting: true), and blocks child recursion via <wi-exclude>",
                                            checked = config.enableLumiverseRouting,
                                            onCheckedChange = { checked ->
                                                viewModel.updateCreationWizardConfig { it.copy(enableLumiverseRouting = checked) }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ==========================================
                    // 3. AI SYNTHESIS FROM RAW NOTES (FOR GENERATING NEW ENTRIES)
                    // ==========================================
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "AI SYNTHESIS FROM RAW NOTES (GENERATE NEW ENTRIES)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = IrisLight
                            )

                            // Target Platform Selector
                            Text("Target Platform:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                TargetPlatform.entries.forEach { platform ->
                                    val selected = config.targetPlatform == platform
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            viewModel.updateCreationWizardConfig { it.copy(targetPlatform = platform) }
                                        },
                                        label = { Text(platform.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = IrisPrimary.copy(alpha = 0.28f),
                                            selectedLabelColor = IrisLight,
                                            containerColor = ObsidianElevated,
                                            labelColor = TextMuted
                                        ),
                                        border = BorderStroke(1.dp, if (selected) IrisLight else ObsidianBorder),
                                        modifier = Modifier.testTag("target_platform_${platform.name.lowercase()}")
                                    )
                                }
                            }
                            Text(
                                text = config.targetPlatform.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )

                            // Source Input Textarea
                            OutlinedTextField(
                                value = config.sourceText,
                                onValueChange = { newText ->
                                    viewModel.updateCreationWizardConfig { it.copy(sourceText = newText) }
                                },
                                label = { Text("Raw World Notes / Character Bio / RP Transcript (Optional if applying to existing)") },
                                placeholder = { Text("Paste Markdown notes, world lore, dialogue excerpts, or key concept notes...") },
                                minLines = 3,
                                maxLines = 7,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = IrisLight,
                                    unfocusedBorderColor = ObsidianBorder,
                                    focusedContainerColor = ObsidianAbyss,
                                    unfocusedContainerColor = ObsidianAbyss
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_source_input")
                            )

                            // Token Diet / Bloat Compressor
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.updateCreationWizardConfig { it.copy(enableTokenDiet = !it.enableTokenDiet) }
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = config.enableTokenDiet,
                                    onCheckedChange = { chk ->
                                        viewModel.updateCreationWizardConfig { it.copy(enableTokenDiet = chk) }
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = EmeraldSuccess)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Token Diet / Bloat Compressor & [Entity] Header Guard",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Enforces strict '----' boundary lines and injects [Entity: Name (Category)] headers so entries are never anonymous",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = ObsidianBorder)

                // =========================================================
                // PINNED STICKY BOTTOM ACTION BAR (Always visible!)
                // =========================================================
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianCard)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("wizard_bottom_close_button")
                    ) {
                        Text("Close", color = TextSecondary)
                    }

                    // Primary Action 1: Retro-apply options to ALREADY-CREATED Lorebook
                    Button(
                        onClick = { viewModel.applyWizardOptionsToExistingLorebook(closeWizardAfter = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = LuminaCyan),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wizard_apply_existing_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ObsidianAbyss, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Apply to Existing (${existingEntries.size})",
                            fontWeight = FontWeight.Bold,
                            color = ObsidianAbyss,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Primary Action 2: Synthesize New Entries via AI
                    Button(
                        onClick = viewModel::runCreationWizard,
                        colors = ButtonDefaults.buttonColors(containerColor = IrisPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wizard_generate_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ObsidianAbyss, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "AI Synthesize New",
                            fontWeight = FontWeight.Bold,
                            color = ObsidianAbyss,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardToggleCard(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subContent: @Composable (() -> Unit)? = null
) {
    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (checked) IrisLight.copy(alpha = 0.5f) else ObsidianBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = if (checked) IrisLight else TextPrimary)
                    Text(description, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianAbyss,
                        checkedTrackColor = IrisLight,
                        uncheckedThumbColor = TextMuted,
                        uncheckedTrackColor = ObsidianCard
                    )
                )
            }
            if (checked && subContent != null) {
                Spacer(modifier = Modifier.height(6.dp))
                subContent()
            }
        }
    }
}

@Composable
private fun SubOptionCheckbox(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = IrisLight)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
