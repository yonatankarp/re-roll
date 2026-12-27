package com.yonatankarp.reroll.tools.architecture

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.content.Offered
import com.yonatankarp.reroll.application.port.input.content.SettingsFor
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.picture.Picture
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Table
import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.SaveRun
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.port.output.PictureSource
import com.yonatankarp.reroll.application.port.output.Presentation
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.application.port.output.SaveStore
import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.BoundTable
import com.yonatankarp.reroll.application.usecase.ListAdventuresService
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.ReadPictureService
import com.yonatankarp.reroll.application.usecase.ReplayRunService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.application.usecase.SettingsForService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.blackbox.BlackBox
import com.yonatankarp.reroll.blackbox.Command
import com.yonatankarp.reroll.blackbox.Pick
import com.yonatankarp.reroll.blackbox.PlayCommandLine
import com.yonatankarp.reroll.blackbox.Played
import com.yonatankarp.reroll.blackbox.Refusal
import com.yonatankarp.reroll.blackbox.Screen
import com.yonatankarp.reroll.bot.BotCommandLine
import com.yonatankarp.reroll.bot.BotRun
import com.yonatankarp.reroll.bot.Outcome
import com.yonatankarp.reroll.bot.RandomBot
import com.yonatankarp.reroll.bot.Report
import com.yonatankarp.reroll.bot.Tested
import com.yonatankarp.reroll.desktop.RandomSeeds
import com.yonatankarp.reroll.headless.NumberedSeeds
import com.yonatankarp.reroll.json.save.JsonSaveFormat
import com.yonatankarp.reroll.json.store.FileSaveStore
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
import com.yonatankarp.reroll.run.log.Telling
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
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Stored
import com.yonatankarp.reroll.save.run.StoredSaves
import com.yonatankarp.reroll.save.system.Kinded
import com.yonatankarp.reroll.save.system.SystemRecords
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
import com.yonatankarp.reroll.yaml.art.FilePictureSource
import com.yonatankarp.reroll.yaml.run.YamlContentSource
import kotlin.reflect.KVisibility
import com.yonatankarp.reroll.application.port.input.play.Replayed as SessionReplayed

/** The settings docs/ is generated with. Change them here, never in a generated page. */
val architectureSettings = Settings(
    layers = mapOf(
        "domain" to "Domain",
        "application" to "Application",
        "adapters" to "Adapters",
        "plugins" to "Plugins (rule systems)",
        "fixtures" to "Fixtures (test-only rule systems)",
        "app" to "Apps",
    ),
    domains = mapOf(
        "reroll-domain/kernel" to "Rule-system seam and shared vocabulary",
        "reroll-domain/story" to "Adventures and scenes",
        "reroll-domain/run" to "A run of the game",
        "reroll-application/port" to "The application's ports",
        "reroll-application/usecase" to "The use cases",
        "reroll-adapters/output/content-yaml" to "Plugins read from YAML files",
        "reroll-adapters/output/save" to "What a save stores, in no encoding",
        "reroll-adapters/output/save-json" to "Saves written as JSON files",
        "reroll-adapters/output/github-releases" to "The game's releases on GitHub, for updates",
        "reroll-adapters/output/github-store" to "The stores on GitHub: what they offer, and their tokens kept",
        "reroll-adapters/output/dnd-files" to "The D&D rule system's files and saves",
        "reroll-adapters/output/dnd-view" to "What the D&D rule system shows of its runs",
        "reroll-adapters/input/bot" to "The random bot",
        "reroll-adapters/input/blackbox" to "The black box: a case's commands played, and play with no window",
        "reroll-adapters/input/ui-compose" to "The Compose UI: the look, the frame and the screens",
        "reroll-app/installed" to "The rule systems the game is installed with: the generic line and D&D's",
        "reroll-app/headless" to "The headless harness: d6 wired, the bots' command lines, the black box, play",
        "reroll-app/desktop" to "The desktop game: the window and the UI wired",
        "reroll-plugins/dnd" to "The D&D 5.5e rule system",
        "reroll-fixtures/system-d6" to "The d6 rule system for tests",
        "reroll-fixtures/system-d6-files" to "The d6 rule system read from YAML, for tests",
        "reroll-fixtures/test-kit" to "The d6 adventures and small fakes several modules' tests share",
        "reroll-tools/importer" to "The importer, naming no rule system: its pattern flavour and its writers",
        "reroll-tools/importer-dnd" to "The importer for D&D and its command line",
        "reroll-tools/fidelity" to "The books' tools: the library headings for the text check, read-aloud copied into scenes",
        "reroll-tools/notices" to "The third-party notices the installers carry, written and checked",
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
        // What the serialization plugin writes for a @Serializable class, such as a UI route.
        Regex("""serializer\(\): KSerializer<.*>"""),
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
                Resumption::class, Telling::class,
            ),
        ),
        View(
            "playing",
            listOf(
                Table::class, Session::class, Answered::class, BoundTable::class, ContentSource::class, Opened::class,
                SeedSource::class, ListAdventures::class, ListAdventuresService::class, StartRun::class,
                StartRunService::class, Started::class, AnswerDecision::class, AnswerDecisionService::class,
                ReplayRun::class, ReplayRunService::class, SessionReplayed::class, SavedText::class, SaveFormat::class,
                Loaded::class, SaveName::class, SaveStore::class, SaveRun::class, SaveRunService::class, Saved::class,
                LoadRun::class, LoadRunService::class, Restored::class, SystemView::class, Line::class,
                ChoiceGroup::class, Sheet::class, Presentation::class, RandomSeeds::class,
            ),
        ),
        View(
            "content",
            listOf(
                ContentSource::class, ListAdventures::class, ListAdventuresService::class, AdventureCard::class,
                PicturePath::class, SettingsFor::class, SettingsForService::class, Offered::class, Table::class,
                ReadPicture::class, ReadPictureService::class, Picture::class, PictureSource::class,
                YamlContentSource::class, FilePictureSource::class,
            ),
        ),
        View(
            "saves",
            listOf(
                SaveFormat::class, SaveStore::class, Saved::class, SavedText::class, SaveFlaw::class,
                JsonSaveFormat::class, StoredSaves::class, SystemRecords::class, Kinded::class, Stored::class, Fields::class,
                FileSaveStore::class,
            ),
        ),
        View(
            "bot",
            listOf(
                RandomBot::class, Tested::class, Report::class, BotRun::class, Outcome::class, NumberedSeeds::class,
                SeedSource::class, StartRun::class, AnswerDecision::class, ReplayRun::class, SessionReplayed::class,
                Session::class, BotCommandLine::class, ListAdventures::class,
            ),
        ),
        View(
            "black box",
            listOf(
                BlackBox::class, Command::class, Pick::class, Played::class, Screen::class, Refusal::class, PlayCommandLine::class,
                StartRun::class, AnswerDecision::class, SaveRun::class, LoadRun::class, Session::class,
            ),
        ),
    ),
)
