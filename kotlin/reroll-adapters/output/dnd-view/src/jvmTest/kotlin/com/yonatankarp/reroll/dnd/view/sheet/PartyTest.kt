package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.progression.Xp
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.aNewRun
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.anEffect
import com.yonatankarp.reroll.dnd.view.atAGlance
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Hollis Brand's sheet as he stands: whole, dying, stable, dead, marked by what is on him, with experience earned, at
// his third level, and beside the rest of the party.

private const val HOLLIS = "Hollis Brand"
private const val A_FIRST_LEVEL_FIGHTER = "Human Fighter 1 · Soldier · Level 1, 0 XP"

/** Hollis's sheet with [hp], [tags] and, unless said, the first level's subtitle and his Armor Class in his gear. */
private fun hollis(hp: String, tags: List<String> = emptyList(), subtitle: String = A_FIRST_LEVEL_FIGHTER) =
    Sheet(ActorId.PLAYER, HOLLIS, subtitle, listOf(Sheet.Row("HP", hp), Sheet.Row("AC", "19")), tags)

class PartyTest {
    @Test
    fun `there is no sheet before the hero is chosen`() {
        // Given
        val expected = emptyList<Sheet>()

        // When
        val actual = THE_VIEW.party(aNewRun()).atAGlance()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero whole has his hit points and armour class and no tags`() {
        // Given
        val expected = listOf(hollis("12/12"))

        // When
        val actual = THE_VIEW.party(HOLLIS_CHOSEN).atAGlance()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero at no hit points is dying`() {
        // Given
        val expected = listOf(hollis("0/12", listOf("dying")))

        // When
        val actual = THE_VIEW.party(HOLLIS_CHOSEN.withHollis(hp = 0)).atAGlance()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero with three successes is stable`() {
        // Given
        val expected = listOf(hollis("0/12", listOf("stable")))

        // When
        val actual = THE_VIEW.party(HOLLIS_CHOSEN.withHollis(hp = 0, successes = 3)).atAGlance()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero with three failures is dead`() {
        // Given
        val expected = listOf(hollis("0/12", listOf("dead")))

        // When
        val actual = THE_VIEW.party(HOLLIS_CHOSEN.withHollis(hp = 0, failures = 3)).atAGlance()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the heros marks come once each, then his exhaustion, his concentration and each effect once`() {
        // Given
        val effects = listOf(
            anEffect("tactic:dodge", ActiveEffect.What.Took(Tactic.Dodge)),
            anEffect("tactic:shove", ActiveEffect.What.Has(Condition.Prone)),
            anEffect("tactic:dodge", ActiveEffect.What.Took(Tactic.Dodge)),
            anEffect("spell:srd52:spell/bless", ActiveEffect.What.Changes(Modifier.AdvantageOnChecks)),
            anEffect("spell:srd52:spell/bless", ActiveEffect.What.Changes(Modifier.AdvantageOnItsNextAttack)),
            anEffect("mastery:vex", ActiveEffect.What.Changes(Modifier.AdvantageOnItsNextAttack)),
        )
        val marked = HOLLIS_CHOSEN.withHollis(
            exhaustion = 2, effects = effects, concentratingOn = "spell:srd52:spell/bless",
        )
        val expected = listOf(
            hollis("12/12", listOf("dodging", "prone", "exhaustion 2", "concentrating on Bless", "Bless", "Vex")),
        )

        // When
        val actual = THE_VIEW.party(marked).atAGlance()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the experience the party earned is on the heros sheet`() {
        // Given
        val earned = DndState(HOLLIS_CHOSEN.actors.values.toList(), xp = Xp.of(300))
        val expected = listOf(hollis("12/12", subtitle = "Human Fighter 1 · Soldier · Level 1, 300 XP"))

        // When
        val actual = THE_VIEW.party(earned).atAGlance()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero at his third level shows his levels and his subclass`() {
        // Given
        val third = HOLLIS_CHOSEN.withHollis(build = fighterPregen(3).built())
        val expected = "Human Fighter 3 · Champion · Soldier · Level 3, 0 XP"

        // When
        val actual = THE_VIEW.party(third).single().subtitle

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the heros sheet comes first and the goblins have none`() {
        // Given
        val withAnAlly = DndState(listOf(fighter(ALLY), HOLLIS_CHOSEN.player) + THE_ROADSIDE.actors.values.drop(1))
        val expected = listOf(ActorId.PLAYER, ALLY)

        // When
        val actual = THE_VIEW.party(withAnAlly).map { it.actor }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rival playing a character has no sheet in the party`() {
        // Given
        val rival = Actor(
            ActorId("rival"), Actor.Side.Enemy, 12, 0, Actor.DeathSaves(0, 0), emptyList(), Actor.Exhaustion.of(0),
            Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
            SRD_FIGHTER.build, heroicInspiration = false, monster = null,
        )
        val expected = listOf(ActorId.PLAYER)

        // When
        val actual = THE_VIEW.party(DndState(listOf(HOLLIS_CHOSEN.player, rival))).map { it.actor }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally earns none of the experience shown on the heros sheet`() {
        // Given
        val earned = DndState(listOf(HOLLIS_CHOSEN.player, fighter(ALLY)), xp = Xp.of(300))
        val expected = listOf("Human Fighter 1 · Soldier · Level 1, 300 XP", A_FIRST_LEVEL_FIGHTER)

        // When
        val actual = THE_VIEW.party(earned).map { it.subtitle }

        // Then
        assertEquals(expected, actual)
    }
}
