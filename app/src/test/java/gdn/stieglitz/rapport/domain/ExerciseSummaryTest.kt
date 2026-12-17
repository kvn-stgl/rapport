package gdn.stieglitz.rapport.domain

import gdn.stieglitz.rapport.testing.at
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Test

class ExerciseSummaryTest {
    @Test
    fun `sets are grouped per exercise in order of first appearance`() {
        val t = at("2026-12-08T18:00")
        fun set(from: Int, exercise: Exercise?, reps: Int) =
            Segment(t + from.minutes, t + (from + 1).minutes, SegmentKind.EXERCISE, exercise, reps)
        val segments = listOf(
            set(10, Exercise.SQUAT, 8),
            set(0, Exercise.BENCH_PRESS, 10),
            Segment(t + 1.minutes, t + 3.minutes, SegmentKind.REST),
            set(3, Exercise.BENCH_PRESS, 8),
            set(20, null, 0),
        )
        val result = exerciseSummaries(segments)
        assertEquals(listOf(Exercise.BENCH_PRESS, Exercise.SQUAT, null), result.map { it.exercise })
        assertEquals(ExerciseSummary(Exercise.BENCH_PRESS, sets = 2, repetitions = 18, duration = 2.minutes), result[0])
        assertEquals(0, result[2].repetitions)
    }
}
