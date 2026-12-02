package com.example.model

object DefaultTemplates {
    val executive = TemplatePreset(
        id = "preset_executive",
        name = "Executive",
        description = "Authoritative serif letterhead with crisp horizontal rules",
        style = TemplateStyleConfig(
            baseLayout = BaseTemplateLayout.EXECUTIVE,
            accentPalette = AccentPalette.DEEP_NAVY,
            fontPairing = FontPairing.EDITORIAL_SERIF,
            density = SpacingDensity.BALANCED,
            pageSize = PdfPageSize.A4,
            showPhoto = false
        ),
        isBuiltIn = true,
        createdAt = 1L
    )

    val modern = TemplatePreset(
        id = "preset_modern",
        name = "Modern",
        description = "Asymmetric terracotta accent bar and clean geometric grid",
        style = TemplateStyleConfig(
            baseLayout = BaseTemplateLayout.MODERN,
            accentPalette = AccentPalette.TERRACOTTA,
            fontPairing = FontPairing.MODERN_SANS,
            density = SpacingDensity.BALANCED,
            pageSize = PdfPageSize.A4,
            showPhoto = true
        ),
        isBuiltIn = true,
        createdAt = 2L
    )

    val creative = TemplatePreset(
        id = "preset_creative",
        name = "Creative",
        description = "Editorial two-column layout with tinted sidebar and portrait",
        style = TemplateStyleConfig(
            baseLayout = BaseTemplateLayout.CREATIVE,
            accentPalette = AccentPalette.FOREST_SAGE,
            fontPairing = FontPairing.EDITORIAL_SERIF,
            density = SpacingDensity.AIRY,
            pageSize = PdfPageSize.A4,
            showPhoto = true
        ),
        isBuiltIn = true,
        createdAt = 3L
    )

    val atsMinimal = TemplatePreset(
        id = "preset_ats_minimal",
        name = "ATS Minimal",
        description = "Single-column high-contrast layout built for automated screening",
        style = TemplateStyleConfig(
            baseLayout = BaseTemplateLayout.ATS_MINIMAL,
            accentPalette = AccentPalette.CHARCOAL_INK,
            fontPairing = FontPairing.MODERN_SANS,
            density = SpacingDensity.COMPACT,
            pageSize = PdfPageSize.LETTER,
            showPhoto = false
        ),
        isBuiltIn = true,
        createdAt = 4L
    )

    val curatedList: List<TemplatePreset> = listOf(executive, modern, creative, atsMinimal)

    fun buildSampleProfile(existingId: String, existingTitle: String, preset: TemplatePreset): CvProfile {
        return CvProfile(
            id = existingId,
            title = if (existingTitle == "Untitled CV" || existingTitle.isBlank()) "Product Lead CV" else existingTitle,
            fullName = "Elena Vance",
            headline = "Senior Product Designer & Design Systems Lead",
            email = "elena.vance@example.com",
            phone = "+1 (415) 555-0194",
            location = "San Francisco, CA",
            website = "linkedin.com/in/elenavance",
            summary = "Design leader with 8+ years shaping consumer financial products and multi-platform design systems. Known for pairing rigorous user research with crisp editorial typography and measurable conversion lift.",
            experiences = listOf(
                WorkExperience(
                    role = "Lead Product Designer",
                    company = "Northstar Ledger",
                    location = "San Francisco, CA",
                    startDate = "Mar 2022",
                    endDate = "Present",
                    isCurrent = true,
                    bullets = listOf(
                        "Directed end-to-end redesign of mobile onboarding, increasing verified activation by 28% across 1.4M users.",
                        "Architected a unified Compose and SwiftUI token system adopted by 14 product squads."
                    )
                ),
                WorkExperience(
                    role = "Senior UX Designer",
                    company = "Atelier Studio",
                    location = "New York, NY",
                    startDate = "Jun 2019",
                    endDate = "Feb 2022",
                    isCurrent = false,
                    bullets = listOf(
                        "Delivered responsive portfolio tools and PDF reporting workflows for enterprise advisory teams.",
                        "Conducted 40+ moderated usability studies to cut document export friction by half."
                    )
                )
            ),
            education = listOf(
                EducationEntry(
                    institution = "Rhode Island School of Design",
                    degree = "B.F.A.",
                    field = "Graphic & Digital Media",
                    graduationYear = "2018",
                    details = "Honors Studio Fellow"
                )
            ),
            skills = listOf(
                "Product Strategy",
                "Design Systems",
                "Figma",
                "User Research",
                "Editorial Typography",
                "Prototyping",
                "Accessibility (WCAG)"
            ),
            certifications = listOf(
                CertificationEntry(
                    title = "NN/g UX Management Certificate",
                    issuer = "Nielsen Norman Group",
                    year = "2023"
                )
            ),
            activePresetId = preset.id,
            styleConfig = preset.style,
            updatedAt = System.currentTimeMillis()
        )
    }
}
