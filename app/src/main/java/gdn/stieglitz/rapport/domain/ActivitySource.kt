package gdn.stieglitz.rapport.domain

import kotlin.time.Instant

/**
 * Where activities come from: Health Connect on Android, later HealthKit on iOS.
 * Tests use a fake. Every call may throw [SourceException].
 */
interface ActivitySource {
    /** Whether the source can be used on this device at all. */
    suspend fun availability(): SourceAvailability

    /** What the user has allowed the app to read. */
    suspend fun access(): SourceAccess

    /** All activities that start in `[from, to)`, oldest first, with their metrics. */
    suspend fun activities(from: Instant, to: Instant): List<Activity>

    /** Heart rate samples in `[from, to)`, oldest first. Empty without permission. */
    suspend fun heartRate(from: Instant, to: Instant): List<HeartRateSample>

    /**
     * Total steps in `[from, to)`, or null without permission. Used to hint that walks
     * may be recorded as steps only.
     */
    suspend fun steps(from: Instant, to: Instant): Long?
}

enum class SourceAvailability {
    AVAILABLE,

    /** Installed but too old, or not installed on Android 13 and lower. */
    NEEDS_INSTALL_OR_UPDATE,

    /** The device cannot run the source at all. */
    UNSUPPORTED,
}

/**
 * @param canReadActivities the core permission; without it the app shows onboarding.
 * @param missingOptional granted is not required for these, but some numbers will be empty.
 * @param historyLimited true if data older than 30 days before the first grant is hidden.
 */
data class SourceAccess(val canReadActivities: Boolean, val missingOptional: Set<OptionalData>, val historyLimited: Boolean) {
    companion object {
        val NONE = SourceAccess(canReadActivities = false, missingOptional = OptionalData.entries.toSet(), historyLimited = true)
    }
}

/** Data the app can use but does not require. */
enum class OptionalData { HEART_RATE, DISTANCE, CALORIES, STEPS, SPEED, POWER, ELEVATION }

/** A read failed in a way the user should hear about. */
class SourceException(val reason: Reason, cause: Throwable? = null) : Exception(reason.name, cause) {
    enum class Reason {
        /** A permission was revoked while the app was running. */
        PERMISSION,

        /** Health Connect rate limit; try again later. */
        RATE_LIMITED,

        /** Anything else (Health Connect unavailable, I/O). */
        UNAVAILABLE,
    }
}
