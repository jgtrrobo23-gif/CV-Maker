package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.BaseTemplateLayout
import com.example.model.CvProfile
import com.example.model.CvSectionKey
import com.example.model.FontPairing
import com.example.model.TemplateStyleConfig
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

class PdfGenerator(private val context: Context) {

    private data class FontBundle(
        val headingRegular: Typeface,
        val headingBold: Typeface,
        val bodyRegular: Typeface,
        val bodyBold: Typeface,
        val metaRegular: Typeface
    )

    private class PageCursor(
        val document: PdfDocument,
        val pageWidth: Int,
        val pageHeight: Int,
        val marginH: Float,
        val marginTop: Float,
        val marginBottom: Float
    ) {
        var pageNumber = 1
        var currentPage: PdfDocument.Page = startNewPage(1)
        var canvas: Canvas = currentPage.canvas
        var y: Float = marginTop

        private fun startNewPage(num: Int): PdfDocument.Page {
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, num).create()
            return document.startPage(info)
        }

        fun ensureSpace(neededHeight: Float, onNewPage: ((Canvas) -> Unit)? = null) {
            if (y + neededHeight > pageHeight - marginBottom) {
                document.finishPage(currentPage)
                pageNumber++
                currentPage = startNewPage(pageNumber)
                canvas = currentPage.canvas
                y = marginTop
                onNewPage?.invoke(canvas)
            }
        }

        fun finish() {
            document.finishPage(currentPage)
        }
    }

    fun generatePdf(cv: CvProfile, outputFile: File): File {
        outputFile.parentFile?.mkdirs()
        val style = cv.styleConfig
        val pageSize = style.pageSize
        val pageWidth = pageSize.widthPt
        val pageHeight = pageSize.heightPt
        val fonts = resolveFonts(style.fontPairing)

        val document = PdfDocument()
        try {
            when (style.baseLayout) {
                BaseTemplateLayout.CREATIVE -> renderCreativeLayout(document, cv, style, fonts, pageWidth, pageHeight)
                BaseTemplateLayout.MODERN -> renderSingleColumnLayout(document, cv, style, fonts, pageWidth, pageHeight, isModern = true)
                BaseTemplateLayout.EXECUTIVE -> renderSingleColumnLayout(document, cv, style, fonts, pageWidth, pageHeight, isModern = false, isAts = false)
                BaseTemplateLayout.ATS_MINIMAL -> renderSingleColumnLayout(document, cv, style, fonts, pageWidth, pageHeight, isModern = false, isAts = true)
            }
            FileOutputStream(outputFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
        }
        return outputFile
    }

    private fun resolveFonts(pairing: FontPairing): FontBundle {
        val playfair = ResourcesCompat.getFont(context, R.font.playfair_display) ?: Typeface.SERIF
        val jakarta = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val mono = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE

        return when (pairing) {
            FontPairing.EDITORIAL_SERIF -> FontBundle(
                headingRegular = playfair,
                headingBold = Typeface.create(playfair, Typeface.BOLD),
                bodyRegular = jakarta,
                bodyBold = Typeface.create(jakarta, Typeface.BOLD),
                metaRegular = jakarta
            )
            FontPairing.MODERN_SANS -> FontBundle(
                headingRegular = jakarta,
                headingBold = Typeface.create(jakarta, Typeface.BOLD),
                bodyRegular = jakarta,
                bodyBold = Typeface.create(jakarta, Typeface.BOLD),
                metaRegular = jakarta
            )
            FontPairing.CLASSIC_MONO -> FontBundle(
                headingRegular = jakarta,
                headingBold = Typeface.create(jakarta, Typeface.BOLD),
                bodyRegular = jakarta,
                bodyBold = Typeface.create(jakarta, Typeface.BOLD),
                metaRegular = mono
            )
        }
    }

    private fun renderSingleColumnLayout(
        document: PdfDocument,
        cv: CvProfile,
        style: TemplateStyleConfig,
        fonts: FontBundle,
        pageWidth: Int,
        pageHeight: Int,
        isModern: Boolean,
        isAts: Boolean = false
    ) {
        val density = style.density.scale
        val marginH = if (isAts) 46f else 44f
        val marginTop = 40f
        val marginBottom = 42f
        val contentWidth = pageWidth - marginH * 2f

        val accentColor = if (isAts) Color.BLACK else style.accentPalette.primaryHex.toInt()
        val tintColor = if (isAts) Color.rgb(245, 245, 245) else style.accentPalette.tintHex.toInt()
        val inkColor = Color.rgb(24, 30, 38)
        val mutedColor = if (isAts) Color.rgb(60, 60, 60) else Color.rgb(88, 98, 112)

        val cursor = PageCursor(document, pageWidth, pageHeight, marginH, marginTop, marginBottom)

        // Header
        val portrait = if (!isAts && style.showPhoto) loadCircularBitmap(cv.photoPath, 180) else null
        val photoSize = if (portrait != null) 56f else 0f
        val headerTextWidth = if (portrait != null) contentWidth - photoSize - 16f else contentWidth

        if (isModern) {
            val stripePaint = Paint().apply {
                color = accentColor
                isAntiAlias = true
            }
            cursor.canvas.drawRect(0f, 0f, pageWidth.toFloat(), 10f, stripePaint)
            cursor.y = 34f
        }

        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isAts) Color.BLACK else accentColor
            textSize = (if (isAts) 21f else 25f)
            typeface = fonts.headingBold
            isFakeBoldText = true
        }
        val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isAts) Color.rgb(45, 45, 45) else inkColor
            textSize = 11.5f
            typeface = fonts.bodyBold
            isFakeBoldText = true
        }
        val contactPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 9.2f
            typeface = fonts.metaRegular
        }

        val nameText = cv.fullName.ifBlank { "Your Name" }
        val nameLayout = buildStaticLayout(
            nameText,
            namePaint,
            headerTextWidth.toInt(),
            if (!isModern && !isAts && portrait == null) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
        )
        val startHeaderY = cursor.y

        if (portrait != null) {
            val dst = RectF(
                pageWidth - marginH - photoSize,
                startHeaderY,
                pageWidth - marginH,
                startHeaderY + photoSize
            )
            cursor.canvas.drawBitmap(portrait, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        drawLayout(cursor.canvas, nameLayout, marginH, cursor.y)
        cursor.y += nameLayout.height + 3f * density

        if (cv.headline.isNotBlank()) {
            val hLayout = buildStaticLayout(
                cv.headline,
                headlinePaint,
                headerTextWidth.toInt(),
                if (!isModern && !isAts && portrait == null) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
            )
            drawLayout(cursor.canvas, hLayout, marginH, cursor.y)
            cursor.y += hLayout.height + 5f * density
        }

        val contacts = listOf(cv.email, cv.phone, cv.location, cv.website).filter { it.isNotBlank() }
        if (contacts.isNotEmpty()) {
            val contactLine = contacts.joinToString("  •  ")
            val cLayout = buildStaticLayout(
                contactLine,
                contactPaint,
                headerTextWidth.toInt(),
                if (!isModern && !isAts && portrait == null) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
            )
            drawLayout(cursor.canvas, cLayout, marginH, cursor.y)
            cursor.y += cLayout.height
        }

        if (portrait != null) {
            cursor.y = maxOf(cursor.y, startHeaderY + photoSize)
        }
        cursor.y += 10f * density

        // Header divider
        val rulePaint = Paint().apply {
            color = if (isAts) Color.BLACK else accentColor
            strokeWidth = if (isAts) 1f else 1.5f
            isAntiAlias = true
        }
        cursor.canvas.drawLine(marginH, cursor.y, pageWidth - marginH, cursor.y, rulePaint)
        cursor.y += 14f * density

        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isAts) Color.BLACK else accentColor
            textSize = if (isAts) 10.5f else 11f
            typeface = fonts.bodyBold
            isFakeBoldText = true
            letterSpacing = 0.08f
        }
        val titleBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 10.5f
            typeface = fonts.bodyBold
            isFakeBoldText = true
        }
        val subMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 9.5f
            typeface = fonts.metaRegular
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 9.8f
            typeface = fonts.bodyRegular
        }

        for (section in style.sectionOrder) {
            when (section) {
                CvSectionKey.SUMMARY -> {
                    if (cv.summary.isNotBlank()) {
                        drawSectionHeader(cursor, "PROFESSIONAL SUMMARY", sectionPaint, accentColor, tintColor, marginH, contentWidth, isModern, isAts, density)
                        val sumLayout = buildStaticLayout(cv.summary, bodyPaint, contentWidth.toInt())
                        cursor.ensureSpace(sumLayout.height + 10f * density)
                        drawLayout(cursor.canvas, sumLayout, marginH, cursor.y)
                        cursor.y += sumLayout.height + 12f * density
                    }
                }
                CvSectionKey.EXPERIENCE -> {
                    if (cv.experiences.isNotEmpty()) {
                        drawSectionHeader(cursor, "WORK EXPERIENCE", sectionPaint, accentColor, tintColor, marginH, contentWidth, isModern, isAts, density)
                        cv.experiences.forEach { exp ->
                            val dateStr = buildDateRange(exp.startDate, exp.endDate, exp.isCurrent)
                            val roleLine = listOf(exp.role, exp.company).filter { it.isNotBlank() }.joinToString(" — ")
                            val dateWidth = if (dateStr.isNotBlank()) subMetaPaint.measureText(dateStr) + 12f else 0f
                            val roleLayout = buildStaticLayout(
                                roleLine.ifBlank { "Role" },
                                titleBoldPaint,
                                (contentWidth - dateWidth).toInt().coerceAtLeast(120)
                            )
                            cursor.ensureSpace(roleLayout.height + 24f)
                            drawLayout(cursor.canvas, roleLayout, marginH, cursor.y)
                            if (dateStr.isNotBlank()) {
                                cursor.canvas.drawText(
                                    dateStr,
                                    pageWidth - marginH - subMetaPaint.measureText(dateStr),
                                    cursor.y + 10f,
                                    subMetaPaint
                                )
                            }
                            cursor.y += roleLayout.height + 2f * density
                            if (exp.location.isNotBlank()) {
                                val locLayout = buildStaticLayout(exp.location, subMetaPaint, contentWidth.toInt())
                                drawLayout(cursor.canvas, locLayout, marginH, cursor.y)
                                cursor.y += locLayout.height + 3f * density
                            }
                            exp.bullets.filter { it.isNotBlank() }.forEach { bullet ->
                                val bulletWidth = (contentWidth - 14f).toInt().coerceAtLeast(120)
                                val bLayout = buildStaticLayout(bullet, bodyPaint, bulletWidth)
                                cursor.ensureSpace(bLayout.height + 4f)
                                cursor.canvas.drawText("•", marginH + 3f, cursor.y + 9.5f, bodyPaint)
                                drawLayout(cursor.canvas, bLayout, marginH + 14f, cursor.y)
                                cursor.y += bLayout.height + 3f * density
                            }
                            cursor.y += 8f * density
                        }
                    }
                }
                CvSectionKey.EDUCATION -> {
                    if (cv.education.isNotEmpty()) {
                        drawSectionHeader(cursor, "EDUCATION", sectionPaint, accentColor, tintColor, marginH, contentWidth, isModern, isAts, density)
                        cv.education.forEach { edu ->
                            val degreeLine = listOf(edu.degree, edu.field).filter { it.isNotBlank() }.joinToString(" in ")
                            val head = listOf(degreeLine, edu.institution).filter { it.isNotBlank() }.joinToString(" — ")
                            val yearWidth = if (edu.graduationYear.isNotBlank()) subMetaPaint.measureText(edu.graduationYear) + 12f else 0f
                            val eLayout = buildStaticLayout(
                                head.ifBlank { "Education" },
                                titleBoldPaint,
                                (contentWidth - yearWidth).toInt().coerceAtLeast(120)
                            )
                            cursor.ensureSpace(eLayout.height + 16f)
                            drawLayout(cursor.canvas, eLayout, marginH, cursor.y)
                            if (edu.graduationYear.isNotBlank()) {
                                cursor.canvas.drawText(
                                    edu.graduationYear,
                                    pageWidth - marginH - subMetaPaint.measureText(edu.graduationYear),
                                    cursor.y + 10f,
                                    subMetaPaint
                                )
                            }
                            cursor.y += eLayout.height + 2f * density
                            if (edu.details.isNotBlank()) {
                                val dLayout = buildStaticLayout(edu.details, subMetaPaint, contentWidth.toInt())
                                drawLayout(cursor.canvas, dLayout, marginH, cursor.y)
                                cursor.y += dLayout.height + 3f * density
                            }
                            cursor.y += 6f * density
                        }
                    }
                }
                CvSectionKey.SKILLS -> {
                    val skills = cv.skills.filter { it.isNotBlank() }
                    if (skills.isNotEmpty()) {
                        drawSectionHeader(cursor, "SKILLS", sectionPaint, accentColor, tintColor, marginH, contentWidth, isModern, isAts, density)
                        val skillText = skills.joinToString("  •  ")
                        val sLayout = buildStaticLayout(skillText, bodyPaint, contentWidth.toInt())
                        cursor.ensureSpace(sLayout.height + 10f)
                        drawLayout(cursor.canvas, sLayout, marginH, cursor.y)
                        cursor.y += sLayout.height + 12f * density
                    }
                }
                CvSectionKey.CERTIFICATIONS -> {
                    if (cv.certifications.isNotEmpty()) {
                        drawSectionHeader(cursor, "PROJECTS & CERTIFICATIONS", sectionPaint, accentColor, tintColor, marginH, contentWidth, isModern, isAts, density)
                        cv.certifications.forEach { cert ->
                            val line = listOf(cert.title, cert.issuer, cert.year).filter { it.isNotBlank() }.joinToString(" — ")
                            val cLayout = buildStaticLayout("•  $line", bodyPaint, contentWidth.toInt())
                            cursor.ensureSpace(cLayout.height + 6f)
                            drawLayout(cursor.canvas, cLayout, marginH, cursor.y)
                            cursor.y += cLayout.height + 4f * density
                        }
                        cursor.y += 6f * density
                    }
                }
            }
        }

        cursor.finish()
    }

    private fun renderCreativeLayout(
        document: PdfDocument,
        cv: CvProfile,
        style: TemplateStyleConfig,
        fonts: FontBundle,
        pageWidth: Int,
        pageHeight: Int
    ) {
        val density = style.density.scale
        val sidebarWidth = pageWidth * 0.32f
        val accentColor = style.accentPalette.primaryHex.toInt()
        val tintColor = style.accentPalette.tintHex.toInt()
        val inkColor = Color.rgb(24, 30, 38)
        val mutedColor = Color.rgb(88, 98, 112)

        val mainMarginLeft = sidebarWidth + 24f
        val mainMarginRight = 34f
        val mainWidth = pageWidth - mainMarginLeft - mainMarginRight
        val marginTop = 36f
        val marginBottom = 40f

        val sidebarBgPaint = Paint().apply {
            color = tintColor
            isAntiAlias = true
        }
        val sidebarStripePaint = Paint().apply {
            color = accentColor
            isAntiAlias = true
        }

        fun paintSidebarBackground(canvas: Canvas) {
            canvas.drawRect(0f, 0f, sidebarWidth, pageHeight.toFloat(), sidebarBgPaint)
            canvas.drawRect(0f, 0f, 6f, pageHeight.toFloat(), sidebarStripePaint)
        }

        val cursor = PageCursor(document, pageWidth, pageHeight, mainMarginLeft, marginTop, marginBottom)
        paintSidebarBackground(cursor.canvas)

        // Draw sidebar content on Page 1
        var sideY = 36f
        val sidePad = 20f
        val sideContentWidth = sidebarWidth - sidePad - 14f

        val portrait = if (style.showPhoto) loadCircularBitmap(cv.photoPath, 200) else null
        if (portrait != null) {
            val pSize = 72f
            val px = sidePad + (sideContentWidth - pSize) / 2f
            val dst = RectF(px, sideY, px + pSize, sideY + pSize)
            cursor.canvas.drawBitmap(portrait, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            sideY += pSize + 18f
        }

        val sideHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 9.5f
            typeface = fonts.bodyBold
            isFakeBoldText = true
            letterSpacing = 0.08f
        }
        val sideTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 8.8f
            typeface = fonts.metaRegular
        }

        val contacts = listOf(cv.email, cv.phone, cv.location, cv.website).filter { it.isNotBlank() }
        if (contacts.isNotEmpty()) {
            cursor.canvas.drawText("CONTACT", sidePad, sideY, sideHeaderPaint)
            sideY += 12f
            contacts.forEach { item ->
                val l = buildStaticLayout(item, sideTextPaint, sideContentWidth.toInt())
                drawLayout(cursor.canvas, l, sidePad, sideY)
                sideY += l.height + 5f * density
            }
            sideY += 12f
        }

        val skills = cv.skills.filter { it.isNotBlank() }
        if (skills.isNotEmpty()) {
            cursor.canvas.drawText("SKILLS", sidePad, sideY, sideHeaderPaint)
            sideY += 12f
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
            }
            val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                alpha = 60
                setStyle(Paint.Style.STROKE)
                strokeWidth = 0.8f
            }
            skills.forEach { skill ->
                val l = buildStaticLayout(skill, sideTextPaint, (sideContentWidth - 12f).toInt())
                val boxH = l.height + 8f
                if (sideY + boxH < pageHeight - 36f) {
                    val rect = RectF(sidePad, sideY, sidePad + sideContentWidth, sideY + boxH)
                    cursor.canvas.drawRoundRect(rect, 6f, 6f, pillPaint)
                    cursor.canvas.drawRoundRect(rect, 6f, 6f, pillStroke)
                    drawLayout(cursor.canvas, l, sidePad + 6f, sideY + 4f)
                    sideY += boxH + 5f * density
                }
            }
            sideY += 12f
        }

        if (cv.certifications.isNotEmpty() && sideY < pageHeight - 60f) {
            cursor.canvas.drawText("CREDENTIALS", sidePad, sideY, sideHeaderPaint)
            sideY += 12f
            cv.certifications.forEach { cert ->
                val text = listOf(cert.title, cert.issuer, cert.year).filter { it.isNotBlank() }.joinToString(" • ")
                val l = buildStaticLayout(text, sideTextPaint, sideContentWidth.toInt())
                if (sideY + l.height < pageHeight - 30f) {
                    drawLayout(cursor.canvas, l, sidePad, sideY)
                    sideY += l.height + 6f * density
                }
            }
        }

        // Main right column
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 24f
            typeface = fonts.headingBold
            isFakeBoldText = true
        }
        val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 11.5f
            typeface = fonts.bodyBold
            isFakeBoldText = true
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 10.5f
            typeface = fonts.bodyBold
            isFakeBoldText = true
            letterSpacing = 0.08f
        }
        val titleBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 10.2f
            typeface = fonts.bodyBold
            isFakeBoldText = true
        }
        val subMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 9f
            typeface = fonts.metaRegular
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 9.5f
            typeface = fonts.bodyRegular
        }

        val nameLayout = buildStaticLayout(cv.fullName.ifBlank { "Your Name" }, namePaint, mainWidth.toInt())
        drawLayout(cursor.canvas, nameLayout, mainMarginLeft, cursor.y)
        cursor.y += nameLayout.height + 3f * density

        if (cv.headline.isNotBlank()) {
            val hLayout = buildStaticLayout(cv.headline, headlinePaint, mainWidth.toInt())
            drawLayout(cursor.canvas, hLayout, mainMarginLeft, cursor.y)
            cursor.y += hLayout.height + 8f * density
        }

        val rulePaint = Paint().apply {
            color = accentColor
            strokeWidth = 1.6f
        }
        cursor.canvas.drawLine(mainMarginLeft, cursor.y, mainMarginLeft + 48f, cursor.y, rulePaint)
        cursor.y += 14f * density

        val mainSections = style.sectionOrder.filter {
            it == CvSectionKey.SUMMARY || it == CvSectionKey.EXPERIENCE || it == CvSectionKey.EDUCATION
        }

        for (section in mainSections) {
            when (section) {
                CvSectionKey.SUMMARY -> if (cv.summary.isNotBlank()) {
                    cursor.ensureSpace(32f) { paintSidebarBackground(it) }
                    cursor.canvas.drawText("PROFILE", mainMarginLeft, cursor.y + 9f, sectionPaint)
                    cursor.y += 16f * density
                    val sLayout = buildStaticLayout(cv.summary, bodyPaint, mainWidth.toInt())
                    cursor.ensureSpace(sLayout.height + 10f) { paintSidebarBackground(it) }
                    drawLayout(cursor.canvas, sLayout, mainMarginLeft, cursor.y)
                    cursor.y += sLayout.height + 14f * density
                }
                CvSectionKey.EXPERIENCE -> if (cv.experiences.isNotEmpty()) {
                    cursor.ensureSpace(32f) { paintSidebarBackground(it) }
                    cursor.canvas.drawText("EXPERIENCE", mainMarginLeft, cursor.y + 9f, sectionPaint)
                    cursor.y += 16f * density
                    cv.experiences.forEach { exp ->
                        val dateStr = buildDateRange(exp.startDate, exp.endDate, exp.isCurrent)
                        val roleText = listOf(exp.role, exp.company).filter { it.isNotBlank() }.joinToString(" — ")
                        val rLayout = buildStaticLayout(roleText.ifBlank { "Role" }, titleBoldPaint, mainWidth.toInt())
                        cursor.ensureSpace(rLayout.height + 24f) { paintSidebarBackground(it) }
                        drawLayout(cursor.canvas, rLayout, mainMarginLeft, cursor.y)
                        cursor.y += rLayout.height + 2f * density

                        val meta = listOf(dateStr, exp.location).filter { it.isNotBlank() }.joinToString("  •  ")
                        if (meta.isNotBlank()) {
                            val mLayout = buildStaticLayout(meta, subMetaPaint, mainWidth.toInt())
                            drawLayout(cursor.canvas, mLayout, mainMarginLeft, cursor.y)
                            cursor.y += mLayout.height + 4f * density
                        }
                        exp.bullets.filter { it.isNotBlank() }.forEach { bullet ->
                            val bLayout = buildStaticLayout(bullet, bodyPaint, (mainWidth - 12f).toInt())
                            cursor.ensureSpace(bLayout.height + 4f) { paintSidebarBackground(it) }
                            cursor.canvas.drawText("•", mainMarginLeft + 2f, cursor.y + 9f, bodyPaint)
                            drawLayout(cursor.canvas, bLayout, mainMarginLeft + 12f, cursor.y)
                            cursor.y += bLayout.height + 3f * density
                        }
                        cursor.y += 8f * density
                    }
                }
                CvSectionKey.EDUCATION -> if (cv.education.isNotEmpty()) {
                    cursor.ensureSpace(32f) { paintSidebarBackground(it) }
                    cursor.canvas.drawText("EDUCATION", mainMarginLeft, cursor.y + 9f, sectionPaint)
                    cursor.y += 16f * density
                    cv.education.forEach { edu ->
                        val degreeLine = listOf(edu.degree, edu.field).filter { it.isNotBlank() }.joinToString(" in ")
                        val head = listOf(degreeLine, edu.institution).filter { it.isNotBlank() }.joinToString(" — ")
                        val eLayout = buildStaticLayout(head.ifBlank { "Education" }, titleBoldPaint, mainWidth.toInt())
                        cursor.ensureSpace(eLayout.height + 16f) { paintSidebarBackground(it) }
                        drawLayout(cursor.canvas, eLayout, mainMarginLeft, cursor.y)
                        cursor.y += eLayout.height + 2f * density
                        val meta = listOf(edu.graduationYear, edu.details).filter { it.isNotBlank() }.joinToString("  •  ")
                        if (meta.isNotBlank()) {
                            val mLayout = buildStaticLayout(meta, subMetaPaint, mainWidth.toInt())
                            drawLayout(cursor.canvas, mLayout, mainMarginLeft, cursor.y)
                            cursor.y += mLayout.height + 4f * density
                        }
                        cursor.y += 5f * density
                    }
                }
                else -> Unit
            }
        }

        cursor.finish()
    }

    private fun drawSectionHeader(
        cursor: PageCursor,
        title: String,
        paint: TextPaint,
        accentColor: Int,
        tintColor: Int,
        marginH: Float,
        contentWidth: Float,
        isModern: Boolean,
        isAts: Boolean,
        density: Float
    ) {
        cursor.ensureSpace(28f * density)
        if (isModern) {
            val bgPaint = Paint().apply { color = tintColor }
            cursor.canvas.drawRoundRect(
                RectF(marginH, cursor.y, marginH + contentWidth, cursor.y + 18f),
                4f,
                4f,
                bgPaint
            )
            cursor.canvas.drawText(title, marginH + 8f, cursor.y + 12.5f, paint)
            cursor.y += 23f * density
        } else {
            cursor.canvas.drawText(title, marginH, cursor.y + 10f, paint)
            val lineY = cursor.y + 14f
            val linePaint = Paint().apply {
                color = if (isAts) Color.rgb(160, 160, 160) else accentColor
                strokeWidth = 0.7f
                alpha = if (isAts) 255 else 110
            }
            cursor.canvas.drawLine(marginH, lineY, marginH + contentWidth, lineY, linePaint)
            cursor.y += 20f * density
        }
    }

    private fun buildDateRange(start: String, end: String, isCurrent: Boolean): String {
        val endLabel = if (isCurrent) "Present" else end
        return listOf(start.trim(), endLabel.trim()).filter { it.isNotBlank() }.joinToString(" – ")
    }

    private fun buildStaticLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): StaticLayout {
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
            .setAlignment(alignment)
            .setLineSpacing(0f, 1.15f)
            .setIncludePad(false)
            .build()
    }

    private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun loadCircularBitmap(path: String?, targetPx: Int): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return try {
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            val size = min(raw.width, raw.height)
            val xOff = (raw.width - size) / 2
            val yOff = (raw.height - size) / 2
            val square = Bitmap.createBitmap(raw, xOff, yOff, size, size)
            val scaled = Bitmap.createScaledBitmap(square, targetPx, targetPx, true)
            val output = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val pathCircle = android.graphics.Path().apply {
                addCircle(targetPx / 2f, targetPx / 2f, targetPx / 2f, android.graphics.Path.Direction.CW)
            }
            canvas.clipPath(pathCircle)
            canvas.drawBitmap(scaled, 0f, 0f, paint)
            if (square != raw) square.recycle()
            if (scaled != square) scaled.recycle()
            raw.recycle()
            output
        } catch (_: Exception) {
            null
        }
    }
}
