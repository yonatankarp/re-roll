package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.input.shown.Shop
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.nameWithoutExtension
import kotlin.io.path.readText

/**
 * What a D&D run of the goblin ambush showed at each screen D&D draws, recorded once as JSON, and the moment a Legendary
 * Action played in the unicorn's glade, a test adventure: a moment's [decision],
 * and the card, shop, step of making a hero, party, rests, choices or rolls of it. Each is read into what a session
 * shows, a field missing or of the wrong kind failing the read.
 */
class RecordedView private constructor(private val json: JsonObject) {
    /** The decision waited on: its options, whether it also takes answers typed in, which are not among them, and what it asks. */
    val decision: Decision get() = json.getValue("decision").jsonObject.let { Decision(it.strings("options").map(Option::Id), it.flag("typedAnswers"), it.string("prompt")) }

    val card: Card get() = json.getValue("card").jsonObject.let { Card(it.string("title"), it.text("icon")?.let(Card.Icon::valueOf), it.strings("lines"), it.text("footer")) }

    val shop: Shop get() = json.getValue("shop").jsonObject.let { Shop(it.string("merchant"), it.string("purse"), it.list("buy", ::ware), it.list("sell", ::ware), it.option("leave")) }

    val creation: Creation get() = creationOf(json.getValue("creation").jsonObject)

    val party: List<Sheet> get() = json.list("party", ::sheet)

    /** The fight: its turn order, the board it is fought on, the targets being picked or the area aimed, and the player's turn. */
    val combat: Combat get() = json.getValue("combat").jsonObject.let { fight ->
        Combat(
            fight.string("title"), fight.list("fighters", ::fighter), fight.objectOrNull("board")?.let(::board),
            fight.objectOrNull("picking")?.let { Combat.Picking(it.string("said"), it.optionOrNull("cast"), it.option("back")) },
            fight.objectOrNull("turn")?.let(::turn), fight.optionOrNull("endTurn"),
        )
    }

    /** What the fight's last input brought about, as the board plays it. */
    val cues: List<Cue> get() = json.list("cues", ::cue)

    /** The words the system told of what the last input brought about, in order. */
    val told: List<String> get() = json.list("lines") { it.string("text") }

    /** What the system told of what the last input brought about, each line with its kind, in order. */
    val lines: List<Line> get() = json.list("lines", ::line)

    /** The run's whole story as its journal tells it, each line with its kind. */
    val story: List<Line> get() = json.list("story", ::line)

    /** The words of the scene the story stands in. */
    val scene: String get() = json.string("scene")

    /** The title of the scene the story stands in, null where it has none. */
    val sceneTitle: String? get() = json.text("sceneTitle")

    /** The credits the run's content asks to be given. */
    val credits: List<String> get() = json.strings("credits")

    /** Whether the run takes no answer back, whatever the table allows. */
    val unforgiving: Boolean get() = json.flag("unforgiving")

    /** The adventure's card, as the shelf lists it. */
    val adventure: AdventureCard get() = json.getValue("adventure").jsonObject.let {
        AdventureCard(PluginId.of(it.string("id")), it.string("title"), it.text("blurb"), it.text("levels"), it.text("cover")?.let(PicturePath::of))
    }

    /** The rests offered apart from the choices, each as the option it is. */
    val rests: List<ChoiceGroup.Choice> get() = json.list("rests", ::choice)

    val choices: List<ChoiceGroup> get() = json.list("choices") { ChoiceGroup(it.text("title"), it.list("choices", ::choice), it["note"]?.jsonPrimitive?.content) }

    /** The rolls since the run began, a list for each input. */
    val rolls: List<List<Roll>> get() = json.getValue("rolls").jsonArray.map { step -> step.jsonArray.map { roll(it.jsonObject) } }

    /** How many inputs the run had taken when its rolls were recorded. */
    val inputs: Int get() = json.getValue("inputs").jsonPrimitive.int

    /** Which views this moment holds, by their names. */
    val holds: Set<String> get() = json.keys - "decision"

    /** A decision as recorded: its [options], whether it [takesTyped] answers besides them, and its [prompt]. */
    data class Decision(val options: List<Option.Id>, val takesTyped: Boolean, val prompt: String)

    companion object {
        private val VIEWS: Path = Path.of(requireNotNull(System.getProperty("reroll.repository"))).resolve("testing/dnd-views")

        private val FOLDER: Path = VIEWS.resolve("goblin-ambush")

        /** The moment recorded under [name] in the goblin ambush, or in the recorded [adventure], its names made long ([longer]) where [stressed]. */
        fun of(name: String, adventure: String = "goblin-ambush", stressed: Boolean = false): RecordedView =
            VIEWS.resolve(adventure).resolve("$name.json").readText().let { if (stressed) longer(it) else it }
                .let { RecordedView(Json.parseToJsonElement(it).jsonObject) }

        /** The names of every moment recorded. */
        val names: List<String> get() = FOLDER.listDirectoryEntries("*.json").map { it.nameWithoutExtension }.sorted()
    }
}

private fun creationOf(json: JsonObject) = Creation(
    steps = json.list("steps") { Creation.Step(it.string("title"), Creation.Step.Status.valueOf(it.string("status")), it.optionOrNull("answer")) },
    heading = json.string("heading"),
    intro = json.text("intro"),
    choices = json.list("choices", ::pick),
    summary = json.list("summary", ::row),
    doors = json.list("doors") { door ->
        val question = door.getValue("question").takeUnless { it is JsonNull }?.jsonObject?.let { asked ->
            Creation.Question(asked.string("prompt"), asked.list("answers") { Creation.Question.Answer(it.string("label"), it.string("summary"), it.list("choices", ::pick), it.picture()) })
        }
        Creation.Door(door.string("label"), door.string("summary"), door.optionOrNull("answer"), door.list("choices", ::pick), question, door.picture())
    },
    groups = json.list("groups") {
        Creation.Group(it.string("title"), it.text("note"), Creation.Group.Layout.valueOf(it.string("layout")), it.list("choices", ::pick), it.flag("folded"))
    },
    steppers = json.objectOrNull("steppers")?.let { steppers ->
        Creation.Steppers(
            steppers.string("title"), steppers.string("note"),
            steppers.list("rows") { Creation.Steppers.Stepper(it.string("label"), it.string("value"), it.text("note"), it.optionOrNull("minus"), it.optionOrNull("plus")) },
        )
    },
    hero = json.objectOrNull("hero")?.let {
        Creation.Hero(it.string("title"), it.string("subtitle"), it.list("numbers", ::row), it.list("abilities", ::row), it.strings("strengths"))
    },
    review = json.list("review") { Creation.Review(it.string("label"), it.string("value"), it.optionOrNull("change")) },
    next = json.objectOrNull("next")?.let { Creation.Next(it.string("label"), it.option("answer")) },
)

private fun pick(json: JsonObject) = Creation.Choice(
    json.option("option"), json.string("label"), json.text("summary"), json.text("detail"), json.flag("selected"), json.flag("recommended"),
    json.picture(),
)

private fun sheet(json: JsonObject) = json.list("summary", ::row).let { summary ->
    Sheet(
        ActorId(json.string("actor")), json.string("title"), json.text("subtitle"), summary, json.strings("tags"),
        json.list("sections") { Sheet.Section(it.string("title"), Sheet.Section.Layout.valueOf(it.string("layout")), it.text("mark"), it.list("rows", ::row)) },
        health = healthOf(summary),
    )
}

// The recordings were made before a sheet told its health apart, so it is read back off the HP figure, "9/12".
private fun healthOf(summary: List<Sheet.Row>): Sheet.Health? =
    summary.firstOrNull { it.label == "HP" }?.value?.split('/')?.let { (left, most) -> Sheet.Health(left.toInt(), most.toInt()) }

private fun row(json: JsonObject) = Sheet.Row(
    json.string("label"), json.string("value"), json.text("detail"), json.text("note"), json.flag("marked"),
    json.objectOrNull("answer")?.let { Sheet.Answer(it.option("option"), it.string("label"), it.text("hint"), it.flag("offered")) },
)

private fun ware(json: JsonObject) = Shop.Ware(json.string("name"), json.string("summary"), json.string("price"), json.text("note"), json.optionOrNull("option"))

private fun fighter(json: JsonObject) = Combat.Fighter(
    ActorId(json.string("id")), json.string("name"), Combat.Side.valueOf(json.string("side")), json.flag("acting"), json.strings("details"),
    json.objectOrNull("square")?.let(::square), json.text("picture")?.let { Likeness(PicturePath.of(it)) },
    json.strings("aimedAt").map(Option::Id), json.numberOrNull("reach"), json.objectOrNull("cover")?.let { Combat.Cover(it.string("mark"), it.string("said")) },
    json.text("whyNot"), json.number("chosen"),
    json.field("health").takeUnless { it is JsonNull }?.jsonPrimitive?.float,
    json.list("conditions") { Combat.Condition(it.string("mark"), it.string("said")) },
    json.objectOrNull("kind")?.let { Combat.Fighter.Kind(it.string("name"), PicturePath.of(it.string("picture"))) },
    // Whether a fighter is dying was recorded only from U9d-3.
    json["dying"]?.jsonPrimitive?.boolean ?: false,
)

private fun turn(json: JsonObject) = Combat.Turn(
    json.list("marks") { Combat.Turn.Mark(it.string("said"), it.flag("spent")) },
    json.objectOrNull("movement")?.let { Combat.Turn.Movement(it.field("share").jsonPrimitive.float, it.string("said")) },
)

private fun cue(json: JsonObject): Cue = when (val kind = json.string("kind")) {
    "Rolled" -> Cue.Rolled(
        ActorId(json.string("by")), json.text("at")?.let(::ActorId),
        json.getValue("roll").jsonObject.let { roll ->
            val kept = roll.getValue("kept").jsonObject
            Roll(
                roll.string("actor"), roll.string("label"), roll.string("math"), Roll.Outcome.valueOf(roll.string("outcome")),
                Roll.Kept(kept.number("sides"), kept.number("face")), foe = roll.flag("foe"), mine = roll.flag("mine"),
            )
        },
        attack = json["attack"]?.takeUnless { it is JsonNull }?.jsonObject?.let { Cue.Rolled.Attack(it.string("with"), Cue.Rolled.Attack.Style.valueOf(it.string("style"))) },
    )
    // A blow's critical and the health it leaves were recorded only from the cues that came after U9d.
    "Hurt" -> Cue.Hurt(
        ActorId(json.string("fighter")), json.number("amount"), json.string("said"),
        json["critical"]?.jsonPrimitive?.boolean ?: false, json["health"]?.jsonPrimitive?.float,
        // An attack's dice for its blow, a cast's words and a step's route were recorded only from U9d-3.
        json["dice"]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content,
    )
    "Gained" -> Cue.Gained(ActorId(json.string("fighter")), json.string("condition"), json.string("said"))
    "Healed" -> Cue.Healed(ActorId(json.string("fighter")), json.number("amount"), json.string("said"), json.field("health").takeUnless { it is JsonNull }?.jsonPrimitive?.float)
    "Resisted" -> Cue.Resisted(ActorId(json.string("fighter")), json.string("what"), json.string("said"))
    "Rose" -> Cue.Rose(ActorId(json.string("fighter")), json.string("said"), json.field("health").takeUnless { it is JsonNull }?.jsonPrimitive?.float)
    "Lost" -> Cue.Lost(ActorId(json.string("fighter")), json.string("said"))
    "Down" -> Cue.Down(ActorId(json.string("fighter")), json.string("said"))
    "Began" -> Cue.Began(json.text("surprised")?.let(Cue.Surprised::valueOf))
    "Ended" -> Cue.Ended(Cue.Outcome.valueOf(json.string("outcome")))
    "Turned" -> Cue.Turned(ActorId(json.string("fighter")))
    "Moved" -> Cue.Moved(ActorId(json.string("fighter")), square(json.getValue("to").jsonObject), json["route"]?.jsonArray?.map { square(it.jsonObject) }.orEmpty())
    "Cast" -> Cue.Cast(ActorId(json.string("fighter")), json["said"]?.jsonPrimitive?.content)
    "Legendary" -> Cue.Legendary(ActorId(json.string("fighter")), json.string("action"), json.string("said"))
    else -> error("No cue of the kind $kind")
}

private fun spot(json: JsonObject) = Combat.Board.Spot(
    square(json.getValue("square").jsonObject), json.strings("answers").map(Option::Id), json.string("said"), json.text("cost"), json.list("route", ::square),
    json.list("area", ::square).toSet(),
    // The share of the turn's movement a walk spends was recorded only from U9b-5, and only for the walks it records.
    json["spends"]?.jsonPrimitive?.float,
)

private fun board(json: JsonObject) = Combat.Board(
    json.number("columns"), json.number("rows"),
    json.objectOrNull("map")?.let { map ->
        val crop = map.getValue("crop").jsonObject
        Combat.Board.BattleMap(PicturePath.of(map.string("picture")), Combat.Board.BattleMap.Crop(crop.number("x"), crop.number("y"), crop.number("width"), crop.number("height")))
    },
    json.list("walls", ::square).toSet(),
    json.list("ground") { Combat.Board.Ground(square(it.getValue("square").jsonObject), Combat.Board.Ground.Kind.valueOf(it.string("kind"))) },
    json.list("risky", ::square).toSet(),
    json.list("spots", ::spot),
    // Recorded since U9d-4; an older recording has none, and a fight with no fog writes null.
    json["fog"]?.takeUnless { it is JsonNull }?.jsonObject?.let { Combat.Board.Fog(it.list("revealed", ::square).toSet(), it.list("seen", ::square).toSet()) },
)

private fun square(json: JsonObject) = Combat.Square(json.number("x"), json.number("y"))

private fun line(json: JsonObject) = Line(Line.Kind.valueOf(json.string("kind")), json.string("text"))

// A fight row's figures and odds, its group's note and each figure are written only where there are some.
private fun choice(json: JsonObject) = ChoiceGroup.Choice(
    json.option("option"), json.string("label"), json.text("detail"), json["figures"]?.jsonObject?.let(::figures),
    json["band"]?.jsonPrimitive?.content?.let(ChoiceGroup.Choice.Band::valueOf),
)

private fun figures(json: JsonObject) = ChoiceGroup.Choice.Figures(
    json.string("name"), json["reach"]?.jsonPrimitive?.content, json["odds"]?.jsonObject?.let(::odds), json["effect"]?.jsonPrimitive?.content,
    json["aim"]?.jsonPrimitive?.content,
)

private fun odds(json: JsonObject): ChoiceGroup.Choice.Odds =
    json["bonus"]?.jsonPrimitive?.int?.let(ChoiceGroup.Choice.Odds::Bonus) ?: ChoiceGroup.Choice.Odds.Save(json.number("dc"), json.string("ability"))

private fun roll(json: JsonObject) = Roll(json.string("actor"), json.string("label"), json.string("math"), Roll.Outcome.valueOf(json.string("outcome")))

// A field the recording always writes, null where it had none, so a field left out fails the read.
private fun JsonObject.field(name: String): JsonElement = requireNotNull(this[name]) { "No $name in $this" }

private fun JsonObject.text(name: String): String? = field(name).takeUnless { it is JsonNull }?.jsonPrimitive?.content

// A tile's picture, the one field a recording writes only where there is one.
private fun JsonObject.picture(): Icon? = this["icon"]?.jsonPrimitive?.content?.let(Icon::valueOf)

private fun JsonObject.string(name: String): String = requireNotNull(text(name)) { "No $name in $this" }

private fun JsonObject.number(name: String): Int = field(name).jsonPrimitive.int

private fun JsonObject.numberOrNull(name: String): Int? = field(name).takeUnless { it is JsonNull }?.jsonPrimitive?.int

private fun JsonObject.flag(name: String): Boolean = field(name).jsonPrimitive.boolean

private fun JsonObject.option(name: String): Option.Id = Option.Id(string(name))

private fun JsonObject.optionOrNull(name: String): Option.Id? = text(name)?.let(Option::Id)

private fun JsonObject.objectOrNull(name: String): JsonObject? = field(name).takeUnless { it is JsonNull }?.jsonObject

private fun JsonObject.strings(name: String): List<String> = field(name).jsonArray.map { it.jsonPrimitive.content }

private fun <T> JsonObject.list(name: String, read: (JsonObject) -> T): List<T> = field(name).jsonArray.map { read(it.jsonObject) }
