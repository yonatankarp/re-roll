package com.yonatankarp.reroll.kernel.system

/** The frame that stops the run until its decision is answered. */
class AwaitDecision(val decision: Decision) : Frame
