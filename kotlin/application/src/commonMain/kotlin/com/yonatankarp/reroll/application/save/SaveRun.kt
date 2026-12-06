package com.yonatankarp.reroll.application.save

import com.yonatankarp.reroll.application.play.Session

/** A run kept to be taken up again: saved under [a name][invoke] among its adventure's saves. */
class SaveRun(private val saves: SaveStore) {
    operator fun invoke(session: Session, name: String) {
        saves.write(SaveName(session.adventure, name), session.saved())
    }
}
