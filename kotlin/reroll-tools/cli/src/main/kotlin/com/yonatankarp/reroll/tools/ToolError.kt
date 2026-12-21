package com.yonatankarp.reroll.tools

/** A failure told in plain words, with no stack trace: bad usage or input, or a missing program. */
class ToolError(message: String) : Exception(message)
