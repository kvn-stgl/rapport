package gdn.stieglitz.rapport

import android.app.Application

/** Application entry point; owns the hand-wired [AppContainer]. */
class RapportApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/**
 * Manual dependency wiring. There is no DI framework on purpose: the graph is small and
 * this keeps the build fast and the wiring readable.
 */
class AppContainer(@Suppress("unused") private val app: Application)
