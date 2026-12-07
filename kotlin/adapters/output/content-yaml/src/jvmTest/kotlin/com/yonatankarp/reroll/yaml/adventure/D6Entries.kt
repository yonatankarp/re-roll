package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml

/** A foe or a trick of the d6 packs, with the content it names: a foe's trick. */
internal class D6Entry(
    override val id: ContentId,
    override val replaces: ContentId?,
    override val references: List<ContentId>,
) : ContentEntry

/**
 * The adapter tests' stand-in for d6's own reader of its content (`D6Files`), laxer than it: a foe of an id alone is
 * read. It reads, as far as these tests need it, a map with a content `id`, a `replaces`
 * that may be left out, and, for a foe, a `trick` that may be left out, which is what it names. The rest of what a
 * foe or a trick holds is d6's own to check.
 */
internal class D6Entries : SystemFiles<D6Entry> {
    override fun entry(folder: String, item: Yaml): Decoded<D6Entry> {
        val map = when (item) {
            is Yaml.Mapping -> item
            is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
                return Decoded.Refused(listOf(Flaw("", Problem.WrongShape(Shape.Map, item.shape))))
        }
        val id = contentId(map["id"])
        val replaces = map["replaces"]?.let(::contentId)
        val trick = map["trick"]?.let(::contentId)
        return if (id == null) Decoded.Refused(listOf(Flaw("id", Problem.NotContentId)))
        else Decoded.Read(D6Entry(id, replaces, listOfNotNull(trick)))
    }

    private fun contentId(value: Yaml?): ContentId? = when (value) {
        is Yaml.Text -> ContentId.parse(value.text)
        null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }
}
