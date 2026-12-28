package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * The sheet of one of the party, the [actor] it shows: its [title] and the line under it, when it has one
 * ([subtitle]); the few figures kept in view, such as hit points ([summary]); words such as its conditions ([tags]);
 * the whole sheet, a section at a time ([sections]); and the conditions waiting to take hold in its next fight, each by its
 * mark, such as "frightened" ([nextFight]); the picture the content shows them by, where it has one ([picture]); and
 * how many hit points they have of how many, where the system shows it ([health]). Its lists are kept as they are now whatever becomes of those given.
 */
@ConsistentCopyVisibility
data class Sheet private constructor(
    val actor: ActorId,
    val title: String,
    val subtitle: String?,
    val summary: List<Row>,
    val tags: List<String>,
    val sections: List<Section>,
    val nextFight: List<String>,
    val picture: PicturePath?,
    val health: Health?,
) {
    /** The [current] hit points of the [max] there are, none fewer than none nor more than all of them. */
    data class Health(val current: Int, val max: Int) {
        init {
            require(max > 0) { "There is at least one hit point to have, not $max" }
            require(current in 0..max) { "Hit points left are from none to all $max, not $current" }
        }

        /** How much of them is left, from 0 for none to 1 for all. */
        val share: Float get() = current.toFloat() / max
    }

    /**
     * A figure on a sheet: what it is ([label]) and what it stands at ([value]), already written out; more of it to
     * open on demand ([detail]); a small line under the value ([note]); whether it is marked, such as a proficient
     * saving throw ([marked]); the [answer] it can give, such as equipping the item it is; the picture before its
     * label, such as the kind of thing carried ([icon]); and, while it cannot be used, why not ([barred]), such as "Not
     * while wearing armour", for which it is drawn greyed with that hint, its value then left empty.
     */
    data class Row(
        val label: String,
        val value: String,
        val detail: String? = null,
        val note: String? = null,
        val marked: Boolean = false,
        val answer: Answer? = null,
        val icon: Icon? = null,
        val barred: String? = null,
    )

    /**
     * An answer a row gives to the decision waited on: the [option] it picks, the [label] on its button, and when it
     * will be offered while it is not, such as during a rest ([hint]). Whether the decision waited on offers it to the
     * sheet's actor now ([offered]) is the session's to say, so a view leaves it out.
     */
    data class Answer(val option: Option.Id, val label: String, val hint: String?, val offered: Boolean = false)

    /**
     * A part of a sheet under its [title], its [rows] drawn by its [layout]; in marks, a marked row is read aloud as
     * [mark], such as proficient. Its rows are kept as they are now whatever becomes of the list given.
     */
    @ConsistentCopyVisibility
    data class Section private constructor(val title: String, val layout: Layout, val mark: String?, val rows: List<Row>) {
        /** How a section's rows are drawn. */
        enum class Layout {
            /** A row's label beside its value, its detail folded under it. */
            List,

            /** Tiles, each a large value with its label and note. */
            Boxes,

            /** A dot for whether each row is marked, then its value and label. */
            Marks,

            /** Shields side by side, each a large value under its label with its note below, as a character's abilities. */
            Shields,
        }

        companion object {
            operator fun invoke(title: String, layout: Layout, mark: String?, rows: List<Row>): Section =
                Section(title, layout, mark, rows.toList())
        }
    }

    companion object {
        operator fun invoke(
            actor: ActorId,
            title: String,
            subtitle: String?,
            summary: List<Row>,
            tags: List<String>,
            sections: List<Section> = emptyList(),
            nextFight: List<String> = emptyList(),
            picture: PicturePath? = null,
            health: Health? = null,
        ): Sheet = Sheet(actor, title, subtitle, summary.toList(), tags.toList(), sections.toList(), nextFight.toList(), picture, health)
    }
}
