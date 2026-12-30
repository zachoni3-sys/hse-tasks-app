package dz.hse.tasks.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import dz.hse.tasks.data.AlgerianLocale
import dz.hse.tasks.data.MonthlyReportData
import dz.hse.tasks.data.WorkScheduleSettings
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MonthlyReportPdfGenerator {
    private const val PAGE_WIDTH = 595 // A4 points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 32f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    private val COLOR_NAVY = Color.parseColor("#0F2942")
    private val COLOR_NAVY_SOFT = Color.parseColor("#1D4367")
    private val COLOR_EMERALD = Color.parseColor("#059669")
    private val COLOR_AMBER = Color.parseColor("#D97706")
    private val COLOR_CRIMSON = Color.parseColor("#DC2626")
    private val COLOR_BLUE = Color.parseColor("#2563EB")
    private val COLOR_TEXT_PRIMARY = Color.parseColor("#0F172A")
    private val COLOR_TEXT_SECONDARY = Color.parseColor("#475569")
    private val COLOR_BORDER = Color.parseColor("#CBD5E1")
    private val COLOR_BG_LIGHT = Color.parseColor("#F8FAFC")
    private val COLOR_BG_ALT = Color.parseColor("#F1F5F9")

    fun generateMonthlyPdf(
        context: Context,
        report: MonthlyReportData,
        settings: WorkScheduleSettings
    ): File {
        val doc = PdfDocument()
        val nowStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date())
        val monthTitle = AlgerianLocale.monthLabelFull(report.year, report.month)

        var pageNum = 1
        val createdPages = mutableListOf<PdfDocument.Page>()
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas
        var y = MARGIN

        fun finishCurrentPage() {
            drawPageFooter(canvas, pageNum, nowStr)
            doc.finishPage(page)
            createdPages.add(page)
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_HEIGHT - 56f) {
                finishCurrentPage()
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
                page = doc.startPage(pageInfo)
                canvas = page.canvas
                y = MARGIN
                drawMiniHeader(canvas, monthTitle, settings.factoryName)
                y += 30f
            }
        }

        // === Page 1 Hero Banner ===
        val bannerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 92f)
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY }
        canvas.drawRoundRect(bannerRect, 10f, 10f, bannerPaint)

        // Emerald accent bar on the right (RTL start)
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_EMERALD }
        canvas.drawRoundRect(
            RectF(PAGE_WIDTH - MARGIN - 8f, y, PAGE_WIDTH - MARGIN, y + 92f),
            4f, 4f, accentPaint
        )

        drawRtlText(
            canvas,
            text = "الحصيلة الشهرية — Bilan Mensuel HSE",
            xRight = PAGE_WIDTH - MARGIN - 20f,
            yTop = y + 14f,
            maxWidth = (CONTENT_WIDTH - 36f).toInt(),
            textSize = 18f,
            color = Color.WHITE,
            bold = true
        )
        drawRtlText(
            canvas,
            text = settings.factoryName.ifBlank { "مصلحة الوقاية والأمن الصناعي (Service HSE)" },
            xRight = PAGE_WIDTH - MARGIN - 20f,
            yTop = y + 40f,
            maxWidth = (CONTENT_WIDTH - 36f).toInt(),
            textSize = 11.5f,
            color = Color.parseColor("#CBD5E1"),
            bold = false
        )
        val metaLine = buildString {
            append("الفترة: $monthTitle")
            if (settings.supervisorName.isNotBlank()) append("   |   المسؤول: ${settings.supervisorName}")
            append("   |   تاريخ الإصدار: $nowStr")
        }
        drawRtlText(
            canvas,
            text = metaLine,
            xRight = PAGE_WIDTH - MARGIN - 20f,
            yTop = y + 63f,
            maxWidth = (CONTENT_WIDTH - 36f).toInt(),
            textSize = 9.5f,
            color = Color.parseColor("#93C5FD"),
            bold = false
        )
        y += 108f

        // === KPI Summary Row (4 cards) ===
        val gap = 8f
        val cardW = (CONTENT_WIDTH - gap * 3) / 4f
        val kpis = listOf(
            Triple("إجمالي المهام", "${report.totalTasks}", COLOR_NAVY),
            Triple("مكتملة (100%)", "${report.completedTasks}", COLOR_EMERALD),
            Triple("قيد الإنجاز", "${report.inProgressTasks}", COLOR_BLUE),
            Triple("لم تبدأ", "${report.notStartedTasks}", COLOR_AMBER)
        )
        kpis.forEachIndexed { idx, (label, value, color) ->
            // Draw RTL: index 0 on the right
            val left = PAGE_WIDTH - MARGIN - cardW * (idx + 1) - gap * idx
            val rect = RectF(left, y, left + cardW, y + 62f)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = COLOR_BG_LIGHT }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f
                this.color = COLOR_BORDER
            }
            canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
            canvas.drawRoundRect(rect, 8f, 8f, strokePaint)

            // Top color strip
            val strip = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
            canvas.drawRoundRect(RectF(left + 1f, y + 1f, left + cardW - 1f, y + 5f), 2f, 2f, strip)

            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(value, left + cardW / 2f, y + 32f, valPaint)

            drawRtlCentered(
                canvas,
                text = label,
                centerX = left + cardW / 2f,
                yTop = y + 39f,
                maxWidth = (cardW - 8f).toInt(),
                textSize = 9.5f,
                color = COLOR_TEXT_SECONDARY
            )
        }
        y += 74f

        // === Overall Progress Bar Box ===
        val progBox = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 48f)
        canvas.drawRoundRect(
            progBox,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EFF6FF") }
        )
        canvas.drawRoundRect(
            progBox,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f
                color = Color.parseColor("#BFDBFE")
            }
        )
        val summaryLine = "معدل الإكمال الكلي: ${"%.1f".format(Locale.US, report.completionRate)}%   •   متوسط تقدم الأشغال: ${"%.1f".format(Locale.US, report.averageProgress)}%   •   متأخرة: ${report.overdueTasks}   •   التحديثات المسجلة: ${report.totalLogEntries}"
        drawRtlText(
            canvas,
            text = summaryLine,
            xRight = PAGE_WIDTH - MARGIN - 12f,
            yTop = y + 9f,
            maxWidth = (CONTENT_WIDTH - 24f).toInt(),
            textSize = 10f,
            color = COLOR_NAVY,
            bold = true
        )
        val barBg = RectF(MARGIN + 12f, y + 29f, PAGE_WIDTH - MARGIN - 12f, y + 38f)
        canvas.drawRoundRect(
            barBg, 4f, 4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DBEAFE") }
        )
        val ratio = (report.averageProgress / 100f).coerceIn(0f, 1f)
        if (ratio > 0f) {
            val fillWidth = (barBg.width() * ratio)
            val barFill = RectF(barBg.right - fillWidth, barBg.top, barBg.right, barBg.bottom)
            canvas.drawRoundRect(
                barFill, 4f, 4f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (report.averageProgress >= 80f) COLOR_EMERALD else COLOR_BLUE
                }
            )
        }
        y += 64f

        // === Category Breakdown Section ===
        if (report.categoryStats.isNotEmpty()) {
            ensureSpace(40f + report.categoryStats.size * 24f)
            y = drawSectionHeading(canvas, "توزيع الأشغال حسب المجال (Par Catégorie HSE)", y)

            // Table header
            drawRect(canvas, MARGIN, y, CONTENT_WIDTH, 22f, COLOR_NAVY_SOFT)
            drawRtlText(canvas, "المجال / Catégorie", PAGE_WIDTH - MARGIN - 8f, y + 5f, 210, 9.5f, Color.WHITE, true)
            drawRtlCentered(canvas, "العدد", MARGIN + 275f, y + 5f, 50, 9.5f, Color.WHITE, true)
            drawRtlCentered(canvas, "مكتملة", MARGIN + 220f, y + 5f, 55, 9.5f, Color.WHITE, true)
            drawRtlCentered(canvas, "متوسط التقدم", MARGIN + 100f, y + 5f, 160, 9.5f, Color.WHITE, true)
            y += 22f

            report.categoryStats.forEachIndexed { idx, stat ->
                ensureSpace(24f)
                val bg = if (idx % 2 == 0) Color.WHITE else COLOR_BG_LIGHT
                drawRect(canvas, MARGIN, y, CONTENT_WIDTH, 22f, bg)
                drawLine(canvas, MARGIN, y + 22f, PAGE_WIDTH - MARGIN, y + 22f, COLOR_BORDER, 0.5f)

                drawRtlText(
                    canvas,
                    text = "${stat.category.labelAr} (${stat.category.labelFr})",
                    xRight = PAGE_WIDTH - MARGIN - 8f,
                    yTop = y + 5f,
                    maxWidth = 220,
                    textSize = 9f,
                    color = COLOR_TEXT_PRIMARY,
                    bold = false
                )
                drawRtlCentered(canvas, "${stat.total}", MARGIN + 275f, y + 5f, 50, 9f, COLOR_TEXT_PRIMARY, true)
                drawRtlCentered(canvas, "${stat.completed}", MARGIN + 220f, y + 5f, 55, 9f, COLOR_EMERALD, true)

                // Mini bar
                val miniLeft = MARGIN + 48f
                val miniRight = MARGIN + 170f
                val miniBg = RectF(miniLeft, y + 8f, miniRight, y + 14f)
                canvas.drawRoundRect(miniBg, 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0") })
                val r = (stat.averageProgress / 100f).coerceIn(0f, 1f)
                if (r > 0f) {
                    val fw = miniBg.width() * r
                    canvas.drawRoundRect(
                        RectF(miniBg.right - fw, miniBg.top, miniBg.right, miniBg.bottom),
                        3f, 3f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = stat.category.colorHex.toInt() }
                    )
                }
                val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_TEXT_PRIMARY
                    textSize = 8.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText("${stat.averageProgress.toInt()}%", MARGIN + 40f, y + 14.5f, pctPaint)

                y += 22f
            }
            y += 14f
        }

        // === Detailed Tasks Table ===
        ensureSpace(50f)
        y = drawSectionHeading(canvas, "التفاصيل الكاملة للمهام والأشغال (${report.tasks.size})", y)

        if (report.tasks.isEmpty()) {
            drawRtlText(
                canvas,
                text = "لا توجد مهام مسجلة خلال هذا الشهر.",
                xRight = PAGE_WIDTH - MARGIN - 10f,
                yTop = y + 6f,
                maxWidth = CONTENT_WIDTH.toInt() - 20,
                textSize = 10.5f,
                color = COLOR_TEXT_SECONDARY,
                bold = false
            )
            y += 30f
        } else {
            val drawTaskTableHeader = {
                drawRect(canvas, MARGIN, y, CONTENT_WIDTH, 24f, COLOR_NAVY)
                drawRtlText(canvas, "المهمة والتفاصيل", PAGE_WIDTH - MARGIN - 6f, y + 6f, 200, 9f, Color.WHITE, true)
                drawRtlCentered(canvas, "المنطقة", MARGIN + 272f, y + 6f, 92, 9f, Color.WHITE, true)
                drawRtlCentered(canvas, "الأولوية", MARGIN + 190f, y + 6f, 68, 9f, Color.WHITE, true)
                drawRtlCentered(canvas, "الحالة", MARGIN + 120f, y + 6f, 70, 9f, Color.WHITE, true)
                drawRtlCentered(canvas, "التقدم", MARGIN + 45f, y + 6f, 64, 9f, Color.WHITE, true)
                y += 24f
            }
            drawTaskTableHeader()

            report.tasks.forEachIndexed { idx, task ->
                val titleText = "${idx + 1}. ${task.title}"
                val subText = buildString {
                    append("${task.category.labelAr} (${task.category.code})")
                    if (task.assignee.isNotBlank()) append(" • ${task.assignee}")
                    if (task.notes.isNotBlank()) append("\nملاحظة: ${task.notes}")
                }
                val titleLayout = makeRtlLayout(titleText, 198, 9.2f, COLOR_TEXT_PRIMARY, true)
                val subLayout = makeRtlLayout(subText, 198, 7.8f, COLOR_TEXT_SECONDARY, false)
                val zoneLayout = makeRtlLayout(
                    task.zone.ifBlank { "—" },
                    92,
                    8.2f,
                    COLOR_TEXT_SECONDARY,
                    false,
                    Layout.Alignment.ALIGN_CENTER
                )

                val rowHeight = maxOf(34f, titleLayout.height + subLayout.height + 12f, zoneLayout.height + 12f)
                if (y + rowHeight > PAGE_HEIGHT - 56f) {
                    finishCurrentPage()
                    pageNum++
                    pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
                    page = doc.startPage(pageInfo)
                    canvas = page.canvas
                    y = MARGIN
                    drawMiniHeader(canvas, monthTitle, settings.factoryName)
                    y += 30f
                    drawTaskTableHeader()
                }

                val bg = if (idx % 2 == 0) Color.WHITE else COLOR_BG_ALT
                drawRect(canvas, MARGIN, y, CONTENT_WIDTH, rowHeight, bg)
                drawLine(canvas, MARGIN, y + rowHeight, PAGE_WIDTH - MARGIN, y + rowHeight, COLOR_BORDER, 0.5f)

                // Title & subtitle (right column)
                canvas.save()
                canvas.translate(PAGE_WIDTH - MARGIN - 6f - 198f, y + 5f)
                titleLayout.draw(canvas)
                canvas.translate(0f, titleLayout.height + 2f)
                subLayout.draw(canvas)
                canvas.restore()

                // Zone column
                canvas.save()
                canvas.translate(MARGIN + 272f - 46f, y + (rowHeight - zoneLayout.height) / 2f)
                zoneLayout.draw(canvas)
                canvas.restore()

                // Priority
                drawRtlCentered(
                    canvas,
                    text = task.priority.labelAr,
                    centerX = MARGIN + 190f,
                    yTop = y + rowHeight / 2f - 6f,
                    maxWidth = 66,
                    textSize = 8.5f,
                    color = task.priority.colorHex.toInt(),
                    bold = true
                )

                // Status + completion date
                val statusColor = when {
                    task.isCompleted -> COLOR_EMERALD
                    task.progress > 0 -> COLOR_BLUE
                    else -> COLOR_AMBER
                }
                val statusStr = if (task.completedAtMillis != null) {
                    val d = SimpleDateFormat("dd/MM", Locale.US).format(Date(task.completedAtMillis))
                    "${task.status.labelAr}\n($d)"
                } else task.status.labelAr
                drawRtlCentered(
                    canvas,
                    text = statusStr,
                    centerX = MARGIN + 120f,
                    yTop = y + rowHeight / 2f - (if (task.completedAtMillis != null) 11f else 6f),
                    maxWidth = 70,
                    textSize = 8f,
                    color = statusColor,
                    bold = true
                )

                // Progress %
                drawRtlCentered(
                    canvas,
                    text = "${task.progress}%",
                    centerX = MARGIN + 45f,
                    yTop = y + rowHeight / 2f - 7f,
                    maxWidth = 60,
                    textSize = 10.5f,
                    color = statusColor,
                    bold = true
                )

                y += rowHeight
            }
        }

        // === Progress Logs Summary ===
        val tasksWithLogs = report.tasks.filter { report.logsByTask[it.id].orEmpty().isNotEmpty() }
        if (tasksWithLogs.isNotEmpty()) {
            y += 16f
            ensureSpace(55f)
            y = drawSectionHeading(canvas, "سجل التحديثات ونسب التقدم (Historique d'avancement)", y)
            val dateFmt = SimpleDateFormat("dd/MM HH:mm", Locale.US)

            tasksWithLogs.forEach { task ->
                val logs = report.logsByTask[task.id].orEmpty().take(5)
                ensureSpace(26f + logs.size * 15f)
                drawRtlText(
                    canvas,
                    text = "• ${task.title} [${task.progress}%]",
                    xRight = PAGE_WIDTH - MARGIN - 6f,
                    yTop = y + 2f,
                    maxWidth = (CONTENT_WIDTH - 12f).toInt(),
                    textSize = 9.2f,
                    color = COLOR_NAVY,
                    bold = true
                )
                y += 16f
                logs.forEach { log ->
                    ensureSpace(16f)
                    val line = "${dateFmt.format(Date(log.timestampMillis))}  |  ${log.oldProgress}% ← ${log.newProgress}%  |  ${log.note}"
                    val layout = makeRtlLayout(line, (CONTENT_WIDTH - 24f).toInt(), 8.2f, COLOR_TEXT_SECONDARY, false)
                    canvas.save()
                    canvas.translate(MARGIN + 8f, y)
                    layout.draw(canvas)
                    canvas.restore()
                    y += layout.height + 3f
                }
                y += 6f
            }
        }

        // === Signature Block ===
        ensureSpace(78f)
        y += 18f
        drawLine(canvas, MARGIN, y, PAGE_WIDTH - MARGIN, y, COLOR_BORDER, 0.8f)
        y += 12f
        val sigBoxW = 210f
        // Right box: HSE Supervisor
        drawRtlCentered(
            canvas,
            text = "مسؤول مصلحة الوقاية والأمن\nResponsable Service HSE",
            centerX = PAGE_WIDTH - MARGIN - sigBoxW / 2f,
            yTop = y,
            maxWidth = sigBoxW.toInt(),
            textSize = 9.5f,
            color = COLOR_NAVY,
            bold = true
        )
        // Left box: Factory Management
        drawRtlCentered(
            canvas,
            text = "إدارة المصنع / الختم والتوقيع\nDirection de l'usine — Visa",
            centerX = MARGIN + sigBoxW / 2f,
            yTop = y,
            maxWidth = sigBoxW.toInt(),
            textSize = 9.5f,
            color = COLOR_NAVY,
            bold = true
        )
        y += 40f
        drawRtlCentered(
            canvas,
            text = settings.supervisorName.ifBlank { "........................" },
            centerX = PAGE_WIDTH - MARGIN - sigBoxW / 2f,
            yTop = y,
            maxWidth = sigBoxW.toInt(),
            textSize = 9f,
            color = COLOR_TEXT_SECONDARY,
            bold = false
        )
        drawRtlCentered(
            canvas,
            text = "........................",
            centerX = MARGIN + sigBoxW / 2f,
            yTop = y,
            maxWidth = sigBoxW.toInt(),
            textSize = 9f,
            color = COLOR_TEXT_SECONDARY,
            bold = false
        )

        finishCurrentPage()

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val fileName = "HSE_Bilan_${report.year}_${"%02d".format(report.month)}.pdf"
        val outFile = File(reportsDir, fileName)
        FileOutputStream(outFile).use { fos ->
            doc.writeTo(fos)
        }
        doc.close()
        return outFile
    }

    fun sharePdf(context: Context, pdfFile: File, report: MonthlyReportData) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val monthTitle = AlgerianLocale.monthLabelFull(report.year, report.month)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "الحصيلة الشهرية HSE - $monthTitle")
            putExtra(
                Intent.EXTRA_TEXT,
                "مرفق الحصيلة الشهرية لمصلحة الوقاية والأمن لشهر $monthTitle (المهام: ${report.totalTasks}، المكتملة: ${report.completedTasks}، متوسط التقدم: ${report.averageProgress.toInt()}%)."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "مشاركة الحصيلة الشهرية PDF"))
    }

    fun shareTextSummary(context: Context, report: MonthlyReportData, settings: WorkScheduleSettings) {
        val monthTitle = AlgerianLocale.monthLabelFull(report.year, report.month)
        val body = buildString {
            appendLine("📋 الحصيلة الشهرية — Bilan Mensuel HSE")
            appendLine("المصلحة: ${settings.factoryName}")
            if (settings.supervisorName.isNotBlank()) appendLine("المسؤول: ${settings.supervisorName}")
            appendLine("الشهر: $monthTitle")
            appendLine("────────────────────────")
            appendLine("• إجمالي المهام: ${report.totalTasks}")
            appendLine("• مكتملة (100%): ${report.completedTasks}")
            appendLine("• قيد الإنجاز: ${report.inProgressTasks}")
            appendLine("• لم تبدأ: ${report.notStartedTasks}")
            appendLine("• معدل الإكمال: ${"%.1f".format(Locale.US, report.completionRate)}%")
            appendLine("• متوسط التقدم: ${"%.1f".format(Locale.US, report.averageProgress)}%")
            appendLine("────────────────────────")
            report.tasks.forEachIndexed { i, t ->
                val icon = when {
                    t.isCompleted -> "✅"
                    t.progress > 0 -> "🔄"
                    else -> "⏳"
                }
                appendLine("${i + 1}. $icon [${t.progress}%] ${t.title}")
                if (t.zone.isNotBlank()) appendLine("   المكان: ${t.zone} | المجال: ${t.category.labelAr}")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "الحصيلة الشهرية HSE - $monthTitle")
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة ملخص الحصيلة"))
    }

    private fun drawMiniHeader(canvas: Canvas, monthTitle: String, factoryName: String) {
        drawRect(canvas, MARGIN, MARGIN, CONTENT_WIDTH, 20f, COLOR_NAVY_SOFT)
        drawRtlText(
            canvas,
            text = "$factoryName — حصيلة $monthTitle",
            xRight = PAGE_WIDTH - MARGIN - 8f,
            yTop = MARGIN + 4f,
            maxWidth = (CONTENT_WIDTH - 16f).toInt(),
            textSize = 9f,
            color = Color.WHITE,
            bold = true
        )
    }

    private fun drawPageFooter(canvas: Canvas, pageNum: Int, nowStr: String) {
        val fy = PAGE_HEIGHT - 32f
        drawLine(canvas, MARGIN, fy, PAGE_WIDTH - MARGIN, fy, COLOR_BORDER, 0.6f)
        drawRtlText(
            canvas,
            text = "صفحة $pageNum  •  تطبيق الوقاية والأمن HSE  •  $nowStr",
            xRight = PAGE_WIDTH - MARGIN,
            yTop = fy + 6f,
            maxWidth = CONTENT_WIDTH.toInt(),
            textSize = 8.2f,
            color = COLOR_TEXT_SECONDARY,
            bold = false
        )
    }

    private fun drawSectionHeading(canvas: Canvas, title: String, y: Float): Float {
        drawRect(canvas, PAGE_WIDTH - MARGIN - 5f, y + 2f, 5f, 16f, COLOR_EMERALD)
        drawRtlText(
            canvas,
            text = title,
            xRight = PAGE_WIDTH - MARGIN - 11f,
            yTop = y + 1f,
            maxWidth = (CONTENT_WIDTH - 14f).toInt(),
            textSize = 11.5f,
            color = COLOR_NAVY,
            bold = true
        )
        return y + 24f
    }

    private fun drawRect(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, color: Int) {
        canvas.drawRect(x, y, x + w, y + h, Paint().apply { this.color = color })
    }

    private fun drawLine(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, color: Int, width: Float) {
        canvas.drawLine(x1, y1, x2, y2, Paint().apply {
            this.color = color
            strokeWidth = width
        })
    }

    private fun makeRtlLayout(
        text: String,
        widthPx: Int,
        textSize: Float,
        color: Int,
        bold: Boolean,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): StaticLayout {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            this.typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(10))
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(1.5f, 1.0f)
            .setIncludePad(false)
            .build()
    }

    private fun drawRtlText(
        canvas: Canvas,
        text: String,
        xRight: Float,
        yTop: Float,
        maxWidth: Int,
        textSize: Float,
        color: Int,
        bold: Boolean
    ) {
        val layout = makeRtlLayout(text, maxWidth, textSize, color, bold)
        canvas.save()
        canvas.translate(xRight - maxWidth, yTop)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawRtlCentered(
        canvas: Canvas,
        text: String,
        centerX: Float,
        yTop: Float,
        maxWidth: Int,
        textSize: Float,
        color: Int,
        bold: Boolean = false
    ) {
        val layout = makeRtlLayout(text, maxWidth, textSize, color, bold, Layout.Alignment.ALIGN_CENTER)
        canvas.save()
        canvas.translate(centerX - maxWidth / 2f, yTop)
        layout.draw(canvas)
        canvas.restore()
    }
}
