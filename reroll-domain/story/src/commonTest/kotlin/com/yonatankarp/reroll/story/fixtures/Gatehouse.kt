package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.Risk
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Bounds
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.EndReason
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.story.state.StoryState

private fun direct(
    label: String,
    vararg effects: StoryEffect<GainLuck>,
    id: String? = null,
    condition: Condition<HasLuck>? = null,
) = Choice.Direct(id?.let(::choiceId), label, condition, effects(*effects))

private fun hasLuck(atLeast: Int) = Condition.System(HasLuck(atLeast))

// The gatehouse. At the gate, choices with and without an id alternate, so a choice's place
// among all of them and its place among the open ones differ as soon as one is closed; each kind of condition
// closes one, and the first and the last have none. Its other texts are in an order no story's facts follow, and
// two can hold at once. Prying puts its goto first. Every choice in the yard has a condition, and the first two read
// the same; climbing, which no story here opens, writes two gotos among three other effects. The road has no choice
// at all.
internal fun gatehouse(): Adventure<GainLuck, HasLuck, D6Check, D6Encounter> = built(
    Adventure.of(
        D6, sceneId("gate"), mapOf(resourceId("gold") to 0, resourceId("oil") to 3),
        listOf(
            Scene(
                sceneId("gate"), "The gate is shut.",
                listOf(
                    Scene.TextVariant(flagIs("lit"), "Lamplight shows the latch."),
                    Scene.TextVariant(clockAt("dread", Bounds.AtLeast(2)), "Something scrapes behind the gate."),
                    Scene.TextVariant(hasLuck(2), "The latch gives a little."),
                ),
                listOf(
                    direct("Knock", setFlag("knocked"), goto("yard")),
                    direct(
                        "Pry it open", goto("yard"), adjustResource("oil", -1),
                        id = "pry", condition = resourceAt("oil", Bounds.AtLeast(2)),
                    ),
                    direct(
                        "Wait for dusk", advance("dread"),
                        condition = Condition.AllOf(listOf(flagIs("lit"), visited("gate", 2))),
                    ),
                    direct("Trust your luck", system(GainLuck(1)), id = "pray", condition = hasLuck(1)),
                    Choice.Check(
                        null, "Force the lock", Condition.AnyOf(listOf(attitude("crow"), flagIs("knocked"))),
                        D6Check(Risk.Low),
                        mapOf(
                            Outcomes.Name("notMiss") to effects(goto("yard")),
                            Outcomes.Name("miss") to effects(setFlag("jammed")),
                        ),
                    ),
                    direct("Turn back", goto("road"), id = "leave"),
                ),
            ),
            Scene(
                sceneId("yard"), "The yard is dark.", emptyList(),
                listOf(
                    direct("Cross the yard", goto("road"), condition = flagIs("lit")),
                    direct("Cross the yard", goto("road"), id = "dig", condition = resourceAt("gold")),
                    direct(
                        "Climb the wall",
                        setFlag("climbed"), goto("road"), setFlag("seen"), goto("gate"), adjustAttitude("crow"),
                        condition = flagIs("jammed"),
                    ),
                ),
            ),
            Scene(
                sceneId("road"), "The road home.", listOf(Scene.TextVariant(flagIs("lit"), "The road home, lit.")),
                emptyList(),
            ),
        ),
        listOf(npcAt("crow", 0)),
        listOf(faction("house", Clock(clockId("dread"), 3, emptyList(), label = "A count"))),
        emptyList(), emptyList(), emptyList(), emptyList(),
        Party(),
    ),
)

/** The stories the tests of the gatehouse start from, by name. */
internal fun gatehouseStories(): Map<String, StoryState> {
    val nowhere = gatehouse().begin()
    val gate = entered("gate")
    val yard = entered("yard")
    val lit = flagSet("lit", true)
    val knocked = flagSet("knocked", true)
    val gold = resourceAdjusted("gold", 1)
    return mapOf(
        "nowhere" to emptyList(),
        "at the gate" to listOf(gate),
        "lit" to listOf(gate, lit),
        "lit, then put out" to listOf(gate, lit, flagSet("lit", false)),
        "back at the gate" to listOf(gate, yard, gate),
        "back at the gate, lit" to listOf(gate, yard, gate, lit),
        "oil 2" to listOf(gate, resourceAdjusted("oil", 2)),
        "oil 1" to listOf(gate, resourceAdjusted("oil", 1)),
        "dread 1" to listOf(gate, clockAdvanced("dread", 1)),
        "dread 2" to listOf(gate, clockAdvanced("dread", 2)),
        "lit, dread 2" to listOf(gate, lit, clockAdvanced("dread", 2)),
        "befriended" to listOf(gate, attitudeAdjusted("crow", 1)),
        "knocked" to listOf(gate, knocked),
        "everything open" to listOf(gate, gate, lit, knocked),
        "everything shut but two" to listOf(gate, resourceAdjusted("oil", 0)),
        "ended at the gate" to listOf(gate, StoryEvent.AdventureEnded(EndReason.Defeat)),
        "in the yard" to listOf(gate, yard),
        "in the yard, lit" to listOf(gate, yard, lit),
        "in the yard, gold" to listOf(yard, gold),
        "in the yard, lit, gold" to listOf(yard, lit, gold),
        "ended in the yard" to listOf(yard, StoryEvent.AdventureEnded(EndReason.DeadEnd)),
        "on the road" to listOf(gate, entered("road")),
        "on the road, lit" to listOf(entered("road"), lit),
        "ended on the road" to listOf(entered("road"), StoryEvent.AdventureEnded(EndReason.Ending)),
        "lost" to listOf(gate, entered("cave")),
    ).mapValues { (_, events) -> nowhere.after(*events.toTypedArray()) }
}
