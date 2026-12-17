package gdn.stieglitz.rapport.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import gdn.stieglitz.rapport.RapportApp

/** Receives the system's calls for the widget "This week"; [WeekWidget] does the work. */
class WeekWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            // Texts are fixed when drawn, so a new language or time zone needs new ones
            ACTION_WEEK_OVER, Intent.ACTION_LOCALE_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED ->
                widget(context).draw()
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = widget(context).draw()

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = widget(context).draw()

    override fun onDisabled(context: Context) = widget(context).forget()

    private fun widget(context: Context) = (context.applicationContext as RapportApp).container.weekWidget

    companion object {
        const val ACTION_WEEK_OVER = "gdn.stieglitz.rapport.WEEK_OVER"
    }
}
