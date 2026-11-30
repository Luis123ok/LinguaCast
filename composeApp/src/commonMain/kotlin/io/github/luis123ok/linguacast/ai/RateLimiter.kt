package io.github.luis123ok.linguacast.ai

import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.TimeSource

/**
 * Keeps a minimum gap between API calls so the app stays inside the Gemini free tier
 * (a few requests per minute) instead of failing with HTTP 429.
 */
class RateLimiter(private val minInterval: Duration) {
    private val mutex = Mutex()
    private var lastCall: TimeSource.Monotonic.ValueTimeMark? = null

    suspend fun <T> run(block: suspend () -> T): T = mutex.withLock {
        lastCall?.let { mark ->
            val wait = minInterval - mark.elapsedNow()
            if (wait.isPositive()) delay(wait)
        }
        try {
            block()
        } finally {
            lastCall = TimeSource.Monotonic.markNow()
        }
    }
}
