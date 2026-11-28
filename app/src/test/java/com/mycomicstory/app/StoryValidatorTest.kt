package com.mycomicstory.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryValidatorTest {
    @Test
    fun emptyStoryReportsBlockers() {
        val report = StoryValidator.validate("", "", emptyList(), emptyList())
        assertTrue(report.blockerCount >= 2)
    }

    @Test
    fun repeatedParagraphIsReported() {
        val paragraph = "The explorer entered the ancient library and discovered a hidden map beneath the wooden table."
        val report = StoryValidator.validate(
            "The Hidden Map",
            paragraph + "\n\n" + paragraph,
            emptyList(),
            emptyList()
        )
        assertTrue(report.issues.any { it.category == "التكرار" && it.message.contains("فقرة") })
    }

    @Test
    fun missingCharacterNameIsReported() {
        val report = StoryValidator.validate(
            "A New Journey",
            "The village was quiet as the sun slowly disappeared behind the hills.",
            emptyList(),
            listOf(StoryCharacter(projectId = 1, name = "Mira", description = "A traveler"))
        )
        assertTrue(report.issues.any { it.category == "الشخصيات" })
    }

    @Test
    fun wordCountCountsEnglishWords() {
        val report = StoryValidator.validate(
            "A Small Story",
            "Mira opened the door. The room was bright.",
            emptyList(),
            emptyList()
        )
        assertEquals(8, report.wordCount)
    }


    @Test
    fun chapterValidationFindsRepeatedParagraphFromPreviousChapter() {
        val repeated = "The old station stood beyond the river, its windows covered in dust and its doors locked for many years."
        val report = StoryValidator.validateChapter(
            chapterIndex = 1,
            chapter = StoryChapter(projectId = 1, title = "The Return", content = repeated, position = 1),
            previousChapters = listOf(StoryChapter(projectId = 1, title = "The Station", content = repeated, position = 0)),
            nextChapters = emptyList()
        )
        assertTrue(report.issues.any { it.category == "التكرار بين الفصول" })
    }

    @Test
    fun chapterValidationBlocksOutlineAndFindsPlaceholders() {
        val report = StoryValidator.validateChapter(
            chapterIndex = 0,
            chapter = StoryChapter(
                projectId = 1,
                title = "Chapter One",
                content = "OUTLINE — not finished prose.\nTODO [add final scene]",
                position = 0
            ),
            previousChapters = emptyList(),
            nextChapters = emptyList()
        )
        assertTrue(report.blockerCount >= 1)
        assertTrue(report.issues.any { it.category == "عناصر غير مكتملة" })
    }

    @Test
    fun chapterValidationCountsWordsAndReportsEmptyChapter() {
        val report = StoryValidator.validateChapter(
            chapterIndex = 0,
            chapter = StoryChapter(projectId = 1, title = "", content = "", position = 0),
            previousChapters = emptyList(),
            nextChapters = emptyList()
        )
        assertEquals(0, report.wordCount)
        assertTrue(report.blockerCount >= 1)
        assertTrue(report.warningCount >= 1)
    }

    @Test
    fun storyPromptIncludesAgeGenreAndFormat() {
        val prompt = StoryPromptBuilder.build(
            idea = "A child discovers a map",
            title = "The Hidden Map",
            age = "9–12 سنة",
            format = "رواية نصية",
            length = "متوسطة",
            genres = listOf("مغامرات", "غموض"),
            isSeries = false,
            seriesPart = "1",
            existingManuscript = "",
            chapters = emptyList(),
            characters = emptyList()
        )
        assertTrue(prompt.contains("Target age group: 9–12 سنة"))
        assertTrue(prompt.contains("Genres: مغامرات, غموض"))
        assertTrue(prompt.contains("publication-quality English"))
        assertTrue(prompt.contains("The Hidden Map"))
    }

    @Test
    fun emptyChapterIsReported() {
        val report = StoryValidator.validate(
            "A Story",
            "",
            listOf(StoryChapter(projectId = 1, title = "Chapter One", content = "", position = 0)),
            emptyList()
        )
        assertTrue(report.issues.any { it.severity == StoryValidationIssue.Severity.BLOCKER && it.category == "الفصول" })
    }
}
