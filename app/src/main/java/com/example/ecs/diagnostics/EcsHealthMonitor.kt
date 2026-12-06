package com.example.ecs.diagnostics

import com.example.ecs.SystemErrorBoundary
import com.example.ecs.SystemHealthReport

data class EcsHealthSummary(
    val totalIsolatedFailures: Int,
    val reports: List<SystemHealthReport>,
) {
    val isHealthy: Boolean get() = totalIsolatedFailures == 0
}

/**
 * Read-only diagnostics facade over SystemErrorBoundary inside its dedicated ecs/diagnostics package,
 * keeping runtime ECS loop files compact and modular (< 500 lines).
 */
object EcsHealthMonitor {
    fun inspect(boundary: SystemErrorBoundary): EcsHealthSummary {
        val reports = boundary.healthReports()
        return EcsHealthSummary(
            totalIsolatedFailures = boundary.totalErrorCount(),
            reports = reports,
        )
    }
}
