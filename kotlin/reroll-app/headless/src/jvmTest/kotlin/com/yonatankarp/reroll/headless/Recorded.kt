package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.input.shown.Shop

// What a session shows, laid out as the recorded views lay it out: each field under its recorded name, every closed
// set by its name, an answer by its option's id, a value left out as null. So a recorded view and a live session's
// compare field by field.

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

private fun Sheet.Row.recorded() = mapOf(
    "label" to label, "value" to value, "detail" to detail, "note" to note, "marked" to marked,
    "answer" to answer?.let { mapOf("option" to it.option.value, "label" to it.label, "hint" to it.hint, "offered" to it.offered) },
)

internal fun List<ChoiceGroup>.recordedGroups(): Any? = map { group ->
    mapOf("title" to group.title, "choices" to group.choices.map { mapOf("option" to it.option.value, "label" to it.label, "detail" to it.detail) })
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
            mapOf(
                "label" to door.label, "summary" to door.summary, "answer" to door.answer?.value,
                "choices" to door.choices.map { it.recorded() },
                "question" to door.question?.let { question ->
                    mapOf(
                        "prompt" to question.prompt,
                        "answers" to question.answers.map {
                            mapOf("label" to it.label, "summary" to it.summary, "choices" to it.choices.map { choice -> choice.recorded() })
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

private fun Creation.Choice.recorded() = mapOf(
    "option" to option.value, "label" to label, "summary" to summary, "detail" to detail, "selected" to selected,
    "recommended" to recommended,
)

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

/**
 * The names the recorded run's party drew its companions under, by the id each plays under here, where a companion has
 * no name of its own until names are typed and kept (S8).
 */
private val COMPANIONS = mapOf("companion-1" to "Tobin", "companion-2" to "Bram", "companion-3" to "Oren")

/** [shown] with each companion's id put back to the name the recorded run called it, wherever it is written. */
internal fun namedAsRecorded(shown: Any?): Any? = when (shown) {
    // Whose a sheet is stays an id: only the words on it are named.
    is Map<*, *> -> shown.mapValues { (key, value) -> if (key == "actor" && "sections" in shown) value else namedAsRecorded(value) }
    is List<*> -> shown.map(::namedAsRecorded)
    is String -> COMPANIONS.entries.fold(shown) { words, (id, name) -> words.replace(id, name) }
    else -> shown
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
