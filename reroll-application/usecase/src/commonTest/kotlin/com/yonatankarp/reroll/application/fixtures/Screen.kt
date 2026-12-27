package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.story.state.EndReason

/**
 * What a player sees of a session: the scene as it reads, what was told since the last answer, the decision waiting
 * with whose it is, its prompt and its choices in order, and how the story ended.
 */
internal data class Screen(
    val scene: String?,
    val told: List<String>,
    val decision: String?,
    val actor: ActorId?,
    val prompt: String?,
    val choices: List<Option>,
    val ended: EndReason?,
)

internal val Session.screen: Screen
    get() = Screen(scene, told, pending?.id, pending?.actor, pending?.prompt, pending?.options.orEmpty(), ended)

/** A choice on screen: its id and its label. */
internal fun choice(id: String, label: String) = Option(Option.Id(id), label)

/** What the player sees where the story waits on a choice of its scene, which reads as [scene]. */
internal fun aSceneScreen(id: String, scene: String, told: List<String>, vararg choices: Option) =
    Screen(scene, told, "scene:$id", ActorId.PLAYER, scene, choices.toList(), null)

/** What the player sees once the story has ended, [reason], in the scene that reads as [scene]. */
internal fun anEndScreen(scene: String, reason: EndReason, told: List<String> = listOf(scene)) =
    Screen(scene, told, null, null, null, emptyList(), reason)

/** What the player sees where d6 asks the cost of winning through against [foe] on the road. */
internal fun aCostScreen(foe: String) = Screen(
    ROAD, emptyList(), "d6:cost:roadside:$foe", ActorId.PLAYER, COST,
    listOf(choice("spendLuck", "Spend your luck"), choice("takeTime", "Take your time")), null,
)

/** A line telling of a scene that reads as [text]. */
internal fun scene(text: String) = Line(Line.Kind.Scene, text)

/** A line of what happened, in the rule system's words, [text]. */
internal fun said(text: String) = Line(Line.Kind.Event, text)
