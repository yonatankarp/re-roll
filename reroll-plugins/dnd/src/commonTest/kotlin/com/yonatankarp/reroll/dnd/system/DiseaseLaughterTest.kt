package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A disease's fits of laughter, on the fighter (12 Hit Points, its Constitution save +4, -2 for a level of Exhaustion):
// damage of a type but Psychic, while Exhausted, sets off a DC 13 save; a failure deals 1d10 Psychic and, in a fight,
// leaves it Incapacitated for a minute, saved against at the end of each of its turns. In the fight the party takes its
// share of damage: 2 of 3, and 4 of the laughter's 7.

private val PLAYER = ActorId.PLAYER

private fun aLaughingFighter(exhaustion: Int = 1) = aSickFighter(exhaustion, infected(HOWLS)).fighting(ROADSIDE_FIGHT, "start-0", RULES_WITH_DISEASES)

/** [type] damage of [amount] dealt to the fighter, on [faces]: its Hit Points and effects after, and the faces left. */
private fun DndState.hurtBy(type: DamageType, amount: Int, vararg faces: Int): Triple<Int, List<ActiveEffect>, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    val player = after(dealt(PLAYER, null, mapOf(type to amount), critical = false, RULEBOOK_WITH_DISEASES, dice)).actors.getValue(PLAYER)
    return Triple(player.hp, player.effects, dice.left)
}

class DiseaseLaughterTest {
    @Test
    fun `a failed save deals the laughter's Psychic damage and leaves the fighter Incapacitated for a minute`() {
        // Given
        val fight = aLaughingFighter()
        val laughing = ActiveEffect(
            ActiveEffect.Source.ofDisease(HOWLS.id), PLAYER, ActiveEffect.What.Has(Condition.Incapacitated), ActiveEffect.Lasts.UntilEnded,
            runsOut = ActiveEffect.RunsOut(PLAYER, checkNotNull(fight.combat).round + 10),
            repeats = ActiveEffect.RepeatedSave(Ability.Constitution, Dc.of(13)),
        )
        val expected = Triple(6, listOf(laughing), emptyList<Int>())

        // When
        val actual = fight.hurtBy(DamageType.Slashing, 3, 5, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that meets the DC keeps the laughter off`() {
        // Given
        val fight = aLaughingFighter()
        val expected = Triple(10, emptyList<ActiveEffect>(), emptyList<Int>())

        // When
        val actual = fight.hurtBy(DamageType.Slashing, 3, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `Psychic damage, or damage while not Exhausted, sets off no laughter`() {
        // Given
        val expected = listOf(Triple(10, emptyList<ActiveEffect>(), listOf(5)), Triple(10, emptyList<ActiveEffect>(), listOf(5)))

        // When
        val actual = listOf(aLaughingFighter().hurtBy(DamageType.Psychic, 3, 5), aLaughingFighter(exhaustion = 0).hurtBy(DamageType.Slashing, 3, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `before the symptoms set in, damage sets off no laughter`() {
        // Given
        val fight = aSickFighter(1, infected(HOWLS, onset = 1)).fighting(ROADSIDE_FIGHT, "start-0", RULES_WITH_DISEASES)
        val expected = Triple(10, emptyList<ActiveEffect>(), listOf(5))

        // When
        val actual = fight.hurtBy(DamageType.Slashing, 3, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `outside a fight a save that meets the DC keeps the laughter's damage off`() {
        // Given
        val trap = DndEffect.SceneDamage(
            DiceExpression.of("1d4"), 0, DndEffect.SceneDamage.Hits.Fixed(1), DamageType.Slashing, DndEffect.SceneDamage.Whom.Player, null,
        )
        val sick = aSickFighter(1, infected(HOWLS))
        val expected = 9 to emptyList<Int>()

        // When
        val dice = ScriptedDice(listOf(3, 11))
        val actual = sick.after(RULES_WITH_DISEASES.applyEffect(trap, sick, dice).events).actors.getValue(PLAYER).hp to dice.left

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `outside a fight a trap's damage sets off the laughter, its Psychic damage kept to leave 1 Hit Point, and no Incapacitated`() {
        // Given
        val trap = DndEffect.SceneDamage(
            DiceExpression.of("1d4"), 0, DndEffect.SceneDamage.Hits.Fixed(1), DamageType.Slashing, DndEffect.SceneDamage.Whom.Player, null,
        )
        val sick = aSickFighter(1, infected(HOWLS))
        val expected = Triple(1, emptyList<ActiveEffect>(), emptyList<Int>())

        // When
        val dice = ScriptedDice(listOf(3, 5, 10))
        val player = sick.after(RULES_WITH_DISEASES.applyEffect(trap, sick, dice).events).actors.getValue(PLAYER)
        val actual = Triple(player.hp, player.effects, dice.left)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one hit sets off one fit of laughter, its mark's damage dealt with it`() {
        // Given
        val mark = ActiveEffect(
            ActiveEffect.Source.of("test:mark"), ROADSIDE_GOBLIN_1,
            ActiveEffect.What.Changes(Modifier.Marked(DiceExpression.of("1d6"), DamageType.Force)), ActiveEffect.Lasts.UntilEnded,
        )
        val fight = aLaughingFighter().withPlayer { it.copy(effects = it.effects + mark) }
        val expected = 1 to emptyList<Int>()

        // When
        val dice = ScriptedDice(listOf(1, 3, 5, 7))
        val events = fight.hit(ROADSIDE_GOBLIN_1, SCIMITAR, PLAYER, false, Edge.None, false, null, null, RULEBOOK_WITH_DISEASES, dice).events
        val laughing = fight.after(events).actors.getValue(PLAYER).effects.count { it.source == ActiveEffect.Source.ofDisease(HOWLS.id) }
        val actual = laughing to dice.left

        // Then
        assertEquals(expected, actual)
    }
}
