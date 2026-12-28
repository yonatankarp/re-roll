package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.Monster.Action.OnHit
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's hit that leaves effects besides its damage plays them where every effect of its `onHit` plays, in the
// order written: knocked Prone (`applyCondition: prone`), with its size limit (`maxSize`) where written, and another
// condition until the start or the end of the attacker's next turn or the end of the target's own, a push straight
// away (`forcedMove: away`), Advantage on the next attack roll against the target or Disadvantage on its own next one,
// each until such a moment, and damage once at the end of its next turn. A list holding
// any effect the rules do not play, or one written otherwise, is told whole by `onHit` and the attack plays without any
// of it, as before.

private const val AT = "actions.0.activation.resolution"

private const val A_BITE_ATTACK = "{ kind: attack, attack: { type: weapon, flatBonus: 5 }, damage: [{ amount: { dice: 2d4 }, type: piercing }] }"

private val TOLD_WHOLE = listOf(NotPlayedYet("$AT.onHit", "onHit"))

/** A bite whose hit leaves [effects]: what is told of it, and what each of its actions that play leaves on a hit. */
private fun aBiteLeaving(effects: String): Pair<List<NotPlayedYet>, List<List<OnHit>>> =
    aMonsterWith("actions: [${anAttack("Bite", clawResolvedBy(A_BITE_ATTACK.dropLast(2) + ", onHit: [$effects] }"))}]")
        .let { entry -> entry.notPlayed to entry.monster.actions.map { it.onHit } }

/** What the shipped stat block [id] leaves with its action named [action] on a hit, where that action plays. */
private fun shippedHit(id: String, action: String): List<OnHit>? =
    shipped<MonsterEntry>("srd52:monster/$id").monster.actions.singleOrNull { it.name == action }?.onHit

class MonsterOnHitReadTest {
    @Test
    fun `the srd wolf's bite knocks a medium or smaller target prone`() {
        // Given
        val expected = listOf(OnHit.KnockedProne(Size.Medium))

        // When
        val actual = shippedHit("wolf", "Bite")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd tarrasque's tail knocks a huge or smaller target prone`() {
        // Given
        val expected = listOf(OnHit.KnockedProne(Size.Huge))

        // When
        val actual = shippedHit("tarrasque", "Tail")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd balor's flame whip, which pulls as well, is told whole and leaves nothing`() {
        // Given
        val expected = emptyList<OnHit>()

        // When
        val actual = shippedHit("balor", "Flame Whip")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone with no size limit knocks any target prone and tells nothing`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(listOf(OnHit.KnockedProne()))

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: prone }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone kept a minute, as the srd writes it, is kept until its target stands`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(listOf(OnHit.KnockedProne(Size.Large)))

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: prone, maxSize: large, duration: { minutes: 1 }, repeatSave: false, endsOnDamage: false }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone saved against again is told whole and the bite plays without it`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: prone, repeatSave: true }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone kept until a moment of the fight is told whole and the bite plays without it`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: prone, duration: { until: yourNextTurnStart } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone beside a pull, which the rules do not play, is told whole, so neither plays`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: prone }, { kind: forcedMove, feet: 15, direction: toward }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd ettercap's bite poisons until the start of the ettercap's next turn`() {
        // Given
        val expected = listOf(OnHit.Afflicted(Condition.Poisoned, Monster.Lasting.UntilItsNextTurnStarts))

        // When
        val actual = shippedHit("ettercap", "Bite")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd merrow's bite poisons until the end of the merrow's next turn`() {
        // Given
        val expected = listOf(OnHit.Afflicted(Condition.Poisoned, Monster.Lasting.UntilItsNextTurnEnds))

        // When
        val actual = shippedHit("merrow", "Bite")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd giant vulture's gouge poisons until the end of its target's next turn`() {
        // Given
        val expected = listOf(OnHit.Afflicted(Condition.Poisoned, Monster.Lasting.UntilTheTargetsNextTurnEnds))

        // When
        val actual = shippedHit("giant-vulture", "Gouge")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd storm giant's thunderbolt blinds and then deafens, in the order written`() {
        // Given
        val expected = listOf(
            OnHit.Afflicted(Condition.Blinded, Monster.Lasting.UntilItsNextTurnStarts),
            OnHit.Afflicted(Condition.Deafened, Monster.Lasting.UntilItsNextTurnStarts),
        )

        // When
        val actual = shippedHit("storm-giant", "Thunderbolt")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd otyugh's bite, whose poison is kept a minute, is told whole and leaves nothing`() {
        // Given
        val expected = emptyList<OnHit>()

        // When
        val actual = shippedHit("otyugh", "Bite")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition kept for minutes is told whole and the bite plays without it`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: stunned, duration: { minutes: 1 } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition with no time written is told whole and the bite plays without it`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: poisoned }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition until a moment with a size limit is told whole and the bite plays without it`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: poisoned, maxSize: large, duration: { until: yourNextTurnStart } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition until the start of the target's own next turn is told whole and the bite plays without it`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: poisoned, duration: { until: itsNextTurnStart } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grapple with no escape dc is told whole and the bite plays without it`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: grappled, duration: { until: yourNextTurnStart } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd satyr's hooves push a medium or smaller target 10 feet away`() {
        // Given
        val expected = listOf(OnHit.PushedAway(10, Size.Medium))

        // When
        val actual = shippedHit("satyr", "Hooves")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd merrow's harpoon, which pulls, is told whole and leaves nothing`() {
        // Given
        val expected = emptyList<OnHit>()

        // When
        val actual = shippedHit("merrow", "Harpoon")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a push with no size limit pushes any target and tells nothing`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(listOf(OnHit.PushedAway(15)))

        // When
        val actual = aBiteLeaving("{ kind: forcedMove, feet: 15, direction: away }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a push picked as an option is told whole and the bite plays without it`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: forcedMove, feet: 10, direction: away, option: shove }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd ettin's morningstar hampers its target's next attack until the end of the target's next turn`() {
        // Given
        val expected = listOf(OnHit.HampersItsNextAttack(Monster.Lasting.UntilTheTargetsNextTurnEnds))

        // When
        val actual = shippedHit("ettin", "Morningstar")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd worg's bite opens its target to the next attack until the start of the worg's next turn`() {
        // Given
        val expected = listOf(OnHit.OpenToTheNextAttack(Monster.Lasting.UntilItsNextTurnStarts))

        // When
        val actual = shippedHit("worg", "Bite")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd adult gold dragon's guiding bolt opens its target to the next attack until the end of the dragon's next turn`() {
        // Given
        val expected = listOf(OnHit.OpenToTheNextAttack(Monster.Lasting.UntilItsNextTurnEnds))

        // When
        val actual = shippedHit("adult-gold-dragon", "Guiding Bolt")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd fire giant's hammer throw pushes its target 15 feet away and then hampers its next attack`() {
        // Given
        val expected = listOf(OnHit.PushedAway(15), OnHit.HampersItsNextAttack(Monster.Lasting.UntilTheTargetsNextTurnEnds))

        // When
        val actual = shippedHit("fire-giant", "Hammer Throw")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd adult black dragon's acid arrow burns its target with 3d4 acid at the end of its next turn`() {
        // Given
        val expected = listOf(OnHit.DamageAtItsTurnEnd(DiceExpression.of("3d4"), DamageType.Acid))

        // When
        val actual = shippedHit("adult-black-dragon", "Melf’s Acid Arrow")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd bearded devil's beard, whose barred healing ends with its poison, is told whole and leaves nothing`() {
        // Given
        val expected = emptyList<OnHit>()

        // When
        val actual = shippedHit("bearded-devil", "Beard")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage on every attack against the target, not only the next, is told whole`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: modifier, modifier: { kind: advantage, on: attacksAgainst }, duration: { until: yourNextTurnEnd } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage on the next attack against the target for a minute is told whole`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: modifier, modifier: { kind: advantage, on: attacksAgainst, once: true }, duration: { minutes: 1 } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `disadvantage on the target's next attack for a minute is told whole`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: modifier, modifier: { kind: disadvantage, on: attacks, once: true }, duration: { minutes: 1 } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage at the end of the target's turn lasting past the end of the attacker's next turn is told whole`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving(
            "{ kind: modifier, modifier: { kind: lingeringDamage, when: turnEnd, damage: [{ amount: { dice: 2d4 }, type: acid }], once: true }, " +
                "duration: { until: itsNextTurnEnd } }",
        )

        // Then
        assertEquals(expected, actual)
    }
}
