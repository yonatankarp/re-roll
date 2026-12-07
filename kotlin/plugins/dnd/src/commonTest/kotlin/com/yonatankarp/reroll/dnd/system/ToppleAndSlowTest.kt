package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Topple: a target still up and not Prone makes a Constitution save against the fighter's mastery DC (8, Strength +3,
// proficiency +2: 13) or falls Prone until something ends it. Slow: a hit that dealt damage takes 10 feet off a target's
// speed while it is up and not Slowed already, until the fighter's next turn. The fighter mastering the weapon on 5,5
// and a goblin warrior (Constitution +0) on 5,4.

private val PLAYER = ActorId.PLAYER
private val NOTHING = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

private fun toppleSave(natural: Int) = Occurrence.Own(aSave(GOBLIN, Ability.Constitution, 13, natural, natural))

private val TOPPLED = Occurrence.Own(
    DndEvent.EffectAdded(
        GOBLIN, masteryEffect("topple", PLAYER, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilEnded),
    ),
)

private fun only(vararg events: Occurrence<DndEvent>) = events.toList() to emptyList<Next<DndFrame, DndResume>>()

class ToppleAndSlowTest {
    @Test
    fun `the maul topples a goblin that fails its save`() {
        // Given
        val expected = only(toppleSave(5), TOPPLED)

        // When
        val actual = aFighterWithA("maul").masteryOfTheHit(swinging("maul"), 7, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin meeting the dc keeps its feet`() {
        // Given
        val expected = only(toppleSave(13))

        // When
        val actual = aFighterWithA("maul").masteryOfTheHit(swinging("maul"), 7, 13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin one short of the dc falls`() {
        // Given
        val expected = only(toppleSave(12), TOPPLED)

        // When
        val actual = aFighterWithA("maul").masteryOfTheHit(swinging("maul"), 7, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `topple needs no damage dealt`() {
        // Given
        val expected = only(toppleSave(5), TOPPLED)

        // When
        val actual = aFighterWithA("maul").masteryOfTheHit(swinging("maul"), 0, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin already prone makes no save`() {
        // Given
        val prone = aGoblin(effects = listOf(given(Condition.Prone, by = PLAYER)))
        val expected = NOTHING

        // When
        val actual = aFighterWithA("maul", prone).masteryOfTheHit(swinging("maul"), 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin dropped by the hit makes no save`() {
        // Given
        val expected = NOTHING

        // When
        val actual = aFighterWithA("maul", aGoblin(hp = 0)).masteryOfTheHit(swinging("maul"), 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown trident topples at the same dc as one swung`() {
        // Given
        val expected = only(toppleSave(12), TOPPLED)

        // When
        val actual = aFighterWithA("trident").masteryOfTheHit(KnownAction.Id.Thrown(srdItem("trident")), 7, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the club slows a goblin it hurt`() {
        // Given
        val expected = only(Occurrence.Own(DndEvent.EffectAdded(GOBLIN, slowedBy(PLAYER))))

        // When
        val actual = aFighterWithA("club").masteryOfTheHit(swinging("club"), 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a club hit that dealt nothing slows nothing`() {
        // Given
        val expected = NOTHING

        // When
        val actual = aFighterWithA("club").masteryOfTheHit(swinging("club"), 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin dropped by the hit is not slowed`() {
        // Given
        val expected = NOTHING

        // When
        val actual = aFighterWithA("club", aGoblin(hp = 0)).masteryOfTheHit(swinging("club"), 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin already slowed by anyone, among other effects, is not slowed again`() {
        // Given
        val slowed = aGoblin(effects = listOf(aDeafness(), slowedBy(ALLY), aDeafness(ActorId("another-deafener"))))
        val expected = NOTHING

        // When
        val actual = aFighterWithA("club", slowed).masteryOfTheHit(swinging("club"), 4)

        // Then
        assertEquals(expected, actual)
    }
}
