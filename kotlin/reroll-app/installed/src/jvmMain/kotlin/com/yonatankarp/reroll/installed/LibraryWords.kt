package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.InPlay
import com.yonatankarp.reroll.dnd.yaml.DndEntry
import com.yonatankarp.reroll.dnd.yaml.FeatureEntry
import com.yonatankarp.reroll.dnd.yaml.asFeat
import com.yonatankarp.reroll.dnd.yaml.asSpell
import com.yonatankarp.reroll.dnd.yaml.automation
import com.yonatankarp.reroll.dnd.yaml.hero
import com.yonatankarp.reroll.dnd.yaml.name
import com.yonatankarp.reroll.dnd.yaml.size
import com.yonatankarp.reroll.dnd.yaml.text
import com.yonatankarp.reroll.dnd.yaml.weight
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.library.Library

/** The words of a run's content, read from its [library]: each entry by the entry playing under its id. */
internal class LibraryWords(private val library: Library<DndEntry>) : ContentWords {
    override fun name(entry: ContentId): String? = library.entry(entry)?.name

    override fun hero(pregen: Pregen.Id): String? = library.entry(pregen.content)?.hero

    override fun text(entry: ContentId): String? = library.entry(entry)?.text

    /**
     * A feature plays as its content says; a feat as much as the features it grants, all of it when each plays in full,
     * some of it when any plays at all or it has rules of its own beside them, and none otherwise.
     */
    override fun inPlay(entry: ContentId): InPlay? {
        val read = library.entry(entry) ?: return null
        read.automation?.let { return it.inPlay }
        val feat = read.asFeat ?: return null
        val granted = feat.grants.mapNotNull { library.entry(it)?.automation }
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

    override fun casting(entry: ContentId): ContentWords.Casting? =
        library.entry(entry)?.asSpell?.let { ContentWords.Casting(it.school, it.castingTime, it.range) }
}
