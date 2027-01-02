package com.yonatankarp.reroll.dnd.system

/** The book of the two flasks with the goblins made up with defences, an undead among them. */
val FLASK_RULEBOOK: Rulebook = aFlaskRulebook(SRD_MONSTERS + MADE_UP_GOBLINS)

/** The rules of [FLASK_RULEBOOK]. */
val FLASK_RULES = DndSystem(FLASK_RULEBOOK)
