package com.example.ui.preview

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CvRepository
import com.example.model.CvProfile
import com.example.model.CvSectionKey
import com.example.model.DefaultTemplates
import com.example.model.TemplatePreset
import com.example.model.TemplateStyleConfig
import com.example.pdf.PdfGenerator
import com.example.pdf.PdfPreviewRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface PdfPreviewUiState {
    data object Loading : PdfPreviewUiState
    data class Ready(
        val cv: CvProfile,
        val pdfFile: File,
        val pageBitmaps: List<Bitmap>
    ) : PdfPreviewUiState
    data class Error(val message: String) : PdfPreviewUiState
}

class TemplatePreviewViewModel(
    private val cvId: String,
    private val repository: CvRepository,
    private val pdfGenerator: PdfGenerator,
    private val pdfPreviewRenderer: PdfPreviewRenderer,
    private val cacheDir: File
) : ViewModel() {

    private val _previewState = MutableStateFlow<PdfPreviewUiState>(PdfPreviewUiState.Loading)
    val previewState: StateFlow<PdfPreviewUiState> = _previewState.asStateFlow()

    val presets: StateFlow<List<TemplatePreset>> = repository.allPresets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DefaultTemplates.curatedList
    )

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        loadAndRender()
    }

    fun loadAndRender() {
        viewModelScope.launch {
            _previewState.value = PdfPreviewUiState.Loading
            val cv = repository.getCv(cvId)
            if (cv == null) {
                _previewState.value = PdfPreviewUiState.Error("CV could not be found on this device.")
                return@launch
            }
            renderCv(cv)
        }
    }

    private suspend fun renderCv(cv: CvProfile) {
        try {
            val outFile = withContext(Dispatchers.IO) {
                val pdfDir = File(cacheDir, "pdfs").apply { mkdirs() }
                val file = File(pdfDir, "cv_${cv.id}.pdf")
                pdfGenerator.generatePdf(cv, file)
            }
            val bitmaps = pdfPreviewRenderer.renderPages(outFile)
            if (bitmaps.isEmpty()) {
                _previewState.value = PdfPreviewUiState.Error("PDF rendered zero pages.")
            } else {
                _previewState.value = PdfPreviewUiState.Ready(
                    cv = cv,
                    pdfFile = outFile,
                    pageBitmaps = bitmaps
                )
            }
        } catch (e: Exception) {
            _previewState.value = PdfPreviewUiState.Error(e.localizedMessage ?: "Failed to generate PDF.")
        }
    }

    fun applyPreset(preset: TemplatePreset) {
        val current = (_previewState.value as? PdfPreviewUiState.Ready)?.cv ?: return
        val updated = current.copy(
            activePresetId = preset.id,
            styleConfig = preset.style,
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.saveCv(updated)
            renderCv(updated)
        }
    }

    fun updateStyle(transform: (TemplateStyleConfig) -> TemplateStyleConfig) {
        val current = (_previewState.value as? PdfPreviewUiState.Ready)?.cv ?: return
        val updated = current.copy(
            styleConfig = transform(current.styleConfig),
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.saveCv(updated)
            renderCv(updated)
        }
    }

    fun moveSection(index: Int, delta: Int) {
        updateStyle { style ->
            val list = style.sectionOrder.toMutableList()
            val target = index + delta
            if (index in list.indices && target in list.indices) {
                val item = list.removeAt(index)
                list.add(target, item)
            }
            style.copy(sectionOrder = list)
        }
    }

    fun saveAsCustomTemplate(name: String, description: String) {
        val current = (_previewState.value as? PdfPreviewUiState.Ready)?.cv ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            val created = repository.saveCustomTemplatePreset(
                name = name,
                description = description,
                styleConfig = current.styleConfig
            )
            val updated = current.copy(activePresetId = created.id)
            repository.saveCv(updated)
            _statusMessage.value = "Saved custom template \"${created.name}\""
        }
    }

    fun showStatus(message: String) {
        _statusMessage.value = message
    }

    fun clearStatus() {
        _statusMessage.value = null
    }

    class Factory(
        private val cvId: String,
        private val repository: CvRepository,
        private val pdfGenerator: PdfGenerator,
        private val pdfPreviewRenderer: PdfPreviewRenderer,
        private val cacheDir: File
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TemplatePreviewViewModel(
                cvId = cvId,
                repository = repository,
                pdfGenerator = pdfGenerator,
                pdfPreviewRenderer = pdfPreviewRenderer,
                cacheDir = cacheDir
            ) as T
        }
    }
}
