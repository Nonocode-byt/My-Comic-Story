package com.mycomicstory.app

import android.content.Context
import android.net.Uri
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Writes a lightweight, standards-based DOCX package without external libraries.
 * Includes editable text, title/author metadata, manuscript, and chapter headings.
 */
object DocxExporter {
    fun write(
        context: Context,
        destination: Uri,
        project: StoryProject,
        chapters: List<StoryChapter>
    ) {
        val title = project.title.ifBlank { "Untitled Story" }
        val documentXml = buildDocumentXml(title, project.author, project.storyText, chapters)
        context.contentResolver.openOutputStream(destination)?.use { output ->
            ZipOutputStream(output).use { zip ->
                putText(zip, "[Content_Types].xml", contentTypes())
                putText(zip, "_rels/.rels", packageRelationships())
                putText(zip, "word/document.xml", documentXml)
                putText(zip, "word/styles.xml", styles())
                putText(zip, "word/_rels/document.xml.rels", documentRelationships())
                putText(zip, "docProps/core.xml", coreProperties(title, project.author))
            }
        } ?: throw IOException("Unable to open DOCX destination")
    }

    internal fun buildDocumentXml(
        title: String,
        author: String,
        manuscript: String,
        chapters: List<StoryChapter>
    ): String = buildString {
        append(xmlHeader())
        append("<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">")
        append("<w:body>")
        append(paragraph(title, "Title"))
        if (author.isNotBlank()) append(paragraph("by $author", "Subtitle"))
        append(paragraph("Story manuscript", "Heading1"))
        appendTextParagraphs(manuscript)
        chapters.forEachIndexed { index, chapter ->
            append("<w:p><w:pPr><w:pStyle w:val=\"Heading1\"/><w:pageBreakBefore/></w:pPr>")
            append("<w:r><w:t xml:space=\"preserve\">")
            append(xml(chapter.title.ifBlank { "Chapter ${index + 1}" }))
            append("</w:t></w:r></w:p>")
            appendTextParagraphs(chapter.content)
        }
        append("<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"1440\" w:right=\"1440\" w:bottom=\"1440\" w:left=\"1440\" w:header=\"708\" w:footer=\"708\" w:gutter=\"0\"/></w:sectPr>")
        append("</w:body></w:document>")
    }

    private fun StringBuilder.appendTextParagraphs(value: String) {
        value.split(Regex("\\R\\s*\\R")).filter { it.isNotBlank() }.forEach { block ->
            append("<w:p>")
            block.split(Regex("\\R")).forEachIndexed { index, line ->
                if (index > 0) append("<w:r><w:br/></w:r>")
                append("<w:r><w:t xml:space=\"preserve\">")
                append(xml(line))
                append("</w:t></w:r>")
            }
            append("</w:p>")
        }
    }

    private fun paragraph(value: String, style: String): String =
        "<w:p><w:pPr><w:pStyle w:val=\"$style\"/></w:pPr><w:r><w:t xml:space=\"preserve\">${xml(value)}</w:t></w:r></w:p>"

    private fun contentTypes() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
<Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>
</Types>"""

    private fun packageRelationships() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>
</Relationships>"""

    private fun documentRelationships() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun styles() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
<w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/><w:rPr><w:sz w:val="24"/></w:rPr><w:pPr><w:spacing w:after="160" w:line="360" w:lineRule="auto"/></w:pPr></w:style>
<w:style w:type="paragraph" w:styleId="Title"><w:name w:val="Title"/><w:basedOn w:val="Normal"/><w:rPr><w:b/><w:sz w:val="36"/></w:rPr><w:pPr><w:jc w:val="center"/><w:spacing w:after="240"/></w:pPr></w:style>
<w:style w:type="paragraph" w:styleId="Subtitle"><w:name w:val="Subtitle"/><w:basedOn w:val="Normal"/><w:rPr><w:i/><w:sz w:val="24"/></w:rPr><w:pPr><w:jc w:val="center"/><w:spacing w:after="480"/></w:pPr></w:style>
<w:style w:type="paragraph" w:styleId="Heading1"><w:name w:val="heading 1"/><w:basedOn w:val="Normal"/><w:next w:val="Normal"/><w:rPr><w:b/><w:sz w:val="30"/></w:rPr><w:pPr><w:keepNext/></w:pPr></w:style>
</w:styles>"""

    private fun coreProperties(title: String, author: String) = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:dcterms="http://purl.org/dc/terms/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
<dc:title>${xml(title)}</dc:title><dc:creator>${xml(author)}</dc:creator><dc:language>en</dc:language>
</cp:coreProperties>"""

    private fun xmlHeader() = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"

    private fun xml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun putText(zip: ZipOutputStream, name: String, value: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(value.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }
}
