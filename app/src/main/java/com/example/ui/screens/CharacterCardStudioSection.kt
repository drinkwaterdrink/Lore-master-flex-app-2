package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CardSlimDownResult
import com.example.model.CharacterCardV2
import com.example.model.CharxAssetDescriptor
import com.example.model.CharxExpressionAsset
import com.example.model.LumiverseCustomAction
import com.example.model.UniverseProject
import com.example.ui.components.KeywordTagEditor
import com.example.ui.components.PorcelainManuscriptCard
import com.example.ui.components.ProgressiveDisclosureAccordion
import com.example.ui.components.TokenMeterChip
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.LoreMasterThemeTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterCardStudioSection(
    project: UniverseProject,
    activeCard: CharacterCardV2?,
    isEditingFullScreen: Boolean = false,
    onSelectCard: (String) -> Unit,
    onOpenCardFullScreen: (String) -> Unit = onSelectCard,
    onCloseCardFullScreen: () -> Unit = {},
    onAddCard: () -> Unit,
    onUpdateCard: (CharacterCardV2) -> Unit,
    onDeleteCard: (String) -> Unit,
    onSyncWithLorebook: (CharacterCardV2) -> Unit,
    onJumpToLoreEntry: (Int) -> Unit,
    slimDownResult: CardSlimDownResult? = null,
    onRunSlimDown: (String) -> Unit = {},
    onApplySlimDown: () -> Unit = {},
    onDismissSlimDown: () -> Unit = {},
    onReplaceCardPortraitBytes: (ByteArray) -> Unit = {},
    onResetCardPortrait: () -> Unit = {}
) {
    val c = LoreMasterThemeTokens.colors
    val cards = project.characterCards

    if (isEditingFullScreen && activeCard != null) {
        BackHandler { onCloseCardFullScreen() }
        FullScreenCharacterCardEditor(
            card = activeCard,
            slimDownResult = slimDownResult,
            onBack = onCloseCardFullScreen,
            onUpdateCard = onUpdateCard,
            onDeleteCard = {
                onDeleteCard(activeCard.id)
                onCloseCardFullScreen()
            },
            onSyncWithLorebook = { onSyncWithLorebook(activeCard) },
            onJumpToLoreEntry = onJumpToLoreEntry,
            onRunSlimDown = { onRunSlimDown(activeCard.id) },
            onApplySlimDown = onApplySlimDown,
            onDismissSlimDown = onDismissSlimDown,
            onReplaceCardPortraitBytes = onReplaceCardPortraitBytes,
            onResetCardPortrait = onResetCardPortrait
        )
        return
    }

    // SPECIMEN-STYLE DIRECTORY FOR CHARX & CCV3 CHARACTER CARDS (.specimen + .entry-shelf)
    val specimenCard = activeCard ?: cards.firstOrNull()

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CHARX / CCV3 PERSONA ARCHIVE",
                    style = InstrumentTypeScale.KickerLabel,
                    color = c.copperPrimary
                )
                Text(
                    text = "Lumiverse .CHARX & CCV3 Cards (${cards.size})",
                    style = InstrumentTypeScale.SubsectionTitle,
                    color = c.textPrimary
                )
            }
            Button(
                onClick = onAddCard,
                colors = ButtonDefaults.buttonColors(containerColor = c.copperPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("add_character_card_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Character Card", tint = Color(0xFF17120E), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Card", color = Color(0xFF17120E), fontWeight = FontWeight.Bold)
            }
        }

        if (cards.isEmpty()) {
            Surface(
                color = c.bgElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, c.borderStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = null,
                        tint = c.copperPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No CHARX or Character Cards Yet",
                        style = InstrumentTypeScale.SubsectionTitle,
                        color = c.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Create a Lumiverse .charx / CCV3 card from scratch, import an existing .charx / PNG / JSON card, or promote any Character entry from your Lorebook.",
                        style = InstrumentTypeScale.BodyCopy,
                        color = c.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onAddCard,
                        colors = ButtonDefaults.buttonColors(containerColor = c.copperPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF17120E), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create First CHARX Card", color = Color(0xFF17120E), fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Warm Porcelain Specimen Card Preview (matches .specimen in prototype)
            if (specimenCard != null) {
                PorcelainManuscriptCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "SELECTED PERSONA · CHARX v${specimenCard.specVersion} · ${specimenCard.estimateTokens()} TOK",
                                style = InstrumentTypeScale.KickerLabel,
                                color = c.paperSub
                            )
                            Text(
                                text = if (specimenCard.linkedLoreEntryUid != null) "LORE #${specimenCard.linkedLoreEntryUid}" else "UNLINKED",
                                style = InstrumentTypeScale.MonoCode,
                                color = c.copperDeep
                            )
                        }

                        Text(
                            text = specimenCard.name.ifBlank { "Untitled Persona" },
                            style = InstrumentTypeScale.SectionHeader,
                            color = c.paperInk
                        )

                        Text(
                            text = "${specimenCard.roleTitle.ifBlank { "Key Figure" }} ${if (specimenCard.factionAffiliation.isNotBlank()) "· ${specimenCard.factionAffiliation}" else ""}",
                            style = InstrumentTypeScale.KickerLabel,
                            color = c.copperDeep
                        )

                        Text(
                            text = specimenCard.description.ifBlank { specimenCard.firstMes }.ifBlank { "Tap Open Card Editor to author persona description, voice cadence, opening scene, and Lumiverse modules." },
                            style = InstrumentTypeScale.EditorialLead,
                            color = c.paperInk,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (specimenCard.tags.isNotEmpty() || specimenCard.expressions.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                specimenCard.tags.take(5).forEach { tag ->
                                    Surface(
                                        color = Color(0x1417141E),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, c.paperRule)
                                    ) {
                                        Text(
                                            text = tag,
                                            style = InstrumentTypeScale.MonoCode,
                                            color = c.paperInk,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Surface(
                                    color = c.copperPrimary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, c.copperDeep.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "${specimenCard.expressions.size} expr · ${specimenCard.lumiverseModules.customActions.size} actions",
                                        style = InstrumentTypeScale.MonoCode,
                                        color = c.copperDeep,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = c.paperRule)

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { onOpenCardFullScreen(specimenCard.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = c.copperPrimary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Open Card Editor",
                                    style = InstrumentTypeScale.MonoCode,
                                    color = Color(0xFF17120E),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = { onSyncWithLorebook(specimenCard) },
                                border = BorderStroke(1.dp, c.paperRule),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (specimenCard.linkedLoreEntryUid != null) "Sync #${specimenCard.linkedLoreEntryUid}" else "Bind Lore",
                                    style = InstrumentTypeScale.MonoCode,
                                    color = c.paperInk
                                )
                            }
                        }
                    }
                }
            }

            // Numbered Index Shelf (.entry-shelf) for Cards
            Surface(
                color = c.bgElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, c.borderStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    cards.forEachIndexed { idx, card ->
                        val isCurrent = specimenCard?.id == card.id
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isCurrent) c.copperPrimary.copy(alpha = 0.10f) else Color.Transparent)
                                .clickable {
                                    onSelectCard(card.id)
                                    onOpenCardFullScreen(card.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("character_card_item_${card.id}")
                        ) {
                            Text(
                                text = (idx + 1).toString().padStart(2, '0'),
                                style = InstrumentTypeScale.MonoCode,
                                color = if (isCurrent) c.copperPrimary else c.textMuted,
                                modifier = Modifier.width(28.dp)
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = card.name.ifBlank { "Unnamed Persona" },
                                        style = InstrumentTypeScale.SubsectionTitle,
                                        color = c.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        color = c.copperPrimary.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = "CHARX v${card.specVersion}",
                                            style = InstrumentTypeScale.KickerLabel,
                                            color = c.copperPrimary,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                    Surface(
                                        color = if (card.linkedLoreEntryUid != null) c.eucalyptusReady.copy(alpha = 0.14f) else c.amberWarn.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = if (card.linkedLoreEntryUid != null) "Lore #${card.linkedLoreEntryUid}" else "Unlinked",
                                            style = InstrumentTypeScale.KickerLabel,
                                            color = if (card.linkedLoreEntryUid != null) c.eucalyptusReady else c.amberWarn,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${card.roleTitle.ifBlank { "Persona" }} · ${card.expressions.size} expr · ${card.lumiverseModules.customActions.size} actions",
                                    style = InstrumentTypeScale.CaptionMeta,
                                    color = c.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            TokenMeterChip(tokens = card.estimateTokens())
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Edit Character Card",
                                tint = c.textMuted
                            )
                        }
                        if (idx < cards.lastIndex) {
                            HorizontalDivider(color = c.borderStroke)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullScreenCharacterCardEditor(
    card: CharacterCardV2,
    slimDownResult: CardSlimDownResult?,
    onBack: () -> Unit,
    onUpdateCard: (CharacterCardV2) -> Unit,
    onDeleteCard: () -> Unit,
    onSyncWithLorebook: () -> Unit,
    onJumpToLoreEntry: (Int) -> Unit,
    onRunSlimDown: () -> Unit,
    onApplySlimDown: () -> Unit,
    onDismissSlimDown: () -> Unit,
    onReplaceCardPortraitBytes: (ByteArray) -> Unit = {},
    onResetCardPortrait: () -> Unit = {}
) {
    val c = LoreMasterThemeTokens.colors
    val context = LocalContext.current
    val pickPortraitLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null && bytes.isNotEmpty()) {
                    onReplaceCardPortraitBytes(bytes)
                }
            }
        }
    }
    // 4-Tab Layout matching Prototype Editor: 0 = Writing/Persona, 1 = Triggers & Expressions, 2 = Logic & CHARX Modules, 3 = AI & Sync
    var editorSubTab by remember { mutableIntStateOf(0) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Top Focused Editor Bar + 4-Tab Switcher
        Surface(
            color = c.bgElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, c.borderStroke),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("back_to_cards_list_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Character Cards",
                            tint = c.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CHARX / CCV3 MANUSCRIPT · v${card.specVersion}",
                            style = InstrumentTypeScale.KickerLabel,
                            color = c.copperPrimary
                        )
                        Text(
                            text = card.name.ifBlank { "Untitled Persona" },
                            style = InstrumentTypeScale.SubsectionTitle,
                            color = c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TokenMeterChip(tokens = card.estimateTokens())
                    IconButton(onClick = onDeleteCard, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Card", tint = c.crimsonAlert, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 4 Sub-Tabs: Writing, Triggers, Logic & CHARX, AI & Sync
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        0 to "Writing",
                        1 to "Triggers (${card.expressions.size})",
                        2 to "CHARX & Logic",
                        3 to "AI & Sync"
                    ).forEach { (idx, label) ->
                        val selected = editorSubTab == idx
                        Surface(
                            color = if (selected) c.copperPrimary.copy(alpha = 0.16f) else c.bgSecondary,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) c.copperPrimary else c.borderStroke),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { editorSubTab = idx }
                                .testTag("card_subtab_$idx")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = InstrumentTypeScale.MonoCode,
                                    color = if (selected) c.textPrimary else c.textSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Persistent Slim-Down Diff Preview Banner across all tabs when active
        if (slimDownResult != null) {
            Surface(
                color = c.bgElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, c.eucalyptusReady),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "CARD SLIM-DOWN PREVIEW · ${slimDownResult.originalCardTokens}t → ${slimDownResult.slimmedCardTokens}t",
                        style = InstrumentTypeScale.KickerLabel,
                        color = c.eucalyptusReady
                    )
                    Text(
                        text = "Extracted ${slimDownResult.extractedEntries.size} secondary Lorebook entries (${slimDownResult.extractedEntries.joinToString { it.comment }})",
                        style = InstrumentTypeScale.CaptionMeta,
                        color = c.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onApplySlimDown,
                            colors = ButtonDefaults.buttonColors(containerColor = c.eucalyptusReady),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("apply_card_slim_down_button")
                        ) {
                            Text(
                                "Commit Slim Card + ${slimDownResult.extractedEntries.size} Entries",
                                color = Color(0xFF0F1915),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = onDismissSlimDown,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Cancel", color = c.textMuted)
                        }
                    }
                }
            }
        }

        when (editorSubTab) {
            0 -> {
                // TAB 0: WRITING & PERSONA MANUSCRIPT SHEET (.edit-sheet)
                PorcelainManuscriptCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PERSONA IDENTITY & PORTRAIT ARTWORK",
                                    style = InstrumentTypeScale.KickerLabel,
                                    color = c.paperSub
                                )
                                Text(
                                    text = if (card.portraitAssetHash.isNotBlank()) {
                                        "Original / Gallery Portrait Preserved (#${card.portraitAssetHash.take(8)})"
                                    } else {
                                        "Procedural CHARX Portrait Active (or pick custom PNG/art)"
                                    },
                                    style = InstrumentTypeScale.CaptionMeta,
                                    color = if (card.portraitAssetHash.isNotBlank()) c.copperDeep else c.paperSub
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        pickPortraitLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    border = BorderStroke(1.dp, c.copperDeep),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("replace_card_portrait_button")
                                ) {
                                    Text(
                                        text = if (card.portraitAssetHash.isNotBlank()) "Replace Art" else "Pick Portrait",
                                        style = InstrumentTypeScale.MonoCode,
                                        color = c.copperDeep,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (card.portraitAssetHash.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = onResetCardPortrait,
                                        border = BorderStroke(1.dp, c.paperRule),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.testTag("reset_card_portrait_button")
                                    ) {
                                        Text(
                                            text = "Reset",
                                            style = InstrumentTypeScale.MonoCode,
                                            color = c.paperSub
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = card.name,
                                onValueChange = { onUpdateCard(card.copy(name = it)) },
                                label = { Text("Character Name ({{char}})") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = c.paperInk,
                                    unfocusedTextColor = c.paperInk,
                                    focusedBorderColor = c.copperDeep,
                                    unfocusedBorderColor = c.paperRule
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("card_name_input")
                            )
                            OutlinedTextField(
                                value = card.nickname,
                                onValueChange = { onUpdateCard(card.copy(nickname = it)) },
                                label = { Text("CCV3 Nickname") },
                                placeholder = { Text("Optional alias") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = c.paperInk,
                                    unfocusedTextColor = c.paperInk,
                                    focusedBorderColor = c.copperDeep,
                                    unfocusedBorderColor = c.paperRule
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = card.roleTitle,
                                onValueChange = { onUpdateCard(card.copy(roleTitle = it)) },
                                label = { Text("Role / Epithet") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = c.paperInk,
                                    unfocusedTextColor = c.paperInk,
                                    focusedBorderColor = c.copperDeep,
                                    unfocusedBorderColor = c.paperRule
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = card.factionAffiliation,
                                onValueChange = { onUpdateCard(card.copy(factionAffiliation = it)) },
                                label = { Text("Faction Affiliation") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = c.paperInk,
                                    unfocusedTextColor = c.paperInk,
                                    focusedBorderColor = c.copperDeep,
                                    unfocusedBorderColor = c.paperRule
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = card.description,
                            onValueChange = { onUpdateCard(card.copy(description = it)) },
                            label = { Text("Description & Appearance (description)") },
                            minLines = 4,
                            maxLines = 10,
                            textStyle = InstrumentTypeScale.BodyCopy.copy(color = c.paperInk),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = c.paperInk,
                                unfocusedTextColor = c.paperInk,
                                focusedBorderColor = c.copperDeep,
                                unfocusedBorderColor = c.paperRule,
                                focusedContainerColor = Color(0x1217141E),
                                unfocusedContainerColor = Color(0x0A17141E)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = card.personality,
                            onValueChange = { onUpdateCard(card.copy(personality = it)) },
                            label = { Text("Personality Matrix (personality)") },
                            minLines = 3,
                            maxLines = 6,
                            textStyle = InstrumentTypeScale.BodyCopy.copy(color = c.paperInk),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = c.paperInk,
                                unfocusedTextColor = c.paperInk,
                                focusedBorderColor = c.copperDeep,
                                unfocusedBorderColor = c.paperRule,
                                focusedContainerColor = Color(0x1217141E),
                                unfocusedContainerColor = Color(0x0A17141E)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = card.archetype,
                                onValueChange = { onUpdateCard(card.copy(archetype = it)) },
                                label = { Text("Archetype") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = c.paperInk,
                                    unfocusedTextColor = c.paperInk,
                                    focusedBorderColor = c.copperDeep,
                                    unfocusedBorderColor = c.paperRule
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = card.voiceCadence,
                                onValueChange = { onUpdateCard(card.copy(voiceCadence = it)) },
                                label = { Text("Voice Cadence") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = c.paperInk,
                                    unfocusedTextColor = c.paperInk,
                                    focusedBorderColor = c.copperDeep,
                                    unfocusedBorderColor = c.paperRule
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = card.hiddenAgenda,
                            onValueChange = { onUpdateCard(card.copy(hiddenAgenda = it)) },
                            label = { Text("Secret / Hidden Agenda") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = c.paperInk,
                                unfocusedTextColor = c.paperInk,
                                focusedBorderColor = c.copperDeep,
                                unfocusedBorderColor = c.paperRule
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = card.scenario,
                            onValueChange = { onUpdateCard(card.copy(scenario = it)) },
                            label = { Text("Roleplay Scenario Context (scenario)") },
                            minLines = 2,
                            maxLines = 5,
                            textStyle = InstrumentTypeScale.BodyCopy.copy(color = c.paperInk),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = c.paperInk,
                                unfocusedTextColor = c.paperInk,
                                focusedBorderColor = c.copperDeep,
                                unfocusedBorderColor = c.paperRule
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Opening Message & Greetings Accordion
                ProgressiveDisclosureAccordion(
                    title = "Opening Scene & Alternate Greetings (${card.alternateGreetings.size + 1})",
                    summary = "${card.alternateGreetings.size} alt · ${card.groupOnlyGreetings.size} group",
                    initiallyExpanded = true,
                    testTag = "card_greetings_accordion"
                ) {
                    OutlinedTextField(
                        value = card.firstMes,
                        onValueChange = { onUpdateCard(card.copy(firstMes = it)) },
                        label = { Text("Primary Opening Message (first_mes)") },
                        minLines = 5,
                        maxLines = 12,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_first_mes_input")
                    )

                    var newGreetingText by remember { mutableStateOf("") }
                    Text(
                        text = "Alternate Greetings (${card.alternateGreetings.size}):",
                        style = InstrumentTypeScale.SubsectionTitle,
                        color = c.textPrimary
                    )

                    var editingGreetingIdx by remember(card.id) { mutableStateOf<Int?>(null) }
                    var editingGreetingDraft by remember(card.id) { mutableStateOf("") }
                    var editingGreetingNameDraft by remember(card.id) { mutableStateOf("") }
                    fun paddedNames(): MutableList<String> = MutableList(card.alternateGreetings.size) { i ->
                        card.alternateGreetingNames.getOrNull(i).orEmpty()
                    }

                    card.alternateGreetings.forEachIndexed { idx, greeting ->
                        val isEditingThis = editingGreetingIdx == idx
                        val customName = card.alternateGreetingNames.getOrNull(idx)?.takeIf { it.isNotBlank() }
                        Surface(
                            color = c.bgSecondary,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isEditingThis) c.copperPrimary else c.borderStroke),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "ALTERNATE GREETING #${idx + 1}" + (customName?.let { " · $it" } ?: ""),
                                        style = InstrumentTypeScale.KickerLabel,
                                        color = c.copperPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                val mutable = card.alternateGreetings.toMutableList()
                                                val names = paddedNames()
                                                val item = mutable.removeAt(idx)
                                                val n = names.removeAt(idx)
                                                mutable.add(idx - 1, item)
                                                names.add(idx - 1, n)
                                                onUpdateCard(card.copy(alternateGreetings = mutable, alternateGreetingNames = names))
                                                editingGreetingIdx = null
                                            },
                                            enabled = idx > 0,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.ArrowUpward, contentDescription = "Move greeting up", modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                val mutable = card.alternateGreetings.toMutableList()
                                                val names = paddedNames()
                                                val item = mutable.removeAt(idx)
                                                val n = names.removeAt(idx)
                                                mutable.add(idx + 1, item)
                                                names.add(idx + 1, n)
                                                onUpdateCard(card.copy(alternateGreetings = mutable, alternateGreetingNames = names))
                                                editingGreetingIdx = null
                                            },
                                            enabled = idx < card.alternateGreetings.lastIndex,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.ArrowDownward, contentDescription = "Move greeting down", modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                val oldPrimary = card.firstMes
                                                val names = paddedNames()
                                                val updatedAlts = card.alternateGreetings.toMutableList().apply {
                                                    if (oldPrimary.isNotBlank()) this[idx] = oldPrimary else {
                                                        removeAt(idx)
                                                        names.removeAt(idx)
                                                    }
                                                }
                                                if (oldPrimary.isNotBlank()) names[idx] = "Previous Primary"
                                                onUpdateCard(card.copy(firstMes = greeting, alternateGreetings = updatedAlts, alternateGreetingNames = names))
                                                editingGreetingIdx = null
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.SwapVert, contentDescription = "Swap with primary greeting", tint = c.copperPrimary, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                if (isEditingThis) {
                                                    val names = paddedNames()
                                                    names[idx] = editingGreetingNameDraft.trim()
                                                    val kept = card.alternateGreetings.mapIndexedNotNull { i, g ->
                                                        val text = if (i == idx) editingGreetingDraft.trim() else g
                                                        if (text.isBlank()) null else (text to names[i])
                                                    }
                                                    onUpdateCard(card.copy(
                                                        alternateGreetings = kept.map { it.first },
                                                        alternateGreetingNames = kept.map { it.second }
                                                    ))
                                                    editingGreetingIdx = null
                                                } else {
                                                    editingGreetingIdx = idx
                                                    editingGreetingDraft = greeting
                                                    editingGreetingNameDraft = card.alternateGreetingNames.getOrNull(idx).orEmpty()
                                                }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isEditingThis) Icons.Default.Check else Icons.Default.Edit,
                                                contentDescription = if (isEditingThis) "Save greeting" else "Edit greeting",
                                                tint = if (isEditingThis) c.eucalyptusReady else c.textSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val names = paddedNames().filterIndexed { i, _ -> i != idx }
                                                val updated = card.alternateGreetings.filterIndexed { i, _ -> i != idx }
                                                onUpdateCard(card.copy(alternateGreetings = updated, alternateGreetingNames = names))
                                                editingGreetingIdx = null
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete greeting", tint = c.crimsonAlert, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                if (isEditingThis) {
                                    OutlinedTextField(
                                        value = editingGreetingNameDraft,
                                        onValueChange = { editingGreetingNameDraft = it },
                                        label = { Text("Greeting label (optional, e.g., Harbor Dusk)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = editingGreetingDraft,
                                        onValueChange = { editingGreetingDraft = it },
                                        minLines = 3,
                                        maxLines = 8,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    Text(
                                        text = greeting,
                                        style = InstrumentTypeScale.BodyCopy,
                                        color = c.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = newGreetingText,
                            onValueChange = { newGreetingText = it },
                            placeholder = { Text("Add a new alternate greeting scenario...") },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (newGreetingText.isNotBlank()) {
                                    onUpdateCard(card.copy(alternateGreetings = card.alternateGreetings + newGreetingText.trim()))
                                    newGreetingText = ""
                                }
                            },
                            enabled = newGreetingText.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = c.copperPrimary)
                        ) {
                            Text("Add", color = Color(0xFF17120E), fontWeight = FontWeight.Bold)
                        }
                    }

                    HorizontalDivider(color = c.borderStroke)

                    // Group-Only Greetings (CCV3 group_only_greetings)
                    var newGroupGreeting by remember { mutableStateOf("") }
                    Text(
                        text = "CCV3 Group-Only Greetings (${card.groupOnlyGreetings.size}):",
                        style = InstrumentTypeScale.SubsectionTitle,
                        color = c.textPrimary
                    )
                    card.groupOnlyGreetings.forEachIndexed { idx, grpGreeting ->
                        Surface(
                            color = c.bgSecondary,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, c.borderStroke),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "GROUP GREETING #${idx + 1}",
                                        style = InstrumentTypeScale.KickerLabel,
                                        color = c.eucalyptusReady
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = grpGreeting,
                                        style = InstrumentTypeScale.BodyCopy,
                                        color = c.textPrimary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val updated = card.groupOnlyGreetings.filterIndexed { i, _ -> i != idx }
                                        onUpdateCard(card.copy(groupOnlyGreetings = updated))
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete group greeting", tint = c.crimsonAlert, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = newGroupGreeting,
                            onValueChange = { newGroupGreeting = it },
                            placeholder = { Text("Add CCV3 group-only greeting...") },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (newGroupGreeting.isNotBlank()) {
                                    onUpdateCard(card.copy(groupOnlyGreetings = card.groupOnlyGreetings + newGroupGreeting.trim()))
                                    newGroupGreeting = ""
                                }
                            },
                            enabled = newGroupGreeting.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = c.copperPrimary)
                        ) {
                            Text("Add Group", color = Color(0xFF17120E), fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Creator Notes & CCV3 Metadata Accordion
                ProgressiveDisclosureAccordion(
                    title = "Creator Notes & CCV3 Spec Metadata",
                    summary = "v${card.characterVersion} · ${card.creator}",
                    initiallyExpanded = false,
                    testTag = "card_metadata_accordion"
                ) {
                    OutlinedTextField(
                        value = card.creatorNotes,
                        onValueChange = { onUpdateCard(card.copy(creatorNotes = it)) },
                        label = { Text("Creator Notes (creator_notes)") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = card.creator,
                            onValueChange = { onUpdateCard(card.copy(creator = it)) },
                            label = { Text("Creator Attribution") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = card.characterVersion,
                            onValueChange = { onUpdateCard(card.copy(characterVersion = it)) },
                            label = { Text("Character Version") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = card.specVersion,
                            onValueChange = { onUpdateCard(card.copy(specVersion = it)) },
                            label = { Text("Spec Version (3.0 / 2.0)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = card.avatarColorHex,
                            onValueChange = { onUpdateCard(card.copy(avatarColorHex = it)) },
                            label = { Text("Avatar Accent Hex") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            1 -> {
                // TAB 1: TRIGGERS, EXPRESSIONS & CCV3 ASSET DESCRIPTORS
                ProgressiveDisclosureAccordion(
                    title = "CHARX Expression Assets & Emotion Triggers",
                    summary = "${card.expressions.size} sprites",
                    initiallyExpanded = true,
                    testTag = "card_expressions_accordion"
                ) {
                    var newEmotion by remember { mutableStateOf("") }
                    var newTrigger by remember { mutableStateOf("") }

                    card.expressions.forEachIndexed { idx, expr ->
                        Surface(
                            color = c.bgSecondary,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, c.borderStroke),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEmotions,
                                    contentDescription = null,
                                    tint = c.copperPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${expr.emotion.uppercase()} → Trigger: \"${expr.triggerKeyword}\"",
                                        style = InstrumentTypeScale.SubsectionTitle,
                                        color = c.textPrimary
                                    )
                                    Text(
                                        text = "Path: ${expr.assetPath} · Accent: ${expr.accentHex}",
                                        style = InstrumentTypeScale.MonoCode,
                                        color = c.textMuted
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val remaining = card.expressions.filterIndexed { i, _ -> i != idx }
                                        onUpdateCard(card.copy(expressions = remaining))
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove expression", tint = c.crimsonAlert, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = newEmotion,
                            onValueChange = { newEmotion = it },
                            label = { Text("Emotion Name") },
                            placeholder = { Text("e.g., defiant") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newTrigger,
                            onValueChange = { newTrigger = it },
                            label = { Text("Trigger Keyword") },
                            placeholder = { Text("e.g., draws blade") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            val cleanEmo = newEmotion.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
                            if (cleanEmo.isNotBlank()) {
                                val added = CharxExpressionAsset(
                                    emotion = cleanEmo,
                                    triggerCue = newTrigger.trim(),
                                    triggerKeyword = newTrigger.trim().ifBlank { cleanEmo },
                                    assetPath = "assets/emotion/images/$cleanEmo.png"
                                )
                                val addedDescriptor = CharxAssetDescriptor(
                                    type = "emotion",
                                    uri = "embeded://assets/emotion/images/$cleanEmo.png",
                                    name = cleanEmo,
                                    ext = "png"
                                )
                                onUpdateCard(
                                    card.copy(
                                        expressions = card.expressions + added,
                                        assets = card.assets + addedDescriptor
                                    )
                                )
                                newEmotion = ""
                                newTrigger = ""
                            }
                        },
                        enabled = newEmotion.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = c.copperPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF17120E), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add CHARX Expression Sprite Mapping", color = Color(0xFF17120E), fontWeight = FontWeight.Bold)
                    }
                }

                // CCV3 Asset Descriptors (`data.assets[]`)
                ProgressiveDisclosureAccordion(
                    title = "CCV3 Archive Asset Manifest (data.assets[])",
                    summary = "${card.assets.size} descriptors",
                    initiallyExpanded = false,
                    testTag = "card_assets_manifest_accordion"
                ) {
                    var assetType by remember { mutableStateOf("icon") }
                    var assetName by remember { mutableStateOf("") }
                    var assetUri by remember { mutableStateOf("") }
                    var assetExt by remember { mutableStateOf("png") }

                    card.assets.forEachIndexed { idx, descriptor ->
                        Surface(
                            color = c.bgSecondary,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, c.borderStroke),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "[${descriptor.type.uppercase()}] ${descriptor.name}.${descriptor.ext}",
                                        style = InstrumentTypeScale.MonoCode,
                                        color = c.textPrimary
                                    )
                                    Text(
                                        text = descriptor.uri,
                                        style = InstrumentTypeScale.CaptionMeta,
                                        color = c.textMuted
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onUpdateCard(card.copy(assets = card.assets.filterIndexed { i, _ -> i != idx }))
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove descriptor", tint = c.crimsonAlert, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = assetType,
                            onValueChange = { assetType = it },
                            label = { Text("Asset Type") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = assetName,
                            onValueChange = { assetName = it },
                            label = { Text("Asset Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = assetExt,
                            onValueChange = { assetExt = it },
                            label = { Text("Ext") },
                            singleLine = true,
                            modifier = Modifier.width(80.dp)
                        )
                    }
                    OutlinedTextField(
                        value = assetUri,
                        onValueChange = { assetUri = it },
                        label = { Text("Embedded URI (e.g. embeded://assets/icon/images/alt.png)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (assetName.isNotBlank()) {
                                val cleanName = assetName.trim()
                                val cleanExt = assetExt.trim().ifBlank { "png" }
                                val uri = assetUri.trim().ifBlank { "embeded://assets/${assetType.trim()}/images/$cleanName.$cleanExt" }
                                onUpdateCard(
                                    card.copy(
                                        assets = card.assets + CharxAssetDescriptor(
                                            type = assetType.trim().ifBlank { "icon" },
                                            uri = uri,
                                            name = cleanName,
                                            ext = cleanExt
                                        )
                                    )
                                )
                                assetName = ""
                                assetUri = ""
                            }
                        },
                        enabled = assetName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = c.copperPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add CCV3 Asset Descriptor", color = Color(0xFF17120E), fontWeight = FontWeight.Bold)
                    }
                }

                // Tags & Lorebook Link
                ProgressiveDisclosureAccordion(
                    title = "Character Card Tags & Lorebook Trigger Link",
                    summary = if (card.linkedLoreEntryUid != null) "Lore #${card.linkedLoreEntryUid}" else "Unlinked",
                    initiallyExpanded = true,
                    testTag = "card_tags_lore_accordion"
                ) {
                    KeywordTagEditor(
                        label = "Character Card Tags",
                        keys = card.tags,
                        onKeysChanged = { onUpdateCard(card.copy(tags = it)) },
                        warnBroadKeys = false,
                        placeholder = "Add tag..."
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onSyncWithLorebook,
                            colors = ButtonDefaults.buttonColors(containerColor = c.copperPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = "Sync with Lorebook", tint = Color(0xFF17120E), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (card.linkedLoreEntryUid != null) "Sync to Lore Entry #${card.linkedLoreEntryUid}"
                                else "Create & Bind Lore Entry",
                                color = Color(0xFF17120E),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (card.linkedLoreEntryUid != null) {
                            OutlinedButton(
                                onClick = { onJumpToLoreEntry(card.linkedLoreEntryUid) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Link, contentDescription = "Jump to Lore Entry", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Entry #${card.linkedLoreEntryUid}")
                            }
                        }
                    }
                }
            }

            2 -> {
                // TAB 2: LOGIC & LUMIVERSE MODULES
                ProgressiveDisclosureAccordion(
                    title = "System Prompts, Example Dialogue & Export Logic",
                    summary = if (card.embedLorebookOnExport) "Embed Worldbook ON" else "Standalone Card",
                    initiallyExpanded = true,
                    testTag = "card_prompts_logic_accordion"
                ) {
                    OutlinedTextField(
                        value = card.mesExample,
                        onValueChange = { onUpdateCard(card.copy(mesExample = it)) },
                        label = { Text("Example Dialogue (mes_example)") },
                        minLines = 4,
                        maxLines = 8,
                        textStyle = InstrumentTypeScale.MonoCode,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = card.systemPrompt,
                        onValueChange = { onUpdateCard(card.copy(systemPrompt = it)) },
                        label = { Text("Character System Prompt Override (system_prompt)") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = card.postHistoryInstructions,
                        onValueChange = { onUpdateCard(card.copy(postHistoryInstructions = it)) },
                        label = { Text("Post-History / Jailbreak Instructions") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = card.embedLorebookOnExport,
                            onCheckedChange = { onUpdateCard(card.copy(embedLorebookOnExport = it)) }
                        )
                        Text(
                            text = "Embed active World Lorebook inside .charx Archive ('lorebooks/worldbook.json' + 'character_book'), PNG & JSON exports",
                            style = InstrumentTypeScale.CaptionMeta,
                            color = c.textSecondary
                        )
                    }
                }

                ProgressiveDisclosureAccordion(
                    title = "Lumiverse Modules (lumiverse_modules.json)",
                    summary = "${card.lumiverseModules.hudThemeStyle} · ${card.lumiverseModules.customActions.size} actions",
                    initiallyExpanded = true,
                    testTag = "card_lumiverse_modules_accordion"
                ) {
                    val modules = card.lumiverseModules

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = modules.moduleName,
                            onValueChange = { onUpdateCard(card.copy(lumiverseModules = modules.copy(moduleName = it))) },
                            label = { Text("Module Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = modules.version,
                            onValueChange = { onUpdateCard(card.copy(lumiverseModules = modules.copy(version = it))) },
                            label = { Text("Module Version") },
                            singleLine = true,
                            modifier = Modifier.width(110.dp)
                        )
                        OutlinedTextField(
                            value = modules.uiThemeAccent,
                            onValueChange = { onUpdateCard(card.copy(lumiverseModules = modules.copy(uiThemeAccent = it))) },
                            label = { Text("HUD Hex") },
                            singleLine = true,
                            modifier = Modifier.width(110.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Lumiverse HUD Overlay", style = InstrumentTypeScale.SubsectionTitle, color = c.textPrimary)
                            Text("Displays state tracker variables & custom action buttons in Lumiverse", style = InstrumentTypeScale.CaptionMeta, color = c.textMuted)
                        }
                        Switch(
                            checked = modules.enableHudOverlay,
                            onCheckedChange = {
                                onUpdateCard(card.copy(lumiverseModules = modules.copy(enableHudOverlay = it, immersiveHudEnabled = it)))
                            }
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Expression Sprite Pack Enabled", style = InstrumentTypeScale.BodyCopy, color = c.textPrimary)
                        Switch(
                            checked = modules.expressionPackEnabled,
                            onCheckedChange = {
                                onUpdateCard(card.copy(lumiverseModules = modules.copy(expressionPackEnabled = it)))
                            }
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Auto-Sync Embedded Worldbook", style = InstrumentTypeScale.BodyCopy, color = c.textPrimary)
                        Switch(
                            checked = modules.autoSyncWorldbook,
                            onCheckedChange = {
                                onUpdateCard(card.copy(lumiverseModules = modules.copy(autoSyncWorldbook = it)))
                            }
                        )
                    }

                    Text("Lumiverse HUD Theme Style:", style = InstrumentTypeScale.KickerLabel, color = c.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("obsidian_arcane", "crimson_synod", "cyber_neon", "parchment_codex").forEach { styleId ->
                            FilterChip(
                                selected = modules.hudThemeStyle == styleId,
                                onClick = {
                                    onUpdateCard(card.copy(lumiverseModules = modules.copy(hudThemeStyle = styleId)))
                                },
                                label = { Text(styleId) }
                            )
                        }
                    }

                    KeywordTagEditor(
                        label = "Lumiverse State Tracker Variables",
                        keys = modules.stateTrackerVariables,
                        onKeysChanged = {
                            onUpdateCard(card.copy(lumiverseModules = modules.copy(stateTrackerVariables = it, stateTrackerFields = it)))
                        },
                        warnBroadKeys = false,
                        placeholder = "e.g., Affection (0..100), Suspicion..."
                    )

                    OutlinedTextField(
                        value = modules.systemExtensionScript,
                        onValueChange = {
                            onUpdateCard(card.copy(lumiverseModules = modules.copy(systemExtensionScript = it)))
                        },
                        label = { Text("Lumiverse System Extension Script") },
                        minLines = 2,
                        maxLines = 4,
                        textStyle = InstrumentTypeScale.MonoCode,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Lumiverse Custom Actions (${modules.customActions.size}):",
                        style = InstrumentTypeScale.SubsectionTitle,
                        color = c.textPrimary
                    )

                    modules.customActions.forEach { action ->
                        Surface(
                            color = c.bgSecondary,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, c.borderStroke),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Extension,
                                    contentDescription = null,
                                    tint = c.copperPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${action.label} (${action.triggerMacro})",
                                        style = InstrumentTypeScale.SubsectionTitle,
                                        color = c.textPrimary
                                    )
                                    Text(
                                        text = action.promptInjection,
                                        style = InstrumentTypeScale.CaptionMeta,
                                        color = c.textSecondary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val nextActions = modules.customActions.filterNot { it.id == action.id }
                                        onUpdateCard(card.copy(lumiverseModules = modules.copy(customActions = nextActions)))
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete custom action", tint = c.crimsonAlert, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    var actLabel by remember { mutableStateOf("") }
                    var actMacro by remember { mutableStateOf("") }
                    var actPrompt by remember { mutableStateOf("") }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = actLabel,
                            onValueChange = { actLabel = it },
                            label = { Text("Action Label") },
                            placeholder = { Text("Inspect Relic") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = actMacro,
                            onValueChange = { actMacro = it },
                            label = { Text("Trigger Macro") },
                            placeholder = { Text("/inspect") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = actPrompt,
                        onValueChange = { actPrompt = it },
                        label = { Text("System Prompt Injection on Action") },
                        placeholder = { Text("[LUMIVERSE ACTION: {{user}} activates the relic; {{char}} reacts immediately.]") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (actLabel.isNotBlank() && actPrompt.isNotBlank()) {
                                val added = LumiverseCustomAction(
                                    label = actLabel.trim(),
                                    macroCommand = actPrompt.trim(),
                                    triggerMacro = actMacro.trim().ifBlank { "/${actLabel.trim().lowercase().replace(" ", "_")}" },
                                    promptInjection = actPrompt.trim()
                                )
                                onUpdateCard(
                                    card.copy(
                                        lumiverseModules = modules.copy(
                                            customActions = modules.customActions + added
                                        )
                                    )
                                )
                                actLabel = ""
                                actMacro = ""
                                actPrompt = ""
                            }
                        },
                        enabled = actLabel.isNotBlank() && actPrompt.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = c.copperPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Archive, contentDescription = null, tint = Color(0xFF17120E), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Lumiverse Custom Action", color = Color(0xFF17120E), fontWeight = FontWeight.Bold)
                    }
                }
            }

            3 -> {
                // TAB 3: AI TOOLS (Character Card Slim-Down Extractor & Bidirectional Lorebook Sync)
                Surface(
                    color = c.bgElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, c.borderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "TOKEN BUDGET REFACTORING",
                            style = InstrumentTypeScale.KickerLabel,
                            color = c.copperPrimary
                        )
                        Text(
                            text = "Character Card 'Slim-Down' Extractor",
                            style = InstrumentTypeScale.SubsectionTitle,
                            color = c.textPrimary
                        )
                        Text(
                            text = "Oversized Character Cards consume permanent context tokens on every turn. The Slim-Down Extractor trims your card's permanent description toward ~600 tokens and converts secondary backstory, faction notes, and inventory into linked Lorebook entries that trigger only when relevant.",
                            style = InstrumentTypeScale.BodyCopy,
                            color = c.textSecondary
                        )
                        OutlinedButton(
                            onClick = onRunSlimDown,
                            border = BorderStroke(1.dp, c.copperPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_slim_down_extractor_button")
                        ) {
                            Text(
                                text = "Slim-Down Card & Extract Secondary Lore (~600t Target)",
                                style = InstrumentTypeScale.MonoCode,
                                color = c.copperPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Surface(
                    color = c.bgElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, c.borderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "CODEX BINDING",
                            style = InstrumentTypeScale.KickerLabel,
                            color = c.eucalyptusReady
                        )
                        Text(
                            text = "Bidirectional Lorebook Synchronization",
                            style = InstrumentTypeScale.SubsectionTitle,
                            color = c.textPrimary
                        )
                        Text(
                            text = "Syncing creates or updates a dedicated Character entry in your active Lorebook with matching trigger keywords, faction tags, and persona attributes so other characters can reference ${card.name.ifBlank { "this character" }} dynamically.",
                            style = InstrumentTypeScale.BodyCopy,
                            color = c.textSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onSyncWithLorebook,
                                colors = ButtonDefaults.buttonColors(containerColor = c.copperPrimary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sync_card_to_lorebook_button")
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = "Sync with Lorebook", tint = Color(0xFF17120E), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (card.linkedLoreEntryUid != null) "Sync to Lore Entry #${card.linkedLoreEntryUid}"
                                    else "Create & Bind Lore Entry",
                                    color = Color(0xFF17120E),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (card.linkedLoreEntryUid != null) {
                                OutlinedButton(
                                    onClick = { onJumpToLoreEntry(card.linkedLoreEntryUid) },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.Link, contentDescription = "Jump to Lore Entry", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Entry #${card.linkedLoreEntryUid}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
