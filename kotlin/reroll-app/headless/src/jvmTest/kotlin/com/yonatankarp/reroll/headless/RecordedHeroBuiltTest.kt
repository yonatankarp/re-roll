package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.TextAnswer
import kotlin.test.Test
import kotlin.test.assertEquals

// A hero built on the sheet from seed u8b, an elf wizard, as its views were recorded: each part of the sheet the player
// is walked through shows what the recorded view of it shows, field by field, but for what this sheet shows otherwise,
// each set aside for its reason: the part looked at offers no way to itself; a tool is named by its own entry; the review's skills are skills alone; the origin's picks are
// keyed by the species and its feats; more spells are learned for the story only; and the wizard's spellbook holds six
// level 1 spells, the two more the next the newcomer's order recommends (#312 W1); and the wizard sets out with an
// Arcane Focus between its gear and its tools (#238).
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
        val actual = shownAfter(answers = 7)
        val expected = asShownForTheStory(originKeyed(recordedAt("creation-skills")), actual)

        // When

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the spells folded for the story only here that the old game played are the ones the rules here don't cast (D30d)`() {
        // Given
        val shown = shownAfter(answers = 7)
        val expected = listOf(
            "Dancing Lights", "Minor Illusion", "True Strike", "Burning Hands", "Charm Person", "Color Spray",
            "Comprehend Languages", "Detect Magic", "Disguise Self", "Expeditious Retreat", "False Life", "Floating Disk",
            "Fog Cloud", "Grease", "Ice Knife", "Identify", "Jump", "Longstrider", "Protection from Evil and Good",
            "Silent Image", "Unseen Servant",
        )

        // When
        val actual = foldedHere(originKeyed(recordedAt("creation-skills")), shown).flatten().map { it.at("label").text() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the name part of the sheet is shown as recorded`() {
        // Given
        val expected = recordedAt("creation-name")

        // When
        val actual = shownAfter(answers = NAME_PART)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the name part of the sheet asks for a name typed, the name its class suggests written in`() {
        // Given
        val expected = Creation.Name("Edric Quill", "name:", TextAnswer("Name", 40))

        // When
        val actual = u8b.sessions[NAME_PART].creation?.name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each part of the sheet takes answers typed in, and the ways in none, as recorded`() {
        // Given
        val parts = mapOf(
            "creation-species" to 1, "creation-class" to 3, "creation-background" to 5, "creation-abilities" to 6,
            "creation-skills" to 7, "creation-name" to NAME_PART, "creation-review" to 9,
        )
        val expected = (listOf("creation-ways-in") + parts.keys).associateWith { recordedView(it).at("decision").at("typedAnswers") }

        // When
        val waysIn = "creation-ways-in" to (u8a.sessions.first().pending?.text != null)
        val actual = mapOf(waysIn) + parts.mapValues { (_, answers) -> u8b.sessions[answers].pending?.text != null }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no part of the sheet but the name asks for a name typed`() {
        // Given
        val expected = listOf(NAME_PART)

        // When
        val actual = u8b.sessions.indices.filter { u8b.sessions[it].creation?.name != null }

        // Then
        assertEquals(expected, actual)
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

    /** [creation] without what the sheet shows otherwise than recorded on both sides: its own part's way back and a tool's name. */
    private fun comparable(creation: Any?): Any? {
        // The part looked at offers no way to itself.
        val steps = relabelled(creation, "steps") { step ->
            if (step.at("status").text() == CURRENT) relabelled(step, "answer") { null } else step
        }
        // A tool is named by its own entry, with the entry's curly apostrophe.
        return relabelled(steps, "groups") { group ->
            relabelled(group, "choices") { choice ->
                relabelled(choice, "detail") { detail ->
                    detail?.text()?.lines()?.joinToString("\n") { if (it.startsWith(TOOL)) it.replace('\u2019', '\'') else it }
                }
            }
        }
    }

    /**
     * The recorded [creation] as the rules here would show it: the review's skills without the spell ability it counted as
     * one, and the dwarf's traits partly in play, as srd52 leaves Stonecunning out (#36).
     */
    private fun corrected(creation: Any?): Any? {
        val book = relabelled(withTheBookOfSix(creation), "hero") { hero ->
            relabelled(hero, "strengths") { it.text().replace(GEAR_THEN_TOOLS, GEAR_THEN_FOCUS_THEN_TOOLS) }
        }
        val review = relabelled(book, "review") { row ->
            if (row.at("label").text() == SKILLS) relabelled(row, "value") { it.text().removeSuffix(SPELL_ABILITY) } else row
        }
        return relabelled(review, "groups") { group ->
            relabelled(group, "choices") { choice ->
                relabelled(choice, "detail") { it?.text()?.replace(DWARF_TRAITS_IN_PLAY, DWARF_TRAITS_PARTLY) }
            }
        }
    }

    /**
     * The recorded [creation] with the wizard's level 1 spells a spellbook of six, as the rules here learn: the two more
     * taken and recommended, listed after the four the hero learned, and each spell's chip answering with them kept.
     */
    private fun withTheBookOfSix(creation: Any?): Any? {
        val hero = relabelled(creation, "hero") { hero ->
            relabelled(hero, "strengths") { it.text().replace(LAST_OF_FOUR, LAST_OF_SIX) }
        }
        val review = relabelled(hero, "review") { row ->
            if (row.at("label").text() == SPELLS_AND_PICKS) relabelled(row, "value") { it.text().replace(LAST_OF_FOUR, LAST_OF_SIX) } else row
        }
        return relabelled(review, "groups") { group ->
            val noted = if (group.at("title").text() == WIZARD_SPELLS) relabelled(group, "note") { it.text().replace(CHOOSE_FOUR, CHOOSE_SIX) } else group
            relabelled(noted, "choices") { choice ->
                val option = choice.at("option").text()
                val kept = relabelled(choice, "option") { option.replaceAfterLast("|", "$BOOK_MORE|${option.substringAfterLast("|")}") }
                when {
                    !option.startsWith(SPELL_PICK) -> choice
                    BOOK_MORE.split("|").any { option.endsWith("|$it") } -> replaced(replaced(kept, "selected", true), "recommended", true)
                    else -> kept
                }
            }
        }
    }

    /** The recorded [creation] with each origin pick answering under the slot it is keyed by here. */
    private fun originKeyed(creation: Any?): Any? = relabelled(creation, "groups") { group ->
        relabelled(group, "choices") { choice ->
            relabelled(choice, "option") { option ->
                ORIGIN_SLOTS.entries.fold(option.text()) { id, (recorded, here) -> id.replace("pick:$recorded=", "pick:$here=") }
            }
        }
    }

    /**
     * The recorded [creation] with each choice [shown] folds for the story only moved from its group to the story group
     * after it, marked so, since more spells are learned for the story only here (D30d). They come first there, in their
     * order, as the rules here offer the spells that act before those only told of.
     */
    private fun asShownForTheStory(creation: Any?, shown: Any?): Any? {
        val groups = creation.at("groups").items()
        val moved = foldedHere(creation, shown)
        val kept = groups.mapIndexed { index, group ->
            val choices = group.at("choices").items()
            if (group.at("title").text() == STORY_GROUP) {
                val marked = moved[index - 1].map { choice -> relabelled(choice, "label") { "${it.text()}$STORY_ONLY" } }
                replaced(group, "choices", marked + choices)
            } else {
                replaced(group, "choices", choices - moved[index].toSet())
            }
        }
        return replaced(creation, "groups", kept)
    }

    /** For each group of the recorded [creation], the choices it shows to play that [shown] folds for the story only. */
    private fun foldedHere(creation: Any?, shown: Any?): List<List<Any?>> {
        val storyOnly = shown.at("groups").items().filter { it.at("title").text() == STORY_GROUP }
            .flatMap { it.at("choices").items() }.map { it.at("option").text() }.toSet()
        return creation.at("groups").items().map { group ->
            group.at("choices").items().filter { it.at("option").text() in storyOnly && group.at("title").text() != STORY_GROUP }
        }
    }

    private companion object {
        /** The answers given before the sheet shows its name part. */
        const val NAME_PART = 8
        const val CURRENT = "Current"
        const val SKILLS = "Skills"
        const val TOOL = "Tool: "
        const val SPELL_ABILITY = ", Wis"
        const val DWARF_TRAITS_IN_PLAY = "Dwarf Traits (in play)."
        const val DWARF_TRAITS_PARTLY = "Dwarf Traits (partly in play)."
        const val STORY_GROUP = "More, for the story only"
        const val STORY_ONLY = " (story only)"
        const val SPELLS_AND_PICKS = "Spells & picks"
        const val WIZARD_SPELLS = "Wizard: a spell"
        const val SPELL_PICK = "pick:spells="
        const val CHOOSE_FOUR = "Choose 4."
        const val CHOOSE_SIX = "Choose 6."

        /** What the elf wizard carries, as recorded, from its gear's last to its tools. */
        const val GEAR_THEN_TOOLS = "Light Crossbow, Calligrapher"

        /** The same with the Arcane Focus a wizard sets out with between them (#238). */
        const val GEAR_THEN_FOCUS_THEN_TOOLS = "Light Crossbow, Arcane Focus, Calligrapher"

        const val LAST_OF_FOUR = "Thunderwave"
        const val LAST_OF_SIX = "Thunderwave, Burning Hands, Chromatic Orb"

        /** The two more level 1 spells the wizard's book takes, as they follow in a spell chip's answer. */
        const val BOOK_MORE = "srd52:spell/burning-hands|srd52:spell/chromatic-orb"

        /** The old game's slot for each origin pick, by the slot it is keyed by here. */
        val ORIGIN_SLOTS = mapOf(
            "species-elven-lineage" to "elf-lineage", "species-keen-senses" to "elf-skills", "species-spellcasting" to "elf-spellcasting",
        )
    }
}
