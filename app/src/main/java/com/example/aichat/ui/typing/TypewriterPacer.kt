package com.example.aichat.ui.typing

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Decides how many characters of the received text are visible at each moment.
 *
 * Speed is capped so long answers never dump out in one or two seconds:
 * - while streaming: 40..70 chars/s, following the lag gently;
 * - after the stream has ended: 40..90 chars/s, so short answers finish in about 1–1.5 s;
 * - the last ~10% of the lag slows down (ease-out), so the end is smooth, not a jump.
 * Progress is an accumulator over the frame time (dt), so fractional characters carry over.
 * Pure logic, time is passed in explicitly, so it can be tested without a device.
 */
class TypewriterPacer(
    private val minCharsPerSec: Double = 40.0,
    private val maxStreamCharsPerSec: Double = 70.0,
    private val maxFinishCharsPerSec: Double = 90.0,
    private val tailFraction: Double = 0.1
) {
    private var carry = 0.0

    /**
     * @param shown number of characters currently visible
     * @param text full text received so far
     * @param dtSec time since the previous call, in seconds (clamped to 0..0.1)
     * @param nowNanos monotonic clock value, e.g. System.nanoTime() (kept for API compatibility)
     * @param streaming true while more text may still arrive
     * @return new visible length, in 0..text.length
     */
    @Suppress("UNUSED_PARAMETER")
    fun advance(shown: Int, text: String, dtSec: Double, nowNanos: Long, streaming: Boolean): Int {
        val target = text.length
        if (shown >= target) {
            carry = 0.0
            return target
        }

        val lag = (target - shown).toDouble()
        val rate = if (streaming) {
            min(maxStreamCharsPerSec, max(minCharsPerSec, lag / 2.0))
        } else {
            val tail = max(20.0, target * tailFraction)
            if (lag <= tail) {
                // Ease-out tail: slows down as the last characters approach.
                max(12.0, min(minCharsPerSec, lag / 0.8))
            } else {
                min(maxFinishCharsPerSec, max(minCharsPerSec, lag / 1.2))
            }
        }

        carry += rate * dtSec.coerceIn(0.0, 0.1)
        val whole = floor(carry).toInt()
        if (whole <= 0) return shown
        carry -= whole

        var next = min(target, shown + whole)
        // Never leave half of a surrogate pair (emoji) visible.
        if (next < target && text[next - 1].isHighSurrogate()) next = min(target, next + 1)
        return next
    }

    fun reset() {
        carry = 0.0
    }
}
