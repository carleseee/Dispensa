package com.carlese.dispensa.app.ui.components

import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.carlese.dispensa.app.ui.theme.LocalDispensaAccent
import com.carlese.dispensa.app.ui.theme.LocalOnDispensaAccent

/**
 * App-wide selectable chip. Selected chips use the active accent while primary
 * actions keep the ink/white pair.
 */
@Composable
fun DispensaFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = LocalDispensaAccent.current,
            selectedLabelColor = LocalOnDispensaAccent.current,
            selectedLeadingIconColor = LocalOnDispensaAccent.current,
            selectedTrailingIconColor = LocalOnDispensaAccent.current
        )
    )
}
