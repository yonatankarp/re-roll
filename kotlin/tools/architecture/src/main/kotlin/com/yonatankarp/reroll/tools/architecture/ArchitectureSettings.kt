package com.yonatankarp.reroll.tools.architecture

import com.yonatankarp.reroll.application.content.ContentSource
import com.yonatankarp.reroll.application.content.ListAdventures
import com.yonatankarp.reroll.application.content.Opened
import com.yonatankarp.reroll.application.content.StartRun
import com.yonatankarp.reroll.application.content.Started
import com.yonatankarp.reroll.application.play.AnswerDecision
import com.yonatankarp.reroll.application.play.Answered
import com.yonatankarp.reroll.application.play.BoundTable
import com.yonatankarp.reroll.application.play.Loaded
import com.yonatankarp.reroll.application.play.ReplayRun
import com.yonatankarp.reroll.application.play.SaveFormat
import com.yonatankarp.reroll.application.play.SavedText
import com.yonatankarp.reroll.application.play.SeedSource
import com.yonatankarp.reroll.application.play.Session
import com.yonatankarp.reroll.application.play.Table
import com.yonatankarp.reroll.application.save.LoadRun
import com.yonatankarp.reroll.application.save.Restored
import com.yonatankarp.reroll.application.save.SaveName
import com.yonatankarp.reroll.application.save.SaveRun
import com.yonatankarp.reroll.application.save.SaveStore
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.Replayed
import com.yonatankarp.reroll.run.log.Resumption
import com.yonatankarp.reroll.run.log.Save
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.Pending
import com.yonatankarp.reroll.run.turn.Step
import com.yonatankarp.reroll.run.turn.Turn
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.frame.StoryDecision
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.frame.StoryResult
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Faction
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.Variant
import kotlin.reflect.KVisibility

/** The settings docs/ is generated with. Change them here, never in a generated page. */
val architectureSettings = Settings(
    layers = mapOf(
        "domain" to "Domain",
        "application" to "Application",
        "adapters" to "Adapters",
        "plugins" to "Plugins (rule systems)",
        "testing" to "Testing",
        "app" to "Apps",
    ),
    domains = mapOf(
        "domain/kernel" to "Rule-system seam and shared vocabulary",
        "domain/story" to "Adventures and scenes",
        "domain/run" to "A run of the game",
        "application" to "Use cases and their ports",
        "adapters/content-yaml" to "Plugins read from YAML files",
        "testing/system-d6" to "The d6 rule system for tests",
        "plugins/dnd" to "The D&D 5.5e rule system",
    ),
    hiddenMembers = listOf(
        // What the compiler writes for a data class, a value class and an enum.
        Regex("""copy\(.*"""),
        Regex("""component\d+\(\): .*"""),
        Regex("""equals\(other: Any\?\): Boolean"""),
        Regex("""hashCode\(\): Int"""),
        Regex("""toString\(\): String"""),
        Regex("""entries: EnumEntries<.*>"""),
        Regex("""values\(\): Array<.*>"""),
        Regex("""valueOf\(value: String\): .*"""),
    ),
    hiddenVisibilities = setOf(KVisibility.PRIVATE),
    foldValueClasses = true,
    views = listOf(
        View(
            "seam",
            listOf(
                GameSystem::class, SystemState::class, Check::class, Encounter::class, SystemFrame::class,
                SystemEffect::class, SystemPredicate::class, SystemEvent::class, Resume::class, SystemDefinition::class,
                RunSetup::class, Decision::class, Next::class, Occurrence::class, NarrativeEvent::class,
                SystemResult::class, CheckResult::class,
            ),
        ),
        View("story frames", listOf(StoryFrame::class, StoryResult::class, Rules::class, StoryDecision::class)),
        View(
            "adventure",
            listOf(
                Adventure::class, Scene::class, Choice::class, Clock::class, Npc::class, Secret::class, Faction::class,
                Variant::class, Beat::class, Party::class,
            ),
        ),
        View(
            "game state",
            listOf(
                Game::class, GameState::class, Stacked::class, RunEvent::class, Happened::class, Seed::class,
                Turn::class, Pending::class, Input::class, Step::class, LogEntry::class, Save::class, Replayed::class,
                Resumption::class,
            ),
        ),
        View(
            "playing",
            listOf(
                Table::class, Session::class, Answered::class, BoundTable::class, ContentSource::class, Opened::class,
                SeedSource::class, ListAdventures::class, StartRun::class, Started::class, AnswerDecision::class,
                ReplayRun::class, SavedText::class, SaveFormat::class, Loaded::class, SaveName::class, SaveStore::class,
                SaveRun::class, LoadRun::class, Restored::class,
            ),
        ),
    ),
)
