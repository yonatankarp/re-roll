package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.RunSetup
import kotlin.test.Test
import kotlin.test.assertEquals

/** The adventure a's own cold, a Constitution save of DC 10 each hour. */
private const val COLD =
    "{ id: 'a:environmental-effect/cold', name: Cold, source: Test, text: T, exposure: { ability: con, dc: 10 } }"

/** The run of [rules] once the player has chosen the SRD's fighter. */
private fun aRunAsTheFighter(rules: DndSystem): DndState {
    val start = rules.createRun(RunSetup(emptyMap(), listOf(RunSetup.Member(ActorId.PLAYER, "You", RunSetup.Member.Role.Player)), noDice()))
    val frame = requireNotNull(rules.nextDecision(start)) { "No choice of character" }.answered(Option.Id("srd52:pregen/fighter"))
    return rules.runFrame(frame, start, noDice()).events.fold(start) { state, occurrence ->
        when (occurrence) {
            is Occurrence.Own -> state.apply(occurrence.event)
            is Occurrence.Told -> state
        }
    }
}

// Dice for making the run, which draws none for the SRD's fighter.
private fun noDice() = SeededDice(RngState.fromSeed("setup"))

// An environmental effect the content holds reaches the rules as it is put together, so the time a scene spends in it
// asks its saves.
class EnvironmentsAssembledTest {
    @Test
    fun `two hours in an effect the content holds ask its save each hour`() {
        // Given
        val rules = DndSystem(rulebookWith(mapOf("environmental-effects/e.yaml" to fileOf(COLD))))
        val fighter = aRunAsTheFighter(rules)
        val save = DndEvent.RollReported.Against.Save(Ability.Constitution, Dc.of(10))
        val expected = listOf(save, save)

        // When
        val environment = DndEffect.Environment(listOf(id("a:environmental-effect/cold")), hours = 2)
        val events = rules.applyEffect(environment, fighter, SeededDice(RngState.fromSeed("cold"))).events
        val actual = events.mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.RollReported)?.against }

        // Then
        assertEquals(expected, actual)
    }
}
