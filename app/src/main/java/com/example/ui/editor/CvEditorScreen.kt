package com.example.ui.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.AiPolishState
import com.example.ai.AiTone
import com.example.model.CertificationEntry
import com.example.model.CvProfile
import com.example.model.EducationEntry
import com.example.model.WorkExperience
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CvEditorScreen(
    viewModel: CvEditorViewModel,
    onBack: () -> Unit,
    onPreviewPdf: (String) -> Unit
) {
    val cv by viewModel.cv.collectAsStateWithLifecycle()
    val activeSection by viewModel.activeSection.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val aiTargetExpId by viewModel.aiTargetExperienceId.collectAsStateWithLifecycle()

    var selectedTone by remember { mutableStateOf(AiTone.IMPACT) }
    var editingExperience by remember { mutableStateOf<WorkExperience?>(null) }
    var editingEducation by remember { mutableStateOf<EducationEntry?>(null) }
    var editingCert by remember { mutableStateOf<CertificationEntry?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.setPortraitUri(it) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = { viewModel.flushSave(onBack) }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = cv?.title?.ifBlank { "Untitled CV" } ?: "Loading...",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isSaving) "Saving..." else stringResource(R.string.status_saved_on_device),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    cv?.let { profile ->
                        Button(
                            onClick = {
                                viewModel.flushSave { onPreviewPdf(profile.id) }
                            },
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .testTag("preview_pdf_button"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_preview_pdf))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val profile = cv
        if (profile == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                // Section Chip Tabs
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(EditorSection.entries) { section ->
                        FilterChip(
                            selected = activeSection == section,
                            onClick = { viewModel.selectSection(section) },
                            label = { Text(section.label) },
                            modifier = Modifier.testTag("section_tab_${section.name.lowercase()}")
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (profile.isMostlyEmpty) {
                        SampleFillHintBanner(onFillSample = { viewModel.fillSampleProfile() })
                    }

                    when (activeSection) {
                        EditorSection.IDENTITY -> IdentitySectionForm(
                            profile = profile,
                            onUpdate = { viewModel.updateCv(it) },
                            onPickPhoto = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemovePhoto = { viewModel.clearPortrait() }
                        )
                        EditorSection.SUMMARY -> SummarySectionForm(
                            summary = profile.summary,
                            onSummaryChange = { text -> viewModel.updateCv { it.copy(summary = text) } },
                            onPolishWithAi = { viewModel.polishSummaryWithAi(selectedTone) }
                        )
                        EditorSection.EXPERIENCE -> ExperienceSectionForm(
                            experiences = profile.experiences,
                            onAddExperience = {
                                editingExperience = WorkExperience(id = UUID.randomUUID().toString())
                            },
                            onEditExperience = { editingExperience = it },
                            onDeleteExperience = { viewModel.removeExperience(it) },
                            onPolishBullets = { exp ->
                                viewModel.polishExperienceBulletsWithAi(exp, selectedTone)
                            }
                        )
                        EditorSection.EDUCATION -> EducationSectionForm(
                            educationList = profile.education,
                            onAddEducation = {
                                editingEducation = EducationEntry(id = UUID.randomUUID().toString())
                            },
                            onEditEducation = { editingEducation = it },
                            onDeleteEducation = { viewModel.removeEducation(it) }
                        )
                        EditorSection.SKILLS -> SkillsAndMoreForm(
                            skills = profile.skills,
                            certifications = profile.certifications,
                            onAddSkill = { viewModel.addSkill(it) },
                            onRemoveSkill = { viewModel.removeSkill(it) },
                            onAddCertification = {
                                editingCert = CertificationEntry(id = UUID.randomUUID().toString())
                            },
                            onEditCertification = { editingCert = it },
                            onDeleteCertification = { viewModel.removeCertification(it) }
                        )
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (aiState !is AiPolishState.Idle) {
        val targetExp = cv?.experiences?.find { it.id == aiTargetExpId }
        AiPolishSheet(
            aiState = aiState,
            isBulletMode = aiTargetExpId != null,
            selectedTone = selectedTone,
            onToneSelected = { selectedTone = it },
            onRetryOrRegenerate = { tone ->
                if (targetExp != null) {
                    viewModel.polishExperienceBulletsWithAi(targetExp, tone)
                } else {
                    viewModel.polishSummaryWithAi(tone)
                }
            },
            onApplySummary = { viewModel.applySummarySuggestion(it) },
            onApplyBullets = { viewModel.applyBulletSuggestions(it) },
            onDismiss = { viewModel.dismissAiSheet() }
        )
    }

    editingExperience?.let { exp ->
        ExperienceEditorDialog(
            initial = exp,
            onDismiss = { editingExperience = null },
            onSave = { updated ->
                viewModel.upsertExperience(updated)
                editingExperience = null
            }
        )
    }

    editingEducation?.let { edu ->
        EducationEditorDialog(
            initial = edu,
            onDismiss = { editingEducation = null },
            onSave = { updated ->
                viewModel.upsertEducation(updated)
                editingEducation = null
            }
        )
    }

    editingCert?.let { cert ->
        CertificationEditorDialog(
            initial = cert,
            onDismiss = { editingCert = null },
            onSave = { updated ->
                viewModel.upsertCertification(updated)
                editingCert = null
            }
        )
    }
}

@Composable
private fun SampleFillHintBanner(onFillSample: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Want to preview a full layout right away?", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Load an example career profile you can freely edit or clear.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            TextButton(onClick = onFillSample) {
                Text("Fill Sample")
            }
        }
    }
}

@Composable
private fun IdentitySectionForm(
    profile: CvProfile,
    onUpdate: ((CvProfile) -> CvProfile) -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Document & Portrait", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = profile.title,
                onValueChange = { v -> onUpdate { it.copy(title = v) } },
                label = { Text("CV Document Label (e.g. Product Lead CV)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cv_title_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    val photoFile = profile.photoPath?.let { File(it) }?.takeIf { it.exists() }
                    if (photoFile != null) {
                        AsyncImage(
                            model = photoFile,
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Optional Profile Photo", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Shown in Modern and Creative templates when enabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (profile.photoPath != null) {
                    IconButton(onClick = onRemovePhoto) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.cd_remove_photo))
                    }
                }
                OutlinedButton(
                    onClick = onPickPhoto,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = stringResource(R.string.cd_add_photo), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (profile.photoPath == null) "Photo" else "Change")
                }
            }
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Contact Details", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = profile.fullName,
                onValueChange = { v -> onUpdate { it.copy(fullName = v) } },
                label = { Text("Full Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("full_name_input")
            )
            OutlinedTextField(
                value = profile.headline,
                onValueChange = { v -> onUpdate { it.copy(headline = v) } },
                label = { Text("Professional Title / Headline") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("headline_input")
            )
            OutlinedTextField(
                value = profile.email,
                onValueChange = { v -> onUpdate { it.copy(email = v) } },
                label = { Text("Email Address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("email_input")
            )
            OutlinedTextField(
                value = profile.phone,
                onValueChange = { v -> onUpdate { it.copy(phone = v) } },
                label = { Text("Phone Number") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("phone_input")
            )
            OutlinedTextField(
                value = profile.location,
                onValueChange = { v -> onUpdate { it.copy(location = v) } },
                label = { Text("City & Country") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = profile.website,
                onValueChange = { v -> onUpdate { it.copy(website = v) } },
                label = { Text("LinkedIn / Portfolio URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SummarySectionForm(
    summary: String,
    onSummaryChange: (String) -> Unit,
    onPolishWithAi: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Professional Summary", style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = onPolishWithAi,
                    modifier = Modifier.testTag("ai_summary_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (summary.isBlank()) "Draft with AI" else "Polish with AI")
                }
            }

            OutlinedTextField(
                value = summary,
                onValueChange = onSummaryChange,
                label = { Text("2–4 sentences summarizing your experience and impact") },
                minLines = 5,
                maxLines = 9,
                modifier = Modifier.fillMaxWidth().testTag("summary_input")
            )
        }
    }
}

@Composable
private fun ExperienceSectionForm(
    experiences: List<WorkExperience>,
    onAddExperience: () -> Unit,
    onEditExperience: (WorkExperience) -> Unit,
    onDeleteExperience: (String) -> Unit,
    onPolishBullets: (WorkExperience) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Work Experience", style = MaterialTheme.typography.titleMedium)
        Button(
            onClick = onAddExperience,
            modifier = Modifier.testTag("add_experience_button"),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Role")
        }
    }

    if (experiences.isEmpty()) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Text(
                text = "No roles added yet. Tap \"Add Role\" to enter your work history and accomplishments.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(18.dp)
            )
        }
    } else {
        experiences.forEach { exp ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = exp.role.ifBlank { "Untitled Role" },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = listOf(exp.company, exp.location).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val dates = listOf(
                                exp.startDate,
                                if (exp.isCurrent) "Present" else exp.endDate
                            ).filter { it.isNotBlank() }.joinToString(" – ")
                            if (dates.isNotBlank()) {
                                Text(
                                    text = dates,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = { onEditExperience(exp) }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit experience")
                            }
                            IconButton(onClick = { onDeleteExperience(exp.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete experience", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    exp.bullets.filter { it.isNotBlank() }.forEach { bullet ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("•", color = MaterialTheme.colorScheme.secondary)
                            Text(bullet, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    OutlinedButton(
                        onClick = { onPolishBullets(exp) },
                        modifier = Modifier.testTag("ai_bullets_button_${exp.id}"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(6.dp))
                        Text("Polish Bullets with AI", color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun EducationSectionForm(
    educationList: List<EducationEntry>,
    onAddEducation: () -> Unit,
    onEditEducation: (EducationEntry) -> Unit,
    onDeleteEducation: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Education", style = MaterialTheme.typography.titleMedium)
        Button(
            onClick = onAddEducation,
            modifier = Modifier.testTag("add_education_button"),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Degree")
        }
    }

    if (educationList.isEmpty()) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Text(
                text = "Add your degrees, diplomas, or bootcamps.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(18.dp)
            )
        }
    } else {
        educationList.forEach { edu ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = listOf(edu.degree, edu.field).filter { it.isNotBlank() }.joinToString(" in ").ifBlank { "Degree" },
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = listOf(edu.institution, edu.graduationYear).filter { it.isNotBlank() }.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (edu.details.isNotBlank()) {
                            Text(edu.details, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row {
                        IconButton(onClick = { onEditEducation(edu) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit education")
                        }
                        IconButton(onClick = { onDeleteEducation(edu.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete education", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillsAndMoreForm(
    skills: List<String>,
    certifications: List<CertificationEntry>,
    onAddSkill: (String) -> Unit,
    onRemoveSkill: (String) -> Unit,
    onAddCertification: () -> Unit,
    onEditCertification: (CertificationEntry) -> Unit,
    onDeleteCertification: (String) -> Unit
) {
    var skillDraft by remember { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Skills", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = skillDraft,
                    onValueChange = { skillDraft = it },
                    label = { Text("Add a skill (e.g. Kotlin, Figma)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("skill_input")
                )
                Button(
                    onClick = {
                        onAddSkill(skillDraft)
                        skillDraft = ""
                    },
                    modifier = Modifier.height(52.dp).testTag("add_skill_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Add")
                }
            }

            if (skills.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    skills.forEach { skill ->
                        InputChip(
                            selected = true,
                            onClick = { onRemoveSkill(skill) },
                            label = { Text(skill) },
                            trailingIcon = {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove $skill", modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Projects & Certifications", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = onAddCertification, shape = RoundedCornerShape(10.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add")
        }
    }

    certifications.forEach { cert ->
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(cert.title.ifBlank { "Credential" }, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = listOf(cert.issuer, cert.year).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = { onEditCertification(cert) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit certification")
                    }
                    IconButton(onClick = { onDeleteCertification(cert.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete certification", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExperienceEditorDialog(
    initial: WorkExperience,
    onDismiss: () -> Unit,
    onSave: (WorkExperience) -> Unit
) {
    var role by remember { mutableStateOf(initial.role) }
    var company by remember { mutableStateOf(initial.company) }
    var location by remember { mutableStateOf(initial.location) }
    var startDate by remember { mutableStateOf(initial.startDate) }
    var endDate by remember { mutableStateOf(initial.endDate) }
    var isCurrent by remember { mutableStateOf(initial.isCurrent) }
    var bulletsText by remember { mutableStateOf(initial.bullets.joinToString("\n")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.role.isBlank()) "Add Work Experience" else "Edit Work Experience") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Job Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Start (e.g. Jan 2022)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endDate, onValueChange = { endDate = it }, enabled = !isCurrent, label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("I currently work here", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isCurrent, onCheckedChange = { isCurrent = it })
                }
                OutlinedTextField(
                    value = bulletsText,
                    onValueChange = { bulletsText = it },
                    label = { Text("Achievements (one bullet per line)") },
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bullets = bulletsText.lines()
                        .map { it.trim().trimStart('•', '-', '*', ' ') }
                        .filter { it.isNotBlank() }
                    onSave(
                        initial.copy(
                            role = role.trim(),
                            company = company.trim(),
                            location = location.trim(),
                            startDate = startDate.trim(),
                            endDate = if (isCurrent) "Present" else endDate.trim(),
                            isCurrent = isCurrent,
                            bullets = bullets
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EducationEditorDialog(
    initial: EducationEntry,
    onDismiss: () -> Unit,
    onSave: (EducationEntry) -> Unit
) {
    var institution by remember { mutableStateOf(initial.institution) }
    var degree by remember { mutableStateOf(initial.degree) }
    var field by remember { mutableStateOf(initial.field) }
    var year by remember { mutableStateOf(initial.graduationYear) }
    var details by remember { mutableStateOf(initial.details) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.institution.isBlank()) "Add Education" else "Edit Education") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = institution, onValueChange = { institution = it }, label = { Text("School / University") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = degree, onValueChange = { degree = it }, label = { Text("Degree (e.g. B.S., MBA)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = field, onValueChange = { field = it }, label = { Text("Field of Study") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Graduation Year") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Honors / GPA (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            institution = institution.trim(),
                            degree = degree.trim(),
                            field = field.trim(),
                            graduationYear = year.trim(),
                            details = details.trim()
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CertificationEditorDialog(
    initial: CertificationEntry,
    onDismiss: () -> Unit,
    onSave: (CertificationEntry) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var issuer by remember { mutableStateOf(initial.issuer) }
    var year by remember { mutableStateOf(initial.year) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Project or Certification") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = issuer, onValueChange = { issuer = it }, label = { Text("Issuer or Project Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Year") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(initial.copy(title = title.trim(), issuer = issuer.trim(), year = year.trim()))
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
