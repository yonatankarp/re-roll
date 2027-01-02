package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What the Champion's features give as its turn starts in a fight: 7 Hit Points (5 and a Constitution modifier of 2)
// while it is Bloodied with at least 1, and Heroic Inspiration where it has none. A level 2 fighter of 20 Hit Points on
// 5,5, and a goblin warrior on 5,1 whose turn ends, which rolls no dice.

private val PLAYER = ActorId.PLAYER

private val THE_TURN_PASSES: Occurrence<DndEvent> = Occurrence.Own(DndEvent.TurnAdvanced)

private val REGAINS_SEVEN: Occurrence<DndEvent> = Occurrence.Own(DndEvent.Healed(PLAYER, 7))

private val INSPIRED: Occurrence<DndEvent> = Occurrence.Own(DndEvent.InspirationGranted(PLAYER))

private val UNHEALABLE = ActiveEffect(
    ActiveEffect.Source.of("test:chill-touch"), GOBLIN, ActiveEffect.What.Changes(Modifier.NoHealing), ActiveEffect.Lasts.UntilEnded,
)

private val A_SURVIVOR = aFighterKnowing(SURVIVOR, level = 2)

private fun theFighter(build: CharacterBuild, hp: Int = 20) = thePlayer(SRD_FIGHTER).copy(build = build, hp = hp, heroicInspiration = false)

/** What happens as the goblin's turn ends and [fighter]'s starts. */
private fun theTurnStartsOf(fighter: Actor): List<Occurrence<DndEvent>> {
    val fight = anArena(aGoblin() to Square(5, 1), fighter to Square(5, 5))
    return ARENA_RULES.runFrame(DndFrame.EndTurn, fight, ScriptedDice(emptyList())).events
}

class TurnStartFeaturesTest {
    @Test
    fun `a survivor at half its hit points regains seven`() {
        // Given
        val expected = listOf(THE_TURN_PASSES, REGAINS_SEVEN)

        // When
        val actual = theTurnStartsOf(theFighter(A_SURVIVOR, hp = 10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a survivor a hit point above half regains nothing`() {
        // Given
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = theTurnStartsOf(theFighter(A_SURVIVOR, hp = 11))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying survivor regains nothing`() {
        // Given
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = theTurnStartsOf(theFighter(A_SURVIVOR, hp = 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a survivor of twelve hit points regains no more than its maximum allows`() {
        // Given: half of 12 is 6, and only 6 are missing
        val expected = listOf(THE_TURN_PASSES, Occurrence.Own(DndEvent.Healed(PLAYER, 6)))

        // When
        val actual = theTurnStartsOf(theFighter(aFighterKnowing(SURVIVOR), hp = 6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a survivor that cannot regain hit points regains none`() {
        // Given
        val cursed = theFighter(A_SURVIVOR, hp = 10).let { it.copy(effects = it.effects + UNHEALABLE) }
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = theTurnStartsOf(cursed)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heroic warrior starting its turn without heroic inspiration gains it`() {
        // Given
        val expected = listOf(THE_TURN_PASSES, INSPIRED)

        // When
        val actual = theTurnStartsOf(theFighter(aFighterKnowing(HEROIC_WARRIOR, level = 2)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heroic warrior that has heroic inspiration gains no more`() {
        // Given
        val inspired = theFighter(aFighterKnowing(HEROIC_WARRIOR, level = 2)).copy(heroicInspiration = true)
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = theTurnStartsOf(inspired)

        // Then
        assertEquals(expected, actual)
    }
}
