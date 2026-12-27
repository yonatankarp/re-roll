package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.output.Latest
import com.yonatankarp.reroll.application.port.output.ReleaseSource

/** Releases whose newest is [latest], each installer downloaded as [downloaded]; the installers asked for are kept. */
internal class ReleaseShelf(
    private val latest: Latest,
) : ReleaseSource {

    override fun latest(): Latest = latest
}
