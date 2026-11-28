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
