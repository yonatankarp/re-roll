package com.yonatankarp.reroll.dnd.feature

/** A feat a character takes, and the features it grants. */
class Feat(grants: List<Feature>) {
    val grants: List<Feature> = grants.toList()
}
