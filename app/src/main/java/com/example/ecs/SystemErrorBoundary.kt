package com.example.ecs

import android.util.Log
import kotlinx.coroutines.CancellationException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class SystemHealthReport(
    val systemName: String,
    val errorCount: Int,
    val lastErrorMessage: String?,
)

/**
 * Isolates failures inside individual ECS systems or render passes so adding future features
 * cannot crash the main game loop or OpenGL render thread.
 */
class SystemErrorBoundary(
    private val eventBus: EventBus? = null,
) {
    private val errorCounts = ConcurrentHashMap<String, AtomicInteger>()
    private val lastErrors = ConcurrentHashMap<String, String>()

    inline fun <T> runSafely(
        systemName: String,
        fallback: T,
        block: () -> T,
    ): T {
        return try {
            block()
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            recordFailure(systemName, t)
            fallback
        }
    }

    inline fun runSafely(
        systemName: String,
        block: () -> Unit,
    ): Boolean {
        return try {
            block()
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            recordFailure(systemName, t)
            false
        }
    }

    fun recordFailure(systemName: String, throwable: Throwable) {
        val count = errorCounts.getOrPut(systemName) { AtomicInteger(0) }.incrementAndGet()
        val msg = throwable.message ?: throwable::class.java.simpleName
        lastErrors[systemName] = msg
        try {
            Log.e("TerraValeECS", "ErrorBoundary caught failure in [$systemName] (#$count): $msg", throwable)
        } catch (_: Throwable) {
            // Safe fallback in JVM unit tests without Android Log mock
        }
        eventBus?.enqueue(GameEvent.SystemErrorEvent(systemName, msg, count))
    }

    fun healthReports(): List<SystemHealthReport> =
        errorCounts.entries.map { (name, counter) ->
            SystemHealthReport(
                systemName = name,
                errorCount = counter.get(),
                lastErrorMessage = lastErrors[name],
            )
        }

    fun totalErrorCount(): Int = errorCounts.values.sumOf { it.get() }
}
