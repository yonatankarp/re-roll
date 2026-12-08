package com.yonatankarp.reroll.fixtures.d6.save

import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.Cost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.Save
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryState

/** A saved run of d6. */
internal typealias D6Save = Save<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged>

private val roadside = Encounter.Id("roadside")

/** The goblin, then its chief, still standing in the roadside fight. */
private val foes = listOf(
    requireNotNull(ContentId.parse("d6-base:foe/goblin")),
    requireNotNull(ContentId.parse("goblin-ambush:foe/chief")),
)

private fun pushed(frame: Stacked<D6Frame, ChooseCost, GainLuck>) =
    Happened.OfRun(RunEvent.FramePushed(frame))

/**
 * A save of d6 whose log holds each of d6's own things: its state, both frames and both costs, the cost decision's
 * resume, the luck an effect gains and luck changing, and luck held past what an Int holds. It says nothing a run could
 * play, only what a save can hold.
 */
internal val everyD6Kind: D6Save = Save(
    Save.Header(PluginId.of("d6"), PluginId.of("goblin-ambush"), Seed("every-kind")),
    listOf(
        LogEntry(
            Input.Start(emptyMap()),
            listOf(
                Happened.OfRun(
                    RunEvent.RunStarted(
                        GameState(
                            RngState(1, 2, 3, 4),
                            listOf(
                                Stacked.System(D6Frame.Round(roadside, foes)),
                                Stacked.Waiting(
                                    Decision(
                                        "d6:cost:roadside:d6-base:foe/goblin", ActorId.PLAYER, "At what cost?",
                                        listOf(Option(Cost.SpendLuck.option, "Spend"), Option(Cost.TakeTime.option, "Take")),
                                        ChooseCost(roadside, foes),
                                    ),
                                ),
                            ),
                            StoryState(null, emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptySet(), emptySet(), null, null),
                            D6State(mapOf(ActorId.PLAYER to 2, ActorId("ally") to 2147483648)),
                        ),
                    ),
                ),
                pushed(Stacked.System(D6Frame.PayCost(roadside, foes, Cost.SpendLuck))),
                pushed(Stacked.System(D6Frame.PayCost(roadside, emptyList(), Cost.TakeTime))),
                pushed(Stacked.Story(StoryFrame.ApplyEffects(Effects(listOf(StoryEffect.System(GainLuck(3))))))),
                Happened.OfSystem(Occurrence.Own(LuckChanged(ActorId.PLAYER, -1))),
            ),
        ),
    ),
)

/** [everyD6Kind] as the save's JSON says it, each of d6's kinds under its own name. */
internal const val EVERY_D6_KIND = """
{
  "formatVersion": 1, "system": "d6", "adventure": "goblin-ambush", "seed": "every-kind",
  "log": [
    {
      "input": { "kind": "start", "settings": {} },
      "events": [
        {
          "kind": "runStarted",
          "state": {
            "dice": { "a": 1, "b": 2, "c": 3, "d": 4 },
            "stack": [
              {
                "kind": "d6:round", "encounter": "roadside",
                "remaining": ["d6-base:foe/goblin", "goblin-ambush:foe/chief"]
              },
              {
                "kind": "waiting",
                "decision": {
                  "id": "d6:cost:roadside:d6-base:foe/goblin", "actor": "player", "prompt": "At what cost?",
                  "options": [{ "id": "spendLuck", "label": "Spend" }, { "id": "takeTime", "label": "Take" }],
                  "resume": {
                    "kind": "d6:chooseCost", "encounter": "roadside",
                    "remaining": ["d6-base:foe/goblin", "goblin-ambush:foe/chief"]
                  }
                }
              }
            ],
            "story": {
              "visits": {}, "flags": {}, "clocks": {}, "attitudes": {}, "resources": {}, "revealed": [], "fired": []
            },
            "system": { "luck": { "player": 2, "ally": 2147483648 } }
          }
        },
        {
          "kind": "framePushed",
          "frame": {
            "kind": "d6:payCost", "encounter": "roadside",
            "remaining": ["d6-base:foe/goblin", "goblin-ambush:foe/chief"], "cost": "spendLuck"
          }
        },
        {
          "kind": "framePushed",
          "frame": { "kind": "d6:payCost", "encounter": "roadside", "remaining": [], "cost": "takeTime" }
        },
        {
          "kind": "framePushed",
          "frame": { "kind": "applyEffects", "effects": [{ "kind": "d6:gainLuck", "amount": 3 }] }
        },
        { "kind": "d6:luckChanged", "actor": "player", "by": -1 }
      ]
    }
  ]
}
"""
