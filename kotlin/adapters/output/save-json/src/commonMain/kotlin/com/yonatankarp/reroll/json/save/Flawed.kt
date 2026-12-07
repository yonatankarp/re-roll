package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw

/**
 * Reading a save stopped at [flaw]. It travels out of however deep the reading was to the format's `read`, which
 * gives the flaw as its result; it never leaves this module.
 */
internal class Flawed(val flaw: SaveFlaw) : RuntimeException(flaw.said)
