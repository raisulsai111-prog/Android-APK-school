package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AdmissionChance
import com.example.data.model.Student
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object BengaliPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 24f

    private data class HindFonts(
        val regular: Typeface,
        val medium: Typeface,
        val semiBold: Typeface,
        val bold: Typeface
    )

    suspend fun writeStudentPdfToUri(
        context: Context,
        student: Student,
        destinationUri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                renderStudentPdf(context, student, out)
            } ?: return@withContext Result.failure(IllegalStateException("ফাইল সংরক্ষণের অনুমতি পাওয়া যায়নি"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createShareableStudentPdf(
        context: Context,
        student: Student
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safeName = student.studentName.trim()
                .replace(Regex("[^\\p{L}\\p{N}_\\- ]"), "")
                .replace(" ", "_")
                .ifBlank { "শিক্ষার্থী" }
            val outFile = File(pdfDir, "ভর্তি_প্রোফাইল_${safeName}.pdf")
            FileOutputStream(outFile).use { out ->
                renderStudentPdf(context, student, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun writeStudentsListPdfToUri(
        context: Context,
        students: List<Student>,
        destinationUri: Uri,
        filterSubtitle: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                renderStudentsListPdf(context, students, filterSubtitle, out)
            } ?: return@withContext Result.failure(IllegalStateException("ফাইল সংরক্ষণের অনুমতি পাওয়া যায়নি"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createShareableStudentsListPdf(
        context: Context,
        students: List<Student>,
        filterSubtitle: String? = null
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val outFile = File(pdfDir, suggestedListPdfFileName())
            FileOutputStream(outFile).use { out ->
                renderStudentsListPdf(context, students, filterSubtitle, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun suggestedPdfFileName(student: Student): String {
        val cleanName = student.studentName.trim()
            .replace(Regex("[\\\\/:*?\"<>|]"), "")
            .replace(" ", "_")
            .ifBlank { "শিক্ষার্থী" }
        return "রফিকরাজু_ভর্তি_${cleanName}.pdf"
    }

    fun suggestedListPdfFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "রফিকরাজু_শিক্ষার্থী_তালিকা_$stamp.pdf"
    }

    private fun loadHindFonts(context: Context): HindFonts {
        val regular = ResourcesCompat.getFont(context, R.font.hind_siliguri) ?: Typeface.DEFAULT
        val medium = ResourcesCompat.getFont(context, R.font.hind_siliguri_medium) ?: regular
        val semiBold = ResourcesCompat.getFont(context, R.font.hind_siliguri_semibold) ?: medium
        val bold = ResourcesCompat.getFont(context, R.font.hind_siliguri_bold) ?: semiBold
        return HindFonts(regular = regular, medium = medium, semiBold = semiBold, bold = bold)
    }

    private fun renderStudentPdf(
        context: Context,
        student: Student,
        outputStream: OutputStream
    ) {
        val fonts = loadHindFonts(context)

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val navyPrimary = Color.parseColor("#0B1F3A")
        val navySecondary = Color.parseColor("#163864")
        val goldAccent = Color.parseColor("#C9921D")
        val lightSurface = Color.parseColor("#F5F8FD")
        val softNavyTint = Color.parseColor("#ECF2FB")
        val borderColor = Color.parseColor("#C7D5E8")
        val textPrimary = Color.parseColor("#0F1E33")
        val textMuted = Color.parseColor("#4F6078")

        canvas.drawColor(Color.WHITE)

        // Subtle centered school crest watermark
        drawWatermarkLogo(context, canvas)

        // Outer double decorative border
        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = navyPrimary
            strokeWidth = 1.6f
        }
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = goldAccent
            strokeWidth = 0.9f
        }
        canvas.drawRoundRect(RectF(16f, 16f, PAGE_WIDTH - 16f, PAGE_HEIGHT - 16f), 14f, 14f, outerBorderPaint)
        canvas.drawRoundRect(RectF(21f, 21f, PAGE_WIDTH - 21f, PAGE_HEIGHT - 21f), 11f, 11f, innerBorderPaint)

        // Top Navy Header Banner
        val headerRect = RectF(21f, 21f, PAGE_WIDTH - 21f, 144f)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = navyPrimary
        }
        canvas.drawRoundRect(headerRect, 11f, 11f, headerPaint)
        canvas.drawRect(21f, 120f, PAGE_WIDTH - 21f, 144f, headerPaint)

        // Gold accent stripe below header
        canvas.drawRect(21f, 144f, PAGE_WIDTH - 21f, 149f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldAccent })

        // Circular school crest logo
        drawSchoolLogoCircle(context, canvas, 38f, 38f, 80)

        val schoolTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = fonts.bold
        }
        drawStaticText(canvas, "রফিকরাজু ক্যাডেট স্কুল", schoolTitlePaint, 134f, 34f, 420)

        val mottoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE7F7")
            textSize = 12f
            typeface = fonts.medium
        }
        drawStaticText(
            canvas,
            "শিক্ষাই জাতির মেরুদন্ড  •  কৈয়াদী বাজার শাখা  •  স্থাপিতঃ ২০২২ইং",
            mottoPaint,
            134f,
            66f,
            420
        )

        // Official document badge inside header
        val badgeRect = RectF(134f, 94f, 390f, 128f)
        canvas.drawRoundRect(badgeRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navySecondary })
        canvas.drawRoundRect(
            badgeRect, 8f, 8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = goldAccent
                strokeWidth = 1f
            }
        )
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFE29A")
            textSize = 13f
            typeface = fonts.bold
        }
        drawStaticText(canvas, "অফিসিয়াল শিক্ষার্থী ভর্তি প্রোফাইল", badgeTextPaint, 148f, 101f, 235)

        var cursorY = 162f

        // Student Hero Highlight Card with monogram circle + class + chance pill
        val chance = student.resolvedChance()
        val (pillBg, pillFg) = chanceColors(chance)

        val heroCardRect = RectF(MARGIN, cursorY, PAGE_WIDTH - MARGIN, cursorY + 72f)
        val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = borderColor
            strokeWidth = 1f
        }
        canvas.drawRoundRect(heroCardRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softNavyTint })
        canvas.drawRoundRect(heroCardRect, 12f, 12f, cardStrokePaint)

        // Left Navy accent strip
        canvas.drawRoundRect(
            RectF(MARGIN, cursorY, MARGIN + 6f, cursorY + 72f),
            4f, 4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navyPrimary }
        )

        // Monogram circle
        val monoCx = MARGIN + 35f
        val monoCy = cursorY + 36f
        canvas.drawCircle(monoCx, monoCy, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navyPrimary })
        canvas.drawCircle(
            monoCx, monoCy, 20f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = goldAccent
                strokeWidth = 1.5f
            }
        )
        val initialChar = student.studentName.trim().firstOrNull()?.toString() ?: "শ"
        val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 17.5f
            typeface = fonts.bold
        }
        val monoLayout = buildStaticLayout(initialChar, monoPaint, 40, Layout.Alignment.ALIGN_CENTER)
        canvas.save()
        canvas.translate(monoCx - 20f, monoCy - monoLayout.height / 2f)
        monoLayout.draw(canvas)
        canvas.restore()

        val heroLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 11f
            typeface = fonts.semiBold
        }
        val heroNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyPrimary
            textSize = 17.5f
            typeface = fonts.bold
        }
        drawStaticText(canvas, "ভর্তিচ্ছু শিক্ষার্থী • শ্রেণি: ${student.resolvedClass()}", heroLabelPaint, MARGIN + 65f, cursorY + 11f, 275)
        drawStaticText(canvas, student.studentName.ifBlank { "উল্লেখ নেই" }, heroNamePaint, MARGIN + 65f, cursorY + 30f, 285)

        // Admission Chance Pill on right side of hero card
        val chanceLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pillFg
            textSize = 12f
            typeface = fonts.bold
        }
        val chanceText = "সম্ভাবনা: ${chance.labelBn}"
        val chanceLayout = buildStaticLayout(chanceText, chanceLabelPaint, 165)
        val pillWidth = (chanceLayout.getLineWidth(0) + 22f).coerceAtMost(175f)
        val pillLeft = PAGE_WIDTH - MARGIN - pillWidth - 12f
        val pillTop = cursorY + (72f - (chanceLayout.height + 12f)) / 2f
        val pillRect = RectF(pillLeft, pillTop, pillLeft + pillWidth, pillTop + chanceLayout.height + 12f)
        canvas.drawRoundRect(pillRect, 50f, 50f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pillBg })
        canvas.drawRoundRect(
            pillRect, 50f, 50f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = pillFg
                strokeWidth = 0.8f
            }
        )
        canvas.save()
        canvas.translate(pillLeft + 11f, pillTop + 6f)
        chanceLayout.draw(canvas)
        canvas.restore()

        cursorY += 86f

        // Section 1: Student & Family Information (including Class)
        cursorY = drawSectionHeader(canvas, "১. শিক্ষার্থী ও অভিভাবকের তথ্য", cursorY, navyPrimary, goldAccent, fonts.bold)
        cursorY = drawStructuredTable(
            canvas = canvas,
            startY = cursorY,
            rows = listOf(
                "শিক্ষার্থীর নাম" to student.studentName,
                "শ্রেণি" to student.resolvedClass(),
                "পিতার নাম" to student.fatherName,
                "মাতার নাম" to student.motherName
            ),
            fonts = fonts,
            textPrimary = textPrimary,
            textMuted = textMuted,
            lightSurface = lightSurface,
            borderColor = borderColor
        )

        cursorY += 12f

        // Section 2: Area, Contact & Admission Status
        cursorY = drawSectionHeader(canvas, "২. এলাকা, যোগাযোগ ও ভর্তি সংক্রান্ত তথ্য", cursorY, navyPrimary, goldAccent, fonts.bold)
        cursorY = drawStructuredTable(
            canvas = canvas,
            startY = cursorY,
            rows = listOf(
                "এলাকার নাম" to student.areaName,
                "মোবাইল নম্বর" to BengaliFormatters.toBengaliDigits(student.mobileNumber),
                "ভর্তি সম্ভাবনা" to chance.labelBn,
                "তথ্য নথিভুক্তির তারিখ" to BengaliFormatters.formatDateTime(student.createdAt),
                "সর্বশেষ হালনাগাদ" to BengaliFormatters.formatDateTime(student.updatedAt ?: student.createdAt)
            ),
            fonts = fonts,
            textPrimary = textPrimary,
            textMuted = textMuted,
            lightSurface = lightSurface,
            borderColor = borderColor,
            highlightChance = chance
        )

        cursorY += 12f

        // Official Note Box
        val noteHeight = 58f
        val noteRect = RectF(MARGIN, cursorY, PAGE_WIDTH - MARGIN, cursorY + noteHeight)
        canvas.drawRoundRect(noteRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softNavyTint })
        canvas.drawRoundRect(noteRect, 10f, 10f, cardStrokePaint)

        val noteTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyPrimary
            textSize = 11.5f
            typeface = fonts.bold
        }
        val noteBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 10.5f
            typeface = fonts.regular
        }
        drawStaticText(canvas, "বিশেষ দ্রষ্টব্য:", noteTitlePaint, MARGIN + 12f, cursorY + 8f, 200)
        drawStaticText(
            canvas,
            "এই বিবরণীটি রফিকরাজু ক্যাডেট স্কুলের অনলাইন ভর্তি ব্যবস্থাপনা সিস্টেম থেকে প্রস্তুত করা হয়েছে। ভর্তি সংক্রান্ত যেকোনো তথ্যের জন্য স্কুল অফিসে যোগাযোগ করুন।",
            noteBodyPaint,
            MARGIN + 12f,
            cursorY + 25f,
            (PAGE_WIDTH - 2 * MARGIN - 24f).toInt()
        )

        // Signatures & Footer
        val footerY = PAGE_HEIGHT - 82f
        val sigLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyPrimary
            strokeWidth = 1f
        }
        val footerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 11f
            typeface = fonts.medium
        }

        canvas.drawLine(MARGIN, footerY, MARGIN + 150f, footerY, sigLinePaint)
        drawStaticText(
            canvas,
            "অভিভাবকের স্বাক্ষর",
            footerTextPaint,
            MARGIN,
            footerY + 6f,
            150,
            Layout.Alignment.ALIGN_CENTER
        )

        canvas.drawLine(PAGE_WIDTH - MARGIN - 165f, footerY, PAGE_WIDTH - MARGIN, footerY, sigLinePaint)
        drawStaticText(
            canvas,
            "প্রধান প্রশাসক / ভর্তি কর্মকর্তা",
            footerTextPaint,
            PAGE_WIDTH - MARGIN - 165f,
            footerY + 6f,
            165,
            Layout.Alignment.ALIGN_CENTER
        )

        val dateFooterPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 10.5f
            typeface = fonts.regular
        }
        drawStaticText(
            canvas,
            "প্রস্তুতির তারিখ: ${BengaliFormatters.formatDateTime(Date())}",
            dateFooterPaint,
            MARGIN,
            PAGE_HEIGHT - 42f,
            400
        )

        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    private fun renderStudentsListPdf(
        context: Context,
        students: List<Student>,
        filterSubtitle: String?,
        outputStream: OutputStream
    ) {
        val fonts = loadHindFonts(context)

        val navyPrimary = Color.parseColor("#0B1F3A")
        val navySecondary = Color.parseColor("#163864")
        val goldAccent = Color.parseColor("#C9921D")
        val zebraBg = Color.parseColor("#F4F7FC")
        val softInfoBg = Color.parseColor("#EEF3FA")
        val borderColor = Color.parseColor("#C7D5E8")
        val textPrimary = Color.parseColor("#0F1E33")
        val textMuted = Color.parseColor("#4F6078")

        // Usable width = 595 - 2 * 24 = 547f
        // 6 Columns: Serial (56) | Name (115) | Class (72) | Father (112) | Area (92) | Phone (100) = 547f
        val colWidths = floatArrayOf(56f, 115f, 72f, 112f, 92f, 100f)
        val colTitles = listOf("সিরিয়াল", "শিক্ষার্থীর নাম", "শ্রেণি", "বাবার নাম", "এলাকার নাম", "ফোন নম্বর")

        val headerCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10.5f
            typeface = fonts.bold
        }
        val bodyCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 10f
            typeface = fonts.regular
        }
        val nameCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 10f
            typeface = fonts.semiBold
        }
        val classCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navySecondary
            textSize = 10f
            typeface = fonts.semiBold
        }
        val serialCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyPrimary
            textSize = 10.5f
            typeface = fonts.bold
        }

        val cellBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = borderColor
            strokeWidth = 0.9f
        }
        val outerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = navyPrimary
            strokeWidth = 1.2f
        }
        val headerRowBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navyPrimary }
        val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraBg }
        val goldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldAccent }

        // Pre-measure header layouts so every column title stays cleanly on a single line
        val headerLayouts = colTitles.mapIndexed { colIdx, title ->
            val hPad = if (colIdx == 0) 6f else 10f
            val width = (colWidths[colIdx] - hPad).toInt().coerceAtLeast(1)
            val align = if (colIdx == 0 || colIdx == 2) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
            val cellPaint = TextPaint(headerCellPaint)
            var layout = buildStaticLayout(title, cellPaint, width, align)
            while (layout.lineCount > 1 && cellPaint.textSize > 8.0f) {
                cellPaint.textSize -= 0.5f
                layout = buildStaticLayout(title, cellPaint, width, align)
            }
            layout
        }
        val tableHeaderHeight = (headerLayouts.maxOf { it.height } + 16f).coerceAtLeast(34f)

        data class MeasuredRow(
            val layouts: List<StaticLayout>,
            val height: Float
        )

        val measuredRows = students.mapIndexed { index, student ->
            val values = listOf(
                BengaliFormatters.toBengaliDigits(index + 1),
                student.studentName.ifBlank { "-" },
                student.resolvedClass(),
                student.fatherName.ifBlank { "-" },
                student.areaName.ifBlank { "-" },
                BengaliFormatters.toBengaliDigits(student.mobileNumber).ifBlank { "-" }
            )
            val layouts = values.mapIndexed { colIdx, text ->
                val hPad = if (colIdx == 0) 6f else 10f
                val width = (colWidths[colIdx] - hPad).toInt().coerceAtLeast(1)
                val paint = when (colIdx) {
                    0 -> serialCellPaint
                    1 -> nameCellPaint
                    2 -> classCellPaint
                    else -> bodyCellPaint
                }
                val align = if (colIdx == 0 || colIdx == 2) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
                buildStaticLayout(text, paint, width, align)
            }
            val maxContentHeight = layouts.maxOf { it.height }
            val rowHeight = (maxContentHeight + 14f).coerceAtLeast(28f)
            MeasuredRow(layouts = layouts, height = rowHeight)
        }

        val footerLimitY = PAGE_HEIGHT - 54f
        val firstPageTableStartY = 186f
        val nextPageTableStartY = 84f

        val pageSlices = mutableListOf<IntRange>()
        if (measuredRows.isEmpty()) {
            pageSlices.add(0 until 0)
        } else {
            var startIdx = 0
            var pageIdx = 1
            while (startIdx < measuredRows.size) {
                var y = (if (pageIdx == 1) firstPageTableStartY else nextPageTableStartY) + tableHeaderHeight
                var endIdx = startIdx
                while (endIdx < measuredRows.size) {
                    val h = measuredRows[endIdx].height
                    if (y + h > footerLimitY && endIdx > startIdx) {
                        break
                    }
                    y += h
                    endIdx++
                }
                pageSlices.add(startIdx until endIdx)
                startIdx = endIdx
                pageIdx++
            }
        }

        val totalPages = pageSlices.size
        val document = PdfDocument()
        val generatedStamp = BengaliFormatters.formatDateTime(Date())

        pageSlices.forEachIndexed { zeroBasedPage, range ->
            val pageNumber = zeroBasedPage + 1
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawColor(Color.WHITE)

            // Subtle page border frame
            canvas.drawRoundRect(
                RectF(14f, 14f, PAGE_WIDTH - 14f, PAGE_HEIGHT - 14f),
                12f, 12f,
                cellBorderPaint
            )

            if (pageNumber == 1) {
                // Prestigious Navy Blue Header Banner on Page 1
                val headerRect = RectF(MARGIN, 24f, PAGE_WIDTH - MARGIN, 134f)
                canvas.drawRoundRect(headerRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navyPrimary })
                canvas.drawRect(MARGIN, 118f, PAGE_WIDTH - MARGIN, 134f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navyPrimary })
                canvas.drawRect(MARGIN, 134f, PAGE_WIDTH - MARGIN, 138f, goldLinePaint)

                drawSchoolLogoCircle(context, canvas, MARGIN + 16f, 40f, 74)

                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 21f
                    typeface = fonts.bold
                }
                val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#DCE7F7")
                    textSize = 12f
                    typeface = fonts.medium
                }
                val badgeText = if (!filterSubtitle.isNullOrBlank()) {
                    "ভর্তি তালিকা • $filterSubtitle"
                } else {
                    "সকল শিক্ষার্থীর ভর্তি তালিকা"
                }
                val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#FFE29A")
                    textSize = 12f
                    typeface = fonts.bold
                }
                val badgeLayout = buildStaticLayout(badgeText, badgeTextPaint, 390)
                val badgeWidth = (badgeLayout.getLineWidth(0) + 28f).coerceIn(210f, 410f)
                val badgeRect = RectF(MARGIN + 104f, 92f, MARGIN + 104f + badgeWidth, 122f)
                canvas.drawRoundRect(badgeRect, 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navySecondary })
                canvas.drawRoundRect(
                    badgeRect, 7f, 7f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        color = goldAccent
                        strokeWidth = 0.9f
                    }
                )

                drawStaticText(canvas, "রফিকরাজু ক্যাডেট স্কুল", titlePaint, MARGIN + 104f, 35f, 400)
                drawStaticText(
                    canvas,
                    "শিক্ষাই জাতির মেরুদন্ড  •  কৈয়াদী বাজার শাখা",
                    subPaint,
                    MARGIN + 104f,
                    65f,
                    400
                )
                canvas.save()
                canvas.translate(MARGIN + 118f, 98f)
                badgeLayout.draw(canvas)
                canvas.restore()

                // Summary Strip below Header
                val infoBarRect = RectF(MARGIN, 146f, PAGE_WIDTH - MARGIN, 176f)
                canvas.drawRoundRect(infoBarRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softInfoBg })
                canvas.drawRoundRect(infoBarRect, 8f, 8f, cellBorderPaint)

                val countInfoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = navyPrimary
                    textSize = 11.5f
                    typeface = fonts.bold
                }
                val dateInfoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = textMuted
                    textSize = 10.5f
                    typeface = fonts.medium
                }
                drawStaticText(
                    canvas,
                    "মোট শিক্ষার্থী: ${BengaliFormatters.toBengaliDigits(students.size)} জন",
                    countInfoPaint,
                    MARGIN + 12f,
                    153f,
                    240
                )
                drawStaticText(
                    canvas,
                    "প্রস্তুতির তারিখ: $generatedStamp",
                    dateInfoPaint,
                    PAGE_WIDTH - MARGIN - 270f,
                    154f,
                    258,
                    Layout.Alignment.ALIGN_OPPOSITE
                )
            } else {
                // Sleek Compact Header on Continuation Pages
                val compactRect = RectF(MARGIN, 24f, PAGE_WIDTH - MARGIN, 64f)
                canvas.drawRoundRect(compactRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navySecondary })
                canvas.drawRect(MARGIN, 64f, PAGE_WIDTH - MARGIN, 67f, goldLinePaint)
                val compactText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 13f
                    typeface = fonts.bold
                }
                drawStaticText(
                    canvas,
                    "রফিকরাজু ক্যাডেট স্কুল  •  সকল শিক্ষার্থীর ভর্তি তালিকা",
                    compactText,
                    MARGIN + 14f,
                    35f,
                    480
                )
            }

            val tableStartY = if (pageNumber == 1) firstPageTableStartY else nextPageTableStartY
            var cursorY = tableStartY
            val tableRight = PAGE_WIDTH - MARGIN

            // Draw Table Header Row
            canvas.drawRect(MARGIN, cursorY, tableRight, cursorY + tableHeaderHeight, headerRowBgPaint)
            canvas.drawRect(MARGIN, cursorY + tableHeaderHeight - 2f, tableRight, cursorY + tableHeaderHeight, goldLinePaint)

            var colX = MARGIN
            headerLayouts.forEachIndexed { colIdx, layout ->
                val colW = colWidths[colIdx]
                if (colIdx > 0) {
                    canvas.drawLine(
                        colX,
                        cursorY,
                        colX,
                        cursorY + tableHeaderHeight,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.parseColor("#2B4C7E")
                            strokeWidth = 0.9f
                        }
                    )
                }
                val hPadOffset = if (colIdx == 0) 3f else 5f
                canvas.save()
                canvas.translate(colX + hPadOffset, cursorY + (tableHeaderHeight - layout.height - 2f) / 2f)
                layout.draw(canvas)
                canvas.restore()
                colX += colW
            }
            cursorY += tableHeaderHeight

            // Draw Data Rows
            if (range.isEmpty()) {
                val emptyRect = RectF(MARGIN, cursorY, tableRight, cursorY + 48f)
                canvas.drawRect(emptyRect, cellBorderPaint)
                drawStaticText(
                    canvas,
                    "কোনো শিক্ষার্থীর তথ্য পাওয়া যায়নি",
                    bodyCellPaint,
                    MARGIN,
                    cursorY + 15f,
                    (tableRight - MARGIN).toInt(),
                    Layout.Alignment.ALIGN_CENTER
                )
                cursorY += 48f
            } else {
                for (rowIdx in range) {
                    val row = measuredRows[rowIdx]
                    val rowBottom = cursorY + row.height
                    if (rowIdx % 2 == 1) {
                        canvas.drawRect(MARGIN, cursorY, tableRight, rowBottom, zebraPaint)
                    }
                    canvas.drawRect(MARGIN, cursorY, tableRight, rowBottom, cellBorderPaint)

                    var cellX = MARGIN
                    row.layouts.forEachIndexed { colIdx, layout ->
                        val colW = colWidths[colIdx]
                        if (colIdx > 0) {
                            canvas.drawLine(cellX, cursorY, cellX, rowBottom, cellBorderPaint)
                        }
                        val hPadOffset = if (colIdx == 0) 3f else 5f
                        canvas.save()
                        canvas.translate(cellX + hPadOffset, cursorY + (row.height - layout.height) / 2f)
                        layout.draw(canvas)
                        canvas.restore()
                        cellX += colW
                    }
                    cursorY = rowBottom
                }
            }

            // Crisp Navy outline around the full table on this page
            canvas.drawRect(MARGIN, tableStartY, tableRight, cursorY, outerFramePaint)

            // Page Footer
            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textMuted
                textSize = 10.5f
                typeface = fonts.medium
            }
            canvas.drawLine(MARGIN, PAGE_HEIGHT - 42f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 42f, cellBorderPaint)
            drawStaticText(
                canvas,
                "রফিকরাজু ক্যাডেট স্কুল • অনলাইন ভর্তি ব্যবস্থাপনা",
                footerPaint,
                MARGIN,
                PAGE_HEIGHT - 34f,
                320
            )
            drawStaticText(
                canvas,
                "পৃষ্ঠা ${BengaliFormatters.toBengaliDigits(pageNumber)} / ${BengaliFormatters.toBengaliDigits(totalPages)}",
                footerPaint,
                PAGE_WIDTH - MARGIN - 120f,
                PAGE_HEIGHT - 34f,
                120,
                Layout.Alignment.ALIGN_OPPOSITE
            )

            document.finishPage(page)
        }

        document.writeTo(outputStream)
        document.close()
    }

    private fun drawWatermarkLogo(context: Context, canvas: Canvas) {
        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.school_logo) ?: return
        val wmSize = 230
        val scaledLogo = Bitmap.createScaledBitmap(logoBitmap, wmSize, wmSize, true)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = 14
        }
        val left = (PAGE_WIDTH - wmSize) / 2f
        val top = (PAGE_HEIGHT - wmSize) / 2f + 20f
        canvas.drawBitmap(scaledLogo, left, top, paint)
        if (scaledLogo != logoBitmap) scaledLogo.recycle()
        logoBitmap.recycle()
    }

    private fun drawSchoolLogoCircle(
        context: Context,
        canvas: Canvas,
        left: Float,
        top: Float,
        sizePx: Int
    ) {
        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.school_logo) ?: return
        val scaledLogo = Bitmap.createScaledBitmap(logoBitmap, sizePx, sizePx, true)
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(scaledLogo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val radius = sizePx / 2f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(left + radius, top + radius, radius + 3f, ringPaint)
        canvas.save()
        canvas.translate(left, top)
        canvas.drawCircle(radius, radius, radius, circlePaint)
        canvas.restore()
        if (scaledLogo != logoBitmap) scaledLogo.recycle()
        logoBitmap.recycle()
    }

    private fun drawSectionHeader(
        canvas: Canvas,
        title: String,
        cursorY: Float,
        navyPrimary: Int,
        goldAccent: Int,
        hindBold: Typeface
    ): Float {
        val barRect = RectF(MARGIN, cursorY, PAGE_WIDTH - MARGIN, cursorY + 25f)
        canvas.drawRoundRect(barRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navyPrimary })
        canvas.drawRect(MARGIN, cursorY + 23f, PAGE_WIDTH - MARGIN, cursorY + 25f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldAccent })
        val sectionTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 12f
            typeface = hindBold
        }
        drawStaticText(canvas, title, sectionTextPaint, MARGIN + 12f, cursorY + 5f, 480)
        return cursorY + 30f
    }

    private fun drawStructuredTable(
        canvas: Canvas,
        startY: Float,
        rows: List<Pair<String, String>>,
        fonts: HindFonts,
        textPrimary: Int,
        textMuted: Int,
        lightSurface: Int,
        borderColor: Int,
        highlightChance: AdmissionChance? = null
    ): Float {
        var cursorY = startY
        val tableLeft = MARGIN
        val tableRight = PAGE_WIDTH - MARGIN
        val labelColWidth = 178
        val valueColWidth = (tableRight - tableLeft - labelColWidth - 28f).toInt()

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 12f
            typeface = fonts.semiBold
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 13f
            typeface = fonts.regular
        }
        val rowBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lightSurface }
        val rowBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = borderColor
            strokeWidth = 0.9f
        }

        rows.forEachIndexed { index, (label, rawValue) ->
            val valueText = rawValue.ifBlank { "উল্লেখ নেই" }
            val valueLayout = buildStaticLayout(valueText, valuePaint, valueColWidth)
            val labelLayout = buildStaticLayout(label, labelPaint, labelColWidth - 16)
            val contentHeight = maxOf(valueLayout.height, labelLayout.height)
            val rowHeight = (contentHeight + 14f).coerceAtLeast(33f)

            val rowRect = RectF(tableLeft, cursorY, tableRight, cursorY + rowHeight)
            if (index % 2 == 0) {
                canvas.drawRect(rowRect, rowBgPaint)
            }
            canvas.drawRect(rowRect, rowBorderPaint)
            canvas.drawLine(
                tableLeft + labelColWidth,
                cursorY,
                tableLeft + labelColWidth,
                cursorY + rowHeight,
                rowBorderPaint
            )

            canvas.save()
            canvas.translate(tableLeft + 12f, cursorY + (rowHeight - labelLayout.height) / 2f)
            labelLayout.draw(canvas)
            canvas.restore()

            if (label == "ভর্তি সম্ভাবনা" && highlightChance != null) {
                val (pillBg, pillFg) = chanceColors(highlightChance)
                val chancePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = pillFg
                    textSize = 13f
                    typeface = fonts.bold
                }
                val chanceLayout = buildStaticLayout(valueText, chancePaint, valueColWidth)
                val pillWidth = (chanceLayout.getLineWidth(0) + 26f).coerceAtMost(valueColWidth.toFloat())
                val pillLeft = tableLeft + labelColWidth + 14f
                val pillTop = cursorY + (rowHeight - (chanceLayout.height + 10f)) / 2f
                val pillRect = RectF(pillLeft, pillTop, pillLeft + pillWidth, pillTop + chanceLayout.height + 10f)
                canvas.drawRoundRect(pillRect, 50f, 50f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pillBg })

                canvas.save()
                canvas.translate(pillLeft + 13f, pillTop + 5f)
                chanceLayout.draw(canvas)
                canvas.restore()
            } else {
                canvas.save()
                canvas.translate(tableLeft + labelColWidth + 14f, cursorY + (rowHeight - valueLayout.height) / 2f)
                valueLayout.draw(canvas)
                canvas.restore()
            }

            cursorY += rowHeight
        }
        return cursorY
    }

    private fun chanceColors(chance: AdmissionChance): Pair<Int, Int> {
        return when (chance) {
            AdmissionChance.CONFIRMED -> Color.parseColor("#E3F5EC") to Color.parseColor("#0A6B45")
            AdmissionChance.CONSIDERING -> Color.parseColor("#FFF3DD") to Color.parseColor("#9C5B00")
            AdmissionChance.NOT_SURE -> Color.parseColor("#FCE8E8") to Color.parseColor("#A82B2B")
        }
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
            .setLineSpacing(2f, 1.05f)
            .setIncludePad(false)
            .build()
    }

    private fun drawStaticText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ) {
        val layout = buildStaticLayout(text, paint, width, alignment)
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }
}
