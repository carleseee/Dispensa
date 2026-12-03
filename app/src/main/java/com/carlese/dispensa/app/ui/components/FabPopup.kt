package com.carlese.dispensa.app.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable

/**
 * Compatibility wrapper for the shopping quick-add flow. It now uses the same
 * bottom-sheet container as every other creation form instead of a floating
 * dialog anchored to the FAB.
 */
@Composable
fun FabPopup(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    FormPopup(
        onDismissRequest = onDismissRequest,
        content = content
    )
}
