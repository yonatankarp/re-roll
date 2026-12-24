package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.print.FindOfficialSheet
import com.yonatankarp.reroll.application.port.output.OfficialSheet

/** [FindOfficialSheet]: whether the player's copy of [form] is in their content folder. */
class FindOfficialSheetService(private val form: OfficialSheet) : FindOfficialSheet {
    override operator fun invoke(): Boolean = form.found()
}
