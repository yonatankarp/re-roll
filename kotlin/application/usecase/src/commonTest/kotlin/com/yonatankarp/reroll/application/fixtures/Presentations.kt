package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.output.Presentation

/** The painting of the goblin ambush's road. */
internal val THE_ROAD_PAINTED = PicturePath.of("plugins/adventures/goblin-ambush/assets/road.webp")

/**
 * How the goblin ambush shows its scenes: the road painted, the fight titled "Ambush" and the safe road "The Road Is
 * Safe"; the village has neither.
 */
internal val THE_AMBUSH_SHOWN = Presentation(
    mapOf(sceneId("fight") to "Ambush", sceneId("safe-road") to "The Road Is Safe"),
    mapOf(sceneId("road") to THE_ROAD_PAINTED),
)

/** How an adventure that writes no title and shows no painting shows its scenes. */
internal val NOTHING_SHOWN = Presentation(emptyMap(), emptyMap())
