package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A creature a goblin's Entangle holds (DC 13) breaking free with its action: a Strength (Athletics) check against the
// DC, a success ending the hold. The player stands on 12,5, the entangling goblin `g1` far off on 20,20. The rules'
// policy never takes it for a creature they play.

private val CASTER = goblinNumbered(1)

/** The option of breaking free of [CASTER]'s Entangle, DC 13. */
private val BREAK_FREE = Option(Option.Id("tactic:collect|g1|$ENTANGLING"), "Break free (Strength (Athletics), DC 13)")

/** The player as [pregen], held by [CASTER]'s Entangle, on its turn with [others] about. */
private fun theHeldPlayer(pregen: Pregen, vararg others: Pair<Actor, Square>, player: Actor = thePlayer(pregen)) =
    anArena(player.copy(effects = listOf(entangledBy(CASTER))) to Square(12, 5), aGoblin(CASTER) to Square(20, 20), *others)

/** [creature]'s Strength (Athletics) check against DC 13, rolled [natural] for a [total]. */
private fun athletics(creature: ActorId, natural: Int, total: Int): Occurrence<DndEvent> = Occurrence.Own(
    DndEvent.RollReported(
        creature, face(natural), total,
        DndEvent.RollReported.Against.Check(Dc.of(13), DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Athletics)),
    ),
)

/** The player breaking free on d20s showing [faces]: what its action did, and whether it is still Restrained. */
private fun DndState.brokenFree(vararg faces: Int): Pair<List<Occurrence<DndEvent>>, Boolean> {
    val played = played(DndFrame.TakeAction(ActorId.PLAYER, TurnChoice.BreakFree(CASTER, ENTANGLING, Skill.Athletics, Dc.of(13))), *faces)
    return played.events.filter { it is Occurrence.Own && it.event !is DndEvent.TurnAdvanced } to
        played.state.actors.getValue(ActorId.PLAYER).has(Condition.Restrained)
}

/** What the player spends breaking free: its action. */
private val THE_ACTION: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Action))

class EntangleBreakFreeTest {
    @Test
    fun `the held fighter is offered breaking free between the dodge and the disengage`() {
        // Given
        val fight = theHeldPlayer(SRD_FIGHTER)
        val expected = listOf(Option.Id("tactic:dodge"), BREAK_FREE.id, Option.Id("tactic:disengage"))

        // When
        val actual = requireNotNull(ARENA_RULES.nextDecision(fight)).options.map { it.id }
            .let { ids -> ids.drop(ids.indexOf(Option.Id("tactic:dodge"))).take(3) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `breaking free names the check and its dc`() {
        // Given
        val fight = theHeldPlayer(SRD_FIGHTER)
        val expected = listOf(BREAK_FREE)

        // When
        val actual = requireNotNull(ARENA_RULES.nextDecision(fight)).options.filter { it.id == BREAK_FREE.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter meeting the dc with its athletics breaks free`() {
        // Given
        val fight = theHeldPlayer(SRD_FIGHTER)
        val expected = listOf(THE_ACTION, athletics(ActorId.PLAYER, 12, 17), Occurrence.Own(DndEvent.EffectEnded(ActorId.PLAYER, ENTANGLING, CASTER))) to false

        // When
        val actual = fight.brokenFree(12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter falling short stays held`() {
        // Given
        val fight = theHeldPlayer(SRD_FIGHTER)
        val expected = listOf(THE_ACTION, athletics(ActorId.PLAYER, 2, 7)) to true

        // When
        val actual = fight.brokenFree(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard checks with its own strength`() {
        // Given
        val fight = theHeldPlayer(SRD_WIZARD)
        val expected = listOf(THE_ACTION, athletics(ActorId.PLAYER, 15, 14), Occurrence.Own(DndEvent.EffectEnded(ActorId.PLAYER, ENTANGLING, CASTER))) to false

        // When
        val actual = fight.brokenFree(15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally beside the held player is not offered freeing it`() {
        // Given
        val held = thePlayer(SRD_FIGHTER).copy(effects = listOf(entangledBy(CASTER)))
        val fight = anArena(anAlly() to Square(13, 5), held to Square(12, 5), aGoblin(CASTER) to Square(20, 20))
        val expected = emptyList<Option>()

        // When
        val actual = requireNotNull(ARENA_RULES.nextDecision(fight)).options.filter { it.id.value.startsWith("tactic:shake") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a held goblin shoots the fighter rather than break free`() {
        // Given
        val fight = anArena(
            aGoblin(goblinNumbered(2), effects = listOf(entangledBy(CASTER))) to Square(12, 5), thePlayer(SRD_FIGHTER) to Square(5, 5),
            aGoblin(CASTER) to Square(20, 20),
        )
        val expected = Option.Id("monster:1|player")

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a held goblin beside the fighter strikes it rather than break free`() {
        // Given
        val fight = anArena(
            aGoblin(goblinNumbered(2), effects = listOf(entangledBy(CASTER))) to Square(6, 5), thePlayer(SRD_FIGHTER) to Square(5, 5),
            aGoblin(CASTER) to Square(20, 20),
        )
        val expected = Option.Id("monster:0|player")

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a held wizard companion casts magic missile rather than break free`() {
        // Given
        val wizard = aCompanion(pregen = SRD_WIZARD, build = wizardPregen(1, levelled = listOf(MAGIC_MISSILE)).built(), effects = listOf(entangledBy(CASTER)))
        val fight = theCompanionAmong(wizard, aGoblin(CASTER) to Square(12, 5))
        val expected = Option.Id("spell:srd52:spell/magic-missile|g1")

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
