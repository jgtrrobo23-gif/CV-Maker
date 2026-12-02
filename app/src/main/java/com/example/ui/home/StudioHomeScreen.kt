package com.example.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.BaseTemplateLayout
import com.example.model.CvProfile
import com.example.model.TemplatePreset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudioHomeScreen(
    viewModel: StudioHomeViewModel,
    onOpenEditor: (String) -> Unit,
    onOpenPreview: (String) -> Unit
) {
    val cvs by viewModel.cvs.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()

    val curatedTemplates = remember(presets) { presets.filter { it.isBuiltIn } }
    val customTemplates = remember(presets) { presets.filterNot { it.isBuiltIn } }
    var pendingDeleteCv by remember { mutableStateOf<CvProfile?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item {
                    StudioTopHeader(
                        onCreateNew = {
                            viewModel.createNewCv(curatedTemplates.first()) { newId ->
                                onOpenEditor(newId)
                            }
                        }
                    )
                }

                item {
                    EditorialHeroCard(
                        cvCount = cvs.size,
                        onCreateNew = {
                            viewModel.createNewCv(curatedTemplates.first()) { newId ->
                                onOpenEditor(newId)
                            }
                        }
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeaderRow(
                            title = "Curated Templates",
                            badge = "${curatedTemplates.size} STYLES"
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(curatedTemplates, key = { it.id }) { preset ->
                                TemplateShowcaseCard(
                                    preset = preset,
                                    onUseTemplate = {
                                        viewModel.createNewCv(preset) { newId ->
                                            onOpenEditor(newId)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                if (customTemplates.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeaderRow(
                                title = "My Custom Templates",
                                badge = "${customTemplates.size} SAVED"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(customTemplates, key = { it.id }) { preset ->
                                    CustomTemplateCard(
                                        preset = preset,
                                        onUse = {
                                            viewModel.createNewCv(preset) { newId ->
                                                onOpenEditor(newId)
                                            }
                                        },
                                        onDelete = { viewModel.deleteCustomPreset(preset.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeaderRow(
                        title = "Your Resumes",
                        badge = if (cvs.isEmpty()) "READY" else "${cvs.size} ON DEVICE"
                    )
                }

                if (cvs.isEmpty()) {
                    item {
                        EmptyCvStateCard(
                            onCreateNew = {
                                viewModel.createNewCv(curatedTemplates.first()) { newId ->
                                    onOpenEditor(newId)
                                }
                            }
                        )
                    }
                } else {
                    items(cvs, key = { it.id }) { cv ->
                        CvDocumentCard(
                            cv = cv,
                            onEdit = { onOpenEditor(cv.id) },
                            onPreview = { onOpenPreview(cv.id) },
                            onDuplicate = { viewModel.duplicateCv(cv) },
                            onDelete = { pendingDeleteCv = cv }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteCv?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCv = null },
            title = { Text("Delete CV?") },
            text = {
                Text("Remove \"${target.title.ifBlank { target.fullName.ifBlank { "Untitled CV" } }}\" from this device? Any PDFs you already exported will remain safe.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCv(target.id)
                        pendingDeleteCv = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCv = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StudioTopHeader(onCreateNew: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.studio_subtitle),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Button(
            onClick = onCreateNew,
            modifier = Modifier.testTag("header_new_cv_button"),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("New CV")
        }
    }
}

@Composable
private fun EditorialHeroCard(
    cvCount: Int,
    onCreateNew: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_studio_editorial),
                    contentDescription = stringResource(R.string.cd_studio_illustration),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "AI POLISH + LOCAL PDF",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (cvCount == 0) "Craft a print-ready CV in minutes" else "Keep your career editions sharp",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Fill your details once, switch between curated or custom templates anytime, polish bullets with AI, and export PDFs straight to phone storage or Gmail.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onCreateNew,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("create_new_cv_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Text(stringResource(R.string.action_new_cv))
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(title: String, badge: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun TemplateShowcaseCard(
    preset: TemplatePreset,
    onUseTemplate: () -> Unit
) {
    val accent = Color(preset.style.accentPalette.primaryHex)
    val tint = Color(preset.style.accentPalette.tintHex)

    Card(
        modifier = Modifier
            .width(176.dp)
            .testTag("template_card_${preset.id}")
            .clickable(onClick = onUseTemplate),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Miniature schematic wireframe of the PDF template
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
                shape = RoundedCornerShape(8.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE5E0D8))
            ) {
                TemplateMiniPreview(layout = preset.style.baseLayout, accent = accent, tint = tint)
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = "Use template",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun TemplateMiniPreview(
    layout: BaseTemplateLayout,
    accent: Color,
    tint: Color
) {
    when (layout) {
        BaseTemplateLayout.CREATIVE -> {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .width(46.dp)
                        .fillMaxSize()
                        .background(tint)
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(accent.copy(alpha = 0.85f)))
                    Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(accent.copy(alpha = 0.4f)))
                    Box(modifier = Modifier.fillMaxWidth(0.8f).height(3.dp).background(accent.copy(alpha = 0.25f)))
                }
                Column(
                    modifier = Modifier.weight(1f).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth(0.75f).height(6.dp).background(accent))
                    Box(modifier = Modifier.fillMaxWidth(0.5f).height(3.dp).background(Color(0xFF9AA5B1)))
                    Spacer(Modifier.height(3.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(Color(0xFFCBD2D9)))
                    Box(modifier = Modifier.fillMaxWidth(0.9f).height(3.dp).background(Color(0xFFCBD2D9)))
                    Box(modifier = Modifier.fillMaxWidth(0.65f).height(3.dp).background(Color(0xFFCBD2D9)))
                }
            }
        }
        BaseTemplateLayout.MODERN -> {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxWidth().height(6.dp).background(accent))
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                            Box(modifier = Modifier.fillMaxWidth(0.7f).height(6.dp).background(accent))
                            Box(modifier = Modifier.fillMaxWidth(0.5f).height(3.dp).background(Color(0xFF9AA5B1)))
                        }
                        Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(tint))
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(tint))
                    Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(Color(0xFFCBD2D9)))
                    Box(modifier = Modifier.fillMaxWidth(0.85f).height(3.dp).background(Color(0xFFCBD2D9)))
                }
            }
        }
        BaseTemplateLayout.EXECUTIVE -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.fillMaxWidth(0.65f).height(6.dp).background(accent))
                Box(modifier = Modifier.fillMaxWidth(0.45f).height(3.dp).background(Color(0xFF9AA5B1)))
                Box(modifier = Modifier.fillMaxWidth().height(1.5.dp).background(accent))
                Spacer(Modifier.height(2.dp))
                Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(Color(0xFFCBD2D9)))
                Box(modifier = Modifier.fillMaxWidth(0.92f).height(3.dp).background(Color(0xFFCBD2D9)))
                Box(modifier = Modifier.fillMaxWidth(0.78f).height(3.dp).background(Color(0xFFCBD2D9)))
            }
        }
        BaseTemplateLayout.ATS_MINIMAL -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth(0.55f).height(6.dp).background(Color.Black))
                Box(modifier = Modifier.fillMaxWidth(0.8f).height(2.5.dp).background(Color(0xFF616E7C)))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.Black))
                Box(modifier = Modifier.fillMaxWidth(0.35f).height(3.dp).background(Color.Black))
                Box(modifier = Modifier.fillMaxWidth().height(2.5.dp).background(Color(0xFF9AA5B1)))
                Box(modifier = Modifier.fillMaxWidth(0.9f).height(2.5.dp).background(Color(0xFF9AA5B1)))
            }
        }
    }
}

@Composable
private fun CustomTemplateCard(
    preset: TemplatePreset,
    onUse: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(preset.style.accentPalette.primaryHex)
    Card(
        modifier = Modifier
            .width(210.dp)
            .clickable(onClick = onUse),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${preset.style.baseLayout.displayName} • ${preset.style.pageSize.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete custom template",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyCvStateCard(onCreateNew: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Rounded.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "No saved CVs yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Start a blank CV or pick any curated template above. Everything stays stored privately on your phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onCreateNew,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Start First CV")
            }
        }
    }
}

@Composable
private fun CvDocumentCard(
    cv: CvProfile,
    onEdit: () -> Unit,
    onPreview: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(cv.styleConfig.accentPalette.primaryHex)
    val dateLabel = remember(cv.updatedAt) {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(cv.updatedAt))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("cv_card_${cv.id}")
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cv.fullName.trim().take(2).uppercase().ifBlank { "CV" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = cv.title.ifBlank { cv.fullName.ifBlank { "Untitled CV" } },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = cv.headline.ifBlank {
                            cv.fullName.ifBlank { "Tap to enter your career details" }
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    color = accent.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = cv.styleConfig.baseLayout.displayName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Updated $dateLabel • ${cv.styleConfig.pageSize.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDuplicate) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate CV", modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete CV", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                    }
                    OutlinedButton(
                        onClick = onEdit,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit")
                    }
                    Button(
                        onClick = onPreview,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                }
            }
        }
    }
}
