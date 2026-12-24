package com.yonatankarp.reroll.ui.print

import com.yonatankarp.reroll.ui.frame.Notice

/**
 * What the party's drawer shows of putting a sheet on paper: whether the player keeps the rule system's own sheet in
 * their content folder, so it is offered to fill ([official]); whether a sheet is being put on paper now, so a second
 * press is not taken ([working]); and what went wrong the last time, if it did ([notice]).
 */
data class Paper(val official: Boolean = false, val working: Boolean = false, val notice: Notice? = null)
