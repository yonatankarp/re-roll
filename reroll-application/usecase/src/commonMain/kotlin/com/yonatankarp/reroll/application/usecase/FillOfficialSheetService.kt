package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.print.FillOfficialSheet
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.OfficialSheet

/** [FillOfficialSheet]: the player's copy of [form] filled from the sheet. */
class FillOfficialSheetService(private val form: OfficialSheet) : FillOfficialSheet {
    override operator fun invoke(sheet: Sheet) = form.fill(sheet)
}
