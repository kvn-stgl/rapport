package gdn.stieglitz.rapport.ui.onboarding

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.ui.theme.RapportTheme

/**
 * Privacy notice that Health Connect opens from its permission screen ("Read privacy policy").
 * Required for the permission request to work at all.
 */
class PrivacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            RapportTheme { PrivacyScreen(onClose = ::finish) }
        }
    }
}

@Composable
fun PrivacyScreen(onClose: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(modifier = modifier) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(24.dp)
                .widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.privacy_title), style = MaterialTheme.typography.headlineMedium)
            listOf(
                R.string.privacy_what,
                R.string.privacy_where,
                R.string.privacy_export,
                R.string.privacy_widget,
                R.string.privacy_revoke,
            ).forEach { Text(stringResource(it), style = MaterialTheme.typography.bodyLarge) }
            // The full policy is the one in the Play listing; the browser opens it, the app stays offline
            val policyUrl = stringResource(R.string.privacy_policy_url)
            val uriHandler = LocalUriHandler.current
            TextButton(onClick = {
                runCatching { uriHandler.openUri(policyUrl) }
            }, contentPadding = ButtonDefaults.TextButtonContentPadding) {
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.privacy_full_policy))
            }
            Button(onClick = onClose) { Text(stringResource(R.string.action_close)) }
        }
    }
}
