package gdn.stieglitz.rapport.report

/**
 * Axis scaling shared by the in-app charts and the PDF. Pure Kotlin.
 *
 * @property max the value at the top of the chart.
 * @property ticks grid line values from 0 to [max].
 */
data class ChartScale(val max: Long, val ticks: List<Long>) {
    companion object {
        private val minuteSteps = listOf(15L, 30L, 60L, 90L, 120L, 180L, 240L, 360L)

        /** A scale for minute values whose largest value is [maxValue]: at most four steps of a round size. */
        fun forMinutes(maxValue: Long): ChartScale {
            val step = minuteSteps.firstOrNull { it * 4 >= maxValue } ?: (((maxValue / 4) / 60 + 1) * 60)
            val steps = ((maxValue + step - 1) / step).coerceIn(1, 4)
            val max = step * steps
            return ChartScale(max, (0..steps).map { it * step })
        }

        /** Whether day [index] of [count] gets an axis label; longer ranges label fewer days. */
        fun showDayLabel(index: Int, count: Int): Boolean {
            val every = when {
                count <= 14 -> return true
                count <= 31 -> 5
                else -> 14
            }
            if (index % every == 0) return true
            // Label the last day too, unless it would crowd the previous label
            return index == count - 1 && index % every >= every / 2
        }
    }
}
