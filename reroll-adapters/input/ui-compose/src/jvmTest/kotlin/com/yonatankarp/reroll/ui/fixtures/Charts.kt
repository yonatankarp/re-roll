package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.ui.graphics.ImageBitmap
import com.yonatankarp.reroll.application.port.input.play.AdventureMap
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import org.jetbrains.compose.resources.decodeToImageBitmap
import java.nio.file.Path
import kotlin.io.path.readBytes

/** The road's pin on the old road's chart, a place the party has been. */
val THE_ROAD_PINNED = AdventureMap.Pin(Scene.Id(requireNotNull(Slug.parse("road"))), "The Old Road", visited = true, 20, 45)

/** The village's pin on the old road's chart, a place the party has not come to. */
val THE_VILLAGE_PINNED = AdventureMap.Pin(Scene.Id(requireNotNull(Slug.parse("village"))), "Hollowmere", visited = false, 75, 30)

/** The old road's chart for these tests: its battle map, the road and the village pinned on it. */
val THE_OLD_ROAD_CHARTED = AdventureMap(ROAD_MAP, listOf(THE_ROAD_PINNED, THE_VILLAGE_PINNED))

/** The old road's battle map, ready to draw, as the screen's pieces hold it once read. */
val ROAD_MAP_PICTURE: ImageBitmap =
    Path.of(requireNotNull(System.getProperty("reroll.repository"))).resolve(ROAD_MAP.value).readBytes().decodeToImageBitmap()

/** The game screen on the old road, charted, its journal open at the map with its chart read and [pin] chosen, if any. */
fun theOldRoadCharted(pin: Scene.Id? = null): PlayScreen =
    theOldRoadOn(Page.of(aWalkOnTheOldRoad().copy(map = THE_OLD_ROAD_CHARTED)), open = PlayScreen.Open.Journal)
        .copy(tab = PlayScreen.JournalTab.Map, pieces = mapOf(ROAD_MAP to ROAD_MAP_PICTURE), pin = pin)
