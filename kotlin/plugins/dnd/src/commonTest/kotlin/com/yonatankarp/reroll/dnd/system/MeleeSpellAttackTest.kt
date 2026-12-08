package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A melee spell attack, made by touch: Chill Touch and Shocking Grasp reach only a foe beside the caster, a foe beside
// it gives no Disadvantage, and a Prone one gives Advantage, as to any melee attack. Chill Touch's hit deals its 1d10
// Necrotic and then leaves the target unable to regain Hit Points until the end of the caster's next turn. The
// touching wizard on 5,5, a goblin warrior beside it on 5,4.

private val PLAYER = ActorId.PLAYER

private fun theWizardBeside(vararg goblins: Pair<Actor, Square>) =
    anArena(aTouchingWizard() to Square(5, 5), *goblins)

private fun DndState.touchedWith(action: KnownAction.Id, critical: Boolean, vararg faces: Int): List<Occurrence<DndEvent>> {
    val hit = DndFrame.ApplyHit(PLAYER, action, GOBLIN, critical = critical, edge = Edge.None, slot = null)
    return ARENA_RULES.runFrame(hit, this, ScriptedDice(faces.toList())).events
}

private fun DndState.touchingOffers(): List<Option.Id> = requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id }
    .filter { it.value.startsWith(CAST_CHILL_TOUCH.key) || it.value.startsWith(CAST_SHOCKING_GRASP.key) }

class MeleeSpellAttackTest {
    @Test
    fun `chill touch and shocking grasp reach only the goblin beside the wizard, not those 10 and 20 feet off`() {
        // Given
        val fight = theWizardBeside(
            aGoblin(hp = 20) to Square(5, 4), aGoblin(GOBLIN_2) to Square(7, 5), aGoblin(GOBLIN_3) to Square(5, 1),
        )
        val expected = listOf(Option.Id("${CAST_CHILL_TOUCH.key}|goblin"), Option.Id("${CAST_SHOCKING_GRASP.key}|goblin"))

        // When
        val actual = fight.touchingOffers()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chill touch at a goblin beside the wizard and beside another foe rolls one d20, with no disadvantage`() {
        // Given
        val fight = theWizardBeside(aGoblin(hp = 20) to Square(5, 4), aGoblin(GOBLIN_2, hp = 20) to Square(5, 6))
        val expected = listOf(15)

        // When
        val actual = attacked(fight, PLAYER, CAST_CHILL_TOUCH, GOBLIN, 15, 3, 7).rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chill touch at a prone goblin beside the wizard has advantage, and keeps the higher d20`() {
        // Given
        val fight = theWizardBeside(aGoblin(hp = 20, effects = listOf(given(Condition.Prone, by = GOBLIN))) to Square(5, 4))
        val expected = listOf(3, 15)

        // When
        val actual = attacked(fight, PLAYER, CAST_CHILL_TOUCH, GOBLIN, 3, 15, 7).rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chill touch's hit deals its necrotic, then holds the goblin from healing until the end of the wizard's next turn`() {
        // Given
        val fight = theWizardBeside(aGoblin(hp = 20) to Square(5, 4))
        val expected = listOf(
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 7, false, false, DamageType.Necrotic)),
            Occurrence.Own(DndEvent.EffectAdded(GOBLIN, chillTouchedBy(PLAYER))),
        )

        // When
        val actual = fight.touchedWith(CAST_CHILL_TOUCH, critical = false, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chill touch's critical hit rolls its d10 twice`() {
        // Given
        val fight = theWizardBeside(aGoblin(hp = 20) to Square(5, 4))
        val expected = listOf(
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 10, true, false, DamageType.Necrotic)),
            Occurrence.Own(DndEvent.EffectAdded(GOBLIN, chillTouchedBy(PLAYER))),
        )

        // When
        val actual = fight.touchedWith(CAST_CHILL_TOUCH, critical = true, 7, 3)

        // Then
        assertEquals(expected, actual)
    }
}
