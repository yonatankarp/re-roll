package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.SrdMonsters
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What Undead Fortitude holds off is still damage the creature took: its Concentration is tested against all of it, and
// a disease's fit of laughter is set off by it, however little of it the journal tells. A made-up undead at 10 Hit
// Points, with Undead Fortitude and a Constitution save of +15 (Constitution 30 and proficiency 5), so it can hold on
// against a large hit, and, a level of Exhaustion on it and the howls in it, has fits of laughter, a DC 13
// Constitution save set off by damage while Exhausted (its +15 less 2 for the Exhaustion); and the SRD zombie.

private val HARDY = ActorId("hardy")
private val HARDY_UNDEAD = testMonster("hardy-undead")
private val KEPT_UP = ActiveEffect.Source.of("test:kept-up")

/** The made-up undead, whose Constitution saves add 15. */
private val hardyUndead = Monster(
    8, 30, abilityScores(13, 6, 30, 3, 6, 5), 5, 1,
    listOf(action("Slam", 3, 5, printed("1d8", 1, DamageType.Bludgeoning))),
    null,
    initiative = -2,
    speed = 20,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Undead,
    saves = setOf(Ability.Constitution),
    undeadFortitude = true,
)

private val RULEBOOK: Rulebook = when (
    val result = Rulebook.of(
        listOf(SRD_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS,
        SRD_MONSTERS + (Monster.Id(SRD_ZOMBIE) to SrdMonsters.zombie) + (Monster.Id(HARDY_UNDEAD) to hardyUndead),
        items = emptyMap(),
        diseases = mapOf(HOWLS.id to HOWLS),
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

/** The fighter on 5,5 beside [creature] on 5,4. */
private fun theFighterBeside(creature: Actor): DndState = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), creature to Square(5, 4))

/** [target] failing or making a Dexterity save against DC 30 from the fighter, of [rolled] Fire, on dice showing [faces]: what is to run next, and the faces left. */
private fun DndState.fireSavedAgainstBy(target: ActorId, rolled: Int, vararg faces: Int) = ScriptedDice(faces.toList()).let { dice ->
    savedAgainst(actors.getValue(ActorId.PLAYER), Ability.Dexterity, mapOf(DamageType.Fire to rolled), SavedDamage.Half, target, RULEBOOK, dice, dc = Dc.of(30)).next to dice.left
}

class UndeadFortitudeTakenTest {
    @Test
    fun `the concentrating undead held at 1 by 30 fire damage keeps concentration against DC 15, not the 9 it lost`() {
        // Given: its 5, less 2 for Dexterity, fails DC 30, so it takes all 30; DC 35 for its fortitude, which 20 + 15
        // reaches; the 30 taken, not the 9 that left it at 1, sets Concentration's DC at 15
        val concentrating = aStatBlockCreature(HARDY, HARDY_UNDEAD, hp = 10).copy(concentratingOn = KEPT_UP)
        val expected = listOf(Next.Run(DndFrame.ConcentrationSave(HARDY, Dc.of(15)))) to emptyList<Int>()

        // When
        val actual = theFighterBeside(concentrating).fireSavedAgainstBy(HARDY, 30, 5, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the concentrating zombie held at the 1 hit point it had still saves to keep concentration`() {
        // Given: its 5, less 2 for Dexterity, fails DC 30, so it takes all 6; DC 11 for its fortitude, which 8 + 3
        // reaches; none of the 6 leaves its 1 Hit Point, and Concentration's DC is the least, 10
        val concentrating = aZombie(hp = 1).copy(concentratingOn = KEPT_UP)
        val expected = listOf(Next.Run(DndFrame.ConcentrationSave(ZOMBIE, Dc.of(10)))) to emptyList<Int>()

        // When
        val actual = theFighterBeside(concentrating).fireSavedAgainstBy(ZOMBIE, 6, 5, 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the exhausted undead with the howls held at the 1 hit point it had by the longsword's hit has a fit of laughter to save against`() {
        // Given: Savage Attacker keeps the 5 of its two d8s, 8 damage, so DC 13, which 3 + 15 - 2 reaches; none of it
        // leaves its 1 Hit Point; then the howls' save, 2 + 15 - 2, reaches 13
        val howling = aStatBlockCreature(HARDY, HARDY_UNDEAD, hp = 1).copy(exhaustion = Actor.Exhaustion.of(1), diseases = listOf(infected(HOWLS)))
        val expected = listOf(
            Occurrence.Own(DndEvent.Damaged(HARDY, 0, false, false, DamageType.Slashing, held = 8)),
            Occurrence.Own(DndEvent.RollReported(HARDY, face(3), 16, DndEvent.RollReported.Against.Save(Ability.Constitution, Dc.of(13)))),
            Occurrence.Own(DndEvent.RollReported(HARDY, face(2), 15, DndEvent.RollReported.Against.Save(Ability.Constitution, Dc.of(13)))),
        ) to emptyList<Int>()
        val dice = ScriptedDice(listOf(5, 1, 3, 2))

        // When
        val events = theFighterBeside(howling).hit(ActorId.PLAYER, LONGSWORD, HARDY, false, Edge.None, false, null, null, RULEBOOK, dice).events
        val actual = fortitudeOf(events) to dice.left

        // Then
        assertEquals(expected, actual)
    }
}
