package com.carlese.dispensa.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.carlese.dispensa.app.R

@Composable
fun ClearTextTrailingIcon(
    value: String,
    contentDescription: String? = null,
    onClear: () -> Unit
) {
    if (value.isNotEmpty()) {
        IconButton(
            onClick = onClear,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = contentDescription ?: stringResource(R.string.action_clear_text),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
