package gdn.stieglitz.rapport.data

import android.content.Context
import android.os.RemoteException
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.PowerRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import gdn.stieglitz.rapport.domain.Activity
import gdn.stieglitz.rapport.domain.ActivityMetrics
import gdn.stieglitz.rapport.domain.ActivitySource
import gdn.stieglitz.rapport.domain.HeartRateSample
import gdn.stieglitz.rapport.domain.Lap
import gdn.stieglitz.rapport.domain.OptionalData
import gdn.stieglitz.rapport.domain.Segment
import gdn.stieglitz.rapport.domain.SourceAccess
import gdn.stieglitz.rapport.domain.SourceAvailability
import gdn.stieglitz.rapport.domain.SourceException
import gdn.stieglitz.rapport.domain.SourceRecord
import gdn.stieglitz.rapport.domain.activeDuration
import java.io.IOException
import java.time.Duration as JavaDuration
import java.time.Instant as JavaInstant
import kotlin.reflect.KClass
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * [ActivitySource] backed by Health Connect. Read-only: the app never writes records.
 *
 * Per-activity metrics come from the aggregate API over the activity's time range, so
 * Health Connect applies the user's app priority and nothing is counted twice when a watch
 * and a phone both record the same walk.
 *
 * Aggregates cost one call per activity, and Health Connect limits the number of calls. They
 * are therefore cached in memory per session and its last modification, so reloading a
 * screen only aggregates new or changed sessions.
 */
class HealthConnectActivitySource(private val context: Context) : ActivitySource {

    private val client: HealthConnectClient by lazy { HealthConnectClient.getOrCreate(context) }

    private data class CacheKey(val sessionId: String, val lastModified: JavaInstant, val metrics: Set<AggregateMetric<*>>)

    private val metricsCache = object : LinkedHashMap<CacheKey, ActivityMetrics>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CacheKey, ActivityMetrics>) = size > CACHE_SIZE
    }
    private val cacheLock = Mutex()

    override suspend fun availability(): SourceAvailability = when (HealthConnectClient.getSdkStatus(context)) {
        HealthConnectClient.SDK_AVAILABLE -> SourceAvailability.AVAILABLE
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> SourceAvailability.NEEDS_INSTALL_OR_UPDATE
        else -> SourceAvailability.UNSUPPORTED
    }

    override suspend fun access(): SourceAccess = guarded {
        val granted = client.permissionController.getGrantedPermissions()
        SourceAccess(
            canReadActivities = CORE_PERMISSION in granted,
            missingOptional = OptionalData.entries.filterNot { data -> optionalPermissions.getValue(data).any { it in granted } }.toSet(),
            historyLimited = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY !in granted,
        )
    }

    /** For the developer mode. */
    suspend fun grantedPermissions(): Set<String> = guarded { client.permissionController.getGrantedPermissions() }

    /** Number of activities whose metrics are cached; for the developer mode. */
    suspend fun cacheSize(): Int = cacheLock.withLock { metricsCache.size }

    /** Makes the next read ask Health Connect for all metrics again. */
    suspend fun clearCache() = cacheLock.withLock { metricsCache.clear() }

    /** All permissions to ask for. History is included only where Health Connect supports it. */
    fun permissionsToRequest(): Set<String> = buildSet {
        add(CORE_PERMISSION)
        optionalPermissions.values.forEach(::addAll)
        if (historyFeatureAvailable()) add(HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY)
    }

    private fun historyFeatureAvailable(): Boolean = runCatching {
        client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY) ==
            HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
    }.getOrDefault(false)

    override suspend fun activities(from: Instant, to: Instant): List<Activity> = guarded {
        val granted = client.permissionController.getGrantedPermissions()
        val metrics = aggregateMetrics(granted)
        // A session that starts just before `to` may end after it; read one day further and
        // filter by start time.
        readAll(ExerciseSessionRecord::class, from.toJavaInstant(), to.toJavaInstant().plus(JavaDuration.ofDays(1)))
            .filter { it.startTime >= from.toJavaInstant() && it.startTime < to.toJavaInstant() }
            .sortedBy { it.startTime }
            .map { session -> session.toActivity(metricsFor(session, metrics)) }
    }

    override suspend fun heartRate(from: Instant, to: Instant): List<HeartRateSample> = guarded {
        val granted = client.permissionController.getGrantedPermissions()
        if (HealthPermission.getReadPermission(HeartRateRecord::class) !in granted) return@guarded emptyList()
        val start = from.toJavaInstant()
        val end = to.toJavaInstant()
        readAll(HeartRateRecord::class, start, end)
            .flatMap { record ->
                val app = record.metadata.dataOrigin.packageName.takeIf { it.isNotEmpty() }
                record.samples
                    .filter { it.time >= start && it.time < end }
                    .map { HeartRateSample(it.time.toKotlinInstant(), it.beatsPerMinute.toInt(), app) }
            }
            .sortedBy { it.time }
    }

    override suspend fun steps(from: Instant, to: Instant): Long? = guarded {
        val granted = client.permissionController.getGrantedPermissions()
        if (HealthPermission.getReadPermission(StepsRecord::class) !in granted) return@guarded null
        aggregate(setOf(StepsRecord.COUNT_TOTAL), from.toJavaInstant(), to.toJavaInstant())?.get(StepsRecord.COUNT_TOTAL)
    }

    private suspend fun <T : Record> readAll(type: KClass<T>, start: JavaInstant, end: JavaInstant): List<T> {
        val result = mutableListOf<T>()
        var pageToken: String? = null
        do {
            val response = client.readRecords(
                ReadRecordsRequest(type, TimeRangeFilter.between(start, end), pageToken = pageToken),
            )
            result += response.records
            // The last page may carry an empty token instead of null
            pageToken = response.pageToken?.takeIf { it.isNotEmpty() }
        } while (pageToken != null)
        return result
    }

    private suspend fun metricsFor(session: ExerciseSessionRecord, metrics: Set<AggregateMetric<*>>): ActivityMetrics {
        val key = CacheKey(session.metadata.id, session.metadata.lastModifiedTime, metrics)
        cacheLock.withLock { metricsCache[key] }?.let { return it }
        val result = aggregate(metrics, session.startTime, session.endTime)?.toMetrics() ?: ActivityMetrics()
        cacheLock.withLock { metricsCache[key] = result }
        return result
    }

    private suspend fun aggregate(metrics: Set<AggregateMetric<*>>, start: JavaInstant, end: JavaInstant): AggregationResult? {
        if (metrics.isEmpty()) return null
        return client.aggregate(AggregateRequest(metrics, TimeRangeFilter.between(start, end)))
    }

    /** Only metrics whose read permission is granted; asking for others throws. */
    private fun aggregateMetrics(granted: Set<String>): Set<AggregateMetric<*>> = buildSet {
        metricsByRecord.forEach { (type, metrics) ->
            if (HealthPermission.getReadPermission(type) in granted) addAll(metrics)
        }
    }

    private fun ExerciseSessionRecord.toActivity(metrics: ActivityMetrics): Activity {
        val segments = segments.map {
            val (kind, exercise) = segmentOf(it.segmentType)
            Segment(it.startTime.toKotlinInstant(), it.endTime.toKotlinInstant(), kind, exercise, it.repetitions)
        }
        return Activity(
            id = metadata.id,
            type = activityTypeOf(exerciseType),
            start = startTime.toKotlinInstant(),
            end = endTime.toKotlinInstant(),
            title = title?.takeIf { it.isNotBlank() },
            notes = notes?.takeIf { it.isNotBlank() },
            sourceApp = metadata.dataOrigin.packageName.takeIf { it.isNotEmpty() },
            // Computed here rather than with EXERCISE_DURATION_TOTAL: that aggregate also counts
            // other sessions overlapping this one.
            metrics = metrics.copy(activeDuration = activeDuration(startTime.toKotlinInstant(), endTime.toKotlinInstant(), segments)),
            segments = segments,
            laps = laps.map { Lap(it.startTime.toKotlinInstant(), it.endTime.toKotlinInstant(), it.length?.inMeters) },
            record = SourceRecord(
                exerciseType = exerciseType,
                segmentTypes = this.segments.map { it.segmentType },
                lastModified = metadata.lastModifiedTime.toKotlinInstant(),
                recordingMethod = metadata.recordingMethod,
                device = metadata.device?.let { d -> listOfNotNull(d.manufacturer, d.model, "type=${d.type}").joinToString(" ") },
                clientRecordId = metadata.clientRecordId,
                clientRecordVersion = metadata.clientRecordVersion,
            ),
            sport = sportOf(exerciseType),
        )
    }

    private fun AggregationResult.toMetrics() = ActivityMetrics(
        distanceMeters = get(DistanceRecord.DISTANCE_TOTAL)?.inMeters,
        activeKcal = get(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)?.inKilocalories,
        totalKcal = get(TotalCaloriesBurnedRecord.ENERGY_TOTAL)?.inKilocalories,
        steps = get(StepsRecord.COUNT_TOTAL),
        avgHeartRate = get(HeartRateRecord.BPM_AVG),
        minHeartRate = get(HeartRateRecord.BPM_MIN),
        maxHeartRate = get(HeartRateRecord.BPM_MAX),
        elevationGainMeters = get(ElevationGainedRecord.ELEVATION_GAINED_TOTAL)?.inMeters,
        avgSpeedMetersPerSecond = get(SpeedRecord.SPEED_AVG)?.inMetersPerSecond,
        avgPowerWatts = get(PowerRecord.POWER_AVG)?.inWatts,
    )

    /** Turns Health Connect's exceptions into [SourceException]s the UI can explain. */
    private inline fun <T> guarded(block: () -> T): T = try {
        block()
    } catch (e: SecurityException) {
        throw SourceException(SourceException.Reason.PERMISSION, e)
    } catch (e: RemoteException) {
        throw SourceException(SourceException.Reason.UNAVAILABLE, e)
    } catch (e: IOException) {
        throw SourceException(SourceException.Reason.UNAVAILABLE, e)
    } catch (e: IllegalStateException) {
        // Health Connect reports an exhausted rate limit as IllegalStateException; let
        // anything else surface as the bug it is.
        if (e.message.orEmpty().contains("rate limit", ignoreCase = true) || e.message.orEmpty().contains("quota", ignoreCase = true)) {
            throw SourceException(SourceException.Reason.RATE_LIMITED, e)
        }
        throw e
    }

    companion object {
        /** Room for a long period and the one before it, so a reload asks Health Connect only for what is new. */
        private const val CACHE_SIZE = 2000

        val CORE_PERMISSION = HealthPermission.getReadPermission(ExerciseSessionRecord::class)

        private val recordsByData: Map<OptionalData, List<KClass<out Record>>> = mapOf(
            OptionalData.HEART_RATE to listOf(HeartRateRecord::class),
            OptionalData.DISTANCE to listOf(DistanceRecord::class),
            OptionalData.CALORIES to listOf(ActiveCaloriesBurnedRecord::class, TotalCaloriesBurnedRecord::class),
            OptionalData.STEPS to listOf(StepsRecord::class),
            OptionalData.SPEED to listOf(SpeedRecord::class),
            OptionalData.POWER to listOf(PowerRecord::class),
            OptionalData.ELEVATION to listOf(ElevationGainedRecord::class),
        )

        private val optionalPermissions: Map<OptionalData, List<String>> =
            recordsByData.mapValues { (_, types) -> types.map { HealthPermission.getReadPermission(it) } }

        private val metricsByRecord: Map<KClass<out Record>, Set<AggregateMetric<*>>> = mapOf(
            HeartRateRecord::class to setOf(HeartRateRecord.BPM_AVG, HeartRateRecord.BPM_MIN, HeartRateRecord.BPM_MAX),
            DistanceRecord::class to setOf(DistanceRecord.DISTANCE_TOTAL),
            ActiveCaloriesBurnedRecord::class to setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
            TotalCaloriesBurnedRecord::class to setOf(TotalCaloriesBurnedRecord.ENERGY_TOTAL),
            StepsRecord::class to setOf(StepsRecord.COUNT_TOTAL),
            SpeedRecord::class to setOf(SpeedRecord.SPEED_AVG),
            PowerRecord::class to setOf(PowerRecord.POWER_AVG),
            ElevationGainedRecord::class to setOf(ElevationGainedRecord.ELEVATION_GAINED_TOTAL),
        )
    }
}
