package com.carlese.dispensa.app.ui.components

import com.carlese.dispensa.app.util.Units

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WineBar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.ui.theme.LocalDispensaAccent
import com.carlese.dispensa.app.ui.theme.LocalOnDispensaAccent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

fun spaceIconFor(iconKey: String): ImageVector = when (iconKey) {
    "fridge" -> Icons.Rounded.Kitchen
    "pantry" -> Icons.Rounded.Inventory2
    "cellar" -> Icons.Rounded.WineBar
    "freezer" -> Icons.Rounded.AcUnit
    "shelf" -> Icons.Rounded.Storage
    else -> Icons.Rounded.Storefront
}

@Composable
fun spaceDefaultName(iconKey: String): String = stringResource(
    when (iconKey) {
        "fridge" -> R.string.space_default_fridge_name
        "pantry" -> R.string.space_default_pantry_name
        "cellar" -> R.string.space_default_cellar_name
        "freezer" -> R.string.space_default_freezer_name
        "shelf" -> R.string.space_default_shelf_name
        else -> R.string.space_default_other_name
    }
)

@Composable
fun spaceDefaultDescription(iconKey: String): String = stringResource(
    when (iconKey) {
        "fridge" -> R.string.space_desc_fridge
        "pantry" -> R.string.space_desc_pantry
        "cellar" -> R.string.space_desc_cellar
        "freezer" -> R.string.space_desc_freezer
        "shelf" -> R.string.space_desc_shelf
        else -> R.string.space_desc_other
    }
)

fun spaceAccentFor(iconKey: String): Color = when (iconKey) {
    "fridge" -> Color(0xFF2B7A78)
    "pantry" -> Color(0xFFB37914)
    "cellar" -> Color(0xFF9B3B2B)
    "freezer" -> Color(0xFF2E6FA3)
    "shelf" -> Color(0xFF4A6B4E)
    else -> Color(0xFF6B5B45)
}

fun formatQty(quantity: Double, unit: String): String {
    val canonical = Units.canonical(unit)
    if (canonical == Units.QB) return Units.QB
    return "${formatNumber(quantity, canonical)} $canonical"
}

private val cookingFractions = listOf(
    1.0 / 16.0 to "1/16",
    1.0 / 10.0 to "1/10",
    1.0 / 8.0 to "1/8",
    1.0 / 6.0 to "1/6",
    1.0 / 5.0 to "1/5",
    1.0 / 4.0 to "1/4",
    1.0 / 3.0 to "1/3",
    3.0 / 8.0 to "3/8",
    2.0 / 5.0 to "2/5",
    1.0 / 2.0 to "1/2",
    3.0 / 5.0 to "3/5",
    2.0 / 3.0 to "2/3",
    5.0 / 8.0 to "5/8",
    3.0 / 4.0 to "3/4",
    4.0 / 5.0 to "4/5",
    5.0 / 6.0 to "5/6",
    7.0 / 8.0 to "7/8",
    9.0 / 10.0 to "9/10"
)

private fun formatNumber(value: Double, unit: String): String {
    // Weights and volumes are clearer as decimals (0,5 g); kitchen units keep fractions.
    if (Units.isMeasurement(unit)) {
        return if (value % 1.0 == 0.0) value.toInt().toString()
        else String.format(java.util.Locale.getDefault(), "%.1f", value)
    }

    val rounded = Math.round(value * 1000.0) / 1000.0
    if (rounded % 1.0 == 0.0) return rounded.toInt().toString()

    val whole = kotlin.math.floor(rounded).toInt()
    val fraction = rounded - whole
    val match = cookingFractions.minByOrNull { (fractionValue, _) ->
        kotlin.math.abs(fractionValue - fraction)
    }
    if (match != null && kotlin.math.abs(match.first - fraction) <= 0.015) {
        return if (whole > 0) "$whole ${match.second}" else match.second
    }

    return String.format(java.util.Locale.getDefault(), "%.1f", rounded)
}

// Pantry items track "confezioni × formato" (packages × size of one package).
// Examples: 1 × 1 L -> "1 L", 6 × 1 L -> "6 × 1 L", 3 × 500 g -> "3 × 500 g".
fun formatPantryQuantity(quantity: Double, packageSize: Double, unit: String): String {
    val canonical = Units.canonical(unit)
    if (canonical == Units.QB) return Units.QB
    val countStr = formatNumber(quantity, canonical)
    val sizeStr = formatNumber(packageSize, canonical)
    return when {
        canonical == Units.PIECE -> "$countStr pz"
        quantity == 1.0 -> "$sizeStr $canonical"
        else -> "$countStr × $sizeStr $canonical"
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddSpaceDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, iconKey: String) -> Unit,
    initialName: String = "",
    initialDescription: String = "",
    initialIconKey: String = "shelf",
    title: String? = null,
    confirmLabel: String? = null
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }
    var selectedIconKey by remember(initialIconKey) { mutableStateOf(initialIconKey) }

    val iconOptions = listOf(
        "fridge" to stringResource(R.string.space_chip_fridge),
        "pantry" to stringResource(R.string.space_chip_pantry),
        "cellar" to stringResource(R.string.space_chip_cellar),
        "freezer" to stringResource(R.string.space_chip_freezer),
        "shelf" to stringResource(R.string.space_chip_shelf),
        "other" to stringResource(R.string.space_chip_other)
    )
    val presetNames = mapOf(
        "fridge" to stringResource(R.string.space_default_fridge_name),
        "pantry" to stringResource(R.string.space_default_pantry_name),
        "cellar" to stringResource(R.string.space_default_cellar_name),
        "freezer" to stringResource(R.string.space_default_freezer_name),
        "shelf" to stringResource(R.string.space_default_shelf_name),
        "other" to stringResource(R.string.space_default_other_name)
    )
    val defaultDescriptions = mapOf(
        "fridge" to stringResource(R.string.space_desc_fridge),
        "pantry" to stringResource(R.string.space_desc_pantry),
        "cellar" to stringResource(R.string.space_desc_cellar),
        "freezer" to stringResource(R.string.space_desc_freezer),
        "shelf" to stringResource(R.string.space_desc_shelf),
        "other" to stringResource(R.string.space_desc_other)
    )

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title ?: stringResource(R.string.space_new_title),
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.update_close)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text(stringResource(R.string.space_name_label)) },
                singleLine = true,
                keyboardOptions = SentenceCaseKeyboardOptions,
                trailingIcon = {
                    ClearTextTrailingIcon(name) { name = "" }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_space_name_input")
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(60) },
                label = { Text(stringResource(R.string.space_description_label)) },
                singleLine = true,
                keyboardOptions = SentenceCaseKeyboardOptions,
                trailingIcon = {
                    ClearTextTrailingIcon(description) { description = "" }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_space_description_input")
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.space_icon_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                iconOptions.forEach { (key, label) ->
                    DispensaFilterChip(
                        selected = selectedIconKey == key,
                        onClick = {
                            selectedIconKey = key
                            if (name.isBlank()) {
                                name = presetNames[key].orEmpty()
                            }
                        },
                        label = { Text(label) },
                        leadingIcon = {
                            Icon(
                                imageVector = spaceIconFor(key),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = {
                    onConfirm(
                        name.trim(),
                        description.trim().ifBlank { defaultDescriptions[selectedIconKey].orEmpty() },
                        selectedIconKey
                    )
                },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LocalDispensaAccent.current,
                    contentColor = LocalOnDispensaAccent.current
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_add_space_button")
            ) {
                Text(confirmLabel ?: stringResource(R.string.space_create))
            }
        }
    }
}

/** Maps the canonical Italian category stored on items to the current UI language. */
@Composable
fun categoryLabel(category: String): String = when (category) {
    "Freschi & Frigo" -> stringResource(R.string.cat_fresh)
    "Surgelati" -> stringResource(R.string.cat_frozen)
    "Bevande" -> stringResource(R.string.cat_drinks)
    "Frutta & Verdura" -> stringResource(R.string.cat_produce)
    "Dispensa" -> stringResource(R.string.cat_pantry)
    else -> category
}
