package gdn.stieglitz.rapport.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.animation.PathInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.splashscreen.SplashScreenViewProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import gdn.stieglitz.rapport.RapportApp
import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.Exclusions
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.PeriodPreset
import gdn.stieglitz.rapport.reminder.ReminderNotification
import gdn.stieglitz.rapport.ui.theme.RapportTheme
import gdn.stieglitz.rapport.widget.WeekWidget
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        // Only on a real start: after a rotation the compat splash (Android 9 to 11) would
        // otherwise be drawn and faded out again over the running app
        if (savedInstanceState == null) splash.setOnExitAnimationListener(::exitSplash)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as RapportApp).container
        // After a rotation the container still has them
        savedInstanceState?.getStringArrayList(EXCLUDED)?.let { container.excluded.compareAndSet(Exclusions.NONE, Exclusions.restore(it)) }
        // Not after a rotation, which delivers the same intent again
        if (savedInstanceState == null) handle(intent)
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { container.keepWidgetFresh() } }
        setContent {
            val current by container.settings.collectAsStateWithLifecycle()
            val reportRequest by container.reportRequest.collectAsStateWithLifecycle()
            val overviewRequest by container.overviewRequest.collectAsStateWithLifecycle()
            RapportTheme(dynamicColor = current.dynamicColor) {
                RapportAppUi(
                    reportRequested = reportRequest != null,
                    overviewRequested = overviewRequest,
                    onOverviewShown = { container.overviewRequest.value = false },
                    developerMode = current.developerMode,
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(EXCLUDED, ArrayList((application as RapportApp).container.excluded.value.save()))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    /**
     * A tap on the weekly reminder asks for a report, one on the widget for the week it shows;
     * a normal start does nothing here.
     */
    private fun handle(intent: Intent) {
        val container = (application as RapportApp).container
        if (WeekWidget.isTap(intent)) {
            container.period.value = PeriodChoice(PeriodPreset.THIS_WEEK)
            // The widget counts everything
            container.filter.value = ActivityFilter.NONE
            container.overviewRequest.value = true
        }
        ReminderNotification.requestedWeek(intent)?.let { container.reportRequest.value = it }
    }

    /**
     * Hands over from the splash to the app: the logo lifts and fades while the background
     * dissolves, so the first screen (whose own entrance starts a moment later) shows through.
     */
    private fun exitSplash(splash: SplashScreenViewProvider) {
        // The app can be ready before the logo has assembled itself; let it finish first.
        // Both values are 0 below Android 12, where the logo does not move.
        val iconEnd = splash.iconAnimationStartMillis + splash.iconAnimationDurationMillis
        val wait = (iconEnd - SystemClock.uptimeMillis()).coerceIn(0L, MAX_WAIT_MILLIS)
        // A splash without icon (e.g. not started from the launcher) throws here on some versions
        runCatching { splash.iconView }.getOrNull()?.animate()
            ?.translationY(-splash.view.height * 0.04f)
            ?.scaleX(1.12f)
            ?.scaleY(1.12f)
            ?.alpha(0f)
            ?.setStartDelay(wait)
            ?.setDuration(EXIT_MILLIS)
            ?.setInterpolator(EMPHASIZED_ACCELERATE)
            ?.start()
        splash.view.animate()
            .alpha(0f)
            .setStartDelay(wait + EXIT_MILLIS / 3)
            .setDuration(EXIT_MILLIS)
            .setInterpolator(EMPHASIZED_ACCELERATE)
            .setListener(
                object : AnimatorListenerAdapter() {
                    // Also called after a cancel, so the splash is always removed, and only once
                    override fun onAnimationEnd(animation: Animator) = splash.remove()
                },
            )
            .start()
    }

    private companion object {
        const val EXCLUDED = "excluded"

        const val EXIT_MILLIS = 300L

        /** Upper bound for waiting on the logo, should the reported times be off. */
        const val MAX_WAIT_MILLIS = 1000L

        /** Material's "emphasized accelerate", for things that leave. */
        val EMPHASIZED_ACCELERATE = PathInterpolator(0.3f, 0f, 0.8f, 0.15f)
    }
}
