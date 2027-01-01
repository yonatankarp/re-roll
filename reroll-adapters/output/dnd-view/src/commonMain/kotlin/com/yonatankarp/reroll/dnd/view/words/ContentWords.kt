package com.yonatankarp.reroll.dnd.view.words

import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId

/** What the run's content calls its entries, which the rules themselves never name: the words the player reads. */
interface ContentWords {
    /** The name of [entry]; null when the content has no such entry. */
    fun name(entry: ContentId): String?

    /** What [entry] says of itself, its rules text as the book prints it; null when it has none, as a weapon. */
    fun text(entry: ContentId): String?

    /** How much of the feature [entry] the rules play, as its content says; null when it is no feature. */
    fun inPlay(entry: ContentId): InPlay?

    /** The size the species [entry] is written as, such as medium; null when it is no species. */
    fun size(entry: ContentId): String?

    /** What the item [entry] weighs, in pounds; null when its content writes no weight, or it is no item. */
    fun weight(entry: ContentId): Double?

    /** How the spell [entry] is cast, as its content writes it; null when it is no spell. */
    fun casting(entry: ContentId): Casting?

    /** The picture the content draws the monster [monster]'s token with; null when it draws none. */
    fun token(monster: ContentId): Likeness?

    /**
     * Whether the content has the [fighter] show no picture borrowed from its monster, as someone the monster's picture
     * does not show: another fighter of the same monster still shows it.
     */
    fun borrowsNoPicture(fighter: ActorId): Boolean

    /** The picture the content shows the person [person], a pregen or an adventure's npc, by; null when it has none. */
    fun portrait(person: ContentId): Likeness?

    /**
     * The picture the content shows a hero of [characterClass] and [species] by, where they have none of their own:
     * one of both, else the class's own; null when it has neither. A [species] alone, or none, shows nothing of it.
     */
    fun classPicture(characterClass: ContentId, species: ContentId?): Likeness?

    /**
     * The library sections [entry] describes, each `<book>/<section id>` where it is now, in the order its content names
     * them: one no book of the run's leads anywhere as its content writes it, so checking the content can tell it. Empty
     * when the content has no such entry or it names none.
     */
    fun sections(entry: ContentId): List<String>

    /** The picture the adventure played names [image], as its battle maps name theirs; null when it has none there. */
    fun picture(image: String): PicturePath?

    /** A spell's [school], the time it takes to cast ([time]) and its [range], each as its content writes it. */
    data class Casting(val school: String, val time: String, val range: String)
}
