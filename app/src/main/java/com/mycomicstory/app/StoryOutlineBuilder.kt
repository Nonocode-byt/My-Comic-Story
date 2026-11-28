package com.mycomicstory.app

/**
 * Creates an editable, deterministic chapter scaffold.
 * This is a planning aid, not AI-generated story content.
 */
object StoryOutlineBuilder {
    private data class Beat(val title: String, val purpose: String)

    private val shortBeats = listOf(
        Beat("An Unexpected Beginning", "Introduce the protagonist, setting, and an unusual event connected to the premise."),
        Beat("The First Clue", "Reveal a meaningful clue and establish what the protagonist wants to understand or achieve."),
        Beat("A Complication", "Introduce a setback that follows logically from the protagonist's choices."),
        Beat("The Decisive Choice", "Force a meaningful decision and let earlier clues or character traits matter."),
        Beat("A Changed World", "Resolve the central conflict and show a believable consequence of the protagonist's journey.")
    )

    private val mediumBeats = listOf(
        Beat("The World Before", "Establish the protagonist's ordinary world, relationships, and an unresolved need."),
        Beat("The Disruption", "Introduce the premise's central unusual event and a clear reason to act."),
        Beat("A First Lead", "Give the protagonist a useful clue, ally, tool, or discovery that advances the goal."),
        Beat("Crossing the Threshold", "Move the protagonist into a new situation with meaningful risks and constraints."),
        Beat("The Hidden Cost", "Reveal a complication that challenges an earlier assumption or plan."),
        Beat("The Turning Point", "Use accumulated clues and character choices to change the direction of the conflict."),
        Beat("The Final Test", "Bring the protagonist face to face with the main obstacle and require a consequential choice."),
        Beat("The Aftermath", "Resolve the main conflict, honor its consequences, and leave the character changed.")
    )

    private val longBeats = listOf(
        Beat("A Glimpse of Ordinary Life", "Establish the protagonist's daily world, relationships, strengths, and unmet need."),
        Beat("A Disturbance", "Introduce an event that disrupts the status quo and connects directly to the premise."),
        Beat("The First Investigation", "Let the protagonist pursue an initial explanation and uncover a concrete clue."),
        Beat("An Unexpected Ally", "Introduce or deepen a relationship that helps while bringing its own complications."),
        Beat("The First Commitment", "Make the protagonist choose a goal and accept the first meaningful cost."),
        Beat("A Wider Mystery", "Expand the problem with new evidence while keeping cause and effect clear."),
        Beat("Pressure Builds", "Increase obstacles through consequences of earlier decisions, not random setbacks."),
        Beat("A Costly Discovery", "Reveal information that changes the protagonist's understanding of the conflict."),
        Beat("The Plan Changes", "Make the protagonist revise the strategy and address a personal weakness."),
        Beat("The Point of No Return", "Create a consequential setback that makes the final confrontation unavoidable."),
        Beat("The Central Confrontation", "Resolve the main conflict through earned choices, established abilities, and earlier clues."),
        Beat("A New Beginning", "Show the consequences, complete the character arc, and preserve only intentional future threads.")
    )

    fun build(
        projectId: Long,
        idea: String,
        title: String,
        age: String,
        length: String,
        format: String,
        genres: List<String>,
        isSeries: Boolean,
        seriesPart: String,
        characters: List<StoryCharacter>
    ): List<StoryChapter> {
        val beats = when (length) {
            "قصيرة" -> shortBeats
            "طويلة" -> longBeats
            else -> mediumBeats
        }
        val premise = idea.trim().ifBlank { "the central story premise" }
        val genreGuide = genres.joinToString(", ").ifBlank { "the selected genre" }
        val cast = characters.filter { it.name.isNotBlank() }
            .joinToString(", ") { it.name.trim() }
            .ifBlank { "the protagonist and supporting cast" }
        val seriesNote = if (isSeries) {
            " Series continuity: this is installment ${seriesPart.ifBlank { "1" }}; preserve established facts and leave future threads intentional."
        } else {
            " Keep this a self-contained story with a satisfying resolution."
        }
        val formatNote = if (format.contains("مصوّرة")) {
            " For a comic, later expand this beat into visual pages and panels with clear actions and concise dialogue."
        } else {
            " For prose, expand this beat into a complete scene with purposeful action and natural dialogue."
        }

        return beats.mapIndexed { index, beat ->
            StoryChapter(
                projectId = projectId,
                title = "Chapter ${index + 1}: ${beat.title}",
                content = "OUTLINE — not finished prose.\n" +
                    "Story title: ${title.trim().ifBlank { "Untitled story" }}\n" +\n                    "Story premise: $premise\n" +
                    "Target audience: $age. Genres: $genreGuide.\n" +
                    "Characters to consider: $cast.\n" +
                    "Chapter purpose: ${beat.purpose}$seriesNote$formatNote\n" +
                    "Drafting check: connect this chapter to the previous beat with clear cause and effect; avoid repeating scenes or introducing unexplained facts.",
                position = index
            )
        }
    }
}
