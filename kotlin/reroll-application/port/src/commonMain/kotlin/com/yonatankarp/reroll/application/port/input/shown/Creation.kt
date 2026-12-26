package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.TextAnswer

/**
 * A step of making a character or of levelling one up, drawn in place of the choices of the decision waited on: where
 * it stands among the [steps], the step's [heading] and the words under it ([intro]), its [choices] drawn as cards, the
 * character so far ([summary]); and, where the step is drawn as the making of a hero, the ways in before anything
 * is chosen ([doors]), the picks of the page ([groups]), the numbers changed in small steps ([steppers]), the hero as it
 * stands ([hero]), what was chosen, each with the way back to change it ([review]), the way on ([next]), and the
 * hero's [name] to type, on the step that asks it. Each answer it holds is an option of the decision waited on, but a
 * name typed, which the decision takes as typed text. Its lists are kept as they are now whatever becomes of those
 * given; a list that is empty is not drawn.
 */
@ConsistentCopyVisibility
data class Creation private constructor(
    val steps: List<Step>,
    val heading: String,
    val intro: String?,
    val choices: List<Choice>,
    val summary: List<Sheet.Row>,
    val doors: List<Door>,
    val groups: List<Group>,
    val steppers: Steppers?,
    val hero: Hero?,
    val review: List<Review>,
    val next: Next?,
    val name: Name?,
) {
    /** One step of the making, by its [title], how far it is along ([status]), and the [answer] that goes straight to it. */
    data class Step(val title: String, val status: Status, val answer: Option.Id?) {
        /** How far a step is along. */
        enum class Status { Done, Current, Todo }
    }

    /**
     * A pick, drawn as a card: the [option] it answers, its [label], a short line under it, such as its hit die
     * ([summary]), more of it to open on demand ([detail]), whether the character has it now ([selected]), and whether
     * it is the pick suggested ([recommended]), the small picture beside its label ([icon]), none unless the rule
     * system names one, and the portrait the content shows the hero it makes by, in its place ([picture]), none unless
     * the content has one.
     */
    data class Choice(
        val option: Option.Id,
        val label: String,
        val summary: String?,
        val detail: String?,
        val selected: Boolean,
        val recommended: Boolean,
        val icon: Icon? = null,
        val picture: PicturePath? = null,
    )

    /**
     * A way in, before anything is chosen: its [label] and [summary], and what it does, any of answering at once
     * ([answer]), opening its [choices], or asking a [question] first, with the small picture beside its label ([icon]),
     * none unless the rule system names one. Its choices are kept as they are now whatever becomes of the list given.
     */
    @ConsistentCopyVisibility
    data class Door private constructor(
        val label: String,
        val summary: String,
        val answer: Option.Id?,
        val choices: List<Choice>,
        val question: Question?,
        val icon: Icon?,
    ) {
        companion object {
            operator fun invoke(
                label: String,
                summary: String,
                answer: Option.Id?,
                choices: List<Choice>,
                question: Question?,
                icon: Icon? = null,
            ): Door = Door(label, summary, answer, choices.toList(), question, icon)
        }
    }

    /** What a door asks first ([prompt]), and its [answers], each leading to its own picks. Its answers are copied. */
    @ConsistentCopyVisibility
    data class Question private constructor(val prompt: String, val answers: List<Answer>) {
        /**
         * One answer to a door's question: its [label], its [summary], the [choices] it leads to, copied, and the small
         * picture beside its label ([icon]), none unless the rule system names one.
         */
        @ConsistentCopyVisibility
        data class Answer private constructor(val label: String, val summary: String, val choices: List<Choice>, val icon: Icon?) {
            companion object {
                operator fun invoke(label: String, summary: String, choices: List<Choice>, icon: Icon? = null): Answer =
                    Answer(label, summary, choices.toList(), icon)
            }
        }

        companion object {
            operator fun invoke(prompt: String, answers: List<Answer>): Question = Question(prompt, answers.toList())
        }
    }

    /**
     * Several picks on one page under a [title], such as a class's skills, with a word such as how many to choose
     * ([note]), drawn by [layout], and shown only on request when [folded]. Its choices are copied.
     */
    @ConsistentCopyVisibility
    data class Group private constructor(val title: String, val note: String?, val layout: Layout, val choices: List<Choice>, val folded: Boolean) {
        /** How a group's picks are drawn. */
        enum class Layout {
            /** Cards, each with its line. */
            Cards,

            /** Small chips, for short picks. */
            Chips,

            /** One of a few ways of doing the step, side by side as one control, such as how scores are set. */
            Segmented,
        }

        companion object {
            operator fun invoke(title: String, note: String?, layout: Layout, choices: List<Choice>, folded: Boolean): Group =
                Group(title, note, layout, choices.toList(), folded)
        }
    }

    /** Numbers changed in small steps, such as ability scores, under a [title] and a [note]. Its rows are copied. */
    @ConsistentCopyVisibility
    data class Steppers private constructor(val title: String, val note: String, val rows: List<Stepper>) {
        /**
         * One number: its [label], its [value] and a [note] under it, and the answers that lower and raise it
         * ([minus], [plus]), none where it cannot go that way.
         */
        data class Stepper(val label: String, val value: String, val note: String?, val minus: Option.Id?, val plus: Option.Id?)

        companion object {
            operator fun invoke(title: String, note: String, rows: List<Stepper>): Steppers = Steppers(title, note, rows.toList())
        }
    }

    /**
     * The hero as it stands, kept in view while it changes: its [title] and [subtitle], its main [numbers], its
     * [abilities], what it is good at, a few words each ([strengths]), and the picture the content shows it by, where
     * it has one ([picture]). Its lists are copied.
     */
    @ConsistentCopyVisibility
    data class Hero private constructor(
        val title: String,
        val subtitle: String,
        val numbers: List<Sheet.Row>,
        val abilities: List<Sheet.Row>,
        val strengths: List<String>,
        val picture: PicturePath?,
    ) {
        companion object {
            operator fun invoke(
                title: String,
                subtitle: String,
                numbers: List<Sheet.Row>,
                abilities: List<Sheet.Row>,
                strengths: List<String>,
                picture: PicturePath? = null,
            ): Hero = Hero(title, subtitle, numbers.toList(), abilities.toList(), strengths.toList(), picture)
        }
    }

    /** One thing chosen, its [label] and [value], and the answer that goes back to change it ([change]), if any. */
    data class Review(val label: String, val value: String, val change: Option.Id?)

    /** The way on from a step: its [label] and the [answer] it gives. */
    data class Next(val label: String, val answer: Option.Id)

    /**
     * A name the player may type: the name as it stands ([value]), what is typed under what label and how long it may
     * be ([text]), and what the answer begins with before the name typed ([prefix]): "name:" and "Ash" answer
     * "name:Ash".
     */
    data class Name(val value: String, val prefix: String, val text: TextAnswer)

    companion object {
        operator fun invoke(
            steps: List<Step>,
            heading: String,
            intro: String?,
            choices: List<Choice>,
            summary: List<Sheet.Row>,
            doors: List<Door>,
            groups: List<Group>,
            steppers: Steppers?,
            hero: Hero?,
            review: List<Review>,
            next: Next?,
            name: Name? = null,
        ): Creation = Creation(
            steps.toList(), heading, intro, choices.toList(), summary.toList(), doors.toList(), groups.toList(), steppers, hero,
            review.toList(), next, name,
        )
    }
}
