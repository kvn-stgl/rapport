package gdn.stieglitz.rapport.data

import androidx.health.connect.client.records.ExerciseSegment
import androidx.health.connect.client.records.ExerciseSessionRecord
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.Exercise
import gdn.stieglitz.rapport.domain.SegmentKind
import gdn.stieglitz.rapport.domain.Sport
import org.junit.Assert.assertEquals
import org.junit.Test

class HealthConnectMappingTest {
    @Test
    fun `common types map to the expected activity types`() {
        assertEquals(ActivityType.STRENGTH, activityTypeOf(ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING))
        assertEquals(ActivityType.WALKING, activityTypeOf(ExerciseSessionRecord.EXERCISE_TYPE_WALKING))
        assertEquals(ActivityType.CYCLING, activityTypeOf(ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY))
        assertEquals(ActivityType.SWIMMING, activityTypeOf(ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL))
        assertEquals(ActivityType.ELLIPTICAL, activityTypeOf(ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL))
        assertEquals(ActivityType.WORKOUT, activityTypeOf(ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT))
    }

    @Test
    fun `types that a group would name wrongly have their own`() {
        assertEquals(ActivityType.WHEELCHAIR, activityTypeOf(ExerciseSessionRecord.EXERCISE_TYPE_WHEELCHAIR))
        assertEquals(ActivityType.CLIMBING, activityTypeOf(ExerciseSessionRecord.EXERCISE_TYPE_ROCK_CLIMBING))
        assertEquals(ActivityType.STAIR_CLIMBING, activityTypeOf(ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING))
        assertEquals(ActivityType.STAIR_CLIMBING, activityTypeOf(ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING_MACHINE))
        assertEquals(ActivityType.HIIT, activityTypeOf(ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING))
        assertEquals(ActivityType.HIIT, activityTypeOf(ExerciseSessionRecord.EXERCISE_TYPE_BOOT_CAMP))
        assertEquals(ActivityType.SKATING, activityTypeOf(ExerciseSessionRecord.EXERCISE_TYPE_SKATING))
    }

    @Test
    fun `every activity type is reachable from an exercise type`() {
        assertEquals(ActivityType.entries.toSet(), (0..200).map { activityTypeOf(it) }.toSet())
    }

    @Test
    fun `an exact sport is known where the group says too little`() {
        assertEquals(Sport.TENNIS, sportOf(ExerciseSessionRecord.EXERCISE_TYPE_TENNIS))
        assertEquals(ActivityType.RACKET_SPORTS, activityTypeOf(ExerciseSessionRecord.EXERCISE_TYPE_TENNIS))
        assertEquals(Sport.TREADMILL, sportOf(ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL))
        assertEquals(null, sportOf(ExerciseSessionRecord.EXERCISE_TYPE_RUNNING))
        assertEquals(Sport.entries.toSet(), (0..200).mapNotNull { sportOf(it) }.toSet())
    }

    @Test
    fun `every Health Connect exercise type is mapped`() {
        val unmapped = ExerciseSessionRecord.EXERCISE_TYPE_INT_TO_STRING_MAP.keys
            .filter { activityTypeOf(it) == ActivityType.OTHER && sportOf(it) == null }
        assertEquals(emptyList<Int>(), unmapped)
    }

    @Test
    fun `unknown future types fall back to other`() {
        assertEquals(ActivityType.OTHER, activityTypeOf(9_999))
    }

    @Test
    fun `segments map to kinds and exercises`() {
        assertEquals(SegmentKind.EXERCISE to Exercise.BENCH_PRESS, segmentOf(ExerciseSegment.EXERCISE_SEGMENT_TYPE_BENCH_PRESS))
        assertEquals(SegmentKind.REST to null, segmentOf(ExerciseSegment.EXERCISE_SEGMENT_TYPE_REST))
        assertEquals(SegmentKind.PAUSE to null, segmentOf(ExerciseSegment.EXERCISE_SEGMENT_TYPE_PAUSE))
        assertEquals(SegmentKind.UNKNOWN to null, segmentOf(ExerciseSegment.EXERCISE_SEGMENT_TYPE_UNKNOWN))
    }

    @Test
    fun `every exercise is reachable from a segment type`() {
        val reached = (0..200).mapNotNull { segmentOf(it).second }.toSet()
        assertEquals(Exercise.entries.toSet(), reached)
    }
}
