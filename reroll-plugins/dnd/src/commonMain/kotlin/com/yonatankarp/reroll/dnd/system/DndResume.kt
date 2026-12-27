package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.decision.Resume

/** What one of the D&D rules' decisions asks about, read back once it is answered. */
sealed interface DndResume : Resume<DndFrame>
