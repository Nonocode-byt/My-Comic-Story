package com.mycomicstory.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryOutlineBuilderTest {
    @Test
    fun shortStoryCreatesFiveOrderedEditableBeats() {
        val outline = build(length = "قصيرة")

        assertEquals(5, outline.size)
        assertEquals((0 until 5).toList(), outline.map { it.position })
        assertTrue(outline.first().title.contains("An Unexpected Beginning"))
        assertTrue(outline.last().title.contains("A Changed World"))
        assertTrue(outline.all { it.content.startsWith("OUTLINE — not finished prose.") })
    }

    @Test
    fun mediumAndLongStoriesUseDifferentChapterCounts() {
        assertEquals(8, build(length = "متوسطة").size)
        assertEquals(12, build(length = "طويلة").size)
    }

    @Test
    fun outlineCarriesPremiseAudienceGenreAndCharacters() {
        val outline = StoryOutlineBuilder.build(
            projectId = 22,
            idea = "A lighthouse keeper receives a message from tomorrow",
            title = "The Last Signal",
            age = "13–17 سنة",
            length = "قصيرة",
            format = "رواية نصية",
            genres = listOf("خيال علمي", "غموض"),
            isSeries = false,
            seriesPart = "1",
            characters = listOf(
                StoryCharacter(projectId = 22, name = "Nora", description = "A skeptical keeper")
            )
        )

        assertTrue(outline.all { it.content.contains("The Last Signal") })
        assertTrue(outline.all { it.content.contains("A lighthouse keeper receives a message from tomorrow") })
        assertTrue(outline.all { it.content.contains("13–17 سنة") })
        assertTrue(outline.all { it.content.contains("خيال علمي, غموض") })
        assertTrue(outline.all { it.content.contains("Nora") })
    }

    @Test
    fun seriesAndComicFormatAddRelevantGuidance() {
        val series = build(isSeries = true, seriesPart = "4")
        val comic = build(format = "قصة مصوّرة")

        assertTrue(series.all { it.content.contains("installment 4") })
        assertTrue(comic.all { it.content.contains("visual pages and panels") })
    }

    private fun build(
        length: String = "متوسطة",
        format: String = "رواية نصية",
        isSeries: Boolean = false,
        seriesPart: String = "1"
    ) = StoryOutlineBuilder.build(
        projectId = 1,
        idea = "A young inventor finds a mysterious compass",
        title = "The Compass",
        age = "9–12 سنة",
        length = length,
        format = format,
        genres = listOf("مغامرات"),
        isSeries = isSeries,
        seriesPart = seriesPart,
        characters = emptyList()
    )
}
