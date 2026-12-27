package gdn.stieglitz.rapport.report

import gdn.stieglitz.rapport.domain.ActivityType

/**
 * Colors per activity type as ARGB, shared by the in-app charts and the PDF so both look
 * alike. Pure Kotlin on purpose (iOS later).
 *
 * Types are grouped into nine hues that stay distinguishable for common color vision
 * deficiencies; related types share a hue, since a week rarely has more than a few types.
 */
object TypePalette {
    private const val INDIGO = 0xFF5B54D6.toInt()
    private const val CORAL = 0xFFE4643F.toInt()
    private const val TEAL = 0xFF14998A.toInt()
    private const val AMBER = 0xFFD99A0B.toInt()
    private const val SKY = 0xFF2D8FD5.toInt()
    private const val ROSE = 0xFFC94C8A.toInt()
    private const val OLIVE = 0xFF6F8F2A.toInt()
    private const val BROWN = 0xFF8A5A3C.toInt()
    private const val SLATE = 0xFF7A7F8C.toInt()

    fun argb(type: ActivityType): Int = when (type) {
        ActivityType.STRENGTH -> INDIGO

        ActivityType.WALKING, ActivityType.HIKING, ActivityType.WHEELCHAIR -> TEAL

        ActivityType.RUNNING -> CORAL

        ActivityType.CYCLING -> AMBER

        ActivityType.SWIMMING,
        ActivityType.ROWING,
        ActivityType.WATER_SPORTS,
        ActivityType.WINTER_SPORTS,
        ActivityType.SKATING,
        -> SKY

        ActivityType.WORKOUT, ActivityType.HIIT, ActivityType.MARTIAL_ARTS -> ROSE

        ActivityType.ELLIPTICAL, ActivityType.CLIMBING -> BROWN

        ActivityType.YOGA, ActivityType.DANCING -> OLIVE

        ActivityType.STAIR_CLIMBING,
        ActivityType.BALL_SPORTS,
        ActivityType.RACKET_SPORTS,
        ActivityType.OTHER,
        -> SLATE
    }

    /** Colors of heart rate zones 1 to 5 (index 0 = below zone 1). */
    val zones: List<Int> = listOf(
        0xFFB8BCC6.toInt(),
        0xFF7FB8E8.toInt(),
        0xFF4FB59A.toInt(),
        0xFFE8C24A.toInt(),
        0xFFEB8A3C.toInt(),
        0xFFD64545.toInt(),
    )
}
