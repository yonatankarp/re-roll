package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.SaveRun
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.output.SaveStore

/** [SaveRun] into [saves], as the session's table writes it. */
class SaveRunService(private val saves: SaveStore) : SaveRun {
    override operator fun invoke(session: Session, name: String): Saved =
        saves.write(SaveName(session.adventure, name), session.saved())
}
