package gdn.stieglitz.rapport.ui

import androidx.annotation.StringRes
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.Activity
import gdn.stieglitz.rapport.domain.Sport

/** The most exact name known for this activity. */
@get:StringRes
val Activity.label: Int
    get() = sport?.label ?: type.label

@get:StringRes
val Sport.label: Int
    get() = when (this) {
        Sport.CALISTHENICS -> R.string.sport_calisthenics
        Sport.TREADMILL -> R.string.sport_treadmill
        Sport.STATIONARY_BIKE -> R.string.sport_stationary_bike
        Sport.OPEN_WATER_SWIMMING -> R.string.sport_open_water_swimming
        Sport.SNOWSHOEING -> R.string.sport_snowshoeing
        Sport.EXERCISE_CLASS -> R.string.sport_exercise_class
        Sport.GYMNASTICS -> R.string.sport_gymnastics
        Sport.YOGA -> R.string.sport_yoga
        Sport.PILATES -> R.string.sport_pilates
        Sport.STRETCHING -> R.string.sport_stretching
        Sport.GUIDED_BREATHING -> R.string.sport_guided_breathing
        Sport.ROWING_MACHINE -> R.string.sport_rowing_machine
        Sport.STAIR_MACHINE -> R.string.sport_stair_machine
        Sport.HIIT -> R.string.sport_hiit
        Sport.BOOT_CAMP -> R.string.sport_boot_camp
        Sport.SKIING -> R.string.sport_skiing
        Sport.SNOWBOARDING -> R.string.sport_snowboarding
        Sport.ICE_SKATING -> R.string.sport_ice_skating
        Sport.ICE_HOCKEY -> R.string.sport_ice_hockey
        Sport.SOCCER -> R.string.sport_soccer
        Sport.BASKETBALL -> R.string.sport_basketball
        Sport.VOLLEYBALL -> R.string.sport_volleyball
        Sport.HANDBALL -> R.string.sport_handball
        Sport.BASEBALL -> R.string.sport_baseball
        Sport.SOFTBALL -> R.string.sport_softball
        Sport.CRICKET -> R.string.sport_cricket
        Sport.RUGBY -> R.string.sport_rugby
        Sport.AMERICAN_FOOTBALL -> R.string.sport_american_football
        Sport.AUSTRALIAN_FOOTBALL -> R.string.sport_australian_football
        Sport.FRISBEE -> R.string.sport_frisbee
        Sport.GOLF -> R.string.sport_golf
        Sport.ROLLER_HOCKEY -> R.string.sport_roller_hockey
        Sport.WATER_POLO -> R.string.sport_water_polo
        Sport.TENNIS -> R.string.sport_tennis
        Sport.BADMINTON -> R.string.sport_badminton
        Sport.SQUASH -> R.string.sport_squash
        Sport.TABLE_TENNIS -> R.string.sport_table_tennis
        Sport.RACQUETBALL -> R.string.sport_racquetball
        Sport.BOXING -> R.string.sport_boxing
        Sport.FENCING -> R.string.sport_fencing
        Sport.PADDLING -> R.string.sport_paddling
        Sport.SAILING -> R.string.sport_sailing
        Sport.SURFING -> R.string.sport_surfing
        Sport.SCUBA_DIVING -> R.string.sport_scuba_diving
        Sport.PARAGLIDING -> R.string.sport_paragliding
    }
