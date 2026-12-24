package com.yonatankarp.reroll.ui.print

import com.yonatankarp.reroll.application.port.input.print.FillOfficialSheet
import com.yonatankarp.reroll.application.port.input.print.FindOfficialSheet
import com.yonatankarp.reroll.application.port.input.print.PrintSheet

/**
 * The use cases a game that puts sheets on paper offers in the party's drawer: a sheet printed ([print]), and the rule
 * system's own sheet looked for in the player's content folder ([find]) and filled ([fill]); each handed on as the
 * platform hands on paper ([way]).
 */
class PrintCases(val print: PrintSheet, val find: FindOfficialSheet, val fill: FillOfficialSheet, val way: PaperWay)
