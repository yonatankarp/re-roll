// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.json.fixtures

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.output.Presentation
import com.yonatankarp.reroll.application.usecase.BoundTable
import com.yonatankarp.reroll.json.save.JsonSaveFormat
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.EncounterOutcomes
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.story.scene.StoryEffect

/** The adventure the bout's tests play, by its id. */
internal val THE_RING: PluginId = PluginId.of("the-ring")

/** The bout's runs written as JSON. */
internal val boutSaves = JsonSaveFormat(BoutRecords)

internal fun sceneId(text: String) = Scene.Id(requireNotNull(Slug.parse(text)))

/**
 * At the gate the player steps into the ring, catching their breath, and the bout is fought before they come to the
 * ropes, where it ends; or they walk away to the street, where it ends too.
 */
private val theRing: Adventure<Breathe, Nothing, Nothing, Ring> = when (
    val result = Adventure.of<Breathe, Nothing, Nothing, Ring>(
        Bout.definition.outcomes, sceneId("gate"), emptyMap(),
        listOf(
            Scene(
                sceneId("gate"), "The crowd roars beyond the ropes.", emptyList(),
                listOf(
                    Choice.Direct(
                        null, "Step into the ring", null,
                        Effects(
                            listOf(
                                StoryEffect.System(Breathe(1)),
                                StoryEffect.StartEncounter(Encounter.Id("ring")),
                                StoryEffect.Goto(sceneId("ropes")),
                            ),
                        ),
                    ),
                    Choice.Direct(null, "Walk away", null, Effects(listOf(StoryEffect.Goto(sceneId("street"))))),
                ),
            ),
            Scene(sceneId("ropes"), "You lean on the ropes, breathing hard.", emptyList(), emptyList()),
            Scene(sceneId("street"), "The street is quiet.", emptyList(), emptyList()),
        ),
        emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
        listOf(EncounterOutcomes(Ring(Encounter.Id("ring")), null, null, null)),
        Party(),
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The ring does not hold together: ${result.findings}")
}

/** The table the ring is set out at, its runs saved as JSON. */
internal val ringTable = BoundTable(THE_RING, Game(Bout, theRing), boutSaves, BoutUnseen, Presentation(emptyMap(), emptyMap()))

/** A run of the ring from [seed], each of [answers] given in turn. */
internal fun aBout(seed: String, vararg answers: String): Session =
    answers.fold(ringTable.start(Seed(seed), emptyMap())) { session, answer -> session.answered(answer) }

/** The session [answer] carries this one on to. */
internal fun Session.answered(answer: String): Session = when (val answered = answer(Option.Id(answer))) {
    is Answered.Next -> answered.session
    is Answered.Refused -> error("The answer $answer was refused: ${answered.reason.said}")
}
