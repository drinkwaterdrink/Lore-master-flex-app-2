package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.Color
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.data.ExportValidationReport
import com.example.model.AiProviderType
import com.example.model.ArchitectActionType
import com.example.model.ArchitectProposal
import com.example.model.ConnectionProfile
import com.example.model.DeltaUpdateType
import com.example.ui.components.ArcaneSectionCard
import com.example.ui.components.EntityTypeBadge
import com.example.ui.components.InstrumentSectionHeader
import com.example.ui.components.InstrumentSurfaceCard
import com.example.ui.components.PorcelainManuscriptCard
import com.example.ui.components.TokenMeterChip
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
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoseError
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.LoreMasterUiState
import com.example.viewmodel.LoreMasterViewModel

/**
 * PRD §8: Existing Lorebook Canon Profile & Gap Expander Screen.
 * Extracts the world's Canon Profile (tone, naming style, formatting pattern, rules, factions,
 * structural gaps) and generates canon-constrained expansion entries with Grounding Score % badges.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CanonExpanderScreen(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    modifier: Modifier = Modifier
) {
    val activeProject = uiState.activeProject ?: return
    val profile = uiState.canonProfile
    val palette = LoreMasterThemeTokens.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Prototype Station Header: CREATE / EXPAND ("Find what's missing.")
        PrototypeSectionCut(
            kicker = "CREATE / EXPAND",
            title = "Find what's missing.",
            subtitle = "Scan the world for unbuilt connections and generate new canon without overwriting what already works."
        )

        // Prototype INTEGRITY FIRST card ("Respect what's already true.")
        InstrumentSurfaceCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "INTEGRITY FIRST",
                style = InstrumentTypeScale.MonoEyebrow,
                color = palette.copperPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Respect what's already true.",
                style = InstrumentTypeScale.DisplayMedium,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "The expander reads existing voice, names, and rules before proposing anything new (`[ key(value); ]` & NENS v3.0).",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = viewModel::analyzeCanonProfile,
                colors = ButtonDefaults.buttonColors(containerColor = palette.copperPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("analyze_canon_profile_button")
            ) {
                Icon(Icons.Default.Explore, contentDescription = null, tint = Color(0xFF1A110C), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (profile == null) "Extract Canon Profile & Find World Gaps"
                    else "Re-Scan Canon Profile & Refresh Suggestions",
                    color = Color(0xFF1A110C),
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (profile != null) {
            // Prototype CANON FINGERPRINT Bar + Details
            InstrumentSurfaceCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CANON FINGERPRINT",
                            style = InstrumentTypeScale.MonoEyebrow,
                            color = palette.textMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${profile.toneSummary} · ${profile.namingStyle}",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        color = palette.eucalyptusSoft,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, palette.eucalyptusNote.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "SCOPED",
                            style = InstrumentTypeScale.MonoCode.copy(fontWeight = FontWeight.Bold),
                            color = palette.eucalyptusNote,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CanonFingerprintRow(label = "Tone Signature", value = profile.toneSummary)
                    CanonFingerprintRow(label = "Naming Style", value = profile.namingStyle)
                    CanonFingerprintRow(label = "Formatting Pattern", value = profile.formattingPattern)

                    if (profile.establishedRules.isNotEmpty()) {
                        Text("Established World Laws:", style = MaterialTheme.typography.labelMedium, color = palette.copperPrimary)
                        profile.establishedRules.forEach { rule ->
                            Text("• $rule", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        }
                    }

                    if (profile.detectedGaps.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Detected Structural Gaps:", style = MaterialTheme.typography.labelMedium, color = palette.warningText)
                        profile.detectedGaps.forEach { gap ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Text("△ ", style = MaterialTheme.typography.bodySmall, color = palette.warningText)
                                Text(gap, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }

            // Canon-Constrained Suggestions
            val selectedCount = profile.suggestions.count { it.selected }
            ArcaneSectionCard(
                title = "Canon-Grounded Expansion Proposals (${profile.suggestions.size})",
                subtitle = "Select proposals to compile directly into your Lorebook V2 Codex",
                accentColor = EmeraldSuccess
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    profile.suggestions.forEach { sugg ->
                        Surface(
                            color = if (sugg.selected) IrisPrimary.copy(alpha = 0.1f) else ObsidianElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (sugg.selected) IrisPrimary.copy(alpha = 0.6f) else ObsidianBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleCanonSuggestion(sugg.id) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Checkbox(
                                        checked = sugg.selected,
                                        onCheckedChange = { viewModel.toggleCanonSuggestion(sugg.id) },
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    EntityTypeBadge(type = sugg.category)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = sugg.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = EmeraldSuccess.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = "${sugg.groundingScore}% Grounded",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldSuccess,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = sugg.rationale,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )

                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    sugg.primaryKeys.forEach { k ->
                                        Surface(
                                            color = ObsidianCard,
                                            shape = RoundedCornerShape(5.dp),
                                            border = BorderStroke(1.dp, ObsidianBorder)
                                        ) {
                                            Text(
                                                text = "key: $k",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = IrisLight,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    sugg.secondaryKeys.forEach { sk ->
                                        Surface(
                                            color = ObsidianCard,
                                            shape = RoundedCornerShape(5.dp),
                                            border = BorderStroke(1.dp, ObsidianBorder)
                                        ) {
                                            Text(
                                                text = "link: $sk",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LuminaCyan,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                if (sugg.draftContent.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        color = ObsidianAbyss,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, ObsidianBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = sugg.draftContent,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = TextPrimary,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = viewModel::applySelectedCanonSuggestions,
                        enabled = selectedCount > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_canon_suggestions_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = ObsidianAbyss)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add $selectedCount Selected Canon Entries to Codex",
                            color = ObsidianAbyss,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // ==========================================
        // FEATURE 3: "CHAT HISTORY TO DELTA LOREBOOK" UPDATER
        // ==========================================
        ArcaneSectionCard(
            title = "Chat History → Delta Lorebook Updater",
            subtitle = "Paste a recent RP Chat Log to detect new alliances, broken items, or revealed secrets and apply visual diff updates",
            accentColor = LuminaGold
        ) {
            OutlinedTextField(
                value = uiState.chatHistoryDeltaInput,
                onValueChange = viewModel::updateChatHistoryDeltaInput,
                label = { Text("Recent RP Chat Transcript (10–20 turns or scene summary)") },
                placeholder = { Text("Paste roleplay chat turns where characters change loyalties, acquire items, or reveal secrets...") },
                minLines = 3,
                maxLines = 7,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chat_delta_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = viewModel::runChatHistoryDeltaAnalysis,
                enabled = uiState.chatHistoryDeltaInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = LuminaGold),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("analyze_chat_delta_button")
            ) {
                Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = ObsidianAbyss, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Analyze Chat Log for Delta Lore Updates",
                    color = ObsidianAbyss,
                    fontWeight = FontWeight.Bold
                )
            }

            if (uiState.deltaProposals.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Proposed Lorebook Delta Diffs (${uiState.deltaProposals.size}):",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    uiState.deltaProposals.forEach { delta ->
                        Surface(
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (delta.isApplied) EmeraldSuccess else LuminaGold.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        color = if (delta.updateType == DeltaUpdateType.CREATE_NEW_ENTRY) {
                                            LuminaCyan.copy(alpha = 0.2f)
                                        } else {
                                            LuminaGold.copy(alpha = 0.2f)
                                        },
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = delta.updateType.label.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (delta.updateType == DeltaUpdateType.CREATE_NEW_ENTRY) LuminaCyan else LuminaGold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (delta.isApplied) {
                                        Text("APPLIED", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = delta.targetEntryTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = delta.changeSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                // Visual Diff Box (+ Additions in Emerald, - Removals in Rose)
                                Surface(
                                    color = ObsidianAbyss,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        delta.removedLines.forEach { rem ->
                                            Text(
                                                text = "- $rem",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = RoseError
                                            )
                                        }
                                        delta.addedLines.forEach { add ->
                                            Text(
                                                text = "+ $add",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = EmeraldSuccess
                                            )
                                        }
                                    }
                                }

                                if (!delta.isApplied) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = { viewModel.applyDeltaProposal(delta.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("apply_delta_proposal_${delta.id}")
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = ObsidianAbyss, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Apply Delta Update to Lorebook", color = ObsidianAbyss, fontWeight = FontWeight.Bold)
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
private fun CanonFingerprintRow(label: String, value: String) {
    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = "$label:",
                style = MaterialTheme.typography.labelMedium,
                color = IrisLight,
                modifier = Modifier.width(125.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivationSimulatorScreen(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    modifier: Modifier = Modifier
) {
    var simulatorMode by remember { mutableStateOf("MULTI_TURN") } // "MULTI_TURN" or "QUICK_SCAN"
    var newTurnRole by remember { mutableStateOf("user") }
    var newTurnContent by remember { mutableStateOf("") }

    val multiResult = uiState.multiTurnSimulationResult
    val singleResult = uiState.simulationResult
    val history = uiState.multiTurnSimulatorHistory
    val palette = LoreMasterThemeTokens.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        // Prototype Station Header: OBSERVE / TEST LAB ("Put the world on trial.")
        PrototypeSectionCut(
            kicker = "OBSERVE / TEST LAB",
            title = "Put the world on trial.",
            subtitle = "Run a safe conversation and see which lore entries wake up and why."
        )

        // Prototype .lab-bar: ISOLATED SANDBOX · CANON UNCHANGED + READY chip
        Surface(
            color = palette.surface1,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "ISOLATED SANDBOX · CANON UNCHANGED",
                    style = InstrumentTypeScale.MonoBadge,
                    color = palette.textSecondary
                )
                Surface(
                    color = palette.accentSageSoft,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.accentSage.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "READY",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentSage,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Prototype .seg Mode Switcher: Multi-turn | Quick scan (Porcelain active pill)
        Surface(
            color = palette.surface1,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val multiSelected = simulatorMode == "MULTI_TURN"
                Surface(
                    color = if (multiSelected) palette.paperSurface else Color.Transparent,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clickable {
                            simulatorMode = "MULTI_TURN"
                            viewModel.runMultiTurnSimulation()
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = "Multi-turn",
                            style = InstrumentTypeScale.CaptionLabel.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (multiSelected) palette.inkPrimary else palette.textSecondary
                        )
                    }
                }
                val quickSelected = simulatorMode == "QUICK_SCAN"
                Surface(
                    color = if (quickSelected) palette.paperSurface else Color.Transparent,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clickable { simulatorMode = "QUICK_SCAN" }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = "Quick scan",
                            style = InstrumentTypeScale.CaptionLabel.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (quickSelected) palette.inkPrimary else palette.textSecondary
                        )
                    }
                }
            }
        }

        if (simulatorMode == "MULTI_TURN") {
            // ==========================================
            // MULTI-TURN CONVERSATION SANDBOX
            // ==========================================
            ArcaneSectionCard(
                title = "Multi-Turn Roleplay Execution Sandbox",
                subtitle = "Simulates turn-by-turn chat history, selective logic, group overrides, and recursion cascades",
                accentColor = LuminaCyan
            ) {
                // Conversation Turns List
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (history.isEmpty()) {
                        Text("No conversation history yet. Add a message below or tap 'Step Next Turn'.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    } else {
                        history.forEach { turn ->
                            val isUser = turn.role == "user"
                            Surface(
                                color = if (isUser) ObsidianElevated else IrisPrimary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (isUser) ObsidianBorder else IrisLight.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = if (isUser) 0.dp else 24.dp, end = if (isUser) 24.dp else 0.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isUser) "Turn #${turn.turnNumber} • {{user}}" else "Turn #${turn.turnNumber} • {{char}}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isUser) LuminaCyan else IrisLight
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = turn.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // New Message Input Box
                OutlinedTextField(
                    value = newTurnContent,
                    onValueChange = { newTurnContent = it },
                    label = { Text("Add Chat Message to History") },
                    placeholder = { Text("E.g. Seraphina Vance steps into the Sunken Ward carrying a contraband chime...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("sandbox_message_input")
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = newTurnRole == "user",
                        onClick = { newTurnRole = "user" },
                        label = { Text("User Turn") }
                    )
                    FilterChip(
                        selected = newTurnRole == "assistant",
                        onClick = { newTurnRole = "assistant" },
                        label = { Text("Assistant Turn") }
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            viewModel.addSimulatorTurn(newTurnRole, newTurnContent)
                            newTurnContent = ""
                        },
                        enabled = newTurnContent.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = IrisPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("add_sandbox_turn_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Add Turn", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Message")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Sandbox Controls Bar
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = viewModel::stepNextSimulatorTurn,
                        colors = ButtonDefaults.buttonColors(containerColor = LuminaCyan),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).testTag("sandbox_step_next_button")
                    ) {
                        Text("Step Next Turn (+1)", color = ObsidianAbyss, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = viewModel::runMultiTurnSimulation,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).testTag("sandbox_simulate_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ObsidianAbyss, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Simulate Pipeline", color = ObsidianAbyss, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = viewModel::clearSimulatorTurns,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Clear", color = TextMuted)
                    }
                }
            }

            // ==========================================
            // MULTI-TURN PIPELINE EXECUTION DIAGNOSTICS
            // ==========================================
            if (multiResult != null) {
                val totalActive = multiResult.totalActiveTokens
                val budget = maxOf(1, multiResult.tokenBudget)
                val ratio = (totalActive.toFloat() / budget.toFloat()).coerceIn(0f, 1.5f)

                ArcaneSectionCard(
                    title = "Execution Pipeline Diagnostics (${multiResult.triggeredSteps.size} Triggered + ${multiResult.constantEntries.size} Constants)",
                    subtitle = "4-stage pipeline: Selective logic → Recursion cascade → Group override → 6-tier sort",
                    accentColor = EmeraldSuccess,
                    trailingHeader = {
                        TokenMeterChip(tokens = totalActive, budget = budget)
                    }
                ) {
                    // Visual Token Budget Bar
                    Text(
                        text = "Token Budget Utilization: $totalActive / $budget tokens (${(ratio * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ratio > 0.85f) AmberWarning else TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { ratio.coerceAtMost(1f) },
                        color = if (ratio > 0.85f) AmberWarning else EmeraldSuccess,
                        trackColor = ObsidianElevated,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Simulated Narration Box
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = multiResult.simulatedRoleplayReply,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = TextPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Activated Steps Breakdown
                    Text("Active Prompt Injections (6-Tier Sorted):", style = MaterialTheme.typography.labelLarge, color = LuminaCyan)
                    Spacer(modifier = Modifier.height(6.dp))

                    multiResult.triggeredSteps.forEach { step ->
                        val depthColor = when (step.depthLevel) {
                            0 -> EmeraldSuccess
                            1 -> LuminaCyan
                            else -> ArcaneViolet
                        }
                        Surface(
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, depthColor.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = (step.depthLevel * 12).coerceAtMost(36).dp, bottom = 6.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(color = depthColor.copy(alpha = 0.18f), shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = if (step.depthLevel == 0) "DEPTH 0 (DIRECT)" else "DEPTH ${step.depthLevel} (RECURSIVE)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = depthColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        EntityTypeBadge(type = step.entry.classifyType())
                                    }
                                    Text(
                                        text = "+${step.entry.estimateTokens()}t (Pos ${step.entry.position} • Ord ${step.entry.order})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(step.entry.comment, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    text = "Matched Key: \"${step.matchedKeyword}\" ← via ${step.triggeredBySource}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = depthColor
                                )
                            }
                        }
                    }

                    // Suppressed & Evicted List
                    if (multiResult.suppressedEntries.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Suppressed / Evicted Entries (${multiResult.suppressedEntries.size}):",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberWarning
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        multiResult.suppressedEntries.forEach { sup ->
                            Surface(
                                color = ObsidianElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sup.entry.comment, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                        Text(sup.reason, style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // ==========================================
            // QUICK 1-TURN SCAN (LEGACY/DIRECT)
            // ==========================================
            ArcaneSectionCard(
                title = "SillyTavern V2 Recursive Trigger Simulator",
                subtitle = "Test how chat messages trigger Depth 0 and recursive Depth 1–5 Lorebook chains",
                accentColor = LuminaCyan
            ) {
                Text("Quick Sample Prompts:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf(
                        "Sunken Ward & Contraband" to "Seraphina Vance steps into the Sunken Ward carrying a contraband chime as the Eclipse Bell tolls.",
                        "Uncork Memory Vial" to "Inside the Velvet Exchange, Caelum Rook threatens to uncork vial of stolen amber filament.",
                        "Inquisitor Sweep" to "A curfew siren wails outside the High Spire as an inquisitor patrol unleashes brass hounds."
                    ).forEach { (label, prompt) ->
                        FilterChip(
                            selected = uiState.simulatorInput == prompt,
                            onClick = {
                                viewModel.updateSimulatorInput(prompt)
                                viewModel.runActivationSimulation()
                            },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = uiState.simulatorInput,
                    onValueChange = viewModel::updateSimulatorInput,
                    label = { Text("Sample Roleplay Turn / Chat Message") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("simulator_chat_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Max Recursion Depth: ${uiState.simulatorMaxDepth}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        modifier = Modifier.width(150.dp)
                    )
                    Slider(
                        value = uiState.simulatorMaxDepth.toFloat(),
                        onValueChange = { viewModel.updateSimulatorMaxDepth(it.toInt()) },
                        valueRange = 0f..5f,
                        steps = 4,
                        colors = SliderDefaults.colors(thumbColor = LuminaCyan, activeTrackColor = LuminaCyan),
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = viewModel::runActivationSimulation,
                    colors = ButtonDefaults.buttonColors(containerColor = IrisPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("run_simulation_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Simulate")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simulate Keyword & Recursive Activation")
                }
            }

            if (singleResult != null) {
                val totalInjected = singleResult.totalConstantTokens + singleResult.totalTriggeredTokens
                ArcaneSectionCard(
                    title = "Activation Cascade (${singleResult.activatedSteps.size} Triggered + ${singleResult.constantEntries.size} Constants)",
                    subtitle = "Total Context Injected: $totalInjected / ${singleResult.tokenBudget} tokens",
                    accentColor = EmeraldSuccess,
                    trailingHeader = {
                        TokenMeterChip(tokens = totalInjected, budget = singleResult.tokenBudget)
                    }
                ) {
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = singleResult.simulatedRoleplayReply,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = TextPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiveArchitectCoPilotDialog(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    onDismiss: () -> Unit
) {
    var inputPrompt by remember { mutableStateOf("") }
    var showLiveReasoningExpanded by remember { mutableStateOf(true) }
    val activeProject = uiState.activeProject
    val activeCard = uiState.activeCard
    val activeEntry = uiState.activeEntry
    val telemetry = uiState.reasoningTelemetry
    val palette = LoreMasterThemeTokens.colors

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.bgCanvas,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .height(700.dp)
                .padding(vertical = 10.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                // Prototype Architect Sheet Header: GLOBAL ASSISTANT / ARCHITECT ("Make a request.")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GLOBAL ASSISTANT / ARCHITECT",
                            style = InstrumentTypeScale.MonoBadge,
                            color = palette.accentCopper
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Make a request.",
                            style = InstrumentTypeScale.SectionHeader,
                            color = palette.textPrimary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (uiState.canUndo) {
                            Surface(
                                color = palette.surface1,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.borderStrong),
                                modifier = Modifier
                                    .height(36.dp)
                                    .clickable(onClick = viewModel::undoLastMutation)
                                    .testTag("undo_architect_change_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = "Undo",
                                        style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accentCopper
                                    )
                                }
                            }
                        }
                        Surface(
                            color = palette.surface1,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.borderStrong),
                            modifier = Modifier
                                .size(36.dp)
                                .clickable(onClick = onDismiss)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Architect Co-Pilot",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.borderStrong)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Prototype Warm Porcelain .ai-stage-header ("The author stays in control.")
                Surface(
                    color = palette.paperSurface,
                    shape = RoundedCornerShape(
                        topStart = 12.dp,
                        topEnd = 10.dp,
                        bottomEnd = 24.dp,
                        bottomStart = 10.dp
                    ),
                    border = BorderStroke(1.dp, palette.paperBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "SCOPE / ${(activeProject?.name ?: "WORLD").uppercase()} · SELECTED ENTRY",
                            style = InstrumentTypeScale.MonoBadge,
                            color = palette.inkSecondary
                        )
                        Text(
                            text = "The author stays in control.",
                            style = InstrumentTypeScale.SectionHeader.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "Ask for edits across entries, triggers, or cards. Nothing is written until you approve the diff.",
                            style = InstrumentTypeScale.BodyProse,
                            color = palette.inkSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Prototype 2x2 .quick-prompts Grid
                val quickPrompts = listOf(
                    "Tighten trigger keys for the active entry",
                    "Add 3 alternate greetings for ${activeCard?.name ?: "active card"}",
                    "Find missing faction rivalries",
                    "Convert this note into a character card"
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (rowIdx in 0 until 2) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (colIdx in 0 until 2) {
                                val promptText = quickPrompts[rowIdx * 2 + colIdx]
                                Surface(
                                    color = palette.surface1,
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(1.dp, palette.borderStrong),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { viewModel.sendArchitectPrompt(promptText) }
                                ) {
                                    Text(
                                        text = promptText,
                                        style = InstrumentTypeScale.CaptionLabel.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(11.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Live Agent Reasoning Stream Box inside the Architect Modal when busy or when reasoning exists
                if (uiState.isBusy || telemetry.thinkingStreamText.isNotBlank()) {
                    var isLiveReasoningTall by remember { mutableStateOf(false) }
                    val liveReasoningScroll = rememberScrollState()
                    Surface(
                        color = palette.bgWell,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (uiState.isBusy) palette.copperPrimary.copy(alpha = 0.65f) else palette.borderHairline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("architect_live_reasoning_box")
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showLiveReasoningExpanded = !showLiveReasoningExpanded }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (uiState.isBusy) palette.copperPrimary else palette.eucalyptusNote)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (uiState.isBusy) {
                                            "AGENT REASONING STREAM • ${telemetry.stageLabel.ifBlank { uiState.busyStepLabel }}"
                                        } else {
                                            "LAST AGENT REASONING TRACE (${telemetry.modelName})"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (uiState.isBusy) palette.copperPrimary else palette.eucalyptusNote,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (showLiveReasoningExpanded) {
                                        Text(
                                            text = if (isLiveReasoningTall) "Compact" else "⤢ Tall",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.copperPrimary,
                                            modifier = Modifier.clickable { isLiveReasoningTall = !isLiveReasoningTall }
                                        )
                                    }
                                    Text(
                                        text = if (showLiveReasoningExpanded) "Hide" else "Show",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted,
                                        modifier = Modifier.clickable { showLiveReasoningExpanded = !showLiveReasoningExpanded }
                                    )
                                }
                            }
                            if (showLiveReasoningExpanded && telemetry.thinkingStreamText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp, max = if (isLiveReasoningTall) 280.dp else 145.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(palette.bgElevated.copy(alpha = 0.6f))
                                        .verticalScroll(liveReasoningScroll)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = telemetry.thinkingStreamText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    uiState.architectMessages.forEach { msg ->
                        var isMsgReasoningOpen by remember(msg.id) { mutableStateOf(true) }
                        var isMsgReasoningTall by remember(msg.id) { mutableStateOf(false) }
                        val msgReasoningScroll = rememberScrollState()
                        Surface(
                            color = if (msg.isUser) palette.copperSoft else palette.bgSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (msg.isUser) palette.copperPrimary.copy(alpha = 0.45f) else palette.borderHairline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (msg.isUser) "YOU" else "WORLD ARCHITECT",
                                        style = InstrumentTypeScale.MonoCode.copy(fontWeight = FontWeight.Bold),
                                        color = if (msg.isUser) palette.copperPrimary else palette.eucalyptusNote
                                    )
                                    if (!msg.isUser && msg.reasoningText.isNotBlank()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            if (isMsgReasoningOpen) {
                                                Text(
                                                    text = if (isMsgReasoningTall) "Compact" else "⤢ Tall",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.copperPrimary,
                                                    modifier = Modifier.clickable { isMsgReasoningTall = !isMsgReasoningTall }
                                                )
                                            }
                                            Text(
                                                text = if (isMsgReasoningOpen) "▾ Hide Reasoning" else "▸ Show Reasoning",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary,
                                                modifier = Modifier.clickable { isMsgReasoningOpen = !isMsgReasoningOpen }
                                            )
                                        }
                                    }
                                }

                                // Per-Message Scrollable Agent Reasoning Box
                                if (!msg.isUser && msg.reasoningText.isNotBlank() && isMsgReasoningOpen) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Surface(
                                        color = palette.bgWell,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, palette.borderHairline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "ARCHITECT REASONING (SCROLLABLE)",
                                                    style = InstrumentTypeScale.MonoCode.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.copperPrimary
                                                )
                                                Text(
                                                    text = "${msg.reasoningText.length} chars",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textMuted
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp, max = if (isMsgReasoningTall) 320.dp else 160.dp)
                                                    .verticalScroll(msgReasoningScroll)
                                            ) {
                                                Text(
                                                    text = msg.reasoningText,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                    color = palette.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )

                                if (msg.proposals.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    msg.proposals.forEach { proposal ->
                                        ArchitectProposalCard(
                                            proposal = proposal,
                                            onApply = { viewModel.applyArchitectProposal(msg.id, proposal) },
                                            onReject = { viewModel.rejectArchitectProposal(msg.id, proposal.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = inputPrompt,
                        onValueChange = { inputPrompt = it },
                        placeholder = { Text("Describe the change you want to propose...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("architect_prompt_input")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (inputPrompt.isNotBlank()) {
                                viewModel.sendArchitectPrompt(inputPrompt)
                                inputPrompt = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.copperPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(50.dp).testTag("send_architect_prompt_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color(0xFF1A110C))
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchitectProposalCard(
    proposal: ArchitectProposal,
    onApply: () -> Unit,
    onReject: () -> Unit
) {
    val palette = LoreMasterThemeTokens.colors
    Surface(
        color = palette.bgWell,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            when {
                proposal.isApplied -> palette.eucalyptusNote.copy(alpha = 0.55f)
                proposal.isRejected -> palette.borderHairline
                else -> palette.copperPrimary.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "PROPOSAL · ${proposal.actionType.label.uppercase()}",
                    style = InstrumentTypeScale.MonoCode.copy(fontWeight = FontWeight.Bold),
                    color = palette.copperPrimary
                )
                when {
                    proposal.isApplied -> {
                        Surface(
                            color = palette.eucalyptusSoft,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, palette.eucalyptusNote.copy(alpha = 0.4f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = palette.eucalyptusNote, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "APPLIED TO WORLD",
                                    style = InstrumentTypeScale.MonoCode.copy(fontWeight = FontWeight.Bold),
                                    color = palette.eucalyptusNote
                                )
                            }
                        }
                    }
                    proposal.isRejected -> {
                        Surface(
                            color = palette.bgElevated,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, palette.borderHairline)
                        ) {
                            Text(
                                text = "REJECTED",
                                style = InstrumentTypeScale.MonoCode,
                                color = palette.textMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    else -> {
                        Surface(
                            color = palette.warningSoft,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, palette.warningText.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "PROPOSED · NOT SAVED",
                                style = InstrumentTypeScale.MonoCode.copy(fontWeight = FontWeight.Bold),
                                color = palette.warningText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = proposal.title,
                style = InstrumentTypeScale.DisplayMedium.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize),
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = proposal.summary,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            // Prototype .diff Before / After Review Box
            if (proposal.beforePreview.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = palette.dangerSoft,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.dangerText.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "- ${proposal.beforePreview}",
                        style = InstrumentTypeScale.MonoCode,
                        color = palette.dangerText,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            if (proposal.newAlternateGreetings.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    proposal.newAlternateGreetings.forEachIndexed { idx, greeting ->
                        Surface(
                            color = palette.eucalyptusSoft,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.eucalyptusNote.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "+ Alternate Greeting #${idx + 1}",
                                    style = InstrumentTypeScale.MonoCode.copy(fontWeight = FontWeight.Bold),
                                    color = palette.eucalyptusNote
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = greeting.take(260) + if (greeting.length > 260) "…" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                }
            } else if (proposal.afterPreview.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = palette.eucalyptusSoft,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.eucalyptusNote.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "+ ${proposal.afterPreview}",
                        style = InstrumentTypeScale.MonoCode,
                        color = palette.eucalyptusNote,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            if (!proposal.isApplied && !proposal.isRejected) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onApply,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.copperPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.6f)
                            .testTag("apply_architect_proposal_${proposal.id}")
                    ) {
                        Icon(
                            Icons.Default.AutoFixHigh,
                            contentDescription = null,
                            tint = Color(0xFF1A110C),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (proposal.actionType) {
                                ArchitectActionType.ADD_ALTERNATE_GREETINGS ->
                                    "Apply ${proposal.newAlternateGreetings.size.coerceAtLeast(1)} Greeting(s)"
                                ArchitectActionType.REPLACE_ALTERNATE_GREETINGS ->
                                    "Replace Greetings"
                                ArchitectActionType.UPDATE_CHARACTER_CARD ->
                                    "Apply Card Edits"
                                else -> "Apply Proposal"
                            },
                            color = Color(0xFF1A110C),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onReject,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.borderStrong),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reject_architect_proposal_${proposal.id}")
                    ) {
                        Text(
                            text = "Reject",
                            color = palette.textSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Redesigned Worlds Home & New World Creation Studio.
 * Gives the user 3 clear, uncluttered modes:
 * 1. "+ New World" — Choose between:
 *    - Start Completely Blank (0 entries, 0 cards, custom name & genre)
 *    - Start from an Idea Spark (enter a raw idea -> AI fleshes out the 8 Premise Pillars, World DNA & Forge Blueprint)
 * 2. "Your Worlds" — Switch between saved worlds or import a file.
 * 3. "World Settings" — Edit the active world's Name, Genre, and Tone.
 */
@Composable
fun UniverseSwitcherDialog(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    onDismiss: () -> Unit
) {
    val active = uiState.activeProject
    var modalTab by remember { mutableIntStateOf(0) } // 0 = New World, 1 = Switch Worlds, 2 = World Settings
    var newWorldMode by remember { mutableIntStateOf(0) } // 0 = Blank World, 1 = AI Idea Spark

    // Blank World inputs
    var blankName by remember { mutableStateOf("") }
    var blankGenre by remember { mutableStateOf("") }
    var blankDesc by remember { mutableStateOf("") }

    // Idea Spark inputs
    var sparkWorldName by remember { mutableStateOf("") }
    var sparkIdeaText by remember { mutableStateOf("") }

    // Active World Settings inputs
    var editName by remember(active) { mutableStateOf(active?.name.orEmpty()) }
    var editGenre by remember(active) { mutableStateOf(active?.genre.orEmpty()) }
    var editTone by remember(active) { mutableStateOf(active?.tone.orEmpty()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(IrisPrimary.copy(alpha = 0.18f))
                        ) {
                            Icon(Icons.Default.Public, contentDescription = null, tint = IrisLight, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Worlds Studio",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Start a blank world, flesh out an idea with AI, or switch worlds",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Worlds Studio", tint = TextSecondary)
                    }
                }

                // Segmented Mode Selector
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        0 to "+ New World",
                        1 to "Your Worlds (${uiState.projects.size})",
                        2 to "World Settings"
                    ).forEach { (idx, label) ->
                        val selected = modalTab == idx
                        Surface(
                            color = if (selected) IrisPrimary.copy(alpha = 0.22f) else ObsidianElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) IrisPrimary else ObsidianBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { modalTab = idx }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp)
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

                when (modalTab) {
                    0 -> {
                        // + NEW WORLD TAB: Blank vs AI Idea Spark
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Card Option 0: Start Completely Blank
                            Surface(
                                color = if (newWorldMode == 0) IrisPrimary.copy(alpha = 0.14f) else ObsidianCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (newWorldMode == 0) IrisPrimary else ObsidianBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { newWorldMode = 0 }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.NoteAdd,
                                            contentDescription = null,
                                            tint = if (newWorldMode == 0) IrisLight else TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Blank World",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Start from a 100% clean slate (0 entries, 0 cards) and build at your own pace.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                            }

                            // Card Option 1: Flesh Out an Idea Spark with AI
                            Surface(
                                color = if (newWorldMode == 1) LuminaCyan.copy(alpha = 0.14f) else ObsidianCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (newWorldMode == 1) LuminaCyan else ObsidianBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { newWorldMode = 1 }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = if (newWorldMode == 1) LuminaCyan else TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "AI Idea Spark",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Type a raw concept and let the AI flesh out the premise, DNA & lore blueprint.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                            }
                        }

                        if (newWorldMode == 0) {
                            // START COMPLETELY BLANK FORM
                            Surface(
                                color = ObsidianCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Text(
                                        text = "Create a Blank World",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    OutlinedTextField(
                                        value = blankName,
                                        onValueChange = { blankName = it },
                                        label = { Text("World Name") },
                                        placeholder = { Text("e.g., Aethelgard, Neon Kowloon, My Custom World") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("blank_world_name_input")
                                    )
                                    OutlinedTextField(
                                        value = blankGenre,
                                        onValueChange = { blankGenre = it },
                                        label = { Text("Genre / Setting (Optional)") },
                                        placeholder = { Text("e.g., Dark Fantasy, Cyberpunk Noir, Slice of Life") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = blankDesc,
                                        onValueChange = { blankDesc = it },
                                        label = { Text("Core Premise / Notes (Optional)") },
                                        placeholder = { Text("Optional summary or leave blank to fill in later...") },
                                        minLines = 2,
                                        maxLines = 4,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            viewModel.createBlankUniverse(
                                                name = blankName.ifBlank { "New Blank World" },
                                                genre = blankGenre.ifBlank { "Custom Universe" },
                                                description = blankDesc
                                            )
                                            onDismiss()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = IrisPrimary),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("create_new_universe_button")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Create Blank World (Start Empty)")
                                    }
                                }
                            }
                        } else {
                            // START FROM AN IDEA (FLESH OUT MY IDEA vs QUICK SPARK)
                            var sparkExpansionMode by remember { mutableStateOf(com.example.model.PremiseExpansionMode.FLESH_OUT_CANON) }
                            Surface(
                                color = ObsidianCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Text(
                                        text = "Build a World with AI",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        com.example.model.PremiseExpansionMode.entries.forEach { mode ->
                                            val selected = sparkExpansionMode == mode
                                            Surface(
                                                color = if (selected) LuminaCyan.copy(alpha = 0.18f) else ObsidianElevated,
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, if (selected) LuminaCyan else ObsidianBorder),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { sparkExpansionMode = mode }
                                            ) {
                                                Column(modifier = Modifier.padding(8.dp)) {
                                                    Text(
                                                        text = mode.label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (selected) LuminaCyan else TextPrimary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = mode.subtitle,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextMuted
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = sparkWorldName,
                                        onValueChange = { sparkWorldName = it },
                                        label = { Text("World / Academy / Story Name") },
                                        placeholder = { Text("e.g., Astralith Academy, The Glass Archipelago") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = sparkIdeaText,
                                        onValueChange = { sparkIdeaText = it },
                                        label = {
                                            Text(
                                                if (sparkExpansionMode == com.example.model.PremiseExpansionMode.FLESH_OUT_CANON)
                                                    "Your Idea & Specifics (All Names Locked Verbatim)"
                                                else
                                                    "Quick Concept Spark (AI Invents Names & Factions)"
                                            )
                                        },
                                        placeholder = {
                                            Text(
                                                if (sparkExpansionMode == com.example.model.PremiseExpansionMode.FLESH_OUT_CANON)
                                                    "Paste your concept, academy, houses, factions, or rules. Every specific name you write will be kept verbatim and built upon..."
                                                else
                                                    "e.g., A floating sky-rail empire where starlight is refined into fuel..."
                                            )
                                        },
                                        minLines = 3,
                                        maxLines = 6,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("idea_spark_input")
                                    )

                                    // Optional sample sparks for inspiration
                                    Text(
                                        text = "Need inspiration? Tap a sample spark:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                    ) {
                                        listOf(
                                            "Astral Train Heist" to "An armored trans-dimensional locomotive crossing a dead god's spine while rival syndicates hunt a passenger carrying a living star.",
                                            "Sunken Alchemy Venice" to "A bioluminescent lagoon city sinking into an abyssal trench where alchemists trade bottled emotions and debt-bound automata.",
                                            "Cyber-Occult Tokyo" to "Mega-corporations bind ancientkami inside quantum server shrines while street exorcists hack cursed neural implants."
                                        ).forEach { (title, spark) ->
                                            FilterChip(
                                                selected = sparkIdeaText == spark,
                                                onClick = {
                                                    if (sparkWorldName.isBlank()) sparkWorldName = title
                                                    sparkIdeaText = spark
                                                },
                                                label = { Text(title, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            viewModel.createUniverseFromIdeaSpark(
                                                worldName = sparkWorldName,
                                                rawIdea = sparkIdeaText.ifBlank {
                                                    "A mysterious realm where ancient relics and rival factions collide."
                                                },
                                                expansionMode = sparkExpansionMode
                                            )
                                            onDismiss()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = LuminaCyan),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("create_idea_spark_universe_button")
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ObsidianAbyss)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (sparkExpansionMode == com.example.model.PremiseExpansionMode.FLESH_OUT_CANON)
                                                "Lock Specifics & Open Guided Forge →"
                                            else
                                                "Spark & Open Guided Forge →",
                                            color = ObsidianAbyss,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // SWITCH / MANAGE EXISTING WORLDS
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.projects.forEach { proj ->
                                val isSelected = proj.id == uiState.activeProjectId
                                Surface(
                                    color = if (isSelected) IrisPrimary.copy(alpha = 0.16f) else ObsidianCard,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (isSelected) IrisPrimary else ObsidianBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.selectProject(proj.id)
                                            onDismiss()
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = proj.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary
                                                )
                                                if (isSelected) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Surface(
                                                        color = EmeraldSuccess.copy(alpha = 0.18f),
                                                        shape = RoundedCornerShape(4.dp)
                                                    ) {
                                                        Text(
                                                            text = "ACTIVE",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = EmeraldSuccess,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${proj.genre} • ${proj.lorebook.entries.size} Lore Entries • ${proj.characterCards.size} Character Cards",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextMuted
                                            )
                                        }
                                        if (uiState.projects.size > 1) {
                                            IconButton(
                                                onClick = { viewModel.deleteProject(proj.id) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete world",
                                                    tint = RoseError,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // EDIT ACTIVE WORLD METADATA
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Text(
                                    text = "Edit Active World Metadata",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                OutlinedTextField(
                                    value = editName,
                                    onValueChange = { editName = it },
                                    label = { Text("World Name") },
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
                                    label = { Text("Atmosphere & Tone") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        viewModel.renameActiveProject(editName, editGenre, editTone)
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = IrisPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save World Metadata")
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
fun ImportExportModalDialog(
    validationReport: ExportValidationReport?,
    activeCardName: String?,
    onAutoFixForExport: () -> Unit,
    onExportLorebookJson: () -> Unit,
    onExportCharacterCardCharx: () -> Unit = {},
    onExportCharacterCardJson: () -> Unit,
    onExportCharacterCardPng: () -> Unit,
    onImportFile: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = { Text("Lumiverse .CHARX & SillyTavern V2 Import / Export") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (validationReport != null) {
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (validationReport.isValid) EmeraldSuccess else AmberWarning
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (validationReport.isValid) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (validationReport.isValid) EmeraldSuccess else AmberWarning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (validationReport.isValid) "Export Ready (${validationReport.totalEntries} entries, ~${validationReport.estimatedTokens} tokens)"
                                    else "${validationReport.blockingErrors.size} Blocking Issues Found",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (validationReport.isValid) EmeraldSuccess else AmberWarning
                                )
                            }
                            validationReport.blockingErrors.take(3).forEach { err ->
                                Text("• $err", style = MaterialTheme.typography.bodySmall, color = RoseError)
                            }
                            validationReport.warnings.take(3).forEach { warn ->
                                Text("• $warn", style = MaterialTheme.typography.bodySmall, color = AmberWarning)
                            }
                            if (!validationReport.isValid || validationReport.warnings.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = onAutoFixForExport,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Auto-Fix All Export Issues")
                                }
                            }
                        }
                    }
                }

                if (activeCardName != null) {
                    Button(
                        onClick = onExportCharacterCardCharx,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        modifier = Modifier.fillMaxWidth().testTag("export_card_charx_button")
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, tint = ObsidianAbyss)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Export '$activeCardName' Lumiverse Bundle (.charx)",
                            color = ObsidianAbyss,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Button(
                    onClick = onExportLorebookJson,
                    colors = ButtonDefaults.buttonColors(containerColor = IrisPrimary),
                    modifier = Modifier.fillMaxWidth().testTag("export_lorebook_json_button")
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Lorebook V2 (.json)")
                }

                if (activeCardName != null) {
                    Button(
                        onClick = onExportCharacterCardJson,
                        colors = ButtonDefaults.buttonColors(containerColor = LuminaCyan),
                        modifier = Modifier.fillMaxWidth().testTag("export_card_json_button")
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, tint = ObsidianCanvas)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Export '$activeCardName' CCV3/V2 (.json)",
                            color = ObsidianCanvas,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = onExportCharacterCardPng,
                        colors = ButtonDefaults.buttonColors(containerColor = ArcaneViolet),
                        modifier = Modifier.fillMaxWidth().testTag("export_card_png_button")
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export '$activeCardName' Portrait (.png + ccv3/chara)")
                    }
                }

                OutlinedButton(
                    onClick = onImportFile,
                    modifier = Modifier.fillMaxWidth().testTag("import_file_button")
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import .charx, .png, .json, or RisuAI Polyglot")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

/**
 * Connection Profiles & BYOK Settings Dialog.
 * Supports Built-in Gemini, OpenRouter, NanoGPT, Google AI Studio, and Custom OpenAI-Compatible endpoints.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectionProfilesModal(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    onDismiss: () -> Unit
) {
    val activeProfile = uiState.activeConnectionProfile
    var editingProfile by remember(activeProfile.id) { mutableStateOf(activeProfile) }
    var showApiKey by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI Connection Profiles & BYOK",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Use Built-in Gemini or bring your own key for OpenRouter, NanoGPT, AI Studio & custom APIs",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                // Saved Profiles Selector
                Text("Saved Profiles (${uiState.connectionProfiles.size}):", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    uiState.connectionProfiles.forEach { prof ->
                        val isSelected = prof.id == editingProfile.id
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                editingProfile = prof
                                viewModel.selectConnectionProfile(prof.id)
                            },
                            label = { Text(prof.name) }
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = {
                            val newProf = ConnectionProfile(
                                name = "Custom Profile ${uiState.connectionProfiles.size + 1}",
                                providerType = AiProviderType.OPENROUTER,
                                baseUrl = AiProviderType.OPENROUTER.defaultBaseUrl,
                                modelId = AiProviderType.OPENROUTER.defaultModel
                            )
                            editingProfile = newProf
                            viewModel.saveConnectionProfile(newProf)
                        },
                        label = { Text("+ New Profile") }
                    )
                }

                // Provider Type Selector
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text("Provider Type:", style = MaterialTheme.typography.labelMedium, color = IrisLight)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AiProviderType.entries.forEach { pType ->
                                val selected = editingProfile.providerType == pType
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        editingProfile = editingProfile.copy(
                                            providerType = pType,
                                            baseUrl = pType.defaultBaseUrl,
                                            modelId = pType.defaultModel
                                        )
                                    },
                                    label = { Text(pType.label) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = editingProfile.name,
                            onValueChange = { editingProfile = editingProfile.copy(name = it) },
                            label = { Text("Profile Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (editingProfile.providerType != AiProviderType.BUILT_IN_GEMINI) {
                            OutlinedTextField(
                                value = editingProfile.baseUrl,
                                onValueChange = { editingProfile = editingProfile.copy(baseUrl = it) },
                                label = { Text("API Base URL") },
                                placeholder = { Text(editingProfile.providerType.defaultBaseUrl) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = editingProfile.apiKey,
                                    onValueChange = { editingProfile = editingProfile.copy(apiKey = it) },
                                    label = { Text("${editingProfile.providerType.label} API Key (Stored Locally)") },
                                    placeholder = { Text("sk-or-v1-... or NanoGPT key") },
                                    singleLine = true,
                                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                    modifier = Modifier.weight(1f).testTag("byok_api_key_input")
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                TextButton(onClick = { showApiKey = !showApiKey }) {
                                    Text(if (showApiKey) "Hide" else "Show")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = editingProfile.modelId,
                            onValueChange = { editingProfile = editingProfile.copy(modelId = it) },
                            label = { Text("Model ID") },
                            placeholder = { Text(editingProfile.providerType.defaultModel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("byok_model_id_input")
                        )

                        // Quick Model Presets for OpenRouter & NanoGPT
                        val modelPresets = when (editingProfile.providerType) {
                            AiProviderType.OPENROUTER -> listOf(
                                "deepseek/deepseek-r1",
                                "anthropic/claude-3.7-sonnet",
                                "google/gemini-2.5-pro-preview",
                                "qwen/qwq-32b"
                            )
                            AiProviderType.NANOGPT -> listOf(
                                "chatgpt-4o-latest",
                                "deepseek-r1",
                                "claude-3-7-sonnet-20250219",
                                "gemini-2.5-pro"
                            )
                            AiProviderType.GOOGLE_AI_STUDIO -> listOf(
                                "gemini-2.5-pro",
                                "gemini-2.5-flash"
                            )
                            else -> listOf("gemini-3.8-flash")
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            modelPresets.forEach { presetModel ->
                                FilterChip(
                                    selected = editingProfile.modelId == presetModel,
                                    onClick = { editingProfile = editingProfile.copy(modelId = presetModel) },
                                    label = { Text(presetModel, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Temperature: ${"%.2f".format(editingProfile.temperature)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.width(125.dp)
                            )
                            Slider(
                                value = editingProfile.temperature,
                                onValueChange = { editingProfile = editingProfile.copy(temperature = it) },
                                valueRange = 0.1f..1.5f,
                                colors = SliderDefaults.colors(thumbColor = LuminaCyan, activeTrackColor = LuminaCyan),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = editingProfile.includeReasoning,
                                onCheckedChange = { editingProfile = editingProfile.copy(includeReasoning = it) }
                            )
                            Text(
                                text = "Request & display live reasoning / <think> tokens during generation",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        if (!uiState.connectionTestStatus.isNullOrBlank()) {
                            Surface(
                                color = ObsidianElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = uiState.connectionTestStatus,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = TextPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { viewModel.testConnectionProfile(editingProfile) },
                                modifier = Modifier.weight(1f).testTag("test_connection_profile_button")
                            ) {
                                Text("Test Connection")
                            }
                            Button(
                                onClick = {
                                    viewModel.saveConnectionProfile(editingProfile)
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                modifier = Modifier.weight(1f).testTag("save_connection_profile_button")
                            ) {
                                Text("Save & Activate", color = ObsidianAbyss, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

