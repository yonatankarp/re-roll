package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.after
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Searching into the shadows: Dim Light is Lightly Obscured, so a party member's Search has Disadvantage on its
// Perception check when any foe it may find stands where it sees only Dim Light, after Darkvision, Blindsight and
// Truesight have had their say, and it finds no foe on a square it doesn't see, or while Blinded. One roll looks for
// every foe, so a foe in Dim Light hampers it for one in Bright. A monster's Search may find every hero, and has
// Disadvantage only when each of them stands in Dim Light or where it doesn't see. The arena is Bright Light, but Dim
// Light down column 10 (rows 0 to 14) and Darkness on every row from 15 down.
// Each search runs on d20s showing a high face then a low one, so an unhampered check keeps the first and a hampered
// one the lower. The fighter adds +3 to Perception, a goblin warrior its Wisdom's -1; the plain goblin warrior has no
// sense beyond sight, and the made-up ones Darkvision 60 feet, Blindsight 10 feet or Truesight 30 feet.
// From inside a spell's Darkness nothing out of it is seen, so a Search there finds no foe hidden in Bright Light.

private val PLAYER = ActorId.PLAYER
private val HIDE = ActiveEffect.Source.of("tactic:hide")
private val WITH_PERCEPTION = DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Perception)
private val WITH_STEALTH = DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Stealth)

private fun aGoblinHiddenAt(stealth: Int, id: ActorId = GOBLIN) = aGoblin(id, effects = hiding(id, stealth))

private fun theRogueHiddenAt(stealth: Int): Actor = thePlayer(SRD_ROGUE, effects = hiding(PLAYER, stealth))

/** The Perception roll and the foes found, from [searcher]'s Search on d20s showing [faces]. */
private fun DndState.searchedBy(searcher: ActorId, vararg faces: Int): List<Occurrence<DndEvent>> =
    SIGHT_RULES.runFrame(DndFrame.TakeAction(searcher, TurnChoice.Search), this, ScriptedDice(faces.toList()))
        .events.filter { (it as Occurrence.Own).event !is DndEvent.BudgetSpent }

private fun perception(by: ActorId, natural: Int, total: Int, dc: Int, setAside: Int? = null) =
    Occurrence.Own(DndEvent.RollReported(by, face(natural), total, DndEvent.RollReported.Against.Check(Dc.of(dc), WITH_PERCEPTION), setAside?.let(::face)))

private fun found(foe: ActorId) = Occurrence.Own(DndEvent.EffectEnded(foe, HIDE, null))

class SearchInTheDimTest {
    @Test
    fun `the fighter searches with disadvantage for a goblin warrior hidden in dim light`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aGoblinHiddenAt(17) to Square(10, 5))
        val expected = listOf(perception(PLAYER, 9, 12, 17, setAside = 18))

        // When
        val actual = fight.searchedBy(PLAYER, 18, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter searches unhampered for a goblin warrior hidden in bright light`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aGoblinHiddenAt(17) to Square(5, 8))
        val expected = listOf(perception(PLAYER, 18, 21, 17), found(GOBLIN))

        // When
        val actual = fight.searchedBy(PLAYER, 18, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dragonborn searches with disadvantage into darkness its darkvision shows only as dim light`() {
        // Given
        val fight = aDarkenedArena(theDragonbornFighter() to Square(5, 14), aGoblinHiddenAt(17) to Square(5, 20))
        val expected = listOf(perception(PLAYER, 9, 12, 17, setAside = 18))

        // When
        val actual = fight.searchedBy(PLAYER, 18, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dragonborn searches unhampered into dim light its darkvision shows as bright`() {
        // Given
        val fight = aDarkenedArena(theDragonbornFighter() to Square(5, 5), aGoblinHiddenAt(17) to Square(10, 5))
        val expected = listOf(perception(PLAYER, 18, 21, 17), found(GOBLIN))

        // When
        val actual = fight.searchedBy(PLAYER, 18, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dragonborn searches with disadvantage into dim light beyond its darkvision`() {
        // Given
        val fight = aDarkenedArena(theDragonbornFighter() to Square(10, 14), aGoblinHiddenAt(17) to Square(10, 0))
        val expected = listOf(perception(PLAYER, 9, 12, 17, setAside = 18))

        // When
        val actual = fight.searchedBy(PLAYER, 18, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one goblin warrior hidden in dim light hampers the one search for both`() {
        // Given
        val fight = aDarkenedArena(
            theFighterWho() to Square(5, 5), aGoblinHiddenAt(17, GOBLIN) to Square(5, 8), aGoblinHiddenAt(19, GOBLIN_2) to Square(10, 5),
        )
        val expected = listOf(perception(PLAYER, 15, 18, 17, setAside = 20), found(GOBLIN))

        // When
        val actual = fight.searchedBy(PLAYER, 20, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior hidden in darkness the fighter can't see is not found and doesn't hamper the search`() {
        // Given
        val fight = aDarkenedArena(
            theFighterWho() to Square(5, 5), aGoblinHiddenAt(17, GOBLIN) to Square(5, 8), aGoblinHiddenAt(12, GOBLIN_2) to Square(5, 20),
        )
        val expected = listOf(perception(PLAYER, 20, 23, 17), found(GOBLIN))

        // When
        val actual = fight.searchedBy(PLAYER, 20, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two goblin warriors hidden in bright light leave the search unhampered`() {
        // Given
        val fight = aDarkenedArena(
            theFighterWho() to Square(5, 5), aGoblinHiddenAt(17, GOBLIN) to Square(5, 8), aGoblinHiddenAt(19, GOBLIN_2) to Square(6, 8),
        )
        val expected = listOf(perception(PLAYER, 20, 23, 17), found(GOBLIN), found(GOBLIN_2))

        // When
        val actual = fight.searchedBy(PLAYER, 20, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior searches with disadvantage for the rogue hidden in dim light`() {
        // Given
        val fight = aDarkenedArena(aGoblin() to Square(5, 5), theRogueHiddenAt(19) to Square(10, 5))
        val expected = listOf(perception(GOBLIN, 2, 1, 19, setAside = 20))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior's darkvision finds the rogue in dim light 25 feet off unhampered`() {
        // Given
        val fight = aDarkenedArena(aDarkvisionGoblin() to Square(5, 5), theRogueHiddenAt(19) to Square(10, 5))
        val expected = listOf(perception(GOBLIN, 20, 19, 19), found(PLAYER))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior's blindsight finds the rogue in dim light beside it unhampered`() {
        // Given
        val fight = aDarkenedArena(aBlindsightGoblin() to Square(10, 6), theRogueHiddenAt(19) to Square(10, 5))
        val expected = listOf(perception(GOBLIN, 20, 19, 19), found(PLAYER))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior's blindsight is no help in dim light beyond its 10 feet`() {
        // Given
        val fight = aDarkenedArena(aBlindsightGoblin() to Square(10, 8), theRogueHiddenAt(19) to Square(10, 5))
        val expected = listOf(perception(GOBLIN, 2, 1, 19, setAside = 20))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior's truesight finds the rogue in darkness unhampered`() {
        // Given
        val fight = aDarkenedArena(aTruesightGoblin() to Square(5, 15), theRogueHiddenAt(19) to Square(5, 20))
        val expected = listOf(perception(GOBLIN, 20, 19, 19), found(PLAYER))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior's truesight leaves dim light dim, so its search is hampered there`() {
        // Given
        val fight = aDarkenedArena(aTruesightGoblin() to Square(5, 5), theRogueHiddenAt(19) to Square(10, 5))
        val expected = listOf(perception(GOBLIN, 2, 1, 19, setAside = 20))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's search finds no goblin warrior hidden in darkness it can't see and is told it saw nothing`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aGoblinHiddenAt(5) to Square(5, 20))

        // When
        val actual = fight.searchedBy(PLAYER, 20, 20)

        // Then
        assertEquals(listOf(Occurrence.Own(DndEvent.SearchedBlind(PLAYER))), actual)
    }

    @Test
    fun `the blinded fighter's search finds no goblin warrior even in bright light and is told it saw nothing`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Blinded) to Square(5, 5), aGoblinHiddenAt(5) to Square(5, 8))

        // When
        val actual = fight.searchedBy(PLAYER, 20, 20)

        // Then
        assertEquals(listOf(Occurrence.Own(DndEvent.SearchedBlind(PLAYER))), actual)
    }

    @Test
    fun `the rogue hidden in bright light lifts the hampering of a goblin warrior's search for a companion in dim light`() {
        // Given
        val fight = aDarkenedArena(
            aGoblin() to Square(5, 5), theRogueHiddenAt(19) to Square(5, 8), aCompanion(effects = hiding(ALLY, 15)) to Square(10, 5),
        )
        val expected = listOf(perception(GOBLIN, 20, 19, 15), found(PLAYER), found(ALLY))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior searches with disadvantage when one hero hides in dim light and one in darkness`() {
        // Given
        val fight = aDarkenedArena(
            aGoblin() to Square(5, 5), theRogueHiddenAt(19) to Square(10, 5), aCompanion(effects = hiding(ALLY, 15)) to Square(5, 20),
        )
        val expected = listOf(perception(GOBLIN, 2, 1, 15, setAside = 20))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior searches with disadvantage and still finds the rogue hidden in darkness`() {
        // Given
        val fight = aDarkenedArena(aGoblin() to Square(5, 5), theRogueHiddenAt(1) to Square(5, 20))
        val expected = listOf(perception(GOBLIN, 2, 1, 1, setAside = 20), found(PLAYER))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded goblin warrior searches with disadvantage for the rogue hidden in bright light`() {
        // Given
        val fight = aDarkenedArena(aGoblin(effects = listOf(given(Condition.Blinded, by = PLAYER))) to Square(5, 5), theRogueHiddenAt(19) to Square(5, 8))
        val expected = listOf(perception(GOBLIN, 2, 1, 19, setAside = 20))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `help cancels the disadvantage of searching into dim light`() {
        // Given
        val fight = aDarkenedArena(
            thePlayer(SRD_FIGHTER, effects = listOf(helpedWithChecksBy(ALLY))) to Square(5, 5), aGoblinHiddenAt(17) to Square(10, 5),
        )

        // When
        val actual = fight.searchedBy(PLAYER, 18, 9).first()

        // Then
        assertEquals(perception(PLAYER, 18, 21, 17), actual)
    }

    @Test
    fun `the helped rogue's search into darkness it can't see uses up the help, so its next hide is a straight roll`() {
        // Given
        val fight = aDarkenedArena(
            thePlayer(SRD_ROGUE, effects = listOf(helpedWithChecksBy(ALLY))) to Square(5, 20), aGoblinHiddenAt(5) to Square(5, 24),
        )
        val searched = fight.searchedBy(PLAYER, 20, 20)
        val expected = Occurrence.Own(
            DndEvent.RollReported(PLAYER, face(2), 9, DndEvent.RollReported.Against.Check(Dc.of(15), WITH_STEALTH)),
        )

        // When
        val actual = fight.after(*searched.map { (it as Occurrence.Own).event }.toTypedArray())
            .let { SIGHT_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.Hide(TurnChoice.Spending.Action)), it, ScriptedDice(listOf(2, 20))) }
            .events.first { (it as Occurrence.Own).event is DndEvent.RollReported }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded goblin warrior's blindsight finds the rogue hidden beside it unhampered`() {
        // Given
        val fight = aDarkenedArena(aBlindsightGoblin(GOBLIN, Condition.Blinded) to Square(5, 6), theRogueHiddenAt(19) to Square(5, 5))
        val expected = listOf(perception(GOBLIN, 20, 19, 19), found(PLAYER))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `poisoned and searching into dim light is one disadvantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Poisoned) to Square(5, 5), aGoblinHiddenAt(17) to Square(10, 5))
        val expected = listOf(perception(PLAYER, 9, 12, 17, setAside = 18))

        // When
        val actual = fight.searchedBy(PLAYER, 18, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter standing in its own darkness searches blind for a goblin warrior hidden in bright light, though out of it it rolls`() {
        // Given: the darkness spreads 15 feet round 5,5, the goblin warrior hidden 35 feet off on 12,5
        val darkened = theFighterWho().copy(effects = listOf(darkenedFrom(Square(5, 5))))
        val rows = mapOf(
            "in its darkness" to aDarkenedArena(darkened to Square(5, 5), aGoblinHiddenAt(17) to Square(12, 5)),
            "with no darkness" to aDarkenedArena(theFighterWho() to Square(5, 5), aGoblinHiddenAt(17) to Square(12, 5)),
        )
        val expected = mapOf(
            "in its darkness" to listOf(Occurrence.Own(DndEvent.SearchedBlind(PLAYER))),
            "with no darkness" to listOf(perception(PLAYER, 18, 21, 17), found(GOBLIN)),
        )

        // When
        val actual = rows.mapValues { (_, fight) -> fight.searchedBy(PLAYER, 18, 9) }

        // Then
        assertEquals(expected, actual)
    }
}
