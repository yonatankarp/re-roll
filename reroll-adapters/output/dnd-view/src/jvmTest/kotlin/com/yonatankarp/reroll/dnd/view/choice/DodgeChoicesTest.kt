package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.Reaction
import com.yonatankarp.reroll.dnd.system.ReactionOffer
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.SRD_ARMOUR
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_MONSTERS
import com.yonatankarp.reroll.dnd.system.SRD_SHIELDS
import com.yonatankarp.reroll.dnd.system.SRD_WEAPONS
import com.yonatankarp.reroll.dnd.system.Trigger
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.ShippedWords
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// The hero asked, once a goblin's hit rolls its damage at the roadside, whether to use a Reaction lessening it, in rules
// whose rogue gains Uncanny Dodge at level 5 and whose monk gains Deflect Attacks at level 3: each offered by what it
// does to the damage, then taking the damage.

private fun srdFeature(name: String) = Feature.Id(requireNotNull(ContentId.parse("srd52:feature/$name")))

private val UNCANNY_DODGE = srdFeature("uncanny-dodge")

private val DEFLECT_ATTACKS = srdFeature("deflect-attacks")

private val A_ROGUE = characterClass(
    "srd52:class/rogue",
    grants = mapOf(Level.of(5) to listOf(Feature(UNCANNY_DODGE, "Uncanny Dodge", listOf(Passive.HalvesAHit), null, emptyList()))),
)

private val A_MONK = characterClass(
    "srd52:class/monk",
    grants = mapOf(
        Level.of(3) to listOf(
            Feature(
                DEFLECT_ATTACKS, "Deflect Attacks",
                listOf(Passive.CutsAHit(Amount(Amount.Rolled(DiceExpression.of("1d10"), null), null), setOf(DamageType.Slashing))), null, emptyList(),
            ),
        ),
    ),
)

private val THE_RULES: Rulebook = when (
    val result = Rulebook.of(listOf(SRD_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS, items = emptyMap(), everyClass = listOf(A_ROGUE, A_MONK))
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

private val THE_DAMAGE_ROLLED = Trigger.DamageRolled(
    ActorId.PLAYER, ROADSIDE_GOBLIN_1, listOf(Trigger.DamageRolled.Part(DamageType.Slashing, 6)),
    DndFrame.ApplyHit(ROADSIDE_GOBLIN_1, KnownAction.Id.Printed(0), ActorId.PLAYER, false, Edge.None),
)

class DodgeChoicesTest {
    @Test
    fun `uncanny dodge is offered to halve the damage and deflect attacks to reduce it, then the damage is taken`() {
        // Given
        val offer = ReactionOffer(ActorId.PLAYER, THE_DAMAGE_ROLLED, listOf(Reaction.Feature(UNCANNY_DODGE), Reaction.Feature(DEFLECT_ATTACKS)))
        val asked = Pending.OfSystem(Decision<DndFrame, DndResume>("dnd5.5e:reaction:player:damage", ActorId.PLAYER, "Asked", offer.options, offer))
        val expected = listOf(
            "feature:$UNCANNY_DODGE" to "Use Uncanny Dodge: halve the damage", "feature:$DEFLECT_ATTACKS" to "Use Deflect Attacks: reduce the damage",
            "decline" to "Take the damage",
        )

        // When
        val actual = DndView(THE_RULES, ShippedWords).choices(asked, THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature the rules hold as neither halving nor cutting a hit is offered by its name alone`() {
        // Given: Second Wind, which the rules do not hold
        val secondWind = srdFeature("second-wind")
        val offer = ReactionOffer(ActorId.PLAYER, THE_DAMAGE_ROLLED, listOf(Reaction.Feature(secondWind)))
        val asked = Pending.OfSystem(Decision<DndFrame, DndResume>("dnd5.5e:reaction:player:damage", ActorId.PLAYER, "Asked", offer.options, offer))
        val expected = listOf("feature:$secondWind" to "Use Second Wind", "decline" to "Take the damage")

        // When
        val actual = DndView(THE_RULES, ShippedWords).choices(asked, THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }
}
