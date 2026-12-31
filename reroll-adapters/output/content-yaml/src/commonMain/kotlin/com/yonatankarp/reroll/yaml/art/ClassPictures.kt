package com.yonatankarp.reroll.yaml.art

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * The pictures the art indexes show heroes of a class by, in the order the indexes are read: each entry's picture with
 * the classes (`classes`) and species (`species`) it shows, by their ids, and whether it is its class's own (`primary`).
 * A hero with no picture of their own is shown by one of these ([of]).
 */
class ClassPictures internal constructor(pictures: List<Picture>) {
    private val pictures = pictures.toList()

    /** One picture of the indexes and the [classes] and [species] it shows, the class's own where [primary]. */
    internal class Picture(val path: PicturePath, val classes: Set<ContentId>, val species: Set<ContentId>, val primary: Boolean)

    /**
     * The picture a hero of [characterClass] and [species] is shown by: one showing both, the class's own among them if
     * any, else the first; else the class's own; else the first showing the class and no species, such as its icon;
     * else none. A species alone shows nothing.
     */
    fun of(characterClass: ContentId, species: ContentId?): PicturePath? {
        val ofClass = pictures.filter { characterClass in it.classes }
        val both = species?.let { kind -> ofClass.filter { kind in it.species } }.orEmpty()
        return (both.firstOrNull { it.primary } ?: both.firstOrNull() ?: ofClass.firstOrNull { it.primary } ?: ofClass.firstOrNull { it.species.isEmpty() })?.path
    }

    companion object {
        /** No class pictures, as where no art index names a class. */
        val NONE: ClassPictures = ClassPictures(emptyList())
    }
}
