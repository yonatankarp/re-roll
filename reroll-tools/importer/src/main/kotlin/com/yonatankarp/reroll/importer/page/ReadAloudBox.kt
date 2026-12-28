package com.yonatankarp.reroll.importer.page

private val readAloudClass = JsRegex("quote-box|read-?aloud", "i")
private val classNames = JsRegex("""\sclass="([^"]*)"""")

private val ownId = JsRegex("""\sid="([^"]*)"""")

/**
 * Whether a saved page's element [name], in lower case, with the [attributes] its tag holds is a box read aloud to the
 * players: one of a read-aloud class, or, as some pages print an area's box, an `<aside>` with no class whose id is
 * that of the heading before it, [headingId], and `Aside`. The one rule for it, so the boxes a library marks are those
 * a scene's text is copied from.
 */
fun isReadAloudBox(name: String, attributes: String, headingId: String): Boolean {
    val classes = classesOf(attributes)
    return readAloudClass.test(classes) ||
        (name == "aside" && classes.isEmpty() && idOf(attributes).removePrefix("#") == "${headingId}Aside")
}

/** The element's own id in a tag's [attributes], never another attribute ending in `id`, or "". */
internal fun idOf(attributes: String): String = ownId.find(attributes)?.groupValues?.get(1).orEmpty()

/** The class names in a tag's [attributes] as written, or "". */
internal fun classesOf(attributes: String): String = classNames.find(attributes)?.groupValues?.get(1).orEmpty()
