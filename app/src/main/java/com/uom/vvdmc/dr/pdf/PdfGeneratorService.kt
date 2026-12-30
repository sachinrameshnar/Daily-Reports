@file:Suppress("SpellCheckingInspection")

package com.uom.vvdmc.dr.pdf

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.uom.vvdmc.dr.R
import com.uom.vvdmc.dr.data.AllowancePaidStore
import com.uom.vvdmc.dr.data.AllowanceRateStore
import com.uom.vvdmc.dr.data.EmployeeHolidayLeaveSummary
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.model.DailyReport
import com.uom.vvdmc.dr.model.DutyShift
import com.uom.vvdmc.dr.model.EmployeeMonthSetting
import com.uom.vvdmc.dr.model.MonthlyDutySchedule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

object PdfGeneratorService {

    fun clearOldCachePdfs(context: Context): String {
        var totalBytes = 0L
        try {
            val cacheDir = File(context.cacheDir, "reports_pdf")
            if (cacheDir.exists()) {
                cacheDir.listFiles()?.forEach { file ->
                    if (file.isDirectory) {
                        file.listFiles()?.forEach { subFile ->
                            totalBytes += subFile.length()
                            subFile.delete()
                        }
                    } else {
                        totalBytes += file.length()
                        file.delete()
                    }
                }
            }
        } catch (_: Exception) {}
        return formatFileSize(totalBytes)
    }

    private fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 KB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.2f MB", mb)
        } else {
            String.format(Locale.US, "%.1f KB", kb)
        }
    }

    fun generateAndOpenMonthlyPdf(
        context: Context,
        reports: List<DailyReport>,
        onPdfReady: ((File) -> Unit)? = null
    ) {
        clearOldCachePdfs(context)
        Toast.makeText(context, "महिना PDF उघडत आहे, कृपया वाट पाहा...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            val pdfFile = createMonthlyPdf(context, reports)
            withContext(Dispatchers.Main) {
                if (onPdfReady != null) {
                    onPdfReady(pdfFile)
                } else {
                    openPdfFile(context, pdfFile)
                }
            }
        }
    }

    fun generateAndShareMonthlyPdf(
        context: Context,
        reports: List<DailyReport>
    ) {
        clearOldCachePdfs(context)
        Toast.makeText(context, "PDF शेअर करण्यासाठी तयार होत आहे...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            val pdfFile = createMonthlyPdf(context, reports)
            withContext(Dispatchers.Main) {
                sharePdfFile(context, pdfFile)
            }
        }
    }

    fun generatePdf(context: Context, reports: List<DailyReport>): File {
        return createMonthlyPdf(context, reports)
    }

    fun generateAndOpenOtAllowancePdf(
        context: Context,
        reports: List<DailyReport>,
        otRate: Double,
        employeeName: String? = null,
        fileTag: String? = null,
        showSummaryForAll: Boolean = true
    ) {
        clearOldCachePdfs(context)
        Toast.makeText(context, "OT भत्ता PDF उघडत आहे...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            val pdfFile = createOtAllowancePdf(context, reports, otRate, employeeName, fileTag, showSummaryForAll)
            withContext(Dispatchers.Main) {
                openPdfFile(context, pdfFile)
            }
        }
    }

    fun generateAndShareOtAllowancePdf(
        context: Context,
        reports: List<DailyReport>,
        otRate: Double,
        employeeName: String? = null,
        fileTag: String? = null,
        showSummaryForAll: Boolean = true
    ) {
        clearOldCachePdfs(context)
        Toast.makeText(context, "OT भत्ता PDF शेअर करण्यासाठी तयार होत आहे...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            val pdfFile = createOtAllowancePdf(context, reports, otRate, employeeName, fileTag, showSummaryForAll)
            withContext(Dispatchers.Main) {
                sharePdfFile(context, pdfFile)
            }
        }
    }

    fun generateAndOpenFoodAllowancePdf(
        context: Context,
        reports: List<DailyReport>,
        foodRate: Double,
        employeeName: String? = null,
        fileTag: String? = null,
        showSummaryForAll: Boolean = true
    ) {
        clearOldCachePdfs(context)
        Toast.makeText(context, "भोजन भत्ता PDF उघडत आहे...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            val pdfFile = createFoodAllowancePdf(context, reports, foodRate, employeeName, fileTag, showSummaryForAll)
            withContext(Dispatchers.Main) {
                openPdfFile(context, pdfFile)
            }
        }
    }

    fun generateAndShareFoodAllowancePdf(
        context: Context,
        reports: List<DailyReport>,
        foodRate: Double,
        employeeName: String? = null,
        fileTag: String? = null,
        showSummaryForAll: Boolean = true
    ) {
        clearOldCachePdfs(context)
        Toast.makeText(context, "भोजन भत्ता PDF शेअर करण्यासाठी तयार होत आहे...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            val pdfFile = createFoodAllowancePdf(context, reports, foodRate, employeeName, fileTag, showSummaryForAll)
            withContext(Dispatchers.Main) {
                sharePdfFile(context, pdfFile)
            }
        }
    }

    fun generateAndDownloadMonthlyPdf(
        context: Context,
        reports: List<DailyReport>
    ) {
        clearOldCachePdfs(context)
        Toast.makeText(context, "महिना PDF डाउनलोड होत आहे...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            val pdfFile = createMonthlyPdf(context, reports)
            val saved = savePdfToDownloads(context, pdfFile)
            withContext(Dispatchers.Main) {
                if (saved) {
                    Toast.makeText(context, "${pdfFile.name} Downloads मध्ये सेव्ह झाली!", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "PDF डाउनलोड करताना त्रुटी आली.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun generateAndDownloadOtAllowancePdf(
        context: Context,
        reports: List<DailyReport>,
        otRate: Double,
        employeeName: String? = null,
        fileTag: String? = null,
        showSummaryForAll: Boolean = true
    ) {
        clearOldCachePdfs(context)
        Toast.makeText(context, "OT भत्ता PDF डाउनलोड होत आहे...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            val pdfFile = createOtAllowancePdf(context, reports, otRate, employeeName, fileTag, showSummaryForAll)
            val saved = savePdfToDownloads(context, pdfFile)
            withContext(Dispatchers.Main) {
                if (saved) {
                    Toast.makeText(context, "${pdfFile.name} Downloads मध्ये सेव्ह झाली!", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "PDF डाउनलोड करताना त्रुटी आली.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun generateAndDownloadFoodAllowancePdf(
        context: Context,
        reports: List<DailyReport>,
        foodRate: Double,
        employeeName: String? = null,
        fileTag: String? = null,
        showSummaryForAll: Boolean = true
    ) {
        clearOldCachePdfs(context)
        Toast.makeText(context, "भोजन भत्ता PDF डाउनलोड होत आहे...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            val pdfFile = createFoodAllowancePdf(context, reports, foodRate, employeeName, fileTag, showSummaryForAll)
            val saved = savePdfToDownloads(context, pdfFile)
            withContext(Dispatchers.Main) {
                if (saved) {
                    Toast.makeText(context, "${pdfFile.name} Downloads मध्ये सेव्ह झाली!", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "PDF डाउनलोड करताना त्रुटी आली.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun generateAndOpenYearlyPaidUnpaidPdf(
        context: Context,
        reports: List<DailyReport>,
        year: Int,
        otRate: Double,
        foodRate: Double,
        employeeNameFilter: String? = null
    ) {
        clearOldCachePdfs(context)
        Toast.makeText(context, "वार्षिक भत्ता PDF उघडत आहे...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            val pdfFile = createYearlyAllowancePaidUnpaidPdf(
                context = context,
                reports = reports,
                year = year,
                otRate = otRate,
                foodRate = foodRate,
                employeeNameFilter = employeeNameFilter
            )
            withContext(Dispatchers.Main) {
                openPdfFile(context, pdfFile)
            }
        }
    }

    fun generateAndShareYearlyPaidUnpaidPdf(
        context: Context,
        reports: List<DailyReport>,
        year: Int,
        otRate: Double,
        foodRate: Double,
        employeeNameFilter: String? = null
    ) {
        clearOldCachePdfs(context)
        Toast.makeText(context, "वार्षिक भत्ता PDF शेअर करण्यासाठी तयार होत आहे...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            val pdfFile = createYearlyAllowancePaidUnpaidPdf(
                context = context,
                reports = reports,
                year = year,
                otRate = otRate,
                foodRate = foodRate,
                employeeNameFilter = employeeNameFilter
            )
            withContext(Dispatchers.Main) {
                sharePdfFile(context, pdfFile)
            }
        }
    }

    fun generateAndDownloadYearlyPaidUnpaidPdf(
        context: Context,
        reports: List<DailyReport>,
        year: Int,
        otRate: Double,
        foodRate: Double,
        employeeNameFilter: String? = null
    ) {
        clearOldCachePdfs(context)
        Toast.makeText(context, "वार्षिक भत्ता PDF डाउनलोड होत आहे...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            val pdfFile = createYearlyAllowancePaidUnpaidPdf(
                context = context,
                reports = reports,
                year = year,
                otRate = otRate,
                foodRate = foodRate,
                employeeNameFilter = employeeNameFilter
            )
            val saved = savePdfToDownloads(context, pdfFile)
            withContext(Dispatchers.Main) {
                if (saved) {
                    Toast.makeText(context, "${pdfFile.name} Downloads मध्ये सेव्ह झाली!", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "PDF डाउनलोड करताना त्रुटी आली.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun savePdfToDownloads(context: Context, sourceFile: File): Boolean {
        return try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, sourceFile.name)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/DailyReports")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: return false
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun getScaledLogoBitmap(context: Context): android.graphics.Bitmap? {
        return try {
            val decoded = BitmapFactory.decodeResource(context.resources, R.drawable.college_logo) ?: return null
            if (decoded.height > 10) {
                val cropped = android.graphics.Bitmap.createBitmap(
                    decoded,
                    0,
                    0,
                    decoded.width,
                    decoded.height - 5
                )
                if (cropped != decoded) decoded.recycle()
                cropped
            } else {
                decoded
            }
        } catch (_: Exception) { null }
    }

    fun openPdfFile(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val baseIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val driveIntent = Intent(baseIntent).apply {
            setPackage("com.google.android.apps.docs")
        }

        try {
            if (driveIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(driveIntent)
            } else {
                context.startActivity(baseIntent)
            }
        } catch (_: Exception) {
            try {
                context.startActivity(baseIntent)
            } catch (_: Exception) {
                Toast.makeText(context, "PDF उघडण्यासाठी उपयुक्त ॲप सापडले नाही.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun sharePdfFile(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "PDF शेअर करा")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, "PDF शेअर करताना त्रुटी आली.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getTiroRegularFont(context: Context): Typeface {
        return try {
            ResourcesCompat.getFont(context, R.font.tiro_devanagari_marathi_regular)
                ?: Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        } catch (_: Exception) {
            Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
    }

    private fun getOldEnglishFont(context: Context): Typeface {
        return try {
            ResourcesCompat.getFont(context, R.font.old_english_regular)
                ?: Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        } catch (_: Exception) {
            Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
    }

    private fun getTimesNewRomanSerifFont(context: Context): Typeface {
        return try {
            ResourcesCompat.getFont(context, R.font.times_new_roman_serif)
                ?: Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        } catch (_: Exception) {
            Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
    }

    private fun getOswaldBoldFont(context: Context): Typeface {
        return try {
            ResourcesCompat.getFont(context, R.font.oswald_bold)
                ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        } catch (_: Exception) {
            Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    fun createMonthlyPdf(
        context: Context,
        reports: List<DailyReport>
    ): File {
        val pdfDocument = PdfDocument()
        val sortedReports = reports.sortedBy { it.date }

        val logoBitmap = getScaledLogoBitmap(context)
        val tiroFont = getTiroRegularFont(context)

        try {
            if (sortedReports.isEmpty()) {
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = pdfDocument.startPage(pageInfo)
                pdfDocument.finishPage(page)
            } else {
                // PDF with Cover Page (Page 1) followed by Daily Reports (2 per page)
                val sampleDate = sortedReports.first().date
                val monthYearTitle = getMonthYearTitle(sampleDate)

                val staffRepo = StaffRepository(context)
                val monthKey = getMonthKey(sampleDate)
                val schedule = staffRepo.getMonthlySchedule(monthKey)

                val chunkedReports = sortedReports.chunked(2)
                val totalPages = chunkedReports.size + 1

                val page1Info = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page1 = pdfDocument.startPage(page1Info)
                drawMonthlyRosterCoverPage(page1.canvas, context, monthYearTitle, schedule, totalPages, logoBitmap)
                pdfDocument.finishPage(page1)

                chunkedReports.forEachIndexed { pageIndex, pageReports ->
                    val currentPageNum = pageIndex + 2
                    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, currentPageNum).create()
                    val page = pdfDocument.startPage(pageInfo)
                    val canvas = page.canvas

                    drawReportBlock(canvas, context, pageReports[0], startY = 20f, logoBitmap = logoBitmap)

                    if (pageReports.size > 1) {
                        val paintDivider = Paint().apply {
                            color = Color.LTGRAY
                            style = Paint.Style.STROKE
                            strokeWidth = 1f
                            pathEffect = android.graphics.DashPathEffect(floatArrayOf(4f, 4f), 0f)
                        }
                        canvas.drawLine(35f, 410f, 560f, 410f, paintDivider)

                        drawReportBlock(canvas, context, pageReports[1], startY = 425f, logoBitmap = logoBitmap)
                    }

                    val pageNoText = "$currentPageNum of $totalPages"
                    val pageNoPaint = Paint().apply {
                        isAntiAlias = true
                        color = Color.rgb(100, 116, 139)
                        textSize = 9.5f
                        typeface = tiroFont
                        textAlign = Paint.Align.RIGHT
                    }
                    canvas.drawText(pageNoText, 560f, 824f, pageNoPaint)

                    pdfDocument.finishPage(page)
                }
            }
        } finally {
            logoBitmap?.recycle()
        }

        val dir = File(context.cacheDir, "reports_pdf")
        if (!dir.exists()) dir.mkdirs()

        val sampleDate = sortedReports.firstOrNull()?.date ?: ""
        val monthTitleStr = getMonthYearTitle(sampleDate)
        val engMonthYear = formatEnglishMonthYear(monthTitleStr)
        val fileName = "${engMonthYear}_Daily_Report.pdf"
        val file = File(dir, fileName)
        val outputStream = FileOutputStream(file)
        pdfDocument.writeTo(outputStream)
        outputStream.close()
        pdfDocument.close()

        return file
    }

    suspend fun renderSingleReportPreviewBitmap(
        context: Context,
        report: DailyReport
    ): android.graphics.Bitmap = withContext(Dispatchers.IO) {
        val logoBitmap = getScaledLogoBitmap(context)
        val previewDir = File(context.cacheDir, "reports_pdf").apply {
            if (!exists()) mkdirs()
        }
        val safeId = report.id.ifBlank { report.date }.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val previewPdf = File(previewDir, "preview_$safeId.pdf")

        try {
            // Measure exact vertical bottom of the report block so the PDF sheet fits cleanly
            val measureCanvas = Canvas()
            val measuredBottomY = drawReportBlock(
                measureCanvas,
                context,
                report,
                startY = 20f,
                logoBitmap = logoBitmap
            )
            val pageWidth = 595
            val pageHeight = maxOf(430, (measuredBottomY + 24f).toInt()).coerceAtMost(842)

            val pdfDocument = PdfDocument()
            try {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
                val page = pdfDocument.startPage(pageInfo)
                drawReportBlock(page.canvas, context, report, startY = 20f, logoBitmap = logoBitmap)
                pdfDocument.finishPage(page)

                FileOutputStream(previewPdf).use { out ->
                    pdfDocument.writeTo(out)
                }
            } finally {
                pdfDocument.close()
            }

            ParcelFileDescriptor.open(previewPdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.openPage(0).use { page ->
                        val scale = 3
                        val bitmap = android.graphics.Bitmap.createBitmap(
                            page.width * scale,
                            page.height * scale,
                            android.graphics.Bitmap.Config.ARGB_8888
                        )
                        bitmap.eraseColor(Color.WHITE)
                        page.render(
                            bitmap,
                            null,
                            null,
                            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                        )
                        bitmap
                    }
                }
            }
        } finally {
            logoBitmap?.recycle()
            previewPdf.delete()
        }
    }

    private fun formatEnglishMonthYear(dateStrOrMonthYear: String): String {
        val parts = dateStrOrMonthYear.split(" ")
        val mName = parts.firstOrNull() ?: ""
        val yearStr = parts.getOrNull(1) ?: "2026"

        val engMonth = when (mName) {
            "जानेवारी" -> "January"
            "फेब्रुवारी" -> "February"
            "मार्च" -> "March"
            "एप्रिल" -> "April"
            "मे" -> "May"
            "जून" -> "June"
            "जुलै" -> "July"
            "ऑगस्ट" -> "August"
            "सप्टेंबर" -> "September"
            "ऑक्टोबर" -> "October"
            "नोव्हेंबर" -> "November"
            "डिसेंबर" -> "December"
            else -> mName.ifBlank { "November" }
        }
        return "${engMonth}_$yearStr"
    }

    private fun drawReportBlock(
        canvas: Canvas,
        context: Context,
        report: DailyReport,
        startY: Float,
        logoBitmap: android.graphics.Bitmap? = null
    ): Float {
        var y = startY
        val margin = 35f
        val contentWidth = 595f - (margin * 2)
        val rightMargin = margin + contentWidth
        val centerX = 595f / 2f

        val tiroFont = getTiroRegularFont(context)
        val tiroBoldFont = Typeface.create(tiroFont, Typeface.BOLD)
        val oldEnglishFont = getOldEnglishFont(context)

        val outerBorderPaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            color = Color.BLACK
        }

        val innerLinePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
            color = Color.BLACK
        }

        val columnDividerPaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 1.0f
            color = Color.BLACK
        }

        val strokePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 1.1f
            color = Color.BLACK
        }

        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
            typeface = tiroFont
        }

        val headerStartY = y

        // Draw College Logo on Top Left (preserving aspect ratio, aligned cleanly above navy line)
        try {
            val logoToUse = logoBitmap ?: getScaledLogoBitmap(context)
            if (logoToUse != null) {
                val logoHeight = 60f
                val logoWidth = logoHeight * (logoToUse.width.toFloat() / logoToUse.height.toFloat())
                val logoRect = RectF(margin + 2f, headerStartY + 1f, margin + 2f + logoWidth, headerStartY + 1f + logoHeight)
                val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                canvas.drawBitmap(logoToUse, null, logoRect, paint)
            }
        } catch (_: Exception) {}

        var headerCurrentY = headerStartY

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = oldEnglishFont
        textPaint.color = Color.BLACK
        textPaint.textSize = 22.5f
        canvas.drawText("University of Mumbai", centerX, headerCurrentY + 17f, textPaint)
        headerCurrentY += 20f

        textPaint.typeface = tiroBoldFont
        textPaint.color = Color.rgb(27, 54, 93)
        textPaint.textSize = 14.5f
        canvas.drawText("VIJAYALAKSHMI VISHWANATH DALVIE COLLEGE", centerX, headerCurrentY + 11f, textPaint)
        headerCurrentY += 15f

        textPaint.typeface = tiroFont
        textPaint.color = Color.rgb(27, 54, 93)
        textPaint.textSize = 10.5f
        canvas.drawText("(RUSA and Govt. of Maharashtra Funded Model Degree College)", centerX, headerCurrentY + 9.5f, textPaint)
        headerCurrentY += 14f

        textPaint.typeface = tiroBoldFont
        textPaint.textSize = 11.5f
        textPaint.color = Color.rgb(139, 0, 0)
        canvas.drawText("VIGILANCE AND DISASTER MANAGEMENT CELL", centerX, headerCurrentY + 10.5f, textPaint)
        headerCurrentY += 16f

        y = headerCurrentY

        // Single straight continuous solid navy line across the full width from margin to rightMargin below header & logo
        strokePaint.color = Color.rgb(27, 54, 93)
        strokePaint.strokeWidth = 1.5f
        canvas.drawLine(margin, y, rightMargin, y, strokePaint)

        // Clean 1-line space after header line before Date & Day row
        y += 22f

        strokePaint.color = Color.BLACK
        strokePaint.strokeWidth = 1.1f

        textPaint.color = Color.BLACK
        textPaint.textSize = 12f
        textPaint.typeface = tiroBoldFont
        textPaint.textAlign = Paint.Align.CENTER

        canvas.drawText("दिनांक : ${report.date}", margin + (contentWidth * 0.20f), y, textPaint)
        canvas.drawText("वार : ${report.dayOfWeek}", margin + (contentWidth * 0.85f), y, textPaint)

        y += 8f

        val colW0 = contentWidth * 0.24f
        val colW1 = contentWidth * 0.26f
        val colW2 = contentWidth * 0.26f
        val colW3 = contentWidth * 0.24f

        val s1 = report.shift1Staff.filter { it.isNotBlank() }.map { EmployeeNameMapper.toMarathiPdfName(it) }
        val s2 = report.shift2Staff.filter { it.isNotBlank() }.map { EmployeeNameMapper.toMarathiPdfName(it) }
        val s3 = report.shift3Staff.filter { it.isNotBlank() }.map { EmployeeNameMapper.toMarathiPdfName(it) }
        val rel = report.relievers.filter { it.isNotBlank() }.map { EmployeeNameMapper.toMarathiPdfName(it) }

        val numRowsT1 = maxOf(3, s1.size, s2.size, s3.size, rel.size)
        val headerH = 30f
        val rowH = 21f
        val table1H = headerH + (numRowsT1 * rowH)

        canvas.drawRect(margin, y, rightMargin, y + table1H, outerBorderPaint)
        canvas.drawLine(margin, y + headerH, rightMargin, y + headerH, outerBorderPaint)

        val colWidthsT1 = listOf(colW0, colW1, colW2, colW3)
        var xLine = margin
        for (i in 0..2) {
            xLine += colWidthsT1[i]
            canvas.drawLine(xLine, y, xLine, y + table1H, columnDividerPaint)
        }

        for (i in 1 until numRowsT1) {
            val hy = y + headerH + (i * rowH)
            canvas.drawLine(margin, hy, rightMargin, hy, innerLinePaint)
        }

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = tiroBoldFont

        val shiftHeaders = listOf(
            Pair("पहिली पाळी", "07:00 to 15:00"),
            Pair("दुसरी पाळी", "15:00 to 23:00"),
            Pair("तिसरी पाळी", "23:00 to 07:00"),
            Pair("रिलीव्हर", "")
        )

        var currentColX = margin
        shiftHeaders.forEachIndexed { i, (title, timing) ->
            val w = colWidthsT1[i]
            val cx = currentColX + (w / 2f)
            if (timing.isNotBlank()) {
                textPaint.textSize = 11.5f
                canvas.drawText(title, cx, y + 13f, textPaint)
                textPaint.textSize = 10.5f
                canvas.drawText(timing, cx, y + 25f, textPaint)
            } else {
                textPaint.textSize = 11.5f
                canvas.drawText(title, cx, y + 18.5f, textPaint)
            }
            currentColX += w
        }

        textPaint.typeface = tiroFont
        textPaint.textSize = 10.2f

        val allColumns = listOf(s1, s2, s3, rel)

        for (rowIdx in 0 until numRowsT1) {
            val ry = y + headerH + (rowIdx * rowH) + 14.5f
            for (colIdx in 0..3) {
                val guardName = allColumns[colIdx].getOrElse(rowIdx) { "" }
                if (guardName.isNotBlank()) {
                    val cx = margin + (if (colIdx == 0) 0f else colWidthsT1.take(colIdx).sum()) + (colWidthsT1[colIdx] / 2f)
                    canvas.drawText(guardName, cx, ry, textPaint)
                }
            }
        }

        y += table1H + 22f

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.typeface = tiroBoldFont
        textPaint.textSize = 12f
        canvas.drawText("अतिरिक्त काम :", margin, y, textPaint)

        y += 6f

        val absent1 = report.shift1Absent
        val ot1 = report.shift1Ot
        val absent2 = report.shift2Absent
        val ot2 = report.shift2Ot
        val absent3 = report.shift3Absent
        val ot3 = report.shift3Ot

        val shiftData = listOf(
            Triple("पहिली पाळी", absent1, ot1),
            Triple("दुसरी पाळी", absent2, ot2),
            Triple("तिसरी पाळी", absent3, ot3)
        )

        val rowHeights = shiftData.map { data ->
            val countAbsent = data.second.split("\n").filter { it.isNotBlank() }.size
            val countOt = data.third.split("\n").filter { it.isNotBlank() }.size
            val maxCount = maxOf(1, countAbsent, countOt)
            maxOf(24f, maxCount * 14f + 8f)
        }

        val t2HeaderH = 24f
        val t2TableH = t2HeaderH + rowHeights.sum()

        val v1X = margin + colW0
        val v2X = v1X + colW1
        val v3X = v2X + colW2

        canvas.drawRect(margin, y, rightMargin, y + t2TableH, outerBorderPaint)
        canvas.drawLine(margin, y + t2HeaderH, rightMargin, y + t2HeaderH, outerBorderPaint)

        canvas.drawLine(v1X, y, v1X, y + t2TableH, columnDividerPaint)
        canvas.drawLine(v2X, y, v2X, y + t2TableH, columnDividerPaint)
        canvas.drawLine(v3X, y, v3X, y + t2TableH, columnDividerPaint)

        var lineY = y + t2HeaderH
        for (r in 0 until 2) {
            lineY += rowHeights[r]
            canvas.drawLine(margin, lineY, v3X, lineY, innerLinePaint)
        }

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = tiroBoldFont
        textPaint.textSize = 11.2f

        canvas.drawText("पाळी", margin + (colW0 / 2f), y + 15.5f, textPaint)
        canvas.drawText("गैरहजर सुरक्षारक्षक", v1X + (colW1 / 2f), y + 15.5f, textPaint)
        canvas.drawText("ओटी करणारे सुरक्षारक्षक", v2X + (colW2 / 2f), y + 15.5f, textPaint)
        canvas.drawText("विशेष टिप :", v3X + (colW3 / 2f), y + 15.5f, textPaint)

        textPaint.typeface = tiroFont
        textPaint.textSize = 10.2f

        var t2Y = y + t2HeaderH
        shiftData.forEachIndexed { i, data ->
            val h = rowHeights[i]
            val linesAbsent = data.second.split("\n").filter { it.isNotBlank() }.map { EmployeeNameMapper.toMarathiPdfName(it) }
            val linesOt = data.third.split("\n").filter { it.isNotBlank() }.map { EmployeeNameMapper.toMarathiPdfName(it) }

            val centerY = t2Y + h / 2f + 4f
            textPaint.typeface = tiroBoldFont
            canvas.drawText(data.first, margin + colW0 / 2f, centerY, textPaint)
            textPaint.typeface = tiroFont

            if (linesAbsent.isNotEmpty()) {
                val lineGap = 14f
                val startY = t2Y + (h - (linesAbsent.size - 1) * lineGap) / 2f + 4f
                linesAbsent.forEachIndexed { lineIdx, lineText ->
                    drawFittedCenteredText(
                        canvas = canvas,
                        text = lineText,
                        centerX = v1X + colW1 / 2f,
                        baselineY = startY + (lineIdx * lineGap),
                        maxWidth = colW1 - 8f,
                        baseSize = 10.2f,
                        paint = textPaint
                    )
                }
            }

            if (linesOt.isNotEmpty()) {
                val lineGap = 14f
                val startY = t2Y + (h - (linesOt.size - 1) * lineGap) / 2f + 4f
                linesOt.forEachIndexed { lineIdx, lineText ->
                    canvas.drawText(lineText, v2X + colW2 / 2f, startY + (lineIdx * lineGap), textPaint)
                }
            }

            t2Y += h
        }

        val pdfSpecialNote = EmployeeNameMapper.replaceNamesToMarathiInText(report.specialNote.trim())
        if (pdfSpecialNote.isNotBlank()) {
            val notePaint = android.text.TextPaint().apply {
                isAntiAlias = true
                color = Color.rgb(211, 47, 47)
                textAlign = Paint.Align.CENTER
                typeface = tiroFont
                textSize = 10.2f
            }

            val noteCenterX = v3X + (colW3 / 2f)
            val maxW = colW3 - 10f
            val words = pdfSpecialNote.split("\\s+".toRegex())
            val lines = mutableListOf<String>()
            var currentLine = ""

            for (word in words) {
                val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
                if (notePaint.measureText(testLine) <= maxW) {
                    currentLine = testLine
                } else {
                    if (currentLine.isNotEmpty()) lines.add(currentLine)
                    currentLine = word
                }
            }
            if (currentLine.isNotEmpty()) lines.add(currentLine)

            val lineHeight = 14f
            val cellTop = y + t2HeaderH
            val cellHeight = t2TableH - t2HeaderH
            val totalTextHeight = lines.size * lineHeight
            var startNoteY = cellTop + ((cellHeight - totalTextHeight) / 2f) + 10f

            lines.forEach { line ->
                canvas.drawText(line, noteCenterX, startNoteY, notePaint)
                startNoteY += lineHeight
            }
        }

        return y + t2TableH
    }

    private fun drawMonthlyRosterCoverPage(
        canvas: Canvas,
        context: Context,
        monthYearTitle: String,
        schedule: MonthlyDutySchedule,
        totalPages: Int,
        logoBitmap: android.graphics.Bitmap? = null
    ) {
        val margin = 35f
        val contentWidth = 595f - (margin * 2)
        val rightMargin = margin + contentWidth
        val centerX = 595f / 2f
        var y = 20f

        val tiroFont = getTiroRegularFont(context)
        val tiroBoldFont = Typeface.create(tiroFont, Typeface.BOLD)
        val oldEnglishFont = getOldEnglishFont(context)

        val strokePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            color = Color.BLACK
        }

        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
            typeface = tiroFont
        }

        try {
            val logoToUse = logoBitmap ?: getScaledLogoBitmap(context)
            if (logoToUse != null) {
                val logoHeight = 60f
                val logoWidth = logoHeight * (logoToUse.width.toFloat() / logoToUse.height.toFloat())
                val logoRect = RectF(margin + 2f, y + 1f, margin + 2f + logoWidth, y + 1f + logoHeight)
                val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                canvas.drawBitmap(logoToUse, null, logoRect, paint)
            }
        } catch (_: Exception) {}

        var headerCurrentY = y

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = oldEnglishFont
        textPaint.color = Color.BLACK
        textPaint.textSize = 22.5f
        canvas.drawText("University of Mumbai", centerX, headerCurrentY + 17f, textPaint)
        headerCurrentY += 20f

        textPaint.typeface = tiroBoldFont
        textPaint.color = Color.rgb(27, 54, 93)
        textPaint.textSize = 14.5f
        canvas.drawText("VIJAYALAKSHMI VISHWANATH DALVIE COLLEGE", centerX, headerCurrentY + 11f, textPaint)
        headerCurrentY += 15f

        textPaint.typeface = tiroFont
        textPaint.color = Color.rgb(27, 54, 93)
        textPaint.textSize = 10.5f
        canvas.drawText("(RUSA and Govt. of Maharashtra Funded Model Degree College)", centerX, headerCurrentY + 9.5f, textPaint)
        headerCurrentY += 14f

        textPaint.typeface = tiroBoldFont
        textPaint.textSize = 11.5f
        textPaint.color = Color.rgb(139, 0, 0)
        canvas.drawText("VIGILANCE AND DISASTER MANAGEMENT CELL", centerX, headerCurrentY + 10.5f, textPaint)
        headerCurrentY += 16f

        y = headerCurrentY

        strokePaint.color = Color.rgb(27, 54, 93)
        strokePaint.strokeWidth = 1.5f
        canvas.drawLine(margin, y, rightMargin, y, strokePaint)

        y += 45f

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = tiroBoldFont
        textPaint.color = Color.rgb(30, 80, 160)
        textPaint.textSize = 24f
        canvas.drawText(monthYearTitle, centerX, y, textPaint)

        y += 35f

        val tableW = 450f
        val tableLeft = centerX - (tableW / 2f)
        val tableRight = tableLeft + tableW

        val col1W = 90f
        val col2W = 240f
        val col3W = 120f

        val c1X = tableLeft + col1W
        val c2X = c1X + col2W

        val rowH = 36f
        val headerH = 38f

        val displayRoster = schedule.settings.ifEmpty {
            listOf(
                EmployeeMonthSetting(
                    employeeId = "1",
                    employeeName = "श्री. राजेंद्र दत्ताराम बावकर",
                    weeklyOffDay = "शुक्रवार",
                    defaultShift = DutyShift.FIRST
                ),
                EmployeeMonthSetting(
                    employeeId = "2",
                    employeeName = "श्री. समीर अनाजी घाडी",
                    weeklyOffDay = "बुधवार",
                    defaultShift = DutyShift.SECOND
                ),
                EmployeeMonthSetting(
                    employeeId = "3",
                    employeeName = "श्री. सचिन रमेश नर",
                    weeklyOffDay = "सोमवार",
                    defaultShift = DutyShift.THIRD
                )
            )
        }.sortedBy { setting ->
            when (setting.defaultShift) {
                DutyShift.FIRST -> 0
                DutyShift.SECOND -> 1
                DutyShift.THIRD -> 2
                DutyShift.RELIEVER -> 3
                DutyShift.OFF -> 4
                DutyShift.LEAVE -> 5
            }
        }

        val totalTableH = headerH + (displayRoster.size * rowH)

        strokePaint.color = Color.BLACK
        strokePaint.strokeWidth = 1.4f
        canvas.drawRect(tableLeft, y, tableRight, y + totalTableH, strokePaint)

        strokePaint.strokeWidth = 1.2f
        canvas.drawLine(tableLeft, y + headerH, tableRight, y + headerH, strokePaint)

        canvas.drawLine(c1X, y, c1X, y + totalTableH, strokePaint)
        canvas.drawLine(c2X, y, c2X, y + totalTableH, strokePaint)

        displayRoster.indices.forEach { idx ->
            if (idx > 0) {
                val ry = y + headerH + (idx * rowH)
                canvas.drawLine(tableLeft, ry, tableRight, ry, strokePaint)
            }
        }

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = tiroBoldFont
        textPaint.color = Color.BLACK
        textPaint.textSize = 13.5f

        canvas.drawText("पाळी", tableLeft + (col1W / 2f), y + 23f, textPaint)
        canvas.drawText("सुरक्षारक्षकांचे नाव", c1X + (col2W / 2f), y + 23f, textPaint)
        canvas.drawText("रजा", c2X + (col3W / 2f), y + 23f, textPaint)

        textPaint.typeface = tiroFont
        textPaint.textSize = 13f

        displayRoster.forEachIndexed { idx, item ->
            val ry = y + headerH + (idx * rowH) + 22f
            val shiftColCenterX = tableLeft + (col1W / 2f)

            val shiftDisplay = when (item.defaultShift) {
                DutyShift.FIRST -> "I"
                DutyShift.SECOND -> "II"
                DutyShift.THIRD -> "III"
                DutyShift.RELIEVER -> "रिलीव्हर"
                else -> item.defaultShift.code
            }

            canvas.drawText(shiftDisplay, shiftColCenterX, ry, textPaint)
            canvas.drawText(EmployeeNameMapper.toMarathiPdfName(item.employeeName), c1X + (col2W / 2f), ry, textPaint)
            canvas.drawText(getMarathiWeekDay(item.weeklyOffDay), c2X + (col3W / 2f), ry, textPaint)
        }

        val pageNoText = "1 of $totalPages"
        val pageNoPaint = Paint().apply {
            isAntiAlias = true
            color = Color.rgb(100, 116, 139)
            textSize = 9.5f
            typeface = tiroFont
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(pageNoText, 560f, 824f, pageNoPaint)
    }

    private fun getMonthYearTitle(dateStr: String): String {
        return try {
            val parts = dateStr.split("-")
            val monthNum = parts.getOrNull(1)?.toIntOrNull() ?: 11
            val year = parts.getOrNull(2) ?: "२०२६"
            val monthName = when (monthNum) {
                1 -> "जानेवारी"
                2 -> "फेब्रुवारी"
                3 -> "मार्च"
                4 -> "एप्रिल"
                5 -> "मे"
                6 -> "जून"
                7 -> "जुलै"
                8 -> "ऑगस्ट"
                9 -> "सप्टेंबर"
                10 -> "ऑक्टोबर"
                11 -> "नोव्हेंबर"
                12 -> "डिसेंबर"
                else -> "नोव्हेंबर"
            }
            "$monthName $year"
        } catch (_: Exception) {
            "नोव्हेंबर २०२६"
        }
    }

    private fun getMarathiWeekDay(day: String): String {
        return when (day.trim().lowercase()) {
            "monday", "mon" -> "सोमवार"
            "tuesday", "tue" -> "मंगळवार"
            "wednesday", "wed" -> "बुधवार"
            "thursday", "thu" -> "गुरुवार"
            "friday", "fri" -> "शुक्रवार"
            "saturday", "sat" -> "शनिवार"
            "sunday", "sun" -> "रविवार"
            else -> day
        }
    }

    private fun getMonthKey(dateStr: String): String {
        return try {
            val parts = dateStr.split("-")
            val m = parts.getOrNull(1) ?: "11"
            val y = parts.getOrNull(2) ?: "2026"
            "$m-$y"
        } catch (_: Exception) {
            "11-2026"
        }
    }

    private fun extractBaseGuardName(rawEntry: String): String {
        return rawEntry.substringBefore(" (").trim()
    }

    private data class EmployeeBillRow(
        val date: String,
        val absentOrTargetName: String,
        val reason: String,
        val otPurposeText: String,
        val fromHrs: String,
        val fromMts: String,
        val toHrs: String,
        val toMts: String,
        val extraHours: String
    )

    private data class EmployeeBillBundle(
        val employeeName: String,
        val employeeNo: String,
        val foodPageNo: String,
        val otPageNo: String,
        val dateOfAppointment: String,
        val timeOfDuty: String,
        val weeklyOff: String,
        val rows: List<EmployeeBillRow>
    )

    private fun normalizePdfDigits(input: String): String {
        val devanagariDigits = "०१२३४५६७८९"
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = devanagariDigits.indexOf(ch)
            if (idx >= 0) sb.append(('0'.code + idx).toChar()) else sb.append(ch)
        }
        return sb.toString()
    }

    private fun sortableDateKey(dateStr: String): Int {
        return try {
            val parts = normalizePdfDigits(dateStr).split("-")
            val d = parts.getOrNull(0)?.toIntOrNull() ?: 0
            val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
            val y = parts.getOrNull(2)?.toIntOrNull() ?: 0
            (y * 10000) + (m * 100) + d
        } catch (_: Exception) {
            0
        }
    }

    private fun getMarathiMonthNameOnly(dateStr: String): String {
        val monthNum = normalizePdfDigits(dateStr).split("-").getOrNull(1)?.toIntOrNull() ?: 11
        return when (monthNum) {
            1 -> "जानेवारी"
            2 -> "फेब्रुवारी"
            3 -> "मार्च"
            4 -> "एप्रिल"
            5 -> "मे"
            6 -> "जून"
            7 -> "जुलै"
            8 -> "ऑगस्ट"
            9 -> "सप्टेंबर"
            10 -> "ऑक्टोबर"
            11 -> "नोव्हेंबर"
            12 -> "डिसेंबर"
            else -> "नोव्हेंबर"
        }
    }

    private fun getYearOnly(dateStr: String): String {
        return normalizePdfDigits(dateStr).split("-").getOrNull(2)?.takeIf { it.isNotBlank() } ?: "2026"
    }

    private fun findWeeklyOffGuardForShift(
        schedule: MonthlyDutySchedule,
        shift: DutyShift,
        dayOfWeekMarathi: String
    ): String? {
        val targetDay = dayOfWeekMarathi.trim()
        return schedule.settings.firstOrNull { setting ->
            setting.defaultShift == shift && getMarathiWeekDay(setting.weeklyOffDay) == targetDay
        }?.employeeName?.let { EmployeeNameMapper.toMarathiPdfName(it) }
    }

    private fun collectEmployeeBillBundles(
        context: Context,
        sortedReports: List<DailyReport>,
        filterEmployeeName: String? = null
    ): List<EmployeeBillBundle> {
        val staffRepo = StaffRepository(context)
        val staffMembers = staffRepo.getStaffMembers()
        val sampleDate = sortedReports.firstOrNull()?.date ?: ""
        val monthKey = getMonthKey(normalizePdfDigits(sampleDate))
        val schedule = staffRepo.getMonthlySchedule(monthKey)

        val rowsByEmployee = linkedMapOf<String, MutableList<EmployeeBillRow>>()
        staffMembers.filter { it.isActive }.forEach { member ->
            val marathiName = EmployeeNameMapper.toMarathiPdfName(member.fullName)
            if (marathiName.isNotBlank() && !rowsByEmployee.containsKey(marathiName)) {
                rowsByEmployee[marathiName] = mutableListOf()
            }
        }

        sortedReports.forEach { report ->
            val shiftSpecs = listOf(
                Triple(DutyShift.FIRST, report.shift1Absent, report.shift1Ot),
                Triple(DutyShift.SECOND, report.shift2Absent, report.shift2Ot),
                Triple(DutyShift.THIRD, report.shift3Absent, report.shift3Ot)
            )

            shiftSpecs.forEach { (shiftEnum, absentRaw, otRaw) ->
                val (fromH, fromM, toH, toM) = when (shiftEnum) {
                    DutyShift.FIRST -> listOf("07", "00", "15", "00")
                    DutyShift.SECOND -> listOf("15", "00", "23", "00")
                    DutyShift.THIRD -> listOf("23", "00", "07", "00")
                    else -> listOf("07", "00", "15", "00")
                }

                val absentLines = absentRaw.split("\n").map { it.trim() }.filter { it.isNotBlank() }
                val otLines = otRaw.split("\n").map { it.trim() }.filter { it.isNotBlank() }

                otLines.forEachIndexed { idx, otLine ->
                    val otGuardBase = extractBaseGuardName(otLine)
                    if (otGuardBase.isBlank()) return@forEachIndexed

                    val matchedMember = staffMembers.firstOrNull {
                        EmployeeNameMapper.matchesSamePerson(it.fullName, otGuardBase)
                    }
                    val matchedMemberName = EmployeeNameMapper.toMarathiPdfName(matchedMember?.fullName ?: otGuardBase)

                    val isWeeklyOffOt = otLine.contains("OFF OT", ignoreCase = true)
                    val pairedAbsent = absentLines.getOrNull(idx) ?: absentLines.firstOrNull() ?: ""
                    val absentBaseRaw = extractBaseGuardName(pairedAbsent)
                    val absentBase = if (
                        absentBaseRaw.isNotBlank() &&
                        absentBaseRaw != "अतिरिक्त काम" &&
                        !absentBaseRaw.equals("OFF", ignoreCase = true)
                    ) {
                        EmployeeNameMapper.toMarathiPdfName(absentBaseRaw)
                    } else {
                        absentBaseRaw
                    }
                    val isPairedOff = pairedAbsent.contains("(OFF)", ignoreCase = true) ||
                        pairedAbsent.equals("OFF", ignoreCase = true)
                    val isPairedWeeklyOffOt = pairedAbsent.contains("Weekly OFF OT", ignoreCase = true)

                    val (targetName, reason, otPurpose) = when {
                        isPairedWeeklyOffOt -> {
                            Triple("अतिरिक्त काम", "Weekly OFF OT", "अतिरिक्त काम (Weekly OFF OT)")
                        }
                        isWeeklyOffOt || isPairedOff -> {
                            val offGuard = if (
                                absentBase.isNotBlank() &&
                                absentBase != "अतिरिक्त काम" &&
                                !absentBase.equals("OFF", ignoreCase = true)
                            ) {
                                absentBase
                            } else {
                                findWeeklyOffGuardForShift(schedule, shiftEnum, report.dayOfWeek) ?: "अतिरिक्त काम"
                            }
                            val purpose = if (offGuard == "अतिरिक्त काम") "Weekly OFF" else "$offGuard Weekly OFF"
                            Triple(offGuard, "Weekly OFF", purpose)
                        }
                        absentBase.isBlank() || absentBase == "अतिरिक्त काम" -> {
                            Triple("अतिरिक्त काम", "अतिरिक्त काम", "अतिरिक्त काम")
                        }
                        else -> {
                            Triple(absentBase, "गैरहजर", absentBase)
                        }
                    }

                    val list = rowsByEmployee.getOrPut(matchedMemberName) { mutableListOf() }
                    list.add(
                        EmployeeBillRow(
                            date = normalizePdfDigits(report.date),
                            absentOrTargetName = targetName,
                            reason = reason,
                            otPurposeText = otPurpose,
                            fromHrs = fromH,
                            fromMts = fromM,
                            toHrs = toH,
                            toMts = toM,
                            extraHours = "08"
                        )
                    )
                }
            }
        }

        fun buildBundleForEmployee(empName: String, rows: List<EmployeeBillRow>): EmployeeBillBundle {
            val canonicalMarathiName = EmployeeNameMapper.toMarathiPdfName(empName)
            val member = staffMembers.firstOrNull {
                EmployeeNameMapper.matchesSamePerson(it.fullName, empName)
            }
            val setting = schedule.settings.firstOrNull {
                EmployeeNameMapper.matchesSamePerson(it.employeeName, empName)
            }
            val empNo = member?.employeeNo?.takeIf { it.isNotBlank() }
                ?: member?.id?.takeIf { it.length <= 10 }
                ?: ""
            val timeOfDuty = when (setting?.defaultShift) {
                DutyShift.FIRST -> "07:00 ते 15:00"
                DutyShift.SECOND -> "15:00 ते 23:00"
                DutyShift.THIRD -> "23:00 ते 07:00"
                DutyShift.RELIEVER -> "रिलीव्हर"
                else -> ""
            }
            val weeklyOff = setting?.weeklyOffDay?.let { getMarathiWeekDay(it) } ?: ""

            return EmployeeBillBundle(
                employeeName = canonicalMarathiName,
                employeeNo = empNo,
                foodPageNo = setting?.foodPageNo ?: "",
                otPageNo = setting?.otPageNo ?: "",
                dateOfAppointment = member?.joiningDate ?: "",
                timeOfDuty = timeOfDuty,
                weeklyOff = weeklyOff,
                rows = rows
            )
        }

        if (!filterEmployeeName.isNullOrBlank()) {
            val matchedRows = rowsByEmployee.entries
                .filter { (empName, _) ->
                    EmployeeNameMapper.matchesSamePerson(empName, filterEmployeeName)
                }
                .flatMap { it.value }
            return listOf(buildBundleForEmployee(EmployeeNameMapper.toMarathiPdfName(filterEmployeeName), matchedRows))
        }

        val nonEmptyBundles = rowsByEmployee.entries
            .filter { it.value.isNotEmpty() }
            .map { (empName, rows) -> buildBundleForEmployee(empName, rows) }

        if (nonEmptyBundles.isNotEmpty()) return nonEmptyBundles

        val fallbackMember = staffMembers.firstOrNull { it.isActive } ?: staffMembers.firstOrNull()
        val fallbackName = EmployeeNameMapper.toMarathiPdfName(fallbackMember?.fullName ?: "")
        return listOf(buildBundleForEmployee(fallbackName, emptyList()))
    }

    private fun drawFittedCenteredText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        baselineY: Float,
        maxWidth: Float,
        baseSize: Float,
        paint: Paint
    ) {
        val originalSize = paint.textSize
        val originalAlign = paint.textAlign
        paint.textAlign = Paint.Align.CENTER
        var size = baseSize
        paint.textSize = size
        while (size > 6.5f && paint.measureText(text) > maxWidth) {
            size -= 0.4f
            paint.textSize = size
        }
        canvas.drawText(text, centerX, baselineY, paint)
        paint.textSize = originalSize
        paint.textAlign = originalAlign
    }

    private fun drawOfficialAllowanceHeader(
        canvas: Canvas,
        tiroFont: Typeface,
        tiroBoldFont: Typeface,
        bundle: EmployeeBillBundle,
        pageLabelTitle: String,
        pageNumberText: String,
        sectionTitle: String,
        marathiMonth: String,
        yearStr: String,
        includeFromAccountsLine: Boolean,
        pageWidth: Float = 842f
    ): Float {
        val margin = 28f
        val contentWidth = pageWidth - (margin * 2f)
        val rightMargin = pageWidth - margin
        val centerX = pageWidth / 2f

        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
        }

        // Top-left form code
        textPaint.typeface = tiroFont
        textPaint.textSize = 7.8f
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("P4/M.U.P.-J.R.O./201-5000 x 2pp -12-16.", margin, 25f, textPaint)

        // Top-center University header
        textPaint.typeface = tiroBoldFont
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 14.5f
        canvas.drawText("UNIVERSITY OF MUMBAI", centerX, 27f, textPaint)
        textPaint.textSize = 11f
        canvas.drawText("VIGILANCE AND DISASTER MANAGEMENT CELL", centerX, 43f, textPaint)

        // Top-right employee metadata block (12f with safe auto-fit so labels/values never collide)
        val labelX = if (pageWidth > 900f) pageWidth - 285f else pageWidth - 266f
        val valueX = if (pageWidth > 900f) pageWidth - 130f else pageWidth - 118f
        val labelMaxWidth = (valueX - labelX) - 6f
        val valueMaxWidth = rightMargin - valueX
        var metaY = 20f
        val metaStep = 13.5f
        textPaint.typeface = tiroFont
        textPaint.textSize = 12f
        textPaint.textAlign = Paint.Align.LEFT

        fun drawFittedMetaText(text: String, x: Float, baselineY: Float, maxWidth: Float) {
            var size = 12f
            textPaint.textSize = size
            while (size > 8f && textPaint.measureText(text) > maxWidth) {
                size -= 0.4f
                textPaint.textSize = size
            }
            canvas.drawText(text, x, baselineY, textPaint)
            textPaint.textSize = 12f
        }

        val metaRows = mutableListOf(
            "Employee No." to bundle.employeeNo,
            pageLabelTitle to pageNumberText,
            "Date Of Appointment" to bundle.dateOfAppointment,
            "Time Of Duty" to bundle.timeOfDuty,
            "Weekly Off" to bundle.weeklyOff
        )
        metaRows.forEach { (lbl, value) ->
            drawFittedMetaText(lbl, labelX, metaY, labelMaxWidth)
            drawFittedMetaText(if (value.isNotBlank()) ": $value" else ":", valueX, metaY, valueMaxWidth)
            metaY += metaStep
        }
        if (includeFromAccountsLine) {
            drawFittedMetaText("From : Accounts Gr. II", labelX, metaY, rightMargin - labelX)
        }

        // Section Title (Food Allowance / OVER TIME ALLOWANCE)
        val sectionY = 104f
        textPaint.typeface = tiroBoldFont
        textPaint.textSize = 13f
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(sectionTitle, margin, sectionY, textPaint)

        // Info Row: Name of the Person | Designation | Month | Year
        val infoY = sectionY + 21f
        textPaint.textSize = 12.5f
        canvas.drawText("Name of the Person : ${bundle.employeeName}", margin, infoY, textPaint)
        canvas.drawText("Designation : सुरक्षारक्षक", margin + (contentWidth * 0.374f), infoY, textPaint)
        canvas.drawText("Month : $marathiMonth", margin + (contentWidth * 0.705f), infoY, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Year : $yearStr", rightMargin, infoY, textPaint)

        return infoY + 14f
    }

    fun createOtAllowancePdf(
        context: Context,
        reports: List<DailyReport>,
        otRate: Double,
        employeeName: String? = null,
        fileTag: String? = null,
        showSummaryForAll: Boolean = true
    ): File {
        if (employeeName.isNullOrBlank() && showSummaryForAll) {
            return createConsolidatedMonthlyOtSummaryPdf(context, reports, otRate, fileTag)
        }

        val pdfDocument = PdfDocument()
        val sortedReports = reports.sortedBy { sortableDateKey(it.date) }
        val tiroFont = getTiroRegularFont(context)
        val tiroBoldFont = Typeface.create(tiroFont, Typeface.BOLD)

        val monthGroups = if (sortedReports.isEmpty()) {
            listOf(emptyList())
        } else {
            sortedReports.groupBy { getMonthKey(normalizePdfDigits(it.date)) }.values.toList()
        }
        val dateRateOverrides = AllowanceRateStore.getOverridesByDateMap(context)

        // Legal (LGL) Landscape: 14" x 8.5" = 1008 x 612 pt
        val pageWidth = 1008
        val pageHeight = 612
        val margin = 28f
        val contentWidth = pageWidth - (margin * 2f) // 952f
        val rightMargin = margin + contentWidth

        val strokePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
            color = Color.BLACK
        }
        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
        }

        // Column widths summing to 952f
        val wDate = 74f
        val wPurpose = 215f
        val wFromH = 33f
        val wFromM = 33f
        val wToH = 33f
        val wToM = 33f
        val wHours = 48f
        val wRate = 44f
        val wAmount = 54f
        val wSigHead = 115f
        val wSigClerk = 115f
        val wSigCounter = contentWidth - (wDate + wPurpose + wFromH + wFromM + wToH + wToM + wHours + wRate + wAmount + wSigHead + wSigClerk) // 155f

        val xDate = margin
        val xPurpose = xDate + wDate
        val xFromH = xPurpose + wPurpose
        val xFromM = xFromH + wFromH
        val xToH = xFromM + wFromM
        val xToM = xToH + wToH
        val xHours = xToM + wToM
        val xRate = xHours + wHours
        val xAmount = xRate + wRate
        val xSigHead = xAmount + wAmount
        val xSigClerk = xSigHead + wSigHead
        val xSigCounter = xSigClerk + wSigClerk

        val rowsPerPage = 15
        var globalPageNum = 0

        monthGroups.forEach { monthReports ->
            val monthSampleDate = monthReports.firstOrNull()?.date ?: ""
            val marathiMonth = getMarathiMonthNameOnly(monthSampleDate)
            val yearStr = getYearOnly(monthSampleDate)
            val bundles = collectEmployeeBillBundles(context, monthReports, employeeName)

            bundles.forEach { bundle ->
            val chunks = if (bundle.rows.isEmpty()) listOf(emptyList()) else bundle.rows.chunked(rowsPerPage)
            chunks.forEachIndexed { chunkIdx, pageRows ->
                globalPageNum++
                val isLastPageForEmployee = (chunkIdx == chunks.lastIndex)
                val page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, globalPageNum).create())
                val canvas = page.canvas

                val otPageText = bundle.otPageNo.ifBlank { "$globalPageNum" }

                val tableTop = drawOfficialAllowanceHeader(
                    canvas = canvas,
                    tiroFont = tiroFont,
                    tiroBoldFont = tiroBoldFont,
                    bundle = bundle,
                    pageLabelTitle = "OT Allowance Page No.",
                    pageNumberText = otPageText,
                    sectionTitle = "OVER TIME ALLOWANCE",
                    marathiMonth = marathiMonth,
                    yearStr = yearStr,
                    includeFromAccountsLine = true,
                    pageWidth = pageWidth.toFloat()
                )

                val hTop = 21f
                val hBot = 24f
                val totalHeaderH = hTop + hBot
                val rowH = 22f
                val totalTableH = totalHeaderH + (rowsPerPage * rowH)
                val tableBottom = tableTop + totalTableH

                // Outer border & horizontal header lines
                canvas.drawRect(margin, tableTop, rightMargin, tableBottom, strokePaint)
                canvas.drawLine(margin, tableTop + totalHeaderH, rightMargin, tableTop + totalHeaderH, strokePaint)
                // Sub-header line spanning the From and To columns
                canvas.drawLine(xFromH, tableTop + hTop, xHours, tableTop + hTop, strokePaint)

                // Full-height vertical column borders
                listOf(xPurpose, xFromH, xToH, xHours, xRate, xAmount, xSigHead, xSigClerk, xSigCounter).forEach { x ->
                    canvas.drawLine(x, tableTop, x, tableBottom, strokePaint)
                }
                // Sub-column vertical lines (Hrs | Mts) starting at tableTop + hTop
                canvas.drawLine(xFromM, tableTop + hTop, xFromM, tableBottom, strokePaint)
                canvas.drawLine(xToM, tableTop + hTop, xToM, tableBottom, strokePaint)

                // Header Labels (12f Bold, auto-fitted safely inside column bounds)
                textPaint.typeface = tiroBoldFont
                textPaint.textSize = 12f
                textPaint.textAlign = Paint.Align.CENTER

                val midSingleHeaderY = tableTop + (totalHeaderH / 2f) + 4f
                drawFittedCenteredText(canvas, "Date", xDate + wDate / 2f, midSingleHeaderY, wDate - 6f, 12f, textPaint)
                drawFittedCenteredText(canvas, "Purpose for putting in over-time", xPurpose + wPurpose / 2f, midSingleHeaderY, wPurpose - 8f, 12f, textPaint)

                // From / To top labels
                drawFittedCenteredText(canvas, "From", xFromH + (wFromH + wFromM) / 2f, tableTop + 15f, wFromH + wFromM - 6f, 12f, textPaint)
                drawFittedCenteredText(canvas, "To", xToH + (wToH + wToM) / 2f, tableTop + 15f, wToH + wToM - 6f, 12f, textPaint)
                // Hrs / Mts sub-labels
                val subHeaderY = tableTop + hTop + 16f
                drawFittedCenteredText(canvas, "Hrs.", xFromH + wFromH / 2f, subHeaderY, wFromH - 4f, 12f, textPaint)
                drawFittedCenteredText(canvas, "Mts.", xFromM + wFromM / 2f, subHeaderY, wFromM - 4f, 12f, textPaint)
                drawFittedCenteredText(canvas, "Hrs.", xToH + wToH / 2f, subHeaderY, wToH - 4f, 12f, textPaint)
                drawFittedCenteredText(canvas, "Mts.", xToM + wToM / 2f, subHeaderY, wToM - 4f, 12f, textPaint)

                // Multi-line headers
                val l1 = tableTop + 14f
                val l2 = tableTop + 27.5f
                val l3 = tableTop + 41f

                drawFittedCenteredText(canvas, "No. of", xHours + wHours / 2f, l1, wHours - 4f, 12f, textPaint)
                drawFittedCenteredText(canvas, "Extra", xHours + wHours / 2f, l2, wHours - 4f, 12f, textPaint)
                drawFittedCenteredText(canvas, "Hours", xHours + wHours / 2f, l3, wHours - 4f, 12f, textPaint)

                drawFittedCenteredText(canvas, "Rate", xRate + wRate / 2f, midSingleHeaderY, wRate - 4f, 12f, textPaint)
                drawFittedCenteredText(canvas, "Amount", xAmount + wAmount / 2f, midSingleHeaderY, wAmount - 6f, 12f, textPaint)

                drawFittedCenteredText(canvas, "Signature of the", xSigHead + wSigHead / 2f, l1, wSigHead - 6f, 12f, textPaint)
                drawFittedCenteredText(canvas, "Head-", xSigHead + wSigHead / 2f, l2, wSigHead - 6f, 12f, textPaint)
                drawFittedCenteredText(canvas, "Watchman", xSigHead + wSigHead / 2f, l3, wSigHead - 6f, 12f, textPaint)

                drawFittedCenteredText(canvas, "Signature of", xSigClerk + wSigClerk / 2f, l1, wSigClerk - 6f, 12f, textPaint)
                drawFittedCenteredText(canvas, "the Office", xSigClerk + wSigClerk / 2f, l2, wSigClerk - 6f, 12f, textPaint)
                drawFittedCenteredText(canvas, "Clerk", xSigClerk + wSigClerk / 2f, l3, wSigClerk - 6f, 12f, textPaint)

                drawFittedCenteredText(canvas, "Counter Signature of the", xSigCounter + wSigCounter / 2f, l1, wSigCounter - 6f, 12f, textPaint)
                drawFittedCenteredText(canvas, "Head of Department /", xSigCounter + wSigCounter / 2f, l2, wSigCounter - 6f, 12f, textPaint)
                drawFittedCenteredText(canvas, "Section", xSigCounter + wSigCounter / 2f, l3, wSigCounter - 6f, 12f, textPaint)

                // Always draw 15 bordered rows (filled rows + blank rows)
                textPaint.typeface = tiroFont
                var curY = tableTop + totalHeaderH
                for (rowIdx in 0 until rowsPerPage) {
                    val row = pageRows.getOrNull(rowIdx)
                    if (row != null) {
                        val textY = curY + 15.0f
                        textPaint.textSize = 12f
                        textPaint.textAlign = Paint.Align.CENTER

                        drawFittedCenteredText(
                            canvas = canvas,
                            text = row.date,
                            centerX = xDate + wDate / 2f,
                            baselineY = textY,
                            maxWidth = wDate - 6f,
                            baseSize = 12f,
                            paint = textPaint
                        )
                        drawFittedCenteredText(
                            canvas = canvas,
                            text = row.otPurposeText,
                            centerX = xPurpose + wPurpose / 2f,
                            baselineY = textY,
                            maxWidth = wPurpose - 8f,
                            baseSize = 12f,
                            paint = textPaint
                        )
                        canvas.drawText(row.fromHrs, xFromH + wFromH / 2f, textY, textPaint)
                        canvas.drawText(row.fromMts, xFromM + wFromM / 2f, textY, textPaint)
                        canvas.drawText(row.toHrs, xToH + wToH / 2f, textY, textPaint)
                        canvas.drawText(row.toMts, xToM + wToM / 2f, textY, textPaint)
                        canvas.drawText(row.extraHours, xHours + wHours / 2f, textY, textPaint)
                        val rowOtRate = AllowanceRateStore.resolveOtRate(row.date, bundle.employeeName, otRate, dateRateOverrides)
                        val rowHourlyRate = rowOtRate / 8.0
                        val rowHourlyRateStr = if (rowHourlyRate % 1.0 == 0.0) {
                            "₹${rowHourlyRate.toInt()}"
                        } else {
                            "₹${String.format(Locale.US, "%.1f", rowHourlyRate)}"
                        }
                        val rowAmtStr = if (rowOtRate % 1.0 == 0.0) {
                            "₹${rowOtRate.toInt()}"
                        } else {
                            "₹${String.format(Locale.US, "%.1f", rowOtRate)}"
                        }
                        drawFittedCenteredText(
                            canvas = canvas,
                            text = rowHourlyRateStr,
                            centerX = xRate + wRate / 2f,
                            baselineY = textY,
                            maxWidth = wRate - 4f,
                            baseSize = 12f,
                            paint = textPaint
                        )
                        drawFittedCenteredText(
                            canvas = canvas,
                            text = rowAmtStr,
                            centerX = xAmount + wAmount / 2f,
                            baselineY = textY,
                            maxWidth = wAmount - 6f,
                            baseSize = 12f,
                            paint = textPaint
                        )
                    }

                    curY += rowH
                    if (rowIdx < rowsPerPage - 1) {
                        canvas.drawLine(margin, curY, rightMargin, curY, strokePaint)
                    }
                }

                if (isLastPageForEmployee) {
                    val totalDuties = bundle.rows.size
                    val totalHours = totalDuties * 8
                    val totalAmount = bundle.rows.sumOf {
                        AllowanceRateStore.resolveOtRate(it.date, bundle.employeeName, otRate, dateRateOverrides)
                    }.roundToInt()
                    val summaryLine = "एकूण तास = $totalHours  |  एकूण रक्कम = ₹${formatInrNumber(totalAmount)} (${numberToMarathiRupeesWords(totalAmount)})"

                    textPaint.typeface = tiroBoldFont
                    drawFittedCenteredText(
                        canvas = canvas,
                        text = summaryLine,
                        centerX = 400f,
                        baselineY = tableBottom + 21f,
                        maxWidth = 740f,
                        baseSize = 12f,
                        paint = textPaint
                    )
                }

                // Bottom-Right Declaration & Claimant Signature (shown on every page)
                val sigCenterX = rightMargin - 95f
                val declBaseY = tableBottom + 16f
                textPaint.typeface = tiroFont
                textPaint.textSize = 8.2f
                textPaint.textAlign = Paint.Align.CENTER
                canvas.drawText("\"I hereby declare that i was neither on leave not have", sigCenterX, declBaseY, textPaint)
                canvas.drawText("I availed of optinal holiday(s) on the days on which", sigCenterX, declBaseY + 10.5f, textPaint)
                canvas.drawText("overtime is claimedsd in this bill \"", sigCenterX, declBaseY + 21f, textPaint)

                val sigLineY = maxOf(declBaseY + 46f, 572f).coerceAtMost(584f)
                strokePaint.strokeWidth = 1.0f
                canvas.drawLine(sigCenterX - 72f, sigLineY, sigCenterX + 72f, sigLineY, strokePaint)
                strokePaint.strokeWidth = 0.9f
                textPaint.typeface = tiroBoldFont
                textPaint.textSize = 9.5f
                canvas.drawText("Signature of the claimant", sigCenterX, sigLineY + 13f, textPaint)

                pdfDocument.finishPage(page)
            }
        }
        }

        val dir = File(context.cacheDir, "reports_pdf")
        if (!dir.exists()) dir.mkdirs()
        val firstSampleDate = sortedReports.firstOrNull()?.date ?: ""
        val empSuffix = buildEmployeeFileSuffix(employeeName)
        val tagSuffix = if (!fileTag.isNullOrBlank()) "_${fileTag.trim()}" else ""
        val filePrefix = if (monthGroups.size > 1) {
            getYearOnly(firstSampleDate)
        } else {
            formatEnglishMonthYear(getMonthYearTitle(firstSampleDate))
        }
        val file = File(dir, "${filePrefix}${empSuffix}${tagSuffix}_OT_Allowance.pdf")
        FileOutputStream(file).use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    fun createFoodAllowancePdf(
        context: Context,
        reports: List<DailyReport>,
        foodRate: Double,
        employeeName: String? = null,
        fileTag: String? = null,
        showSummaryForAll: Boolean = true
    ): File {
        if (employeeName.isNullOrBlank() && showSummaryForAll) {
            return createConsolidatedMonthlyFoodSummaryPdf(context, reports, foodRate, fileTag)
        }

        val pdfDocument = PdfDocument()
        val sortedReports = reports.sortedBy { sortableDateKey(it.date) }
        val tiroFont = getTiroRegularFont(context)
        val tiroBoldFont = Typeface.create(tiroFont, Typeface.BOLD)

        val monthGroups = if (sortedReports.isEmpty()) {
            listOf(emptyList())
        } else {
            sortedReports.groupBy { getMonthKey(normalizePdfDigits(it.date)) }.values.toList()
        }
        val dateRateOverrides = AllowanceRateStore.getOverridesByDateMap(context)

        val pageWidth = 842
        val pageHeight = 595
        val margin = 28f
        val contentWidth = pageWidth - (margin * 2f) // 786f
        val rightMargin = margin + contentWidth
        val centerX = pageWidth / 2f

        val strokePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
            color = Color.BLACK
        }
        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
        }

        // Column widths summing to 786f
        val wDate = 90f
        val wName = 210f
        val wShiftFrom = 62f
        val wShiftTo = 62f
        val wHours = 82f
        val wReason = 195f
        val wAmount = contentWidth - (wDate + wName + wShiftFrom + wShiftTo + wHours + wReason) // 85f

        val xDate = margin
        val xName = xDate + wDate
        val xShiftFrom = xName + wName
        val xShiftTo = xShiftFrom + wShiftFrom
        val xHours = xShiftTo + wShiftTo
        val xReason = xHours + wHours
        val xAmount = xReason + wReason

        val rowsPerPage = 15
        var globalPageNum = 0

        monthGroups.forEach { monthReports ->
            val monthSampleDate = monthReports.firstOrNull()?.date ?: ""
            val marathiMonth = getMarathiMonthNameOnly(monthSampleDate)
            val yearStr = getYearOnly(monthSampleDate)
            val bundles = collectEmployeeBillBundles(context, monthReports, employeeName)

            bundles.forEach { bundle ->
            val chunks = if (bundle.rows.isEmpty()) listOf(emptyList()) else bundle.rows.chunked(rowsPerPage)
            chunks.forEachIndexed { chunkIdx, pageRows ->
                globalPageNum++
                val isLastPageForEmployee = (chunkIdx == chunks.lastIndex)
                val page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, globalPageNum).create())
                val canvas = page.canvas

                val foodPageText = bundle.foodPageNo.ifBlank { "$globalPageNum" }

                val tableTop = drawOfficialAllowanceHeader(
                    canvas = canvas,
                    tiroFont = tiroFont,
                    tiroBoldFont = tiroBoldFont,
                    bundle = bundle,
                    pageLabelTitle = "Food Allowance Page No.",
                    pageNumberText = foodPageText,
                    sectionTitle = "Food Allowance",
                    marathiMonth = marathiMonth,
                    yearStr = yearStr,
                    includeFromAccountsLine = false
                )

                val hTop = 22f
                val hBot = 22f
                val totalHeaderH = hTop + hBot
                val rowH = 21f
                val totalTableH = totalHeaderH + (rowsPerPage * rowH)
                val tableBottom = tableTop + totalTableH

                // Outer border & horizontal header lines
                canvas.drawRect(margin, tableTop, rightMargin, tableBottom, strokePaint)
                canvas.drawLine(margin, tableTop + totalHeaderH, rightMargin, tableTop + totalHeaderH, strokePaint)
                // Sub-header line under Shift
                canvas.drawLine(xShiftFrom, tableTop + hTop, xHours, tableTop + hTop, strokePaint)

                // Full-height column borders
                listOf(xName, xShiftFrom, xHours, xReason, xAmount).forEach { x ->
                    canvas.drawLine(x, tableTop, x, tableBottom, strokePaint)
                }
                // Sub-column line (From | To)
                canvas.drawLine(xShiftTo, tableTop + hTop, xShiftTo, tableBottom, strokePaint)

                // Headers (12f Bold, auto-fitted safely inside column bounds)
                textPaint.typeface = tiroBoldFont
                textPaint.textSize = 12f
                textPaint.textAlign = Paint.Align.CENTER

                val midSingleHeaderY = tableTop + (totalHeaderH / 2f) + 4f
                drawFittedCenteredText(canvas, "Date", xDate + wDate / 2f, midSingleHeaderY, wDate - 6f, 12f, textPaint)
                drawFittedCenteredText(canvas, "Name", xName + wName / 2f, midSingleHeaderY, wName - 8f, 12f, textPaint)

                drawFittedCenteredText(canvas, "Shift", xShiftFrom + (wShiftFrom + wShiftTo) / 2f, tableTop + 15.5f, wShiftFrom + wShiftTo - 6f, 12f, textPaint)
                val subHeaderY = tableTop + hTop + 15.5f
                drawFittedCenteredText(canvas, "From", xShiftFrom + wShiftFrom / 2f, subHeaderY, wShiftFrom - 6f, 12f, textPaint)
                drawFittedCenteredText(canvas, "To", xShiftTo + wShiftTo / 2f, subHeaderY, wShiftTo - 6f, 12f, textPaint)

                drawFittedCenteredText(canvas, "Overtime", xHours + wHours / 2f, tableTop + 16.5f, wHours - 6f, 12f, textPaint)
                drawFittedCenteredText(canvas, "Duty Hours", xHours + wHours / 2f, tableTop + 32.5f, wHours - 6f, 12f, textPaint)

                drawFittedCenteredText(canvas, "Extra Duty / whether", xReason + wReason / 2f, tableTop + 16.5f, wReason - 8f, 12f, textPaint)
                drawFittedCenteredText(canvas, "extra shift reason", xReason + wReason / 2f, tableTop + 32.5f, wReason - 8f, 12f, textPaint)

                drawFittedCenteredText(canvas, "Amount", xAmount + wAmount / 2f, midSingleHeaderY, wAmount - 6f, 12f, textPaint)

                // Always draw 15 bordered rows (filled rows + blank rows)
                textPaint.typeface = tiroFont
                var curY = tableTop + totalHeaderH
                for (rowIdx in 0 until rowsPerPage) {
                    val row = pageRows.getOrNull(rowIdx)
                    if (row != null) {
                        val textY = curY + 14.5f
                        textPaint.textSize = 12f
                        textPaint.textAlign = Paint.Align.CENTER

                        drawFittedCenteredText(
                            canvas = canvas,
                            text = row.date,
                            centerX = xDate + wDate / 2f,
                            baselineY = textY,
                            maxWidth = wDate - 6f,
                            baseSize = 12f,
                            paint = textPaint
                        )
                        drawFittedCenteredText(
                            canvas = canvas,
                            text = row.absentOrTargetName,
                            centerX = xName + wName / 2f,
                            baselineY = textY,
                            maxWidth = wName - 10f,
                            baseSize = 12f,
                            paint = textPaint
                        )
                        canvas.drawText("${row.fromHrs}:${row.fromMts}", xShiftFrom + wShiftFrom / 2f, textY, textPaint)
                        canvas.drawText("${row.toHrs}:${row.toMts}", xShiftTo + wShiftTo / 2f, textY, textPaint)
                        canvas.drawText(row.extraHours, xHours + wHours / 2f, textY, textPaint)
                        drawFittedCenteredText(
                            canvas = canvas,
                            text = row.reason,
                            centerX = xReason + wReason / 2f,
                            baselineY = textY,
                            maxWidth = wReason - 10f,
                            baseSize = 12f,
                            paint = textPaint
                        )
                        val rowFoodRate = AllowanceRateStore.resolveFoodRate(row.date, bundle.employeeName, foodRate, dateRateOverrides)
                        val rowFoodAmtStr = if (rowFoodRate % 1.0 == 0.0) {
                            "₹${rowFoodRate.toInt()}"
                        } else {
                            "₹${String.format(Locale.US, "%.1f", rowFoodRate)}"
                        }
                        drawFittedCenteredText(
                            canvas = canvas,
                            text = rowFoodAmtStr,
                            centerX = xAmount + wAmount / 2f,
                            baselineY = textY,
                            maxWidth = wAmount - 6f,
                            baseSize = 12f,
                            paint = textPaint
                        )
                    }

                    curY += rowH
                    if (rowIdx < rowsPerPage - 1) {
                        canvas.drawLine(margin, curY, rightMargin, curY, strokePaint)
                    }
                }

                if (isLastPageForEmployee) {
                    val totalDuties = bundle.rows.size
                    val totalHours = totalDuties * 8
                    val totalAmount = bundle.rows.sumOf {
                        AllowanceRateStore.resolveFoodRate(it.date, bundle.employeeName, foodRate, dateRateOverrides)
                    }.roundToInt()
                    val summaryLine = "एकूण तास = $totalHours  |  एकूण रक्कम = ₹${formatInrNumber(totalAmount)} (${numberToMarathiRupeesWords(totalAmount)})"

                    textPaint.typeface = tiroBoldFont
                    drawFittedCenteredText(
                        canvas = canvas,
                        text = summaryLine,
                        centerX = centerX,
                        baselineY = tableBottom + 19f,
                        maxWidth = contentWidth - 24f,
                        baseSize = 12f,
                        paint = textPaint
                    )
                }

                // Bottom Footer: Assistant Security Officer (Center) + Signature of the claimant (Right) (shown on every page)
                val sigLineY = 553f
                val sigLabelY = 566f
                textPaint.typeface = tiroBoldFont
                textPaint.textSize = 10f
                textPaint.textAlign = Paint.Align.CENTER
                canvas.drawText("Assistant Security Officer", centerX, sigLabelY, textPaint)

                strokePaint.strokeWidth = 1.1f
                canvas.drawLine(635f, sigLineY, 795f, sigLineY, strokePaint)
                strokePaint.strokeWidth = 0.9f
                canvas.drawText("Signature of the claimant", 715f, sigLabelY, textPaint)

                pdfDocument.finishPage(page)
            }
        }
        }

        val dir = File(context.cacheDir, "reports_pdf")
        if (!dir.exists()) dir.mkdirs()
        val firstSampleDate = sortedReports.firstOrNull()?.date ?: ""
        val empSuffix = buildEmployeeFileSuffix(employeeName)
        val tagSuffix = if (!fileTag.isNullOrBlank()) "_${fileTag.trim()}" else ""
        val filePrefix = if (monthGroups.size > 1) {
            getYearOnly(firstSampleDate)
        } else {
            formatEnglishMonthYear(getMonthYearTitle(firstSampleDate))
        }
        val file = File(dir, "${filePrefix}${empSuffix}${tagSuffix}_Food_Allowance.pdf")
        FileOutputStream(file).use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    data class YearlyMonthAllowanceRow(
        val srNo: Int,
        val monthKey: String,
        val monthLabel: String,
        val otAmount: Int,
        val isOtPaid: Boolean,
        val otPaidDate: String?,
        val foodAmount: Int,
        val isFoodPaid: Boolean,
        val foodPaidDate: String?
    ) {
        val hasOtAmount: Boolean get() = otAmount > 0
        val hasFoodAmount: Boolean get() = foodAmount > 0
        val isMonthGreen: Boolean get() = (hasOtAmount && isOtPaid) || (hasFoodAmount && isFoodPaid)
        val hasAnyUnpaid: Boolean get() = (hasOtAmount && !isOtPaid) || (hasFoodAmount && !isFoodPaid)
        val isCurrentMonth: Boolean
            get() = monthKey == LocalDate.now().format(DateTimeFormatter.ofPattern("MM-yyyy"))
        val isCompletelyPaid: Boolean
            get() = (hasOtAmount || hasFoodAmount) &&
                (!hasOtAmount || isOtPaid) &&
                (!hasFoodAmount || isFoodPaid)
    }

    data class EmployeeYearlyPaidSummary(
        val employeeRawName: String,
        val employeeDisplayName: String,
        val displayNameUpper: String,
        val year: Int,
        val rows: List<YearlyMonthAllowanceRow>,
        val unpaidOtTotal: Int,
        val unpaidFoodTotal: Int,
        val unpaidGrandTotal: Int,
        val paidOtTotal: Int,
        val paidFoodTotal: Int,
        val paidGrandTotal: Int,
        val yearlyOtTotal: Int,
        val yearlyFoodTotal: Int,
        val yearlyGrandTotal: Int,
        val activeMonthsCount: Int,
        val fullyPaidMonthsCount: Int
    )

    fun formatEmployeeRegisterName(rawName: String): String {
        val english = EmployeeNameMapper.toEnglishDisplayName(rawName).trim()
        val stripped = english
            .replace(Regex("^(mr\\.?|mrs\\.?|ms\\.?|shri\\.?|smt\\.?)\\s+", RegexOption.IGNORE_CASE), "")
            .trim()
        return (if (stripped.isNotBlank()) stripped else english).uppercase(Locale.ENGLISH)
    }

    fun formatPaidDateForRegister(rawDate: String?): String {
        val clean = normalizePdfDigits(rawDate.orEmpty()).trim()
        if (clean.isBlank()) return ""
        val outputFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH)
        val candidatePatterns = listOf(
            "dd/MM/yyyy",
            "d/M/yyyy",
            "dd-MM-yyyy",
            "d-M-yyyy",
            "yyyy-MM-dd",
            "dd MMM yyyy",
            "d MMM yyyy",
            "dd MMMM yyyy",
            "d MMMM yyyy"
        )
        for (pattern in candidatePatterns) {
            try {
                val parsed = LocalDate.parse(clean, DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))
                return parsed.format(outputFmt)
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return clean
    }

    fun buildYearlyPaidSummaries(
        context: Context,
        reports: List<DailyReport>,
        year: Int,
        otRate: Double,
        foodRate: Double,
        employeeNameFilter: String? = null
    ): List<EmployeeYearlyPaidSummary> {
        val staffRepo = StaffRepository(context)
        val allStaffMembers = staffRepo.getStaffMembers()
        val paidPrefs = context.getSharedPreferences(AllowancePaidStore.PREFS_NAME, Context.MODE_PRIVATE)
        val dateRateOverrides = AllowanceRateStore.getOverridesByDateMap(context)

        val yearReports = reports.filter { report ->
            normalizePdfDigits(report.date).split("-").getOrNull(2)?.toIntOrNull() == year
        }

        val targetEmployees: List<String> = if (!employeeNameFilter.isNullOrBlank()) {
            listOf(employeeNameFilter.trim())
        } else {
            val list = allStaffMembers
                .filter { it.isActive }
                .map { it.fullName }
                .toMutableList()
            yearReports.forEach { report ->
                listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).forEach { raw ->
                    raw.split("\n").map { it.trim() }.filter { it.isNotBlank() }.forEach { entry ->
                        val base = extractBaseGuardName(entry)
                        if (base.isNotBlank() && list.none { EmployeeNameMapper.matchesSamePerson(it, base) }) {
                            list.add(base)
                        }
                    }
                }
            }
            list.ifEmpty {
                allStaffMembers.firstOrNull()?.fullName?.let { listOf(it) }
                    ?: listOf("Mr. Sachin Ramesh Nar")
            }
        }

        val reportsByMonth = yearReports.groupBy { getMonthKey(normalizePdfDigits(it.date)) }
        val shortMonthNames = arrayOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )

        return targetEmployees.map { empRawName ->
            val matchedMember = allStaffMembers.firstOrNull {
                EmployeeNameMapper.matchesSamePerson(it.fullName, empRawName)
            }
            val canonicalName = matchedMember?.fullName ?: empRawName
            val displayName = EmployeeNameMapper.toEnglishDisplayName(canonicalName)
            val displayNameUpper = formatEmployeeRegisterName(canonicalName)

            var unpaidOt = 0
            var unpaidFood = 0
            var paidOt = 0
            var paidFood = 0
            var yearlyOt = 0
            var yearlyFood = 0
            var activeMonths = 0
            var fullyPaidMonths = 0

            val monthRows = (1..12).map { monthNum ->
                val monthKey = String.format(Locale.US, "%02d-%04d", monthNum, year)
                val mReports = reportsByMonth[monthKey].orEmpty()
                var mOtDouble = 0.0
                var mFoodDouble = 0.0
                mReports.forEach { report ->
                    val dayCount = listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).sumOf { raw ->
                        raw.split("\n")
                            .map { it.trim() }
                            .count { entry ->
                                entry.isNotBlank() && EmployeeNameMapper.matchesRawEntry(entry, canonicalName)
                            }
                    }
                    if (dayCount > 0) {
                        val dOt = AllowanceRateStore.resolveOtRate(report.date, canonicalName, otRate, dateRateOverrides)
                        val dFood = AllowanceRateStore.resolveFoodRate(report.date, canonicalName, foodRate, dateRateOverrides)
                        mOtDouble += dayCount * dOt
                        mFoodDouble += dayCount * dFood
                    }
                }
                val mOtAmt = mOtDouble.roundToInt()
                val mFoodAmt = mFoodDouble.roundToInt()
                val (isOtPaid, rawOtPaidDate) = AllowancePaidStore.readAllowancePaidState(
                    prefs = paidPrefs,
                    isFood = false,
                    monthKey = monthKey,
                    employeeName = canonicalName
                )
                val (isFoodPaid, rawFoodPaidDate) = AllowancePaidStore.readAllowancePaidState(
                    prefs = paidPrefs,
                    isFood = true,
                    monthKey = monthKey,
                    employeeName = canonicalName
                )

                val otPaidDateFormatted = if (isOtPaid) formatPaidDateForRegister(rawOtPaidDate) else null
                val foodPaidDateFormatted = if (isFoodPaid) formatPaidDateForRegister(rawFoodPaidDate) else null

                yearlyOt += mOtAmt
                yearlyFood += mFoodAmt
                if (mOtAmt > 0) {
                    if (isOtPaid) paidOt += mOtAmt else unpaidOt += mOtAmt
                }
                if (mFoodAmt > 0) {
                    if (isFoodPaid) paidFood += mFoodAmt else unpaidFood += mFoodAmt
                }

                val row = YearlyMonthAllowanceRow(
                    srNo = monthNum,
                    monthKey = monthKey,
                    monthLabel = "${shortMonthNames[monthNum - 1]} $year",
                    otAmount = mOtAmt,
                    isOtPaid = isOtPaid,
                    otPaidDate = otPaidDateFormatted,
                    foodAmount = mFoodAmt,
                    isFoodPaid = isFoodPaid,
                    foodPaidDate = foodPaidDateFormatted
                )
                if (row.hasOtAmount || row.hasFoodAmount) {
                    activeMonths++
                    if (row.isCompletelyPaid) fullyPaidMonths++
                }
                row
            }

            EmployeeYearlyPaidSummary(
                employeeRawName = canonicalName,
                employeeDisplayName = displayName,
                displayNameUpper = displayNameUpper,
                year = year,
                rows = monthRows,
                unpaidOtTotal = unpaidOt,
                unpaidFoodTotal = unpaidFood,
                unpaidGrandTotal = unpaidOt + unpaidFood,
                paidOtTotal = paidOt,
                paidFoodTotal = paidFood,
                paidGrandTotal = paidOt + paidFood,
                yearlyOtTotal = yearlyOt,
                yearlyFoodTotal = yearlyFood,
                yearlyGrandTotal = yearlyOt + yearlyFood,
                activeMonthsCount = activeMonths,
                fullyPaidMonthsCount = fullyPaidMonths
            )
        }
    }

    private fun containsDevanagari(text: String): Boolean {
        return text.any { it in '\u0900'..'\u097F' }
    }

    fun createYearlyAllowancePaidUnpaidPdf(
        context: Context,
        reports: List<DailyReport>,
        year: Int,
        otRate: Double,
        foodRate: Double,
        employeeNameFilter: String? = null
    ): File {
        val summaries = buildYearlyPaidSummaries(
            context = context,
            reports = reports,
            year = year,
            otRate = otRate,
            foodRate = foodRate,
            employeeNameFilter = employeeNameFilter
        )

        val pdfDocument = PdfDocument()
        val serifFont = getTimesNewRomanSerifFont(context)
        val serifBoldFont = Typeface.create(serifFont, Typeface.BOLD)
        val tiroFont = getTiroRegularFont(context)
        val tiroBoldFont = Typeface.create(tiroFont, Typeface.BOLD)

        val pageWidth = 595
        val pageHeight = 842
        val isAllEmployeesMode = employeeNameFilter.isNullOrBlank() && summaries.size > 1
        val totalPages = summaries.size + if (isAllEmployeesMode) 1 else 0
        val generatedDateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH))

        // Shared palette matching the OT & FOOD register image
        val titleRedColor = Color.rgb(230, 0, 0)
        val headerBlueColor = Color.rgb(11, 79, 140)
        val blushBgColor = Color.rgb(246, 208, 210)
        val borderRoseColor = Color.rgb(232, 183, 186)
        val altRowBgColor = Color.rgb(243, 243, 243)
        val paidGreenColor = Color.rgb(46, 125, 50)
        val paidBgSoftColor = Color.rgb(232, 245, 233)
        val unpaidRedColor = Color.rgb(225, 0, 0)
        val inProgressAmberColor = Color.rgb(217, 100, 8)
        val yellowBgColor = Color.rgb(255, 255, 0)
        val mutedTextColor = Color.rgb(100, 116, 139)

        var nextPageNum = 1

        // Page 1 (Admin All Employees only): Consolidated OT & FOOD Summary Overview
        if (isAllEmployeesMode) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, nextPageNum).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            val margin = 28f
            val contentWidth = pageWidth - (margin * 2f) // 539f
            val rightMargin = margin + contentWidth
            val centerX = pageWidth / 2f

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = borderRoseColor
                strokeWidth = 1.1f
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = serifFont
                color = Color.BLACK
            }

            // Title
            var y = 62f
            textPaint.typeface = serifBoldFont
            textPaint.color = titleRedColor
            textPaint.textSize = 21f
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("OT & FOOD $year — ALL EMPLOYEES SUMMARY", centerX, y, textPaint)

            y += 26f
            textPaint.typeface = serifBoldFont
            textPaint.color = headerBlueColor
            textPaint.textSize = 11.5f
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("TOTAL EMPLOYEES:  ${summaries.size}", margin, y, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.typeface = serifFont
            textPaint.color = mutedTextColor
            textPaint.textSize = 10f
            canvas.drawText("Generated: $generatedDateStr", rightMargin, y, textPaint)

            // Summary Table Columns
            val tableTop = y + 14f
            val wSr = 30f
            val wName = 165f
            val wPaid = 66f
            val wOtPend = 66f
            val wFoodPend = 66f
            val wTotPend = 72f
            val wStatus = contentWidth - (wSr + wName + wPaid + wOtPend + wFoodPend + wTotPend) // 74f

            val xSr = margin
            val xName = xSr + wSr
            val xPaid = xName + wName
            val xOtPend = xPaid + wPaid
            val xFoodPend = xOtPend + wOtPend
            val xTotPend = xFoodPend + wFoodPend
            val xStatus = xTotPend + wTotPend

            val headerH = 34f
            fillPaint.color = blushBgColor
            canvas.drawRect(margin, tableTop, rightMargin, tableTop + headerH, fillPaint)
            canvas.drawRect(margin, tableTop, rightMargin, tableTop + headerH, strokePaint)

            textPaint.typeface = serifBoldFont
            textPaint.color = headerBlueColor
            textPaint.textSize = 9.5f
            textPaint.textAlign = Paint.Align.CENTER
            val hMidY = tableTop + 21f
            canvas.drawText("Sr.", xSr + wSr / 2f, hMidY, textPaint)
            canvas.drawText("Employee Name", xName + wName / 2f, hMidY, textPaint)
            canvas.drawText("Paid (₹)", xPaid + wPaid / 2f, hMidY, textPaint)
            canvas.drawText("OT Pending", xOtPend + wOtPend / 2f, hMidY, textPaint)
            canvas.drawText("Food Pend.", xFoodPend + wFoodPend / 2f, hMidY, textPaint)
            canvas.drawText("Total Pend.", xTotPend + wTotPend / 2f, hMidY, textPaint)
            canvas.drawText("Status", xStatus + wStatus / 2f, hMidY, textPaint)

            listOf(xName, xPaid, xOtPend, xFoodPend, xTotPend, xStatus).forEach { colX ->
                canvas.drawLine(colX, tableTop, colX, tableTop + headerH, strokePaint)
            }

            var curY = tableTop + headerH
            val rowH = 29f
            var sumPaid = 0
            var sumOtPend = 0
            var sumFoodPend = 0
            var sumTotPend = 0
            var sumYearly = 0

            summaries.forEachIndexed { idx, s ->
                sumPaid += s.paidGrandTotal
                sumOtPend += s.unpaidOtTotal
                sumFoodPend += s.unpaidFoodTotal
                sumTotPend += s.unpaidGrandTotal
                sumYearly += s.yearlyGrandTotal

                if (idx % 2 == 1) {
                    fillPaint.color = altRowBgColor
                    canvas.drawRect(margin, curY, rightMargin, curY + rowH, fillPaint)
                }
                if (s.unpaidGrandTotal > 0) {
                    fillPaint.color = Color.rgb(255, 255, 215)
                    canvas.drawRect(xTotPend, curY, xStatus, curY + rowH, fillPaint)
                }
                canvas.drawRect(margin, curY, rightMargin, curY + rowH, strokePaint)
                listOf(xName, xPaid, xOtPend, xFoodPend, xTotPend, xStatus).forEach { colX ->
                    canvas.drawLine(colX, curY, colX, curY + rowH, strokePaint)
                }

                val baseY = curY + 18.5f
                val nameFont = if (containsDevanagari(s.displayNameUpper)) tiroBoldFont else serifFont
                textPaint.textSize = 9.5f
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.typeface = serifFont
                textPaint.color = if (s.unpaidGrandTotal > 0) unpaidRedColor else paidGreenColor
                canvas.drawText("${idx + 1}", xSr + wSr / 2f, baseY, textPaint)

                textPaint.typeface = nameFont
                textPaint.color = headerBlueColor
                drawFittedLeftText(
                    canvas = canvas,
                    text = s.displayNameUpper,
                    startX = xName + 6f,
                    baselineY = baseY,
                    maxWidth = wName - 12f,
                    baseSize = 9.2f,
                    paint = textPaint
                )

                textPaint.typeface = serifFont
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.color = paidGreenColor
                drawFittedCenteredText(
                    canvas,
                    "₹${formatInrNumber(s.paidGrandTotal)}",
                    xPaid + wPaid / 2f,
                    baseY,
                    wPaid - 6f,
                    9.5f,
                    textPaint
                )

                textPaint.color = if (s.unpaidOtTotal > 0) unpaidRedColor else paidGreenColor
                drawFittedCenteredText(
                    canvas,
                    "₹${formatInrNumber(s.unpaidOtTotal)}",
                    xOtPend + wOtPend / 2f,
                    baseY,
                    wOtPend - 6f,
                    9.5f,
                    textPaint
                )

                textPaint.color = if (s.unpaidFoodTotal > 0) unpaidRedColor else paidGreenColor
                drawFittedCenteredText(
                    canvas,
                    "₹${formatInrNumber(s.unpaidFoodTotal)}",
                    xFoodPend + wFoodPend / 2f,
                    baseY,
                    wFoodPend - 6f,
                    9.5f,
                    textPaint
                )

                textPaint.typeface = serifBoldFont
                textPaint.color = if (s.unpaidGrandTotal > 0) unpaidRedColor else paidGreenColor
                drawFittedCenteredText(
                    canvas,
                    "₹${formatInrNumber(s.unpaidGrandTotal)}",
                    xTotPend + wTotPend / 2f,
                    baseY,
                    wTotPend - 6f,
                    9.5f,
                    textPaint
                )

                val statusLabel = when {
                    s.activeMonthsCount == 0 -> "-"
                    s.unpaidGrandTotal == 0 -> "All Paid"
                    else -> "${s.fullyPaidMonthsCount}/${s.activeMonthsCount} Paid"
                }
                textPaint.color = if (s.activeMonthsCount > 0 && s.unpaidGrandTotal == 0) paidGreenColor else unpaidRedColor
                drawFittedCenteredText(
                    canvas,
                    statusLabel,
                    xStatus + wStatus / 2f,
                    baseY,
                    wStatus - 6f,
                    9.0f,
                    textPaint
                )

                curY += rowH
            }

            // Grand Total Row
            val totTopRowH = 26f
            val totBotRowH = 30f
            val totTotalH = totTopRowH + totBotRowH
            fillPaint.color = blushBgColor
            canvas.drawRect(margin, curY, rightMargin, curY + totTotalH, fillPaint)
            fillPaint.color = if (sumTotPend > 0) yellowBgColor else paidBgSoftColor
            canvas.drawRect(xPaid, curY + totTopRowH, rightMargin, curY + totTotalH, fillPaint)

            strokePaint.color = borderRoseColor
            strokePaint.strokeWidth = 1.4f
            canvas.drawRect(margin, curY, rightMargin, curY + totTotalH, strokePaint)
            canvas.drawLine(xPaid, curY, xPaid, curY + totTotalH, strokePaint)
            canvas.drawLine(xPaid, curY + totTopRowH, rightMargin, curY + totTopRowH, strokePaint)
            canvas.drawLine(xOtPend, curY, xOtPend, curY + totTopRowH, strokePaint)
            canvas.drawLine(xFoodPend, curY, xFoodPend, curY + totTopRowH, strokePaint)
            canvas.drawLine(xTotPend, curY, xTotPend, curY + totTopRowH, strokePaint)

            textPaint.typeface = serifBoldFont
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.color = headerBlueColor
            textPaint.textSize = 11f
            canvas.drawText("Total :", margin + (wSr + wName) / 2f, curY + totTotalH / 2f + 4f, textPaint)

            textPaint.textSize = 9.8f
            textPaint.color = paidGreenColor
            drawFittedCenteredText(canvas, "₹${formatInrNumber(sumPaid)}", xPaid + wPaid / 2f, curY + 17f, wPaid - 6f, 9.8f, textPaint)
            textPaint.color = if (sumOtPend > 0) headerBlueColor else paidGreenColor
            drawFittedCenteredText(canvas, "₹${formatInrNumber(sumOtPend)}", xOtPend + wOtPend / 2f, curY + 17f, wOtPend - 6f, 9.8f, textPaint)
            textPaint.color = if (sumFoodPend > 0) headerBlueColor else paidGreenColor
            drawFittedCenteredText(canvas, "₹${formatInrNumber(sumFoodPend)}", xFoodPend + wFoodPend / 2f, curY + 17f, wFoodPend - 6f, 9.8f, textPaint)
            textPaint.color = if (sumTotPend > 0) unpaidRedColor else paidGreenColor
            drawFittedCenteredText(
                canvas,
                "₹${formatInrNumber(sumTotPend)}",
                xTotPend + (wTotPend + wStatus) / 2f,
                curY + 17f,
                wTotPend + wStatus - 8f,
                10f,
                textPaint
            )

            val grandPendingLabel = if (sumTotPend > 0) {
                "PENDING: ₹${formatInrNumber(sumTotPend)}   |   YEARLY TOTAL: ₹${formatInrNumber(sumYearly)}"
            } else {
                "ALL PAID  ·  YEARLY TOTAL: ₹${formatInrNumber(sumYearly)}"
            }
            textPaint.color = if (sumTotPend > 0) unpaidRedColor else paidGreenColor
            textPaint.textSize = 11.5f
            drawFittedCenteredText(
                canvas,
                grandPendingLabel,
                xPaid + (contentWidth - wSr - wName) / 2f,
                curY + totTopRowH + 19.5f,
                contentWidth - wSr - wName - 16f,
                11.5f,
                textPaint
            )

            // Legend + note
            val noteY = curY + totTotalH + 26f
            textPaint.typeface = serifFont
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = 9.5f
            textPaint.color = mutedTextColor
            canvas.drawText(
                "Individual employee OT & FOOD $year sheets follow on the next pages.",
                centerX,
                noteY,
                textPaint
            )

            // Footer
            textPaint.textSize = 9f
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("Vigilance & Disaster Management Cell · VVDMC College", margin, 818f, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("$nextPageNum of $totalPages", rightMargin, 818f, textPaint)

            pdfDocument.finishPage(page)
            nextPageNum++
        }

        // Individual Employee Pages (exact match to attached OT & FOOD register image)
        summaries.forEach { summary ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, nextPageNum).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            val margin = 36f
            val contentWidth = pageWidth - (margin * 2f) // 523f
            val rightMargin = margin + contentWidth
            val centerX = pageWidth / 2f

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = borderRoseColor
                strokeWidth = 1.6f
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = serifFont
                color = Color.BLACK
            }

            // 1. Centered Red Bold Serif Title: "OT & FOOD 2026"
            var y = 84f
            textPaint.typeface = serifBoldFont
            textPaint.color = titleRedColor
            textPaint.textSize = 23f
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("OT & FOOD $year", centerX, y, textPaint)

            // 2. Left-aligned Dark Blue Bold Name: "NAME:    RAJENDRA DATTARAM BAVAKAR"
            y += 40f
            val nameLabel = "NAME:"
            textPaint.typeface = serifBoldFont
            textPaint.color = headerBlueColor
            textPaint.textSize = 13.5f
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(nameLabel, margin + 2f, y, textPaint)
            val labelWidth = textPaint.measureText(nameLabel)

            val nameFont = if (containsDevanagari(summary.displayNameUpper)) tiroBoldFont else serifBoldFont
            textPaint.typeface = nameFont
            textPaint.color = headerBlueColor
            drawFittedLeftText(
                canvas = canvas,
                text = summary.displayNameUpper,
                startX = margin + 2f + labelWidth + 24f,
                baselineY = y,
                maxWidth = contentWidth - labelWidth - 32f,
                baseSize = 13.5f,
                paint = textPaint
            )

            // 3. Bordered 6-Column Table (Header + 12 Months + 2-Row Total Footer)
            val tableTop = y + 18f
            val headerH = 38f
            val rowH = 32f
            val totalTopRowH = 30f
            val totalBotRowH = 32f
            val totalFooterH = totalTopRowH + totalBotRowH
            val bodyBottom = tableTop + headerH + (12 * rowH)
            val tableBottom = bodyBottom + totalFooterH

            val wSr = 56f
            val wMonth = 94f
            val wOtAmt = 84f
            val wOtDate = 103f
            val wFoodAmt = 84f
            val wFoodDate = contentWidth - (wSr + wMonth + wOtAmt + wOtDate + wFoodAmt) // 102f

            val xSr = margin
            val xMonth = xSr + wSr
            val xOtAmt = xMonth + wMonth
            val xOtDate = xOtAmt + wOtAmt
            val xFoodAmt = xOtDate + wOtDate
            val xFoodDate = xFoodAmt + wFoodAmt

            // Header Fill
            fillPaint.color = blushBgColor
            canvas.drawRect(margin, tableTop, rightMargin, tableTop + headerH, fillPaint)

            // Header Labels
            textPaint.typeface = serifBoldFont
            textPaint.color = headerBlueColor
            textPaint.textSize = 13f
            textPaint.textAlign = Paint.Align.CENTER
            val headerBaseY = tableTop + 24f
            canvas.drawText("Sr. No.", xSr + wSr / 2f, headerBaseY, textPaint)
            canvas.drawText("Month", xMonth + wMonth / 2f, headerBaseY, textPaint)
            canvas.drawText("OT", xOtAmt + wOtAmt / 2f, headerBaseY, textPaint)
            canvas.drawText("Paid Date", xOtDate + wOtDate / 2f, headerBaseY, textPaint)
            canvas.drawText("Food", xFoodAmt + wFoodAmt / 2f, headerBaseY, textPaint)
            canvas.drawText("Paid Date", xFoodDate + wFoodDate / 2f, headerBaseY, textPaint)

            // 12 Month Rows
            var curRowTop = tableTop + headerH
            summary.rows.forEachIndexed { idx, row ->
                val bgColor = if (idx % 2 == 1) altRowBgColor else Color.WHITE
                fillPaint.color = bgColor
                canvas.drawRect(margin, curRowTop, rightMargin, curRowTop + rowH, fillPaint)

                val textY = curRowTop + 20.5f
                val isCurrentOngoingUnpaid = row.isCurrentMonth && row.hasAnyUnpaid
                val srMonthColor = when {
                    row.isMonthGreen -> paidGreenColor
                    isCurrentOngoingUnpaid -> inProgressAmberColor
                    else -> unpaidRedColor
                }

                textPaint.typeface = serifFont
                textPaint.textSize = 12.2f
                textPaint.textAlign = Paint.Align.CENTER

                textPaint.color = srMonthColor
                canvas.drawText(row.srNo.toString(), xSr + wSr / 2f, textY, textPaint)
                canvas.drawText(row.monthLabel, xMonth + wMonth / 2f, textY, textPaint)

                // OT Amount & Paid Date
                if (row.hasOtAmount) {
                    val otDateStr = row.otPaidDate?.takeIf { it.isNotBlank() }
                    val hasOtPaidDate = row.isOtPaid && otDateStr != null
                    val otUnpaidStatusLabel = if (row.isCurrentMonth) "In Progress" else "Unpaid"
                    val otUnpaidColor = if (row.isCurrentMonth) inProgressAmberColor else unpaidRedColor
                    val otColor = if (row.isOtPaid) paidGreenColor else otUnpaidColor
                    textPaint.color = otColor
                    drawFittedCenteredText(
                        canvas = canvas,
                        text = "₹${formatInrNumber(row.otAmount)}",
                        centerX = xOtAmt + wOtAmt / 2f,
                        baselineY = textY,
                        maxWidth = wOtAmt - 8f,
                        baseSize = 12.2f,
                        paint = textPaint
                    )
                    textPaint.color = if (hasOtPaidDate) paidGreenColor else otUnpaidColor
                    drawFittedCenteredText(
                        canvas = canvas,
                        text = if (hasOtPaidDate) otDateStr else otUnpaidStatusLabel,
                        centerX = xOtDate + wOtDate / 2f,
                        baselineY = textY,
                        maxWidth = wOtDate - 8f,
                        baseSize = 11.8f,
                        paint = textPaint
                    )
                }

                // Food Amount & Paid Date
                if (row.hasFoodAmount) {
                    val foodDateStr = row.foodPaidDate?.takeIf { it.isNotBlank() }
                    val hasFoodPaidDate = row.isFoodPaid && foodDateStr != null
                    val foodUnpaidStatusLabel = if (row.isCurrentMonth) "In Progress" else "Unpaid"
                    val foodUnpaidColor = if (row.isCurrentMonth) inProgressAmberColor else unpaidRedColor
                    val foodColor = if (row.isFoodPaid) paidGreenColor else foodUnpaidColor
                    textPaint.color = foodColor
                    drawFittedCenteredText(
                        canvas = canvas,
                        text = "₹${formatInrNumber(row.foodAmount)}",
                        centerX = xFoodAmt + wFoodAmt / 2f,
                        baselineY = textY,
                        maxWidth = wFoodAmt - 8f,
                        baseSize = 12.2f,
                        paint = textPaint
                    )
                    textPaint.color = if (hasFoodPaidDate) paidGreenColor else foodUnpaidColor
                    drawFittedCenteredText(
                        canvas = canvas,
                        text = if (hasFoodPaidDate) foodDateStr else foodUnpaidStatusLabel,
                        centerX = xFoodDate + wFoodDate / 2f,
                        baselineY = textY,
                        maxWidth = wFoodDate - 8f,
                        baseSize = 11.8f,
                        paint = textPaint
                    )
                }

                curRowTop += rowH
            }

            // Footer Total Section (Exact match to attached image)
            // Left "Total :" cell + Top-Right OT/Food unpaid totals: Blush Pink
            fillPaint.color = blushBgColor
            canvas.drawRect(margin, bodyBottom, rightMargin, tableBottom, fillPaint)

            // Bottom-Right Grand Pending Total cell: Bright Yellow (or soft green if ₹0)
            fillPaint.color = if (summary.unpaidGrandTotal > 0) yellowBgColor else paidBgSoftColor
            canvas.drawRect(xOtAmt, bodyBottom + totalTopRowH, rightMargin, tableBottom, fillPaint)

            // Draw Clean Rose-Pink Grid Lines
            strokePaint.color = borderRoseColor
            strokePaint.strokeWidth = 2.0f
            canvas.drawRect(margin, tableTop, rightMargin, tableBottom, strokePaint)

            // Horizontal grid lines
            strokePaint.strokeWidth = 1.1f
            var gridY = tableTop + headerH
            canvas.drawLine(margin, gridY, rightMargin, gridY, strokePaint)
            for (i in 1..12) {
                gridY += rowH
                strokePaint.strokeWidth = if (i == 12) 1.5f else 0.9f
                canvas.drawLine(margin, gridY, rightMargin, gridY, strokePaint)
            }
            // Divider between top and bottom Total rows (right side only)
            strokePaint.strokeWidth = 1.5f
            canvas.drawLine(xOtAmt, bodyBottom + totalTopRowH, rightMargin, bodyBottom + totalTopRowH, strokePaint)

            // Vertical grid lines
            strokePaint.strokeWidth = 1.2f
            canvas.drawLine(xMonth, tableTop, xMonth, bodyBottom, strokePaint)
            canvas.drawLine(xOtAmt, tableTop, xOtAmt, tableBottom, strokePaint)
            canvas.drawLine(xOtDate, tableTop, xOtDate, bodyBottom, strokePaint)
            canvas.drawLine(xFoodAmt, tableTop, xFoodAmt, bodyBottom + totalTopRowH, strokePaint)
            canvas.drawLine(xFoodDate, tableTop, xFoodDate, bodyBottom, strokePaint)

            // Inner white cell padding outline effect for crisp look like image
            // Footer Labels
            textPaint.typeface = serifBoldFont
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.color = headerBlueColor
            textPaint.textSize = 13.5f
            canvas.drawText(
                "Total :",
                xSr + (wSr + wMonth) / 2f,
                bodyBottom + (totalFooterH / 2f) + 4.5f,
                textPaint
            )

            // Unpaid OT Total (spans OT + Paid Date)
            textPaint.textSize = 13f
            textPaint.color = if (summary.unpaidOtTotal > 0) headerBlueColor else paidGreenColor
            canvas.drawText(
                "₹${formatInrNumber(summary.unpaidOtTotal)}",
                xOtAmt + (wOtAmt + wOtDate) / 2f,
                bodyBottom + 20f,
                textPaint
            )

            // Unpaid Food Total (spans Food + Paid Date)
            textPaint.color = if (summary.unpaidFoodTotal > 0) headerBlueColor else paidGreenColor
            canvas.drawText(
                "₹${formatInrNumber(summary.unpaidFoodTotal)}",
                xFoodAmt + (wFoodAmt + wFoodDate) / 2f,
                bodyBottom + 20f,
                textPaint
            )

            // Grand Unpaid Total (Yellow highlighted bar)
            textPaint.textSize = 14f
            textPaint.color = if (summary.unpaidGrandTotal > 0) unpaidRedColor else paidGreenColor
            val grandPendingText = if (summary.unpaidGrandTotal > 0) {
                "₹${formatInrNumber(summary.unpaidGrandTotal)}"
            } else {
                "₹0  (All Paid)"
            }
            canvas.drawText(
                grandPendingText,
                xOtAmt + (wOtAmt + wOtDate + wFoodAmt + wFoodDate) / 2f,
                bodyBottom + totalTopRowH + 21f,
                textPaint
            )

            // 4. Compact Yearly Summary Cards below the table (Paid | Pending | Yearly Total)
            val cardTop = tableBottom + 28f
            val cardH = 48f
            val cardGap = 10f
            val singleCardW = (contentWidth - (cardGap * 2f)) / 3f

            data class SummaryBox(val label: String, val value: String, val bg: Int, val border: Int, val valueColor: Int)
            val summaryBoxes = listOf(
                SummaryBox(
                    label = "TOTAL PAID",
                    value = "₹${formatInrNumber(summary.paidGrandTotal)}",
                    bg = Color.rgb(232, 245, 233),
                    border = Color.rgb(165, 214, 167),
                    valueColor = paidGreenColor
                ),
                SummaryBox(
                    label = "TOTAL PENDING",
                    value = "₹${formatInrNumber(summary.unpaidGrandTotal)}",
                    bg = if (summary.unpaidGrandTotal > 0) Color.rgb(255, 235, 238) else Color.rgb(232, 245, 233),
                    border = if (summary.unpaidGrandTotal > 0) Color.rgb(239, 154, 154) else Color.rgb(165, 214, 167),
                    valueColor = if (summary.unpaidGrandTotal > 0) unpaidRedColor else paidGreenColor
                ),
                SummaryBox(
                    label = "YEARLY TOTAL",
                    value = "₹${formatInrNumber(summary.yearlyGrandTotal)}",
                    bg = Color.rgb(227, 242, 253),
                    border = Color.rgb(144, 202, 249),
                    valueColor = headerBlueColor
                )
            )

            summaryBoxes.forEachIndexed { i, box ->
                val left = margin + i * (singleCardW + cardGap)
                val rect = RectF(left, cardTop, left + singleCardW, cardTop + cardH)
                fillPaint.color = box.bg
                canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
                strokePaint.color = box.border
                strokePaint.strokeWidth = 1.1f
                canvas.drawRoundRect(rect, 8f, 8f, strokePaint)

                textPaint.typeface = serifBoldFont
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.color = mutedTextColor
                textPaint.textSize = 8.8f
                canvas.drawText(box.label, rect.centerX(), cardTop + 17f, textPaint)

                textPaint.color = box.valueColor
                textPaint.textSize = 13.5f
                drawFittedCenteredText(canvas, box.value, rect.centerX(), cardTop + 36f, singleCardW - 12f, 13.5f, textPaint)
            }

            // 5. Color Legend Strip (Each legend item centered directly under its corresponding summary box)
            val legendY = cardTop + cardH + 20f
            val dotRadius = 3.8f
            val markerGap = 4.5f
            val squareSize = 8.5f

            data class LegendItem(val label: String, val textColor: Int, val markerColor: Int, val isSquare: Boolean)
            val legendItems = listOf(
                LegendItem("Paid Month / Amount", paidGreenColor, paidGreenColor, isSquare = false),
                LegendItem("Unpaid Month / Pending Amount", unpaidRedColor, unpaidRedColor, isSquare = false),
                LegendItem("Total Pending Highlight", headerBlueColor, yellowBgColor, isSquare = true)
            )

            textPaint.typeface = serifFont
            textPaint.textAlign = Paint.Align.LEFT
            legendItems.forEachIndexed { i, item ->
                val boxCenterX = margin + i * (singleCardW + cardGap) + (singleCardW / 2f)
                val markerWidth = if (item.isSquare) squareSize else (dotRadius * 2f)
                val maxTextW = singleCardW - markerWidth - markerGap - 4f

                var fontSize = 9.2f
                textPaint.textSize = fontSize
                var textW = textPaint.measureText(item.label)
                if (textW > maxTextW && maxTextW > 1f) {
                    fontSize = (fontSize * (maxTextW / textW)).coerceAtLeast(7.0f)
                    textPaint.textSize = fontSize
                    textW = textPaint.measureText(item.label)
                }

                val totalW = markerWidth + markerGap + textW
                val startX = boxCenterX - (totalW / 2f)

                if (item.isSquare) {
                    val sqTop = legendY - squareSize + 1.5f
                    fillPaint.color = item.markerColor
                    canvas.drawRect(startX, sqTop, startX + squareSize, sqTop + squareSize, fillPaint)
                    strokePaint.color = borderRoseColor
                    strokePaint.strokeWidth = 0.8f
                    canvas.drawRect(startX, sqTop, startX + squareSize, sqTop + squareSize, strokePaint)
                } else {
                    fillPaint.color = item.markerColor
                    canvas.drawCircle(startX + dotRadius, legendY - 2.8f, dotRadius, fillPaint)
                }

                textPaint.color = item.textColor
                canvas.drawText(item.label, startX + markerWidth + markerGap, legendY, textPaint)
            }

            // 6. Subtle Footer
            textPaint.typeface = serifFont
            textPaint.color = mutedTextColor
            textPaint.textSize = 9f
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(
                "Vigilance & Disaster Management Cell · Generated: $generatedDateStr",
                margin,
                818f,
                textPaint
            )
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("$nextPageNum of $totalPages", rightMargin, 818f, textPaint)

            pdfDocument.finishPage(page)
            nextPageNum++
        }

        val dir = File(context.cacheDir, "reports_pdf")
        if (!dir.exists()) dir.mkdirs()
        val empSuffix = if (!employeeNameFilter.isNullOrBlank()) {
            buildEmployeeFileSuffix(EmployeeNameMapper.toEnglishDisplayName(employeeNameFilter))
        } else {
            "_All_Employees"
        }
        val file = File(dir, "${year}${empSuffix}_OT_FOOD_Yearly_Register.pdf")
        FileOutputStream(file).use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    private fun convertNumberToWords(amount: Long): String {
        if (amount <= 0L) return "Rupees Zero Only"
        val units = arrayOf("", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
            "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen")
        val tens = arrayOf("", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety")

        fun convertBelowThousand(n: Int): String {
            return when {
                n < 20 -> units[n]
                n < 100 -> tens[n / 10] + (if (n % 10 != 0) " " + units[n % 10] else "")
                else -> units[n / 100] + " Hundred" + (if (n % 100 != 0) " " + convertBelowThousand(n % 100) else "")
            }
        }

        var num = amount
        val sb = StringBuilder()

        if (num >= 1_00_00_000) {
            val cr = num / 1_00_00_000
            sb.append(convertBelowThousand(cr.toInt())).append(" Crore ")
            num %= 1_00_00_000
        }
        if (num >= 1_00_000) {
            val lakh = num / 1_00_000
            sb.append(convertBelowThousand(lakh.toInt())).append(" Lakh ")
            num %= 1_00_000
        }
        if (num >= 1000) {
            val th = num / 1000
            sb.append(convertBelowThousand(th.toInt())).append(" Thousand ")
            num %= 1000
        }
        if (num > 0) {
            sb.append(convertBelowThousand(num.toInt())).append(" ")
        }

        return "Rupees " + sb.toString().trim() + " Only"
    }

    private fun createConsolidatedYearlySummaryPdf(
        context: Context,
        reports: List<DailyReport>,
        year: Int,
        otRate: Double,
        foodRate: Double
    ): File {
        val pdfDocument = PdfDocument()
        val serifFont = getTimesNewRomanSerifFont(context)
        val oswaldBoldFont = getOswaldBoldFont(context)
        val logoBitmap = getScaledLogoBitmap(context)

        val staffRepo = StaffRepository(context)
        val allStaffMembers = staffRepo.getStaffMembers()
        val paidPrefs = context.getSharedPreferences(AllowancePaidStore.PREFS_NAME, Context.MODE_PRIVATE)
        val dateRateOverrides = AllowanceRateStore.getOverridesByDateMap(context)

        val yearReports = reports.filter { report ->
            normalizePdfDigits(report.date).split("-").getOrNull(2)?.toIntOrNull() == year
        }

        val targetEmployees = allStaffMembers
            .filter { it.isActive }
            .map { it.fullName }
            .toMutableList()

        yearReports.forEach { report ->
            listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).forEach { raw ->
                raw.split("\n").map { it.trim() }.filter { it.isNotBlank() }.forEach { entry ->
                    val base = extractBaseGuardName(entry)
                    if (base.isNotBlank() && targetEmployees.none { EmployeeNameMapper.matchesSamePerson(it, base) }) {
                        targetEmployees.add(base)
                    }
                }
            }
        }

        val pageWidth = 842
        val pageHeight = 595
        val margin = 35f
        val contentWidth = pageWidth - (margin * 2f)
        val rightMargin = margin + contentWidth
        val centerX = pageWidth / 2f

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val strokePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            color = Color.BLACK
            strokeWidth = 1.2f
        }
        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
            typeface = serifFont
        }

        var y = 25f

        if (logoBitmap != null) {
            val logoHeight = 45f
            val logoWidth = logoHeight * (logoBitmap.width.toFloat() / logoBitmap.height.toFloat())
            val logoRect = RectF(margin, y, margin + logoWidth, y + logoHeight)
            val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            canvas.drawBitmap(logoBitmap, null, logoRect, bitmapPaint)
        }

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = oswaldBoldFont
        textPaint.color = Color.BLACK
        textPaint.textSize = 17f
        canvas.drawText("VIJAYALAKSHMI VISHWANATH DALVIE COLLEGE", centerX, y + 15f, textPaint)
        y += 22f

        textPaint.textSize = 14f
        canvas.drawText("CONSOLIDATED YEARLY SUMMARY — $year", centerX, y + 12f, textPaint)
        y += 18f

        textPaint.typeface = serifFont
        textPaint.textSize = 10f
        textPaint.color = Color.rgb(80, 80, 80)
        canvas.drawText("Vigilance & Disaster Management Cell · Security Staff Allowance Summary", centerX, y + 10f, textPaint)
        y += 25f

        val wSr = 35f
        val wName = 145f
        val wDesig = 105f
        val wAccount = 95f
        val wIfsc = 80f
        val wDays = 48f
        val wRate = 50f
        val wPaid = 75f
        val wPending = 65f
        val wTotal = 74f

        val xSr = margin
        val xName = xSr + wSr
        val xDesig = xName + wName
        val xAccount = xDesig + wDesig
        val xIfsc = xAccount + wAccount
        val xDays = xIfsc + wIfsc
        val xRate = xDays + wDays
        val xPaid = xRate + wRate
        val xPending = xPaid + wPaid
        val xTotal = xPending + wPending

        val headerHeight = 26f
        canvas.drawRect(margin, y, rightMargin, y + headerHeight, strokePaint)

        textPaint.typeface = oswaldBoldFont
        textPaint.textSize = 10.5f
        textPaint.color = Color.BLACK

        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("Sr.", xSr + wSr / 2f, y + 17f, textPaint)
        canvas.drawText("Employee Name", xName + wName / 2f, y + 17f, textPaint)
        canvas.drawText("Designation", xDesig + wDesig / 2f, y + 17f, textPaint)
        canvas.drawText("Account No.", xAccount + wAccount / 2f, y + 17f, textPaint)
        canvas.drawText("IFSC", xIfsc + wIfsc / 2f, y + 17f, textPaint)
        canvas.drawText("Days", xDays + wDays / 2f, y + 17f, textPaint)
        canvas.drawText("Rate", xRate + wRate / 2f, y + 17f, textPaint)
        canvas.drawText("Paid (₹)", xPaid + wPaid / 2f, y + 17f, textPaint)
        canvas.drawText("Pending", xPending + wPending / 2f, y + 17f, textPaint)
        canvas.drawText("Total (₹)", xTotal + wTotal / 2f, y + 17f, textPaint)

        y += headerHeight

        var totalDaysSum = 0
        var totalPaidSum = 0
        var totalPendingSum = 0
        var totalAmountSum = 0

        targetEmployees.forEachIndexed { index, empRawName ->
            val matchedMember = allStaffMembers.firstOrNull {
                EmployeeNameMapper.matchesSamePerson(it.fullName, empRawName)
            }
            val displayName = EmployeeNameMapper.toEnglishDisplayName(matchedMember?.fullName ?: empRawName)
            val desig = "Security Guard"
            val accountNo = matchedMember?.bankAccountNo?.takeIf { it.isNotBlank() }
                ?: matchedMember?.employeeNo?.takeIf { it.isNotBlank() }
                ?: matchedMember?.mobile?.takeIf { it.isNotBlank() }
                ?: "-"
            val ifscCode = matchedMember?.ifscCode?.takeIf { it.isNotBlank() }
                ?: matchedMember?.bankName?.takeIf { it.isNotBlank() }
                ?: "-"

            var empDays = 0
            var empPaid = 0
            var empPending = 0

            (1..12).forEach { monthNum ->
                val monthKey = String.format(Locale.US, "%02d-%04d", monthNum, year)
                val mReports = yearReports.filter { getMonthKey(normalizePdfDigits(it.date)) == monthKey }
                var mOtDouble = 0.0
                var mFoodDouble = 0.0
                mReports.forEach { report ->
                    val dayCount = listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).sumOf { raw ->
                        raw.split("\n").map { it.trim() }.count { entry ->
                            entry.isNotBlank() && EmployeeNameMapper.matchesRawEntry(entry, empRawName)
                        }
                    }
                    if (dayCount > 0) {
                        empDays += dayCount
                        val dOt = AllowanceRateStore.resolveOtRate(report.date, empRawName, otRate, dateRateOverrides)
                        val dFood = AllowanceRateStore.resolveFoodRate(report.date, empRawName, foodRate, dateRateOverrides)
                        mOtDouble += dayCount * dOt
                        mFoodDouble += dayCount * dFood
                    }
                }
                val mOtAmt = mOtDouble.roundToInt()
                val mFoodAmt = mFoodDouble.roundToInt()
                val (isOtPaid, _) = AllowancePaidStore.readAllowancePaidState(paidPrefs, isFood = false, monthKey = monthKey, employeeName = empRawName)
                val (isFoodPaid, _) = AllowancePaidStore.readAllowancePaidState(paidPrefs, isFood = true, monthKey = monthKey, employeeName = empRawName)

                if (mOtAmt > 0) {
                    if (isOtPaid) empPaid += mOtAmt else empPending += mOtAmt
                }
                if (mFoodAmt > 0) {
                    if (isFoodPaid) empPaid += mFoodAmt else empPending += mFoodAmt
                }
            }

            val empTotal = empPaid + empPending
            totalDaysSum += empDays
            totalPaidSum += empPaid
            totalPendingSum += empPending
            totalAmountSum += empTotal

            val rowHeight = 24f
            canvas.drawRect(margin, y, rightMargin, y + rowHeight, strokePaint)

            textPaint.typeface = serifFont
            textPaint.textSize = 9.5f

            canvas.drawText("${index + 1}", xSr + wSr / 2f, y + 16f, textPaint)

            textPaint.textAlign = Paint.Align.LEFT
            drawFittedLeftText(canvas, displayName, xName + 5f, y + 16f, wName - 10f, 9.5f, textPaint)
            drawFittedLeftText(canvas, desig, xDesig + 5f, y + 16f, wDesig - 10f, 9.5f, textPaint)
            drawFittedLeftText(canvas, accountNo, xAccount + 5f, y + 16f, wAccount - 10f, 9.5f, textPaint)
            drawFittedLeftText(canvas, ifscCode, xIfsc + 5f, y + 16f, wIfsc - 10f, 9.5f, textPaint)

            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("$empDays", xDays + wDays / 2f, y + 16f, textPaint)
            canvas.drawText("${otRate.roundToInt()}", xRate + wRate / 2f, y + 16f, textPaint)
            canvas.drawText("${formatInrNumber(empPaid)}", xPaid + wPaid / 2f, y + 16f, textPaint)
            canvas.drawText("${formatInrNumber(empPending)}", xPending + wPending / 2f, y + 16f, textPaint)

            textPaint.typeface = oswaldBoldFont
            canvas.drawText("${formatInrNumber(empTotal)}", xTotal + wTotal / 2f, y + 16f, textPaint)

            y += rowHeight
        }

        val totalRowHeight = 28f
        canvas.drawRect(margin, y, rightMargin, y + totalRowHeight, strokePaint)

        textPaint.typeface = oswaldBoldFont
        textPaint.textSize = 10.5f
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("YEARLY TOTAL", xSr + (wSr + wName + wDesig + wAccount + wIfsc) / 2f, y + 18f, textPaint)
        canvas.drawText("$totalDaysSum", xDays + wDays / 2f, y + 18f, textPaint)
        canvas.drawText("${formatInrNumber(totalPaidSum)}", xPaid + wPaid / 2f, y + 18f, textPaint)
        canvas.drawText("${formatInrNumber(totalPendingSum)}", xPending + wPending / 2f, y + 18f, textPaint)
        canvas.drawText("₹ ${formatInrNumber(totalAmountSum)}", xTotal + wTotal / 2f, y + 18f, textPaint)

        y += totalRowHeight + 20f

        textPaint.typeface = oswaldBoldFont
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 11.5f
        canvas.drawText("Total Yearly Amount in Words: ${convertNumberToWords(totalAmountSum.toLong())}", centerX, y, textPaint)

        pdfDocument.finishPage(page)

        val outputDir = File(context.cacheDir, "reports_pdf")
        if (!outputDir.exists()) outputDir.mkdirs()
        val outputFile = File(outputDir, "Consolidated_Yearly_Summary_${year}.pdf")
        val outputStream = FileOutputStream(outputFile)
        pdfDocument.writeTo(outputStream)
        outputStream.close()
        pdfDocument.close()

        return outputFile
    }

    private fun createConsolidatedMonthlyOtSummaryPdf(
        context: Context,
        reports: List<DailyReport>,
        otRate: Double,
        fileTag: String? = null
    ): File {
        val pdfDocument = PdfDocument()
        val serifFont = getTimesNewRomanSerifFont(context)
        val oswaldBoldFont = getOswaldBoldFont(context)
        val logoBitmap = getScaledLogoBitmap(context)

        val staffRepo = StaffRepository(context)
        val allStaffMembers = staffRepo.getStaffMembers()
        val paidPrefs = context.getSharedPreferences(AllowancePaidStore.PREFS_NAME, Context.MODE_PRIVATE)
        val dateRateOverrides = AllowanceRateStore.getOverridesByDateMap(context)

        val sortedReports = reports.sortedBy { sortableDateKey(it.date) }
        val sampleDate = sortedReports.firstOrNull()?.date ?: "01-11-2026"
        val monthInfo = parseMonthSortInfo(sampleDate)
        val monthKey = monthInfo.monthKey

        val targetEmployees = allStaffMembers
            .filter { it.isActive }
            .map { it.fullName }
            .toMutableList()

        sortedReports.forEach { report ->
            listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).forEach { raw ->
                raw.split("\n").map { it.trim() }.filter { it.isNotBlank() }.forEach { entry ->
                    val base = extractBaseGuardName(entry)
                    if (base.isNotBlank() && targetEmployees.none { EmployeeNameMapper.matchesSamePerson(it, base) }) {
                        targetEmployees.add(base)
                    }
                }
            }
        }

        val pageWidth = 842
        val pageHeight = 595
        val margin = 35f
        val contentWidth = pageWidth - (margin * 2f)
        val rightMargin = margin + contentWidth
        val centerX = pageWidth / 2f

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val strokePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            color = Color.BLACK
            strokeWidth = 1.2f
        }
        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
            typeface = serifFont
        }

        var y = 25f

        if (logoBitmap != null) {
            val logoHeight = 45f
            val logoWidth = logoHeight * (logoBitmap.width.toFloat() / logoBitmap.height.toFloat())
            val logoRect = RectF(margin, y, margin + logoWidth, y + logoHeight)
            val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            canvas.drawBitmap(logoBitmap, null, logoRect, bitmapPaint)
        }

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = oswaldBoldFont
        textPaint.color = Color.BLACK
        textPaint.textSize = 17f
        canvas.drawText("VIJAYALAKSHMI VISHWANATH DALVIE COLLEGE", centerX, y + 15f, textPaint)
        y += 22f

        textPaint.textSize = 14f
        canvas.drawText("CONSOLIDATED MONTHLY OT ALLOWANCE SUMMARY — ${monthInfo.englishTitle.uppercase(Locale.ROOT)}", centerX, y + 12f, textPaint)
        y += 18f

        textPaint.typeface = serifFont
        textPaint.textSize = 10f
        textPaint.color = Color.rgb(80, 80, 80)
        canvas.drawText("Vigilance & Disaster Management Cell · Security Staff OT Allowance Summary", centerX, y + 10f, textPaint)
        y += 25f

        val wSr = 35f
        val wName = 145f
        val wDesig = 105f
        val wAccount = 95f
        val wIfsc = 80f
        val wDays = 48f
        val wRate = 50f
        val wAmount = 75f
        val wStatus = 65f
        val wDate = 74f

        val xSr = margin
        val xName = xSr + wSr
        val xDesig = xName + wName
        val xAccount = xDesig + wDesig
        val xIfsc = xAccount + wAccount
        val xDays = xIfsc + wIfsc
        val xRate = xDays + wDays
        val xAmount = xRate + wRate
        val xStatus = xAmount + wAmount
        val xDate = xStatus + wStatus

        val headerHeight = 26f
        canvas.drawRect(margin, y, rightMargin, y + headerHeight, strokePaint)

        textPaint.typeface = oswaldBoldFont
        textPaint.textSize = 10f
        textPaint.color = Color.BLACK

        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("Sr.", xSr + wSr / 2f, y + 17f, textPaint)
        canvas.drawText("Employee Name", xName + wName / 2f, y + 17f, textPaint)
        canvas.drawText("Designation", xDesig + wDesig / 2f, y + 17f, textPaint)
        canvas.drawText("Account No.", xAccount + wAccount / 2f, y + 17f, textPaint)
        canvas.drawText("IFSC", xIfsc + wIfsc / 2f, y + 17f, textPaint)
        canvas.drawText("OT Duties", xDays + wDays / 2f, y + 17f, textPaint)
        canvas.drawText("Rate (₹)", xRate + wRate / 2f, y + 17f, textPaint)
        canvas.drawText("OT Amount (₹)", xAmount + wAmount / 2f, y + 17f, textPaint)
        canvas.drawText("Status", xStatus + wStatus / 2f, y + 17f, textPaint)
        canvas.drawText("Paid Date", xDate + wDate / 2f, y + 17f, textPaint)

        y += headerHeight

        var totalOtDutiesSum = 0
        var totalOtAmountSum = 0

        targetEmployees.forEachIndexed { index, empRawName ->
            val matchedMember = allStaffMembers.firstOrNull {
                EmployeeNameMapper.matchesSamePerson(it.fullName, empRawName)
            }
            val displayName = EmployeeNameMapper.toEnglishDisplayName(matchedMember?.fullName ?: empRawName)
            val desig = "Security Guard"
            val accountNo = matchedMember?.bankAccountNo?.takeIf { it.isNotBlank() }
                ?: matchedMember?.employeeNo?.takeIf { it.isNotBlank() }
                ?: matchedMember?.mobile?.takeIf { it.isNotBlank() }
                ?: "-"
            val ifscCode = matchedMember?.ifscCode?.takeIf { it.isNotBlank() }
                ?: matchedMember?.bankName?.takeIf { it.isNotBlank() }
                ?: "-"

            var otCount = 0
            var otDouble = 0.0
            sortedReports.forEach { report ->
                val count = listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).sumOf { raw ->
                    raw.split("\n").map { it.trim() }.count { entry ->
                        entry.isNotBlank() && EmployeeNameMapper.matchesRawEntry(entry, empRawName)
                    }
                }
                if (count > 0) {
                    otCount += count
                    val r = AllowanceRateStore.resolveOtRate(report.date, empRawName, otRate, dateRateOverrides)
                    otDouble += count * r
                }
            }

            val otAmt = otDouble.roundToInt()
            val (isPaid, paidDate) = AllowancePaidStore.readAllowancePaidState(paidPrefs, isFood = false, monthKey = monthKey, employeeName = empRawName)

            totalOtDutiesSum += otCount
            totalOtAmountSum += otAmt

            val rowHeight = 24f
            canvas.drawRect(margin, y, rightMargin, y + rowHeight, strokePaint)

            textPaint.typeface = serifFont
            textPaint.textSize = 9.5f

            canvas.drawText("${index + 1}", xSr + wSr / 2f, y + 16f, textPaint)

            textPaint.textAlign = Paint.Align.LEFT
            drawFittedLeftText(canvas, displayName, xName + 5f, y + 16f, wName - 10f, 9.5f, textPaint)
            drawFittedLeftText(canvas, desig, xDesig + 5f, y + 16f, wDesig - 10f, 9.5f, textPaint)
            drawFittedLeftText(canvas, accountNo, xAccount + 5f, y + 16f, wAccount - 10f, 9.5f, textPaint)
            drawFittedLeftText(canvas, ifscCode, xIfsc + 5f, y + 16f, wIfsc - 10f, 9.5f, textPaint)

            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("$otCount", xDays + wDays / 2f, y + 16f, textPaint)
            canvas.drawText("${otRate.roundToInt()}", xRate + wRate / 2f, y + 16f, textPaint)

            textPaint.typeface = oswaldBoldFont
            canvas.drawText("${formatInrNumber(otAmt)}", xAmount + wAmount / 2f, y + 16f, textPaint)

            textPaint.typeface = serifFont
            textPaint.textSize = 9f
            val paidDateStr = paidDate.orEmpty()
            canvas.drawText(if (isPaid) "PAID ✓" else "UNPAID ⌛", xStatus + wStatus / 2f, y + 16f, textPaint)
            canvas.drawText(if (isPaid && paidDateStr.isNotBlank()) paidDateStr else "-", xDate + wDate / 2f, y + 16f, textPaint)

            y += rowHeight
        }

        val totalRowHeight = 28f
        canvas.drawRect(margin, y, rightMargin, y + totalRowHeight, strokePaint)

        textPaint.typeface = oswaldBoldFont
        textPaint.textSize = 10.5f
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("MONTHLY OT TOTAL", xSr + (wSr + wName + wDesig + wAccount + wIfsc) / 2f, y + 18f, textPaint)
        canvas.drawText("$totalOtDutiesSum", xDays + wDays / 2f, y + 18f, textPaint)
        canvas.drawText("₹ ${formatInrNumber(totalOtAmountSum)}", xAmount + wAmount / 2f, y + 18f, textPaint)

        y += totalRowHeight + 20f

        textPaint.typeface = oswaldBoldFont
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 11.5f
        canvas.drawText("Total Monthly OT Amount in Words: ${convertNumberToWords(totalOtAmountSum.toLong())}", centerX, y, textPaint)

        pdfDocument.finishPage(page)

        val outputDir = File(context.cacheDir, "reports_pdf")
        if (!outputDir.exists()) outputDir.mkdirs()
        val tagSuffix = if (!fileTag.isNullOrBlank()) "_$fileTag" else ""
        val outputFile = File(outputDir, "Consolidated_Monthly_OT_Summary_${monthKey}${tagSuffix}.pdf")
        val outputStream = FileOutputStream(outputFile)
        pdfDocument.writeTo(outputStream)
        outputStream.close()
        pdfDocument.close()

        return outputFile
    }

    private fun createConsolidatedMonthlyFoodSummaryPdf(
        context: Context,
        reports: List<DailyReport>,
        foodRate: Double,
        fileTag: String? = null
    ): File {
        val pdfDocument = PdfDocument()
        val serifFont = getTimesNewRomanSerifFont(context)
        val oswaldBoldFont = getOswaldBoldFont(context)
        val logoBitmap = getScaledLogoBitmap(context)

        val staffRepo = StaffRepository(context)
        val allStaffMembers = staffRepo.getStaffMembers()
        val paidPrefs = context.getSharedPreferences(AllowancePaidStore.PREFS_NAME, Context.MODE_PRIVATE)
        val dateRateOverrides = AllowanceRateStore.getOverridesByDateMap(context)

        val sortedReports = reports.sortedBy { sortableDateKey(it.date) }
        val sampleDate = sortedReports.firstOrNull()?.date ?: "01-11-2026"
        val monthInfo = parseMonthSortInfo(sampleDate)
        val monthKey = monthInfo.monthKey

        val targetEmployees = allStaffMembers
            .filter { it.isActive }
            .map { it.fullName }
            .toMutableList()

        sortedReports.forEach { report ->
            listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).forEach { raw ->
                raw.split("\n").map { it.trim() }.filter { it.isNotBlank() }.forEach { entry ->
                    val base = extractBaseGuardName(entry)
                    if (base.isNotBlank() && targetEmployees.none { EmployeeNameMapper.matchesSamePerson(it, base) }) {
                        targetEmployees.add(base)
                    }
                }
            }
        }

        val pageWidth = 842
        val pageHeight = 595
        val margin = 35f
        val contentWidth = pageWidth - (margin * 2f)
        val rightMargin = margin + contentWidth
        val centerX = pageWidth / 2f

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val strokePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            color = Color.BLACK
            strokeWidth = 1.2f
        }
        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
            typeface = serifFont
        }

        var y = 25f

        if (logoBitmap != null) {
            val logoHeight = 45f
            val logoWidth = logoHeight * (logoBitmap.width.toFloat() / logoBitmap.height.toFloat())
            val logoRect = RectF(margin, y, margin + logoWidth, y + logoHeight)
            val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            canvas.drawBitmap(logoBitmap, null, logoRect, bitmapPaint)
        }

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = oswaldBoldFont
        textPaint.color = Color.BLACK
        textPaint.textSize = 17f
        canvas.drawText("VIJAYALAKSHMI VISHWANATH DALVIE COLLEGE", centerX, y + 15f, textPaint)
        y += 22f

        textPaint.textSize = 14f
        canvas.drawText("CONSOLIDATED MONTHLY FOOD ALLOWANCE SUMMARY — ${monthInfo.englishTitle.uppercase(Locale.ROOT)}", centerX, y + 12f, textPaint)
        y += 18f

        textPaint.typeface = serifFont
        textPaint.textSize = 10f
        textPaint.color = Color.rgb(80, 80, 80)
        canvas.drawText("Vigilance & Disaster Management Cell · Security Staff Food Allowance Summary", centerX, y + 10f, textPaint)
        y += 25f

        val wSr = 35f
        val wName = 145f
        val wDesig = 105f
        val wAccount = 95f
        val wIfsc = 80f
        val wDays = 48f
        val wRate = 50f
        val wAmount = 75f
        val wStatus = 65f
        val wDate = 74f

        val xSr = margin
        val xName = xSr + wSr
        val xDesig = xName + wName
        val xAccount = xDesig + wDesig
        val xIfsc = xAccount + wAccount
        val xDays = xIfsc + wIfsc
        val xRate = xDays + wDays
        val xAmount = xRate + wRate
        val xStatus = xAmount + wAmount
        val xDate = xStatus + wStatus

        val headerHeight = 26f
        canvas.drawRect(margin, y, rightMargin, y + headerHeight, strokePaint)

        textPaint.typeface = oswaldBoldFont
        textPaint.textSize = 10f
        textPaint.color = Color.BLACK

        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("Sr.", xSr + wSr / 2f, y + 17f, textPaint)
        canvas.drawText("Employee Name", xName + wName / 2f, y + 17f, textPaint)
        canvas.drawText("Designation", xDesig + wDesig / 2f, y + 17f, textPaint)
        canvas.drawText("Account No.", xAccount + wAccount / 2f, y + 17f, textPaint)
        canvas.drawText("IFSC", xIfsc + wIfsc / 2f, y + 17f, textPaint)
        canvas.drawText("Food Days", xDays + wDays / 2f, y + 17f, textPaint)
        canvas.drawText("Rate (₹)", xRate + wRate / 2f, y + 17f, textPaint)
        canvas.drawText("Food Amount (₹)", xAmount + wAmount / 2f, y + 17f, textPaint)
        canvas.drawText("Status", xStatus + wStatus / 2f, y + 17f, textPaint)
        canvas.drawText("Paid Date", xDate + wDate / 2f, y + 17f, textPaint)

        y += headerHeight

        var totalFoodDaysSum = 0
        var totalFoodAmountSum = 0

        targetEmployees.forEachIndexed { index, empRawName ->
            val matchedMember = allStaffMembers.firstOrNull {
                EmployeeNameMapper.matchesSamePerson(it.fullName, empRawName)
            }
            val displayName = EmployeeNameMapper.toEnglishDisplayName(matchedMember?.fullName ?: empRawName)
            val desig = "Security Guard"
            val accountNo = matchedMember?.bankAccountNo?.takeIf { it.isNotBlank() }
                ?: matchedMember?.employeeNo?.takeIf { it.isNotBlank() }
                ?: matchedMember?.mobile?.takeIf { it.isNotBlank() }
                ?: "-"
            val ifscCode = matchedMember?.ifscCode?.takeIf { it.isNotBlank() }
                ?: matchedMember?.bankName?.takeIf { it.isNotBlank() }
                ?: "-"

            var foodCount = 0
            var foodDouble = 0.0
            sortedReports.forEach { report ->
                val count = listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).sumOf { raw ->
                    raw.split("\n").map { it.trim() }.count { entry ->
                        entry.isNotBlank() && EmployeeNameMapper.matchesRawEntry(entry, empRawName)
                    }
                }
                if (count > 0) {
                    foodCount += count
                    val r = AllowanceRateStore.resolveFoodRate(report.date, empRawName, foodRate, dateRateOverrides)
                    foodDouble += count * r
                }
            }

            val foodAmt = foodDouble.roundToInt()
            val (isPaid, paidDate) = AllowancePaidStore.readAllowancePaidState(paidPrefs, isFood = true, monthKey = monthKey, employeeName = empRawName)

            totalFoodDaysSum += foodCount
            totalFoodAmountSum += foodAmt

            val rowHeight = 24f
            canvas.drawRect(margin, y, rightMargin, y + rowHeight, strokePaint)

            textPaint.typeface = serifFont
            textPaint.textSize = 9.5f

            canvas.drawText("${index + 1}", xSr + wSr / 2f, y + 16f, textPaint)

            textPaint.textAlign = Paint.Align.LEFT
            drawFittedLeftText(canvas, displayName, xName + 5f, y + 16f, wName - 10f, 9.5f, textPaint)
            drawFittedLeftText(canvas, desig, xDesig + 5f, y + 16f, wDesig - 10f, 9.5f, textPaint)
            drawFittedLeftText(canvas, accountNo, xAccount + 5f, y + 16f, wAccount - 10f, 9.5f, textPaint)
            drawFittedLeftText(canvas, ifscCode, xIfsc + 5f, y + 16f, wIfsc - 10f, 9.5f, textPaint)

            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("$foodCount", xDays + wDays / 2f, y + 16f, textPaint)
            canvas.drawText("${foodRate.roundToInt()}", xRate + wRate / 2f, y + 16f, textPaint)

            textPaint.typeface = oswaldBoldFont
            canvas.drawText("${formatInrNumber(foodAmt)}", xAmount + wAmount / 2f, y + 16f, textPaint)

            textPaint.typeface = serifFont
            textPaint.textSize = 9f
            val paidDateStr = paidDate.orEmpty()
            canvas.drawText(if (isPaid) "PAID ✓" else "UNPAID ⌛", xStatus + wStatus / 2f, y + 16f, textPaint)
            canvas.drawText(if (isPaid && paidDateStr.isNotBlank()) paidDateStr else "-", xDate + wDate / 2f, y + 16f, textPaint)

            y += rowHeight
        }

        val totalRowHeight = 28f
        canvas.drawRect(margin, y, rightMargin, y + totalRowHeight, strokePaint)

        textPaint.typeface = oswaldBoldFont
        textPaint.textSize = 10.5f
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("MONTHLY FOOD ALLOWANCE TOTAL", xSr + (wSr + wName + wDesig + wAccount + wIfsc) / 2f, y + 18f, textPaint)
        canvas.drawText("$totalFoodDaysSum", xDays + wDays / 2f, y + 18f, textPaint)
        canvas.drawText("₹ ${formatInrNumber(totalFoodAmountSum)}", xAmount + wAmount / 2f, y + 18f, textPaint)

        y += totalRowHeight + 20f

        textPaint.typeface = oswaldBoldFont
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 11.5f
        canvas.drawText("Total Monthly Food Allowance Amount in Words: ${convertNumberToWords(totalFoodAmountSum.toLong())}", centerX, y, textPaint)

        pdfDocument.finishPage(page)

        val outputDir = File(context.cacheDir, "reports_pdf")
        if (!outputDir.exists()) outputDir.mkdirs()
        val tagSuffix = if (!fileTag.isNullOrBlank()) "_$fileTag" else ""
        val outputFile = File(outputDir, "Consolidated_Monthly_Food_Summary_${monthKey}${tagSuffix}.pdf")
        val outputStream = FileOutputStream(outputFile)
        pdfDocument.writeTo(outputStream)
        outputStream.close()
        pdfDocument.close()

        return outputFile
    }

    private fun buildEmployeeFileSuffix(employeeName: String?): String {
        if (employeeName.isNullOrBlank()) return ""
        val sanitized = employeeName.trim()
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .trim('_')
        return if (sanitized.isNotBlank()) "_$sanitized" else ""
    }

    private fun formatInrNumber(amount: Int): String {
        return NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN")).format(amount)
    }

    private data class MonthSortInfo(
        val sortKey: Int,
        val monthKey: String,
        val englishTitle: String,
        val marathiTitle: String
    )

    private fun parseMonthSortInfo(dateStr: String): MonthSortInfo {
        return try {
            val normalized = normalizePdfDigits(dateStr)
            val parts = normalized.split("-")
            val monthNum = (parts.getOrNull(1)?.toIntOrNull() ?: 11).coerceIn(1, 12)
            val yearNum = parts.getOrNull(2)?.toIntOrNull() ?: 2026

            val englishMonth = when (monthNum) {
                1 -> "January"
                2 -> "February"
                3 -> "March"
                4 -> "April"
                5 -> "May"
                6 -> "June"
                7 -> "July"
                8 -> "August"
                9 -> "September"
                10 -> "October"
                11 -> "November"
                12 -> "December"
                else -> "November"
            }

            val marathiMonth = when (monthNum) {
                1 -> "जानेवारी"
                2 -> "फेब्रुवारी"
                3 -> "मार्च"
                4 -> "एप्रिल"
                5 -> "मे"
                6 -> "जून"
                7 -> "जुलै"
                8 -> "ऑगस्ट"
                9 -> "सप्टेंबर"
                10 -> "ऑक्टोबर"
                11 -> "नोव्हेंबर"
                12 -> "डिसेंबर"
                else -> "नोव्हेंबर"
            }

            MonthSortInfo(
                sortKey = yearNum * 100 + monthNum,
                monthKey = "%02d-%04d".format(monthNum, yearNum),
                englishTitle = "$englishMonth $yearNum",
                marathiTitle = "$marathiMonth $yearNum"
            )
        } catch (_: Exception) {
            MonthSortInfo(
                sortKey = 202611,
                monthKey = "11-2026",
                englishTitle = "November 2026",
                marathiTitle = "नोव्हेंबर 2026"
            )
        }
    }

    private fun numberToMarathiRupeesWords(amount: Int): String {
        if (amount <= 0) return "शून्य रुपये मात्र"

        val zeroToNinetyNine = arrayOf(
            "", "एक", "दोन", "तीन", "चार", "पाच", "सहा", "सात", "आठ", "नऊ", "दहा",
            "अकरा", "बारा", "तेरा", "चौदा", "पंधरा", "सोळा", "सतरा", "अठरा", "एकोणीस", "वीस",
            "एकवीस", "बावीस", "तेवीस", "चोवीस", "पंचवीस", "सव्वीस", "सत्तावीस", "अठ्ठावीस", "एकोणतीस", "तीस",
            "एकतीस", "बत्तीस", "तेहतीस", "चौतीस", "पस्तीस", "छत्तीस", "सदतीस", "अडतीस", "एकोणचाळीस", "चाळीस",
            "एक्केचाळीस", "बेचाळीस", "त्रेचाळीस", "चव्वेचाळीस", "पंचेचाळीस", "सेहेचाळीस", "सत्तेचाळीस", "अठ्ठेचाळीस", "एकोणपन्नास", "पन्नास",
            "एक्कावन्न", "बावन्न", "त्रेपन्न", "चोपन्न", "पंचावन्न", "छप्पन्न", "सत्तावन्न", "अठ्ठावन्न", "एकोणसाठ", "साठ",
            "एकसष्ट", "बासष्ट", "त्रेसष्ट", "चौसष्ट", "पासष्ट", "सासष्ट", "सदसष्ट", "अडुसष्ट", "एकोणसत्तर", "सत्तर",
            "एक्काहत्तर", "बाहत्तर", "त्र्याहत्तर", "चौऱ्याहत्तर", "पंच्याहत्तर", "शहात्तर", "सत्याहत्तर", "अठ्ठ्याहत्तर", "एकोणऐंशी", "ऐंशी",
            "एक्क्याऐंशी", "ब्याऐंशी", "त्र्याऐंशी", "चौऱ्याऐंशी", "पंच्याऐंशी", "शहाऐंशी", "सत्त्याऐंशी", "अठ्ठ्याऐंशी", "एकोणनव्वद", "नव्वद",
            "एक्क्याण्णव", "ब्याण्णव", "त्र्याण्णव", "चौऱ्याण्णव", "पंच्याण्णव", "शहाण्णव", "सत्त्याण्णव", "अठ्ठ्याण्णव", "नव्व्याण्णव"
        )

        val hundredsPrefix = arrayOf(
            "", "एकशे", "दोनशे", "तीनशे", "चारशे", "पाचशे", "सहाशे", "सातशे", "आठशे", "नऊशे"
        )

        fun belowThousand(n: Int): String {
            if (n <= 0) return ""
            if (n == 100) return "शंभर"
            val h = n / 100
            val rem = n % 100
            val parts = mutableListOf<String>()
            if (h > 0) parts.add(hundredsPrefix[h])
            if (rem > 0) parts.add(zeroToNinetyNine[rem])
            return parts.joinToString(" ")
        }

        val words = mutableListOf<String>()
        var rem = amount
        if (rem >= 10000000) {
            val crore = rem / 10000000
            words.add("${belowThousand(crore)} कोटी")
            rem %= 10000000
        }
        if (rem >= 100000) {
            val lakh = rem / 100000
            words.add("${belowThousand(lakh)} लाख")
            rem %= 100000
        }
        if (rem >= 1000) {
            val thousand = rem / 1000
            words.add("${belowThousand(thousand)} हजार")
            rem %= 1000
        }
        if (rem > 0) {
            words.add(belowThousand(rem))
        }

        return "${words.joinToString(" ")} रुपये मात्र"
    }

    // --- Public Holiday & Special Leave A4 Portrait PDF ---

    fun generateAndOpenPublicHolidaySpecialLeavePdf(
        context: Context,
        summary: EmployeeHolidayLeaveSummary
    ) {
        clearOldCachePdfs(context)
        Toast.makeText(context, "सार्वजनिक व विशेष रजा PDF उघडत आहे...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            val pdfFile = createPublicHolidaySpecialLeavePdf(context, summary)
            withContext(Dispatchers.Main) {
                openPdfFile(context, pdfFile)
            }
        }
    }

    fun generateAndSharePublicHolidaySpecialLeavePdf(
        context: Context,
        summary: EmployeeHolidayLeaveSummary
    ) {
        clearOldCachePdfs(context)
        Toast.makeText(context, "PDF शेअर करण्यासाठी तयार होत आहे...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            val pdfFile = createPublicHolidaySpecialLeavePdf(context, summary)
            withContext(Dispatchers.Main) {
                sharePdfFile(context, pdfFile)
            }
        }
    }

    fun generateAndDownloadPublicHolidaySpecialLeavePdf(
        context: Context,
        summary: EmployeeHolidayLeaveSummary
    ) {
        clearOldCachePdfs(context)
        Toast.makeText(context, "सार्वजनिक व विशेष रजा PDF डाउनलोड होत आहे...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            val pdfFile = createPublicHolidaySpecialLeavePdf(context, summary)
            val saved = savePdfToDownloads(context, pdfFile)
            withContext(Dispatchers.Main) {
                if (saved) {
                    Toast.makeText(context, "${pdfFile.name} Downloads मध्ये सेव्ह झाली!", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "PDF डाउनलोड करताना त्रुटी आली.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun drawFittedLeftText(
        canvas: Canvas,
        text: String,
        startX: Float,
        baselineY: Float,
        maxWidth: Float,
        baseSize: Float,
        paint: Paint
    ) {
        val originalSize = paint.textSize
        val originalAlign = paint.textAlign
        paint.textAlign = Paint.Align.LEFT
        var size = baseSize
        paint.textSize = size
        while (size > 6.5f && paint.measureText(text) > maxWidth) {
            size -= 0.4f
            paint.textSize = size
        }
        canvas.drawText(text, startX, baselineY, paint)
        paint.textSize = originalSize
        paint.textAlign = originalAlign
    }

    fun createPublicHolidaySpecialLeavePdf(
        context: Context,
        summary: EmployeeHolidayLeaveSummary
    ): File {
        val pdfDocument = PdfDocument()
        val tiroFont = getTiroRegularFont(context)
        val tiroBoldFont = Typeface.create(tiroFont, Typeface.BOLD)
        val oldEnglishFont = getOldEnglishFont(context)
        val logoBitmap = getScaledLogoBitmap(context)

        val pageWidth = 595
        val pageHeight = 842
        val margin = 32f
        val contentWidth = pageWidth - (margin * 2f) // 531f
        val rightMargin = margin + contentWidth // 563f
        val centerX = pageWidth / 2f

        val navyColor = Color.rgb(27, 54, 93)
        val darkNavyColor = Color.rgb(20, 42, 76)
        val orangeColor = Color.rgb(230, 81, 0)
        val darkRedColor = Color.rgb(139, 0, 0)
        val availedGreenColor = Color.rgb(27, 125, 58)
        val lightBlueFill = Color.rgb(238, 244, 251)
        val lightOrangeFill = Color.rgb(255, 244, 229)
        val lightRowTint = Color.rgb(248, 250, 253)
        val mutedTextColor = Color.rgb(100, 116, 139)

        val strokePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            color = Color.BLACK
            strokeWidth = 0.9f
        }
        val fillPaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
        }
        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
            typeface = tiroFont
        }

        val englishName = EmployeeNameMapper.toEnglishDisplayName(summary.employeeName)
        val staffDisplay = englishName

        val pages = mutableListOf<PdfDocument.Page>()
        var currentPageNumber = 0
        lateinit var currentPage: PdfDocument.Page
        lateinit var canvas: Canvas

        fun drawHeader(isContinuation: Boolean): Float {
            val headerStartY = 18f
            var logoBottom = headerStartY
            if (logoBitmap != null) {
                val logoHeight = 54f
                val logoWidth = logoHeight * (logoBitmap.width.toFloat() / logoBitmap.height.toFloat())
                val logoTop = headerStartY + 1f
                logoBottom = logoTop + logoHeight
                val logoRect = RectF(margin + 2f, logoTop, margin + 2f + logoWidth, logoBottom)
                val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                canvas.drawBitmap(logoBitmap, null, logoRect, bitmapPaint)
            }

            var y = headerStartY
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.typeface = oldEnglishFont
            textPaint.color = Color.BLACK
            textPaint.textSize = 21.5f
            canvas.drawText("University of Mumbai", centerX, y + 16f, textPaint)
            y += 19f

            textPaint.typeface = tiroBoldFont
            textPaint.color = navyColor
            textPaint.textSize = 14f
            canvas.drawText("VIJAYALAKSHMI VISHWANATH DALVIE COLLEGE", centerX, y + 10.5f, textPaint)
            y += 14.5f

            textPaint.typeface = tiroFont
            textPaint.color = navyColor
            textPaint.textSize = 10f
            canvas.drawText("(RUSA and Govt. of Maharashtra Funded Model Degree College)", centerX, y + 9f, textPaint)
            y += 13f

            textPaint.typeface = tiroBoldFont
            textPaint.color = darkRedColor
            textPaint.textSize = 11.5f
            canvas.drawText("VIGILANCE AND DISASTER MANAGEMENT CELL", centerX, y + 10f, textPaint)
            y += 15f

            y = maxOf(y, logoBottom + 6f)

            strokePaint.color = navyColor
            strokePaint.strokeWidth = 1.6f
            canvas.drawLine(margin, y, rightMargin, y, strokePaint)
            strokePaint.color = orangeColor
            strokePaint.strokeWidth = 1.0f
            canvas.drawLine(margin, y + 2.5f, rightMargin, y + 2.5f, strokePaint)
            y += 12f

            // Title Pill
            val titleBoxRect = RectF(margin, y, rightMargin, y + 24f)
            fillPaint.color = lightBlueFill
            canvas.drawRoundRect(titleBoxRect, 6f, 6f, fillPaint)
            strokePaint.color = navyColor
            strokePaint.strokeWidth = 0.9f
            canvas.drawRoundRect(titleBoxRect, 6f, 6f, strokePaint)

            textPaint.typeface = tiroBoldFont
            textPaint.color = darkNavyColor
            textPaint.textSize = 12f
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(
                "Public Holiday & Special Leave Details - ${summary.yearKey}",
                centerX,
                y + 16f,
                textPaint
            )
            y += 30f

            // Staff Info Box
            val infoRect = RectF(margin, y, rightMargin, y + 28f)
            fillPaint.color = Color.WHITE
            canvas.drawRoundRect(infoRect, 6f, 6f, fillPaint)
            strokePaint.color = navyColor
            strokePaint.strokeWidth = 0.9f
            canvas.drawRoundRect(infoRect, 6f, 6f, strokePaint)

            // Orange left strip
            fillPaint.color = orangeColor
            canvas.drawRoundRect(RectF(margin, y, margin + 4f, y + 28f), 3f, 3f, fillPaint)

            textPaint.typeface = tiroBoldFont
            textPaint.color = Color.BLACK
            drawFittedLeftText(
                canvas = canvas,
                text = "Name : $staffDisplay",
                startX = margin + 10f,
                baselineY = y + 18f,
                maxWidth = contentWidth - 175f,
                baseSize = 10.5f,
                paint = textPaint
            )

            textPaint.typeface = tiroBoldFont
            textPaint.color = navyColor
            textPaint.textSize = 10.5f
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(
                "Employee No. : ${summary.employeeNo}",
                rightMargin - 10f,
                y + 18f,
                textPaint
            )
            y += 38f
            return y
        }

        fun startNewPage(isContinuation: Boolean): Float {
            if (currentPageNumber > 0) {
                // Draw continued note at bottom
                textPaint.typeface = tiroFont
                textPaint.color = mutedTextColor
                textPaint.textSize = 9f
                textPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("Continued on Page ${currentPageNumber + 1}...", rightMargin, 825f, textPaint)
                pdfDocument.finishPage(currentPage)
            }
            currentPageNumber++
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, currentPageNumber).create()
            currentPage = pdfDocument.startPage(pageInfo)
            pages.add(currentPage)
            canvas = currentPage.canvas
            return drawHeader(isContinuation)
        }

        try {
            var y = startNewPage(isContinuation = false)

            // --- SECTION 1: PUBLIC HOLIDAY DETAILS TABLE ---
            textPaint.typeface = tiroBoldFont
            textPaint.color = navyColor
            textPaint.textSize = 11.5f
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(
                "1. Public Holiday Details",
                margin,
                y + 10f,
                textPaint
            )
            y += 16f

            // Columns sum = 531f
            val wPhSr = 30f
            val wPhName = 165f
            val wPhDate = 78f
            val wPhDay = 82f
            val wPhAvailedDate = 94f
            val wPhAvailedDay = contentWidth - (wPhSr + wPhName + wPhDate + wPhDay + wPhAvailedDate) // 82f

            val xPhSr = margin
            val xPhName = xPhSr + wPhSr
            val xPhDate = xPhName + wPhName
            val xPhDay = xPhDate + wPhDate
            val xPhAvailedDate = xPhDay + wPhDay
            val xPhAvailedDay = xPhAvailedDate + wPhAvailedDate

            fun drawPhTableHeader(topY: Float): Float {
                val headerH = 24f
                fillPaint.color = navyColor
                canvas.drawRect(margin, topY, rightMargin, topY + headerH, fillPaint)
                strokePaint.color = Color.BLACK
                strokePaint.strokeWidth = 0.9f
                canvas.drawRect(margin, topY, rightMargin, topY + headerH, strokePaint)

                listOf(xPhName, xPhDate, xPhDay, xPhAvailedDate, xPhAvailedDay).forEach { colX ->
                    canvas.drawLine(colX, topY, colX, topY + headerH, strokePaint)
                }

                textPaint.typeface = tiroBoldFont
                textPaint.color = Color.WHITE
                val baseLine = topY + 15.5f
                drawFittedCenteredText(canvas, "Sr.", xPhSr + wPhSr / 2f, baseLine, wPhSr - 4f, 9f, textPaint)
                drawFittedCenteredText(canvas, "Holiday Name", xPhName + wPhName / 2f, baseLine, wPhName - 6f, 9.5f, textPaint)
                drawFittedCenteredText(canvas, "Holiday Date", xPhDate + wPhDate / 2f, baseLine, wPhDate - 4f, 9f, textPaint)
                drawFittedCenteredText(canvas, "Day", xPhDay + wPhDay / 2f, baseLine, wPhDay - 4f, 9f, textPaint)
                drawFittedCenteredText(canvas, "Leave Availed Date", xPhAvailedDate + wPhAvailedDate / 2f, baseLine, wPhAvailedDate - 4f, 8.8f, textPaint)
                drawFittedCenteredText(canvas, "Day", xPhAvailedDay + wPhAvailedDay / 2f, baseLine, wPhAvailedDay - 4f, 9f, textPaint)
                return topY + headerH
            }

            y = drawPhTableHeader(y)
            val phRowH = 19f

            if (summary.holidays.isEmpty()) {
                strokePaint.color = Color.BLACK
                strokePaint.strokeWidth = 0.8f
                canvas.drawRect(margin, y, rightMargin, y + phRowH, strokePaint)
                textPaint.typeface = tiroFont
                textPaint.color = mutedTextColor
                textPaint.textSize = 9.5f
                textPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(
                    "No Public Holidays Recorded for ${summary.yearKey}",
                    centerX,
                    y + 13f,
                    textPaint
                )
                y += phRowH
            } else {
                summary.holidays.forEachIndexed { idx, entry ->
                    if (y + phRowH > 790f) {
                        y = startNewPage(isContinuation = true)
                        textPaint.typeface = tiroBoldFont
                        textPaint.color = navyColor
                        textPaint.textSize = 11f
                        textPaint.textAlign = Paint.Align.LEFT
                        canvas.drawText("1. Public Holiday Details", margin, y + 10f, textPaint)
                        y += 16f
                        y = drawPhTableHeader(y)
                    }

                    if (idx % 2 == 1) {
                        fillPaint.color = lightRowTint
                        canvas.drawRect(margin, y, rightMargin, y + phRowH, fillPaint)
                    }
                    strokePaint.color = Color.BLACK
                    strokePaint.strokeWidth = 0.75f
                    canvas.drawRect(margin, y, rightMargin, y + phRowH, strokePaint)
                    listOf(xPhName, xPhDate, xPhDay, xPhAvailedDate, xPhAvailedDay).forEach { colX ->
                        canvas.drawLine(colX, y, colX, y + phRowH, strokePaint)
                    }

                    val rowBaseY = y + 13f
                    val srText = String.format(Locale.US, "%02d", idx + 1)
                    val holidayDayText = entry.holiday.resolvedMarathiDay().ifBlank {
                        getMarathiWeekDay(entry.holiday.resolvedEnglishDay())
                    }.ifBlank { "-" }
                    val availedDateText = entry.availedDate.ifBlank { "Pending" }
                    val availedDayText = if (entry.isAvailed) {
                        entry.availedDayMarathi.ifBlank {
                            getMarathiWeekDay(entry.availedDayEnglish)
                        }.ifBlank { "-" }
                    } else {
                        "-"
                    }

                    textPaint.typeface = tiroFont
                    textPaint.color = Color.BLACK
                    drawFittedCenteredText(canvas, srText, xPhSr + wPhSr / 2f, rowBaseY, wPhSr - 4f, 9f, textPaint)
                    drawFittedLeftText(canvas, entry.holiday.name, xPhName + 5f, rowBaseY, wPhName - 10f, 9.2f, textPaint)
                    drawFittedCenteredText(canvas, entry.holiday.date, xPhDate + wPhDate / 2f, rowBaseY, wPhDate - 4f, 9f, textPaint)
                    drawFittedCenteredText(canvas, holidayDayText, xPhDay + wPhDay / 2f, rowBaseY, wPhDay - 4f, 8.8f, textPaint)

                    textPaint.typeface = if (entry.isAvailed) tiroBoldFont else tiroFont
                    textPaint.color = if (entry.isAvailed) availedGreenColor else orangeColor
                    drawFittedCenteredText(canvas, availedDateText, xPhAvailedDate + wPhAvailedDate / 2f, rowBaseY, wPhAvailedDate - 4f, 9f, textPaint)
                    textPaint.typeface = tiroFont
                    textPaint.color = if (entry.isAvailed) Color.BLACK else mutedTextColor
                    drawFittedCenteredText(canvas, availedDayText, xPhAvailedDay + wPhAvailedDay / 2f, rowBaseY, wPhAvailedDay - 4f, 8.8f, textPaint)

                    y += phRowH
                }
            }

            val phAvailedTotal = summary.holidays.count { it.isAvailed }
            val phRemainingTotal = (summary.holidays.size - phAvailedTotal).coerceAtLeast(0)
            y += 10f
            if (y + 34f > 790f) {
                y = startNewPage(isContinuation = true)
            }
            val phSummaryBoxRect = RectF(margin, y, rightMargin, y + 26f)
            fillPaint.color = lightOrangeFill
            canvas.drawRoundRect(phSummaryBoxRect, 8f, 8f, fillPaint)
            strokePaint.color = orangeColor
            strokePaint.strokeWidth = 1.1f
            canvas.drawRoundRect(phSummaryBoxRect, 8f, 8f, strokePaint)

            textPaint.typeface = tiroBoldFont
            textPaint.color = darkNavyColor
            textPaint.textSize = 10.2f
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(
                "Public Holiday Total : ${summary.holidays.size}    |    Availed Leave : $phAvailedTotal    |    Remaining Leave : $phRemainingTotal",
                centerX,
                y + 16.5f,
                textPaint
            )
            y += 38f

            // --- SECTION 2: SPECIAL LEAVE DETAILS (01 to 10) ---
            val specialHeaderAndTableHeight = 16f + 22f + (10 * 19f) + 38f // 266f
            if (y + specialHeaderAndTableHeight > 745f) {
                y = startNewPage(isContinuation = true)
            }

            textPaint.typeface = tiroBoldFont
            textPaint.color = navyColor
            textPaint.textSize = 11.5f
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(
                "2. Special Leave Details",
                margin,
                y + 10f,
                textPaint
            )
            y += 16f

            // Special Leave Columns sum = 531f
            val wSpSr = 38f
            val wSpType = 163f
            val wSpDate = 115f
            val wSpDay = 130f
            val wSpStatus = contentWidth - (wSpSr + wSpType + wSpDate + wSpDay) // 85f

            val xSpSr = margin
            val xSpType = xSpSr + wSpSr
            val xSpDate = xSpType + wSpType
            val xSpDay = xSpDate + wSpDate
            val xSpStatus = xSpDay + wSpDay

            val spHeaderH = 22f
            fillPaint.color = navyColor
            canvas.drawRect(margin, y, rightMargin, y + spHeaderH, fillPaint)
            strokePaint.color = Color.BLACK
            strokePaint.strokeWidth = 0.9f
            canvas.drawRect(margin, y, rightMargin, y + spHeaderH, strokePaint)
            listOf(xSpType, xSpDate, xSpDay, xSpStatus).forEach { colX ->
                canvas.drawLine(colX, y, colX, y + spHeaderH, strokePaint)
            }

            textPaint.typeface = tiroBoldFont
            textPaint.color = Color.WHITE
            val spHeadBase = y + 14.5f
            drawFittedCenteredText(canvas, "Sr. No.", xSpSr + wSpSr / 2f, spHeadBase, wSpSr - 4f, 9f, textPaint)
            drawFittedCenteredText(canvas, "Special Leave", xSpType + wSpType / 2f, spHeadBase, wSpType - 6f, 9.5f, textPaint)
            drawFittedCenteredText(canvas, "Leave Availed Date", xSpDate + wSpDate / 2f, spHeadBase, wSpDate - 6f, 9.5f, textPaint)
            drawFittedCenteredText(canvas, "Day", xSpDay + wSpDay / 2f, spHeadBase, wSpDay - 6f, 9.5f, textPaint)
            drawFittedCenteredText(canvas, "Status", xSpStatus + wSpStatus / 2f, spHeadBase, wSpStatus - 6f, 9.5f, textPaint)
            y += spHeaderH

            val spRowH = 19f
            summary.specialLeaves.forEachIndexed { idx, slot ->
                if (idx % 2 == 1) {
                    fillPaint.color = lightRowTint
                    canvas.drawRect(margin, y, rightMargin, y + spRowH, fillPaint)
                }
                strokePaint.color = Color.BLACK
                strokePaint.strokeWidth = 0.75f
                canvas.drawRect(margin, y, rightMargin, y + spRowH, strokePaint)
                listOf(xSpType, xSpDate, xSpDay, xSpStatus).forEach { colX ->
                    canvas.drawLine(colX, y, colX, y + spRowH, strokePaint)
                }

                val rowBase = y + 13f
                val srNoStr = String.format(Locale.US, "%02d", slot.slotNumber)
                val dateStr = slot.availedDate.ifBlank { "-" }
                val dayStr = if (slot.isAvailed) {
                    slot.dayMarathi.ifBlank {
                        getMarathiWeekDay(slot.dayEnglish)
                    }.ifBlank { "-" }
                } else {
                    "-"
                }
                val statusStr = if (slot.isAvailed) "Availed" else "Available"

                textPaint.typeface = tiroFont
                textPaint.color = Color.BLACK
                drawFittedCenteredText(canvas, srNoStr, xSpSr + wSpSr / 2f, rowBase, wSpSr - 4f, 9.2f, textPaint)
                drawFittedLeftText(canvas, slot.label, xSpType + 8f, rowBase, wSpType - 14f, 9.4f, textPaint)

                textPaint.typeface = if (slot.isAvailed) tiroBoldFont else tiroFont
                textPaint.color = if (slot.isAvailed) darkNavyColor else mutedTextColor
                drawFittedCenteredText(canvas, dateStr, xSpDate + wSpDate / 2f, rowBase, wSpDate - 6f, 9.2f, textPaint)

                textPaint.typeface = tiroFont
                textPaint.color = if (slot.isAvailed) Color.BLACK else mutedTextColor
                drawFittedCenteredText(canvas, dayStr, xSpDay + wSpDay / 2f, rowBase, wSpDay - 6f, 9f, textPaint)

                textPaint.typeface = if (slot.isAvailed) tiroBoldFont else tiroFont
                textPaint.color = if (slot.isAvailed) orangeColor else availedGreenColor
                drawFittedCenteredText(canvas, statusStr, xSpStatus + wSpStatus / 2f, rowBase, wSpStatus - 6f, 9f, textPaint)

                y += spRowH
            }

            // Summary Pill (Special Leave Total: 10 | Availed Leave | Remaining Leave)
            y += 12f
            val summaryBoxRect = RectF(margin, y, rightMargin, y + 26f)
            fillPaint.color = lightOrangeFill
            canvas.drawRoundRect(summaryBoxRect, 8f, 8f, fillPaint)
            strokePaint.color = orangeColor
            strokePaint.strokeWidth = 1.1f
            canvas.drawRoundRect(summaryBoxRect, 8f, 8f, strokePaint)

            textPaint.typeface = tiroBoldFont
            textPaint.color = darkNavyColor
            textPaint.textSize = 10.2f
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(
                "Special Leave Total : ${summary.totalSpecialLeaves}    |    Availed Leave : ${summary.availedSpecialLeaves}    |    Remaining Leave : ${summary.remainingSpecialLeaves}",
                centerX,
                y + 16.5f,
                textPaint
            )

            textPaint.typeface = tiroFont
            textPaint.color = mutedTextColor
            textPaint.textSize = 8.8f
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("Page $currentPageNumber", rightMargin, 829f, textPaint)

            pdfDocument.finishPage(currentPage)
        } finally {
            logoBitmap?.recycle()
        }

        val dir = File(context.cacheDir, "reports_pdf")
        if (!dir.exists()) dir.mkdirs()
        val empSuffix = buildEmployeeFileSuffix(EmployeeNameMapper.toEnglishDisplayName(summary.employeeName))
        val safeYear = summary.yearKey.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "${safeYear}${empSuffix}_Public_Holiday_Special_Leave.pdf")
        FileOutputStream(file).use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }
}
