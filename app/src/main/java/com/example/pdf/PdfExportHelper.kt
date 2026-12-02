package com.example.pdf

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.model.CvProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object PdfExportHelper {

    fun suggestedFileName(cv: CvProfile): String {
        val base = cv.fullName.ifBlank { cv.title.ifBlank { "Resume" } }
            .replace(Regex("[^A-Za-z0-9._-]+"), "_")
            .trim('_')
            .ifBlank { "Resume" }
        return "${base}_CV.pdf"
    }

    suspend fun writePdfToDestinationUri(
        context: Context,
        sourcePdf: File,
        destinationUri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(destinationUri)?.use { output ->
                sourcePdf.inputStream().use { input ->
                    input.copyTo(output)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open selected storage destination."))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun sharePdf(context: Context, pdfFile: File, cv: CvProfile, emailFocus: Boolean) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val personName = cv.fullName.ifBlank { cv.title.ifBlank { "Candidate" } }
        val subject = "$personName — Curriculum Vitae"
        val body = buildString {
            appendLine("Hello,")
            appendLine()
            appendLine("Please find attached my updated CV ($subject).")
            if (cv.headline.isNotBlank()) {
                appendLine("Role: ${cv.headline}")
            }
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooserTitle = if (emailFocus) "Send CV via Email" else "Share CV PDF"
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }
}
