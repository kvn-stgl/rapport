package gdn.stieglitz.rapport.ui

import androidx.annotation.StringRes
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.Exercise

@get:StringRes
val Exercise.label: Int
    get() = when (this) {
        Exercise.ARM_CURL -> R.string.exercise_arm_curl
        Exercise.BACK_EXTENSION -> R.string.exercise_back_extension
        Exercise.BALL_SLAM -> R.string.exercise_ball_slam
        Exercise.BARBELL_SHOULDER_PRESS -> R.string.exercise_barbell_shoulder_press
        Exercise.BENCH_PRESS -> R.string.exercise_bench_press
        Exercise.BENCH_SIT_UP -> R.string.exercise_bench_sit_up
        Exercise.BIKING -> R.string.exercise_biking
        Exercise.BIKING_STATIONARY -> R.string.exercise_biking_stationary
        Exercise.BURPEE -> R.string.exercise_burpee
        Exercise.CRUNCH -> R.string.exercise_crunch
        Exercise.DEADLIFT -> R.string.exercise_deadlift
        Exercise.DOUBLE_ARM_TRICEPS_EXTENSION -> R.string.exercise_double_arm_triceps_extension
        Exercise.DUMBBELL_CURL_LEFT_ARM -> R.string.exercise_dumbbell_curl_left_arm
        Exercise.DUMBBELL_CURL_RIGHT_ARM -> R.string.exercise_dumbbell_curl_right_arm
        Exercise.DUMBBELL_FRONT_RAISE -> R.string.exercise_dumbbell_front_raise
        Exercise.DUMBBELL_LATERAL_RAISE -> R.string.exercise_dumbbell_lateral_raise
        Exercise.DUMBBELL_ROW -> R.string.exercise_dumbbell_row
        Exercise.DUMBBELL_TRICEPS_EXTENSION_LEFT_ARM -> R.string.exercise_dumbbell_triceps_extension_left_arm
        Exercise.DUMBBELL_TRICEPS_EXTENSION_RIGHT_ARM -> R.string.exercise_dumbbell_triceps_extension_right_arm
        Exercise.DUMBBELL_TRICEPS_EXTENSION_TWO_ARM -> R.string.exercise_dumbbell_triceps_extension_two_arm
        Exercise.ELLIPTICAL -> R.string.exercise_elliptical
        Exercise.FORWARD_TWIST -> R.string.exercise_forward_twist
        Exercise.FRONT_RAISE -> R.string.exercise_front_raise
        Exercise.HIGH_INTENSITY_INTERVAL_TRAINING -> R.string.exercise_high_intensity_interval_training
        Exercise.HIP_THRUST -> R.string.exercise_hip_thrust
        Exercise.HULA_HOOP -> R.string.exercise_hula_hoop
        Exercise.JUMPING_JACK -> R.string.exercise_jumping_jack
        Exercise.JUMP_ROPE -> R.string.exercise_jump_rope
        Exercise.KETTLEBELL_SWING -> R.string.exercise_kettlebell_swing
        Exercise.LATERAL_RAISE -> R.string.exercise_lateral_raise
        Exercise.LAT_PULL_DOWN -> R.string.exercise_lat_pull_down
        Exercise.LEG_CURL -> R.string.exercise_leg_curl
        Exercise.LEG_EXTENSION -> R.string.exercise_leg_extension
        Exercise.LEG_PRESS -> R.string.exercise_leg_press
        Exercise.LEG_RAISE -> R.string.exercise_leg_raise
        Exercise.LUNGE -> R.string.exercise_lunge
        Exercise.MOUNTAIN_CLIMBER -> R.string.exercise_mountain_climber
        Exercise.OTHER_WORKOUT -> R.string.exercise_other_workout
        Exercise.PILATES -> R.string.exercise_pilates
        Exercise.PLANK -> R.string.exercise_plank
        Exercise.PULL_UP -> R.string.exercise_pull_up
        Exercise.PUNCH -> R.string.exercise_punch
        Exercise.ROWING_MACHINE -> R.string.exercise_rowing_machine
        Exercise.RUNNING -> R.string.exercise_running
        Exercise.RUNNING_TREADMILL -> R.string.exercise_running_treadmill
        Exercise.SHOULDER_PRESS -> R.string.exercise_shoulder_press
        Exercise.SINGLE_ARM_TRICEPS_EXTENSION -> R.string.exercise_single_arm_triceps_extension
        Exercise.SIT_UP -> R.string.exercise_sit_up
        Exercise.SQUAT -> R.string.exercise_squat
        Exercise.STAIR_CLIMBING -> R.string.exercise_stair_climbing
        Exercise.STAIR_CLIMBING_MACHINE -> R.string.exercise_stair_climbing_machine
        Exercise.STRETCHING -> R.string.exercise_stretching
        Exercise.SWIMMING_BACKSTROKE -> R.string.exercise_swimming_backstroke
        Exercise.SWIMMING_BREASTSTROKE -> R.string.exercise_swimming_breaststroke
        Exercise.SWIMMING_BUTTERFLY -> R.string.exercise_swimming_butterfly
        Exercise.SWIMMING_FREESTYLE -> R.string.exercise_swimming_freestyle
        Exercise.SWIMMING_MIXED -> R.string.exercise_swimming_mixed
        Exercise.SWIMMING_OPEN_WATER -> R.string.exercise_swimming_open_water
        Exercise.SWIMMING_OTHER -> R.string.exercise_swimming_other
        Exercise.SWIMMING_POOL -> R.string.exercise_swimming_pool
        Exercise.UPPER_TWIST -> R.string.exercise_upper_twist
        Exercise.WALKING -> R.string.exercise_walking
        Exercise.WEIGHTLIFTING -> R.string.exercise_weightlifting
        Exercise.WHEELCHAIR -> R.string.exercise_wheelchair
        Exercise.YOGA -> R.string.exercise_yoga
    }
