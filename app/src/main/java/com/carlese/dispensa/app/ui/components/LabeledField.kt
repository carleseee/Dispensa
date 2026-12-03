package com.carlese.dispensa.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Draws a field label on the outline even when the field is empty and
 * unfocused, so every field looks the same inside dialogs and popups.
 */
@Composable
fun LabeledField(
    label: String,
    modifier: Modifier = Modifier,
    labelBackground: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        content()
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 12.dp, y = (-8).dp)
                .background(labelBackground)
                .padding(horizontal = 4.dp)
        )
    }
}
