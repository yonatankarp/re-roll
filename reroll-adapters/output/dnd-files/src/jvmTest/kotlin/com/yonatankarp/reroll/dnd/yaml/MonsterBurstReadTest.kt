package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's spell attack whose shard explodes, hit or miss, as Ice Knife's: the burst round its target plays where
// every piece of it does, a save of one ability against the printed DC, a failure taking its damage and a success none.
// Any piece it does not play is told and the burst left off, the attack playing without it, as a weapon attack's burst is.

/** A burst round the target, a Dexterity save against DC 19 for 2d6 Cold damage, with [more] keys beside. */
private fun aBurst(dc: String = "{ base: 19, add: [] }", more: String = "") =
    ", burst: { radius: 5, ability: dex, dc: $dc, damage: [{ amount: { dice: 2d6 }, type: cold }]$more }"

/** A burst as it plays: how far it reaches, the save, its DC and the damage a failure takes. */
private data class BurstSeen(val radius: Int, val ability: Ability, val dc: Int, val damage: List<DamageSeen>)

private fun Monster.burstSeen(): List<BurstSeen?> = actions.map { action ->
    action.burst?.let { BurstSeen(it.radius, it.ability, it.dc.value, it.damage.map { part -> part.seen(stats()) }) }
}

/** The weapon claw of `MonsterFiles`, its resolution given [more]. */
private fun aClawWith(more: String) = A_CLAW.replace("type: slashing }]", "type: slashing }]$more")

class MonsterBurstReadTest {
    @Test
    fun `a spell attack's burst plays with its radius, its save, its printed dc and its damage`() {
        // Given
        val expected = listOf(BurstSeen(5, Ability.Dexterity, 19, listOf(DamageSeen(DamageType.Cold, listOf(6, 6), 2)))) to
            emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("actions: [${anIceKnife(aBurst())}]")
        val actual = read.monster.burstSeen() to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack with no burst bursts in nothing`() {
        // Given
        val expected = listOf<BurstSeen?>(null)

        // When
        val actual = aMonsterWith("actions: [${anIceKnife()}]").monster.burstSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst whose success takes half is told and the attack plays without it`() {
        // Given
        val expected = Triple(
            listOf(NotPlayedYet("actions.0.activation.resolution.burst.half", "half")),
            listOf(KnownAction.Id.Printed(0)),
            listOf<BurstSeen?>(null),
        )

        // When
        val read = aMonsterWith("actions: [${anIceKnife(aBurst(more = ", half: true"))}]")
        val actual = Triple(read.notPlayed, read.monster.stats().actions.map { it.id }, read.monster.burstSeen())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst whose success takes none as written plays`() {
        // Given
        val expected = listOf(BurstSeen(5, Ability.Dexterity, 19, listOf(DamageSeen(DamageType.Cold, listOf(6, 6), 2))))

        // When
        val actual = aMonsterWith("actions: [${anIceKnife(aBurst(more = ", half: false"))}]").monster.burstSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst that names other creatures is told and left off`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.burst.others", "others")) to listOf<BurstSeen?>(null)

        // When
        val read = aMonsterWith("actions: [${anIceKnife(aBurst(more = ", others: true"))}]")
        val actual = read.notPlayed to read.monster.burstSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst whose dc adds to its base is told and left off`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.burst.dc.add", "add")) to listOf<BurstSeen?>(null)

        // When
        val read = aMonsterWith("actions: [${anIceKnife(aBurst(dc = "{ base: 0, add: [{ kind: spellSaveDc }] }"))}]")
        val actual = read.notPlayed to read.monster.burstSeen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon attack's burst is told and the attack plays without it`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.burst", "burst")) to listOf(KnownAction.Id.Printed(0))

        // When
        val read = aMonsterWith("actions: [${aClawWith(aBurst())}]")
        val actual = read.notPlayed to read.monster.stats().actions.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd's silver dragons' ice knives burst as printed`() {
        // Given
        val expected = mapOf(
            "adult" to listOf(null, BurstSeen(5, Ability.Dexterity, 19, listOf(DamageSeen(DamageType.Cold, listOf(6, 6), 2)))),
            "ancient" to listOf(null, BurstSeen(5, Ability.Dexterity, 23, listOf(DamageSeen(DamageType.Cold, listOf(6, 6, 6), 3)))),
        )

        // When
        val actual = expected.keys.associateWith { age -> shipped<MonsterEntry>("srd52:monster/$age-silver-dragon").monster.burstSeen() }

        // Then
        assertEquals(expected, actual)
    }
}
