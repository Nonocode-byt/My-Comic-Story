package com.mycomicstory.app

import android.content.Context
import android.net.Uri
import java.io.IOException
import java.util.Locale
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Creates a standards-based EPUB 3 package. The EPUB is a reflowable ebook;
 * PDF watermark settings are intentionally not applied to this format.
 */
object EpubExporter {
    fun write(
        context: Context,
        destination: Uri,
        project: StoryProject,
        chapters: List<StoryChapter>
    ) {
        val title = project.title.ifBlank { "Untitled Story" }
        val cover = readCover(context, project.coverImageUri)
        context.contentResolver.openOutputStream(destination)?.use { raw ->
            ZipOutputStream(raw).use { zip ->
                val mimeBytes = "application/epub+zip".toByteArray(Charsets.US_ASCII)
                val mimeEntry = ZipEntry("mimetype").apply {
                    method = ZipEntry.STORED
                    size = mimeBytes.size.toLong()
                    compressedSize = mimeBytes.size.toLong()
                    crc = CRC32().apply { update(mimeBytes) }.value
                }
                zip.putNextEntry(mimeEntry)
                zip.write(mimeBytes)
                zip.closeEntry()

                putText(zip, "META-INF/container.xml", containerXml())
                putText(zip, "OEBPS/styles.css", styles())
                putText(zip, "OEBPS/nav.xhtml", navigation(title, chapters))
                putText(zip, "OEBPS/title.xhtml", titlePage(title, project.author, cover != null))
                if (cover != null) {
                    putText(zip, "OEBPS/cover.xhtml", coverPage(cover.second))
                    putBytes(zip, "OEBPS/images/cover.${cover.third}", cover.first)
                }
                putText(zip, "OEBPS/package.opf", packageDocument(title, project, chapters, cover))
                putText(zip, "OEBPS/chapter-000.xhtml", manuscriptPage(project.storyText))
                chapters.forEachIndexed { index, chapter ->
                    putText(zip, "OEBPS/chapter-${(index + 1).toString().padStart(3, '0')}.xhtml", chapterPage(index + 1, chapter))
                }
            }
        } ?: throw IOException("Unable to open EPUB destination")
    }

    private data class CoverData(val bytes: ByteArray, val mediaType: String, val extension: String)

    private fun readCover(context: Context, value: String): Triple<ByteArray, String, String>? {
        if (value.isBlank()) return null
        return try {
            val uri = Uri.parse(value)
            val media = context.contentResolver.getType(uri)?.lowercase(Locale.ROOT)
            val extension = when (media) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                "image/jpeg", "image/jpg" -> "jpg"
                else -> when (uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase(Locale.ROOT)) {
                    "png" -> "png"
                    "webp" -> "webp"
                    else -> "jpg"
                }
            }
            val mime = when (extension) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                else -> "image/jpeg"
            }
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            Triple(bytes, mime, extension)
        } catch (_: Exception) {
            null
        }
    }

    private fun packageDocument(
        title: String,
        project: StoryProject,
        chapters: List<StoryChapter>,
        cover: Triple<ByteArray, String, String>?
    ): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="book-id" xml:lang="en">
  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
    <dc:identifier id="book-id">urn:uuid:${project.id}-${project.updatedAt}</dc:identifier>
    <dc:title>${xml(title)}</dc:title>
    <dc:creator>${xml(project.author.ifBlank { "Unknown Author" })}</dc:creator>
    <dc:language>en</dc:language>
    <meta property="dcterms:modified">${java.time.Instant.now().toString().substringBefore('.')}Z</meta>
  </metadata>
  <manifest>
    <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
    <item id="style" href="styles.css" media-type="text/css"/>
    <item id="title" href="title.xhtml" media-type="application/xhtml+xml"/>
    <item id="manuscript" href="chapter-000.xhtml" media-type="application/xhtml+xml"/>
""")
        if (cover != null) {
            append("""    <item id="cover-page" href="cover.xhtml" media-type="application/xhtml+xml"/>
    <item id="cover-image" href="images/cover.${cover.third}" media-type="${cover.second}" properties="cover-image"/>
""")
        }
        chapters.forEachIndexed { index, _ ->
            append("""    <item id="chapter-${index + 1}" href="chapter-${(index + 1).toString().padStart(3, '0')}.xhtml" media-type="application/xhtml+xml"/>
""")
        }
        append("""  </manifest>
  <spine>
    <itemref idref="title"/>
""")
        if (cover != null) append("""    <itemref idref="cover-page"/>
""")
        append("""    <itemref idref="manuscript"/>
""")
        chapters.indices.forEach { append("""    <itemref idref="chapter-${it + 1}"/>
""") }
        append("""  </spine>
</package>""")
    }

    private fun containerXml() = """<?xml version="1.0" encoding="UTF-8"?>
<container xmlns="urn:oasis:names:tc:opendocument:xmlns:container" version="1.0">
  <rootfiles><rootfile full-path="OEBPS/package.opf" media-type="application/oebps-package+xml"/></rootfiles>
</container>"""

    private fun styles() = """body { font-family: serif; line-height: 1.5; margin: 5%; }
h1, h2 { text-align: center; }
p { text-indent: 1.2em; margin: 0.4em 0; }
.cover { text-align: center; }
.cover img { max-width: 100%; max-height: 90vh; }"""

    private fun navigation(title: String, chapters: List<StoryChapter>) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops" lang="en">
<head><title>Contents</title></head><body><nav epub:type="toc" id="toc"><h1>Contents</h1><ol>
<li><a href="title.xhtml">${xml(title)}</a></li>
<li><a href="chapter-000.xhtml">Manuscript</a></li>
""")
        chapters.forEachIndexed { index, chapter ->
            append("""<li><a href="chapter-${(index + 1).toString().padStart(3, '0')}.xhtml">${xml(chapter.title.ifBlank { "Chapter ${index + 1}" })}</a></li>
""")
        }
        append("</ol></nav></body></html>")
    }

    private fun titlePage(title: String, author: String, hasCover: Boolean) = """<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml" lang="en"><head><title>${xml(title)}</title><link rel="stylesheet" type="text/css" href="styles.css"/></head>
<body><h1>${xml(title)}</h1><p style="text-align:center">by ${xml(author)}</p>${if (hasCover) "<p><a href=\"cover.xhtml\">View cover</a></p>" else ""}</body></html>"""

    private fun coverPage(extension: String) = """<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml" lang="en"><head><title>Cover</title><link rel="stylesheet" type="text/css" href="styles.css"/></head>
<body class="cover"><img src="images/cover.$extension" alt="Book cover"/></body></html>"""

    private fun manuscriptPage(text: String) = page("Manuscript", text)
    private fun chapterPage(number: Int, chapter: StoryChapter) =
        page(chapter.title.ifBlank { "Chapter $number" }, chapter.content)

    private fun page(heading: String, body: String) = """<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml" lang="en"><head><title>${xml(heading)}</title><link rel="stylesheet" type="text/css" href="styles.css"/></head>
<body><h1>${xml(heading)}</h1>${body.split(Regex("\\R\\s*\\R")).filter { it.isNotBlank() }.joinToString("\n") { "<p>${xml(it).replace("\\n", "<br/>")}</p>" }}</body></html>"""

    private fun xml(value: String): String = value
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&apos;")

    private fun putText(zip: ZipOutputStream, name: String, value: String) =
        putBytes(zip, name, value.toByteArray(Charsets.UTF_8))

    private fun putBytes(zip: ZipOutputStream, name: String, value: ByteArray) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(value)
        zip.closeEntry()
    }
}
