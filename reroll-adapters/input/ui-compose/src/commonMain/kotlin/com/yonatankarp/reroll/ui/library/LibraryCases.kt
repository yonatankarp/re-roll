package com.yonatankarp.reroll.ui.library

import com.yonatankarp.reroll.application.port.input.library.ListBooks
import com.yonatankarp.reroll.application.port.input.library.ReadSection
import com.yonatankarp.reroll.application.port.input.library.Rulings

/** The use cases of the book library: its books ([list]), a section of one read ([read]), and the [rulings] beside it. */
class LibraryCases(val list: ListBooks, val read: ReadSection, val rulings: Rulings)
