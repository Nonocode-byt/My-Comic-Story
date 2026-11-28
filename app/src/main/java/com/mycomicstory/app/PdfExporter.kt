package com.mycomicstory.app

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import java.io.IOException
import kotlin.math.min

object PdfExporter {
    fun write(
        context: Context,
        uri: Uri,
        project: StoryProject,
        chapters: List<StoryChapter>,
        watermarkEnabled: Boolean = true,
        watermarkPosition: String = "أسفل اليمين",
        watermarkSize: String = "متوسط",
        watermarkOpacity: Int = 40
    ) {
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 48f
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            textSize = 12f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(35, 55, 80)
            textSize = 23f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.DKGRAY
            textSize = 11f
        }
        var pageNumber = 0
        fun newPage(): Pair<PdfDocument.Page, Canvas> {
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = document.startPage(info)
            return page to page.canvas
        }
        fun applyWatermark(canvas: Canvas) {
            if (!watermarkEnabled || project.author.isBlank()) return
            val textSize = when (watermarkSize) {
                "صغير" -> 12f
                "كبير" -> 22f
                else -> 16f
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.GRAY
                alpha = watermarkOpacity.coerceIn(10, 90) * 255 / 100
                this.textSize = textSize
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
            }
            val label = project.author
            val pad = 28f
            val x = when (watermarkPosition) {
                "أسفل اليسار", "أعلى اليسار" -> pad
                else -> pageWidth - pad - paint.measureText(label)
            }.coerceIn(8f, pageWidth - paint.measureText(label) - 8f)
            val y = when (watermarkPosition) {
                "أعلى اليمين", "أعلى اليسار" -> pad + textSize
                else -> pageHeight - pad
            }
            canvas.drawText(label, x, y, paint)
        }
        try {
            val (coverPage, coverCanvas) = newPage()
            coverCanvas.drawColor(android.graphics.Color.rgb(37, 65, 78))
            if (project.coverImageUri.isNotBlank()) {
                try {
                    context.contentResolver.openInputStream(Uri.parse(project.coverImageUri))?.use { input ->
                        BitmapFactory.decodeStream(input)?.let { bitmap ->
                            val scale = min(pageWidth.toFloat() / bitmap.width, pageHeight.toFloat() / bitmap.height)
                            val w = bitmap.width * scale
                            val h = bitmap.height * scale
                            val dest = RectF((pageWidth - w) / 2f, (pageHeight - h) / 2f, (pageWidth + w) / 2f, (pageHeight + h) / 2f)
                            coverCanvas.drawBitmap(bitmap, null, dest, Paint(Paint.ANTI_ALIAS_FLAG))
                            bitmap.recycle()
                        }
                    }
                } catch (_: Exception) { }
            }
            val overlay = Paint().apply { color = 0x99000000.toInt() }
            coverCanvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), overlay)
            val coverTitle = headingPaint.apply { color = android.graphics.Color.WHITE; textSize = 34f }
            val title = project.title.ifBlank { "Untitled Story" }
            drawCentered(coverCanvas, title, pageWidth / 2f, 360f, coverTitle, pageWidth - 90f)
            val authorPaint = smallPaint.apply { color = android.graphics.Color.WHITE; textSize = 18f }
            drawCentered(coverCanvas, "by " + project.author, pageWidth / 2f, 430f, authorPaint, pageWidth - 90f)
            applyWatermark(coverCanvas)
            document.finishPage(coverPage)

            var pagePair = newPage()
            var page = pagePair.first
            var canvas = pagePair.second
            var y = 64f
            fun finishAndContinue() {
                applyWatermark(canvas)
                document.finishPage(page)
                pagePair = newPage()
                page = pagePair.first
                canvas = pagePair.second
                y = 64f
            }
            fun drawParagraph(text: String, paint: Paint, lineHeight: Float) {
                val maxWidth = pageWidth - margin * 2
                text.split("\n").forEach { paragraph ->
                    if (paragraph.isBlank()) {
                        y += lineHeight
                    } else {
                        var line = ""
                        paragraph.split(Regex("\\s+")).forEach { word ->
                            val candidate = if (line.isEmpty()) word else "$line $word"
                            if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                                if (y > pageHeight - 64f) finishAndContinue()
                                canvas.drawText(line, margin, y, paint)
                                y += lineHeight
                                line = word
                            } else line = candidate
                        }
                        if (y > pageHeight - 64f) finishAndContinue()
                        canvas.drawText(line, margin, y, paint)
                        y += lineHeight + 5f
                    }
                }
            }
            drawParagraph(title, headingPaint, 30f)
            drawParagraph("by " + project.author, smallPaint, 18f)
            y += 18f
            drawParagraph("Story manuscript", headingPaint, 28f)
            if (project.storyText.isNotBlank()) drawParagraph(project.storyText, bodyPaint, 17f)
            chapters.forEachIndexed { index, chapter ->
                y += 18f
                drawParagraph(chapter.title.ifBlank { "Chapter \${index + 1}" }, headingPaint, 28f)
                if (chapter.content.isNotBlank()) drawParagraph(chapter.content, bodyPaint, 17f)
            }
            applyWatermark(canvas)
            document.finishPage(page)
            context.contentResolver.openOutputStream(uri)?.use { output ->
                document.writeTo(output)
            } ?: throw IOException("Unable to open destination file")
        } finally {
            document.close()
        }
    }

    private fun drawCentered(canvas: Canvas, text: String, centerX: Float, y: Float, paint: Paint, maxWidth: Float) {
        val words = text.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var line = ""
        words.forEach { word ->
            val next = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(next) > maxWidth && line.isNotEmpty()) {
                lines += line
                line = word
            } else line = next
        }
        if (line.isNotEmpty()) lines += line
        lines.forEachIndexed { index, value ->
            canvas.drawText(value, centerX - paint.measureText(value) / 2f, y + index * (paint.textSize + 10f), paint)
        }
    }
}
