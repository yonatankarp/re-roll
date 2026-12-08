package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml

/** A scene's choice as a story file writes it: what choosing it does, or the check it asks for and its results. */
internal class ChoiceDraft(val id: Choice.Id?, val label: String, val condition: ConditionDraft?, val act: Act) {
    sealed interface Act {
        class Effects(val effects: List<EffectDraft>) : Act

        /** The [check], unread, and each result by the name written for it. */
        class Check(val check: Yaml, val results: List<Pair<String, List<EffectDraft>>>) : Act
    }

    companion object {
        private val DIGITS = Regex("[0-9]+")

        // A choice without an id is known by its place, so an id can't be a number.
        private val id: Reads<Choice.Id> = { value, at ->
            when (val text = Read.text()(value, at)) {
                is Got.Flawed -> text
                is Got.Value -> gotUnless(
                    listOfNotNull(
                        Flaw(at, Problem.NotSlug).takeIf { Slug.parse(text.value) == null },
                        Flaw(at, Problem.ChoicePlace).takeIf { DIGITS.matches(text.value) },
                    ),
                ) { requireNotNull(Choice.Id.parse(text.value)) }
            }
        }

        val choice: Reads<ChoiceDraft> = Read.either(
            Read.map {
                val id = optional("id", id)
                val label = required("label", Read.text(least = 1, words = true))
                val condition = optional("when", ConditionDraft.condition)
                val effects = required("effects", EffectDraft.effects)
                done { ChoiceDraft(id.read, label.read, condition.read, Act.Effects(effects.read)) }
            },
            Read.map {
                val id = optional("id", id)
                val label = required("label", Read.text(least = 1, words = true))
                val condition = optional("when", ConditionDraft.condition)
                val check = required("check", Read.anything)
                val results = required("results", Read.record(item = EffectDraft.effects))
                done { ChoiceDraft(id.read, label.read, condition.read, Act.Check(check.read, results.read)) }
            },
        )
    }
}
