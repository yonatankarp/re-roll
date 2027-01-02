package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId

/** [this] character, its species granting [passives] besides its own, as Use Magic Device's would. */
fun CharacterBuild.granted(vararg passives: Passive): CharacterBuild {
    val trait = Feature(featureId("use-magic-device"), "Use Magic Device", passives.toList(), null, emptyList())
    val species = Species(species.id, species.speed, species.traits + trait)
    return CharacterBuild.of(base, species, background, backgroundIncrease, levels).built()
}
