package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.model.CvProfile
import com.example.model.DefaultTemplates
import com.example.model.TemplatePreset
import com.example.model.TemplateStyleConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

private const val TAG = "CvRepository"

class CvRepository(
    private val context: Context,
    private val cvDao: CvDao,
    private val presetDao: TemplatePresetDao
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val allCvs: Flow<List<CvProfile>> = cvDao.observeAllCvs().map { entities ->
        entities.mapNotNull { decodeCv(it) }
    }

    val allPresets: Flow<List<TemplatePreset>> = presetDao.observeAllPresets().map { entities ->
        val decoded = entities.mapNotNull { decodePreset(it) }
        decoded.ifEmpty { DefaultTemplates.curatedList }
    }

    suspend fun ensureBuiltInTemplatesSeeded() {
        val entities = DefaultTemplates.curatedList.map { preset ->
            TemplatePresetEntity(
                id = preset.id,
                name = preset.name,
                isBuiltIn = preset.isBuiltIn,
                createdAt = preset.createdAt,
                payloadJson = json.encodeToString(preset)
            )
        }
        presetDao.insertAllIgnore(entities)
    }

    fun observeCv(id: String): Flow<CvProfile?> = cvDao.observeCvById(id).map { entity ->
        entity?.let { decodeCv(it) }
    }

    suspend fun getCv(id: String): CvProfile? = cvDao.getCvById(id)?.let { decodeCv(it) }

    suspend fun createNewCv(preset: TemplatePreset = DefaultTemplates.executive): CvProfile {
        ensureBuiltInTemplatesSeeded()
        val cv = CvProfile(
            id = UUID.randomUUID().toString(),
            title = "Untitled CV",
            activePresetId = preset.id,
            styleConfig = preset.style,
            updatedAt = System.currentTimeMillis()
        )
        saveCv(cv)
        return cv
    }

    suspend fun saveCv(cv: CvProfile) {
        val updated = cv.copy(updatedAt = System.currentTimeMillis())
        val entity = CvEntity(
            id = updated.id,
            title = updated.title.ifBlank { "Untitled CV" },
            updatedAt = updated.updatedAt,
            payloadJson = json.encodeToString(updated)
        )
        cvDao.upsertCv(entity)
    }

    suspend fun duplicateCv(source: CvProfile): CvProfile {
        val copy = source.copy(
            id = UUID.randomUUID().toString(),
            title = "${source.title.ifBlank { "Untitled CV" }} (Copy)",
            updatedAt = System.currentTimeMillis()
        )
        saveCv(copy)
        return copy
    }

    suspend fun deleteCv(id: String) {
        cvDao.deleteCvById(id)
    }

    suspend fun saveCustomTemplatePreset(
        name: String,
        description: String,
        styleConfig: TemplateStyleConfig
    ): TemplatePreset {
        val preset = TemplatePreset(
            id = "custom_${UUID.randomUUID()}",
            name = name.trim(),
            description = description.ifBlank { "${styleConfig.baseLayout.displayName} • ${styleConfig.accentPalette.displayName}" },
            style = styleConfig,
            isBuiltIn = false,
            createdAt = System.currentTimeMillis()
        )
        presetDao.upsertPreset(
            TemplatePresetEntity(
                id = preset.id,
                name = preset.name,
                isBuiltIn = false,
                createdAt = preset.createdAt,
                payloadJson = json.encodeToString(preset)
            )
        )
        return preset
    }

    suspend fun deleteCustomPreset(id: String) {
        presetDao.deleteCustomPresetById(id)
    }

    suspend fun copyPickedPhotoToInternal(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "portraits").apply { mkdirs() }
            val outFile = File(dir, "portrait_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            outFile.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist picked portrait photo", e)
            null
        }
    }

    private fun decodeCv(entity: CvEntity): CvProfile? {
        return try {
            json.decodeFromString<CvProfile>(entity.payloadJson)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode CV entity ${entity.id}", e)
            null
        }
    }

    private fun decodePreset(entity: TemplatePresetEntity): TemplatePreset? {
        return try {
            json.decodeFromString<TemplatePreset>(entity.payloadJson)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode Preset entity ${entity.id}", e)
            null
        }
    }
}
