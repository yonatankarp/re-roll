package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.InPlay
import com.yonatankarp.reroll.dnd.yaml.DndEntry
import com.yonatankarp.reroll.dnd.yaml.FeatureEntry
import com.yonatankarp.reroll.dnd.yaml.asFeat
import com.yonatankarp.reroll.dnd.yaml.asSpell
import com.yonatankarp.reroll.dnd.yaml.automation
import com.yonatankarp.reroll.dnd.yaml.name
import com.yonatankarp.reroll.dnd.yaml.size
import com.yonatankarp.reroll.dnd.yaml.text
import com.yonatankarp.reroll.dnd.yaml.weight
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.library.Library
import com.yonatankarp.reroll.yaml.art.ClassPictures
import com.yonatankarp.reroll.yaml.library.BookSections

/**
 * The words of a run's content, read from its [library]: each entry by the entry playing under its id; and the picture
 * of each monster's token its art indexes draw ([tokens]), by the monster's id; the picture of each person, a pregen or
 * an npc, by their id ([portraits]); and the pictures the adventure played
 * names, under its folder [root] in the content's storage; and each entry's library headings where the books' [sections]
 * hold them now, one they do not lead anywhere as written; and the picture a hero of a class and species is shown by,
 * from the art indexes' [classPictures]; and the fighters among those who show no picture borrowed from their monster
 * ([borrowingNone]).
 */
internal class LibraryWords(
    private val library: Library<DndEntry>,
    private val tokens: Map<ContentId, Likeness>,
    private val portraits: Map<ContentId, Likeness>,
    private val root: String,
    private val sections: BookSections,
    private val classPictures: ClassPictures,
    private val borrowingNone: Set<String>,
) : ContentWords {
    override fun name(entry: ContentId): String? = library.entry(entry)?.name

    override fun text(entry: ContentId): String? = library.entry(entry)?.text

    /**
     * A feature plays as its content says; a feat as much as the features it grants and its Ability Score
     * Increase, which plays in full where a level's feat is taken: all of it when each plays in full, some of it when any
     * plays at all or it has rules of its own beside them, and none otherwise.
     */
    override fun inPlay(entry: ContentId): InPlay? {
        val read = library.entry(entry) ?: return null
        read.automation?.let { return it.inPlay }
        val feat = read.asFeat ?: return null
        val increase = FeatureEntry.Automation.Full.takeIf { feat.abilityIncrease.isNotEmpty() || feat.improvesAnyAbility }
        val granted = feat.grants.mapNotNull { library.entry(it)?.automation } + listOfNotNull(increase)
        return when {
            granted.isNotEmpty() && granted.all { it == FeatureEntry.Automation.Full } -> InPlay.Full
            granted.any { it != FeatureEntry.Automation.Text } || feat.ownRules -> InPlay.Partly
            else -> InPlay.TextOnly
        }
    }

    override fun size(entry: ContentId): String? = library.entry(entry)?.size

    private val FeatureEntry.Automation.inPlay: InPlay
        get() = when (this) {
            FeatureEntry.Automation.Full -> InPlay.Full
            FeatureEntry.Automation.Partial -> InPlay.Partly
            FeatureEntry.Automation.Text -> InPlay.TextOnly
        }

    override fun weight(entry: ContentId): Double? = library.entry(entry)?.weight

    override fun sections(entry: ContentId): List<String> = library.entry(entry)?.library.orEmpty().map { sections.resolve(it) ?: it }

    override fun token(monster: ContentId): Likeness? = tokens[monster]

    override fun borrowsNoPicture(fighter: ActorId): Boolean = fighter.value in borrowingNone

    override fun portrait(person: ContentId): Likeness? = portraits[person]

    override fun classPicture(characterClass: ContentId, species: ContentId?): Likeness? = classPictures.of(characterClass, species)

    override fun picture(image: String): PicturePath? = PicturePath.parse("$root/$image")

    override fun casting(entry: ContentId): ContentWords.Casting? =
        library.entry(entry)?.asSpell?.let { ContentWords.Casting(it.school, it.castingTime, it.range) }
}
