package gdn.stieglitz.rapport.ui

import android.content.Context

/** The version name set by the release build, e.g. "0.5.2". */
fun appVersion(context: Context): String = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
