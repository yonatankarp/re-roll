package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.monster.Monster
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

/** The adventure a whose start offers one choice, with [effects] as written, then goes to the end. */
private fun startDoing(effects: String) =
    "- id: start\n  text: S\n  choices:\n    - { id: go, label: Go, effects: [$effects, { kind: goto, scene: end }] }\n- { id: end, text: E }\n"

/** The adventure a's brute, in place of the SRD's Goblin Warrior: speed 40, Initiative +5. */
private val BRUTE = mapOf(
    "monsters/m.yaml" to fileOf(
        "{ id: 'a:monster/brute', replaces: 'srd52:monster/goblin-warrior', name: Brute, ac: 12, hp: 10, speed: 40, " +
            "abilities: { str: 14, dex: 10, con: 12, int: 6, wis: 10, cha: 6 }, proficiency: 2, initiative: 5, creatureType: fey }",
    ),
    "encounters.yaml" to fileOf("{ id: road, monsters: [{ monster: 'srd52:monster/goblin-warrior' }] }"),
)

/** The adventure a's cold, a Constitution save of DC 10 an hour, and the gloom replacing it, a Wisdom save of DC 12. */
private val GLOOM = mapOf(
    "environmental-effects/e.yaml" to fileOf(
        "{ id: 'a:environmental-effect/cold', name: Cold, source: Test, text: T, exposure: { ability: con, dc: 10 } }",
        "{ id: 'a:environmental-effect/gloom', replaces: 'a:environmental-effect/cold', name: Gloom, source: Test, text: T, " +
            "exposure: { ability: wis, dc: 12 } }",
    ),
    "scenes.yaml" to startDoing("{ kind: system, effect: \"dnd5.5e:environment\", args: { effects: ['a:environmental-effect/cold'], hours: 2 } }"),
)

/** The adventure a's grey pox, in place of the SRD's Cackle Fever, which a story exposes the party to. */
private val GREY_POX = mapOf(
    "diseases/d.yaml" to fileOf(
        "{ id: 'a:disease/grey-pox', replaces: 'srd52:disease/cackle-fever', name: Grey Pox, source: Test, automation: partial, " +
            "creatureTypes: [humanoid], onsetDice: 1d4, symptoms: { exhaustion: 1 }, fight: { ability: con, dc: 13, cureAt: 3 }, text: T }",
    ),
    "scenes.yaml" to startDoing("{ kind: system, effect: \"dnd5.5e:contagion\", args: { disease: 'srd52:disease/cackle-fever' } }"),
)

/** The adventure a's older plague, reference only, replacing the SRD's Sewer Plague, which a story exposes the party to. */
private val OLD_PLAGUE = mapOf(
    "diseases/d.yaml" to fileOf(
        "{ id: 'a:disease/old-plague', replaces: 'srd52:disease/sewer-plague', reprint: 'srd52:disease/cackle-fever', " +
            "name: Old Plague, source: Test, text: T, library: [L], automation: text }",
    ),
    "scenes.yaml" to startDoing("{ kind: system, effect: \"dnd5.5e:contagion\", args: { disease: 'srd52:disease/sewer-plague' } }"),
)

/**
 * The adventure a's hidden door, found with Perception, and the stuck door replacing it, forced with Athletics, which
 * its start checks against at DC 12.
 */
private val STUCK_DOOR = mapOf(
    "dungeon-features/f.yaml" to fileOf(
        "{ id: 'a:dungeon-feature/hidden-door', name: Hidden Door, source: Test, text: T, check: { skill: perception, ability: wis } }",
        "{ id: 'a:dungeon-feature/stuck-door', replaces: 'a:dungeon-feature/hidden-door', name: Stuck Door, source: Test, " +
            "text: T, check: { skill: athletics, ability: str } }",
    ),
    "scenes.yaml" to "- id: start\n  text: S\n  choices:\n    - label: Try the door\n      check: { feature: 'a:dungeon-feature/hidden-door', dc: 12 }\n" +
        "      results:\n        success: [{ kind: goto, scene: end }]\n        failure: [{ kind: goto, scene: end }]\n- { id: end, text: E }\n",
)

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

// Content the adventure names that another entry replaces plays as the entry replacing it, so nothing that plays has to
// know it was replaced, and one replaced by an entry the rules do not play keeps the run from playing.
class ReplacedContentAssembledTest {
    @Test
    fun `a stat block a fight names that another replaces is the one replacing it`() {
        // Given
        val expected = listOf(40, 5)

        // When
        val brute = rulebookWith(BRUTE).monster(Monster.Id(id("srd52:monster/goblin-warrior")))
        val actual = listOf(brute?.speed, brute?.initiative)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hours in an effect another replaces ask the save of the one replacing it`() {
        // Given
        val rules = DndSystem(rulebookWith(GLOOM))
        val fighter = aRunAsTheFighter(rules)
        val save = DndEvent.RollReported.Against.Save(Ability.Wisdom, Dc.of(12))
        val expected = listOf(save, save)

        // When
        val environment = DndEffect.Environment(listOf(id("a:environmental-effect/cold")), hours = 2)
        val events = rules.applyEffect(environment, fighter, SeededDice(RngState.fromSeed("gloom"))).events
        val actual = events.mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.RollReported)?.against }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scenes check against a dungeon feature another replaces is the check the one replacing it asks`() {
        // Given
        val rules = DndSystem(rulebookWith(STUCK_DOOR))
        val fighter = aRunAsTheFighter(rules)
        val forced = rules.resolveCheck(DndCheck.OfSkill(Skill.Athletics, Dc.of(12)), fighter, SeededDice(RngState.fromSeed("door-3")))
        val expected = forced.outcome to forced.events

        // When
        val againstTheDoor = DndCheck.AgainstFeature(id("a:dungeon-feature/hidden-door"), Dc.of(12))
        val result = rules.resolveCheck(againstTheDoor, fighter, SeededDice(RngState.fromSeed("door-3")))
        val actual = result.outcome to result.events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a disease a story names that another replaces is the one replacing it`() {
        // Given
        val expected = id("a:disease/grey-pox")

        // When
        val actual = rulebookWith(GREY_POX).disease(id("srd52:disease/cackle-fever"))?.id

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a disease a story names that an entry the rules do not play replaces keeps the run from playing`() {
        // Given
        val expected = listOf(Assembled.Finding.NotPlayed(id("srd52:disease/sewer-plague"), null))

        // When
        val actual = findingsWith(OLD_PLAGUE)

        // Then
        assertEquals(expected, actual)
    }
}
