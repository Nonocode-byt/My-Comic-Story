package com.mycomicstory.app

import org.junit.Assert.assertTrue
import org.junit.Test

class DocxExporterTest {
    @Test
    fun createsWordDocumentWithTitleAuthorManuscriptAndChapters() {
        val xml = DocxExporter.buildDocumentXml(
            title = "The Signal",
            author = "A. Writer",
            manuscript = "Opening paragraph.\n\nSecond paragraph.",
            chapters = listOf(
                StoryChapter(projectId = 1, title = "The Arrival", content = "Nora enters the station.", position = 0),
                StoryChapter(projectId = 1, title = "The Message", content = "A light flashes twice.", position = 1)
            )
        )

        assertTrue(xml.contains("The Signal"))
        assertTrue(xml.contains("by A. Writer"))
        assertTrue(xml.contains("Story manuscript"))
        assertTrue(xml.contains("Opening paragraph."))
        assertTrue(xml.contains("Second paragraph."))
        assertTrue(xml.contains("The Arrival"))
        assertTrue(xml.contains("The Message"))
        assertTrue(xml.contains("pageBreakBefore"))
        assertTrue(xml.contains("Nora enters the station."))
    }

    @Test
    fun escapesXmlCharactersAndPreservesLineBreaks() {
        val xml = DocxExporter.buildDocumentXml(
            title = "Tom & <Friends>",
            author = "Writer",
            manuscript = "First line\nSecond line",
            chapters = emptyList()
        )

        assertTrue(xml.contains("Tom &amp; &lt;Friends&gt;"))
        assertTrue(xml.contains("<w:br/>"))
        assertTrue(xml.contains("First line"))
        assertTrue(xml.contains("Second line"))
    }
}
