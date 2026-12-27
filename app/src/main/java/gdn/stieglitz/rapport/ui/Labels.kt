package gdn.stieglitz.rapport.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AccessibleForward
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DownhillSkiing
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Hiking
import androidx.compose.material.icons.outlined.Kayaking
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pool
import androidx.compose.material.icons.outlined.RollerSkating
import androidx.compose.material.icons.outlined.Rowing
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material.icons.outlined.SportsMartialArts
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.SportsTennis
import androidx.compose.material.icons.outlined.Stairs
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.ui.graphics.vector.ImageVector
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.ActivityType

@get:StringRes
val ActivityType.label: Int
    get() = when (this) {
        ActivityType.STRENGTH -> R.string.type_strength
        ActivityType.WALKING -> R.string.type_walking
        ActivityType.RUNNING -> R.string.type_running
        ActivityType.CYCLING -> R.string.type_cycling
        ActivityType.SWIMMING -> R.string.type_swimming
        ActivityType.HIKING -> R.string.type_hiking
        ActivityType.WORKOUT -> R.string.type_workout
        ActivityType.YOGA -> R.string.type_yoga
        ActivityType.ELLIPTICAL -> R.string.type_elliptical
        ActivityType.STAIR_CLIMBING -> R.string.type_stair_climbing
        ActivityType.HIIT -> R.string.type_hiit
        ActivityType.WHEELCHAIR -> R.string.type_wheelchair
        ActivityType.CLIMBING -> R.string.type_climbing
        ActivityType.SKATING -> R.string.type_skating
        ActivityType.ROWING -> R.string.type_rowing
        ActivityType.WINTER_SPORTS -> R.string.type_winter_sports
        ActivityType.BALL_SPORTS -> R.string.type_ball_sports
        ActivityType.RACKET_SPORTS -> R.string.type_racket_sports
        ActivityType.DANCING -> R.string.type_dancing
        ActivityType.MARTIAL_ARTS -> R.string.type_martial_arts
        ActivityType.WATER_SPORTS -> R.string.type_water_sports
        ActivityType.OTHER -> R.string.type_other
    }

val ActivityType.icon: ImageVector
    get() = when (this) {
        ActivityType.STRENGTH -> Icons.Outlined.FitnessCenter
        ActivityType.WALKING -> Icons.AutoMirrored.Outlined.DirectionsWalk
        ActivityType.RUNNING -> Icons.AutoMirrored.Outlined.DirectionsRun
        ActivityType.CYCLING -> Icons.AutoMirrored.Outlined.DirectionsBike
        ActivityType.SWIMMING -> Icons.Outlined.Pool
        ActivityType.HIKING -> Icons.Outlined.Hiking
        ActivityType.WORKOUT -> Icons.Outlined.Sports
        ActivityType.YOGA -> Icons.Outlined.SelfImprovement
        ActivityType.ELLIPTICAL -> EllipticalIcon
        ActivityType.STAIR_CLIMBING -> Icons.Outlined.Stairs
        ActivityType.HIIT -> Icons.Outlined.Bolt
        ActivityType.WHEELCHAIR -> Icons.AutoMirrored.Outlined.AccessibleForward
        ActivityType.CLIMBING -> Icons.Outlined.Terrain
        ActivityType.SKATING -> Icons.Outlined.RollerSkating
        ActivityType.ROWING -> Icons.Outlined.Rowing
        ActivityType.WINTER_SPORTS -> Icons.Outlined.DownhillSkiing
        ActivityType.BALL_SPORTS -> Icons.Outlined.SportsSoccer
        ActivityType.RACKET_SPORTS -> Icons.Outlined.SportsTennis
        ActivityType.DANCING -> Icons.Outlined.MusicNote
        ActivityType.MARTIAL_ARTS -> Icons.Outlined.SportsMartialArts
        ActivityType.WATER_SPORTS -> Icons.Outlined.Kayaking
        ActivityType.OTHER -> Icons.Outlined.Category
    }
