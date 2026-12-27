package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What armour does to a check: armour that hampers stealth gives Disadvantage on Stealth, and armour the character
// isn't trained with on Strength and Dexterity checks. On seed check-0 the first d20 shows 19 and the second 2; on
// check-7 the first shows 14 and the second 19. Every expected roll is what the seed named gives.

private val GM_OPPORTUNITY = Occurrence.Told(NarrativeEvent.GmOpportunity)

private val STEALTH_TO_SNEAK_PAST = DndCheck.OfSkill(Skill.Stealth, Dc.of(15))
private val ACROBATICS_TO_KEEP_ITS_FOOTING = DndCheck.OfSkill(Skill.Acrobatics, Dc.of(12))
private val PLAIN_DEXTERITY = DndCheck.OfAbility(Ability.Dexterity, Dc.of(12))
private val PLAIN_STRENGTH = DndCheck.OfAbility(Ability.Strength, Dc.of(12))

/** [state]'s player carrying [items], with [stowed] of them in its pack. */
private fun carrying(state: DndState, items: List<String>, stowed: List<String> = emptyList()) = state.withPlayer {
    it.copy(inventory = Actor.Inventory(items.map(::srdItem), stowed.map(::srdItem)))
}

private fun theWizardIn(vararg items: String) = carrying(aRunAs(SRD_WIZARD), items.toList())

class ArmourCheckTest {
    @Test
    fun `the fighter in chain mail sneaks with disadvantage`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val expected =
            Checked(FAILURE, listOf(rolled(STEALTH_TO_SNEAK_PAST, natural = 2, total = 3, setAside = 19), GM_OPPORTUNITY), listOf(d20(19), d20(2)))

        // When
        val actual = checked(fighter, STEALTH_TO_SNEAK_PAST, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric in scale mail sneaks with disadvantage`() {
        // Given
        val cleric = aRunAs(SRD_CLERIC)
        val expected =
            Checked(
                FAILURE,
                listOf(rolled(STEALTH_TO_SNEAK_PAST, natural = 14, total = 14, setAside = 19), GM_OPPORTUNITY),
                listOf(d20(14), d20(19)),
            )

        // When
        val actual = checked(cleric, STEALTH_TO_SNEAK_PAST, "check-7")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue in leather sneaks with one d20 and its expertise`() {
        // Given
        val rogue = aRunAs(SRD_ROGUE)
        val expected = Checked(SUCCESS, listOf(rolled(STEALTH_TO_SNEAK_PAST, natural = 19, total = 26)), listOf(d20(19)))

        // When
        val actual = checked(rogue, STEALTH_TO_SNEAK_PAST, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chain mail hampers only stealth, not a plain dexterity check`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val expected = Checked(SUCCESS, listOf(rolled(PLAIN_DEXTERITY, natural = 19, total = 20)), listOf(d20(19)))

        // When
        val actual = checked(fighter, PLAIN_DEXTERITY, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chain mail stowed in the pack hampers nothing`() {
        // Given
        val fighter = carrying(aRunAs(SRD_FIGHTER), listOf("longsword", "chain-mail"), stowed = listOf("chain-mail"))
        val expected = Checked(SUCCESS, listOf(rolled(STEALTH_TO_SNEAK_PAST, natural = 19, total = 20)), listOf(d20(19)))

        // When
        val actual = checked(fighter, STEALTH_TO_SNEAK_PAST, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stowing one of two chain mails leaves the other worn`() {
        // Given
        val fighter = carrying(aRunAs(SRD_FIGHTER), listOf("chain-mail", "chain-mail"), stowed = listOf("chain-mail"))
        val expected =
            Checked(FAILURE, listOf(rolled(STEALTH_TO_SNEAK_PAST, natural = 2, total = 3, setAside = 19), GM_OPPORTUNITY), listOf(d20(19), d20(2)))

        // When
        val actual = checked(fighter, STEALTH_TO_SNEAK_PAST, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `leather armour does not hamper stealth`() {
        // Given
        val fighter = carrying(aRunAs(SRD_FIGHTER), listOf("leather-armor"))
        val expected = Checked(SUCCESS, listOf(rolled(STEALTH_TO_SNEAK_PAST, natural = 19, total = 20)), listOf(d20(19)))

        // When
        val actual = checked(fighter, STEALTH_TO_SNEAK_PAST, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shield alone does not hamper stealth`() {
        // Given
        val fighter = carrying(aRunAs(SRD_FIGHTER), listOf("shield"))
        val expected = Checked(SUCCESS, listOf(rolled(STEALTH_TO_SNEAK_PAST, natural = 19, total = 20)), listOf(d20(19)))

        // When
        val actual = checked(fighter, STEALTH_TO_SNEAK_PAST, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard in chain mail it isn't trained with makes a strength check with disadvantage`() {
        // Given
        val wizard = theWizardIn("chain-mail")
        val expected =
            Checked(FAILURE, listOf(rolled(PLAIN_STRENGTH, natural = 2, total = 1, setAside = 19), GM_OPPORTUNITY), listOf(d20(19), d20(2)))

        // When
        val actual = checked(wizard, PLAIN_STRENGTH, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard in chain mail it isn't trained with makes a dexterity skill check with disadvantage`() {
        // Given
        val wizard = theWizardIn("chain-mail")
        val expected = Checked(SUCCESS, listOf(rolled(ACROBATICS_TO_KEEP_ITS_FOOTING, natural = 14, total = 16, setAside = 19)), listOf(d20(14), d20(19)))

        // When
        val actual = checked(wizard, ACROBATICS_TO_KEEP_ITS_FOOTING, "check-7")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour the wizard isn't trained with leaves a wisdom check alone`() {
        // Given
        val wizard = theWizardIn("chain-mail")
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 19, total = 22)), listOf(d20(19)))

        // When
        val actual = checked(wizard, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour the wizard isn't trained with leaves its constitution, intelligence and charisma checks alone`() {
        // Given
        val wizard = theWizardIn("chain-mail")
        val table = listOf(
            Ability.Constitution to Checked(
                SUCCESS, listOf(rolled(DndCheck.OfAbility(Ability.Constitution, Dc.of(12)), natural = 19, total = 21)), listOf(d20(19)),
            ),
            Ability.Intelligence to Checked(
                SUCCESS, listOf(rolled(DndCheck.OfAbility(Ability.Intelligence, Dc.of(12)), natural = 19, total = 22)), listOf(d20(19)),
            ),
            Ability.Charisma to Checked(
                SUCCESS, listOf(rolled(DndCheck.OfAbility(Ability.Charisma, Dc.of(12)), natural = 19, total = 19)), listOf(d20(19)),
            ),
        )
        val expected = table.map { (_, checked) -> checked }

        // When
        val actual = table.map { (ability, _) -> checked(wizard, DndCheck.OfAbility(ability, Dc.of(12)), "check-0") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `untrained in even light armour, the wizard makes a strength check with disadvantage`() {
        // Given
        val wizard = theWizardIn("leather-armor")
        val expected =
            Checked(FAILURE, listOf(rolled(PLAIN_STRENGTH, natural = 2, total = 1, setAside = 19), GM_OPPORTUNITY), listOf(d20(19), d20(2)))

        // When
        val actual = checked(wizard, PLAIN_STRENGTH, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chain mail the wizard stowed leaves its strength check alone`() {
        // Given
        val wizard = carrying(aRunAs(SRD_WIZARD), listOf("chain-mail"), stowed = listOf("chain-mail"))
        val expected = Checked(SUCCESS, listOf(rolled(PLAIN_STRENGTH, natural = 19, total = 18)), listOf(d20(19)))

        // When
        val actual = checked(wizard, PLAIN_STRENGTH, "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue untrained in chain mail that hampers stealth still rolls only two d20s`() {
        // Given
        val rogue = carrying(aRunAs(SRD_ROGUE), listOf("chain-mail"))
        val expected =
            Checked(FAILURE, listOf(rolled(STEALTH_TO_SNEAK_PAST, natural = 2, total = 9, setAside = 19), GM_OPPORTUNITY), listOf(d20(19), d20(2)))

        // When
        val actual = checked(rogue, STEALTH_TO_SNEAK_PAST, "check-0")

        // Then
        assertEquals(expected, actual)
    }
}
