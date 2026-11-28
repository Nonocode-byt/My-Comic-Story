package com.mycomicstory.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeriesBibleTest {
    @Test
    fun emptyBibleProducesNoPromptContext() {
        assertEquals("", SeriesBible().toPromptContext())
    }

    @Test
    fun includesOnlyPopulatedContinuitySections() {
        val context = SeriesBible(
            worldSetting = "A floating city.",
            timeline = "Three days after the storm."
        ).toPromptContext()

        assertTrue(context.contains("World setting:"))
        assertTrue(context.contains("A floating city."))
        assertTrue(context.contains("Timeline:"))
        assertTrue(!context.contains("World rules:"))
    }

    @Test
    fun boundsLargeNotesWithoutChangingStoredValues() {
        val longNote = "Continuity fact. ".repeat(300)
        val bible = SeriesBible(worldRules = longNote)
        val context = bible.toPromptContext(maxTotalChars = 300, maxFieldChars = 100)

        assertTrue(context.length <= 300)
        assertTrue(context.contains("shortened"))
        assertEquals(longNote, bible.worldRules)
    }
}
