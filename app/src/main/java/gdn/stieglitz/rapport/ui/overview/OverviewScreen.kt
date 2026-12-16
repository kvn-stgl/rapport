package gdn.stieglitz.rapport.ui.overview

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.ui.Placeholder

@Composable
fun OverviewScreen(modifier: Modifier = Modifier) {
    Placeholder(
        title = stringResource(R.string.nav_overview),
        body = stringResource(R.string.placeholder_coming_soon),
        modifier = modifier,
    )
}
