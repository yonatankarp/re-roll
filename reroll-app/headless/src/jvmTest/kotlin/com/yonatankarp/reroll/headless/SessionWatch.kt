package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.Session

/** The session a black box last reached, by a start, an answer or a load; none before the first. */
internal class SessionWatch {
    var latest: Session? = null
}
