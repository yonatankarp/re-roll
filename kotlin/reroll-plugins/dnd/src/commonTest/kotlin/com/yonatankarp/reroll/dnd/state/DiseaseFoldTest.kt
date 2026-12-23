package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.goblin
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// The diseases a creature has, as their events leave them, and what their symptoms leave lingering until cured.

private val PLAYER = ActorId.PLAYER

private fun aDisease(name: String) = requireNotNull(ContentId.parse("test:disease/$name"))

private val EYE_ROT = aDisease("eye-rot")
private val GIGGLES = aDisease("giggles")

private val BLINDED_BY_EYE_ROT = conditionFrom(Condition.Blinded, caster = PLAYER)
    .copy(source = ActiveEffect.Source.ofDisease(EYE_ROT), lingers = ActiveEffect.Lingers.UntilCured)

private val A_SPELLS_BLINDED = conditionFrom(Condition.Blinded, caster = ActorId("goblin")).copy(lingers = ActiveEffect.Lingers.Hours(2))

private fun DndState.diseases() = actors.getValue(PLAYER).diseases

private fun aSickFighter(vararg diseases: Actor.Infection, effects: List<ActiveEffect> = emptyList()) =
    DndState(listOf(fighter(PLAYER, effects = effects).copy(diseases = diseases.toList())))

class DiseaseFoldTest {
    @Test
    fun `a disease caught comes after those caught before`() {
        // Given
        val sick = aSickFighter(Actor.Infection(EYE_ROT, 0))
        val expected = listOf(Actor.Infection(EYE_ROT, 0), Actor.Infection(GIGGLES, 1))

        // When
        val actual = sick.after(DndEvent.DiseaseCaught(PLAYER, Actor.Infection(GIGGLES, 1))).diseases()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a disease changed keeps its place`() {
        // Given
        val sick = aSickFighter(Actor.Infection(EYE_ROT, 0), Actor.Infection(GIGGLES, 1))
        val expected = listOf(Actor.Infection(EYE_ROT, 0, saved = 1, streak = 1), Actor.Infection(GIGGLES, 1))

        // When
        val actual = sick.after(DndEvent.DiseaseChanged(PLAYER, Actor.Infection(EYE_ROT, 0, saved = 1, streak = 1))).diseases()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cure ends the disease and what its symptoms left, and nothing else`() {
        // Given
        val sick = aSickFighter(Actor.Infection(EYE_ROT, 0), Actor.Infection(GIGGLES, 0), effects = listOf(BLINDED_BY_EYE_ROT, A_SPELLS_BLINDED))
        val expected = listOf(Actor.Infection(GIGGLES, 0)) to listOf(A_SPELLS_BLINDED)

        // When
        val cured = sick.after(DndEvent.DiseaseCured(PLAYER, EYE_ROT)).actors.getValue(PLAYER)
        val actual = cured.diseases to cured.effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what lingers until cured outlasts the fight it began in, though its bearer left it, and the hours after it`() {
        // Given
        val fight = aFight(fighter(PLAYER, effects = listOf(BLINDED_BY_EYE_ROT)), goblin(ActorId("goblin")))
        val expected = listOf(BLINDED_BY_EYE_ROT)

        // When
        val actual = fight.after(DndEvent.CombatEnded)
            .after(DndEvent.TimePassed(5))
            .after(DndEvent.RestFinished(Rest.Long, Rest.Long.hours))
            .actors.getValue(PLAYER).effects

        // Then
        assertEquals(expected, actual)
    }
}
