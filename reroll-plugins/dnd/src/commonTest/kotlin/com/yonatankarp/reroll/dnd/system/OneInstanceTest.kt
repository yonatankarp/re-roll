package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Damage dealt in several parts at once, by type or by what rides a hit, is one instance of damage: what the whole of
// it leaves over past the Hit Points it found kills a party member outright at its maximum, it fails Death Saving
// Throws only when it found the hero at 0, once, and the hero is told downed or defeated after the last of it. The
// Avatar of Death's Reaping Scythe deals its d8 face + 3 Slashing, then the face of its next d8 Necrotic. The wizard's
// maximum is 8 and the fighter's 12.

private val PLAYER = ActorId.PLAYER

private fun theAvatarAt(player: Actor) =
    anArena(aGoblin(AVATAR, statBlock = AVATAR_OF_DEATH) to Square(5, 4), player to Square(5, 5))

// The parts of the damage told of the player, and the player told downed or defeated, in the order they are.
private fun List<Occurrence<DndEvent>>.toldOfThePlayer() = filter { occurrence ->
    when (occurrence) {
        is Occurrence.Own -> (occurrence.event as? DndEvent.Damaged)?.actor == PLAYER
        is Occurrence.Told -> occurrence.event.let { (it as? NarrativeEvent.ActorDowned)?.actor == PLAYER || (it as? NarrativeEvent.ActorDefeated)?.actor == PLAYER }
    }
}

class OneInstanceTest {
    @Test
    fun `a two type hit whose total left over is the wizard's maximum kills it outright though neither part alone does`() {
        // Given: 6 Slashing drops the wizard at 1 with 5 left over, and 3 Necrotic leaves 8 over in all
        val expected = Dealt(
            listOf(damagedBy(PLAYER, 6, DamageType.Slashing), damagedBy(PLAYER, 3, DamageType.Necrotic, massive = true, failures = 3), downed(PLAYER), defeated(PLAYER)),
            listOf(3, 3),
        )

        // When
        val actual = dealtIn(theAvatarAt(thePlayer(SRD_WIZARD, hp = 1)), AVATAR, REAPING_SCYTHE, PLAYER, 3, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a two type hit that drops the wizard short of its maximum fails no death save with its later part`() {
        // Given: 6 Slashing drops the wizard at 2 with 4 left over, and 3 Necrotic leaves 7 over in all
        val expected = Dealt(listOf(damagedBy(PLAYER, 6, DamageType.Slashing), damagedBy(PLAYER, 3, DamageType.Necrotic), downed(PLAYER)), listOf(3, 3))

        // When
        val actual = dealtIn(theAvatarAt(thePlayer(SRD_WIZARD, hp = 2)), AVATAR, REAPING_SCYTHE, PLAYER, 3, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard downed by a hit's first part and killed outright by its second is told downed then defeated after both`() {
        // Given: 6 Slashing drops the wizard at 1, then 8 Necrotic, 13 over in all
        val expected = Dealt(
            listOf(damagedBy(PLAYER, 6, DamageType.Slashing), damagedBy(PLAYER, 8, DamageType.Necrotic, massive = true, failures = 3), downed(PLAYER), defeated(PLAYER)),
            listOf(3, 8),
        )

        // When
        val actual = dealtIn(theAvatarAt(thePlayer(SRD_WIZARD, hp = 1)), AVATAR, REAPING_SCYTHE, PLAYER, 3, 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a two type hit on the fighter at 0 kills it outright when its total reaches the maximum`() {
        // Given: 11 Slashing and 8 Necrotic, each under the fighter's 12, 19 in all
        val expected = Dealt(
            listOf(damagedBy(PLAYER, 11, DamageType.Slashing, failures = 1), damagedBy(PLAYER, 8, DamageType.Necrotic, massive = true, failures = 3), defeated(PLAYER)),
            listOf(8, 8),
        )

        // When
        val actual = dealtIn(theAvatarAt(thePlayer(SRD_FIGHTER, hp = 0)), AVATAR, REAPING_SCYTHE, PLAYER, 8, 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a two type hit on the fighter at 0 short of its maximum fails one death save`() {
        // Given: 4 Slashing and 1 Necrotic, 5 in all
        val expected = Dealt(listOf(damagedBy(PLAYER, 4, DamageType.Slashing, failures = 1), damagedBy(PLAYER, 1, DamageType.Necrotic)), listOf(1, 1))

        // When
        val actual = dealtIn(theAvatarAt(thePlayer(SRD_FIGHTER, hp = 0)), AVATAR, REAPING_SCYTHE, PLAYER, 1, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed save against two types of damage is one instance that kills the wizard outright at its maximum`() {
        // Given: 6 Fire drops the wizard at 1 with 5 left over, and 3 Radiant leaves 8 over in all; the d20 fails DC 12
        val fight = theAvatarAt(thePlayer(SRD_WIZARD, hp = 1))
        val expected = listOf(damagedBy(PLAYER, 6, DamageType.Fire), damagedBy(PLAYER, 3, DamageType.Radiant, massive = true, failures = 3), downed(PLAYER), defeated(PLAYER))

        // When
        val actual = fight.savedAgainst(
            fight.actors.getValue(AVATAR), Ability.Dexterity, mapOf(DamageType.Fire to 6, DamageType.Radiant to 3), SavedDamage.None, PLAYER,
            ARENA_RULEBOOK, ScriptedDice(listOf(2)), dc = Dc.of(12),
        ).events.toldOfThePlayer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two types of damage dealt at once, as a miss deals its half, drop the wizard with no death save failed`() {
        // Given: 6 Acid drops the wizard at 2 with 4 left over, and 3 Fire leaves 7 over in all
        val fight = theAvatarAt(thePlayer(SRD_WIZARD, hp = 2))
        val expected = listOf(damagedBy(PLAYER, 6, DamageType.Acid), damagedBy(PLAYER, 3, DamageType.Fire), downed(PLAYER))

        // When
        val actual = fight.dealt(PLAYER, mapOf(DamageType.Acid to 6, DamageType.Fire to 3), critical = false, ARENA_RULEBOOK, ScriptedDice(emptyList())).toldOfThePlayer()

        // Then
        assertEquals(expected, actual)
    }
}
