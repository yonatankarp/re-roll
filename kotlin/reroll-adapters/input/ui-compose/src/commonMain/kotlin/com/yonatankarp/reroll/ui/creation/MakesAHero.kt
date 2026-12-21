package com.yonatankarp.reroll.ui.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation

/**
 * Whether this step makes a hero: it offers ways in, or shows the hero being made. A step with neither, such as
 * choosing what a hero gains at a new level, is not drawn as making one.
 */
val Creation.makesAHero: Boolean get() = doors.isNotEmpty() || hero != null
