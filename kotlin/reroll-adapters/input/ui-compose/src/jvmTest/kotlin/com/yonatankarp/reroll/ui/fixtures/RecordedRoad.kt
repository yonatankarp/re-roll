package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import com.yonatankarp.reroll.run.start.Seed

/** Where the reading of each stop of the old road was recorded, under the narration of its adventure. */
fun recordingOf(stop: String): SoundPath = SoundPath.of("plugins/adventures/goblin-ambush/narration/af_heart/$stop.ogg")

/** The old road with the wind blowing on it and every stop's reading recorded where [recordingOf] says, standing at [at]. */
fun aRecordedWalk(at: String = "road"): Walk =
    Walk(THE_ROAD_STOPS.mapValues { (stop, it) -> it.copy(ambience = Ambience.Wind, reading = recordingOf(stop)) }, Seed("1"), at)
