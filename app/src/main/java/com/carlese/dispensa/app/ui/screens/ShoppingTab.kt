package com.carlese.dispensa.app.ui.screens

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.LocalContext
import com.carlese.dispensa.app.data.repository.FrequentProductsStore
import com.carlese.dispensa.app.data.model.StorageSpace
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.model.ShoppingItem
import com.carlese.dispensa.app.ui.components.ClearTextTrailingIcon
import com.carlese.dispensa.app.ui.components.SentenceCaseKeyboardOptions
import com.carlese.dispensa.app.ui.components.formatQty
import com.carlese.dispensa.app.ui.theme.FreshGreen
import com.carlese.dispensa.app.ui.viewmodel.HouseDashboardData
import com.carlese.dispensa.app.ui.viewmodel.SmartShoppingSuggestion
import com.carlese.dispensa.app.ui.components.TabHeaderCard
import com.carlese.dispensa.app.ui.components.TabHeaderIcon
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShoppingTab(
    data: HouseDashboardData,
    onAddManualShoppingItem: (String, Double, String, Double) -> Unit,
    onAcceptSuggestion: (SmartShoppingSuggestion) -> Unit,
    onToggleChecked: (ShoppingItem) -> Unit,
    onDeleteShoppingItem: (ShoppingItem) -> Unit,
    onUpdateShoppingItem: (ShoppingItem) -> Unit,
    onMoveToPantry: (List<ShoppingItem>, String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var shoppingActionsTarget by remember { mutableStateOf<ShoppingItem?>(null) }
    var pantrySelection by remember { mutableStateOf<List<ShoppingItem>?>(null) }
    val activeItems = data.shoppingItems.filter { !it.checked }
    val doneItems = data.shoppingItems.filter { it.checked }
    val totalItems = data.shoppingItems.size
    val completedItems = doneItems.size
    val completionRatio = if (totalItems == 0) 0f else completedItems.toFloat() / totalItems
    val allDone = totalItems > 0 && completedItems == totalItems

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TabHeaderCard(
                title = stringResource(R.string.screen_shopping_title),
                subtitle = stringResource(R.string.shopping_shared_with, data.activeHouse?.name ?: stringResource(R.string.house_your_house)),
                icon = { TabHeaderIcon(Icons.Rounded.ShoppingCart) }
            )
        }

        if (totalItems > 0) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                            LinearProgressIndicator(
                                progress = { completionRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (allDone) FreshGreen else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                gapSize = 0.dp,
                                drawStopIndicator = {}
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (allDone) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = FreshGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = if (allDone) {
                                        stringResource(R.string.shopping_completed_progress, completedItems, totalItems)
                                    } else {
                                        stringResource(R.string.shopping_progress, completedItems, totalItems)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (allDone) FreshGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (allDone) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                    
                    }
                }
            }
        }

        // Smart Suggestions Banner (Expiring / Expired / Low Stock)
        if (data.smartSuggestions.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.shopping_smart_suggestions),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.shopping_suggestions_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            data.smartSuggestions.forEach { suggestion ->
                                SuggestionChip(
                                    onClick = { onAcceptSuggestion(suggestion) },
                                    label = {
                                        Text("+ ${suggestion.name} (${suggestion.reasonLabel})")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (data.shoppingItems.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingCart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.shopping_empty_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.shopping_empty_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        } else {
            item(key = "shopping_list_card") {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        if (activeItems.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.shopping_list_section),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                activeItems.forEach { item ->
                                    ShoppingItemRow(
                                        item = item,
                                        onToggle = { onToggleChecked(item) },
                                        onOpenActions = { shoppingActionsTarget = item }
                                    )
                                }
                            }
                        }
                        if (doneItems.isNotEmpty()) {
                            if (activeItems.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                            Text(
                                text = stringResource(R.string.shopping_done_section),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { pantrySelection = doneItems },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.shopping_add_to_pantry))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                doneItems.forEach { item ->
                                    ShoppingItemRow(
                                        item = item,
                                        onToggle = { onToggleChecked(item) },
                                        onOpenActions = { shoppingActionsTarget = item }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("shopping_add_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.shopping_add_to_list))
        }
    }

    if (showAddDialog) {
        ShoppingAddDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, quantity, unit, packageSize ->
                onAddManualShoppingItem(name, quantity, unit, packageSize)
                showAddDialog = false
            }
        )
    }

    editingItem?.let { item ->
        ShoppingItemEditDialog(
            item = item,
            onDismiss = { editingItem = null },
            onConfirm = { updated ->
                onUpdateShoppingItem(updated)
                editingItem = null
            }
        )
    }

    shoppingActionsTarget?.let { item ->
        ContextActionsSheet(
            title = item.name,
            subtitle = formatQty(item.quantity, item.unit),
            icon = Icons.Rounded.ShoppingCart,
            actions = buildList {
                add(
                    ContextAction(
                        icon = Icons.Rounded.Edit,
                        label = stringResource(R.string.action_edit_product)
                    ) { editingItem = item }
                )
                if (item.checked) {
                    add(
                        ContextAction(
                            icon = Icons.Rounded.ShoppingCart,
                            label = stringResource(R.string.shopping_move_to_pantry)
                        ) { pantrySelection = listOf(item) }
                    )
                }
                add(
                    ContextAction(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.shopping_remove_from_list),
                        destructive = true
                    ) { onDeleteShoppingItem(item) }
                )
            },
            onDismiss = { shoppingActionsTarget = null }
        )
    }

    pantrySelection?.let { selection ->
        MoveToPantryDialog(
            items = selection,
            spaces = data.spaces,
            onDismiss = { pantrySelection = null },
            onConfirm = { selected, spaceId ->
                onMoveToPantry(selected, spaceId)
                pantrySelection = null
            }
        )
    }
}

@Composable
private fun ShoppingAddDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Double, String, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("1") }
    var packageSizeText by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("pz") }
    var unitExpanded by remember { mutableStateOf(false) }
    val units = listOf("pz", "g", "kg", "L", "ml")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.shopping_add_to_list)) },
        text = {
            Column {
                val context = androidx.compose.ui.platform.LocalContext.current
                val frequent = remember { FrequentProductsStore.top(context, 5) }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text(stringResource(R.string.label_name)) },
                    placeholder = { Text(stringResource(R.string.shopping_example_product)) },
                    singleLine = true,
                    keyboardOptions = SentenceCaseKeyboardOptions,
                    trailingIcon = {
                        ClearTextTrailingIcon(name) { name = "" }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shopping_add_dialog_input")
                )
                if (frequent.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.shopping_frequent),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        frequent.forEach { suggestion ->
                            SuggestionChip(
                                onClick = {
                                    name = suggestion.name
                                    quantityText = if (suggestion.quantity % 1.0 == 0.0) {
                                        suggestion.quantity.toInt().toString()
                                    } else {
                                        suggestion.quantity.toString()
                                    }
                                    unit = suggestion.unit
                                    packageSizeText = if (suggestion.packageSize % 1.0 == 0.0) {
                                        suggestion.packageSize.toInt().toString()
                                    } else {
                                        suggestion.packageSize.toString()
                                    }
                                },
                                label = { Text(suggestion.name) }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = packageSizeText,
                        onValueChange = { input ->
                            packageSizeText = input.filter { it.isDigit() || it == '.' || it == ',' }
                        },
                        label = { Text(stringResource(R.string.product_size_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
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
                            label = { Text(stringResource(R.string.label_unit)) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = unitExpanded,
                            onDismissRequest = { unitExpanded = false }
                        ) {
                            units.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        unit = option
                                        unitExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { input ->
                        quantityText = input.filter { it.isDigit() || it == '.' || it == ',' }
                    },
                    label = { Text(stringResource(R.string.label_quantity)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        name.trim(),
                        quantityText.replace(',', '.').toDoubleOrNull()?.coerceIn(0.1, 10000.0) ?: 1.0,
                        unit,
                        packageSizeText.replace(',', '.').toDoubleOrNull()?.coerceIn(0.1, 10000.0) ?: 1.0
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("shopping_add_dialog_confirm")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.update_cancel))
            }
        }
    )
}

@Composable
private fun MoveToPantryDialog(
    items: List<ShoppingItem>,
    spaces: List<StorageSpace>,
    onDismiss: () -> Unit,
    onConfirm: (List<ShoppingItem>, String) -> Unit
) {
    val initialSelected = remember(items) { items.map { it.id }.toSet() }
    var selectedIds by remember(items) { mutableStateOf(initialSelected) }
    var spaceId by remember(spaces) { mutableStateOf(spaces.firstOrNull()?.id.orEmpty()) }
    var spaceExpanded by remember { mutableStateOf(false) }
    val selectedSpace = spaces.firstOrNull { it.id == spaceId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.shopping_add_to_pantry)) },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.shopping_select_products),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            selectedIds = if (selectedIds.size == items.size) {
                                emptySet()
                            } else {
                                items.map { it.id }.toSet()
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.shopping_select_all),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    items.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedIds = if (item.id in selectedIds) {
                                        selectedIds - item.id
                                    } else {
                                        selectedIds + item.id
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.id in selectedIds,
                                onCheckedChange = { checked ->
                                    selectedIds = if (checked) selectedIds + item.id else selectedIds - item.id
                                }
                            )
                            Text(
                                text = "${item.name} · ${formatQty(item.quantity, item.unit)}",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.shopping_choose_space),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.height(6.dp))
                ExposedDropdownMenuBox(
                    expanded = spaceExpanded,
                    onExpandedChange = { spaceExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedSpace?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = spaceExpanded)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = spaceExpanded,
                        onDismissRequest = { spaceExpanded = false }
                    ) {
                        spaces.forEach { space ->
                            DropdownMenuItem(
                                text = { Text(space.name) },
                                onClick = {
                                    spaceId = space.id
                                    spaceExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        items.filter { it.id in selectedIds },
                        spaceId
                    )
                },
                enabled = selectedIds.isNotEmpty() && spaceId.isNotBlank()
            ) {
                Text(stringResource(R.string.shopping_move_count, selectedIds.size))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.update_cancel))
            }
        }
    )
}

@Composable
private fun ShoppingItemRow(
    item: ShoppingItem,
    onToggle: () -> Unit,
    onOpenActions: () -> Unit
) {
    val reasonLabel = when (item.sourceReason) {
        "EXPIRING" -> stringResource(R.string.filter_expiring)
        "LOW_STOCK" -> stringResource(R.string.shopping_source_low_stock)
        "AI_RECIPE" -> stringResource(R.string.shopping_source_ai_recipe)
        "PLANNING" -> stringResource(R.string.nav_planning)
        "RESTOCK" -> stringResource(R.string.shopping_source_pantry)
        else -> null
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.checked) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onToggle, onLongClick = onOpenActions)
            .testTag("shopping_item_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (item.checked) {
                        Icons.Rounded.CheckCircle
                    } else {
                        Icons.Rounded.RadioButtonUnchecked
                    },
                    contentDescription = if (item.checked) stringResource(R.string.shopping_deselect) else stringResource(R.string.shopping_mark_bought),
                    tint = if (item.checked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (item.checked) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (reasonLabel != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = reasonLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = formatQty(item.quantity, item.unit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            IconButton(
                onClick = onOpenActions,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("shopping_actions_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.action_product_actions),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShoppingItemEditDialog(
    item: ShoppingItem,
    onDismiss: () -> Unit,
    onConfirm: (ShoppingItem) -> Unit
) {
    var name by remember(item.id) { mutableStateOf(item.name) }
    var quantityText by remember(item.id) {
        mutableStateOf(
            if (item.quantity % 1.0 == 0.0) item.quantity.toInt().toString()
            else item.quantity.toString()
        )
    }
    var unit by remember(item.id) { mutableStateOf(item.unit) }
    var unitExpanded by remember { mutableStateOf(false) }
    var packageSizeText by remember(item.id) {
        mutableStateOf(
            if (item.packageSize % 1.0 == 0.0) item.packageSize.toInt().toString()
            else item.packageSize.toString()
        )
    }
    val units = listOf("pz", "g", "kg", "L", "ml")
    val unitOptions = if (unit in units) units else units + unit

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_edit_product)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text(stringResource(R.string.label_name)) },
                    singleLine = true,
                    keyboardOptions = SentenceCaseKeyboardOptions,
                    trailingIcon = {
                        ClearTextTrailingIcon(name) { name = "" }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shopping_edit_name")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { input ->
                            quantityText = input.filter { it.isDigit() || it == '.' || it == ',' }
                        },
                        label = { Text(stringResource(R.string.label_quantity)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        trailingIcon = {
                            ClearTextTrailingIcon(quantityText) { quantityText = "" }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = packageSizeText,
                        onValueChange = { input ->
                            packageSizeText = input.filter { it.isDigit() || it == '.' || it == ',' }
                        },
                        label = { Text(stringResource(R.string.product_size_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                ExposedDropdownMenuBox(
                    expanded = unitExpanded,
                    onExpandedChange = { unitExpanded = it }
                ) {
                    OutlinedTextField(
                        value = unit,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.label_unit)) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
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
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedQty = quantityText.replace(',', '.').toDoubleOrNull()
                        ?.coerceIn(0.1, 10000.0)
                        ?: item.quantity
                    val parsedSize = packageSizeText.replace(',', '.').toDoubleOrNull()
                        ?.coerceIn(0.1, 10000.0)
                        ?: item.packageSize
                    onConfirm(
                        item.copy(
                            name = name.trim(),
                            quantity = parsedQty,
                            unit = unit,
                            packageSize = parsedSize
                        )
                    )
                },
                enabled = name.trim().isNotEmpty()
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_cancel)) }
        }
    )
}
