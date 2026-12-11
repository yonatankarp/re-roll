package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// D&D saves of a fight whose Initiative order is not everyone in it once, or that holds someone who is neither a
// character nor a monster: each is refused at the state, never read
// into a fight whose turns name someone who is not there.

private const val THE_STATE = "save.log.0.events.0.state.system"

/** The rearguard fight's order as a save of every kind of state writes it: the player, the goblin, then the ally. */
private const val THE_ORDER = """"order":["player","rearguard:goblin-warrior-1","ally"]"""

/** The rearguard goblin's stat block as a save of every kind of state writes it. */
private const val THE_GOBLINS_STAT_BLOCK = """"monster":"srd52:monster/goblin-warrior""""

/** A save of every kind of state whose rearguard goblin has no stat block: neither a character nor a monster. */
private fun aFightWithAGoblinThatHasNoStatBlock() =
    SavedText(dndJsonSaves.write(aSaveHolding(state = EVERY_STATE)).text.replace(THE_GOBLINS_STAT_BLOCK, """"monster":null"""))

/** A save of every kind of state whose fight has [order] for its Initiative order, written as JSON. */
private fun aFightSavedWithTheOrder(order: String) =
    SavedText(dndJsonSaves.write(aSaveHolding(state = EVERY_STATE)).text.replace(THE_ORDER, """"order":$order"""))

/** The wood elf thief, dead: no Hit Points and three failed Death Saving Throws. */
private val THE_DEAD_THIEF = Actor(
    THE_ROGUE, Actor.Side.Party, 0, 0, Actor.DeathSaves(0, 3), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), A_WOOD_ELF_THIEF, false, null,
)

/** The goblin warrior, slain: a monster with no Hit Points is dead. */
private val THE_SLAIN_GOBLIN = Actor(
    THE_GOBLIN, Actor.Side.Enemy, 0, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), null, false, Monster.Id(GOBLIN_WARRIOR),
)

/** The rearguard fight with the goblin slain in it, its order only the player and the ally, as no fight could be. */
private fun aFightLeavingOutTheSlainGoblin() = DndState(
    listOf(THE_DYING_CLERIC, THE_THIEF, THE_SLAIN_GOBLIN),
    combat = Combat(
        THE_REARGUARD, listOf(ActorId.PLAYER, THE_ROGUE), 1, 2, THE_PLACEMENT, THE_GROUND, SOMEWHERE_TO_FLEE, THE_LOOT, 1,
        emptyMap(), null, emptyList(),
    ),
)

/** The rearguard fight begun with the thief already dead, so only the player and the goblin rolled Initiative. */
private fun aFightTheDeadThiefNeverJoined() = DndState(
    listOf(THE_DYING_CLERIC, THE_DEAD_THIEF, THE_GOBLIN_WARRIOR),
    combat = Combat(
        THE_REARGUARD, listOf(ActorId.PLAYER, THE_GOBLIN), 1, 2, THE_PLACEMENT, THE_GROUND, SOMEWHERE_TO_FLEE, THE_LOOT, 1,
        emptyMap(), null, emptyList(),
    ),
)

class DamagedFightSaveTest {
    @Test
    fun `a fight's order naming someone not in the state is malformed at the state`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(aFightSavedWithTheOrder("""["player","rearguard:goblin-warrior-1","ally","nobody-at-all"]"""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's order naming the player twice is malformed at the state`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(aFightSavedWithTheOrder("""["player","rearguard:goblin-warrior-1","ally","player"]"""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's order leaving out the goblin fighting in it is malformed at the state`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(aFightSavedWithTheOrder("""["player","ally"]"""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's order leaving out the living ally is malformed at the state`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(aFightSavedWithTheOrder("""["player","rearguard:goblin-warrior-1"]"""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's order leaving out the goblin slain in it is malformed at the state`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = aFightLeavingOutTheSlainGoblin())))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight holding a goblin with no stat block is malformed at the state`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(aFightWithAGoblinThatHasNoStatBlock())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight leaving out of its order the ally who was dead before it began reads as saved`() {
        // Given
        val save = aSaveHolding(state = aFightTheDeadThiefNeverJoined())
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }
}
