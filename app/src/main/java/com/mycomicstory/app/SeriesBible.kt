package com.mycomicstory.app

/**
 * User-maintained continuity notes stored locally per story project.
 * These notes are reference material; they are not automatically generated facts.
 */
data class SeriesBible(
    val worldSetting: String = "",
    val worldRules: String = "",
    val timeline: String = "",
    val characterRelationships: String = "",
    val establishedEvents: String = "",
    val unresolvedThreads: String = "",
    val terminology: String = ""
) {
    fun toPromptContext(maxTotalChars: Int = 9000, maxFieldChars: Int = 1600): String {
        require(maxTotalChars > 0) { "Maximum context length must be positive." }
        require(maxFieldChars > 0) { "Maximum field length must be positive." }

        val sections = listOf(
            "World setting" to worldSetting,
            "World rules" to worldRules,
            "Timeline" to timeline,
            "Character relationships" to characterRelationships,
            "Established events" to establishedEvents,
            "Unresolved threads" to unresolvedThreads,
            "Terminology and naming" to terminology
        ).filter { it.second.isNotBlank() }

        if (sections.isEmpty()) return ""

        val rendered = sections.joinToString("\n\n") { (label, value) ->
            val trimmed = value.trim()
            val excerpt = trimmed.take(maxFieldChars)
            val suffix = if (trimmed.length > maxFieldChars) "\n[This section is shortened in the prompt; the full note remains saved locally.]" else ""
            "$label:\n$excerpt$suffix"
        }
        val heading = "SERIES BIBLE — USER-EDITED CONTINUITY REFERENCE\n"
        if (heading.length + rendered.length <= maxTotalChars) return heading + rendered

        val notice = "\n[Prompt context shortened to fit the configured limit; full notes remain saved locally.]"
        if (maxTotalChars <= heading.length + notice.length) {
            return (heading + notice).take(maxTotalChars)
        }
        val available = maxTotalChars - heading.length - notice.length
        return heading + rendered.take(available) + notice
    }
}
