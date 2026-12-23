package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.print.PrintSheet
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.Printer

/** [PrintSheet]: the sheet put on paper by [printer]. */
class PrintSheetService(private val printer: Printer) : PrintSheet {
    override operator fun invoke(sheet: Sheet, adventure: String) = printer.print(sheet, adventure)
}
