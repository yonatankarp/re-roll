package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's spell attack (`type: spell`), as one its Spellcasting casts, plays as a weapon attack does: at its
// printed bonus to hit, within its range, for its damage, known as a spell attack. Its burst, a save around the target,
// is told and left off; one worked out from an ability stays told.

/** An Ice Knife that costs the action, +11 to hit within 60 feet for 1d10 Piercing damage, with [more] on its resolution. */
private fun anIceKnife(more: String = "") = anAttack(
    "Ice Knife",
    "{ cost: [action], targeting: { creatures: 1, range: 60, side: enemy }, resolution: { kind: attack, " +
        "attack: { type: spell, flatBonus: 11 }, damage: [{ amount: { dice: 1d10 }, type: piercing }]$more } }",
)

// The burst of cold around Ice Knife's target, a Dexterity save against DC 19 for 2d6 Cold damage.
private const val BURST = ", burst: { radius: 5, ability: dex, dc: 19, damage: [{ amount: { dice: 2d6 }, type: cold }] }"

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
    fun `a spell attack's burst is told and the attack plays without it`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.burst", "burst")) to listOf(KnownAction.Id.Printed(0))

        // When
        val read = aMonsterWith("actions: [${anIceKnife(BURST)}]")
        val actual = read.notPlayed to read.monster.stats().actions.map { it.id }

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
