package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.input.shown.Shop

// What a session shows, laid out as the recorded views lay it out: each field under its recorded name, every closed
// set by its name, an answer by its option's id, a value left out as null. So a recorded view and a live session's
// compare field by field. A tile's picture is the one field kept only where there is one, as the recorded views keep it.

internal fun Card?.recorded(): Any? = this?.let { mapOf("title" to title, "icon" to icon?.name, "lines" to lines, "footer" to footer) }

internal fun Shop?.recorded(): Any? = this?.let {
    mapOf("merchant" to merchant, "purse" to purse, "buy" to buy.map { it.recorded() }, "sell" to sell.map { it.recorded() }, "leave" to leave.value)
}

private fun Shop.Ware.recorded() = mapOf("name" to name, "summary" to summary, "price" to price, "note" to note, "option" to option?.value)

internal fun List<Sheet>.recorded(): Any? = map { sheet ->
    mapOf(
        "actor" to sheet.actor.value, "title" to sheet.title, "subtitle" to sheet.subtitle,
        "summary" to sheet.summary.map { it.recorded() }, "tags" to sheet.tags,
        "sections" to sheet.sections.map { it.recorded() },
    )
}

internal fun Sheet.Section.recorded(): Any? =
    mapOf("title" to title, "layout" to layout.name, "mark" to mark, "rows" to rows.map { it.recorded() })

// A spell row's answer that casts it between a scene's choices is set aside: the recordings never offer one
// (dnd-slices.md, #312 D43a; differences.json, cast-between-fights).
private fun Sheet.Row.recorded() = mapOf(
    "label" to label, "value" to value, "detail" to detail, "note" to note, "marked" to marked,
    "answer" to answer?.takeUnless { it.option.value.isCastBetweenFights() }?.let { mapOf("option" to it.option.value, "label" to it.label, "hint" to it.hint, "offered" to it.offered) },
)

// A group's note and a choice's figures and odds are kept only where there are some, and a figure only where it has a value.
internal fun List<ChoiceGroup>.recordedGroups(): Any? = map { group ->
    mapOf("title" to group.title) + listOfNotNull(group.note?.let { "note" to it }) +
        mapOf("choices" to group.choices.map { choice -> mapOf("option" to choice.option.value, "label" to choice.label, "detail" to choice.detail) + listOfNotNull(choice.figures?.let { "figures" to it.recorded() }, choice.band?.let { "band" to it.name }) })
}

private fun ChoiceGroup.Choice.Figures.recorded(): Map<String, Any> = listOfNotNull(
    "name" to name, reach?.let { "reach" to it }, odds?.let { "odds" to it.recorded() }, effect?.let { "effect" to it }, aim?.let { "aim" to it },
).toMap()

private fun ChoiceGroup.Choice.Odds.recorded(): Map<String, Any> = when (this) {
    is ChoiceGroup.Choice.Odds.Bonus -> mapOf("bonus" to value)
    is ChoiceGroup.Choice.Odds.Save -> mapOf("dc" to dc, "ability" to ability)
}

internal fun List<List<Roll>>.recordedRolls(): Any? =
    map { rolls -> rolls.map { mapOf("actor" to it.actor, "label" to it.label, "math" to it.math, "outcome" to it.outcome.name) } }

internal fun Creation?.recorded(): Any? = this?.let { creation ->
    mapOf(
        "steps" to creation.steps.map { mapOf("title" to it.title, "status" to it.status.name, "answer" to it.answer?.value) },
        "heading" to creation.heading,
        "intro" to creation.intro,
        "choices" to creation.choices.map { it.recorded() },
        "summary" to creation.summary.map { it.recorded() },
        "doors" to creation.doors.map { door ->
            pictured(door.icon) + mapOf(
                "label" to door.label, "summary" to door.summary, "answer" to door.answer?.value,
                "choices" to door.choices.map { it.recorded() },
                "question" to door.question?.let { question ->
                    mapOf(
                        "prompt" to question.prompt,
                        "answers" to question.answers.map {
                            pictured(it.icon) + mapOf("label" to it.label, "summary" to it.summary, "choices" to it.choices.map { choice -> choice.recorded() })
                        },
                    )
                },
            )
        },
        "groups" to creation.groups.map {
            mapOf("title" to it.title, "note" to it.note, "layout" to it.layout.name, "choices" to it.choices.map { choice -> choice.recorded() }, "folded" to it.folded)
        },
        "steppers" to creation.steppers?.let { steppers ->
            mapOf(
                "title" to steppers.title, "note" to steppers.note,
                "rows" to steppers.rows.map {
                    mapOf("label" to it.label, "value" to it.value, "note" to it.note, "minus" to it.minus?.value, "plus" to it.plus?.value)
                },
            )
        },
        "hero" to creation.hero?.let { hero ->
            mapOf(
                "title" to hero.title, "subtitle" to hero.subtitle, "numbers" to hero.numbers.map { it.recorded() },
                "abilities" to hero.abilities.map { it.recorded() }, "strengths" to hero.strengths,
            )
        },
        "review" to creation.review.map { mapOf("label" to it.label, "value" to it.value, "change" to it.change?.value) },
        "next" to creation.next?.let { mapOf("label" to it.label, "answer" to it.answer.value) },
    )
}

private fun Creation.Choice.recorded() = pictured(icon) + mapOf(
    "option" to option.value, "label" to label, "summary" to summary, "detail" to detail, "selected" to selected,
    "recommended" to recommended,
)

/** A tile's [icon] by its name, kept only where it has one. */
private fun pictured(icon: Icon?): Map<String, Any?> = icon?.let { mapOf("icon" to it.name) }.orEmpty()

/**
 * Where [actual] differs from [expected], each difference by its path: a value that differs, or an entry one has and
 * the other has not; none when they are the same.
 */
internal fun differences(expected: Any?, actual: Any?, path: String = ""): List<String> = when {
    expected is Map<*, *> && actual is Map<*, *> -> (expected.keys + actual.keys).flatMap { key ->
        differences(expected[key], actual[key], "$path.$key")
    }
    expected is List<*> && actual is List<*> -> (0 until maxOf(expected.size, actual.size)).flatMap { index ->
        differences(expected.getOrNull(index), actual.getOrNull(index), "$path[$index]")
    }
    expected == actual -> emptyList()
    else -> listOf("$path: recorded <$expected>, shown <$actual>")
}

/** [map] with the value under [key] put through [change], each item of it when it is a list. */
internal fun relabelled(map: Any?, key: String, change: (Any?) -> Any?): Any? = when (map) {
    is Map<*, *> -> map.mapValues { (name, value) ->
        when {
            name != key -> value
            value is List<*> -> value.map(change)
            else -> change(value)
        }
    }
    else -> map
}

/** [map] with [value] under [key] in place of what it held. */
internal fun replaced(map: Any?, key: String, value: Any?): Any? = when (map) {
    is Map<*, *> -> map.entries.associate { it.key to it.value } + (key to value)
    else -> map
}
