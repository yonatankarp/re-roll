package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.content.RestartRun
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.UndoAnswer
import com.yonatankarp.reroll.application.port.input.save.Autosave
import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.SaveRun
import com.yonatankarp.reroll.application.port.input.sound.ReadSound

/**
 * The use cases a run on the game screen is played through: begun by [startRun] or [loadRun], answered by
 * [answerDecision], its last answer taken back by [undoAnswer], kept after each answer and each taking back by
 * [autosave], saved by the player through [saveRun], started again by [restartRun], its pictures read by [readPicture]
 * and its sounds by [readSound].
 */
class RunCases(
    val startRun: StartRun,
    val loadRun: LoadRun,
    val answerDecision: AnswerDecision,
    val autosave: Autosave,
    val saveRun: SaveRun,
    val restartRun: RestartRun,
    val readPicture: ReadPicture,
    val readSound: ReadSound,
    val undoAnswer: UndoAnswer,
)
