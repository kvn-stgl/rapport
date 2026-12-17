package gdn.stieglitz.rapport.domain

import kotlin.time.Duration

/**
 * One exercise of a workout with its sets, e.g. "Bench press, 3 sets, 30 reps".
 * Each [SegmentKind.EXERCISE] segment counts as one set.
 */
data class ExerciseSummary(
    /** Null when the app recorded exercise segments without saying which exercise. */
    val exercise: Exercise?,
    val sets: Int,
    /** 0 when the app reported no repetitions. */
    val repetitions: Int,
    val duration: Duration,
)

/** Exercise segments grouped by exercise, in the order each exercise first appears. */
fun exerciseSummaries(segments: List<Segment>): List<ExerciseSummary> = segments
    .filter { it.kind == SegmentKind.EXERCISE }
    .sortedBy { it.start }
    .groupBy { it.exercise }
    .map { (exercise, sets) ->
        ExerciseSummary(
            exercise = exercise,
            sets = sets.size,
            repetitions = sets.sumOf { it.repetitions },
            duration = sets.fold(Duration.ZERO) { acc, s -> acc + (s.end - s.start) },
        )
    }
