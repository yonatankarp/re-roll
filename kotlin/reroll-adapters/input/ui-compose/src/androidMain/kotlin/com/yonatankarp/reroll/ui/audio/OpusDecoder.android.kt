package com.yonatankarp.reroll.ui.audio

/**
 * Not written yet: Android decodes nothing until the mobile port gives it MediaExtractor and MediaCodec, so every sound
 * stays silent there. The port minds that MediaCodec may apply the codec delay itself, so pre-skip is not cut twice.
 */
actual fun opusDecoder(channels: Int): OpusDecoder? = null
