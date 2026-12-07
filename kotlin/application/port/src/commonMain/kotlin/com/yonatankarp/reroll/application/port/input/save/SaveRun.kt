package com.yonatankarp.reroll.application.port.input.save

import com.yonatankarp.reroll.application.port.input.play.Session

/** A run kept to be taken up again: saved under [a name][invoke] among its adventure's saves, or why it was not. */
interface SaveRun {
    operator fun invoke(session: Session, name: String): Saved
}
