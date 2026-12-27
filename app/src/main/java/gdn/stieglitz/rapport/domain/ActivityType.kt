package gdn.stieglitz.rapport.domain

/**
 * Activity types shown in the app. Coarser than Health Connect's ~80 exercise types, so the
 * overview stays readable; the data layer maps each source type onto one of these.
 *
 * Stored codes are the enum names: never rename an entry, add new ones instead.
 */
enum class ActivityType {
    STRENGTH,
    WALKING,
    RUNNING,
    CYCLING,
    SWIMMING,
    HIKING,
    WORKOUT,
    YOGA,
    ROWING,
    ELLIPTICAL,
    STAIR_CLIMBING,
    HIIT,
    WHEELCHAIR,
    CLIMBING,
    SKATING,
    WINTER_SPORTS,
    BALL_SPORTS,
    RACKET_SPORTS,
    DANCING,
    MARTIAL_ARTS,
    WATER_SPORTS,
    OTHER,
    ;

    /** Whether distance is a meaningful headline number for this type. */
    val isDistanceBased: Boolean
        get() = this in setOf(WALKING, RUNNING, CYCLING, SWIMMING, HIKING, ROWING, WINTER_SPORTS, WHEELCHAIR, SKATING)
}

/** What a [Segment] represents. */
enum class SegmentKind {
    /** Active time, see [Segment.exercise] for which exercise. */
    EXERCISE,
    REST,
    PAUSE,

    /** The app did not say. */
    UNKNOWN,
}
