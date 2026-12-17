package gdn.stieglitz.rapport.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gdn.stieglitz.rapport.RapportApp
import gdn.stieglitz.rapport.ui.theme.RapportTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val settings = (application as RapportApp).container.settings
        setContent {
            val current by settings.collectAsStateWithLifecycle()
            RapportTheme(dynamicColor = current.dynamicColor) {
                RapportAppUi()
            }
        }
    }
}
