package com.example.ui.editor

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AiPolishState
import com.example.ai.AiTone
import com.example.ai.AiWritingAssistant
import com.example.data.CvRepository
import com.example.model.CertificationEntry
import com.example.model.CvProfile
import com.example.model.DefaultTemplates
import com.example.model.EducationEntry
import com.example.model.WorkExperience
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class EditorSection(val label: String) {
    IDENTITY("Identity"),
    SUMMARY("Summary"),
    EXPERIENCE("Experience"),
    EDUCATION("Education"),
    SKILLS("Skills & More")
}

class CvEditorViewModel(
    private val cvId: String,
    private val repository: CvRepository,
    private val aiAssistant: AiWritingAssistant
) : ViewModel() {

    private val _cv = MutableStateFlow<CvProfile?>(null)
    val cv: StateFlow<CvProfile?> = _cv.asStateFlow()

    private val _activeSection = MutableStateFlow(EditorSection.IDENTITY)
    val activeSection: StateFlow<EditorSection> = _activeSection.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _aiState = MutableStateFlow<AiPolishState>(AiPolishState.Idle)
    val aiState: StateFlow<AiPolishState> = _aiState.asStateFlow()

    private val _aiTargetExperienceId = MutableStateFlow<String?>(null)
    val aiTargetExperienceId: StateFlow<String?> = _aiTargetExperienceId.asStateFlow()

    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            _cv.value = repository.getCv(cvId)
        }
    }

    fun selectSection(section: EditorSection) {
        _activeSection.value = section
    }

    fun updateCv(transform: (CvProfile) -> CvProfile) {
        val current = _cv.value ?: return
        val updated = transform(current).copy(updatedAt = System.currentTimeMillis())
        _cv.value = updated
        scheduleSave(updated)
    }

    private fun scheduleSave(profile: CvProfile) {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            _isSaving.value = true
            delay(350)
            repository.saveCv(profile)
            _isSaving.value = false
        }
    }

    fun flushSave(onSaved: () -> Unit = {}) {
        val profile = _cv.value ?: run {
            onSaved()
            return
        }
        saveJob?.cancel()
        viewModelScope.launch {
            _isSaving.value = true
            repository.saveCv(profile)
            _isSaving.value = false
            onSaved()
        }
    }

    fun setPortraitUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = repository.copyPickedPhotoToInternal(uri)
            if (savedPath != null) {
                updateCv { it.copy(photoPath = savedPath, styleConfig = it.styleConfig.copy(showPhoto = true)) }
            }
        }
    }

    fun clearPortrait() {
        updateCv { it.copy(photoPath = null) }
    }

    fun fillSampleProfile() {
        val current = _cv.value ?: return
        val preset = DefaultTemplates.curatedList.find { it.id == current.activePresetId }
            ?: DefaultTemplates.executive
        val sample = DefaultTemplates.buildSampleProfile(
            existingId = current.id,
            existingTitle = current.title,
            preset = preset
        ).copy(styleConfig = current.styleConfig)
        _cv.value = sample
        scheduleSave(sample)
    }

    fun upsertExperience(exp: WorkExperience) {
        updateCv { profile ->
            val exists = profile.experiences.any { it.id == exp.id }
            val nextList = if (exists) {
                profile.experiences.map { if (it.id == exp.id) exp else it }
            } else {
                listOf(exp) + profile.experiences
            }
            profile.copy(experiences = nextList)
        }
    }

    fun removeExperience(expId: String) {
        updateCv { profile ->
            profile.copy(experiences = profile.experiences.filterNot { it.id == expId })
        }
    }

    fun upsertEducation(edu: EducationEntry) {
        updateCv { profile ->
            val exists = profile.education.any { it.id == edu.id }
            val nextList = if (exists) {
                profile.education.map { if (it.id == edu.id) edu else it }
            } else {
                listOf(edu) + profile.education
            }
            profile.copy(education = nextList)
        }
    }

    fun removeEducation(eduId: String) {
        updateCv { profile ->
            profile.copy(education = profile.education.filterNot { it.id == eduId })
        }
    }

    fun addSkill(skill: String) {
        val trimmed = skill.trim()
        if (trimmed.isBlank()) return
        updateCv { profile ->
            if (profile.skills.any { it.equals(trimmed, ignoreCase = true) }) {
                profile
            } else {
                profile.copy(skills = profile.skills + trimmed)
            }
        }
    }

    fun removeSkill(skill: String) {
        updateCv { profile ->
            profile.copy(skills = profile.skills.filterNot { it == skill })
        }
    }

    fun upsertCertification(cert: CertificationEntry) {
        updateCv { profile ->
            val exists = profile.certifications.any { it.id == cert.id }
            val nextList = if (exists) {
                profile.certifications.map { if (it.id == cert.id) cert else it }
            } else {
                profile.certifications + cert
            }
            profile.copy(certifications = nextList)
        }
    }

    fun removeCertification(certId: String) {
        updateCv { profile ->
            profile.copy(certifications = profile.certifications.filterNot { it.id == certId })
        }
    }

    fun polishSummaryWithAi(tone: AiTone) {
        val profile = _cv.value ?: return
        _aiTargetExperienceId.value = null
        _aiState.value = AiPolishState.Loading
        viewModelScope.launch {
            val roles = profile.experiences.mapNotNull {
                listOf(it.role, it.company).filter { s -> s.isNotBlank() }.joinToString(" at ").takeIf { s -> s.isNotBlank() }
            }
            val result = aiAssistant.draftSummaries(
                fullName = profile.fullName,
                headline = profile.headline,
                skills = profile.skills,
                existingSummary = profile.summary,
                recentRoles = roles,
                tone = tone
            )
            _aiState.value = result.fold(
                onSuccess = { AiPolishState.SummarySuggestions(it) },
                onFailure = { AiPolishState.Error(it.message ?: "Failed to polish summary.") }
            )
        }
    }

    fun polishExperienceBulletsWithAi(exp: WorkExperience, tone: AiTone) {
        _aiTargetExperienceId.value = exp.id
        _aiState.value = AiPolishState.Loading
        viewModelScope.launch {
            val result = aiAssistant.polishExperienceBullets(
                role = exp.role,
                company = exp.company,
                rawBullets = exp.bullets,
                tone = tone
            )
            _aiState.value = result.fold(
                onSuccess = { AiPolishState.BulletSuggestions(it) },
                onFailure = { AiPolishState.Error(it.message ?: "Failed to polish bullets.") }
            )
        }
    }

    fun applySummarySuggestion(text: String) {
        updateCv { it.copy(summary = text) }
        dismissAiSheet()
    }

    fun applyBulletSuggestions(bullets: List<String>) {
        val targetId = _aiTargetExperienceId.value ?: return
        updateCv { profile ->
            profile.copy(
                experiences = profile.experiences.map { exp ->
                    if (exp.id == targetId) exp.copy(bullets = bullets) else exp
                }
            )
        }
        dismissAiSheet()
    }

    fun dismissAiSheet() {
        _aiState.value = AiPolishState.Idle
        _aiTargetExperienceId.value = null
    }

    class Factory(
        private val cvId: String,
        private val repository: CvRepository,
        private val aiAssistant: AiWritingAssistant
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CvEditorViewModel(cvId, repository, aiAssistant) as T
        }
    }
}
