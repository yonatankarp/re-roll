package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.party.Companion
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.scene.Variant

// What each option of the caravan's variants does, as written.
internal val CLEAR = listOf(setFlag("clear"))
internal val RAIN = listOf(setFlag("rain"), adjust("water", 1))
internal val STORM = listOf(goto("inn"), setFlag("storm"))
internal val ASLEEP = listOf(setFlag("asleep"))
internal val ALERT = listOf(setFlag("alert"))
internal val SILK = listOf(setFlag("silk"))
internal val SALT = listOf(setFlag("salt"), adjust("water", -5))
internal val SPICE = listOf(setFlag("spice"))

private fun option(weight: Int, effects: List<StoryEffect<Nothing>>) = Variant.Option(weight, Effects(effects))

private fun variantId(text: String) = Variant.Id(slug(text))

/** Clear weighs 1, rain 3 and a storm 2. */
internal fun theWeather() = Variant(variantId("weather"), listOf(option(1, CLEAR), option(3, RAIN), option(2, STORM)))

/** Asleep weighs 5 and alert 1. */
internal fun theGuard() = Variant(variantId("guard"), listOf(option(5, ASLEEP), option(1, ALERT)))

/** The night watch, which the caravan may have beside its guard: asleep weighs 5 and alert 1, as for the guard. */
internal fun theNightWatch() = Variant(variantId("watch"), listOf(option(5, ASLEEP), option(1, ALERT)))

/** Silk and salt weigh 2 each and spice 1. */
internal fun theCargo() = Variant(variantId("cargo"), listOf(option(2, SILK), option(2, SALT), option(1, SPICE)))

/** Three who might travel with the caravan, none of them the game's own companions. */
internal val MIRA_NELL_AND_PIM =
    listOf(Companion("Mira", "she/her"), Companion("Nell", "she/her"), Companion("Pim", "he/him"))

/** Four who might travel with the caravan, two of them of one name. */
internal val ANN_ANN_BO_AND_CY =
    listOf("Ann", "Ann", "Bo", "Cy").map { Companion(it, "they/them") }

private fun onTo(scene: String, label: String) =
    Choice.Direct<Nothing, Nothing>(null, label, null, Effects(listOf(goto(scene))))

private fun npc(id: String, attitude: Int) = Npc(Npc.Id(slug(id)), attitude, emptyList(), null, name = "Someone", pronouns = "they/them", motive = "To get by.")

// The caravan: it waits at the gate, which is not the first scene it lists, with two water, and sets out for the
// well, where the road ends, or stops at an inn on the way. Its world differs from run to run by the weather, the
// guard and the cargo, each with weights of its own. It names nothing of a rule system's own. With the [riders], once
// the storm has come the story may cut to riders on the road, from where the caravan rides on to the well.
internal fun caravan(
    variants: List<Variant<Nothing>> = listOf(theWeather(), theGuard(), theCargo()),
    party: Party = Party(),
    riders: Boolean = false,
): Adventure<Nothing, Nothing, Nothing, Nothing> = when (
    val result = Adventure.of<Nothing, Nothing, Nothing, Nothing>(
        Outcomes(listOf(Outcomes.Key("hit")), emptyMap()), sceneId("gate"), mapOf(ResourceId(slug("water")) to 2),
        listOf(
            Scene(sceneId("inn"), "A roadside inn.", emptyList(), listOf(onTo("well", "Move on"))),
            Scene(
                sceneId("gate"), "The caravan waits at the gate.", emptyList(),
                listOf(onTo("well", "Set out"), onTo("inn", "Stop at the inn")),
            ),
            Scene(sceneId("well"), "The well at the end of the road.", emptyList(), emptyList()),
        ) + listOf(Scene(sceneId("ambush"), "Riders on the road.", emptyList(), listOf(onTo("well", "Ride on"))))
            .filter { riders },
        listOf(npc("guide", 1), npc("cook", 0), npc("rival", -1)),
        emptyList(), emptyList(), variants,
        listOf(Beat(Beat.Id(slug("riders")), sceneId("ambush"), Condition.Flag(FlagId(slug("storm")), true), 1))
            .filter { riders },
        emptyList(), party,
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The caravan does not hold together: ${result.findings}")
}

/** What the caravan's run waits on to come to the gate. */
internal val COME_TO_THE_GATE = Stacked.Story(StoryFrame.EnterScene(sceneId("gate")))

/** What the caravan's run waits on to do what a variant's option rolled does. */
internal fun toDo(effects: List<StoryEffect<Nothing>>) = Stacked.Story(StoryFrame.ApplyEffects(Effects(effects)))

/** The player's character, as the rule system is told of it. */
internal val YOU = RunSetup.Member(ActorId.PLAYER, "You", RunSetup.Member.Role.Player)

/** A companion drawn for the [place]th place in the party, as the rule system is told of them. */
internal fun companion(place: Int, name: String) =
    RunSetup.Member(ActorId("companion-$place"), name, RunSetup.Member.Role.Companion)
