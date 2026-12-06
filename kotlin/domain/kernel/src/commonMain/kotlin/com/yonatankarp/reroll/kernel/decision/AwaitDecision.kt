package com.yonatankarp.reroll.kernel.decision

import com.yonatankarp.reroll.kernel.frame.Frame

/** The frame that stops the run until its decision is answered. */
class AwaitDecision(val decision: Decision) : Frame
