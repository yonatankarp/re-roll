package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value

/** What a reader of a one-of-a-kind entry makes of it: the actions and passives it plays, and notes on the rest. */
class OneOff(val actions: List<Value>, val passives: List<Value>, val notes: List<String>)
