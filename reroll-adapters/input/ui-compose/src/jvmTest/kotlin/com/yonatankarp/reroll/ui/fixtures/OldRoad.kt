package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Lead
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.state.EndReason

/** The old road's painting of the road through the pines. */
val ROAD_PAINTED = PicturePath.of("plugins/adventures/goblin-ambush/assets/road.webp")

/** The old road's painting of the road made safe. */
val SAFE_ROAD_PAINTED = PicturePath.of("plugins/adventures/goblin-ambush/assets/safe-road.webp")

val UP_THE_HILL = Option.Id("hills")
val TURN_HOME = Option.Id("home")
val LOOSE_AN_ARROW = Option.Id("shortbow")
val SWING_THE_BLADE = Option.Id("scimitar")
val DUCK_INTO_THE_DITCH = Option.Id("ditch")
val RUN_FOR_IT = Option.Id("flee")
val STAND_FIRM = Option.Id("stand")
val SHORT_REST = Option.Id("rest:short")
val LONG_REST = Option.Id("rest:long")

const val THE_ROAD_TITLE = "The Old Road"
const val THE_AMBUSH_TITLE = "Ambush"
const val THE_ROAD_READS = "The old road climbs east between the pines. Somewhere ahead a crow calls twice, and then " +
    "the wood goes still in the way woods do when something in them is listening."
const val THE_AMBUSH_READS = "Goblins spill from the rocks on either side of the path."
const val A_GOBLIN_STRIKES = "A goblin's blade bites your arm for 3 damage."
const val THE_HOLLOW_READS = "The ditch runs into a hollow with no way out but the way you came, and that is shut."
const val HOME_READS = "You turn for home, and the road is left to whatever waits on it."
const val THE_SAFE_ROAD_READS = "The last goblin flees into the trees. The road is quiet again."
const val YOU_FALL_READS = "The blade finds you, and the road goes dark."
const val THE_PARTY_FALLS_READS = "Your friends fall around you, one by one, until no one stands."
const val HELD_FAST = "You are held fast and cannot run"
const val TO_THE_FIGHT = "Attack"
const val TO_THE_SIDE = "Act"
const val TURNING_HOME = "Turn back home"
const val SHORTBOW_DETAIL = "+4 to hit, 1d6 + 2"
const val A_SHORT_REST = "Short rest (1 hour)"
const val A_LONG_REST = "Long rest (wait 3 hours, then 8)"
const val SPEND_HIT_DICE = "Spend Hit Dice to heal"
const val RESTORE_EVERYTHING = "Restore HP, Hit Dice and spell slots"
const val THE_BRAND = "The dead horses wear the village's brand."
const val THE_FEATHERS = "The goblins' arrows are fletched with the village's goose feathers."

/** The clue found on the road as the run starts. */
val THE_BRAND_FOUND = Lead.Clue(THE_BRAND, 0)

/** The clue found in the fight, at the first answer. */
val THE_FEATHERS_FOUND = Lead.Clue(THE_FEATHERS, 1)

/** The player's hero on the old road: a fighter, hurt, poisoned. */
val ASH = Sheet(
    ActorId.PLAYER, "Ash", "Human fighter, level 1",
    listOf(Sheet.Row("HP", "9/12"), Sheet.Row("AC", "16")), listOf("Poisoned"), health = Sheet.Health(9, 12),
)

/** A friend walking the old road beside the hero. */
val WREN = Sheet(ActorId("wren"), "Wren", null, listOf(Sheet.Row("HP", "7/7")), emptyList(), health = Sheet.Health(7, 7))

/**
 * A place on the old road, as a session standing there shows it: its scene's text ([scene]), what was told coming
 * there ([lines]), its [choices] under their headings and those that end the adventure early ([endsEarly]), the [rests]
 * offered apart from them, where each choice or rest leads ([ways]) and the words of each it refuses ([refusals]); or, once the story is over, how it ended
 * ([ended]), the ending's title ([ending]) and whether the hero died ([playerDied]). Its painting is [picture], its
 * scene's title [title], the [leads] found by the time it is reached, the [ambience] heard there and the recorded
 * [reading] of its scene, if one was made, the [rolled] dice the way there made, none unless said, the [combat] going on
 * there, if it draws its own, and the [cues] the way there played, none unless said. What the decision waited on there
 * asks is its [prompt], the scene's text unless said, as a scene's own decision asks. The scene it stands in is
 * [standsIn], none unless said.
 */
data class Stop(
    val scene: String,
    val lines: List<Line>,
    val choices: List<ChoiceGroup> = emptyList(),
    val endsEarly: Set<Option.Id> = emptySet(),
    val rests: List<ChoiceGroup.Choice> = emptyList(),
    val ways: Map<Option.Id, String> = emptyMap(),
    val refusals: Map<Option.Id, String> = emptyMap(),
    val ended: EndReason? = null,
    val ending: String? = null,
    val playerDied: Boolean = false,
    val picture: PicturePath? = null,
    val title: String? = null,
    val leads: List<Lead> = emptyList(),
    val ambience: Ambience = Ambience.None,
    val reading: SoundPath? = null,
    val rolled: List<Roll> = emptyList(),
    val combat: Combat? = null,
    val cues: List<Cue> = emptyList(),
    val prompt: String? = null,
    val standsIn: Scene.Id? = null,
)

private fun scene(text: String) = Line(Line.Kind.Scene, text)

private fun told(text: String) = Line(Line.Kind.Event, text)

/**
 * The old road, by name: it starts on the road, painted, where the village's brand is found on the dead horses, and
 * where the hill path leads to a fight and turning home ends the adventure early; there the party may take a short or
 * a long rest, each leaving it on the road. The fight, which has no painting of
 * its own, offers two attacks and two things to do; an arrow wins it, the blade gets the hero killed, the ditch comes
 * to a dead end, standing firm sees the friends fall while the hero lives, and running is refused. In the fight the
 * goblins' arrows are found to be fletched with the village's feathers, a lead of its own.
 */
val THE_ROAD_STOPS: Map<String, Stop> = mapOf(
    "road" to Stop(
        THE_ROAD_READS, listOf(scene(THE_ROAD_READS)),
        listOf(
            ChoiceGroup(
                null,
                listOf(
                    ChoiceGroup.Choice(UP_THE_HILL, "Take the hill path", null),
                    ChoiceGroup.Choice(TURN_HOME, TURNING_HOME, null),
                ),
            ),
        ),
        endsEarly = setOf(TURN_HOME),
        rests = listOf(ChoiceGroup.Choice(SHORT_REST, A_SHORT_REST, SPEND_HIT_DICE), ChoiceGroup.Choice(LONG_REST, A_LONG_REST, RESTORE_EVERYTHING)),
        ways = mapOf(UP_THE_HILL to "fight", TURN_HOME to "home", SHORT_REST to "road", LONG_REST to "road"),
        picture = ROAD_PAINTED,
        title = THE_ROAD_TITLE,
        leads = listOf(Lead(listOf(THE_BRAND_FOUND))),
    ),
    "fight" to Stop(
        THE_AMBUSH_READS, listOf(scene(THE_AMBUSH_READS), told(A_GOBLIN_STRIKES)),
        listOf(
            ChoiceGroup(
                TO_THE_FIGHT,
                listOf(
                    ChoiceGroup.Choice(LOOSE_AN_ARROW, "Shortbow", SHORTBOW_DETAIL),
                    ChoiceGroup.Choice(SWING_THE_BLADE, "Scimitar", null),
                ),
            ),
            ChoiceGroup(
                TO_THE_SIDE,
                listOf(
                    ChoiceGroup.Choice(DUCK_INTO_THE_DITCH, "Duck into the ditch", null),
                    ChoiceGroup.Choice(STAND_FIRM, "Stand firm", null),
                    ChoiceGroup.Choice(RUN_FOR_IT, "Run for it", null),
                ),
            ),
        ),
        ways = mapOf(LOOSE_AN_ARROW to "safe-road", SWING_THE_BLADE to "fallen", DUCK_INTO_THE_DITCH to "hollow", STAND_FIRM to "overrun"),
        refusals = mapOf(RUN_FOR_IT to HELD_FAST),
        title = THE_AMBUSH_TITLE,
        leads = listOf(Lead(listOf(THE_FEATHERS_FOUND)), Lead(listOf(THE_BRAND_FOUND))),
    ),
    "home" to Stop(HOME_READS, listOf(scene(HOME_READS)), ended = EndReason.Ending, ending = "Home Again"),
    "safe-road" to Stop(
        THE_SAFE_ROAD_READS, listOf(scene(THE_SAFE_ROAD_READS)),
        ended = EndReason.Ending, ending = "The Road Is Safe", picture = SAFE_ROAD_PAINTED, title = "The Road Is Safe",
    ),
    "fallen" to Stop(YOU_FALL_READS, listOf(scene(YOU_FALL_READS)), ended = EndReason.Defeat, playerDied = true),
    "overrun" to Stop(THE_PARTY_FALLS_READS, listOf(scene(THE_PARTY_FALLS_READS)), ended = EndReason.Defeat),
    "hollow" to Stop(THE_HOLLOW_READS, listOf(scene(THE_HOLLOW_READS)), ended = EndReason.DeadEnd),
)
