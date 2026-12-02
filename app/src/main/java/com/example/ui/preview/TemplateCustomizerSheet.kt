package com.example.ui.preview

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AccentPalette
import com.example.model.BaseTemplateLayout
import com.example.model.FontPairing
import com.example.model.PdfPageSize
import com.example.model.SpacingDensity
import com.example.model.TemplatePreset
import com.example.model.TemplateStyleConfig

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TemplateCustomizerSheet(
    currentStyle: TemplateStyleConfig,
    activePresetId: String,
    presets: List<TemplatePreset>,
    onApplyPreset: (TemplatePreset) -> Unit,
    onUpdateStyle: ((TemplateStyleConfig) -> TemplateStyleConfig) -> Unit,
    onMoveSection: (Int, Int) -> Unit,
    onSaveCustomTemplate: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showSaveDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Template Studio", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Customize layout, palette, fonts & save presets",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showSaveDialog = true },
                    modifier = Modifier.testTag("save_custom_template_button"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Preset")
                }
            }

            // Saved Presets Strip (Curated + Custom)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Saved Templates", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets, key = { it.id }) { preset ->
                        val selected = preset.id == activePresetId
                        FilterChip(
                            selected = selected,
                            onClick = { onApplyPreset(preset) },
                            label = {
                                Text(if (preset.isBuiltIn) preset.name else "${preset.name} ★")
                            }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Base Layout
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Layout Architecture", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BaseTemplateLayout.entries.forEach { layout ->
                        FilterChip(
                            selected = currentStyle.baseLayout == layout,
                            onClick = {
                                onUpdateStyle { it.copy(baseLayout = layout) }
                            },
                            label = { Text(layout.displayName) }
                        )
                    }
                }
            }

            // Accent Color
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Accent Ink", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AccentPalette.entries.forEach { palette ->
                        val color = Color(palette.primaryHex)
                        val selected = currentStyle.accentPalette == palette
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (selected) {
                                        Modifier.border(3.dp, MaterialTheme.colorScheme.secondary, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { onUpdateStyle { it.copy(accentPalette = palette) } },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = palette.displayName, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            // Font Pairing
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Typography", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FontPairing.entries.forEach { pairing ->
                        FilterChip(
                            selected = currentStyle.fontPairing == pairing,
                            onClick = { onUpdateStyle { it.copy(fontPairing = pairing) } },
                            label = { Text(pairing.displayName) }
                        )
                    }
                }
            }

            // Density & Page Size
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Spacing", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SpacingDensity.entries.forEach { density ->
                            FilterChip(
                                selected = currentStyle.density == density,
                                onClick = { onUpdateStyle { it.copy(density = density) } },
                                label = { Text(density.displayName) }
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paper Size", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PdfPageSize.entries.forEach { size ->
                            FilterChip(
                                selected = currentStyle.pageSize == size,
                                onClick = { onUpdateStyle { it.copy(pageSize = size) } },
                                label = { Text(size.displayName) }
                            )
                        }
                    }
                }
            }

            // Photo Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Include Profile Photo", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Applies to Modern and Creative layouts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = currentStyle.showPhoto,
                    onCheckedChange = { checked -> onUpdateStyle { it.copy(showPhoto = checked) } }
                )
            }

            // Section Ordering
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Section Order", style = MaterialTheme.typography.titleSmall)
                currentStyle.sectionOrder.forEachIndexed { index, section ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(section.displayName, style = MaterialTheme.typography.bodyMedium)
                            Row {
                                IconButton(
                                    onClick = { onMoveSection(index, -1) },
                                    enabled = index > 0
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onMoveSection(index, 1) },
                                    enabled = index < currentStyle.sectionOrder.lastIndex
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom Template") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Save your current layout, color, typography, and section order as a reusable template on this device.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Template Name (e.g. Tech Navy)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_template_name_input")
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Notes (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCustomTemplate(name.trim(), desc.trim())
                        showSaveDialog = false
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text("Save Template")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }
}
