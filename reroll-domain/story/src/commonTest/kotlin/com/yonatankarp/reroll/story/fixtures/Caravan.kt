package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.Risk
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.EncounterOutcomes
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.scene.Variant

/** A foe of the base rules, as content names it. */
internal fun foe(name: String): ContentId = requireNotNull(ContentId.parse("d6-base:foe/$name"))

internal fun lure(vararg names: String) = system(Lure(names.map(::foe)))

// What each option of the caravan's variants does, as written.
internal val CLEAR = listOf(setFlag("clear"))
internal val RAIN = listOf(setFlag("rain"), adjustResource("water", 1))
internal val STORM = listOf(goto("inn"), setFlag("storm"))
internal val ASLEEP = listOf(setFlag("asleep"))
internal val ALERT = listOf(lure("sentry"), setFlag("alert"))
internal val SILK = listOf(setFlag("silk"))
internal val SALT = listOf(setFlag("salt"), adjustResource("water", -5))
internal val SPICE = listOf(lure("rat"), setFlag("spice"))

private fun option(weight: Int, effects: List<StoryEffect<Lure>>) = Variant.Option(weight, Effects(effects))

/** Clear weighs 1, rain 3 and a storm 2: neither sorted nor the same read backwards. */
internal fun theWeather() = Variant(variantId("weather"), listOf(option(1, CLEAR), option(3, RAIN), option(2, STORM)))

/** Asleep weighs 5 and alert 1. */
internal fun theGuard() = Variant(variantId("guard"), listOf(option(5, ASLEEP), option(1, ALERT)))

/** Silk and salt weigh 2 each and spice 1. */
internal fun theCargo() = Variant(variantId("cargo"), listOf(option(2, SILK), option(2, SALT), option(1, SPICE)))

private fun stop(id: String, text: String, vararg choices: Choice<Lure, Nothing, D6Check>) =
    Scene(sceneId(id), text, emptyList(), choices.toList())

private fun fight(
    id: String,
    foes: List<String>,
    onVictory: List<StoryEffect<Lure>>? = null,
    onDefeat: List<StoryEffect<Lure>>? = null,
    onFlee: List<StoryEffect<Lure>>? = null,
) = EncounterOutcomes(
    D6Encounter(Encounter.Id(id), foes.map(::foe)),
    onVictory?.let { Effects(it) },
    onDefeat?.let { Effects(it) },
    onFlee?.let { Effects(it) },
)

// The caravan. It starts at the gate, which is not the first scene it lists, and its last scene is not its ending.
// Its world differs from run to run in three ways, the weather, the guard and the cargo, each with weights of its
// own, and a storm writes its goto first.
// It names the rule system's content everywhere an adventure can: each encounter its foes, the bandits two and one of
// them again in the ambush; a clock's thresholds, a variant's options and the ends of an encounter through the
// system's own effect, the ambush at each of its three ends; three of its four people, the porter being one more of
// what the guide is; and the choices of its scenes, a check's results among them, one of which lures three foes at
// once, the hawk twice. In each of those places a foe is named twice, and nowhere are they named in sorted order.
// Two things in it are said twice over, word for word: the wolves lure the same pup when they are beaten and when
// they are fled, and the inn lists the one way on twice.
private val moveOn = choice(lure("cat"), goto("pass"), label = "Move on")

internal fun caravan(
    variants: List<Variant<Lure>> = listOf(theWeather(), theGuard(), theCargo()),
    party: Party = Party(),
): Adventure<Lure, Nothing, D6Check, D6Encounter> = built(
    Adventure.of(
        D6, sceneId("gate"), mapOf(resourceId("water") to 2),
        listOf(
            stop("inn", "A roadside inn.", moveOn, moveOn),
            stop(
                "gate", "The caravan waits at the gate.",
                choice(lure("mule"), goto("pass"), label = "Set out"),
                choice(lure("jackal"), setFlag("baited"), id = "bait", label = "Bait the trail"),
                Choice.Check(
                    null, "Read the sky", null, D6Check(Risk.Low),
                    mapOf(
                        Outcomes.Name("miss") to effects(lure("vulture")),
                        Outcomes.Name("notMiss") to effects(setFlag("read"), lure("hawk", "jackal", "hawk")),
                    ),
                ),
            ),
            stop("well", "The well at the end of the road."),
            stop(
                "pass", "A narrow pass.",
                choice(start("bandits"), goto("well"), label = "Fight through"),
                choice(lure("hound"), goto("well"), label = "Whistle"),
            ),
        ),
        listOf(
            Npc(npcId("guide"), 1, emptyList(), foe("guide"), name = "Someone", pronouns = "they/them", motive = "To get by."),
            Npc(npcId("cook"), 0, emptyList(), null, name = "Someone", pronouns = "they/them", motive = "To get by."),
            Npc(npcId("porter"), 0, emptyList(), foe("guide"), name = "Someone", pronouns = "they/them", motive = "To get by."),
            Npc(npcId("rival"), -1, emptyList(), foe("rival"), name = "Someone", pronouns = "they/them", motive = "To get by."),
        ),
        listOf(
            faction(
                "clan",
                Clock(
                    clockId("alarm"), 2,
                    listOf(
                        Clock.Threshold(1, effects(lure("scout"))),
                        Clock.Threshold(2, effects(setFlag("hunted"), lure("chief"))),
                    ),
                    label = "A count",
                ),
            ),
        ),
        emptyList(), variants, emptyList(),
        listOf(
            fight(
                "bandits", listOf("bandit", "chief"),
                onVictory = listOf(lure("crow")), onFlee = listOf(lure("hound"), goto("inn")),
            ),
            fight("wolves", listOf("wolf"), onVictory = listOf(lure("pup")), onFlee = listOf(lure("pup"))),
            fight(
                "ambush", listOf("bandit"),
                onVictory = listOf(lure("raven"), setFlag("safe")),
                onDefeat = listOf(lure("vulture")),
                onFlee = listOf(lure("fox"), lure("scout")),
            ),
        ),
        party,
    ),
)

/** The dice a run started from [seed] rolls for its world. */
internal fun worldDice(seed: String) = SeededDice(RngState.fromSeed("$seed:world"))
