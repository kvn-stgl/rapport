package gdn.stieglitz.rapport.ui

import android.content.pm.PackageManager

/**
 * Human-readable names of the apps that recorded activities. The installed app's label is
 * used when the system lets us see it; otherwise a few well-known names, else the package.
 */
class AppNames(private val packageManager: PackageManager) {
    private val cache = mutableMapOf<String, String>()

    fun nameOf(packageName: String): String = cache.getOrPut(packageName) {
        runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
        }.getOrNull() ?: known[packageName] ?: packageName
    }

    private companion object {
        val known = mapOf(
            "com.google.android.apps.fitness" to "Google Fit",
            "com.google.android.apps.healthdata" to "Health Connect",
            "com.fitbit.FitbitMobile" to "Fitbit",
            "com.sec.android.app.shealth" to "Samsung Health",
            "com.garmin.android.apps.connectmobile" to "Garmin Connect",
            "com.strava" to "Strava",
            "com.withings.wiscale2" to "Withings",
            "com.ouraring.oura" to "Oura",
            "com.polar.polarflow" to "Polar Flow",
            "com.huawei.health" to "Huawei Health",
            "com.xiaomi.wearable" to "Mi Fitness",
        )
    }
}
