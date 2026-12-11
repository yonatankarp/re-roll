package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.story.state.EndReason

/** The scene named [name]. */
internal fun scene(name: String): Scene.Id = requireNotNull(sceneOrNone(name))

/** The scene named [name], or none for a place that is no scene, as where a story stands before it enters any. */
internal fun sceneOrNone(name: String): Scene.Id? = Slug.parse(name)?.let { Scene.Id(it) }

/** A place on a trail that is no scene: a story standing there has entered none. */
internal const val BEFORE_ANY_SCENE = "before any scene"

/** A place on a trail: a fork whose ways each lead on to a place, or where the story ends. */
internal sealed interface Place {
    /**
     * A fork offering each of its [ways], an option's id and the place it leads to, in the order offered; of them, the
     * [rests] are rests the party could take there and the [actions] what a sheet lets the player do between choices.
     */
    data class Fork(
        val ways: List<Pair<String, String>>,
        val rests: Set<String> = emptySet(),
        val actions: Set<String> = emptySet(),
    ) : Place

    /** The story ends here for [reason]. */
    data class End(val reason: EndReason) : Place
}

/** A made-up adventure walked from its first place: each place by the scene's name, in the order the adventure lists them. */
internal data class Trail(val places: List<Pair<String, Place>>) {
    val start: String get() = places.first().first

    fun at(name: String): Place = places.first { it.first == name }.second
}

/**
 * A line of forks, one of each of [sizes] options, whose every option leads to the next fork, and after the last to
 * the end. The options of the fork at `fork-1` are `1a`, `1b` and on.
 */
internal fun aLineOfForks(vararg sizes: Int): Trail = Trail(
    sizes.mapIndexed { at, size ->
        val next = if (at + 1 < sizes.size) "fork-${at + 2}" else "end"
        "fork-${at + 1}" to Place.Fork(List(size) { "${at + 1}${'a' + it}" to next })
    } + ("end" to Place.End(EndReason.Ending)),
)

/** [this] trail with the ways of every fork offered in the reverse order. */
internal fun Trail.reversed(): Trail = Trail(
    places.map { (name, place) ->
        name to when (place) {
            is Place.Fork -> Place.Fork(place.ways.reversed())
            is Place.End -> place
        }
    },
)

/** [this] trail with the first way of every fork offered last. */
internal fun Trail.rotated(): Trail = Trail(
    places.map { (name, place) ->
        name to when (place) {
            is Place.Fork -> Place.Fork(place.ways.drop(1) + place.ways.take(1))
            is Place.End -> place
        }
    },
)

/** A trail that ends at once: its first place is where the story ends for [reason]. */
internal fun anEndAtOnce(reason: EndReason = EndReason.Ending): Trail = Trail(listOf("gate" to Place.End(reason)))

/** A trail of one fork, `loop`, whose only way leads back to it. */
internal fun aLoop(): Trail = Trail(listOf("loop" to Place.Fork(listOf("again" to "loop"))))

/** A crossroads whose one way leads to [reason] in the scene `beyond`, listed before an `unseen` scene no way reaches. */
internal fun aCrossroadsTo(reason: EndReason): Trail = Trail(
    listOf(
        "crossroads" to Place.Fork(listOf("go" to "beyond")),
        "unseen" to Place.End(EndReason.Ending),
        "beyond" to Place.End(reason),
    ),
)
