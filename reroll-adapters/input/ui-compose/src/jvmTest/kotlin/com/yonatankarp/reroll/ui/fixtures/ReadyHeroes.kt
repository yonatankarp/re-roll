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

/**
 * The class's part of making a hero, as the goblin ambush recorded it, its first class card pictured by [card] and the
 * hero by [hero], each where given.
 */
fun theClassStepPictured(card: PicturePath? = null, hero: PicturePath? = null): Creation {
    val recorded = RecordedView.of("creation-class").creation
    val groups = recorded.groups.mapIndexed { at, group ->
        val choices = if (at == 0) listOf(group.choices[0].copy(picture = card)) + group.choices.drop(1) else group.choices
        Creation.Group(group.title, group.note, group.layout, choices, group.folded)
    }
    val made = recorded.hero?.let { Creation.Hero(it.title, it.subtitle, it.numbers, it.abilities, it.strengths, hero) }
    return Creation(
        recorded.steps, recorded.heading, recorded.intro, recorded.choices, recorded.summary, recorded.doors, groups,
        recorded.steppers, made, recorded.review, recorded.next, recorded.name,
    )
}

/** The class's part of making a hero, as the goblin ambush recorded it, every class card pictured by [card]. */
fun theClassStepAllPictured(card: PicturePath): Creation {
    val recorded = RecordedView.of("creation-class").creation
    val groups = recorded.groups.map { group -> Creation.Group(group.title, group.note, group.layout, group.choices.map { it.copy(picture = card) }, group.folded) }
    return Creation(
        recorded.steps, recorded.heading, recorded.intro, recorded.choices, recorded.summary, recorded.doors, groups,
        recorded.steppers, recorded.hero, recorded.review, recorded.next, recorded.name,
    )
}
