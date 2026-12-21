package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.Risk
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Bounds
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.EncounterOutcomes
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryState

private fun direct(
    label: String,
    vararg effects: StoryEffect<GainLuck>,
    id: String? = null,
    condition: Condition<HasLuck>? = null,
) = Choice.Direct(id?.let(::choiceId), label, condition, effects(*effects))

private fun checked(
    label: String,
    risk: Risk,
    condition: Condition<HasLuck>,
    vararg results: Pair<String, Effects<GainLuck>>,
    id: String? = null,
) = Choice.Check(
    id?.let(::choiceId), label, condition, D6Check(risk),
    results.associate { (name, effects) -> Outcomes.Name(name) to effects },
)

private fun place(id: String, text: String, vararg choices: Choice<GainLuck, HasLuck, D6Check>) =
    Scene(sceneId(id), text, emptyList(), choices.toList())

private fun fight(
    id: String,
    onVictory: Effects<GainLuck>? = null,
    onDefeat: Effects<GainLuck>? = null,
    onFlee: Effects<GainLuck>? = null,
) = EncounterOutcomes(d6Encounter(id, foe = id), onVictory, onDefeat, onFlee)

internal fun fordBeats(): List<Beat<HasLuck>> = listOf(
    Beat(beatId("storm"), sceneId("squall"), null, 2),
    Beat(beatId("toll"), sceneId("tollgate"), flagIs("fought", false), 1),
    Beat(beatId("luck"), sceneId("shrine"), Condition.System(HasLuck(2)), 3),
    Beat(beatId("late"), sceneId("camp"), clockAt("flood", Bounds.AtLeast(2)), 1),
)

internal fun fordEncounters(): List<EncounterOutcomes<GainLuck, D6Encounter>> = listOf(
    fight("rats"),
    fight("keeper", onVictory = effects(setFlag("won"), goto("camp"), adjustResource("gold", 1))),
    fight("wolves", onDefeat = effects(goto("camp"), setFlag("mauled"), adjustResource("rope", -1))),
    fight("ghost", onFlee = effects(setFlag("fled"), setFlag("haunted"))),
    fight(
        "mob",
        onVictory = effects(adjustResource("gold", 2), setFlag("feared")),
        onDefeat = effects(setFlag("robbed"), goto("bank"), setFlag("shamed")),
        onFlee = effects(goto("camp"), setFlag("ran"), adjustAttitude("keeper", 1)),
    ),
)

// The ford. Every choice on the bank has a condition, so a story can close them all, and one of
// them is open only by the player's luck. Wading names each outcome; leaping has its own id, names a group, and writes
// its miss first and a goto first. Fighting the keeper closes its own choice before the fight starts. On the far bank a
// choice starts each kind of encounter: one the story plans nothing for (the rats), one with only a victory (the
// keeper), only a defeat (the wolves), only a flight (the ghost), and all three (the mob). Each end does two things
// beside its goto, and the gotos are written first, in the middle and last. The beats differ in weight, and three of
// the four have a condition: a flag, the player's luck, a clock. The late beat cuts to the camp, where a won fight with
// the keeper also leads.
internal fun ford(
    beats: List<Beat<HasLuck>> = fordBeats(),
    encounters: List<EncounterOutcomes<GainLuck, D6Encounter>> = fordEncounters(),
): Adventure<GainLuck, HasLuck, D6Check, D6Encounter> = built(
    Adventure.of(
        D6, sceneId("bank"), mapOf(resourceId("rope") to 1, resourceId("gold") to 0),
        listOf(
            place(
                "bank", "The river runs high.",
                checked(
                    "Wade across", Risk.High, resourceAt("rope"),
                    "hit" to effects(goto("far")),
                    "mixed" to effects(adjustResource("rope", -1), goto("far")),
                    "miss" to effects(setFlag("soaked"), advance("flood")),
                ),
                checked(
                    "Leap the stones", Risk.Low, flagIs("soaked", false),
                    "miss" to effects(setFlag("soaked")),
                    "notMiss" to effects(goto("far"), setFlag("dry")),
                    id = "leap",
                ),
                direct("Ask the river", system(GainLuck(1)), id = "pray", condition = Condition.System(HasLuck(1))),
                direct(
                    "Fight the keeper", setFlag("fought"), start("keeper"), adjustAttitude("keeper", -1), goto("far"),
                    condition = flagIs("fought", false),
                ),
            ),
            place(
                "far", "The far bank.",
                direct("Walk on", goto("road")),
                direct("Hunt the wolves", start("wolves"), setFlag("hunted"), id = "hunt"),
                direct("Face the mob", goto("camp"), start("mob"), adjustResource("gold", 1)),
                direct("Clear the rats", start("rats"), setFlag("cleared"), id = "rats"),
                direct("Lay the ghost", start("ghost")),
            ),
            place("camp", "A cold camp.", direct("Back to the river", goto("bank"))),
            place("squall", "Rain comes down.", direct("Wait it out", goto("bank"))),
            place("tollgate", "A gate across the path.", direct("Pay", goto("far"))),
            place("shrine", "A shrine by the water.", direct("Go on", goto("far"))),
            place("road", "The road beyond."),
        ),
        listOf(npcAt("keeper", 0)),
        listOf(faction("river", Clock(clockId("flood"), 3, emptyList(), label = "A count"))),
        emptyList(), emptyList(), beats, encounters,
        Party(),
    ),
)

/** The stories the tests of the ford start from, by name. */
internal fun fordStories(): Map<String, StoryState> {
    val nowhere = ford().begin()
    val onTheBank = nowhere.after(entered("bank"))
    val onTheFarBank = onTheBank.after(entered("far"))
    val lost = onTheBank.after(entered("cave"))
    val fled = encounterEnded("mob", Encounter.Outcome.Flee)
    return mapOf(
        "nowhere" to nowhere,
        "on the bank" to onTheBank,
        "soaked" to onTheBank.after(flagSet("soaked", true)),
        "shut in" to
            onTheBank.after(flagSet("soaked", true), resourceAdjusted("rope", 0), flagSet("fought", true)),
        "flooded" to onTheBank.after(clockAdvanced("flood", 2)),
        "storm passed" to onTheBank.after(beatFired("storm")),
        "storm and toll passed" to onTheBank.after(beatFired("toll"), beatFired("storm")),
        "everything passed" to onTheBank.after(
            clockAdvanced("flood", 3), beatFired("late"), beatFired("storm"), beatFired("luck"), beatFired("toll"),
        ),
        "on the far bank" to onTheFarBank,
        "won" to onTheFarBank.apply(encounterEnded("mob", Encounter.Outcome.Victory)),
        "beaten" to onTheFarBank.apply(encounterEnded("mob", Encounter.Outcome.Defeat)),
        "fled" to onTheFarBank.apply(fled),
        "fled, then won" to onTheFarBank.apply(fled).apply(encounterEnded("rats", Encounter.Outcome.Victory)),
        "fled from nowhere" to nowhere.apply(fled),
        "on the road" to onTheBank.after(entered("road")),
        "lost" to lost,
        "lost, fled" to lost.apply(fled),
    )
}
