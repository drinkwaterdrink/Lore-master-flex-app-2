package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.data.ExportValidationReport
import com.example.model.AiProviderType
import com.example.model.ArchitectActionType
import com.example.model.ArchitectContextScope
import com.example.model.ArchitectPersonaPreset
import com.example.model.ArchitectPrefillPlacement
import com.example.model.ArchitectPromptSettings
import com.example.model.ArchitectProposal
import com.example.model.ConnectionProfile
import com.example.model.CustomQuickPrompt
import com.example.model.DeltaUpdateType
import com.example.model.NanoGptModelFilter
import com.example.model.PromptAssemblyTrace
import com.example.model.RemoteModelInfo
import com.example.model.ReviewOutcome
import com.example.model.SavedArchitectPromptTemplate
import com.example.viewmodel.MainWorkspaceTab
import com.example.viewmodel.StudioSubMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.ui.components.ArcaneSectionCard
import com.example.ui.components.DockedTelemetryBar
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
                        val isStickySustain = step.triggeredBySource.contains("Sticky", ignoreCase = true)
                        val depthColor = when {
                            isStickySustain -> LuminaGold
                            step.depthLevel == 0 -> EmeraldSuccess
                            step.depthLevel == 1 -> LuminaCyan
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(color = depthColor.copy(alpha = 0.18f), shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = when {
                                                    isStickySustain -> "STICKY SUSTAIN"
                                                    step.depthLevel == 0 -> "DEPTH 0 (DIRECT)"
                                                    else -> "DEPTH ${step.depthLevel} (RECURSIVE)"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = depthColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        EntityTypeBadge(type = step.entry.classifyType())
                                        if (step.entry.sticky > 0) {
                                            Surface(
                                                color = LuminaGold.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "Sticky ${step.entry.sticky}t",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = LuminaGold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (step.entry.cooldown > 0) {
                                            Surface(
                                                color = LuminaCyan.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "CD ${step.entry.cooldown}t",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = LuminaCyan,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (step.entry.delay > 0) {
                                            Surface(
                                                color = ArcaneViolet.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "Delay ${step.entry.delay}t",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ArcaneViolet,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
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
                                if (step.entry.group.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Inclusion Group: '${step.entry.group}' (Weight ${step.entry.groupWeight}${if (step.entry.groupOverride) " • Override" else ""})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Suppressed & Evicted List
                    if (multiResult.suppressedEntries.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Diagnostic Trace — Suppressed / Evicted Entries (${multiResult.suppressedEntries.size}):",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberWarning
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        multiResult.suppressedEntries.forEach { sup ->
                            val reasonBadge = when {
                                sup.reason.contains("Cooldown", ignoreCase = true) -> "COOLDOWN TIMER"
                                sup.reason.contains("Delay", ignoreCase = true) -> "DELAY GATE"
                                sup.reason.contains("Inclusion Group", ignoreCase = true) -> "GROUP MUTUAL EXCLUSION"
                                sup.reason.contains("Selective", ignoreCase = true) -> "SELECTIVE GATE"
                                sup.reason.contains("Greeting", ignoreCase = true) -> "GREETING GUARD"
                                sup.reason.contains("Budget", ignoreCase = true) -> "BUDGET EVICTION"
                                else -> "SUPPRESSED"
                            }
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                color = AmberWarning.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = reasonBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AmberWarning,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                            Text(
                                                text = sup.entry.comment,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextPrimary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Seed: ${uiState.simulatorSeed}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = TextMuted,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = viewModel::rerollSimulatorSeed) {
                        Text("Reroll")
                    }
                    TextButton(
                        enabled = singleResult != null,
                        onClick = { viewModel.openPromptInspector() }
                    ) {
                        Text("Prompt Inspector")
                    }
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

            var newTestCaseName by remember(uiState.activeProject?.id) { mutableStateOf("") }
            ArcaneSectionCard(
                title = "Saved Regression Tests (${uiState.savedActivationTests.size})",
                subtitle = "Repeatable seeded activation checks. Tap any result to open its Prompt Inspector trace.",
                accentColor = LuminaCyan,
                trailingHeader = {
                    if (uiState.savedActivationTests.isNotEmpty()) {
                        TextButton(onClick = viewModel::runAllSavedActivationTests) {
                            Text("Run All")
                        }
                    }
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = newTestCaseName,
                        onValueChange = { newTestCaseName = it },
                        label = { Text("Test case name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        enabled = singleResult != null,
                        onClick = {
                            viewModel.saveCurrentSimulationAsTestCase(newTestCaseName)
                            newTestCaseName = ""
                        }
                    ) {
                        Text("Save Test")
                    }
                }

                if (uiState.savedActivationTests.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    uiState.savedActivationTests.forEach { tc ->
                        val runResult = uiState.activationTestResults[tc.id]
                        Surface(
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                when (runResult?.passed) {
                                    true -> EmeraldSuccess.copy(alpha = 0.6f)
                                    false -> AmberWarning.copy(alpha = 0.7f)
                                    null -> ObsidianBorder
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clickable(enabled = runResult != null) {
                                    runResult?.let { viewModel.openPromptInspector(it.trace) }
                                }
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = tc.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Seed ${tc.seed} · Expect ${tc.expectedActivatedUids.size} active / ${tc.expectedBlockedUids.size} blocked",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                if (runResult != null) {
                                    Text(
                                        text = runResult.summary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (runResult.passed) EmeraldSuccess else AmberWarning
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { viewModel.runSavedActivationTest(tc.id) }) { Text("Run") }
                                    TextButton(onClick = { viewModel.runSavedActivationTest(tc.id, rerollSeed = true) }) { Text("Reroll") }
                                    if (runResult != null) {
                                        TextButton(onClick = { viewModel.openPromptInspector(runResult.trace) }) { Text("Trace") }
                                    }
                                    TextButton(onClick = { viewModel.deleteSavedActivationTest(tc.id) }) { Text("Delete") }
                                }
                            }
                        }
                    }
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

                    if (singleResult.activatedSteps.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Triggered Entries (${singleResult.activatedSteps.size}):",
                            style = MaterialTheme.typography.labelLarge,
                            color = LuminaCyan
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        singleResult.activatedSteps.forEach { step ->
                            val depthColor = if (step.depthLevel == 0) EmeraldSuccess else LuminaCyan
                            Surface(
                                color = ObsidianElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, depthColor.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = step.entry.comment,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Depth ${step.depthLevel} • +${step.entry.estimateTokens()}t",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = depthColor
                                        )
                                    }
                                    Text(
                                        text = "Matched '${step.matchedKeyword}' via ${step.triggeredBySource}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    if (singleResult.suppressedEntries.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Diagnostic Trace — Why Entries Were Suppressed (${singleResult.suppressedEntries.size}):",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberWarning
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        singleResult.suppressedEntries.forEach { sup ->
                            Surface(
                                color = ObsidianElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = AmberWarning,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sup.entry.comment,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = sup.reason,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberWarning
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

    val inspectedTrace = uiState.inspectedPromptTrace
    if (inspectedTrace != null) {
        AlertDialog(
            onDismissRequest = viewModel::closePromptInspector,
            title = { Text(inspectedTrace.label) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Local simulation only — no provider call or credentials. Seed ${inspectedTrace.seed} · Est. ${inspectedTrace.totalEstimatedTokens} / ${inspectedTrace.tokenBudget} tokens",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Included Sections (${inspectedTrace.sections.size})",
                        style = MaterialTheme.typography.labelLarge
                    )
                    inspectedTrace.sections.forEach { section ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (section.overBudget) AmberWarning else ObsidianBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.closePromptInspector()
                                    viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                                    viewModel.setStudioSubMode(StudioSubMode.LOREBOOK_ENTRIES)
                                    viewModel.openEntryFullScreenEditor(section.uid)
                                }
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "#${section.uid} · ${section.title} (~${section.estimatedTokens}t)" +
                                        if (section.overBudget) " · OVER BUDGET" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (section.overBudget) AmberWarning else TextPrimary
                                )
                                Text(
                                    text = "${section.origin} · ${section.placement}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                Text(
                                    text = section.triggerRule,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    if (inspectedTrace.excluded.isNotEmpty()) {
                        Text(
                            text = "Excluded / Suppressed (${inspectedTrace.excluded.size})",
                            style = MaterialTheme.typography.labelLarge
                        )
                        inspectedTrace.excluded.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.closePromptInspector()
                                        viewModel.setMainTab(MainWorkspaceTab.STUDIO)
                                        viewModel.setStudioSubMode(StudioSubMode.LOREBOOK_ENTRIES)
                                        viewModel.openEntryFullScreenEditor(item.uid)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = "#${item.uid} · ${item.title} (~${item.estimatedTokens}t)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AmberWarning
                                    )
                                    Text(
                                        text = item.reason,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::closePromptInspector) {
                    Text("Close")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveArchitectCoPilotDialog(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    onDismiss: () -> Unit
) {
    var inputPrompt by remember { mutableStateOf("") }
    // Keep live reasoning stream collapsed by default so chat replies & diff cards get 80%+ of screen height
    var showLiveReasoningExpanded by remember { mutableStateOf(false) }
    var showPromptStudioModal by remember { mutableStateOf(false) }
    var showReviewHistoryDialog by remember { mutableStateOf(false) }
    var showContextPreviewDialog by remember { mutableStateOf(false) }

    val activeProject = uiState.activeProject
    val activeCard = uiState.activeCard
    val activeEntry = uiState.activeEntry
    val telemetry = uiState.reasoningTelemetry
    val palette = LoreMasterThemeTokens.colors
    var reviewBatchMessageId by remember(uiState.activeProject?.id) { mutableStateOf<String?>(null) }
    val batchMessage = uiState.architectMessages.find { it.id == reviewBatchMessageId }
    if (batchMessage != null) {
        val pending = batchMessage.proposals.filter { !it.isApplied && !it.isRejected }
        AlertDialog(
            onDismissRequest = { reviewBatchMessageId = null },
            title = { Text("Review ${pending.size} changes") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    pending.forEach { Text(it.title, modifier = Modifier.padding(bottom = 8.dp)) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    reviewBatchMessageId = null
                    viewModel.applyAllArchitectProposals(batchMessage.id)
                }) { Text("Apply reviewed batch") }
            },
            dismissButton = {
                TextButton(onClick = { reviewBatchMessageId = null }) { Text("Back to diffs") }
            }
        )
    }
    val chatScrollState = rememberScrollState()

    // Live elapsed timer during thinking/processing
    var elapsedDeciseconds by remember { mutableLongStateOf(0L) }
    LaunchedEffect(uiState.isBusy) {
        if (uiState.isBusy) {
            elapsedDeciseconds = 0L
            while (true) {
                delay(100L)
                elapsedDeciseconds += 1L
            }
        }
    }

    // Auto-scroll to bottom when new messages arrive
    LaunchedEffect(uiState.architectMessages.size, uiState.isBusy) {
        chatScrollState.animateScrollTo(chatScrollState.maxValue)
    }

    BackHandler(enabled = !showPromptStudioModal) {
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 10.dp)
            .imePadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = palette.bgCanvas,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp)
            ) {
                // Compact Top Bar: Title + Scope Pill + Quick Prompts Toggle + Prompt Studio + Undo + Close
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "WORLD ARCHITECT",
                                style = InstrumentTypeScale.MonoBadge.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.accentCopper
                            )
                            Surface(
                                color = palette.surface1,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, palette.borderSubtle)
                            ) {
                                Text(
                                    text = uiState.architectPromptSettings.personaPreset.label.uppercase(),
                                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                    color = palette.accentSage,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Scope: ${activeProject?.name ?: "World"} · ${activeEntry?.comment?.take(22) ?: "All Surfaces"}",
                            style = InstrumentTypeScale.CaptionLabel,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (uiState.canUndo) {
                            Surface(
                                color = palette.surface1,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.borderStrong),
                                modifier = Modifier
                                    .height(34.dp)
                                    .clickable(onClick = viewModel::undoLastMutation)
                                    .testTag("undo_architect_change_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = "Undo",
                                        style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accentCopper
                                    )
                                }
                            }
                        }

                        // Review History Button
                        Surface(
                            color = palette.surface1,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.borderStrong),
                            modifier = Modifier
                                .height(34.dp)
                                .clickable { showReviewHistoryDialog = true }
                                .testTag("architect_review_history_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                val count = uiState.reviewReceipts.size
                                Text(
                                    text = if (count > 0) "History ($count)" else "History",
                                    style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textSecondary
                                )
                            }
                        }

                        // Dedicated Settings Icon Button (Opens Architect Settings & Customization Studio)
                        Surface(
                            color = palette.surface1,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.borderStrong),
                            modifier = Modifier
                                .size(34.dp)
                                .clickable { showPromptStudioModal = true }
                                .testTag("architect_settings_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Architect Settings & Customization",
                                    tint = palette.accentCopper,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        Surface(
                            color = palette.surface1,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.borderStrong),
                            modifier = Modifier
                                .size(34.dp)
                                .clickable(onClick = onDismiss)
                                .testTag("close_architect_dialog_button")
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

                var showScopeMenu by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Surface(
                            color = palette.copperSoft,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, palette.copperPrimary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clickable { showScopeMenu = true }
                                .testTag("architect_scope_pill")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = if (uiState.architectScope == ArchitectContextScope.SELECTED_ENTRIES) {
                                        "Picked (${uiState.multiSelectedEntryUids.size})"
                                    } else {
                                        uiState.architectScope.label
                                    },
                                    style = InstrumentTypeScale.MonoBadge.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                    color = palette.copperPrimary
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Choose scope",
                                    tint = palette.copperPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showScopeMenu,
                            onDismissRequest = { showScopeMenu = false }
                        ) {
                            ArchitectContextScope.entries.forEach { scope ->
                                val itemLabel = when (scope) {
                                    ArchitectContextScope.SELECTED_ENTRIES -> "Picked (${uiState.multiSelectedEntryUids.size})"
                                    ArchitectContextScope.CURRENT_ENTRY -> "Entry${activeEntry?.let { " · #${it.uid}" }.orEmpty()}"
                                    ArchitectContextScope.CURRENT_CARD -> "Card${activeCard?.let { " · ${it.name.take(16)}" }.orEmpty()}"
                                    else -> scope.label
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = itemLabel,
                                            fontWeight = if (uiState.architectScope == scope) FontWeight.Bold else FontWeight.Normal,
                                            color = if (uiState.architectScope == scope) palette.copperPrimary else palette.textPrimary
                                        )
                                    },
                                    onClick = {
                                        viewModel.setArchitectScope(scope)
                                        showScopeMenu = false
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "View exact context…",
                                        color = palette.eucalyptusNote,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                onClick = {
                                    showScopeMenu = false
                                    showContextPreviewDialog = true
                                }
                            )
                        }
                    }
                    Text(
                        text = "Tap ✦ or type / for commands",
                        style = InstrumentTypeScale.CaptionLabel.copy(fontSize = 11.sp),
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Default-collapsed 2-line precision telemetry HUD bar with inline thought cards & Full Console
                val clipboardManager = LocalClipboardManager.current
                val reasoningTextSize = (14f * uiState.architectPromptSettings.fontSizeScale).sp
                val reasoningLineHeight = (reasoningTextSize.value * 1.45f).sp
                if (uiState.isBusy || telemetry.thinkingStreamText.isNotBlank() || uiState.aiTaskProgress?.isPaused == true) {
                    DockedTelemetryBar(
                        telemetry = telemetry,
                        progress = uiState.aiTaskProgress,
                        textScale = uiState.architectPromptSettings.fontSizeScale,
                        defaultCollapsed = uiState.architectPromptSettings.startReasoningCollapsed,
                        autoFollowDefault = uiState.architectPromptSettings.autoFollowReasoning,
                        onOpenFullConsole = { viewModel.setFullReasoningConsoleOpen(true) },
                        onStopOrResume = {
                            if (uiState.aiTaskProgress?.isPaused == true) {
                                viewModel.resumeSavedAiCheckpoint()
                            } else {
                                viewModel.cancelActiveGeneration()
                            }
                        },
                        modifier = Modifier.testTag("architect_live_reasoning_box")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Spacious Primary Chat Stream (80%+ of viewport height)
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(chatScrollState)
                ) {
                    uiState.architectMessages.forEachIndexed { msgIndex, msg ->
                        // Collapsed by default so reasoning traces never crowd out the Architect's answer or diff cards!
                        var isMsgReasoningOpen by remember(msg.id) { mutableStateOf(false) }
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
                                    if (!msg.isUser && msg.proposals.isNotEmpty()) {
                                        Text(
                                            text = "${msg.proposals.size} PROPOSAL(S)",
                                            style = InstrumentTypeScale.MonoBadge,
                                            color = palette.accentCopper
                                        )
                                    }
                                }

                                // Sleek 1-Line Collapsible Reasoning Pill (Collapsed by Default)
                                if (!msg.isUser && msg.reasoningText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Surface(
                                        color = palette.bgWell,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, palette.borderHairline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { isMsgReasoningOpen = !isMsgReasoningOpen }
                                            ) {
                                                Text(
                                                    text = if (isMsgReasoningOpen) {
                                                        "▾ Reasoning Trace (${msg.reasoningText.length} chars)"
                                                    } else {
                                                        "▸ Reasoning Trace (${msg.reasoningText.length} chars) • Tap to inspect"
                                                    },
                                                    style = InstrumentTypeScale.MonoCode.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 11.sp
                                                    ),
                                                    color = palette.copperPrimary,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    var msgCopied by remember(msg.id) { mutableStateOf(false) }
                                                    LaunchedEffect(msgCopied) {
                                                        if (msgCopied) {
                                                            delay(1500)
                                                            msgCopied = false
                                                        }
                                                    }
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                        modifier = Modifier
                                                            .clickable {
                                                                clipboardManager.setText(AnnotatedString(msg.reasoningText))
                                                                msgCopied = true
                                                            }
                                                            .testTag("copy_msg_reasoning_${msg.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = if (msgCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                                            contentDescription = "Copy Reasoning",
                                                            tint = if (msgCopied) palette.eucalyptusNote else palette.copperPrimary,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Text(
                                                            text = if (msgCopied) "Copied" else "Copy",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (msgCopied) palette.eucalyptusNote else palette.copperPrimary
                                                        )
                                                    }
                                                    if (isMsgReasoningOpen) {
                                                        Text(
                                                            text = if (isMsgReasoningTall) "Compact" else "⤢ Tall",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = palette.eucalyptusNote,
                                                            modifier = Modifier.clickable {
                                                                isMsgReasoningTall = !isMsgReasoningTall
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                            if (isMsgReasoningOpen) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(
                                                            min = 48.dp,
                                                            max = if (isMsgReasoningTall) 320.dp else 150.dp
                                                        )
                                                        .verticalScroll(msgReasoningScroll)
                                                ) {
                                                    Text(
                                                        text = msg.reasoningText,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            fontSize = reasoningTextSize,
                                                            lineHeight = reasoningLineHeight
                                                        ),
                                                        color = palette.textSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                 Spacer(modifier = Modifier.height(6.dp))
                                val baseTextSize = 14.sp
                                val scaledTextSize = (14f * uiState.architectPromptSettings.fontSizeScale).sp
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = scaledTextSize,
                                        lineHeight = (scaledTextSize.value * 1.45f).sp
                                    ),
                                    color = palette.textPrimary
                                )

                                if (msg.proposals.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    val pendingCount = msg.proposals.count { !it.isApplied && !it.isRejected }
                                    if (pendingCount > 1) {
                                        // Batch Confirmation Bar for Multi-Proposal Turn
                                        Surface(
                                            color = palette.surface1,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, palette.copperPrimary.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "$pendingCount PENDING DIFFS",
                                                    style = InstrumentTypeScale.MonoBadge.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.accentCopper
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    TextButton(
                                                        onClick = { viewModel.rejectAllArchitectProposals(msg.id) }
                                                    ) {
                                                        Text(
                                                            text = "Reject All",
                                                            style = InstrumentTypeScale.CaptionLabel,
                                                            color = palette.textSecondary
                                                        )
                                                    }
                                                    Button(
                                                        onClick = { reviewBatchMessageId = msg.id },
                                                        colors = ButtonDefaults.buttonColors(containerColor = palette.copperPrimary),
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier.testTag("apply_all_architect_proposals_${msg.id}")
                                                    ) {
                                                        Icon(
                                                            Icons.Default.CheckCircle,
                                                            contentDescription = null,
                                                            tint = Color(0xFF1A110C),
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = "Review All ($pendingCount)",
                                                            color = Color(0xFF1A110C),
                                                            style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    msg.proposals.forEach { proposal ->
                                        ArchitectProposalCard(
                                            proposal = proposal,
                                            fontSizeScale = uiState.architectPromptSettings.fontSizeScale,
                                            showExplanation = uiState.architectPromptSettings.showDiffExplanation,
                                            onApply = { updatedProposal ->
                                                viewModel.applyArchitectProposal(msg.id, updatedProposal)
                                            },
                                            onReject = { viewModel.rejectArchitectProposal(msg.id, proposal.id) },
                                            onUpdateDraft = { updatedProposal ->
                                                viewModel.updateArchitectProposalDraft(msg.id, updatedProposal)
                                            }
                                        )
                                    }
                                }

                                // Regenerate latest Architect message action
                                if (!msg.isUser && msgIndex == uiState.architectMessages.lastIndex && !uiState.isBusy && uiState.architectMessages.size > 1) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Surface(
                                            color = palette.surface1,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, palette.copperPrimary.copy(alpha = 0.55f)),
                                            modifier = Modifier
                                                .clickable { viewModel.regenerateLatestArchitectMessage() }
                                                .testTag("regenerate_architect_response_button")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Refresh,
                                                    contentDescription = "Regenerate Architect Response",
                                                    tint = palette.copperPrimary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Regenerate",
                                                    style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.copperPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Active thinking indicator card at bottom of chat stream so user always sees immediate feedback
                    if (uiState.isBusy) {
                        Surface(
                            color = palette.bgSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.copperPrimary.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.copperPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Architect is synthesizing proposals...",
                                        style = InstrumentTypeScale.SectionTitle.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = telemetry.stageLabel.ifBlank { uiState.busyStepLabel },
                                        style = InstrumentTypeScale.MonoBadge,
                                        color = palette.copperPrimary
                                    )
                                }
                                Text(
                                    text = "%.1fs".format(elapsedDeciseconds / 10.0),
                                    style = InstrumentTypeScale.MonoCode.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accentSage
                                )
                                Surface(
                                    color = RoseError.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, RoseError.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .clickable(onClick = viewModel::cancelActiveGeneration)
                                        .testTag("architect_stream_card_stop_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.StopCircle,
                                            contentDescription = "Stop Generation",
                                            tint = RoseError,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Stop",
                                            style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                            color = RoseError
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Prompt Composer Row with tucked ✦ quick commands + "/" slash trigger
                var showSlashMenu by remember { mutableStateOf(false) }
                val builtinCommands = remember(activeCard?.name) {
                    listOf(
                        Triple("/why", "Quote canon & compare motives", "Why would ${activeCard?.name ?: "this character"} act this way here? Quote evidence, separate canon from inference, and offer competing interpretations."),
                        Triple("/tighten", "Trim token bloat safely", "Tighten the active entry without losing any canon facts or triggers: "),
                        Triple("/gaps", "Find missing factions or rules", "Find missing rival factions, rules, or locations in this world."),
                        Triple("/audit", "Turn flags into diff cards", "Summarize the latest audit suggestions and draft reversible fixes."),
                        Triple("/folders", "Organize lorebook folders", "Suggest clean folders for my lorebook entries.")
                    )
                }
                val allSlashCommands = remember(builtinCommands, uiState.architectPromptSettings.customQuickPrompts) {
                    builtinCommands + uiState.architectPromptSettings.customQuickPrompts.map {
                        Triple(it.slashCommand, it.label, it.promptTemplate)
                    }
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                    ) {
                        val composerFontSize = (13.5f * uiState.architectPromptSettings.fontSizeScale).sp
                        OutlinedTextField(
                            value = inputPrompt,
                            onValueChange = {
                                inputPrompt = it
                                showSlashMenu = it.startsWith("/")
                            },
                            leadingIcon = {
                                IconButton(
                                    onClick = { showSlashMenu = !showSlashMenu },
                                    modifier = Modifier.testTag("architect_quick_commands_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "Quick commands",
                                        tint = if (showSlashMenu) palette.accentSage else palette.copperPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            placeholder = {
                                Text(
                                    "Ask anything or type / ...",
                                    style = InstrumentTypeScale.CaptionLabel.copy(fontSize = composerFontSize)
                                )
                            },
                            textStyle = InstrumentTypeScale.BodyStandard.copy(fontSize = composerFontSize),
                            minLines = 1,
                            maxLines = 3,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("architect_prompt_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    if (uiState.isBusy) {
                        Button(
                            onClick = viewModel::cancelActiveGeneration,
                            colors = ButtonDefaults.buttonColors(containerColor = RoseError),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("stop_architect_generation_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.StopCircle,
                                contentDescription = "Stop Generation",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Stop",
                                color = Color.White,
                                style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                if (inputPrompt.isNotBlank()) {
                                    viewModel.sendArchitectPrompt(inputPrompt)
                                    inputPrompt = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.copperPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("send_architect_prompt_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = Color(0xFF1A110C)
                            )
                        }
                    }
                    }
                    DropdownMenu(
                        expanded = showSlashMenu,
                        onDismissRequest = { showSlashMenu = false }
                    ) {
                        val query = inputPrompt.trim().lowercase()
                        val filtered = if (query.startsWith("/") && query.length > 1) {
                            allSlashCommands.filter {
                                it.first.lowercase().contains(query) || it.second.lowercase().contains(query)
                            }.ifEmpty { allSlashCommands }
                        } else allSlashCommands
                        filtered.forEach { (cmd, desc, template) ->
                            DropdownMenuItem(
                                text = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            cmd,
                                            style = InstrumentTypeScale.MonoBadge.copy(fontWeight = FontWeight.Bold),
                                            color = palette.accentSage
                                        )
                                        Text(
                                            desc,
                                            style = InstrumentTypeScale.CaptionLabel,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                },
                                onClick = {
                                    inputPrompt = template
                                    showSlashMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showPromptStudioModal) {
            ArchitectPromptStudioModal(
                currentSettings = uiState.architectPromptSettings,
                onSave = { updated ->
                    viewModel.updateArchitectPromptSettings(updated)
                    showPromptStudioModal = false
                },
                onResetDefaults = {
                    viewModel.resetArchitectPromptSettingsToDefault()
                },
                onRunQuickPrompt = { promptText ->
                    showPromptStudioModal = false
                    viewModel.sendArchitectPrompt(promptText)
                },
                onClearChat = {
                    viewModel.clearArchitectHistory()
                    showPromptStudioModal = false
                },
                onDismiss = { showPromptStudioModal = false }
            )
        }

        if (showReviewHistoryDialog) {
            AlertDialog(
                onDismissRequest = { showReviewHistoryDialog = false },
                title = { Text("Review History") },
                text = {
                    val receipts = uiState.reviewReceipts
                    if (receipts.isEmpty()) {
                        Text("No review receipts recorded for this world yet.")
                    } else {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            receipts.forEach { receipt ->
                                val outcomeColor = when (receipt.outcome) {
                                    ReviewOutcome.APPLIED -> palette.accentCopper
                                    ReviewOutcome.CONFLICT -> AmberWarning
                                    ReviewOutcome.FAILED -> MaterialTheme.colorScheme.error
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.borderStrong),
                                    color = palette.surface1,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "${receipt.origin.label} · ${receipt.outcome.label}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = outcomeColor
                                            )
                                            val revLabel = receipt.resultRevision?.let {
                                                "rev ${receipt.baseRevision} → $it"
                                            } ?: "base rev ${receipt.baseRevision}"
                                            Text(
                                                revLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary
                                            )
                                        }
                                        Text(receipt.summary, style = MaterialTheme.typography.bodySmall)
                                        if (!receipt.errorDetail.isNullOrBlank()) {
                                            Text(
                                                receipt.errorDetail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = outcomeColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showReviewHistoryDialog = false }) {
                        Text("Close")
                    }
                }
            )
        }

        if (showContextPreviewDialog) {
            val preview = viewModel.buildArchitectContextPreview()
            AlertDialog(
                onDismissRequest = { showContextPreviewDialog = false },
                title = { Text("Context preview") },
                text = {
                    if (preview == null) {
                        Text("No active world selected.")
                    } else {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Provider: ${preview.providerLabel}", style = MaterialTheme.typography.labelLarge)
                            Text("Model: ${preview.modelId}", style = MaterialTheme.typography.bodySmall)
                            Text("Host: ${preview.hostLabel}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Scope: ${preview.scope.label} · Est. ~${preview.estimatedTokens} tokens",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text("Included:", style = MaterialTheme.typography.labelLarge)
                            preview.includedItems.forEach { item ->
                                Text("• $item", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(preview.omittedNote, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            Text(
                                "Credentials and API keys are never included in prompts or context previews.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentSage
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showContextPreviewDialog = false }) {
                        Text("Close")
                    }
                }
            )
        }
    }
}

/**
 * LumiAgent-inspired Persona, System Instructions & Prefill Customization Studio Modal.
 * Gives the author full control over how the Architect thinks, speaks, and formats proposals.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArchitectPromptStudioModal(
    currentSettings: ArchitectPromptSettings,
    onSave: (ArchitectPromptSettings) -> Unit,
    onResetDefaults: () -> Unit,
    onRunQuickPrompt: (String) -> Unit = {},
    onClearChat: () -> Unit = {},
    onDismiss: () -> Unit,
    initialSectionTab: Int = 0
) {
    val palette = LoreMasterThemeTokens.colors
    var selectedPreset by remember(currentSettings) { mutableStateOf(currentSettings.personaPreset) }
    var personaText by remember(currentSettings) { mutableStateOf(currentSettings.personaPrompt) }
    var systemInstructionsText by remember(currentSettings) { mutableStateOf(currentSettings.systemPromptInstructions) }
    var prefillText by remember(currentSettings) { mutableStateOf(currentSettings.prefillText) }
    var prefillPlacement by remember(currentSettings) { mutableStateOf(currentSettings.prefillPlacement) }
    var savedPersonaTemplates by remember(currentSettings) { mutableStateOf(currentSettings.savedPersonaTemplates) }
    var savedSystemTemplates by remember(currentSettings) { mutableStateOf(currentSettings.savedSystemTemplates) }
    var fontSizeScale by remember(currentSettings) { mutableStateOf(currentSettings.fontSizeScale) }
    var startReasoningCollapsed by remember(currentSettings) { mutableStateOf(currentSettings.startReasoningCollapsed) }
    var autoFollowReasoning by remember(currentSettings) { mutableStateOf(currentSettings.autoFollowReasoning) }
    var keepScreenAwakeDuringAi by remember(currentSettings) { mutableStateOf(currentSettings.keepScreenAwakeDuringAi) }
    var customQuickPrompts by remember(currentSettings) { mutableStateOf(currentSettings.customQuickPrompts) }
    var newSlashCmd by remember { mutableStateOf("") }
    var newSlashLabel by remember { mutableStateOf("") }
    var newSlashPrompt by remember { mutableStateOf("") }
    var showDiffExplanation by remember(currentSettings) { mutableStateOf(currentSettings.showDiffExplanation) }
    var seedReaderPromptText by remember(currentSettings) { mutableStateOf(currentSettings.seedReaderPrompt) }
    var blueprintArchitectPromptText by remember(currentSettings) { mutableStateOf(currentSettings.blueprintArchitectPrompt) }
    var batchForgerPromptText by remember(currentSettings) { mutableStateOf(currentSettings.batchForgerPrompt) }
    var aiAuditorPromptText by remember(currentSettings) { mutableStateOf(currentSettings.aiAuditorPrompt) }
    var canonExpanderPromptText by remember(currentSettings) { mutableStateOf(currentSettings.canonExpanderPrompt) }
    var selectedStagePromptSlot by remember { mutableIntStateOf(0) }
    var activePersonaTemplateId by remember { mutableStateOf<String?>(null) }
    var activeSystemTemplateId by remember { mutableStateOf<String?>(null) }
    var newPersonaTemplateName by remember { mutableStateOf("") }
    var newSystemTemplateName by remember { mutableStateOf("") }
    var studioBannerFeedback by remember { mutableStateOf<String?>(null) }
    var activeSectionTab by remember(initialSectionTab) { mutableIntStateOf(initialSectionTab) } // 0 = Persona, 1 = System Rules, 2 = Prefill, 3 = Display & Quick Prompts, 4 = Stage Prompts

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Surface(
            color = palette.bgCanvas,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier.fillMaxSize().padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Prompt Studio",
                                style = InstrumentTypeScale.SectionHeader,
                                color = palette.textPrimary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onResetDefaults()
                                    val defaults = ArchitectPromptSettings(
                                        savedPersonaTemplates = savedPersonaTemplates,
                                        savedSystemTemplates = savedSystemTemplates
                                    )
                                    selectedPreset = defaults.personaPreset
                                    personaText = defaults.personaPrompt
                                    systemInstructionsText = defaults.systemPromptInstructions
                                    prefillText = defaults.prefillText
                                    prefillPlacement = defaults.prefillPlacement
                                    fontSizeScale = defaults.fontSizeScale
                                    startReasoningCollapsed = defaults.startReasoningCollapsed
                                    autoFollowReasoning = defaults.autoFollowReasoning
                                    keepScreenAwakeDuringAi = defaults.keepScreenAwakeDuringAi
                                    showDiffExplanation = defaults.showDiffExplanation
                                    seedReaderPromptText = defaults.seedReaderPrompt
                                    blueprintArchitectPromptText = defaults.blueprintArchitectPrompt
                                    batchForgerPromptText = defaults.batchForgerPrompt
                                    aiAuditorPromptText = defaults.aiAuditorPrompt
                                    canonExpanderPromptText = defaults.canonExpanderPrompt
                                    studioBannerFeedback = "Restored default Master Persona & Stage Prompts"
                                },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.borderStrong)
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset", style = InstrumentTypeScale.CaptionLabel, color = palette.textSecondary)
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                            }
                        }
                    }

                    studioBannerFeedback?.let { msg ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = palette.accentSage.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.accentSage.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = msg,
                                    style = InstrumentTypeScale.CaptionLabel,
                                    color = palette.accentSage,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Dismiss",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.textSecondary,
                                    modifier = Modifier.clickable { studioBannerFeedback = null }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Section Switcher Tabs: 01 Persona | 02 System Rules | 03 Prefill | 04 Display | 05 Stage Prompts
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val tabs = listOf(
                            "01 Persona" to 0,
                            "02 System" to 1,
                            "03 Prefill" to 2,
                            "04 Display" to 3,
                            "05 Stages" to 4
                        )
                        tabs.forEach { (label, idx) ->
                            val isSelected = activeSectionTab == idx
                            Surface(
                                color = if (isSelected) palette.copperSoft else palette.surface1,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) palette.accentCopper else palette.borderStrong
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeSectionTab = idx }
                                    .testTag("prompt_studio_tab_$idx")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                        color = if (isSelected) palette.accentCopper else palette.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (activeSectionTab) {
                            0 -> {
                                var isPersonaDropdownExpanded by remember { mutableStateOf(false) }
                                val currentPersonaLabel = remember(selectedPreset, activePersonaTemplateId, savedPersonaTemplates) {
                                    val matchedSaved = savedPersonaTemplates.find { it.id == activePersonaTemplateId }
                                    when {
                                        matchedSaved != null -> "${matchedSaved.name} (${if (matchedSaved.id.startsWith("builtin_")) "Built-in" else "Custom"})"
                                        selectedPreset != ArchitectPersonaPreset.CUSTOM -> "${selectedPreset.label} (Built-in)"
                                        else -> "Custom Voice (Active)"
                                    }
                                }

                                Text(
                                    text = "SELECT PERSONA TEMPLATE",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.accentSage
                                )

                                // Unified compact dropdown selector
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        color = palette.surface1,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, palette.borderStrong),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { isPersonaDropdownExpanded = true }
                                            .testTag("persona_template_dropdown_button")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Persona Template",
                                                    style = InstrumentTypeScale.CaptionMeta,
                                                    color = palette.textSecondary
                                                )
                                                Text(
                                                    text = currentPersonaLabel,
                                                    style = InstrumentTypeScale.SubsectionTitle.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.accentCopper
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.ArrowDropDown,
                                                contentDescription = "Expand persona dropdown",
                                                tint = palette.accentCopper
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = isPersonaDropdownExpanded,
                                        onDismissRequest = { isPersonaDropdownExpanded = false },
                                        modifier = Modifier
                                            .fillMaxWidth(0.9f)
                                            .background(palette.bgSurface)
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text("── BUILT-IN PRESETS ──", style = InstrumentTypeScale.MonoBadge, color = palette.textMuted)
                                            },
                                            onClick = {},
                                            enabled = false
                                        )
                                        ArchitectPersonaPreset.entries.filter { it != ArchitectPersonaPreset.CUSTOM }.forEach { preset ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(preset.label, style = InstrumentTypeScale.BodyCopy.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
                                                        Text(preset.subtitle, style = InstrumentTypeScale.CaptionMeta, color = palette.textSecondary)
                                                    }
                                                },
                                                onClick = {
                                                    selectedPreset = preset
                                                    activePersonaTemplateId = null
                                                    personaText = preset.defaultPersonaPrompt
                                                    studioBannerFeedback = "Loaded preset: ${preset.label}"
                                                    isPersonaDropdownExpanded = false
                                                }
                                            )
                                        }

                                        if (savedPersonaTemplates.isNotEmpty()) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text("── SAVED LIBRARY (${savedPersonaTemplates.size}) ──", style = InstrumentTypeScale.MonoBadge, color = palette.accentCopper)
                                                },
                                                onClick = {},
                                                enabled = false
                                            )
                                            savedPersonaTemplates.forEach { tmpl ->
                                                val isBuiltIn = tmpl.id.startsWith("builtin_")
                                                DropdownMenuItem(
                                                    text = {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(tmpl.name, style = InstrumentTypeScale.BodyCopy.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
                                                                Text(
                                                                    text = tmpl.content.lineSequence().firstOrNull()?.take(55) ?: "",
                                                                    style = InstrumentTypeScale.CaptionMeta,
                                                                    color = palette.textSecondary,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                            Text(
                                                                text = if (isBuiltIn) "Stock" else "Custom",
                                                                style = InstrumentTypeScale.MonoBadge,
                                                                color = if (isBuiltIn) palette.accentSage else LuminaGold
                                                            )
                                                        }
                                                    },
                                                    onClick = {
                                                        personaText = tmpl.content
                                                        activePersonaTemplateId = tmpl.id
                                                        newPersonaTemplateName = if (!isBuiltIn) tmpl.name else ""
                                                        selectedPreset = ArchitectPersonaPreset.CUSTOM
                                                        studioBannerFeedback = "Loaded persona: ${tmpl.name}"
                                                        isPersonaDropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Compact Save Custom Persona Library Row
                                Surface(
                                    color = palette.surface1,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, palette.borderStrong),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = newPersonaTemplateName,
                                            onValueChange = { newPersonaTemplateName = it },
                                            placeholder = {
                                                Text(
                                                    "Save current persona as...",
                                                    style = InstrumentTypeScale.CaptionLabel
                                                )
                                            },
                                            singleLine = true,
                                            textStyle = InstrumentTypeScale.CaptionLabel,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("new_persona_template_name_input")
                                        )
                                        Button(
                                            onClick = {
                                                val cleanName = newPersonaTemplateName.trim()
                                                    .ifBlank { "Custom Persona ${savedPersonaTemplates.count { !it.id.startsWith("builtin_") } + 1}" }
                                                val newTmpl = SavedArchitectPromptTemplate(
                                                    name = cleanName,
                                                    targetSlot = "PERSONA",
                                                    content = personaText
                                                )
                                                savedPersonaTemplates = savedPersonaTemplates + newTmpl
                                                activePersonaTemplateId = newTmpl.id
                                                newPersonaTemplateName = ""
                                                studioBannerFeedback = "Saved '$cleanName' to library"
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.copperPrimary),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.testTag("save_new_persona_template_button")
                                        ) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription = null,
                                                tint = Color(0xFF1A110C),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Save",
                                                style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFF1A110C)
                                            )
                                        }
                                        val activeCustom = savedPersonaTemplates.find { it.id == activePersonaTemplateId && !it.id.startsWith("builtin_") }
                                        if (activeCustom != null) {
                                            IconButton(
                                                onClick = {
                                                    savedPersonaTemplates = savedPersonaTemplates.filterNot { it.id == activeCustom.id }
                                                    activePersonaTemplateId = null
                                                    studioBannerFeedback = "Deleted custom persona '${activeCustom.name}'"
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Delete custom persona",
                                                    tint = RoseError,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "ACTIVE PERSONA PROMPT (VOICE, TEMPERAMENT & EDITORIAL LENS)",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.accentCopper
                                )
                                OutlinedTextField(
                                    value = personaText,
                                    onValueChange = {
                                        personaText = it
                                        selectedPreset = ArchitectPersonaPreset.CUSTOM
                                    },
                                    minLines = 10,
                                    maxLines = 20,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("architect_persona_input")
                                )
                            }

                            1 -> {
                                var isSystemDropdownExpanded by remember { mutableStateOf(false) }
                                val currentSystemLabel = remember(activeSystemTemplateId, savedSystemTemplates, systemInstructionsText) {
                                    val matchedSaved = savedSystemTemplates.find { it.id == activeSystemTemplateId }
                                    when {
                                        matchedSaved != null -> "${matchedSaved.name} (${if (matchedSaved.id.startsWith("builtin_")) "Built-in" else "Custom"})"
                                        else -> "Master System Prompt (Active)"
                                    }
                                }

                                Text(
                                    text = "SELECT SYSTEM PROMPT TEMPLATE",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.accentSage
                                )

                                // Unified compact dropdown selector for system rules
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        color = palette.surface1,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, palette.borderStrong),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { isSystemDropdownExpanded = true }
                                            .testTag("system_template_dropdown_button")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "System Prompt Template",
                                                    style = InstrumentTypeScale.CaptionMeta,
                                                    color = palette.textSecondary
                                                )
                                                Text(
                                                    text = currentSystemLabel,
                                                    style = InstrumentTypeScale.SubsectionTitle.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.accentCopper
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.ArrowDropDown,
                                                contentDescription = "Expand system dropdown",
                                                tint = palette.accentCopper
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = isSystemDropdownExpanded,
                                        onDismissRequest = { isSystemDropdownExpanded = false },
                                        modifier = Modifier
                                            .fillMaxWidth(0.9f)
                                            .background(palette.bgSurface)
                                    ) {
                                        if (savedSystemTemplates.isNotEmpty()) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text("── SYSTEM TEMPLATES (${savedSystemTemplates.size}) ──", style = InstrumentTypeScale.MonoBadge, color = palette.accentCopper)
                                                },
                                                onClick = {},
                                                enabled = false
                                            )
                                            savedSystemTemplates.forEach { tmpl ->
                                                val isBuiltIn = tmpl.id.startsWith("builtin_")
                                                DropdownMenuItem(
                                                    text = {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(tmpl.name, style = InstrumentTypeScale.BodyCopy.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
                                                                Text(
                                                                    text = tmpl.content.lineSequence().firstOrNull()?.take(55) ?: "",
                                                                    style = InstrumentTypeScale.CaptionMeta,
                                                                    color = palette.textSecondary,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                            Text(
                                                                text = if (isBuiltIn) "Stock" else "Custom",
                                                                style = InstrumentTypeScale.MonoBadge,
                                                                color = if (isBuiltIn) palette.accentSage else LuminaGold
                                                            )
                                                        }
                                                    },
                                                    onClick = {
                                                        systemInstructionsText = tmpl.content
                                                        activeSystemTemplateId = tmpl.id
                                                        newSystemTemplateName = if (!isBuiltIn) tmpl.name else ""
                                                        studioBannerFeedback = "Loaded system rules: ${tmpl.name}"
                                                        isSystemDropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Compact Save Custom System Prompt Row
                                Surface(
                                    color = palette.surface1,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, palette.borderStrong),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = newSystemTemplateName,
                                            onValueChange = { newSystemTemplateName = it },
                                            placeholder = {
                                                Text(
                                                    "Save current rules as...",
                                                    style = InstrumentTypeScale.CaptionLabel
                                                )
                                            },
                                            singleLine = true,
                                            textStyle = InstrumentTypeScale.CaptionLabel,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("new_system_template_name_input")
                                        )
                                        Button(
                                            onClick = {
                                                val cleanName = newSystemTemplateName.trim()
                                                    .ifBlank { "Custom System Rules ${savedSystemTemplates.count { !it.id.startsWith("builtin_") } + 1}" }
                                                val newTmpl = SavedArchitectPromptTemplate(
                                                    name = cleanName,
                                                    targetSlot = "SYSTEM",
                                                    content = systemInstructionsText
                                                )
                                                savedSystemTemplates = savedSystemTemplates + newTmpl
                                                activeSystemTemplateId = newTmpl.id
                                                newSystemTemplateName = ""
                                                studioBannerFeedback = "Saved '$cleanName' to library"
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.copperPrimary),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.testTag("save_new_system_template_button")
                                        ) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription = null,
                                                tint = Color(0xFF1A110C),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Save",
                                                style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFF1A110C)
                                            )
                                        }
                                        val activeCustomSys = savedSystemTemplates.find { it.id == activeSystemTemplateId && !it.id.startsWith("builtin_") }
                                        if (activeCustomSys != null) {
                                            IconButton(
                                                onClick = {
                                                    savedSystemTemplates = savedSystemTemplates.filterNot { it.id == activeCustomSys.id }
                                                    activeSystemTemplateId = null
                                                    studioBannerFeedback = "Deleted custom rules '${activeCustomSys.name}'"
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Delete custom system rules",
                                                    tint = RoseError,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "ACTIVE SYSTEM INSTRUCTIONS (SURFACE AUTHORITY, LUMIVERSE/V2 SPEC & DIFF RULES)",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.accentCopper
                                )
                                Text(
                                    text = "Defines how the Architect maps requests to Story Pillars (premise/story_pillars), Premise DNA (premise/settings), AI Forge (forge/config), Inclusion Groups (wb/mechanics), Lorebook Entries (wb/entry), and CHARX Cards (char/card).",
                                    style = InstrumentTypeScale.CaptionLabel,
                                    color = palette.textSecondary
                                )
                                OutlinedTextField(
                                    value = systemInstructionsText,
                                    onValueChange = { systemInstructionsText = it },
                                    minLines = 12,
                                    maxLines = 22,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("architect_system_instructions_input")
                                )
                            }

                            2 -> {
                                Text(
                                    text = "PREFILL PLACEMENT",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.accentSage
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ArchitectPrefillPlacement.entries.forEach { placement ->
                                        val isSelected = prefillPlacement == placement
                                        Surface(
                                            color = if (isSelected) palette.copperSoft else palette.surface1,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) palette.accentCopper else palette.borderStrong
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { prefillPlacement = placement }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = placement.label,
                                                    style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isSelected) palette.accentCopper else palette.textPrimary
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = palette.accentCopper,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "OPTIONAL PREFILL / STEERING INSTRUCTION",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.accentCopper
                                )
                                OutlinedTextField(
                                    value = prefillText,
                                    onValueChange = { prefillText = it },
                                    placeholder = {
                                        Text("Optional steering text or response opener...")
                                    },
                                    minLines = 6,
                                    maxLines = 12,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("architect_prefill_input")
                                )
                            }

                            3 -> {
                                Text(
                                    text = "AGENT FONT SIZE CUSTOMIZATION",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.accentCopper
                                )
                                Text(
                                    text = "Adjust the font size of messages and input in the Agent window.",
                                    style = InstrumentTypeScale.CaptionLabel,
                                    color = palette.textSecondary
                                )

                                val fontOptions = listOf(
                                    "Standard (100%)" to 1.0f,
                                    "Medium (+8% Larger)" to 1.08f,
                                    "Large (+18% Larger)" to 1.18f,
                                    "Extra Large (+28%)" to 1.28f
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    fontOptions.forEach { (label, scale) ->
                                        val isSelected = kotlin.math.abs(fontSizeScale - scale) < 0.03f
                                        Surface(
                                            color = if (isSelected) palette.copperSoft else palette.surface1,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) palette.accentCopper else palette.borderStrong
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { fontSizeScale = scale }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = InstrumentTypeScale.CaptionLabel.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                        fontSize = (13f * scale).sp
                                                    ),
                                                    color = if (isSelected) palette.accentCopper else palette.textPrimary
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = palette.accentCopper,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                val unifiedPercent = (fontSizeScale * 100).toInt()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "UNIFIED AGENT & REASONING TEXT SIZE",
                                        style = InstrumentTypeScale.MonoBadge,
                                        color = palette.accentCopper
                                    )
                                    Text(
                                        text = "$unifiedPercent%",
                                        style = InstrumentTypeScale.MonoCode.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accentCopper
                                    )
                                }
                                Text(
                                    text = "One slider adjusts both regular chat messages and reasoning traces together.",
                                    style = InstrumentTypeScale.CaptionLabel,
                                    color = palette.textSecondary
                                )
                                Slider(
                                    value = fontSizeScale,
                                    onValueChange = { fontSizeScale = it },
                                    valueRange = 0.85f..1.45f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = palette.accentCopper,
                                        activeTrackColor = palette.accentCopper
                                    ),
                                    modifier = Modifier.testTag("unified_agent_font_size_slider")
                                )
                                Surface(
                                    color = palette.bgWell,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.borderHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Preview: Agent & reasoning text at $unifiedPercent%",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = (14f * fontSizeScale).sp,
                                            lineHeight = (14f * fontSizeScale * 1.45f).sp
                                        ),
                                        color = palette.textSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "REASONING & BACKGROUND BEHAVIOR",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.accentSage
                                )
                                Surface(
                                    color = palette.surface1,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, palette.borderStrong),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Start reasoning collapsed", style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                                Text("Keep the 2-line telemetry bar compact until tapped.", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                            }
                                            Switch(checked = startReasoningCollapsed, onCheckedChange = { startReasoningCollapsed = it })
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Auto-follow live stream", style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                                Text("Pauses automatically whenever you scroll upward.", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                            }
                                            Switch(checked = autoFollowReasoning, onCheckedChange = { autoFollowReasoning = it })
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Keep screen awake during AI", style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                                Text("Prevents screen dimming during long audits or Forge runs.", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                            }
                                            Switch(checked = keepScreenAwakeDuringAi, onCheckedChange = { keepScreenAwakeDuringAi = it })
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "CUSTOM QUICK COMMANDS (✦ / MENU)",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.accentCopper
                                )
                                Surface(
                                    color = palette.surface1,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, palette.borderStrong),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = newSlashCmd,
                                            onValueChange = { newSlashCmd = it },
                                            placeholder = { Text("/voice", style = InstrumentTypeScale.CaptionLabel) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = newSlashLabel,
                                            onValueChange = { newSlashLabel = it },
                                            placeholder = { Text("Short label (e.g. Voice check)", style = InstrumentTypeScale.CaptionLabel) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = newSlashPrompt,
                                            onValueChange = { newSlashPrompt = it },
                                            placeholder = { Text("Prompt text inserted when selected", style = InstrumentTypeScale.CaptionLabel) },
                                            minLines = 2,
                                            maxLines = 4,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Button(
                                            onClick = {
                                                val slug = newSlashCmd.trim().let { if (it.startsWith("/")) it else "/$it" }
                                                if (slug.length > 1 && newSlashPrompt.isNotBlank()) {
                                                    customQuickPrompts = customQuickPrompts + CustomQuickPrompt(
                                                        slashCommand = slug,
                                                        label = newSlashLabel.trim().ifBlank { slug },
                                                        promptTemplate = newSlashPrompt.trim()
                                                    )
                                                    newSlashCmd = ""
                                                    newSlashLabel = ""
                                                    newSlashPrompt = ""
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.accentSage, contentColor = palette.inkPrimary),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("+ Add Command to ✦ / Menu", fontWeight = FontWeight.Bold)
                                        }
                                        customQuickPrompts.forEach { cmd ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(cmd.slashCommand, style = InstrumentTypeScale.MonoBadge, color = palette.accentSage)
                                                    Text(cmd.label, style = InstrumentTypeScale.CaptionLabel, color = palette.textSecondary)
                                                }
                                                IconButton(onClick = { customQuickPrompts = customQuickPrompts.filterNot { it.id == cmd.id } }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete command", tint = RoseError, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "PROPOSAL DIFF EXPLANATIONS",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.accentSage
                                )
                                Surface(
                                    color = palette.surface1,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, palette.borderStrong),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showDiffExplanation = !showDiffExplanation }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Show Detailed Edit Diff & Reasoning",
                                                style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = "Includes before/after red-green highlights and reasons for changes on each proposal card.",
                                                style = InstrumentTypeScale.CaptionMeta,
                                                color = palette.textSecondary
                                            )
                                        }
                                        Switch(
                                            checked = showDiffExplanation,
                                            onCheckedChange = { showDiffExplanation = it }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "QUICK PROMPTS LAUNCHER",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.accentCopper
                                )
                                Text(
                                    text = "Tap any shortcut below to launch it immediately in the Agent window:",
                                    style = InstrumentTypeScale.CaptionLabel,
                                    color = palette.textSecondary
                                )

                                val quickPrompts = listOf(
                                    "Design custom Story Pillars for this world" to "premise/story_pillars",
                                    "Build a weighted Inclusion Group event deck" to "wb/mechanics",
                                    "Audit & expand trigger keywords" to "audit/keywords",
                                    "Add 3 alternate greetings for active card" to "char/greetings",
                                    "Tune AI Forge modules & token budget" to "forge/config",
                                    "Find missing faction rivalries & entries" to "wb/entry"
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    quickPrompts.forEach { (promptText, tag) ->
                                        Surface(
                                            color = palette.surface1,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, palette.borderStrong),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onSave(
                                                        ArchitectPromptSettings(
                                                            personaPreset = selectedPreset,
                                                            personaPrompt = personaText,
                                                            systemPromptInstructions = systemInstructionsText,
                                                            prefillText = prefillText,
                                                            prefillPlacement = prefillPlacement,
                                                            savedPersonaTemplates = savedPersonaTemplates,
                                                            savedSystemTemplates = savedSystemTemplates,
                                                            fontSizeScale = fontSizeScale,
                                                            reasoningFontSizeScale = fontSizeScale,
                                                            startReasoningCollapsed = startReasoningCollapsed,
                                                            autoFollowReasoning = autoFollowReasoning,
                                                            keepScreenAwakeDuringAi = keepScreenAwakeDuringAi,
                                                            customQuickPrompts = customQuickPrompts,
                                                            showDiffExplanation = showDiffExplanation,
                                                            seedReaderPrompt = seedReaderPromptText,
                                                            blueprintArchitectPrompt = blueprintArchitectPromptText,
                                                            batchForgerPrompt = batchForgerPromptText,
                                                            aiAuditorPrompt = aiAuditorPromptText,
                                                            canonExpanderPrompt = canonExpanderPromptText
                                                        )
                                                    )
                                                    onRunQuickPrompt(promptText)
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = promptText,
                                                    style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.textPrimary,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Surface(
                                                    color = palette.copperSoft,
                                                    shape = RoundedCornerShape(4.dp),
                                                    border = BorderStroke(1.dp, palette.accentCopper.copy(alpha = 0.4f))
                                                ) {
                                                    Text(
                                                        text = tag,
                                                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 8.5.sp),
                                                        color = palette.accentCopper,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = onClearChat,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Clear Agent Chat History", color = palette.textSecondary)
                                }
                            }

                            4 -> {
                                val stageSlots = listOf(
                                    Triple(0, "Stage 1: Seed Reader & Concept Expander", "Extracts only genuine in-world nouns, expands raw ideas into rich setting prose, and classifies entities."),
                                    Triple(1, "Stage 2: Blueprint Architect", "Designs the non-overlapping lorebook entry plan from active Stage 1 Core Entities without mislabeling locations/magic as [NPC]."),
                                    Triple(2, "Stage 3: Batch Entry Forger & Finisher", "Writes atmospheric SillyTavern/Lumiverse entries with clean bare trigger keys and zero parenthetical glosses."),
                                    Triple(3, "Station 4A: AI Deep Auditor (\"The Doctor\")", "Scans existing lorebooks for contradictions, duplicate/redundant entries, miscategorized [NPC] tags, and dirty trigger keys."),
                                    Triple(4, "Station 4B: Canon Expander (\"The Builder\")", "Reads established canon and proposes net-new missing world pillars, rival factions, and unmapped lore entries.")
                                )

                                Text(
                                    text = "TAILORED STAGE SYSTEM PROMPTS",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.accentSage
                                )
                                Text(
                                    text = "Select a stage to edit its instructions. Deep Audit adds guidance for the selected runtime and the current review phase.",
                                    style = InstrumentTypeScale.CaptionLabel,
                                    color = palette.textSecondary
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    stageSlots.forEach { (slotIdx, title, desc) ->
                                        val isSelected = selectedStagePromptSlot == slotIdx
                                        Surface(
                                            color = if (isSelected) palette.copperSoft else palette.surface1,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) palette.accentCopper else palette.borderStrong
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedStagePromptSlot = slotIdx }
                                                .testTag("stage_prompt_slot_$slotIdx")
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = title,
                                                        style = InstrumentTypeScale.CaptionLabel.copy(fontWeight = FontWeight.Bold),
                                                        color = if (isSelected) palette.accentCopper else palette.textPrimary
                                                    )
                                                    if (isSelected) {
                                                        Text(
                                                            text = "ACTIVE",
                                                            style = InstrumentTypeScale.MonoBadge,
                                                            color = palette.accentCopper
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = desc,
                                                    style = InstrumentTypeScale.CaptionMeta,
                                                    color = palette.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }

                                val activeStageTitle = stageSlots.getOrNull(selectedStagePromptSlot)?.second ?: "Stage Prompt"
                                val activePromptValue = when (selectedStagePromptSlot) {
                                    0 -> seedReaderPromptText
                                    1 -> blueprintArchitectPromptText
                                    2 -> batchForgerPromptText
                                    3 -> aiAuditorPromptText
                                    else -> canonExpanderPromptText
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = activeStageTitle.uppercase(),
                                        style = InstrumentTypeScale.MonoBadge,
                                        color = palette.accentCopper,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            val defaults = ArchitectPromptSettings()
                                            when (selectedStagePromptSlot) {
                                                0 -> seedReaderPromptText = defaults.seedReaderPrompt
                                                1 -> blueprintArchitectPromptText = defaults.blueprintArchitectPrompt
                                                2 -> batchForgerPromptText = defaults.batchForgerPrompt
                                                3 -> aiAuditorPromptText = defaults.aiAuditorPrompt
                                                else -> canonExpanderPromptText = defaults.canonExpanderPrompt
                                            }
                                            studioBannerFeedback = "Reset $activeStageTitle to built-in default"
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, palette.borderStrong),
                                        modifier = Modifier.testTag("reset_single_stage_prompt_button")
                                    ) {
                                        Icon(
                                            Icons.Default.Refresh,
                                            contentDescription = null,
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Reset Stage",
                                            style = InstrumentTypeScale.CaptionLabel,
                                            color = palette.textSecondary
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = activePromptValue,
                                    onValueChange = { updated ->
                                        when (selectedStagePromptSlot) {
                                            0 -> seedReaderPromptText = updated
                                            1 -> blueprintArchitectPromptText = updated
                                            2 -> batchForgerPromptText = updated
                                            3 -> aiAuditorPromptText = updated
                                            else -> canonExpanderPromptText = updated
                                        }
                                    },
                                    minLines = 12,
                                    maxLines = 24,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("stage_prompt_editor_input")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel", color = palette.textSecondary)
                        }
                        Button(
                            onClick = {
                                onSave(
                                    ArchitectPromptSettings(
                                        personaPreset = selectedPreset,
                                        personaPrompt = personaText,
                                        systemPromptInstructions = systemInstructionsText,
                                        prefillText = prefillText,
                                        prefillPlacement = prefillPlacement,
                                        savedPersonaTemplates = savedPersonaTemplates,
                                        savedSystemTemplates = savedSystemTemplates,
                                        fontSizeScale = fontSizeScale,
                                        reasoningFontSizeScale = fontSizeScale,
                                        startReasoningCollapsed = startReasoningCollapsed,
                                        autoFollowReasoning = autoFollowReasoning,
                                        keepScreenAwakeDuringAi = keepScreenAwakeDuringAi,
                                        customQuickPrompts = customQuickPrompts,
                                        showDiffExplanation = showDiffExplanation,
                                        seedReaderPrompt = seedReaderPromptText,
                                        blueprintArchitectPrompt = blueprintArchitectPromptText,
                                        batchForgerPrompt = batchForgerPromptText,
                                        aiAuditorPrompt = aiAuditorPromptText,
                                        canonExpanderPrompt = canonExpanderPromptText
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.copperPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.6f)
                                .testTag("save_architect_prompt_studio_button")
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = Color(0xFF1A110C),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Save Settings",
                                color = Color(0xFF1A110C),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArchitectProposalCard(
    proposal: ArchitectProposal,
    fontSizeScale: Float = 1.0f,
    showExplanation: Boolean = true,
    onApply: (ArchitectProposal) -> Unit,
    onReject: () -> Unit,
    onUpdateDraft: (ArchitectProposal) -> Unit = {}
) {
    val palette = LoreMasterThemeTokens.colors
    val resolvedSurface = proposal.surfacePath.ifBlank { proposal.actionType.surfaceTag }
    val scaledBodyFontSize = (13f * fontSizeScale).sp
    val scaledMonoFontSize = (12f * fontSizeScale).sp

    var isEditingDraft by remember(proposal.id) { mutableStateOf(false) }
    var draftEntryTitle by remember(proposal.id, proposal.proposedEntry, proposal.entryFieldUpdates) {
        mutableStateOf(
            proposal.entryFieldUpdates["comment"]
                ?: proposal.proposedEntry?.comment
                ?: proposal.title
        )
    }
    var draftEntryKeys by remember(proposal.id, proposal.proposedEntry, proposal.entryFieldUpdates, proposal.keywordAdditions) {
        mutableStateOf(
            when {
                proposal.keywordAdditions.isNotEmpty() -> proposal.keywordAdditions.joinToString(", ")
                proposal.entryFieldUpdates.containsKey("key") -> proposal.entryFieldUpdates["key"].orEmpty()
                proposal.proposedEntry != null -> proposal.proposedEntry.key.joinToString(", ")
                else -> ""
            }
        )
    }
    var draftBodyText by remember(proposal.id, proposal.proposedEntry, proposal.entryFieldUpdates, proposal.cardFieldUpdates, proposal.newAlternateGreetings) {
        mutableStateOf(
            when {
                proposal.entryFieldUpdates.containsKey("content") -> proposal.entryFieldUpdates["content"].orEmpty()
                proposal.proposedEntry != null -> proposal.proposedEntry.content
                proposal.cardFieldUpdates.isNotEmpty() -> proposal.cardFieldUpdates.values.firstOrNull().orEmpty()
                proposal.proposedCard != null -> proposal.proposedCard.description
                proposal.newAlternateGreetings.isNotEmpty() -> proposal.newAlternateGreetings.joinToString("\n\n---\n\n")
                else -> proposal.afterPreview
            }
        )
    }

    val canEditDraft = !proposal.isApplied && !proposal.isRejected && (
        proposal.actionType == ArchitectActionType.CREATE_ENTRY ||
            proposal.actionType == ArchitectActionType.UPDATE_ENTRY ||
            proposal.actionType == ArchitectActionType.EXPAND_ENTRY_KEYWORDS ||
            proposal.actionType == ArchitectActionType.CREATE_CHARACTER_CARD ||
            proposal.actionType == ArchitectActionType.UPDATE_CHARACTER_CARD ||
            proposal.actionType == ArchitectActionType.ADD_ALTERNATE_GREETINGS ||
            proposal.actionType == ArchitectActionType.REPLACE_ALTERNATE_GREETINGS
        )

    fun buildEditedProposal(): ArchitectProposal {
        if (!canEditDraft) return proposal
        val parsedKeys = draftEntryKeys.split(",", "\n").map { it.trim() }.filter { it.isNotEmpty() }
        return when (proposal.actionType) {
            ArchitectActionType.CREATE_ENTRY, ArchitectActionType.UPDATE_ENTRY -> {
                val updatedEntry = proposal.proposedEntry?.copy(
                    comment = draftEntryTitle.trim().ifBlank { proposal.proposedEntry.comment },
                    key = if (parsedKeys.isNotEmpty()) parsedKeys else proposal.proposedEntry.key,
                    content = draftBodyText
                )
                val nextUpdates = proposal.entryFieldUpdates.toMutableMap().apply {
                    if (draftEntryTitle.isNotBlank()) put("comment", draftEntryTitle.trim())
                    if (parsedKeys.isNotEmpty()) put("key", parsedKeys.joinToString(", "))
                    put("content", draftBodyText)
                }
                proposal.copy(
                    proposedEntry = updatedEntry,
                    entryFieldUpdates = nextUpdates,
                    afterPreview = draftBodyText.take(240)
                )
            }
            ArchitectActionType.EXPAND_ENTRY_KEYWORDS -> {
                proposal.copy(
                    keywordAdditions = parsedKeys,
                    afterPreview = parsedKeys.joinToString(", ")
                )
            }
            ArchitectActionType.CREATE_CHARACTER_CARD -> {
                val updatedCard = proposal.proposedCard?.copy(
                    name = draftEntryTitle.trim().ifBlank { proposal.proposedCard.name },
                    description = draftBodyText
                )
                proposal.copy(
                    proposedCard = updatedCard,
                    afterPreview = draftBodyText.take(240)
                )
            }
            ArchitectActionType.UPDATE_CHARACTER_CARD -> {
                val firstKey = proposal.cardFieldUpdates.keys.firstOrNull() ?: "description"
                val nextMap = proposal.cardFieldUpdates.toMutableMap().apply {
                    put(firstKey, draftBodyText)
                }
                proposal.copy(
                    cardFieldUpdates = nextMap,
                    afterPreview = draftBodyText.take(240)
                )
            }
            ArchitectActionType.ADD_ALTERNATE_GREETINGS, ArchitectActionType.REPLACE_ALTERNATE_GREETINGS -> {
                val greetings = draftBodyText.split("\n---\n", "\n\n---\n\n").map { it.trim() }.filter { it.isNotEmpty() }
                proposal.copy(
                    newAlternateGreetings = greetings,
                    afterPreview = greetings.firstOrNull()?.take(240).orEmpty()
                )
            }
            else -> proposal
        }
    }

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = palette.surface1,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, palette.borderStrong)
                    ) {
                        Text(
                            text = resolvedSurface,
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.5.sp),
                            color = palette.accentSage,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = proposal.actionType.label.uppercase(),
                        style = InstrumentTypeScale.MonoCode.copy(fontWeight = FontWeight.Bold),
                        color = palette.copperPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (canEditDraft) {
                        Surface(
                            color = if (isEditingDraft) palette.copperSoft else palette.surface1,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (isEditingDraft) palette.accentCopper else palette.borderStrong),
                            modifier = Modifier
                                .clickable { isEditingDraft = !isEditingDraft }
                                .testTag("edit_architect_proposal_${proposal.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit proposal draft",
                                    tint = if (isEditingDraft) palette.accentCopper else palette.textSecondary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isEditingDraft) "CLOSE EDIT" else "EDIT DRAFT",
                                    style = InstrumentTypeScale.MonoCode.copy(fontWeight = FontWeight.Bold),
                                    color = if (isEditingDraft) palette.accentCopper else palette.textSecondary
                                )
                            }
                        }
                    }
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
                                        text = "APPLIED",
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
                                    text = "CONFIRM DIFF",
                                    style = InstrumentTypeScale.MonoCode.copy(fontWeight = FontWeight.Bold),
                                    color = palette.warningText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = proposal.title,
                style = InstrumentTypeScale.DisplayMedium.copy(
                    fontSize = ((MaterialTheme.typography.titleSmall.fontSize.value) * fontSizeScale).sp
                ),
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            if (showExplanation && proposal.summary.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = palette.copperSoft,
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, palette.accentCopper.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "WHY",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                            color = palette.accentCopper,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = proposal.summary,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = scaledBodyFontSize,
                            lineHeight = (scaledBodyFontSize.value * 1.4f).sp
                        ),
                        color = palette.textSecondary
                    )
                }
            }

            // High-Visibility Diff Inspection Box (Shows exact BEFORE vs AFTER state)
            if (proposal.beforePreview.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = palette.dangerSoft,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.dangerText.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "ORIGINAL / BEFORE",
                                style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = palette.dangerText
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "- ${proposal.beforePreview}",
                            style = InstrumentTypeScale.MonoCode.copy(fontSize = scaledMonoFontSize),
                            color = palette.dangerText
                        )
                    }
                }
            }

            if (isEditingDraft && canEditDraft) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = palette.surface1,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.accentCopper.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "INLINE PROPOSAL DRAFT EDITOR",
                            style = InstrumentTypeScale.MonoBadge,
                            color = palette.accentCopper
                        )
                        if (proposal.actionType == ArchitectActionType.CREATE_ENTRY ||
                            proposal.actionType == ArchitectActionType.UPDATE_ENTRY ||
                            proposal.actionType == ArchitectActionType.CREATE_CHARACTER_CARD
                        ) {
                            OutlinedTextField(
                                value = draftEntryTitle,
                                onValueChange = { draftEntryTitle = it },
                                label = { Text("Entry Title / Name", style = InstrumentTypeScale.CaptionLabel) },
                                singleLine = true,
                                textStyle = InstrumentTypeScale.CaptionLabel,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("proposal_draft_title_input_${proposal.id}")
                            )
                        }
                        if (proposal.actionType == ArchitectActionType.CREATE_ENTRY ||
                            proposal.actionType == ArchitectActionType.UPDATE_ENTRY ||
                            proposal.actionType == ArchitectActionType.EXPAND_ENTRY_KEYWORDS
                        ) {
                            OutlinedTextField(
                                value = draftEntryKeys,
                                onValueChange = { draftEntryKeys = it },
                                label = { Text("Trigger Keywords (comma-separated)", style = InstrumentTypeScale.CaptionLabel) },
                                singleLine = true,
                                textStyle = InstrumentTypeScale.CaptionLabel.copy(fontFamily = JetBrainsMonoFontFamily),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("proposal_draft_keys_input_${proposal.id}")
                            )
                        }
                        if (proposal.actionType != ArchitectActionType.EXPAND_ENTRY_KEYWORDS) {
                            OutlinedTextField(
                                value = draftBodyText,
                                onValueChange = { draftBodyText = it },
                                label = { Text("Proposed Content / Field Value", style = InstrumentTypeScale.CaptionLabel) },
                                minLines = 4,
                                maxLines = 10,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("proposal_draft_body_input_${proposal.id}")
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(
                                onClick = {
                                    onUpdateDraft(buildEditedProposal())
                                    isEditingDraft = false
                                }
                            ) {
                                Text("Save Draft Edits", color = palette.accentCopper, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Rich preview for Story Pillars proposals
            if (proposal.proposedStoryPillars.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    proposal.proposedStoryPillars.forEach { pillar ->
                        Surface(
                            color = palette.eucalyptusSoft,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.eucalyptusNote.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "+ PILLAR: ${pillar.title}",
                                        style = InstrumentTypeScale.MonoCode.copy(fontWeight = FontWeight.Bold),
                                        color = palette.eucalyptusNote
                                    )
                                    Text(
                                        text = "${pillar.categoryHint} · ${pillar.targetModule.label.uppercase()}",
                                        style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp),
                                        color = palette.accentCopper
                                    )
                                }
                                if (pillar.content.isNotBlank()) {
                                    Text(
                                        text = pillar.content,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (proposal.newAlternateGreetings.isNotEmpty()) {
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
                    border = BorderStroke(1.dp, palette.eucalyptusNote.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = "PROPOSED / AFTER",
                            style = InstrumentTypeScale.MonoBadge.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = palette.eucalyptusNote
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "+ ${proposal.afterPreview}",
                            style = InstrumentTypeScale.MonoCode.copy(fontSize = scaledMonoFontSize),
                            color = palette.eucalyptusNote
                        )
                    }
                }
            }

            if (!proposal.isApplied && !proposal.isRejected) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { onApply(buildEditedProposal()) },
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
                                ArchitectActionType.ADD_STORY_PILLARS ->
                                    "Add ${proposal.proposedStoryPillars.size.coerceAtLeast(1)} Story Pillar(s)"
                                ArchitectActionType.REPLACE_STORY_PILLARS ->
                                    "Replace Story Pillars"
                                ArchitectActionType.UPDATE_PREMISE_SETTINGS ->
                                    "Apply Premise & Canon Settings"
                                ArchitectActionType.TUNE_FORGE_CONFIG ->
                                    "Apply Forge Config"
                                ArchitectActionType.ADD_BLUEPRINT_PLANS ->
                                    "Add ${proposal.proposedBlueprintPlans.size.coerceAtLeast(1)} Blueprint Plan(s)"
                                ArchitectActionType.CREATE_INCLUSION_GROUP_SYSTEM ->
                                    "Create Inclusion Group (${proposal.proposedEntriesBatch.size.coerceAtLeast(1)} Entries)"
                                ArchitectActionType.EXPAND_ENTRY_KEYWORDS ->
                                    "Add ${proposal.keywordAdditions.size.coerceAtLeast(1)} Keyword(s)"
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
@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ConnectionProfilesModal(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    onDismiss: () -> Unit
) {
    val activeProfile = uiState.activeConnectionProfile
    var editingProfile by remember(activeProfile.id) { mutableStateOf(activeProfile) }
    var showApiKey by remember { mutableStateOf(false) }
    var modelSearchQuery by remember { mutableStateOf("") }
    var filterSubscriptionOnlyLocal by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val apiKeyBringIntoView = remember { BringIntoViewRequester() }
    val modelIdBringIntoView = remember { BringIntoViewRequester() }
    val modelSearchBringIntoView = remember { BringIntoViewRequester() }

    // Auto-pull NanoGPT models when switching to or opening a NanoGPT profile if none are loaded yet
    LaunchedEffect(editingProfile.providerType) {
        if (editingProfile.providerType == AiProviderType.NANOGPT &&
            uiState.fetchedProviderModels.isEmpty() &&
            !uiState.isFetchingModels
        ) {
            viewModel.fetchProviderModels(editingProfile, uiState.selectedNanoGptFilter)
        }
    }

    val filteredModels = remember(
        uiState.fetchedProviderModels,
        modelSearchQuery,
        filterSubscriptionOnlyLocal,
        editingProfile.providerType
    ) {
        val q = modelSearchQuery.trim().lowercase()
        uiState.fetchedProviderModels.filter { model ->
            val matchesSub = !filterSubscriptionOnlyLocal ||
                editingProfile.providerType != AiProviderType.NANOGPT ||
                model.isSubscriptionIncluded
            val matchesQuery = q.isEmpty() ||
                model.id.lowercase().contains(q) ||
                model.name.lowercase().contains(q) ||
                model.ownedBy.lowercase().contains(q) ||
                model.description.lowercase().contains(q)
            matchesSub && matchesQuery
        }
    }

    var showAllModelsInList by remember(modelSearchQuery, uiState.selectedNanoGptFilter) { mutableStateOf(false) }

    BackHandler {
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 10.dp)
            .imePadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. Pinned Top Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI Connection Profiles & BYOK",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Built-in Gemini, NanoGPT, OpenRouter, AI Studio & custom APIs",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            viewModel.saveConnectionProfile(editingProfile)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = "Save",
                            color = ObsidianAbyss,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ObsidianBorder)
                )

                // 2. Scrollable Middle Form Body (strictly bounded between Pinned Header & Pinned Footer)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Saved Profiles Selector
                    Text(
                        text = "Saved Profiles (${uiState.connectionProfiles.size}):",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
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
                                    name = "NanoGPT Profile ${uiState.connectionProfiles.size + 1}",
                                    providerType = AiProviderType.NANOGPT,
                                    baseUrl = AiProviderType.NANOGPT.defaultBaseUrl,
                                    modelId = AiProviderType.NANOGPT.defaultModel
                                )
                                editingProfile = newProf
                                viewModel.saveConnectionProfile(newProf)
                            },
                            label = { Text("+ New Profile") }
                        )
                    }

                    // Provider Configuration Card
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp)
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
                                            val updated = editingProfile.copy(
                                                providerType = pType,
                                                baseUrl = pType.defaultBaseUrl,
                                                modelId = pType.defaultModel
                                            )
                                            editingProfile = updated
                                            if (pType == AiProviderType.NANOGPT) {
                                                viewModel.fetchProviderModels(updated, uiState.selectedNanoGptFilter)
                                            }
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

                            if (editingProfile.providerType == AiProviderType.BUILT_IN_GEMINI && !com.example.ai.isFirebaseAvailable()) {
                                Surface(
                                    color = AmberWarning.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.65f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Standalone APK Mode: Built-in Firebase AI is disabled outside preview builds. Choose NanoGPT, OpenRouter, Google AI Studio (Direct Key), or Custom OpenAI above to use your own API key directly.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberWarning,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            if (editingProfile.providerType != AiProviderType.BUILT_IN_GEMINI) {
                                OutlinedTextField(
                                    value = editingProfile.baseUrl,
                                    onValueChange = { editingProfile = editingProfile.copy(baseUrl = it) },
                                    label = { Text("API Base URL") },
                                    placeholder = { Text(editingProfile.providerType.defaultBaseUrl) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bringIntoViewRequester(apiKeyBringIntoView)
                                ) {
                                    OutlinedTextField(
                                        value = editingProfile.apiKey,
                                        onValueChange = { editingProfile = editingProfile.copy(apiKey = it) },
                                        label = { Text("${editingProfile.providerType.label} API Key (Stored Locally)") },
                                        placeholder = { Text("sk-or-v1-... or NanoGPT key") },
                                        singleLine = true,
                                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                        modifier = Modifier
                                            .weight(1f)
                                            .onFocusEvent { focusState ->
                                                if (focusState.isFocused) {
                                                    coroutineScope.launch {
                                                        delay(180)
                                                        apiKeyBringIntoView.bringIntoView()
                                                    }
                                                }
                                            }
                                            .testTag("byok_api_key_input")
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    TextButton(onClick = { showApiKey = !showApiKey }) {
                                        Text(if (showApiKey) "Hide" else "Show")
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            editingProfile = editingProfile.copy(sessionOnlyApiKey = !editingProfile.sessionOnlyApiKey)
                                        }
                                        .padding(top = 2.dp)
                                ) {
                                    Checkbox(
                                        checked = editingProfile.sessionOnlyApiKey,
                                        onCheckedChange = { editingProfile = editingProfile.copy(sessionOnlyApiKey = it) }
                                    )
                                    Column {
                                        Text(
                                            text = "Session-only key (keep in RAM only)",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Saved keys use Android Keystore AES-256-GCM encryption and are excluded from backups.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Model ID Input (with BringIntoView so soft keyboard never hides what user is typing)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(modelIdBringIntoView)
                            ) {
                                OutlinedTextField(
                                    value = editingProfile.modelId,
                                    onValueChange = { editingProfile = editingProfile.copy(modelId = it) },
                                    label = { Text("Model ID") },
                                    placeholder = { Text(editingProfile.providerType.defaultModel) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusEvent { focusState ->
                                            if (focusState.isFocused) {
                                                coroutineScope.launch {
                                                    delay(180)
                                                    modelIdBringIntoView.bringIntoView()
                                                }
                                            }
                                        }
                                        .testTag("byok_model_id_input")
                                )
                            }

                            // Live Model Catalog & NanoGPT Subscription Filters
                            Surface(
                                color = ObsidianElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (editingProfile.providerType == AiProviderType.NANOGPT) {
                                                    "NanoGPT Live Model Catalog & Subscription Filters"
                                                } else {
                                                    "Live Provider Model Catalog"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = LuminaCyan,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (editingProfile.providerType == AiProviderType.NANOGPT) {
                                                    uiState.selectedNanoGptFilter.description
                                                } else {
                                                    "Pull available models directly from ${editingProfile.providerType.label}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.fetchProviderModels(
                                                    profile = editingProfile,
                                                    filter = uiState.selectedNanoGptFilter
                                                )
                                            },
                                            enabled = !uiState.isFetchingModels,
                                            modifier = Modifier.testTag("pull_provider_models_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "Pull Models",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (uiState.isFetchingModels) "Pulling..." else "Pull Models",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }

                                    // Subscription Filters specifically for NanoGPT
                                    if (editingProfile.providerType == AiProviderType.NANOGPT) {
                                        Text(
                                            text = "NanoGPT Subscription Tier Filter:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            NanoGptModelFilter.entries.forEach { filterOption ->
                                                val isSelected = uiState.selectedNanoGptFilter == filterOption
                                                FilterChip(
                                                    selected = isSelected,
                                                    onClick = {
                                                        if (filterOption == NanoGptModelFilter.SUBSCRIPTION_ONLY) {
                                                            filterSubscriptionOnlyLocal = false
                                                        }
                                                        viewModel.setNanoGptModelFilter(editingProfile, filterOption)
                                                    },
                                                    label = {
                                                        Text(
                                                            text = filterOption.label,
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("nanogpt_filter_${filterOption.name.lowercase()}")
                                                )
                                            }
                                            if (uiState.selectedNanoGptFilter != NanoGptModelFilter.SUBSCRIPTION_ONLY &&
                                                uiState.selectedNanoGptFilter != NanoGptModelFilter.PAID_ONLY
                                            ) {
                                                FilterChip(
                                                    selected = filterSubscriptionOnlyLocal,
                                                    onClick = { filterSubscriptionOnlyLocal = !filterSubscriptionOnlyLocal },
                                                    label = {
                                                        Text(
                                                            text = "Sub Badge Only",
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("nanogpt_sub_badge_only_chip")
                                                )
                                            }
                                        }
                                    }

                                    if (!uiState.modelFetchStatusMessage.isNullOrBlank()) {
                                        Text(
                                            text = uiState.modelFetchStatusMessage,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (uiState.modelFetchStatusMessage.startsWith("⚠️")) AmberWarning else EmeraldSuccess
                                        )
                                    }

                                    if (uiState.fetchedProviderModels.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .bringIntoViewRequester(modelSearchBringIntoView)
                                        ) {
                                            OutlinedTextField(
                                                value = modelSearchQuery,
                                                onValueChange = { modelSearchQuery = it },
                                                label = { Text("Search / Filter Pulled Models (${filteredModels.size}/${uiState.fetchedProviderModels.size})") },
                                                placeholder = { Text("e.g. deepseek, claude, glm, kimi, gemini...") },
                                                singleLine = true,
                                                trailingIcon = {
                                                    if (modelSearchQuery.isNotEmpty()) {
                                                        IconButton(onClick = { modelSearchQuery = "" }) {
                                                            Icon(Icons.Default.Close, contentDescription = "Clear filter")
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .onFocusEvent { focusState ->
                                                        if (focusState.isFocused) {
                                                            coroutineScope.launch {
                                                                delay(180)
                                                                modelSearchBringIntoView.bringIntoView()
                                                            }
                                                        }
                                                    }
                                                    .testTag("nanogpt_model_search_input")
                                            )
                                        }

                                        val displayedModels = if (showAllModelsInList) {
                                            filteredModels
                                        } else {
                                            filteredModels.take(15)
                                        }

                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (filteredModels.isEmpty()) {
                                                Text(
                                                    text = "No models match '${modelSearchQuery}'. Clear the search or switch subscription filters.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextMuted,
                                                    modifier = Modifier.padding(vertical = 6.dp)
                                                )
                                            } else {
                                                displayedModels.forEach { modelInfo ->
                                                    val isCurrentModel = editingProfile.modelId == modelInfo.id
                                                    Surface(
                                                        color = if (isCurrentModel) IrisPrimary.copy(alpha = 0.22f) else ObsidianCard,
                                                        shape = RoundedCornerShape(8.dp),
                                                        border = BorderStroke(
                                                            1.dp,
                                                            if (isCurrentModel) LuminaCyan else ObsidianBorder
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                editingProfile = editingProfile.copy(modelId = modelInfo.id)
                                                            }
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                    modifier = Modifier.fillMaxWidth()
                                                                ) {
                                                                    Text(
                                                                        text = modelInfo.id,
                                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                                            fontFamily = JetBrainsMonoFontFamily
                                                                        ),
                                                                        color = if (isCurrentModel) LuminaCyan else TextPrimary,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        modifier = Modifier.weight(1f, fill = false)
                                                                    )
                                                                    if (modelInfo.isSubscriptionIncluded) {
                                                                        Surface(
                                                                            color = EmeraldSuccess.copy(alpha = 0.18f),
                                                                            shape = RoundedCornerShape(4.dp),
                                                                            border = BorderStroke(0.5.dp, EmeraldSuccess)
                                                                        ) {
                                                                            Text(
                                                                                text = "SUB",
                                                                                style = MaterialTheme.typography.labelSmall,
                                                                                color = EmeraldSuccess,
                                                                                fontWeight = FontWeight.Bold,
                                                                                maxLines = 1,
                                                                                softWrap = false,
                                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                                            )
                                                                        }
                                                                    }
                                                                    if (modelInfo.contextLength > 0) {
                                                                        val ctxLabel = if (modelInfo.contextLength >= 1000) {
                                                                            "${modelInfo.contextLength / 1000}k ctx"
                                                                        } else {
                                                                            "${modelInfo.contextLength} ctx"
                                                                        }
                                                                        Text(
                                                                            text = ctxLabel,
                                                                            style = MaterialTheme.typography.labelSmall,
                                                                            color = TextMuted,
                                                                            maxLines = 1,
                                                                            softWrap = false
                                                                        )
                                                                    }
                                                                }
                                                                val subtitleParts = buildList {
                                                                    if (modelInfo.name.isNotBlank() && modelInfo.name != modelInfo.id) {
                                                                        add(modelInfo.name)
                                                                    }
                                                                    if (modelInfo.ownedBy.isNotBlank()) {
                                                                        add(modelInfo.ownedBy)
                                                                    }
                                                                }
                                                                if (subtitleParts.isNotEmpty()) {
                                                                    Text(
                                                                        text = subtitleParts.joinToString(" • "),
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        color = TextMuted,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                }
                                                            }
                                                            if (isCurrentModel) {
                                                                Icon(
                                                                    imageVector = Icons.Default.CheckCircle,
                                                                    contentDescription = "Selected model",
                                                                    tint = LuminaCyan,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                if (filteredModels.size > 15) {
                                                    TextButton(
                                                        onClick = { showAllModelsInList = !showAllModelsInList },
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text(
                                                            text = if (showAllModelsInList) {
                                                                "Show Fewer Models"
                                                            } else {
                                                                "Show All ${filteredModels.size} Matching Models"
                                                            },
                                                            color = LuminaCyan
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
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

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = editingProfile.useAutoMaxTokens,
                                    onCheckedChange = { editingProfile = editingProfile.copy(useAutoMaxTokens = it) }
                                )
                                Text(
                                    text = "Auto Output Cap (use model max — 65K–131K+ for GLM-5.4 / Kimi K3.2 / DeepSeek V4.1)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }

                            if (!editingProfile.useAutoMaxTokens) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Max Out: ${editingProfile.maxTokens / 1024}K",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        modifier = Modifier.width(96.dp)
                                    )
                                    Slider(
                                        value = editingProfile.maxTokens.coerceIn(4096, 131072).toFloat(),
                                        onValueChange = { editingProfile = editingProfile.copy(maxTokens = (it.toInt() / 4096) * 4096) },
                                        valueRange = 4096f..131072f,
                                        colors = SliderDefaults.colors(thumbColor = LuminaCyan, activeTrackColor = LuminaCyan),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }

                // 3. Pinned Bottom Footer (always visible inside safeDrawing container)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ObsidianBorder)
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianSurface)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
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

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.testConnectionProfile(editingProfile) },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("test_connection_profile_button")
                        ) {
                            Text("Test Connection")
                        }
                        Button(
                            onClick = {
                                viewModel.saveConnectionProfile(editingProfile)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("save_connection_profile_button")
                        ) {
                            Text("Save & Activate", color = ObsidianAbyss, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

