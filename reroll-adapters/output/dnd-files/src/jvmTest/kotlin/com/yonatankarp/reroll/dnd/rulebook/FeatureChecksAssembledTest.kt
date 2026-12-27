package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.RunSetup
import kotlin.test.Test
import kotlin.test.assertEquals

/** The adventure a's own dungeon feature, a hidden door found with Perception. */
private const val HIDDEN_DOOR =
    "{ id: 'a:dungeon-feature/hidden-door', name: Hidden Door, source: Test, text: T, check: { skill: perception, ability: wis } }"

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

// A dungeon feature the content holds reaches the rules as it is put together, so a scene's check against it plays.
class FeatureChecksAssembledTest {
    @Test
    fun `a check against a dungeon feature the content holds is the check it asks on the same dice`() {
        // Given
        val rules = DndSystem(rulebookWith(mapOf("dungeon-features/f.yaml" to fileOf(HIDDEN_DOOR))))
        val fighter = aRunAsTheFighter(rules)
        val written = rules.resolveCheck(DndCheck.OfSkill(Skill.Perception, Dc.of(12)), fighter, SeededDice(RngState.fromSeed("check-6")))
        val expected = written.outcome to written.events

        // When
        val againstTheDoor = DndCheck.AgainstFeature(id("a:dungeon-feature/hidden-door"), Dc.of(12))
        val result = rules.resolveCheck(againstTheDoor, fighter, SeededDice(RngState.fromSeed("check-6")))
        val actual = result.outcome to result.events

        // Then
        assertEquals(expected, actual)
    }
}
