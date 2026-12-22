package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.application.usecase.BoundTable
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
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
import com.yonatankarp.reroll.story.scene.StoryEffect

internal val STABLES = PluginId.of("stables")
internal val STABLES_AGAIN = PluginId.of("stables-again")

internal const val THE_LEDGER = "The ledger lists more hay than the stables hold."
internal const val THE_EMPTY_STALL = "One stall stands empty and swept."
internal const val THE_CRATES = "Crates hide under the straw."
internal const val THE_BRIDLE = "A bridle hangs where no horse is."

private fun secret(id: String, vararg clues: Pair<String, String>) =
    Secret(Secret.Id(slug(id)), clues.map { (scene, text) -> Clue(sceneId(scene), text) }, truth = "What is so.")

/** A way on from a scene, labelled [label], that brings about [effects] in their order. */
private fun way(label: String, vararg effects: StoryEffect<Nothing>): Choice<Nothing, HasLuck, D6Check> =
    Choice.Direct(null, label, null, effects(*effects))

private fun scene(id: String, text: String, vararg ways: Choice<Nothing, HasLuck, D6Check>) =
    Scene(sceneId(id), text, emptyList(), ways.toList())

/** The stablehand, who knows of the smuggling and of the missing horse. */
private val stablehand = Npc(
    Npc.Id(slug("stablehand")), 0, listOf(Secret.Id(slug("smuggling")), Secret.Id(slug("missing-horse"))),
    requireNotNull(ContentId.parse("d6-base:foe/ghost")),
    name = "Someone", pronouns = "they/them", motive = "To get by.",
)

/** The ledger and the loft's crates are clues of the smuggling, the empty stall and the bridle of the missing horse. */
private val stablesSecrets = listOf(
    secret("smuggling", "gate" to THE_LEDGER, "loft" to THE_CRATES),
    secret("missing-horse", "yard" to THE_EMPTY_STALL, "loft" to THE_BRIDLE),
)

/** The stables of [scenes], the gate first, with the stablehand and the two secrets. */
private fun stablesOf(vararg scenes: Scene<Nothing, HasLuck, D6Check>): Adventure<Nothing, HasLuck, D6Check, Nothing> = when (
    val result = Adventure.of<Nothing, HasLuck, D6Check, Nothing>(
        D6System.definition.outcomes, sceneId("gate"), emptyMap(), scenes.toList(), listOf(stablehand), emptyList(),
        stablesSecrets, emptyList(), emptyList(), emptyList(), Party(),
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The stables do not hold together: ${result.findings}")
}

/**
 * The stables, under d6, where each scene has one way on and each way finds a clue: reading the ledger at the gate
 * finds one of the smuggling, asking the stablehand in the yard one of the missing horse, and searching the loft's straw
 * a second of the smuggling, before the party leaves.
 */
internal val stables: Adventure<Nothing, HasLuck, D6Check, Nothing> = stablesOf(
    scene("gate", "The stable gate hangs open.", way("Read the ledger", reveal("smuggling"), goto("yard"))),
    scene("yard", "The yard is muddy and still.", way("Ask the stablehand", reveal("missing-horse"), goto("loft"))),
    scene("loft", "The loft is piled high with straw.", way("Search the straw", reveal("smuggling"), goto("out"))),
    scene("out", "You leave the stables behind."),
)

/**
 * The stables gone over again and again: the ledger at the gate can be read as often as the party likes (the first way)
 * before it walks into the yard (the second); the stablehand there tells of the missing horse and then of the smuggling
 * in one answer, a clue of each; and searching the loft's straw finds the crates and then the bridle, while setting it
 * alight ends the adventure with nothing found.
 */
internal val stablesAgain: Adventure<Nothing, HasLuck, D6Check, Nothing> = stablesOf(
    scene(
        "gate", "The stable gate hangs open.",
        way("Read the ledger", reveal("smuggling"), goto("gate")),
        way("Walk into the yard", goto("yard")),
    ),
    scene("yard", "The yard is muddy and still.", way("Ask the stablehand", reveal("missing-horse"), reveal("smuggling"), goto("loft"))),
    scene(
        "loft", "The loft is piled high with straw.",
        way("Search the straw", reveal("smuggling"), reveal("missing-horse"), goto("out")),
        way("Set the straw alight", goto("burnt")),
    ),
    scene("out", "You leave the stables behind."),
    scene("burnt", "Smoke rises over the stables."),
)

/** A shelf of the stables alone, set out under d6 and shown through [view], the chronicle unless given. */
internal fun theStablesShelf(view: SystemView<D6State, D6Frame, ChooseCost, LuckChanged> = Chronicle) =
    Shelf(STABLES to Opened.Ready(BoundTable(STABLES, Game(D6System, stables), D6Saves(), view, NOTHING_SHOWN)))

/** A shelf of the stables gone over again alone, set out under d6 and shown through the chronicle. */
internal fun theStablesAgainShelf() =
    Shelf(STABLES_AGAIN to Opened.Ready(BoundTable(STABLES_AGAIN, Game(D6System, stablesAgain), D6Saves(), Chronicle, NOTHING_SHOWN)))
