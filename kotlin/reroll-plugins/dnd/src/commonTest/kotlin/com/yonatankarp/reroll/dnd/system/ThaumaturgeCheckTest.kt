package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.feature.PROTECTOR
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Thaumaturge adds the Wisdom modifier, at least 1, to Arcana and Religion checks. The cleric pregen (Intelligence 8,
// Wisdom 17, proficient in Religion from the Acolyte background, +2 proficiency) makes each check on a natural 8
// against DC 12.

private val GM_OPPORTUNITY = Occurrence.Told(NarrativeEvent.GmOpportunity)

private fun againstTwelve(skill: Skill) = DndCheck.OfSkill(skill, Dc.of(12))

/** A run as [build], the cleric pregen's build changed, in the pregen's gear. */
private fun aRunAsTheClericBuilt(build: CharacterBuild): DndState {
    val cleric = pregen("cleric", "Human Cleric", build, "mace", "shortbow", "scale-mail", "shield")
    return aRunAs(cleric, DndSystem(rulebookOf(cleric)))
}

/** A run as the cleric pregen with a base Wisdom of [wisdom], before the background's +2. */
private fun theClericWithBaseWisdom(wisdom: Int) = aRunAsTheClericBuilt(clericPregen(1, wisdom = wisdom).built())

private val THE_PROTECTOR = aRunAsTheClericBuilt(clericPregen(1, order = PROTECTOR).built())

class ThaumaturgeCheckTest {
    @Test
    fun `the thaumaturge's religion check on a natural 8 adds its wisdom modifier and makes DC 12`() {
        // Given: -1 for Intelligence, +2 for proficiency, +3 for Wisdom
        val expected = Checked(SUCCESS, listOf(rolled(againstTwelve(Skill.Religion), natural = 8, total = 12)), listOf(d20(8)))

        // When
        val actual = checkedOn(aRunAs(SRD_CLERIC), againstTwelve(Skill.Religion), 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the thaumaturge's arcana check on a natural 8 adds its wisdom modifier and still fails DC 12`() {
        // Given
        val expected = Checked(FAILURE, listOf(rolled(againstTwelve(Skill.Arcana), natural = 8, total = 10), GM_OPPORTUNITY), listOf(d20(8)))

        // When
        val actual = checkedOn(aRunAs(SRD_CLERIC), againstTwelve(Skill.Arcana), 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the thaumaturge's history check gets nothing from it`() {
        // Given
        val expected = Checked(FAILURE, listOf(rolled(againstTwelve(Skill.History), natural = 8, total = 7), GM_OPPORTUNITY), listOf(d20(8)))

        // When
        val actual = checkedOn(aRunAs(SRD_CLERIC), againstTwelve(Skill.History), 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a protector's religion check gets nothing from it`() {
        // Given
        val expected = Checked(FAILURE, listOf(rolled(againstTwelve(Skill.Religion), natural = 8, total = 9), GM_OPPORTUNITY), listOf(d20(8)))

        // When
        val actual = checkedOn(THE_PROTECTOR, againstTwelve(Skill.Religion), 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the religion check adds the wisdom modifier but never less than 1`() {
        // Given: base Wisdom 15, 8 and 6 become scores 17, 10 and 8, modifiers +3, 0 and -1
        val table = listOf(15 to 12, 8 to 10, 6 to 10)
        val expected = table.map { (_, total) -> rolled(againstTwelve(Skill.Religion), natural = 8, total = total) }

        // When
        val actual = table.map { (wisdom, _) ->
            checkedOn(theClericWithBaseWisdom(wisdom), againstTwelve(Skill.Religion), 8).events.first()
        }

        // Then
        assertEquals(expected, actual)
    }
}
