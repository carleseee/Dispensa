package com.carlese.dispensa.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.carlese.dispensa.app.ui.theme.LocalDispensaAccent
import com.carlese.dispensa.app.ui.theme.LocalOnDispensaAccent

/**
 * Shared switch styling: the checked state follows the app accent, while the
 * unchecked state keeps enough contrast against the dark and AMOLED surfaces.
 */
@Composable
fun DispensaSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val accent = LocalDispensaAccent.current
    val onAccent = LocalOnDispensaAccent.current
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = onAccent,
            checkedTrackColor = accent,
            checkedBorderColor = accent,
            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledCheckedThumbColor = onAccent.copy(alpha = 0.6f),
            disabledCheckedTrackColor = accent.copy(alpha = 0.6f),
            disabledCheckedBorderColor = accent.copy(alpha = 0.6f),
            disabledUncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            disabledUncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
            disabledUncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
    )
}
