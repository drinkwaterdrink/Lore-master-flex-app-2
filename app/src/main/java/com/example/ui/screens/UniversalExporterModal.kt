package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ExportValidationReport
import com.example.data.UniversalExporter
import com.example.model.UniversalExportTarget
import com.example.ui.theme.InstrumentTypeScale
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoreMasterThemeTokens
import com.example.viewmodel.LoreMasterUiState
import com.example.viewmodel.LoreMasterViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UniversalExporterModal(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    validationReport: ExportValidationReport?,
    initialFocusImport: Boolean = false,
    onAutoFixForExport: () -> Unit,
    onSaveBytesToFile: (ByteArray, String, String) -> Unit, // bytes, filename, mimeType
    onExportCharacterCardCharx: () -> Unit,
    onExportCharacterCardPng: () -> Unit,
    onImportFile: (createNewWorld: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LoreMasterThemeTokens.colors
    val project = uiState.activeProject
    var selectedTarget by remember { mutableStateOf(UniversalExportTarget.LUMIVERSE_WORLDBOOK_DTO) }
    val triageItems = remember(project?.lorebook?.entries) {
        if (project != null) UniversalExporter.analyzeDatabankTriage(project.lorebook) else emptyList()
    }
    val oversizedItems = triageItems.filter { it.isOversized }
    val onCopperInk = if (palette.isDark) palette.inkPrimary else palette.paperElevated

    @Composable
    fun ImportSectionCard() {
        Surface(
            color = palette.surface1,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.accentCopper.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FileUpload,
                        contentDescription = null,
                        tint = palette.accentCopper,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "IMPORT LOREBOOK OR CHARACTER CARD",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentCopper
                    )
                }
                Text(
                    text = "Supports SillyTavern V2/V3 JSON (dict or array), Lumiverse WorldBookEntryDTO, .charx bundles, PNG character cards (ccv3/chara tEXt & iTXt), polyglot archives, and Markdown databanks.",
                    style = InstrumentTypeScale.CaptionLabel,
                    color = palette.textSecondary
                )
                Button(
                    onClick = { onImportFile(true) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentCopper,
                        contentColor = onCopperInk
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("import_as_new_world_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Import File as New World",
                        fontWeight = FontWeight.Bold
                    )
                }
                if (project != null) {
                    OutlinedButton(
                        onClick = { onImportFile(false) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.borderStrong),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("import_file_button")
                    ) {
                        Icon(
                            Icons.Default.FileUpload,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Merge into '${project.name}'",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgShell,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = {
            Column {
                Text(
                    text = if (initialFocusImport || project == null) "Import & Export Hub" else "Universal Exporter & Schema Guard",
                    style = InstrumentTypeScale.SectionHeader,
                    color = palette.textPrimary
                )
                Text(
                    text = if (project == null) {
                        "Import any SillyTavern, Lumiverse, PNG, or .charx archive into a new world"
                    } else {
                        "Import or export clean SillyTavern V2/V3, Lumiverse DTO, .charx, or Databanks"
                    },
                    style = InstrumentTypeScale.CaptionLabel,
                    color = palette.textSecondary
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (initialFocusImport || project == null) {
                    ImportSectionCard()
                }

                if (project == null) {
                    Surface(
                        color = palette.surface1,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Tip: Open any world from your library to inspect schema health and export its Lorebook or Character Cards.",
                            style = InstrumentTypeScale.CaptionLabel,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    // Validation Health Card
                    if (validationReport != null) {
                        val healthColor = if (validationReport.isValid) palette.semanticSuccess else palette.semanticWarning
                        Surface(
                            color = palette.surface1,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, healthColor.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (validationReport.isValid) Icons.Default.CheckCircle else Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = healthColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (validationReport.isValid) {
                                            "Schema Ready (${validationReport.totalEntries} entries, ~${validationReport.estimatedTokens} tokens)"
                                        } else {
                                            "${validationReport.blockingErrors.size} Blocking Schema Issues"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = healthColor
                                    )
                                }
                                validationReport.blockingErrors.take(2).forEach { err ->
                                    Text("• $err", style = MaterialTheme.typography.bodySmall, color = palette.semanticDanger)
                                }
                                validationReport.warnings.take(2).forEach { warn ->
                                    Text("• $warn", style = MaterialTheme.typography.bodySmall, color = palette.semanticWarning)
                                }
                                if (!validationReport.isValid || validationReport.warnings.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedButton(
                                        onClick = onAutoFixForExport,
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Auto-Fix All Issues", style = InstrumentTypeScale.CaptionLabel)
                                    }
                                }
                            }
                        }
                    }

                    // Smart Databank Triage (>1,500 tokens)
                    if (oversizedItems.isNotEmpty()) {
                        Surface(
                            color = palette.surface1,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.semanticWarning.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = palette.semanticWarning, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Smart Databank Triage (${oversizedItems.size} oversized entries)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.semanticWarning
                                    )
                                }
                                Text(
                                    text = "Entries > 1,500 tokens risk context blowout. Offload them to Lumiverse Databanks or auto-split:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                                oversizedItems.forEach { item ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                            Text("~${item.tokenCount} tokens • Slug: #${item.recommendedSlug}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.autoSplitOversizedEntry(item.entryUid) },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("Auto-Split", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Universal Export Target Selector
                    Text(
                        text = "EXPORT '${project.name.uppercase()}'",
                        style = InstrumentTypeScale.MonoBadge,
                        color = palette.accentSage
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        UniversalExportTarget.entries.forEach { target ->
                            val isSelected = selectedTarget == target
                            Surface(
                                color = if (isSelected) palette.copperSoft else palette.surface1,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isSelected) palette.accentCopper else palette.borderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedTarget = target
                                        viewModel.exportWithUniversalTarget(target)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = target.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) palette.accentCopper else palette.textPrimary
                                        )
                                        Surface(
                                            color = palette.surface2,
                                            shape = RoundedCornerShape(4.dp),
                                            border = BorderStroke(1.dp, palette.borderSubtle)
                                        ) {
                                            Text(
                                                text = ".${target.formatExtension}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = palette.accentSage,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(target.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                }
                            }
                        }
                    }

                    // Export Actions & Compatibility Receipt
                    val prepared = uiState.preparedUniversalExport
                    if (prepared != null && prepared.matches(project) && prepared.result.target == selectedTarget) {
                        val pending = prepared.result
                        val receipt = pending.receipt
                        Surface(
                            color = palette.surface1,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.accentSage.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = palette.semanticSuccess, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Compatibility Receipt • ${receipt.targetFormatName}", style = MaterialTheme.typography.titleSmall, color = palette.accentSage)
                                }
                                Text("Total Entries: ${receipt.totalEntries}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                if (receipt.preservedFields.isNotEmpty()) {
                                    Text("✓ Preserved: ${receipt.preservedFields.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = palette.semanticSuccess)
                                }
                                if (receipt.convertedEnums.isNotEmpty()) {
                                    Text("⇄ Converted: ${receipt.convertedEnums.joinToString(" | ")}", style = MaterialTheme.typography.bodySmall, color = palette.accentCopper)
                                }
                                if (receipt.retainedRawExtensions.isNotEmpty()) {
                                    Text("Retained Extensions: ${receipt.retainedRawExtensions.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                }
                                if (receipt.unsupportedTargetMechanics.isNotEmpty()) {
                                    Text("Advisory: ${receipt.unsupportedTargetMechanics.joinToString(" | ")}", style = MaterialTheme.typography.bodySmall, color = palette.semanticWarning)
                                }
                                if (receipt.warnings.isNotEmpty()) {
                                    Text("Warnings: ${receipt.warnings.joinToString(" | ")}", style = MaterialTheme.typography.bodySmall, color = palette.semanticWarning)
                                }
                            }
                        }

                        Surface(
                            color = palette.surface2,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Ready to save: ${pending.fileName}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = palette.semanticSuccess)
                                Text(
                                    text = pending.payloadString.take(240) + if (pending.payloadString.length > 240) "..." else "",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = palette.textMuted
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = {
                                            if (viewModel.confirmPreparedExport(prepared)) {
                                                onSaveBytesToFile(pending.payloadString.toByteArray(Charsets.UTF_8), pending.fileName, pending.mimeType)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.semanticSuccess,
                                            contentColor = Color(0xFF0F1915)
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_export_payload_button")
                                    ) {
                                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Save File", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (viewModel.confirmPreparedExport(prepared)) {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("Lorebook Export", pending.payloadString))
                                                Toast.makeText(context, "Copied ${pending.fileName} to clipboard!", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy exported payload")
                                    }
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = { viewModel.exportWithUniversalTarget(selectedTarget) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentCopper,
                                contentColor = onCopperInk
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_universal_export_button")
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Prepare ${selectedTarget.label}", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Character Card & Bundle Exports (uses selected activeCard!)
                    val activeCard = uiState.activeCard ?: project.characterCards.firstOrNull()
                    if (activeCard != null) {
                        Text(
                            text = "CHARACTER CARD & BUNDLE EXPORTS",
                            style = InstrumentTypeScale.MonoBadge,
                            color = palette.accentSage
                        )
                        Button(
                            onClick = onExportCharacterCardCharx,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentSage,
                                contentColor = Color(0xFF0F1915)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_card_charx_button")
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export '${activeCard.name}' Bundle (.charx)", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onExportCharacterCardPng,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.accentSage),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_card_png_button")
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, tint = palette.accentSage, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export '${activeCard.name}' Portrait (.png + chara)", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (!initialFocusImport) {
                        ImportSectionCard()
                    }

                    // Staged Multi-Format Export Batch
                    Surface(
                        color = palette.surface1,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "STAGED BATCH EXPORT",
                                style = InstrumentTypeScale.MonoBadge,
                                color = palette.accentCopper
                            )
                            OutlinedButton(
                                onClick = { viewModel.stageMultiFormatExportBatch() },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().testTag("stage_batch_export_button")
                            ) {
                                Text("Stage 3-Format Bundle (Lumiverse + ST V2 + MD)", style = MaterialTheme.typography.labelMedium)
                            }
                            uiState.stagedBatchExports.forEach { item ->
                                val statusColor = when (item.status) {
                                    com.example.model.StagedExportStatus.SAVED -> palette.accentSage
                                    com.example.model.StagedExportStatus.READY -> palette.accentCopper
                                    com.example.model.StagedExportStatus.FAILED -> palette.semanticDanger
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${item.target.label} (${item.status.label})",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = statusColor
                                        )
                                        Text(
                                            text = if (item.errorDetail.isNotBlank()) item.errorDetail else "${item.fileName} · ${item.byteSize} B",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted
                                        )
                                    }
                                    if (item.status == com.example.model.StagedExportStatus.FAILED) {
                                        TextButton(onClick = { viewModel.retryStagedBatchExportItem(item.target) }) {
                                            Text("Retry", color = palette.semanticDanger)
                                        }
                                    } else {
                                        TextButton(onClick = {
                                            viewModel.markStagedBatchExportSaved(item.target)
                                            onSaveBytesToFile(item.payloadString.toByteArray(Charsets.UTF_8), item.fileName, item.mimeType)
                                        }) {
                                            Text(if (item.status == com.example.model.StagedExportStatus.SAVED) "Save Again" else "Save", color = palette.accentSage)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.exportHistory.isNotEmpty()) {
                        Surface(
                            color = palette.surface1,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "RECENT EXPORTS (${uiState.exportHistory.size})",
                                    style = InstrumentTypeScale.MonoBadge,
                                    color = palette.textMuted
                                )
                                uiState.exportHistory.take(5).forEach { rec ->
                                    val kb = (rec.byteSize / 1024.0).let { if (it < 1.0) "${rec.byteSize} B" else "%.1f KB".format(it) }
                                    Text(
                                        text = "• ${rec.fileName} — ${rec.formatLabel} · rev ${rec.sourceRevision} · $kb",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = palette.accentCopper, fontWeight = FontWeight.Bold)
            }
        }
    )
}
