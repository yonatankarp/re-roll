package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Creation

/** The ways in as the goblin ambush recorded them, the first ready hero pictured by [portrait]. */
fun theWaysInWithAPortrait(portrait: PicturePath): Creation {
    val recorded = RecordedView.of("creation-ways-in").creation
    val readyHeroes = recorded.doors[0].let { door ->
        Creation.Door(door.label, door.summary, door.answer, listOf(door.choices[0].copy(picture = portrait)) + door.choices.drop(1), door.question, door.icon)
    }
    return Creation(
        recorded.steps, recorded.heading, recorded.intro, recorded.choices, recorded.summary, listOf(readyHeroes) + recorded.doors.drop(1),
        recorded.groups, recorded.steppers, recorded.hero, recorded.review, recorded.next, recorded.name,
    )
}
