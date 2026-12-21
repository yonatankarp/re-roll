package com.yonatankarp.reroll.save.record

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw

/**
 * Reading a save stopped at [flaw]. It travels out of however deep the reading was to [Fields.read], which gives the
 * flaw as its result; it never leaves this module.
 */
internal class Flawed(val flaw: SaveFlaw) : RuntimeException(flaw.said)
