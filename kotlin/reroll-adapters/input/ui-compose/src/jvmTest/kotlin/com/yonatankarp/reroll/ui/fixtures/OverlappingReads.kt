package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.picture.Picture
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * The old road's cover at whatever path is asked, its first read waiting, half a second at most, for a second read
 * to begin, so two reads that may overlap do; how many reads there were is [reads].
 */
class OverlappingReads : ReadPicture {
    private val cover = Gallery().read(OLD_ROAD_COVER)
    private val second = CountDownLatch(1)
    private val count = AtomicInteger()

    val reads: Int get() = count.get()

    override fun invoke(path: PicturePath): Picture {
        if (count.incrementAndGet() == 1) second.await(WAIT_MILLIS, TimeUnit.MILLISECONDS) else second.countDown()
        return cover
    }

    private companion object {
        const val WAIT_MILLIS = 500L
    }
}
