package com.carlese.dispensa.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.data.model.StorageSpace
import com.carlese.dispensa.app.data.remote.ScannedProductLookup
import com.carlese.dispensa.app.ui.components.ClearTextTrailingIcon
import com.carlese.dispensa.app.ui.components.SentenceCaseKeyboardOptions
import com.carlese.dispensa.app.ui.components.productEmojiFor
import com.carlese.dispensa.app.ui.components.spaceDefaultName
import com.carlese.dispensa.app.ui.components.spaceIconFor
import com.carlese.dispensa.app.util.ProductNameShortener
import com.carlese.dispensa.app.util.DateUtils
import androidx.compose.ui.res.stringResource
import com.carlese.dispensa.app.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductFormSheet(
    houseId: String,
    spaces: List<StorageSpace>,
    initialItem: PantryItem? = null,
    scannedLookup: ScannedProductLookup? = null,
    defaultSpaceId: String? = null,
    onDismiss: () -> Unit,
    onSave: (PantryItem) -> Unit,
    onScanBarcodeClick: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val matchedSpaceId = remember(scannedLookup, initialItem, defaultSpaceId, spaces) {
        initialItem?.spaceId?.takeIf { id -> spaces.any { it.id == id } }
            ?: scannedLookup?.let { lookup ->
                spaces.firstOrNull { it.iconKey == lookup.suggestedSpaceIconKey }?.id
            }
            ?: defaultSpaceId?.takeIf { id -> spaces.any { it.id == id } }
            ?: spaces.firstOrNull()?.id.orEmpty()
    }

    var name by remember {
        mutableStateOf(
            initialItem?.name
                ?: ProductNameShortener.shorten(scannedLookup?.name, maxLength = 40)
        )
    }
    var brand by remember {
        mutableStateOf(initialItem?.brand ?: scannedLookup?.brand.orEmpty())
    }
    var barcode by remember {
        mutableStateOf(initialItem?.barcode ?: scannedLookup?.barcode.orEmpty())
    }
    var spaceId by remember { mutableStateOf(matchedSpaceId) }
    var quantity by remember {
        mutableDoubleStateOf(initialItem?.quantity ?: 1.0)
    }
    var packageSize by remember {
        mutableDoubleStateOf(initialItem?.packageSize ?: scannedLookup?.quantity ?: 1.0)
    }
    var unit by remember {
        mutableStateOf(initialItem?.unit ?: scannedLookup?.unit ?: "pz")
    }
    var minQuantity by remember {
        mutableDoubleStateOf(initialItem?.minQuantity ?: 0.0)
    }
    var expirationEpochDay by remember {
        mutableLongStateOf(initialItem?.expirationEpochDay ?: -1L)
    }
    var notes by remember { mutableStateOf(initialItem?.notes.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var spaceExpanded by remember { mutableStateOf(false) }
    var unitExpanded by remember { mutableStateOf(false) }
    var quantityExpanded by remember { mutableStateOf(false) }
    var stockExpanded by remember { mutableStateOf(false) }
    var isCustomQuantity by remember {
        mutableStateOf(!(quantity % 1.0 == 0.0 && quantity in 1.0..9.0))
    }
    var quantityText by remember {
        mutableStateOf(
            if (quantity % 1.0 == 0.0) quantity.toInt().toString() else quantity.toString()
        )
    }
    var packageSizeText by remember {
        mutableStateOf(
            if (packageSize % 1.0 == 0.0) packageSize.toInt().toString() else packageSize.toString()
        )
    }

    val units = listOf("pz", "g", "kg", "L", "ml")
    val unitOptions = remember(unit) { if (unit in units) units else units + unit }
    val quickStaples = listOf(
        "Latte" to "fridge",
        "Uova" to "fridge",
        "Pasta" to "pantry",
        "Passata" to "pantry",
        "Mozzarella" to "fridge",
        "Pane" to "pantry",
        "Mele" to "fridge",
        "Olio EVO" to "pantry"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialItem != null) stringResource(R.string.action_edit_product) else stringResource(R.string.fab_add_product),
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Chiudi")
                }
            }

            if (scannedLookup != null) {
                Surface(
                    color = if (scannedLookup.found) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (scannedLookup.found) {
                                stringResource(R.string.product_form_recognized, scannedLookup.barcode)
                            } else {
                                stringResource(R.string.product_form_scanned_manual, scannedLookup.barcode)
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else if (initialItem == null) {
                OutlinedButton(
                    onClick = onScanBarcodeClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 10.dp)
                        .testTag("sheet_scan_barcode_button")
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.product_form_scan_instead))
                }

                Text(
                    text = stringResource(R.string.product_form_quick_add),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    quickStaples.forEach { (staple, spaceKey) ->
                        SuggestionChip(
                            onClick = {
                                name = staple
                                spaces.firstOrNull { it.iconKey == spaceKey }?.let { spaceId = it.id }
                            },
                            label = { Text(staple) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(80) },
                label = { Text(stringResource(R.string.product_name_label)) },
                placeholder = { Text(stringResource(R.string.product_name_placeholder)) },
                leadingIcon = {
                    Text(productEmojiFor(name, initialItem?.category ?: "Dispensa"))
                },
                singleLine = true,
                keyboardOptions = SentenceCaseKeyboardOptions,
                trailingIcon = {
                    ClearTextTrailingIcon(name) { name = "" }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input")
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.product_space_question),
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(modifier = Modifier.height(6.dp))
            val selectedSpace = spaces.firstOrNull { it.id == spaceId }
            ExposedDropdownMenuBox(
                expanded = spaceExpanded,
                onExpandedChange = { spaceExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedSpace
                        ?.let { sp -> sp.name.ifBlank { spaceDefaultName(sp.iconKey) } }
                        ?: stringResource(R.string.product_choose_space),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Spazio") },
                    leadingIcon = selectedSpace?.let { sp ->
                        {
                            Icon(
                                imageVector = spaceIconFor(sp.iconKey),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = spaceExpanded)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("space_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = spaceExpanded,
                    onDismissRequest = { spaceExpanded = false }
                ) {
                    spaces.forEach { sp ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(sp.name.ifBlank { spaceDefaultName(sp.iconKey) })
                                    if (sp.description.isNotBlank()) {
                                        Text(
                                            text = sp.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = spaceIconFor(sp.iconKey),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                spaceId = sp.id
                                spaceExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = packageSizeText,
                    onValueChange = { input ->
                        packageSizeText = input.filter { it.isDigit() || it == '.' || it == ',' }
                    },
                    label = { Text(stringResource(R.string.product_size_label)) },
                    placeholder = { Text("Es. 1") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    trailingIcon = {
                        ClearTextTrailingIcon(packageSizeText) { packageSizeText = "" }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("package_size_input")
                )
                ExposedDropdownMenuBox(
                    expanded = unitExpanded,
                    onExpandedChange = { unitExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = unit,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.product_unit_label)) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("unit_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = unitExpanded,
                        onDismissRequest = { unitExpanded = false }
                    ) {
                        unitOptions.forEach { u ->
                            DropdownMenuItem(
                                text = { Text(u) },
                                onClick = {
                                    unit = u
                                    unitExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            ExposedDropdownMenuBox(
                expanded = quantityExpanded,
                onExpandedChange = { quantityExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = if (isCustomQuantity) "Personalizzata" else "${quantity.toInt()}",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.label_quantity)) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = quantityExpanded)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("quantity_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = quantityExpanded,
                    onDismissRequest = { quantityExpanded = false }
                ) {
                    (1..9).forEach { n ->
                        DropdownMenuItem(
                            text = { Text("$n") },
                            onClick = {
                                quantity = n.toDouble()
                                quantityText = "$n"
                                isCustomQuantity = false
                                quantityExpanded = false
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.product_qty_custom)) },
                        onClick = {
                            isCustomQuantity = true
                            quantityExpanded = false
                        }
                    )
                }
            }
            if (isCustomQuantity) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { input ->
                        quantityText = input.filter { it.isDigit() || it == '.' || it == ',' }
                    },
                    label = { Text(stringResource(R.string.product_custom_qty)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    trailingIcon = {
                        ClearTextTrailingIcon(quantityText) { quantityText = "" }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quantity_input")
                )
            }

            ExposedDropdownMenuBox(
                expanded = stockExpanded,
                onExpandedChange = { stockExpanded = it }
            ) {
                OutlinedTextField(
                    value = if (minQuantity <= 0.0) {
                        stringResource(R.string.product_stock_off)
                    } else {
                        minQuantity.toInt().toString()
                    },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.product_stock_warning)) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = stockExpanded)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(
                            type = ExposedDropdownMenuAnchorType.PrimaryNotEditable
                        )
                )
                ExposedDropdownMenu(
                    expanded = stockExpanded,
                    onDismissRequest = { stockExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.product_stock_off)) },
                        onClick = {
                            minQuantity = 0.0
                            stockExpanded = false
                        }
                    )
                    (1..9).forEach { threshold ->
                        DropdownMenuItem(
                            text = { Text(threshold.toString()) },
                            onClick = {
                                minQuantity = threshold.toDouble()
                                stockExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.product_expiry_date),
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_expiration_date_button")
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (expirationEpochDay < 0L) {
                            stringResource(R.string.product_choose_expiry)
                        } else {
                            DateUtils.formatEpochDay(expirationEpochDay)
                        }
                    )
                }
                if (expirationEpochDay >= 0L) {
                    TextButton(onClick = { expirationEpochDay = -1L }) {
                        Text(stringResource(R.string.planning_remove))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it.take(60) },
                    label = { Text(stringResource(R.string.product_brand_label)) },
                    singleLine = true,
                    keyboardOptions = SentenceCaseKeyboardOptions,
                    trailingIcon = {
                        ClearTextTrailingIcon(brand) { brand = "" }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it.take(40) },
                    label = { Text(stringResource(R.string.product_barcode_label)) },
                    singleLine = true,
                    trailingIcon = {
                        ClearTextTrailingIcon(barcode) { barcode = "" }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(200) },
                label = { Text(stringResource(R.string.product_notes_label)) },
                placeholder = { Text(stringResource(R.string.product_notes_placeholder)) },
                singleLine = true,
                keyboardOptions = SentenceCaseKeyboardOptions,
                trailingIcon = {
                    ClearTextTrailingIcon(notes) { notes = "" }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    val parsedQty = if (isCustomQuantity) {
                        quantityText.replace(',', '.')
                            .toDoubleOrNull()
                            ?.coerceIn(1.0, 10000.0)
                            ?: quantity.coerceIn(1.0, 10000.0)
                    } else {
                        quantity.coerceIn(1.0, 10000.0)
                    }
                    val parsedSize = packageSizeText.replace(',', '.')
                        .toDoubleOrNull()
                        ?.coerceIn(0.1, 10000.0)
                        ?: packageSize.coerceIn(0.1, 10000.0)
                    val targetSpaceId = spaceId.ifBlank { spaces.firstOrNull()?.id.orEmpty() }
                    val targetSpace = spaces.firstOrNull { it.id == targetSpaceId }
                    val savedCategory = initialItem?.category
                        ?: scannedLookup?.category
                        ?: when (targetSpace?.iconKey) {
                            "fridge" -> "Freschi & Frigo"
                            "freezer" -> "Surgelati"
                            "cellar" -> "Bevande"
                            else -> "Dispensa"
                        }
                    val newItem = (initialItem ?: PantryItem()).copy(
                        houseId = houseId,
                        spaceId = targetSpaceId,
                        name = name.trim(),
                        brand = brand.trim().takeIf { it.isNotEmpty() },
                        barcode = barcode.trim().takeIf { it.isNotEmpty() },
                        category = savedCategory,
                        quantity = parsedQty,
                        unit = unit,
                        packageSize = parsedSize,
                        minQuantity = minQuantity,
                        expirationEpochDay = expirationEpochDay,
                        notes = notes.trim().takeIf { it.isNotEmpty() },
                        imageUrl = initialItem?.imageUrl ?: scannedLookup?.imageUrl
                    )
                    onSave(newItem)
                },
                enabled = name.trim().isNotEmpty() && spaceId.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_product_button")
            ) {
                Text(
                    text = if (initialItem != null) stringResource(R.string.product_save_changes) else stringResource(R.string.product_add_to_house),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = if (expirationEpochDay >= 0L) {
            DateUtils.epochDayToUtcMillis(expirationEpochDay)
        } else {
            DateUtils.epochDayToUtcMillis(DateUtils.todayEpochDay() + 7L)
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            expirationEpochDay = DateUtils.utcMillisToEpochDay(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Conferma")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Annulla")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
