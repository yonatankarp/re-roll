package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.story.state.EndReason

/**
 * What a player sees of a run, as a black-box case records it: the scene as it reads, the text of each scene entered
 * since the last answer, the decision waiting, whose it is, its prompt and its choices (id and label) in order, and
 * how the story ended, in the words the cases use.
 */
internal data class Screen(
    val scene: String?,
    val told: List<String>,
    val decision: String?,
    val actor: String?,
    val prompt: String?,
    val choices: List<Pair<String, String>>,
    val ended: String?,
)

/** What the player sees of this session. */
internal val Session.screen: Screen
    get() = Screen(
        scene, told, pending?.id, pending?.actor?.value, pending?.prompt,
        pending?.options.orEmpty().map { it.id.value to it.label }, ended?.word,
    )

private val EndReason.word: String
    get() = when (this) {
        EndReason.Ending -> "ending"
        EndReason.DeadEnd -> "deadEnd"
        EndReason.Defeat -> "defeat"
    }
