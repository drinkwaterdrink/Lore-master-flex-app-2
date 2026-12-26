package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DatabankTriageItem
import com.example.data.ExportValidationReport
import com.example.data.UniversalExporter
import com.example.model.UniversalExportTarget
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ArcaneViolet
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
import com.example.ui.theme.RoseError
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.LoreMasterUiState
import com.example.viewmodel.LoreMasterViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UniversalExporterModal(
    uiState: LoreMasterUiState,
    viewModel: LoreMasterViewModel,
    validationReport: ExportValidationReport?,
    onAutoFixForExport: () -> Unit,
    onSaveBytesToFile: (ByteArray, String, String) -> Unit, // bytes, filename, mimeType
    onExportCharacterCardCharx: () -> Unit,
    onExportCharacterCardPng: () -> Unit,
    onImportFile: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val project = uiState.activeProject ?: return
    var selectedTarget by remember { mutableStateOf(UniversalExportTarget.LUMIVERSE_WORLDBOOK_DTO) }
    val triageItems = remember(project.lorebook.entries) {
        UniversalExporter.analyzeDatabankTriage(project.lorebook)
    }
    val oversizedItems = triageItems.filter { it.isOversized }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = {
            Column {
                Text("Universal Exporter & Schema Guard", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("Export clean SillyTavern V2/V3, Lumiverse WorldBookEntryDTO, or Databanks", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Validation Health Card
                if (validationReport != null) {
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (validationReport.isValid) EmeraldSuccess else AmberWarning),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (validationReport.isValid) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (validationReport.isValid) EmeraldSuccess else AmberWarning,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (validationReport.isValid) "Schema Ready (${validationReport.totalEntries} entries, ~${validationReport.estimatedTokens} tokens)"
                                    else "${validationReport.blockingErrors.size} Blocking Schema Issues",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (validationReport.isValid) EmeraldSuccess else AmberWarning
                                )
                            }
                            validationReport.blockingErrors.take(2).forEach { err ->
                                Text("• $err", style = MaterialTheme.typography.bodySmall, color = RoseError)
                            }
                            validationReport.warnings.take(2).forEach { warn ->
                                Text("• $warn", style = MaterialTheme.typography.bodySmall, color = AmberWarning)
                            }
                            if (!validationReport.isValid || validationReport.warnings.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = onAutoFixForExport,
                                    modifier = Modifier.fillMaxWidth().height(32.dp)
                                ) {
                                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Auto-Fix All Issues", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // SMART DATABANK TRIAGE (>1,500 TOKENS)
                // ==========================================
                if (oversizedItems.isNotEmpty()) {
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Smart Databank Triage (${oversizedItems.size} oversized entries)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberWarning
                                )
                            }
                            Text(
                                text = "Entries > 1,500 tokens risk context blowout. Offload them to Lumiverse Databanks or auto-split into modular entries:",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            oversizedItems.forEach { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                        Text("~${item.tokenCount} tokens • Slug: #${item.recommendedSlug}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OutlinedButton(
                                            onClick = { viewModel.autoSplitOversizedEntry(item.entryUid) },
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Text("Auto-Split", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // UNIVERSAL EXPORT TARGET SELECTOR
                // ==========================================
                Text("Select Export Schema:", style = MaterialTheme.typography.labelSmall, color = IrisLight)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    UniversalExportTarget.entries.forEach { target ->
                        val isSelected = selectedTarget == target
                        Surface(
                            color = if (isSelected) IrisPrimary.copy(alpha = 0.22f) else ObsidianElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isSelected) IrisLight else ObsidianBorder),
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
                                    Text(target.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = if (isSelected) IrisLight else TextPrimary)
                                    Surface(
                                        color = ObsidianAbyss,
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(1.dp, ObsidianBorder)
                                    ) {
                                        Text(
                                            text = ".${target.formatExtension}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = LuminaCyan,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(target.description, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                        }
                    }
                }

                // Export Actions & Compatibility Receipt
                val pending = uiState.pendingUniversalExport
                if (pending != null && pending.target == selectedTarget) {
                    val receipt = pending.receipt
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, IrisLight.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Compatibility Receipt • ${receipt.targetFormatName}", style = MaterialTheme.typography.titleSmall, color = LuminaCyan)
                            }
                            Text("Total Entries: ${receipt.totalEntries}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            if (receipt.preservedFields.isNotEmpty()) {
                                Text("✓ Preserved: ${receipt.preservedFields.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                            }
                            if (receipt.convertedEnums.isNotEmpty()) {
                                Text("⇄ Converted: ${receipt.convertedEnums.joinToString(" | ")}", style = MaterialTheme.typography.bodySmall, color = LuminaGold)
                            }
                            if (receipt.retainedRawExtensions.isNotEmpty()) {
                                Text("🛡 Retained Extensions: ${receipt.retainedRawExtensions.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = IrisLight)
                            }
                            if (receipt.unsupportedTargetMechanics.isNotEmpty()) {
                                Text("⚠ Advisory: ${receipt.unsupportedTargetMechanics.joinToString(" | ")}", style = MaterialTheme.typography.bodySmall, color = AmberWarning)
                            }
                            if (receipt.warnings.isNotEmpty()) {
                                Text("! Warnings: ${receipt.warnings.joinToString(" | ")}", style = MaterialTheme.typography.bodySmall, color = AmberWarning)
                            }
                        }
                    }

                    Surface(
                        color = ObsidianAbyss,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Ready to save: ${pending.fileName}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = EmeraldSuccess)
                            Text(
                                text = pending.payloadString.take(240) + "...",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = TextMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = {
                                        onSaveBytesToFile(pending.payloadString.toByteArray(Charsets.UTF_8), pending.fileName, pending.mimeType)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f).testTag("save_export_payload_button")
                                ) {
                                    Icon(Icons.Default.FileDownload, contentDescription = null, tint = ObsidianAbyss, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Download File", color = ObsidianAbyss, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Lorebook Export", pending.payloadString))
                                        Toast.makeText(context, "Copied ${pending.fileName} to clipboard!", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy")
                                }
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = { viewModel.exportWithUniversalTarget(selectedTarget) },
                        colors = ButtonDefaults.buttonColors(containerColor = IrisPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().testTag("generate_universal_export_button")
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export as ${selectedTarget.label}")
                    }
                }

                // Character Card & Bundle Exports
                val activeCard = project.characterCards.firstOrNull()
                if (activeCard != null) {
                    Text("Character Cards & Bundles:", style = MaterialTheme.typography.labelSmall, color = LuminaCyan)
                    Button(
                        onClick = onExportCharacterCardCharx,
                        colors = ButtonDefaults.buttonColors(containerColor = ArcaneViolet),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().testTag("export_card_charx_button")
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export '${activeCard.name}' Lumiverse Bundle (.charx)")
                    }
                    Button(
                        onClick = onExportCharacterCardPng,
                        colors = ButtonDefaults.buttonColors(containerColor = LuminaCyan),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().testTag("export_card_png_button")
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, tint = ObsidianAbyss, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export '${activeCard.name}' Portrait (.png + chara)", color = ObsidianAbyss, fontWeight = FontWeight.Bold)
                    }
                }

                // Import
                OutlinedButton(
                    onClick = onImportFile,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().testTag("import_file_button")
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import .charx, .png, .json, or Polyglot")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}
