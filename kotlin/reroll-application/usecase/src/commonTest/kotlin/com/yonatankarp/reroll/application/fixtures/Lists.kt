package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.usecase.BoundTable
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Scene

/** The lists, where a knight armed rides in, then may ride home, which ends the day. */
private val lists: Adventure<Nothing, Nothing, Nothing, Nothing> = when (
    val result = Adventure.of<Nothing, Nothing, Nothing, Nothing>(
        Heraldry.definition.outcomes, sceneId("lists"), emptyMap(),
        listOf(
            Scene(sceneId("lists"), "The lists are ready.", emptyList(), listOf(Choice.Direct(null, "Ride home", null, effects(goto("home"))))),
            Scene(sceneId("home"), "The banners are furled.", emptyList(), emptyList()),
        ),
        emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), Party(),
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The lists do not hold together: ${result.findings}")
}

/** The lists set out under heraldry, cried by the herald, saved in [saves]. */
internal fun theLists(saves: KeptSaves<Arms, Bear, Asked, Nothing, Borne> = KeptSaves()) =
    BoundTable(PluginId.of("lists"), Heraldry, lists, saves, Herald, NOTHING_SHOWN)

/** A knight's day at the lists from the seed lists-1, with the heralds' mercy as [mercy] chooses, none when null. */
internal fun aDayAtTheLists(mercy: String?, table: BoundTable<*, *, *, *, *, *, *, *> = theLists()): Session =
    table.start(Seed("lists-1"), mercy?.let { mapOf(MERCY to Option.Id(it)) }.orEmpty())

/** This session answered with each of [options] in turn, each taken. */
internal fun Session.swearing(vararg options: String): Session = options.fold(this) { session, option ->
    when (val answered = session.answer(Option.Id(option))) {
        is Answered.Next -> answered.session
        is Answered.Refused -> error("Refused $option: ${answered.reason}")
    }
}
