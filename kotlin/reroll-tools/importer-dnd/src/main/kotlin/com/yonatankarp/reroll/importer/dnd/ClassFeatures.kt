package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry

// A book's features as text entries: its classes', its subclasses', its options', its backgrounds', its species' and
// its feats'.

private fun featureEntry(pluginId: String, feature: BookFeature) = ParsedEntry(
    feature.slug,
    mapping(
        "id" to featureId(pluginId, feature.slug).text,
        "name" to feature.name.text,
        "text" to feature.text.text,
        "automation" to "text".text,
    ),
    emptyList(),
)

/** Every feature a page prints, each id under [pluginId], as its printed text: no mechanics are worked out here. */
fun parseFeaturesFromHtml(html: String, pluginId: String): List<ParsedEntry> {
    val headings = headingsIn(html)
    return classChapters(html).flatMap { chapter -> (chapter.features + chapter.subclassFeatures).map { featureEntry(pluginId, it) } } +
        bookSubclasses(html).flatMap { subclass -> subclass.features.map { featureEntry(pluginId, it) } } +
        (
            handbook2014(html, headings).features +
                optionalFeatures(html, headings) +
                backgroundFeatures(html, headings) +
                invocationFeatures(html, headings)
            ).map { featureEntry(pluginId, it) } +
        parseSpeciesTraits(html, pluginId) +
        parseFeatFeatures(html, pluginId)
}
