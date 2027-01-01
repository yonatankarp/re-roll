package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What a spell cast with the Reaction answers: being hit by an attack roll, or taking damage from a creature, and
// whether its caster must see that creature (the trigger's `seen`), and being targeted by a spell it names.

/** A Reaction that strikes a foe within 60 feet with 2d10 Fire on a failed Dexterity save, half on a success, set off by [trigger]. */
private fun aStrikeBackOn(trigger: String): SpellEntry = aSpellCast(
    "cost: [reaction, slot], trigger: { $trigger }, targeting: { creatures: 1, range: 60, side: enemy }, " +
        "resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 2d10 }, type: fire }], onSuccessDamage: half }",
)

class SpellTriggerReadTest {
    @Test
    fun `being hit by an attack roll is the trigger shield answers`() {
        // Given
        val expected = Spell.Trigger.HIT

        // When
        val actual = aStrikeBackOn("hitByAttack: true").spell?.trigger

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `being targeted by a spell it names besides being hit keeps that spell, nothing told`() {
        // Given
        val expected = Spell.Trigger(Spell.Trigger.On.Hit, targetedBy = Spell.Id(requireNotNull(ContentId.parse("a:spell/darts")))) to emptyList<NotPlayedYet>()

        // When
        val read = aStrikeBackOn("hitByAttack: true, targetedBySpell: 'a:spell/darts'")
        val actual = read.spell?.trigger to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped shield answers magic missile besides a hit`() {
        // Given
        val expected = Spell.Trigger(Spell.Trigger.On.Hit, targetedBy = Spell.Id(requireNotNull(ContentId.parse("srd52:spell/magic-missile"))))

        // When
        val actual = shipped<SpellEntry>("srd52:spell/shield").spell?.trigger

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking damage plays, the creature behind it seen or not`() {
        // Given
        val expected = Spell.Trigger(Spell.Trigger.On.Damaged)

        // When
        val actual = aStrikeBackOn("damaged: true").spell?.trigger

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking damage from a creature the caster sees keeps that it must be seen`() {
        // Given
        val expected = Spell.Trigger(Spell.Trigger.On.Damaged, seen = true)

        // When
        val actual = aStrikeBackOn("damaged: true, seen: true").spell?.trigger

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trigger that is both a hit and damage is told whole`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.trigger", "trigger")) to null

        // When
        val actual = aStrikeBackOn("hitByAttack: true, damaged: true").let { it.notPlayed to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage from a creature within some distance is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.trigger.within", "within")) to null

        // When
        val actual = aStrikeBackOn("damaged: true, within: 5").let { it.notPlayed to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell cast with its action has no trigger`() {
        // Given
        val expected: Spell.Trigger? = null

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, $A_SPELL_ATTACK").spell?.trigger

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hellish rebuke answers damage from a creature its caster sees`() {
        // Given
        val expected = Spell.Trigger(Spell.Trigger.On.Damaged, seen = true) to emptyList<NotPlayedYet>()

        // When
        val rebuke = shipped<SpellEntry>("srd52:spell/hellish-rebuke")
        val actual = rebuke.spell?.trigger to rebuke.notPlayed.filter { it.at.startsWith("activation") }

        // Then
        assertEquals(expected, actual)
    }
}
