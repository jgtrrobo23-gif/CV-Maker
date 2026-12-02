package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CvRepository
import com.example.model.CvProfile
import com.example.model.DefaultTemplates
import com.example.model.TemplatePreset
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudioHomeViewModel(
    private val repository: CvRepository
) : ViewModel() {

    val cvs: StateFlow<List<CvProfile>> = repository.allCvs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val presets: StateFlow<List<TemplatePreset>> = repository.allPresets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DefaultTemplates.curatedList
    )

    init {
        viewModelScope.launch {
            repository.ensureBuiltInTemplatesSeeded()
        }
    }

    fun createNewCv(preset: TemplatePreset = DefaultTemplates.executive, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val created = repository.createNewCv(preset)
            onCreated(created.id)
        }
    }

    fun duplicateCv(cv: CvProfile) {
        viewModelScope.launch {
            repository.duplicateCv(cv)
        }
    }

    fun deleteCv(cvId: String) {
        viewModelScope.launch {
            repository.deleteCv(cvId)
        }
    }

    fun deleteCustomPreset(presetId: String) {
        viewModelScope.launch {
            repository.deleteCustomPreset(presetId)
        }
    }

    class Factory(private val repository: CvRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudioHomeViewModel(repository) as T
        }
    }
}
