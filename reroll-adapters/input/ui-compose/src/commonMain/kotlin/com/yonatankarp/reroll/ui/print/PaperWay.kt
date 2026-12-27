package com.yonatankarp.reroll.ui.print

/**
 * How the platform hands a printed sheet on, named on the button that prints it: its [label], and what it is read out
 * as for the sheet of a hero ([description]).
 */
enum class PaperWay(val label: String, private val reads: String) {
    /** A desktop's: to its viewer, which prints it or keeps it as a PDF. */
    PrintOrSave("Print or save as PDF", "Print or save %s's sheet as a PDF"),

    /** A phone's: straight to its own share or print sheet, which prints it, keeps it or sends it on. */
    ShareOrPrint("Share or print", "Share or print %s's sheet"),
    ;

    /** What the button reads out as for the sheet titled [title]. */
    fun description(title: String): String = reads.replace("%s", title)
}
