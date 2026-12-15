package com.mycomicstory.app

import org.junit.Assert.assertEquals
import org.junit.Test

class XmlEscapingTest {
    @Test
    fun removesInvalidXmlControlCharactersAndPreservesValidUnicode() {
        val input = "A\u0000B\u0001C\tD\nE\uFFFEF\uD800G"
        assertEquals("ABC\tD\nEFG", XmlEscaping.escape(input))
    }

    @Test
    fun escapesXmlMarkupAndKeepsSupplementaryCharacters() {
        assertEquals("A &amp; &lt;B&gt; 😀", XmlEscaping.escape("A & <B> 😀"))
    }
}
