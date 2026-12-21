package com.yonatankarp.reroll.importer.dnd

// The invented companions and other stat blocks of `testing/importer/pages/ember-kennel.html`, beside what reading
// them gives.
object CompanionsPage : RecordedPages("companions", mapOf("companions" to ::parseCompanionsFromHtml))
