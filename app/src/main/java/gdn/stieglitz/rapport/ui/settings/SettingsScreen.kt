package gdn.stieglitz.rapport.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.ui.Placeholder

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    Placeholder(
        title = stringResource(R.string.nav_settings),
        body = stringResource(R.string.placeholder_coming_soon),
        modifier = modifier,
    )
}
