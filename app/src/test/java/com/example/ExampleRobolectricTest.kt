package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CvRepository
import com.example.data.FolioDatabase
import com.example.model.BaseTemplateLayout
import com.example.model.DefaultTemplates
import com.example.pdf.PdfExportHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches CV maker`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("CV maker", appName)
    }

    @Test
    fun `repository saves CVs, duplicates, and custom templates locally`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, FolioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = CvRepository(context, db.cvDao(), db.templatePresetDao())
            repo.ensureBuiltInTemplatesSeeded()

            val presets = repo.allPresets.first()
            assertEquals(4, presets.size)

            val created = repo.createNewCv(DefaultTemplates.modern)
            val sample = DefaultTemplates.buildSampleProfile(created.id, "Design Lead", DefaultTemplates.modern)
            repo.saveCv(sample)

            val duplicated = repo.duplicateCv(sample)
            val savedCvs = repo.allCvs.first()
            assertEquals(2, savedCvs.size)
            assertTrue(savedCvs.any { it.id == duplicated.id && it.title.endsWith("(Copy)") })

            val custom = repo.saveCustomTemplatePreset(
                name = "Navy Creative",
                description = "Custom executive two-column",
                styleConfig = DefaultTemplates.creative.style
            )
            val updatedPresets = repo.allPresets.first()
            assertEquals(5, updatedPresets.size)
            assertTrue(updatedPresets.any { it.id == custom.id && !it.isBuiltIn })
        } finally {
            db.close()
        }
    }

    @Test
    fun `curated templates and pdf export filenames are valid`() {
        val layouts = DefaultTemplates.curatedList.map { it.style.baseLayout }.toSet()
        assertEquals(BaseTemplateLayout.entries.toSet(), layouts)

        val sample = DefaultTemplates.buildSampleProfile("1", "My CV", DefaultTemplates.executive)
        assertEquals("Elena_Vance_CV.pdf", PdfExportHelper.suggestedFileName(sample))

        val blank = sample.copy(fullName = "", title = "Backend Engineer")
        assertEquals("Backend_Engineer_CV.pdf", PdfExportHelper.suggestedFileName(blank))
    }
}
