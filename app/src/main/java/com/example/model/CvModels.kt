package com.example.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class BaseTemplateLayout(val displayName: String, val tagline: String) {
    EXECUTIVE("Executive", "Classic serif letterhead with crisp horizontal rules"),
    MODERN("Modern", "Asymmetric accent bar and structured grid"),
    CREATIVE("Creative", "Two-column editorial layout with tinted sidebar"),
    ATS_MINIMAL("ATS Minimal", "Pure single-column layout built for ATS scanners")
}

@Serializable
enum class AccentPalette(
    val displayName: String,
    val primaryHex: Long,
    val tintHex: Long
) {
    DEEP_NAVY("Deep Navy", 0xFF132238, 0xFFF0F4F8),
    TERRACOTTA("Terracotta", 0xFFB85D3B, 0xFFFBF3F0),
    FOREST_SAGE("Forest Sage", 0xFF2A5C4A, 0xFFF0F6F3),
    CHARCOAL_INK("Charcoal Ink", 0xFF22262B, 0xFFF3F4F6),
    BURGUNDY("Burgundy", 0xFF6E2B3B, 0xFFF9F1F3)
}

@Serializable
enum class FontPairing(val displayName: String, val subtitle: String) {
    EDITORIAL_SERIF("Editorial Serif", "Playfair headings + Jakarta body"),
    MODERN_SANS("Geometric Sans", "Plus Jakarta Sans throughout"),
    CLASSIC_MONO("Tech Minimal", "Jakarta body + JetBrains Mono meta")
}

@Serializable
enum class SpacingDensity(val displayName: String, val scale: Float) {
    COMPACT("Compact", 0.86f),
    BALANCED("Balanced", 1.0f),
    AIRY("Airy", 1.16f)
}

@Serializable
enum class PdfPageSize(val displayName: String, val widthPt: Int, val heightPt: Int) {
    A4("A4", 595, 842),
    LETTER("US Letter", 612, 792)
}

@Serializable
enum class CvSectionKey(val displayName: String) {
    SUMMARY("Professional Summary"),
    EXPERIENCE("Work Experience"),
    EDUCATION("Education"),
    SKILLS("Skills"),
    CERTIFICATIONS("Projects & Certifications")
}

@Serializable
data class TemplateStyleConfig(
    val baseLayout: BaseTemplateLayout = BaseTemplateLayout.EXECUTIVE,
    val accentPalette: AccentPalette = AccentPalette.DEEP_NAVY,
    val fontPairing: FontPairing = FontPairing.EDITORIAL_SERIF,
    val density: SpacingDensity = SpacingDensity.BALANCED,
    val pageSize: PdfPageSize = PdfPageSize.A4,
    val showPhoto: Boolean = false,
    val sectionOrder: List<CvSectionKey> = listOf(
        CvSectionKey.SUMMARY,
        CvSectionKey.EXPERIENCE,
        CvSectionKey.EDUCATION,
        CvSectionKey.SKILLS,
        CvSectionKey.CERTIFICATIONS
    )
)

@Serializable
data class TemplatePreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val style: TemplateStyleConfig,
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class WorkExperience(
    val id: String = UUID.randomUUID().toString(),
    val role: String = "",
    val company: String = "",
    val location: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val isCurrent: Boolean = false,
    val bullets: List<String> = emptyList()
)

@Serializable
data class EducationEntry(
    val id: String = UUID.randomUUID().toString(),
    val institution: String = "",
    val degree: String = "",
    val field: String = "",
    val graduationYear: String = "",
    val details: String = ""
)

@Serializable
data class CertificationEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val issuer: String = "",
    val year: String = ""
)

@Serializable
data class CvProfile(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Untitled CV",
    val fullName: String = "",
    val headline: String = "",
    val email: String = "",
    val phone: String = "",
    val location: String = "",
    val website: String = "",
    val photoPath: String? = null,
    val summary: String = "",
    val experiences: List<WorkExperience> = emptyList(),
    val education: List<EducationEntry> = emptyList(),
    val skills: List<String> = emptyList(),
    val certifications: List<CertificationEntry> = emptyList(),
    val activePresetId: String = "preset_executive",
    val styleConfig: TemplateStyleConfig = TemplateStyleConfig(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isMostlyEmpty: Boolean
        get() = fullName.isBlank() &&
            headline.isBlank() &&
            summary.isBlank() &&
            experiences.isEmpty() &&
            education.isEmpty() &&
            skills.isEmpty()
}
