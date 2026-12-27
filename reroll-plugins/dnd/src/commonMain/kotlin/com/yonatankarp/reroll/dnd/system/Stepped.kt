package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.system.SystemResult

/** What a step of the rules gives: what happened, and what comes next. */
internal typealias Stepped = SystemResult<DndEvent, DndFrame, DndResume>
