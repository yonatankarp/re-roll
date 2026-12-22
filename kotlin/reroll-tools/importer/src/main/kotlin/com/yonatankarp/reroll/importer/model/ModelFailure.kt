package com.yonatankarp.reroll.importer.model

/** A model that could not be asked: its server unreachable, silent, refusing, or answering in no form it is read in. */
class ModelFailure(message: String) : Exception(message)
