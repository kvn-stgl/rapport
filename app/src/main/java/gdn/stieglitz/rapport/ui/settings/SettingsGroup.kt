package gdn.stieglitz.rapport.ui.settings

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Settings that belong together: an optional title and connected rows, rounded as one block. */
@Composable
internal fun SettingsGroup(title: String?, modifier: Modifier = Modifier, rows: List<@Composable () -> Unit>) {
    Column(modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp).semantics { heading() },
            )
        }
        Column(Modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            rows.forEachIndexed { i, row ->
                val top = if (i == 0) OUTER else INNER
                val bottom = if (i == rows.lastIndex) OUTER else INNER
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(top, top, bottom, bottom),
                    content = row,
                )
            }
        }
    }
}

/** A row that shows its current [value] and opens something on tap. */
@Composable
internal fun ValueRow(icon: ImageVector, title: String, value: String, maxLines: Int = Int.MAX_VALUE, onClick: () -> Unit) {
    SettingsRow(icon, title, value, Modifier.clickable(role = Role.Button, onClick = onClick), maxLines)
}

/** A row with a [value] that was set elsewhere and can only be cleared here. */
@Composable
internal fun ClearableRow(icon: ImageVector, title: String, value: String, clearLabel: String, onClear: () -> Unit) {
    SettingsRow(icon, title, value, Modifier) {
        IconButton(onClick = onClear) { Icon(Icons.Outlined.Close, contentDescription = clearLabel) }
    }
}

/** The whole row toggles, so the text is the switch's label for screen readers. */
@Composable
internal fun SwitchRow(icon: ImageVector, title: String, hint: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    SettingsRow(icon, title, hint, Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onToggle)) {
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** A row that leads out of the settings. */
@Composable
internal fun LinkRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    SettingsRow(icon, title, null, Modifier.clickable(onClick = onClick)) {
        Icon(
            Icons.AutoMirrored.Outlined.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    text: String?,
    modifier: Modifier,
    maxLines: Int = Int.MAX_VALUE,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (text != null) {
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

private val OUTER = 24.dp
private val INNER = 4.dp
