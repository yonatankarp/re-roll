package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import com.yonatankarp.reroll.application.port.output.Presentation

/** The painting of the goblin ambush's road. */
internal val THE_ROAD_PAINTED = PicturePath.of("plugins/adventures/goblin-ambush/assets/road.webp")

/** The goblin ambush's road as its scene reads. */
internal const val THE_ROAD_READS = "Two dead horses block the trail, and the crows have not touched them."

/** The goblin ambush's fight as its scene reads. */
internal const val THE_FIGHT_READS = "Arrows hiss out of the pines as the goblins rush the road."

/** The recorded reading of the goblin ambush's road. */
internal val THE_ROAD_RECORDED = SoundPath.of("plugins/adventures/goblin-ambush/narration/af_heart/road.ogg")

/**
 * How the goblin ambush shows its scenes: the road painted, the fight titled "Ambush" and the safe road "The Road Is
 * Safe"; the village has neither. The wind blows on the road and in the fight, and only the road's reading was
 * recorded.
 */
internal val THE_AMBUSH_SHOWN = Presentation(
    mapOf(sceneId("fight") to "Ambush", sceneId("safe-road") to "The Road Is Safe"),
    mapOf(sceneId("road") to THE_ROAD_PAINTED),
    mapOf(
        sceneId("road") to mapOf(THE_ROAD_READS to Ambience.Wind),
        sceneId("fight") to mapOf(THE_FIGHT_READS to Ambience.Wind),
    ),
    mapOf(THE_ROAD_READS to THE_ROAD_RECORDED),
)

/** How an adventure that writes no title and shows no painting shows its scenes. */
internal val NOTHING_SHOWN = Presentation(emptyMap(), emptyMap())
