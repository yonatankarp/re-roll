package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.port.output.Presentation
import com.yonatankarp.reroll.application.usecase.BoundTable
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.story.adventure.Adventure

/** The lighthouse's chart. */
internal val THE_CHART = PicturePath.of("plugins/adventures/lighthouse/assets/chart.webp")

/**
 * A shelf of the lighthouse alone, charted: the shore pinned at (20, 80) and the stairs at (60, 10) on [THE_CHART],
 * the stairs titled "The Iron Stairs".
 */
internal fun theChartedShelf() = Shelf(
    LIGHTHOUSE to Opened.Ready(
        BoundTable(
            LIGHTHOUSE,
            Game(D6System, lighthouseCharted(listOf(Adventure.Pin(sceneId("shore"), 20, 80), Adventure.Pin(sceneId("stairs"), 60, 10)))),
            D6Saves(),
            Chronicle,
            Presentation(mapOf(sceneId("stairs") to "The Iron Stairs"), emptyMap(), map = THE_CHART),
        ),
    ),
)
