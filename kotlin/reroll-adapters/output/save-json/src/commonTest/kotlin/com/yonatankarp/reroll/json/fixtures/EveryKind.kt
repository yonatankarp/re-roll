package com.yonatankarp.reroll.json.fixtures

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.Save
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.EndReason
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.story.state.StoryState

/** A saved bout. */
internal typealias BoutSave = Save<Corner, Exchange, Bell, Breathe, Winded>

private fun slug(text: String) = requireNotNull(Slug.parse(text))

private val ring = Encounter.Id("ring")
private val gate = sceneId("gate")
private val fixedFight = Secret.Id(slug("fixed-fight"))

/** The bell for the ring's bout, rung for the player's second, the moves in the order they are offered. */
internal val theBell = Decision(
    "bout:bell:ring", ActorId("second"), "The bell rings.", Move.entries.map { Option(it.option, it.label) }, Bell(ring),
)

private val theStory = StoryState(
    scene = gate,
    visits = mapOf(gate to 2, sceneId("ropes") to 1),
    flags = mapOf(FlagId(slug("entered")) to true, FlagId(slug("walked")) to false),
    clocks = mapOf(Clock.Id(slug("crowd")) to 3),
    attitudes = mapOf(Npc.Id(slug("trainer")) to -1),
    resources = mapOf(ResourceId(slug("towels")) to 0),
    revealed = setOf(fixedFight),
    fired = setOf(Beat.Id(slug("roar"))),
    lastEncounter = Encounter.Outcome.Victory,
    ended = EndReason.Ending,
    restedIn = StoryState.Visit(sceneId("ropes"), 1),
)

private fun ofRun(event: RunEvent<Corner, Exchange, Bell, Breathe>) = Happened.OfRun(event)

private fun pushed(frame: Stacked<Exchange, Bell, Breathe>) = ofRun(RunEvent.FramePushed(frame))

private fun told(event: NarrativeEvent) = Happened.OfSystem(Occurrence.Told(event))

/**
 * A save of the bout whose log holds every kind of input, event, frame and effect there is, each at least once, and
 * every list of more than one thing: it says nothing a run could play, only what a save can hold.
 */
internal val everyKind: BoutSave = Save(
    Save.Header(Bout.definition.id, THE_RING, Seed("every-kind")),
    listOf(
        LogEntry(
            Input.Start(
                mapOf(SystemSetting.Id("pace") to Option.Id("quick"), SystemSetting.Id("gloves") to Option.Id("on")),
            ),
            listOf(
                ofRun(
                    RunEvent.RunStarted(
                        GameState(
                            RngState(1, -2, 3, -4),
                            listOf(
                                Stacked.Story(StoryFrame.EnterScene(gate)),
                                Stacked.Story(StoryFrame.Director),
                                Stacked.Waiting(theBell),
                                Stacked.System(Exchange(ring, Move.Fight)),
                            ),
                            theStory,
                            Corner(3),
                        ),
                    ),
                ),
                ofRun(RunEvent.DiceRolled(listOf(Dice.Roll(0, 1), Dice.Roll(5, 6)), RngState(5, 6, 7, 8))),
                pushed(
                    Stacked.Story(
                        StoryFrame.ApplyEffects(
                            Effects(
                                listOf(
                                    StoryEffect.SetFlag(FlagId(slug("entered")), true),
                                    StoryEffect.AdvanceClock(Clock.Id(slug("crowd")), 2),
                                    StoryEffect.AdjustAttitude(Npc.Id(slug("trainer")), -2),
                                    StoryEffect.AdjustResource(ResourceId(slug("towels")), -1),
                                    StoryEffect.StartEncounter(ring),
                                    StoryEffect.Reveal(fixedFight),
                                    StoryEffect.System(Breathe(2)),
                                    StoryEffect.Goto(sceneId("ropes")),
                                ),
                            ),
                        ),
                    ),
                ),
                pushed(
                    Stacked.Story(
                        StoryFrame.AfterEncounter(ring, listOf(StoryEffect.Goto(sceneId("ropes")), StoryEffect.System(Breathe(1)))),
                    ),
                ),
                pushed(Stacked.Story(StoryFrame.ResolveChoice(gate, Option.Id("0")))),
                pushed(Stacked.Waiting(theBell)),
                pushed(Stacked.System(Exchange(ring, Move.Flee))),
                ofRun(RunEvent.FramePopped),
                Happened.OfStory(StoryEvent.SceneEntered(gate)),
                Happened.OfStory(StoryEvent.FlagSet(FlagId(slug("entered")), true)),
                Happened.OfStory(StoryEvent.ClockAdvanced(Clock.Id(slug("crowd")), 3)),
                Happened.OfStory(StoryEvent.AttitudeAdjusted(Npc.Id(slug("trainer")), -1)),
                Happened.OfStory(StoryEvent.ResourceAdjusted(ResourceId(slug("towels")), 0)),
                Happened.OfStory(StoryEvent.SecretRevealed(fixedFight)),
                Happened.OfStory(StoryEvent.ClueRevealed(fixedFight, "The referee will not meet your eye.")),
                Happened.OfStory(StoryEvent.BeatFired(Beat.Id(slug("roar")))),
                Happened.OfStory(StoryEvent.CheckResolved(Outcomes.Key("won"))),
                Happened.OfStory(StoryEvent.RestTaken),
                told(NarrativeEvent.EncounterStarted(ring)),
                Happened.OfSystem(Occurrence.Own(Winded(-2))),
            ),
        ),
        LogEntry(
            Input.Answer("bout:bell:ring", Option.Id("fight")),
            listOf(
                told(NarrativeEvent.ActorDefeated(ActorId("brawler"))),
                told(NarrativeEvent.ActorDowned(ActorId("brawler"))),
                told(NarrativeEvent.LevelGained(ActorId("player"))),
                told(NarrativeEvent.EncounterEnded(ring, Encounter.Outcome.Victory)),
                told(NarrativeEvent.EncounterEnded(ring, Encounter.Outcome.Defeat)),
                told(NarrativeEvent.EncounterEnded(ring, Encounter.Outcome.Flee)),
                told(NarrativeEvent.GmOpportunity),
                told(NarrativeEvent.PartyDefeated),
                Happened.OfStory(StoryEvent.AdventureEnded(EndReason.Ending)),
                Happened.OfStory(StoryEvent.AdventureEnded(EndReason.DeadEnd)),
                Happened.OfStory(StoryEvent.AdventureEnded(EndReason.Defeat)),
            ),
        ),
    ),
)

/** A story with nothing in it yet. */
internal val anEmptyStory = StoryState(
    null, emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptySet(), emptySet(), null, null,
)

/** A save of the ring's run start from the seed s, nothing stacked, its story [story], and then [events]. */
internal fun aRunStart(
    story: StoryState = anEmptyStory,
    events: List<Happened<Corner, Exchange, Bell, Breathe, Winded>> = emptyList(),
): BoutSave = Save(
    Save.Header(Bout.definition.id, THE_RING, Seed("s")),
    listOf(
        LogEntry(
            Input.Start(emptyMap()),
            listOf(ofRun(RunEvent.RunStarted(GameState(RngState(1, 2, 3, 4), emptyList(), story, Corner(3))))) + events,
        ),
    ),
)

/** A save of the ring's run start from the seed s, nothing stacked and nothing yet in its story. */
internal val theRunStart: BoutSave = aRunStart()

private const val BELL = """
  {
    "id": "bout:bell:ring", "actor": "second", "prompt": "The bell rings.",
    "options": [
      { "id": "fight", "label": "Trade blows" },
      { "id": "flee", "label": "Duck under the ropes" },
      { "id": "yield", "label": "Throw in the towel" }
    ],
    "resume": { "kind": "bout:bell", "encounter": "ring" }
  }"""

/** [everyKind] as the save's JSON says it, each kind under its own name. */
internal const val EVERY_KIND = """
{
  "formatVersion": 1, "system": "bout", "adventure": "the-ring", "seed": "every-kind",
  "log": [
    {
      "input": { "kind": "start", "settings": { "pace": "quick", "gloves": "on" } },
      "events": [
        {
          "kind": "runStarted",
          "state": {
            "dice": { "a": 1, "b": -2, "c": 3, "d": -4 },
            "stack": [
              { "kind": "enterScene", "scene": "gate" },
              { "kind": "director" },
              { "kind": "waiting", "decision": $BELL },
              { "kind": "bout:exchange", "encounter": "ring", "move": "fight" }
            ],
            "story": {
              "scene": "gate",
              "visits": { "gate": 2, "ropes": 1 },
              "flags": { "entered": true, "walked": false },
              "clocks": { "crowd": 3 },
              "attitudes": { "trainer": -1 },
              "resources": { "towels": 0 },
              "revealed": ["fixed-fight"],
              "fired": ["roar"],
              "lastEncounter": "victory",
              "ended": "ending",
              "restedIn": { "scene": "ropes", "visit": 1 }
            },
            "system": { "breath": 3 }
          }
        },
        {
          "kind": "diceRolled",
          "rolls": [{ "below": 0, "value": 1 }, { "below": 5, "value": 6 }],
          "dice": { "a": 5, "b": 6, "c": 7, "d": 8 }
        },
        {
          "kind": "framePushed",
          "frame": {
            "kind": "applyEffects",
            "effects": [
              { "kind": "setFlag", "flag": "entered", "value": true },
              { "kind": "advanceClock", "clock": "crowd", "by": 2 },
              { "kind": "adjustAttitude", "npc": "trainer", "by": -2 },
              { "kind": "adjustResource", "resource": "towels", "by": -1 },
              { "kind": "startEncounter", "encounter": "ring" },
              { "kind": "reveal", "secret": "fixed-fight" },
              { "kind": "bout:breathe", "by": 2 },
              { "kind": "goto", "scene": "ropes" }
            ]
          }
        },
        {
          "kind": "framePushed",
          "frame": {
            "kind": "afterEncounter", "encounter": "ring",
            "effects": [{ "kind": "goto", "scene": "ropes" }, { "kind": "bout:breathe", "by": 1 }]
          }
        },
        { "kind": "framePushed", "frame": { "kind": "resolveChoice", "scene": "gate", "answer": "0" } },
        { "kind": "framePushed", "frame": { "kind": "waiting", "decision": $BELL } },
        { "kind": "framePushed", "frame": { "kind": "bout:exchange", "encounter": "ring", "move": "flee" } },
        { "kind": "framePopped" },
        { "kind": "sceneEntered", "scene": "gate" },
        { "kind": "flagSet", "flag": "entered", "value": true },
        { "kind": "clockAdvanced", "clock": "crowd", "value": 3 },
        { "kind": "attitudeAdjusted", "npc": "trainer", "value": -1 },
        { "kind": "resourceAdjusted", "resource": "towels", "value": 0 },
        { "kind": "secretRevealed", "secret": "fixed-fight" },
        { "kind": "clueRevealed", "secret": "fixed-fight", "text": "The referee will not meet your eye." },
        { "kind": "beatFired", "beat": "roar" },
        { "kind": "checkResolved", "outcome": "won" },
        { "kind": "restTaken" },
        { "kind": "encounterStarted", "encounter": "ring" },
        { "kind": "bout:winded", "by": -2 }
      ]
    },
    {
      "input": { "kind": "answer", "decision": "bout:bell:ring", "option": "fight" },
      "events": [
        { "kind": "actorDefeated", "actor": "brawler" },
        { "kind": "actorDowned", "actor": "brawler" },
        { "kind": "levelGained", "actor": "player" },
        { "kind": "encounterEnded", "encounter": "ring", "outcome": "victory" },
        { "kind": "encounterEnded", "encounter": "ring", "outcome": "defeat" },
        { "kind": "encounterEnded", "encounter": "ring", "outcome": "flee" },
        { "kind": "gmOpportunity" },
        { "kind": "partyDefeated" },
        { "kind": "adventureEnded", "reason": "ending" },
        { "kind": "adventureEnded", "reason": "deadEnd" },
        { "kind": "adventureEnded", "reason": "defeat" }
      ]
    }
  ]
}
"""
