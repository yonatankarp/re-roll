package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.content.RestartRun
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.library.ReadSection
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.ChapterOpenings
import com.yonatankarp.reroll.application.port.input.play.UndoAnswer
import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.SaveRun
import com.yonatankarp.reroll.application.port.input.sound.ReadSound

/**
 * The use cases a run on the game screen is played through: begun by [startRun] or [loadRun], answered by
 * [answerDecision], its last answer taken back by [undoAnswer], each of which keeps the run under its autosave after
 * and tells what came of it, saved by the player through [saveRun], started again by [restartRun], its pictures read
 * by [readPicture] and its sounds by [readSound], and what the books its scenes link mark to be read aloud by
 * [readSection], none where the game has no books.
 */
class RunCases(
    val startRun: StartRun,
    val loadRun: LoadRun,
    val answerDecision: AnswerDecision,
    val saveRun: SaveRun,
    val restartRun: RestartRun,
    val readPicture: ReadPicture,
    val readSound: ReadSound,
    val undoAnswer: UndoAnswer,
    val chapters: ChapterOpenings? = null,
    val readSection: ReadSection? = null,
)
