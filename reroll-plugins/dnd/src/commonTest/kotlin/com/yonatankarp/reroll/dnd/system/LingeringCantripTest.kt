package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellAttack
import com.yonatankarp.reroll.dnd.spellcasting.testSpellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// An invented cantrip, 60 feet: 1d8 Acid on a hit and more Acid at the end of the target's next turn, cast at no slot by
// the wizard at level 3 on 5,5 at a goblin warrior (Armor Class 15) on 5,1.

/** The cantrip leaving [later] for the end of its target's next turn, or nothing. */
private fun anAcidSpitLeaving(later: String?) = spellAttack(
    testSpellId("acid-spit"), Spell.Level.of(0), DiceExpression.of("1d8"), DamageType.Acid, DiceExpression.of("1d8"), range = 60,
    onHit = later?.let { Spell.Resolution.Attack.OnHit.DamageAtItsTurnEnd(DiceExpression.of(it), DamageType.Acid) },
)

private val SPIT = KnownAction.Id.Cast(testSpellId("acid-spit"))

private fun theWizardSpitting(later: String?): DndState =
    anArena(aWizardOnlyKnowing(anAcidSpitLeaving(later), 3, 24) to Square(5, 5), aGoblin(hp = 200) to Square(5, 1))

/** What spitting at the goblin is worth to the tactics, leaving [later] on it. */
private fun worthLeaving(later: String?): Double =
    checkNotNull(theWizardSpitting(later).worthOfTheTurns(TurnChoice.Use(SPIT, GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))))

class LingeringCantripTest {
    @Test
    fun `a cantrip's hit leaves its later damage as written`() {
        // Given
        val expected = listOf(
            DndEvent.EffectAdded(
                GOBLIN,
                ActiveEffect(
                    ActiveEffect.Source.ofSpell(SPIT.spell), ActorId.PLAYER,
                    ActiveEffect.What.Changes(Modifier.DamageAtTurnEnd(DiceExpression.of("1d8"), DamageType.Acid)),
                    ActiveEffect.Lasts.UntilCastersNextTurnEnds,
                ),
            ),
        )

        // When
        val actual = theWizardSpitting("1d8").played(DndFrame.AttackRoll(ActorId.PLAYER, SPIT, GOBLIN), 15, 4)
            .events.mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.EffectAdded }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `leaving 2d8 for later adds twice the worth that leaving 1d8 does`() {
        // Given
        val expected = 2.0
        val tolerance = 1e-9

        // When
        val actual = worthLeaving(null).let { bare -> (worthLeaving("2d8") - bare) / (worthLeaving("1d8") - bare) }

        // Then
        assertEquals(expected, actual, tolerance)
    }
}
