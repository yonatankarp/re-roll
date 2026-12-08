package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.usecase.BoundTable
import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Clue
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret

internal val STABLES = PluginId.of("stables")

internal const val THE_LEDGER = "The ledger lists more hay than the stables hold."
internal const val THE_EMPTY_STALL = "One stall stands empty and swept."
internal const val THE_CRATES = "Crates hide under the straw."

private fun secret(id: String, vararg clues: Pair<String, String>) =
    Secret(Secret.Id(slug(id)), clues.map { (scene, text) -> Clue(sceneId(scene), text) })

/**
 * The stables, under d6, where each scene has one way on and each way finds a clue: reading the ledger at the gate
 * finds one of the smuggling, asking the stablehand in the yard one of the missing horse, and searching the loft's straw
 * a second of the smuggling, before the party leaves.
 */
internal val stables: Adventure<Nothing, HasLuck, D6Check, Nothing> = when (
    val result = Adventure.of<Nothing, HasLuck, D6Check, Nothing>(
        D6System.definition.outcomes, sceneId("gate"), emptyMap(),
        listOf(
            Scene(
                sceneId("gate"), "The stable gate hangs open.", emptyList(),
                listOf(Choice.Direct(null, "Read the ledger", null, effects(reveal("smuggling"), goto("yard")))),
            ),
            Scene(
                sceneId("yard"), "The yard is muddy and still.", emptyList(),
                listOf(Choice.Direct(null, "Ask the stablehand", null, effects(reveal("missing-horse"), goto("loft")))),
            ),
            Scene(
                sceneId("loft"), "The loft is piled high with straw.", emptyList(),
                listOf(Choice.Direct(null, "Search the straw", null, effects(reveal("smuggling"), goto("out")))),
            ),
            Scene(sceneId("out"), "You leave the stables behind.", emptyList(), emptyList()),
        ),
        listOf(
            Npc(
                Npc.Id(slug("stablehand")), 0, listOf(Secret.Id(slug("smuggling")), Secret.Id(slug("missing-horse"))),
                requireNotNull(ContentId.parse("d6-base:foe/ghost")),
            ),
        ),
        emptyList(),
        listOf(
            secret("smuggling", "gate" to THE_LEDGER, "loft" to THE_CRATES),
            secret("missing-horse", "yard" to THE_EMPTY_STALL, "loft" to "A bridle hangs where no horse is."),
        ),
        emptyList(), emptyList(), emptyList(), Party(),
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The stables do not hold together: ${result.findings}")
}

/** A shelf of the stables alone, set out under d6 and shown through the chronicle. */
internal fun theStablesShelf() =
    Shelf(STABLES to Opened.Ready(BoundTable(STABLES, Game(D6System, stables), D6Saves(), Chronicle, NOTHING_SHOWN)))
