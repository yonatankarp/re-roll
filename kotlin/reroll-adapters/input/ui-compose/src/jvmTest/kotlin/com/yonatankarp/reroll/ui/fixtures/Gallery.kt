package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.picture.Picture
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.output.PictureSource
import java.nio.file.Path
import kotlin.io.path.readBytes

/** The repository, whose shipped adventures' covers the gallery holds. */
private val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

/**
 * Pictures held in memory: the shipped adventures' covers, four of the old road's paintings, its battle map and its
 * goblins' tokens, as their files hold them, and at [TORN_COVER] bytes that are no picture; reading [JAMMED_COVER]
 * throws. Every path asked for is kept, in order, with the thread it was asked on. The pictures at [lost] it has nothing at.
 */
class Gallery(private val lost: Set<PicturePath> = emptySet()) : PictureSource {
    private val hung = listOf(OLD_ROAD_COVER, MERE_LANE_COVER, ROAD_PAINTED, SAFE_ROAD_PAINTED, CAMP_PAINTED, FIGHT_PAINTED, ROAD_MAP, WARRIOR_TOKEN, CHIEF_TOKEN)
        .associateWith { repository.resolve(it.value).readBytes() } +
        (TORN_COVER to "not a picture".encodeToByteArray())

    val asked = mutableListOf<Pair<PicturePath, String>>()

    override fun read(path: PicturePath): Picture {
        asked += path to Thread.currentThread().name.substringBefore(" @")
        check(path != JAMMED_COVER) { "The gallery cannot reach $path" }
        return hung[path]?.takeIf { path !in lost }?.let(Picture::Found) ?: Picture.Missing
    }
}
