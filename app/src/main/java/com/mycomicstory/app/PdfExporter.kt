package com.mycomicstory.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.graphics.withSave
import java.io.IOException
import kotlin.math.min

object PdfExporter {
    fun write(context: Context, uri: Uri, project: StoryProject, chapters: List<StoryChapter>) {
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
            document.finishPage(coverPage)

            var pagePair = newPage()
            var page = pagePair.first
            var canvas = pagePair.second
            var y = 64f
            fun finishAndContinue() {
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
                drawParagraph(chapter.title.ifBlank { "Chapter ${index + 1}" }, headingPaint, 28f)
                if (chapter.content.isNotBlank()) drawParagraph(chapter.content, bodyPaint, 17f)
            }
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
