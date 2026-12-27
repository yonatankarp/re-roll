package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug

const val THE_PORCH = "The Porch"
const val THE_CELLAR = "The Cellar"
const val GOING_DOWN = "Go down to the cellar"
const val CLIMBING_UP = "Climb back up"

val GO_DOWN = Option.Id("down")
val CLIMB_UP = Option.Id("up")

private fun quiet(slug: String) = Scene.Id(requireNotNull(Slug.parse(slug)))

/**
 * A house whose rooms read as nothing: its porch and its cellar have no text, each only its title and the way to the
 * other, so going from one to the other tells nothing at all.
 */
val THE_QUIET_STOPS: Map<String, Stop> = mapOf(
    "porch" to Stop(
        "", emptyList(), listOf(ChoiceGroup(null, listOf(ChoiceGroup.Choice(GO_DOWN, GOING_DOWN, null)))),
        ways = mapOf(GO_DOWN to "cellar"), title = THE_PORCH, standsIn = quiet("porch"),
    ),
    "cellar" to Stop(
        "", emptyList(), listOf(ChoiceGroup(null, listOf(ChoiceGroup.Choice(CLIMB_UP, CLIMBING_UP, null)))),
        ways = mapOf(CLIMB_UP to "porch"), title = THE_CELLAR, standsIn = quiet("cellar"),
    ),
)

/** A walk through the quiet house, standing on its porch, the old road's party beside it. */
fun aWalkThroughTheQuietHouse(): Walk = Walk(THE_QUIET_STOPS, Seed("1"), "porch")
