package gdn.stieglitz.rapport.data

import androidx.health.connect.client.records.ExerciseSegment
import androidx.health.connect.client.records.ExerciseSessionRecord
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.Exercise
import gdn.stieglitz.rapport.domain.SegmentKind

/** Maps Health Connect exercise types onto the app's coarser [ActivityType]. */
internal fun activityTypeOf(exerciseType: Int): ActivityType = exerciseTypes[exerciseType] ?: ActivityType.OTHER

private val exerciseTypes: Map<Int, ActivityType> = buildMap {
    fun put(type: ActivityType, vararg codes: Int) = codes.forEach { put(it, type) }
    with(ExerciseSessionRecord) {
        put(
            ActivityType.STRENGTH,
            EXERCISE_TYPE_STRENGTH_TRAINING,
            EXERCISE_TYPE_WEIGHTLIFTING,
            EXERCISE_TYPE_CALISTHENICS,
        )
        put(ActivityType.WALKING, EXERCISE_TYPE_WALKING)
        put(ActivityType.WHEELCHAIR, EXERCISE_TYPE_WHEELCHAIR)
        put(ActivityType.RUNNING, EXERCISE_TYPE_RUNNING, EXERCISE_TYPE_RUNNING_TREADMILL)
        put(ActivityType.CYCLING, EXERCISE_TYPE_BIKING, EXERCISE_TYPE_BIKING_STATIONARY)
        put(ActivityType.SWIMMING, EXERCISE_TYPE_SWIMMING_POOL, EXERCISE_TYPE_SWIMMING_OPEN_WATER)
        put(
            ActivityType.HIKING,
            EXERCISE_TYPE_HIKING,
            EXERCISE_TYPE_SNOWSHOEING,
        )
        put(ActivityType.CLIMBING, EXERCISE_TYPE_ROCK_CLIMBING)
        put(
            ActivityType.WORKOUT,
            EXERCISE_TYPE_OTHER_WORKOUT,
            EXERCISE_TYPE_EXERCISE_CLASS,
            EXERCISE_TYPE_GYMNASTICS,
        )
        put(
            ActivityType.YOGA,
            EXERCISE_TYPE_YOGA,
            EXERCISE_TYPE_PILATES,
            EXERCISE_TYPE_STRETCHING,
            EXERCISE_TYPE_GUIDED_BREATHING,
        )
        put(ActivityType.HIIT, EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING, EXERCISE_TYPE_BOOT_CAMP)
        put(ActivityType.STAIR_CLIMBING, EXERCISE_TYPE_STAIR_CLIMBING, EXERCISE_TYPE_STAIR_CLIMBING_MACHINE)
        put(ActivityType.ELLIPTICAL, EXERCISE_TYPE_ELLIPTICAL)
        put(ActivityType.ROWING, EXERCISE_TYPE_ROWING, EXERCISE_TYPE_ROWING_MACHINE)
        put(
            ActivityType.WINTER_SPORTS,
            EXERCISE_TYPE_SKIING,
            EXERCISE_TYPE_SNOWBOARDING,
            EXERCISE_TYPE_ICE_SKATING,
            EXERCISE_TYPE_ICE_HOCKEY,
        )
        put(
            ActivityType.BALL_SPORTS,
            EXERCISE_TYPE_SOCCER,
            EXERCISE_TYPE_BASKETBALL,
            EXERCISE_TYPE_VOLLEYBALL,
            EXERCISE_TYPE_HANDBALL,
            EXERCISE_TYPE_BASEBALL,
            EXERCISE_TYPE_SOFTBALL,
            EXERCISE_TYPE_CRICKET,
            EXERCISE_TYPE_RUGBY,
            EXERCISE_TYPE_FOOTBALL_AMERICAN,
            EXERCISE_TYPE_FOOTBALL_AUSTRALIAN,
            EXERCISE_TYPE_FRISBEE_DISC,
            EXERCISE_TYPE_GOLF,
            EXERCISE_TYPE_ROLLER_HOCKEY,
            EXERCISE_TYPE_WATER_POLO,
        )
        put(
            ActivityType.RACKET_SPORTS,
            EXERCISE_TYPE_TENNIS,
            EXERCISE_TYPE_BADMINTON,
            EXERCISE_TYPE_SQUASH,
            EXERCISE_TYPE_TABLE_TENNIS,
            EXERCISE_TYPE_RACQUETBALL,
        )
        put(ActivityType.DANCING, EXERCISE_TYPE_DANCING)
        put(ActivityType.MARTIAL_ARTS, EXERCISE_TYPE_MARTIAL_ARTS, EXERCISE_TYPE_BOXING, EXERCISE_TYPE_FENCING)
        put(
            ActivityType.WATER_SPORTS,
            EXERCISE_TYPE_PADDLING,
            EXERCISE_TYPE_SAILING,
            EXERCISE_TYPE_SURFING,
            EXERCISE_TYPE_SCUBA_DIVING,
        )
        put(ActivityType.SKATING, EXERCISE_TYPE_SKATING)
        // Paragliding fits nowhere better
        put(ActivityType.OTHER, EXERCISE_TYPE_PARAGLIDING)
    }
}

/** Kind and exercise of a Health Connect segment type. */
internal fun segmentOf(segmentType: Int): Pair<SegmentKind, Exercise?> = when (segmentType) {
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_PAUSE -> SegmentKind.PAUSE to null
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_REST -> SegmentKind.REST to null
    else -> segmentExercises[segmentType]?.let { SegmentKind.EXERCISE to it } ?: (SegmentKind.UNKNOWN to null)
}

private val segmentExercises: Map<Int, Exercise> = mapOf(
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_ARM_CURL to Exercise.ARM_CURL,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_BACK_EXTENSION to Exercise.BACK_EXTENSION,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_BALL_SLAM to Exercise.BALL_SLAM,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_BARBELL_SHOULDER_PRESS to Exercise.BARBELL_SHOULDER_PRESS,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_BENCH_PRESS to Exercise.BENCH_PRESS,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_BENCH_SIT_UP to Exercise.BENCH_SIT_UP,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_BIKING to Exercise.BIKING,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_BIKING_STATIONARY to Exercise.BIKING_STATIONARY,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_BURPEE to Exercise.BURPEE,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_CRUNCH to Exercise.CRUNCH,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_DEADLIFT to Exercise.DEADLIFT,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_DOUBLE_ARM_TRICEPS_EXTENSION to Exercise.DOUBLE_ARM_TRICEPS_EXTENSION,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_DUMBBELL_CURL_LEFT_ARM to Exercise.DUMBBELL_CURL_LEFT_ARM,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_DUMBBELL_CURL_RIGHT_ARM to Exercise.DUMBBELL_CURL_RIGHT_ARM,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_DUMBBELL_FRONT_RAISE to Exercise.DUMBBELL_FRONT_RAISE,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_DUMBBELL_LATERAL_RAISE to Exercise.DUMBBELL_LATERAL_RAISE,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_DUMBBELL_ROW to Exercise.DUMBBELL_ROW,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_DUMBBELL_TRICEPS_EXTENSION_LEFT_ARM to Exercise.DUMBBELL_TRICEPS_EXTENSION_LEFT_ARM,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_DUMBBELL_TRICEPS_EXTENSION_RIGHT_ARM to Exercise.DUMBBELL_TRICEPS_EXTENSION_RIGHT_ARM,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_DUMBBELL_TRICEPS_EXTENSION_TWO_ARM to Exercise.DUMBBELL_TRICEPS_EXTENSION_TWO_ARM,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_ELLIPTICAL to Exercise.ELLIPTICAL,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_FORWARD_TWIST to Exercise.FORWARD_TWIST,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_FRONT_RAISE to Exercise.FRONT_RAISE,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING to Exercise.HIGH_INTENSITY_INTERVAL_TRAINING,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_HIP_THRUST to Exercise.HIP_THRUST,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_HULA_HOOP to Exercise.HULA_HOOP,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_JUMPING_JACK to Exercise.JUMPING_JACK,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_JUMP_ROPE to Exercise.JUMP_ROPE,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_KETTLEBELL_SWING to Exercise.KETTLEBELL_SWING,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_LATERAL_RAISE to Exercise.LATERAL_RAISE,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_LAT_PULL_DOWN to Exercise.LAT_PULL_DOWN,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_LEG_CURL to Exercise.LEG_CURL,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_LEG_EXTENSION to Exercise.LEG_EXTENSION,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_LEG_PRESS to Exercise.LEG_PRESS,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_LEG_RAISE to Exercise.LEG_RAISE,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_LUNGE to Exercise.LUNGE,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_MOUNTAIN_CLIMBER to Exercise.MOUNTAIN_CLIMBER,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_OTHER_WORKOUT to Exercise.OTHER_WORKOUT,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_PILATES to Exercise.PILATES,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_PLANK to Exercise.PLANK,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_PULL_UP to Exercise.PULL_UP,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_PUNCH to Exercise.PUNCH,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_ROWING_MACHINE to Exercise.ROWING_MACHINE,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_RUNNING to Exercise.RUNNING,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_RUNNING_TREADMILL to Exercise.RUNNING_TREADMILL,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_SHOULDER_PRESS to Exercise.SHOULDER_PRESS,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_SINGLE_ARM_TRICEPS_EXTENSION to Exercise.SINGLE_ARM_TRICEPS_EXTENSION,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_SIT_UP to Exercise.SIT_UP,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_SQUAT to Exercise.SQUAT,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_STAIR_CLIMBING to Exercise.STAIR_CLIMBING,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_STAIR_CLIMBING_MACHINE to Exercise.STAIR_CLIMBING_MACHINE,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_STRETCHING to Exercise.STRETCHING,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_SWIMMING_BACKSTROKE to Exercise.SWIMMING_BACKSTROKE,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_SWIMMING_BREASTSTROKE to Exercise.SWIMMING_BREASTSTROKE,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_SWIMMING_BUTTERFLY to Exercise.SWIMMING_BUTTERFLY,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_SWIMMING_FREESTYLE to Exercise.SWIMMING_FREESTYLE,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_SWIMMING_MIXED to Exercise.SWIMMING_MIXED,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_SWIMMING_OPEN_WATER to Exercise.SWIMMING_OPEN_WATER,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_SWIMMING_OTHER to Exercise.SWIMMING_OTHER,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_SWIMMING_POOL to Exercise.SWIMMING_POOL,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_UPPER_TWIST to Exercise.UPPER_TWIST,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_WALKING to Exercise.WALKING,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_WEIGHTLIFTING to Exercise.WEIGHTLIFTING,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_WHEELCHAIR to Exercise.WHEELCHAIR,
    ExerciseSegment.EXERCISE_SEGMENT_TYPE_YOGA to Exercise.YOGA,
)
