package com.yonatankarp.reroll.importer.draft

/** A book's text cut into its [sources], the names of those whose slug was met before left out as [duplicates]. */
class SplitSources<S : ImportSource>(sources: List<S>, duplicates: List<String>) {
    val sources: List<S> = sources.toList()
    val duplicates: List<String> = duplicates.toList()
}

/** [text] cut into its sources by [kind], each source whose slug was met before, readable or not, a duplicate. */
fun <S : ImportSource> splitSource(kind: ImportKind<S>, text: String): SplitSources<S> {
    val seen = mutableSetOf<String>()
    val (sources, duplicates) = kind.split(text).partition { seen.add(it.slug) }
    return SplitSources(sources, duplicates.map { it.name })
}
