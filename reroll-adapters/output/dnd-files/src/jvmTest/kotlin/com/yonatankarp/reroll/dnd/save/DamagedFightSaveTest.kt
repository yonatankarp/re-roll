package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.battlemap.Placement
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// D&D saves of a fight whose Initiative order is not everyone in it once, that holds an enemy that is no monster or
// someone who is neither a character nor a monster, or whose grid is larger than any fight's: each is refused, never
// read into a fight whose turns name someone who is not there or that the rules cannot reckon.

private const val THE_STATE = "save.log.0.events.0.state.system"

/** The rearguard fight's order as a save of every kind of state writes it: the player, the goblin, then the ally. */
private const val THE_ORDER = """"order":["player","rearguard:goblin-warrior-1","ally"]"""

/** Those set apart as a save of every kind of state writes them: the fallen thief and the player's character. */
private const val THOSE_APART = """"apart":["fallen","player"]"""

/** The rearguard goblin's stat block as a save of every kind of state writes it, first of all, before its fight's plan. */
private const val THE_GOBLINS_STAT_BLOCK = """"monster":"srd52:monster/goblin-warrior""""

/** A save of every kind of state whose rearguard goblin has no stat block: neither a character nor a monster. */
private fun aFightWithAGoblinThatHasNoStatBlock() =
    SavedText(dndJsonSaves.write(aSaveHolding(state = EVERY_STATE)).text.replaceFirst(THE_GOBLINS_STAT_BLOCK, """"monster":null"""))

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

/** The wood elf thief, fighting for the goblins: an enemy with a character and no stat block. */
private val THE_THIEF_FOR_THE_GOBLINS = Actor(
    THE_ROGUE, Actor.Side.Enemy, 21, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), A_WOOD_ELF_THIEF, false, null,
)

/** The ally, dead and with no character: neither a character nor a monster. */
private val THE_DEAD_ALLY_WITH_NO_CHARACTER = Actor(
    THE_ROGUE, Actor.Side.Party, 0, 0, Actor.DeathSaves(0, 3), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), null, false, null,
)

/** The rearguard fight, the thief in it fighting for the goblins. */
private fun aFightWithTheThiefForTheGoblins() =
    DndState(listOf(THE_DYING_CLERIC, THE_THIEF_FOR_THE_GOBLINS, THE_GOBLIN_WARRIOR), combat = THE_FIGHT)

/** The rearguard fight begun with the ally dead and with no character, so only the player and the goblin rolled. */
private fun aFightTheDeadAllyWithNoCharacterNeverJoined() = DndState(
    listOf(THE_DYING_CLERIC, THE_DEAD_ALLY_WITH_NO_CHARACTER, THE_GOBLIN_WARRIOR),
    combat = Combat(
        THE_REARGUARD, listOf(ActorId.PLAYER, THE_GOBLIN), 1, 2, THE_PLACEMENT, THE_GROUND, SOMEWHERE_TO_FLEE, THE_LOOT, 1,
        emptyMap(), null, emptyList(),
    ),
)

/** The rearguard fight, its creatures where they stand, set out on a bare grid of [grid]. */
private fun aFightOnAGridOf(grid: GridSize) = DndState(
    listOf(THE_DYING_CLERIC, THE_THIEF, THE_GOBLIN_WARRIOR),
    combat = Combat(
        THE_REARGUARD, listOf(ActorId.PLAYER, THE_GOBLIN, THE_ROGUE), 1, 2,
        requireNotNull(Placement.parse(grid, THE_PLACEMENT.positions)),
        Terrain(grid, Walls(emptySet(), emptySet()), emptySet(), emptySet(), emptySet()), SOMEWHERE_TO_FLEE, THE_LOOT, 1,
        emptyMap(), null, emptyList(),
    ),
)

/** The largest battlemap's grid, 60 squares each way. */
private val THE_LARGEST_BATTLEMAPS_GRID = GridSize(60, 60)

/** The player's Heroic Inspiration reroll of a printed attack at the goblin, the 14 of its two d20s kept, as JSON. */
private fun aRerollKeeping14() = theJsonOfTheOneIn(
    aSaveHolding(frames = listOf(DndFrame.Reroll(ActorId.PLAYER, KnownAction.Id.Printed(0), THE_GOBLIN, kept = D20Face.of(14)))),
)

class DamagedFightSaveTest {
    @Test
    fun `a reroll keeping a die of 0 or of 21 is malformed at its frame, and one of text at its kept die`() {
        // Given: no d20 shows 0 or 21, so the frame cannot be built; a text is not a whole number at all
        val atTheFrame = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.frame"))
        val expected = listOf(atTheFrame, atTheFrame, SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.frame.kept")))
        val reroll = aRerollKeeping14()

        // When
        val actual = listOf("0", "21", "\"fourteen\"").map { kept ->
            dndJsonSaves.read(aSaveTextWith(reroll.replace("\"kept\":14", "\"kept\":$kept")))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight holding an ally fighting for the enemy is malformed at the state`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = aFightWithTheThiefForTheGoblins())))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight holding an ally dead before it began with no character is malformed at the state`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = aFightTheDeadAllyWithNoCharacterNeverJoined())))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight keeping a death for a living member of the party is malformed at the state`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))
        val text = dndJsonSaves.write(aSaveHolding(state = EVERY_STATE)).text
            .replace("""{"actor":"fallen","round":1}""", """{"actor":"ally","round":1}""")

        // When
        val actual = dndJsonSaves.read(SavedText(text))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight keeping two deaths for one member of the party is malformed, not merged`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_STATE.combat"))
        val text = dndJsonSaves.write(aSaveHolding(state = EVERY_STATE)).text
            .replace("""{"actor":"fallen","round":1}""", """{"actor":"fallen","round":1},{"actor":"fallen","round":1}""")

        // When
        val actual = dndJsonSaves.read(SavedText(text))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight on the largest battlemap's grid reads as saved`() {
        // Given
        val save = aSaveHolding(state = aFightOnAGridOf(THE_LARGEST_BATTLEMAPS_GRID))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight on a grid a row larger than the largest battlemap's is malformed at its grid`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_STATE.combat.placement.grid"))
        val grid = GridSize(THE_LARGEST_BATTLEMAPS_GRID.width, THE_LARGEST_BATTLEMAPS_GRID.height + 1)

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = aFightOnAGridOf(grid))))

        // Then
        assertEquals(expected, actual)
    }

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
    fun `a fight's order leaving out the living ally, with no one set apart in it, is malformed at the state`() {
        // Given
        val onlyTheFallenApart = aFightSavedWithTheOrder("""["player","rearguard:goblin-warrior-1"]""").text
            .replace(THOSE_APART, """"apart":["fallen"]""")
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(SavedText(onlyTheFallenApart))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight for the player's character set apart, leaving out the living ally not apart, is read`() {
        // Given
        val expected = true

        // When
        val actual = dndJsonSaves.read(aFightSavedWithTheOrder("""["player","rearguard:goblin-warrior-1"]""")) is SaveFormat.Read.Saved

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
