package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's spell attack (`type: spell`), as one its Spellcasting casts, plays as a weapon attack does: at its
// printed bonus to hit, within its range, for its damage, known as a spell attack; one worked out from an ability stays
// told. Its burst, a save around the target, is read in `MonsterBurstReadTest`.

/** An Ice Knife that costs the action, +11 to hit within 60 feet for 1d10 Piercing damage, with [more] on its resolution. */
internal fun anIceKnife(more: String = "") = anAttack(
    "Ice Knife",
    "{ cost: [action], targeting: { creatures: 1, range: 60, side: enemy }, resolution: { kind: attack, " +
        "attack: { type: spell, flatBonus: 11 }, damage: [{ amount: { dice: 1d10 }, type: piercing }]$more } }",
)

class MonsterSpellAttackReadTest {
    @Test
    fun `a spell attack plays at its printed bonus within its range for its damage, known as a spell attack`() {
        // Given
        val expected = listOf(
            ActionSeen(KnownAction.Id.Printed(0), 11, 60, null, listOf(DamageSeen(DamageType.Piercing, listOf(10), 1)), null, spell = true),
        ) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("actions: [${anIceKnife()}]")
        val actual = seen(read.monster).actions to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon attack is no spell attack`() {
        // Given
        val expected = listOf(false)

        // When
        val actual = seen(aMonsterWith("actions: [$A_CLAW]").monster).actions.map { it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack marked spell true plays as it does unmarked, and is known as a spell`() {
        // Given
        val marked = anIceKnife().replaceFirst("{ name: Ice Knife,", "{ name: Ice Knife, spell: true,")
        val expected = seen(aMonsterWith("actions: [${anIceKnife()}]").monster).actions to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("actions: [$marked]")
        val actual = seen(read.monster).actions to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack marked spell false contradicts itself, so it is told and left out`() {
        // Given
        val marked = anIceKnife().replaceFirst("{ name: Ice Knife,", "{ name: Ice Knife, spell: false,")
        val expected = emptyList<ActionSeen>() to NotPlayedYet("actions.0.spell", "spell")

        // When
        val read = aMonsterWith("actions: [$marked]")
        val actual = seen(read.monster).actions to read.notPlayed.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon attack marked spell false plays, no spell attack`() {
        // Given
        val marked = A_CLAW.replaceFirst("{ name: Claw,", "{ name: Claw, spell: false,")
        val expected = listOf(false) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("actions: [$marked]")
        val actual = seen(read.monster).actions.map { it.spell } to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack worked out from an ability stays told`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.attack.ability", "ability"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${anIceKnife().replace("flatBonus: 11", "ability: int")}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each spell attack the srd ships that plays is one its stat block casts with the action`() {
        // Given
        val expected = listOf(
            "adult-black-dragon: Melf’s Acid Arrow", "adult-brass-dragon: Scorching Ray", "adult-bronze-dragon: Guiding Bolt",
            "adult-gold-dragon: Guiding Bolt", "adult-red-dragon: Scorching Ray", "adult-silver-dragon: Ice Knife",
            "ancient-black-dragon: Melf’s Acid Arrow", "ancient-brass-dragon: Scorching Ray", "ancient-bronze-dragon: Guiding Bolt",
            "ancient-gold-dragon: Guiding Bolt", "ancient-red-dragon: Scorching Ray", "ancient-silver-dragon: Ice Knife",
            "green-hag: Ray of Sickness",
        )

        // When
        val actual = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
            .flatMap { entry -> entry.monster.actions.filter { it.spell }.map { "${entry.id.toString().substringAfter("/")}: ${it.name}" } }
            .sorted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd's silver dragons play their rend and their ice knife at their printed places`() {
        // Given
        val expected = listOf(0, 4).map(KnownAction.Id::Printed).let { mapOf("adult" to it, "ancient" to it) }

        // When
        val actual = expected.keys.associateWith { age ->
            shipped<MonsterEntry>("srd52:monster/$age-silver-dragon").monster.stats().actions.map { it.id }
        }

        // Then
        assertEquals(expected, actual)
    }
}
