package com.yonatankarp.reroll.headless

import kotlin.test.Test
import kotlin.test.assertEquals

// A hero built on the sheet from seed u8b, an elf wizard, as its views were recorded: each part of the sheet the player
// is walked through shows what the recorded view of it shows, field by field, but for what this sheet shows otherwise,
// each set aside for its reason: the part looked at offers no way to itself; a hero goes by its species and class until
// heroes are named (S8); a tool is named by its own entry; the review's skills are skills alone; and a pick here takes the
// place of the first one taken, with more spells learned for the story only.
class RecordedHeroBuiltTest {
    private fun shownAfter(answers: Int) = comparable(u8b.sessions[answers].creation.recorded())

    private fun recordedAt(name: String) = comparable(corrected(recordedView(name).at("creation")))

    @Test
    fun `the species part of the sheet is shown as recorded as the building begins`() {
        // Given
        val expected = recordedAt("creation-species")

        // When
        val actual = shownAfter(answers = 1)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the class part of the sheet is shown as recorded once the elf is chosen`() {
        // Given
        val expected = recordedAt("creation-class")

        // When
        val actual = shownAfter(answers = 3)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the background part of the sheet is shown as recorded`() {
        // Given
        val expected = recordedAt("creation-background")

        // When
        val actual = shownAfter(answers = 5)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the abilities part of the sheet is shown as recorded`() {
        // Given
        val expected = recordedAt("creation-abilities")

        // When
        val actual = shownAfter(answers = 6)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the skills and spells part of the sheet is shown as recorded`() {
        // Given
        val expected = picksAside(recordedAt("creation-skills"))

        // When
        val actual = picksAside(shownAfter(answers = 7))

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the name part of the sheet is shown as recorded`() {
        // Given
        val expected = recordedAt("creation-name")

        // When
        val actual = shownAfter(answers = 8)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the review of the sheet is shown as recorded`() {
        // Given
        val expected = recordedAt("creation-review")

        // When
        val actual = shownAfter(answers = 9)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `every pick not taken answers with a change the sheet offers`() {
        // Given
        val skills = u8b.sessions[7]
        val expected = emptyList<String>()

        // When
        val actual = skills.creation?.groups.orEmpty().flatMap { it.choices }.filterNot { it.selected }
            .map { it.option }.filterNot { option -> skills.pending?.options.orEmpty().any { it.id == option } }
            .map { it.value }

        // Then
        assertEquals(expected, actual)
    }

    /** [creation] without what the sheet shows otherwise than recorded on both sides: its own part's way back and the hero's name. */
    private fun comparable(creation: Any?): Any? {
        // The part looked at offers no way to itself.
        val steps = relabelled(creation, "steps") { step ->
            if (step.at("status").text() == CURRENT) relabelled(step, "answer") { null } else step
        }
        // A hero goes by its species and class until heroes are named (S8).
        val unnamed = relabelled(relabelled(steps, "hero") { hero -> relabelled(hero, "title") { null } }, "review") { row ->
            if (row.at("label").text() == NAME) relabelled(row, "value") { null } else row
        }
        // A tool is named by its own entry, with the entry's curly apostrophe.
        return relabelled(unnamed, "groups") { group ->
            relabelled(group, "choices") { choice ->
                relabelled(choice, "detail") { detail ->
                    detail?.text()?.lines()?.joinToString("\n") { if (it.startsWith(TOOL)) it.replace('\u2019', '\'') else it }
                }
            }
        }
    }

    /** The recorded [creation] as the rules here would show it: the review's skills without the spell ability it counted as one. */
    private fun corrected(creation: Any?): Any? = relabelled(creation, "review") { row ->
        if (row.at("label").text() == SKILLS) relabelled(row, "value") { it.text().removeSuffix(SPELL_ABILITY) } else row
    }

    /**
     * [creation]'s picks without their answers, which here take the place of the first pick where the old game dropped
     * the oldest, and with the spells folded for the story only back among the rest, unmarked, since more spells are
     * learned for the story only here: each group's choices by label.
     */
    private fun picksAside(creation: Any?): Any? {
        val groups = creation.at("groups").items()
        val merged = groups.fold(emptyList<Any?>()) { kept, group ->
            if (group.at("title").text() == STORY_GROUP) {
                val last = kept.last()
                kept.dropLast(1) + listOf(replaced(last, "choices", last.at("choices").items() + group.at("choices").items()))
            } else {
                kept + listOf(group)
            }
        }
        val unmarked = merged.map { group ->
            val choices = group.at("choices").items().map { choice ->
                relabelled(relabelled(choice, "option") { null }, "label") { it.text().removeSuffix(STORY_ONLY) }
            }.sortedBy { it.at("label").text() }
            replaced(group, "choices", choices)
        }
        return replaced(creation, "groups", unmarked)
    }

    private companion object {
        const val CURRENT = "Current"
        const val NAME = "Name"
        const val SKILLS = "Skills"
        const val TOOL = "Tool: "
        const val SPELL_ABILITY = ", Wis"
        const val STORY_GROUP = "More, for the story only"
        const val STORY_ONLY = " (story only)"
    }
}
