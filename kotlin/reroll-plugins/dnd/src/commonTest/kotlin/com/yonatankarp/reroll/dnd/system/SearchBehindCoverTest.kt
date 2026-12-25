package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Searching past cover: no sense, Blindsight and Truesight included, sees a creature behind Total Cover. A party
// searcher finds no foe hidden there, whatever its light, and that foe doesn't set the check's DC. A monster searcher
// counts a hero there as one it doesn't see: it may still find it, by hearing, and the hero sets the DC but lifts no
// Disadvantage. Half and Three-Quarters Cover hide nothing. The searcher stands on 5, 10; the hidden foe beside it, on
// 3, 10, is behind a wall down column 4 (rows 8 to 12), or behind a half or three-quarters cover square on 4, 10. The
// ground is Bright Light but Dim Light on 10, 10, and the foe's square may be Dim or Darkness. Each search runs on d20s
// showing a high face then a low one, so an unhampered check keeps the first and a hampered one the lower. The fighter
// adds +3 to Perception, a goblin warrior -1.

private val PLAYER = ActorId.PLAYER
private val HIDE = ActiveEffect.Source.of("tactic:hide")
private val WITH_PERCEPTION = DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Perception)
private val SEARCHER = Square(5, 10)
private val BESIDE = Square(3, 10)
private val IN_THE_DIM = Square(10, 10)
private val WITH_STEALTH = DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Stealth)

private enum class Between { Wall, Half, ThreeQuarters }

private enum class Lit { Bright, Dim, Dark }

private fun ground(between: Between, beside: Lit = Lit.Bright) = Terrain(
    GridSize(30, 30),
    Walls(if (between == Between.Wall) (8..12).map { Square(4, it) }.toSet() else emptySet(), emptySet()),
    emptySet(),
    if (between == Between.Half) setOf(Square(4, 10)) else emptySet(),
    if (between == Between.ThreeQuarters) setOf(Square(4, 10)) else emptySet(),
    dim = setOf(IN_THE_DIM) + if (beside == Lit.Dim) setOf(BESIDE) else emptySet(),
    dark = if (beside == Lit.Dark) setOf(BESIDE) else emptySet(),
)

private fun aFight(between: Between, vararg standing: Pair<Actor, Square>, beside: Lit = Lit.Bright): DndState =
    anArena(*standing, terrain = ground(between, beside))

private fun theRogueHiddenAt(stealth: Int): Actor = thePlayer(SRD_ROGUE, effects = hiding(PLAYER, stealth))

/** The Perception roll and the foes found, from [searcher]'s Search on d20s showing [faces]. */
private fun DndState.searchedBy(searcher: ActorId, vararg faces: Int): List<Occurrence<DndEvent>> =
    SIGHT_RULES.runFrame(DndFrame.TakeAction(searcher, TurnChoice.Search), this, ScriptedDice(faces.toList()))
        .events.filter { (it as Occurrence.Own).event !is DndEvent.BudgetSpent }

private fun perception(by: ActorId, natural: Int, total: Int, dc: Int, setAside: Int? = null) =
    Occurrence.Own(DndEvent.RollReported(by, face(natural), total, DndEvent.RollReported.Against.Check(Dc.of(dc), WITH_PERCEPTION), setAside?.let(::face)))

private fun found(foe: ActorId) = Occurrence.Own(DndEvent.EffectEnded(foe, HIDE, null))

class SearchBehindCoverTest {
    @Test
    fun `a goblin warrior's blindsight doesn't see the rogue hidden beside it behind a wall, so it searches with disadvantage`() {
        // Given
        val fight = aFight(Between.Wall, aBlindsightGoblin() to SEARCHER, theRogueHiddenAt(10) to BESIDE)
        val expected = listOf(perception(GOBLIN, 12, 11, 10, setAside = 20), found(PLAYER))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded goblin warrior's blindsight doesn't see the rogue hidden beside it behind a wall, so it searches with disadvantage`() {
        // Given
        val fight = aFight(Between.Wall, aBlindsightGoblin(GOBLIN, Condition.Blinded) to SEARCHER, theRogueHiddenAt(10) to BESIDE)
        val expected = listOf(perception(GOBLIN, 12, 11, 10, setAside = 20), found(PLAYER))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior's truesight doesn't see the rogue hidden beside it behind a wall, so it searches with disadvantage`() {
        // Given
        val fight = aFight(Between.Wall, aTruesightGoblin() to SEARCHER, theRogueHiddenAt(10) to BESIDE)
        val expected = listOf(perception(GOBLIN, 12, 11, 10, setAside = 20), found(PLAYER))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior searches with disadvantage and can find the rogue hidden beside it behind a wall`() {
        // Given
        val fight = aFight(Between.Wall, aGoblin() to SEARCHER, theRogueHiddenAt(10) to BESIDE)
        val expected = listOf(perception(GOBLIN, 12, 11, 10, setAside = 20), found(PLAYER))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior's blindsight finds the rogue hidden beside it behind half cover unhampered`() {
        // Given
        val fight = aFight(Between.Half, aBlindsightGoblin() to SEARCHER, theRogueHiddenAt(19) to BESIDE)
        val expected = listOf(perception(GOBLIN, 20, 19, 19), found(PLAYER))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter finds a goblin warrior hidden behind three-quarters cover`() {
        // Given
        val fight = aFight(Between.ThreeQuarters, theFighterWho() to SEARCHER, aGoblin(effects = hiding(GOBLIN, 17)) to BESIDE)
        val expected = listOf(perception(PLAYER, 18, 21, 17), found(GOBLIN))

        // When
        val actual = fight.searchedBy(PLAYER, 18, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's search finds no goblin warrior hidden behind a wall and is told it saw nothing`() {
        // Given
        val fight = aFight(Between.Wall, theFighterWho() to SEARCHER, aGoblin(effects = hiding(GOBLIN, 1)) to BESIDE)

        // When
        val actual = fight.searchedBy(PLAYER, 20, 20)

        // Then
        assertEquals(listOf(Occurrence.Own(DndEvent.SearchedBlind(PLAYER))), actual)
    }

    @Test
    fun `the fighter's search finds no goblin warrior hidden behind a wall in dim light and is told it saw nothing`() {
        // Given
        val fight = aFight(Between.Wall, theFighterWho() to SEARCHER, aGoblin(effects = hiding(GOBLIN, 1)) to BESIDE, beside = Lit.Dim)

        // When
        val actual = fight.searchedBy(PLAYER, 20, 20)

        // Then
        assertEquals(listOf(Occurrence.Own(DndEvent.SearchedBlind(PLAYER))), actual)
    }

    @Test
    fun `the dragonborn's darkvision finds no goblin warrior hidden behind a wall in darkness and is told it saw nothing`() {
        // Given
        val fight = aFight(Between.Wall, theDragonbornFighter() to SEARCHER, aGoblin(effects = hiding(GOBLIN, 1)) to BESIDE, beside = Lit.Dark)

        // When
        val actual = fight.searchedBy(PLAYER, 20, 20)

        // Then
        assertEquals(listOf(Occurrence.Own(DndEvent.SearchedBlind(PLAYER))), actual)
    }

    @Test
    fun `a companion's search finds no goblin warrior hidden behind a wall and is told it saw nothing`() {
        // Given
        val fight = aFight(
            Between.Wall, aCompanion() to SEARCHER, aGoblin(effects = hiding(GOBLIN, 1)) to BESIDE, theFighterWho() to Square(20, 20),
        )

        // When
        val actual = fight.searchedBy(ALLY, 20, 20)

        // Then
        assertEquals(listOf(Occurrence.Own(DndEvent.SearchedBlind(ALLY))), actual)
    }

    @Test
    fun `the helped rogue's search for a goblin warrior behind a wall finds nothing and uses up the help`() {
        // Given
        val fight = aFight(
            Between.Wall, thePlayer(SRD_ROGUE, effects = listOf(helpedWithChecksBy(ALLY))) to SEARCHER, aGoblin(effects = hiding(GOBLIN, 1)) to BESIDE,
        )
        val searched = fight.after(fight.searchedBy(PLAYER, 20, 20))
        val expected = Occurrence.Own(DndEvent.RollReported(PLAYER, face(2), 9, DndEvent.RollReported.Against.Check(Dc.of(15), WITH_STEALTH)))

        // When
        val actual = SIGHT_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.Hide(TurnChoice.Spending.Action)), searched, ScriptedDice(listOf(2, 20)))
            .events.first { (it as Occurrence.Own).event is DndEvent.RollReported }

        // Then
        assertEquals(Dc.of(1), searched.actors.getValue(GOBLIN).hiddenAt)
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue behind a wall sets the dc of a goblin warrior's search for a companion in dim light but lifts no disadvantage`() {
        // Given
        val fight = aFight(
            Between.Wall, aGoblin() to SEARCHER, theRogueHiddenAt(1) to BESIDE, aCompanion(effects = hiding(ALLY, 15)) to IN_THE_DIM,
        )
        val expected = listOf(perception(GOBLIN, 2, 1, 1, setAside = 20), found(PLAYER))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue behind half cover in bright light lifts the disadvantage of a goblin warrior's search and is found`() {
        // Given
        val fight = aFight(
            Between.Half, aGoblin() to SEARCHER, theRogueHiddenAt(1) to BESIDE, aCompanion(effects = hiding(ALLY, 15)) to IN_THE_DIM,
        )
        val expected = listOf(perception(GOBLIN, 20, 19, 1), found(PLAYER), found(ALLY))

        // When
        val actual = fight.searchedBy(GOBLIN, 20, 2)

        // Then
        assertEquals(expected, actual)
    }
}
