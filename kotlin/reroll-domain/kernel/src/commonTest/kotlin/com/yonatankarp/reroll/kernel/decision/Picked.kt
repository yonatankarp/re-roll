package com.yonatankarp.reroll.kernel.decision

import com.yonatankarp.reroll.kernel.frame.Frame

/** The frame a test's decision resumes into: it holds the answer it was handed and nothing else. */
internal data class Picked(val answer: Option.Id) : Frame
