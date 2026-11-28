package com.mycomicstory.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChapterDraftPromptBuilderTest {
    private val chapters = listOf(
        StoryChapter(projectId = 1, title = "The Signal", content = "Nora finds a coded signal.", position = 0),
        StoryChapter(projectId = 1, title = "The Locked Room", content = "Nora follows the signal to an old room.", position = 1),
        StoryChapter(projectId = 1, title = "The Answer", content = "Nora learns who sent the signal.", position = 2)
    )

    @Test
    fun focusesOnSelectedChapterAndCarriesPreviousAndFutureContext() {
        val prompt = buildPrompt()

        assertTrue(prompt.contains("Position: 2 of 3"))
        assertTrue(prompt.contains("Title: The Locked Room"))
        assertTrue(prompt.contains("Nora finds a coded signal."))
        assertTrue(prompt.contains("The Answer"))
        assertTrue(prompt.contains("DO NOT DRAFT THESE"))
        assertTrue(prompt.contains("Draft this chapter only"))
    }

    @Test
    fun includesCharacterAndSeriesContinuity() {
        val prompt = ChapterDraftPromptBuilder.build(
            chapterIndex = 1, chapters = chapters, title = "Signal", idea = "A strange message",
            age = "13–17", format = "رواية نصية", genres = listOf("غموض"),
            isSeries = true, seriesPart = "2",
            characters = listOf(StoryCharacter(projectId = 1, name = "Nora", description = "A careful investigator")),
            existingManuscript = "Nora never enters a room without checking the exits."
        )
        assertTrue(prompt.contains("Installment 2"))
        assertTrue(prompt.contains("Nora: A careful investigator"))
        assertTrue(prompt.contains("checking the exits"))
    }

    @Test
    fun comicFormatRequestsPanelsAndEnglishDialogue() {
        val prompt = buildPrompt(format = "قصة مصوّرة")
        assertTrue(prompt.contains("comic script"))
        assertTrue(prompt.contains("pages and panels"))
        assertTrue(prompt.contains("English dialogue/captions"))
    }

    @Test
    fun rejectsInvalidChapterIndex() {
        try {
            buildPrompt(index = 9)
            throw AssertionError("Expected invalid chapter index to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertEquals("Selected chapter does not exist.", expected.message)
        }
    }

    @Test
    fun includesUserMaintainedSeriesBibleAsReferenceContext() {
        val bible = SeriesBible(
            worldSetting = "The city floats above a permanent cloud sea.",
            worldRules = "Magic only works when two people agree.",
            timeline = "The signal appeared three days before the festival.",
            characterRelationships = "Nora trusts Eli but doubts the Council.",
            establishedEvents = "The western bridge collapsed in Part 1.",
            unresolvedThreads = "The sender of the coded signal is unknown.",
            terminology = "Use Skybound for citizens of the upper city."
        )
        val prompt = ChapterDraftPromptBuilder.build(
            chapterIndex = 1, chapters = chapters, title = "Signal", idea = "A strange message",
            age = "13–17", format = "رواية نصية", genres = listOf("غموض"),
            isSeries = true, seriesPart = "2", characters = emptyList(),
            existingManuscript = "", seriesBible = bible
        )
        assertTrue(prompt.contains("SERIES BIBLE — USER-EDITED CONTINUITY REFERENCE"))
        assertTrue(prompt.contains("The city floats above a permanent cloud sea."))
        assertTrue(prompt.contains("The western bridge collapsed in Part 1."))
        assertTrue(prompt.contains("The sender of the coded signal is unknown."))
    }

    private fun buildPrompt(index: Int = 1, format: String = "رواية نصية") =
        ChapterDraftPromptBuilder.build(
            chapterIndex = index, chapters = chapters, title = "Signal", idea = "A strange message",
            age = "9–12", format = format, genres = listOf("مغامرات"),
            isSeries = false, seriesPart = "1", characters = emptyList(),
            existingManuscript = ""
        )
}
