package com.example.data

import android.content.Context
import com.example.ai.AiWritingAssistant
import com.example.pdf.PdfGenerator
import com.example.pdf.PdfPreviewRenderer

class FolioContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database by lazy { FolioDatabase.getInstance(appContext) }

    val repository: CvRepository by lazy {
        CvRepository(
            context = appContext,
            cvDao = database.cvDao(),
            presetDao = database.templatePresetDao()
        )
    }

    val aiAssistant: AiWritingAssistant by lazy { AiWritingAssistant() }
    val pdfGenerator: PdfGenerator by lazy { PdfGenerator(appContext) }
    val pdfPreviewRenderer: PdfPreviewRenderer by lazy { PdfPreviewRenderer() }
    val cacheDir get() = appContext.cacheDir
}
