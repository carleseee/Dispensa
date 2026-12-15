package com.carlese.dispensa.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import com.carlese.dispensa.app.data.repository.FrequentProductsStore
import com.carlese.dispensa.app.data.model.StorageSpace
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import com.carlese.dispensa.app.ui.icons.ShoppingListIcon
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Restaurant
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
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.model.SavedRecipe
import com.carlese.dispensa.app.data.model.ShoppingItem
import com.carlese.dispensa.app.data.model.ShoppingList
import com.carlese.dispensa.app.ui.components.ClearTextTrailingIcon
import com.carlese.dispensa.app.ui.components.DispensaFilterChip
import com.carlese.dispensa.app.ui.components.FabPopup
import com.carlese.dispensa.app.ui.components.detectQuickDragGesturesAfterLongPress
import com.carlese.dispensa.app.ui.components.FormPopup
import com.carlese.dispensa.app.ui.components.LabeledField
import com.carlese.dispensa.app.ui.components.SentenceCaseKeyboardOptions
import com.carlese.dispensa.app.ui.components.SwipeActionRow
import com.carlese.dispensa.app.ui.components.spaceDefaultName
import com.carlese.dispensa.app.ui.components.spaceIconFor
import com.carlese.dispensa.app.ui.components.formatQty
import com.carlese.dispensa.app.util.Units
import com.carlese.dispensa.app.util.RecipeShoppingLinks
import com.carlese.dispensa.app.ui.theme.FreshGreen
import com.carlese.dispensa.app.ui.theme.LocalDispensaAccent
import com.carlese.dispensa.app.ui.theme.LocalOnDispensaAccent
import com.carlese.dispensa.app.ui.viewmodel.HouseDashboardData
import com.carlese.dispensa.app.util.withCapitalInitial
import com.carlese.dispensa.app.ui.viewmodel.SmartShoppingSuggestion
import com.carlese.dispensa.app.ui.components.TabHeaderCard
import com.carlese.dispensa.app.ui.components.TabHeaderIcon
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShoppingTab(
    data: HouseDashboardData,
    selectedListId: String,
    onSelectList: (String) -> Unit,
    onAddManualShoppingItem: (String, Double, String, Double, String, String) -> Unit,
    onAcceptSuggestion: (SmartShoppingSuggestion, String) -> Unit,
    onToggleChecked: (ShoppingItem) -> Unit,
    onDeleteShoppingItem: (ShoppingItem) -> Unit,
    onDeleteShoppingItems: (List<ShoppingItem>) -> Unit,
    onUpdateShoppingItem: (ShoppingItem) -> Unit,
    onMoveToPantry: (List<ShoppingItem>, String) -> Unit,
    onRemoveCompleted: (List<ShoppingItem>) -> Unit,
    onMoveShoppingItems: (List<ShoppingItem>, String) -> Unit,
    onReorderShoppingItems: (List<ShoppingItem>) -> Unit,
    onCreateList: (String, Int) -> Unit,
    onRenameList: (ShoppingList, String) -> Unit,
    onReorderLists: (List<ShoppingList>) -> Unit,
    onDeleteList: (ShoppingList, ShoppingList?, List<ShoppingItem>, Boolean) -> Unit,
    addRequestToken: Int = 0,
    onAddRequestConsumed: () -> Unit = {},
    listsRequestToken: Int = 0,
    onListsRequestConsumed: () -> Unit = {},
    onOpenRecipe: (String) -> Unit = {}
) {
    val activeListId = selectedListId.takeIf { it.isNotBlank() } ?: "default"
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var showListsSheet by remember { mutableStateOf(false) }
    var nameDialogList by remember { mutableStateOf<ShoppingList?>(null) }
    var showNameDialog by remember { mutableStateOf(false) }
    var listNameDraft by remember { mutableStateOf("") }
    var deletingList by remember { mutableStateOf<ShoppingList?>(null) }
    var movingItem by remember { mutableStateOf<ShoppingItem?>(null) }
    LaunchedEffect(addRequestToken) {
        if (addRequestToken > 0) {
            showAddDialog = true
            onAddRequestConsumed()
        }
    }
    LaunchedEffect(listsRequestToken) {
        if (listsRequestToken > 0) {
            showListsSheet = true
            onListsRequestConsumed()
        }
    }
    var shoppingActionsTarget by remember { mutableStateOf<ShoppingItem?>(null) }
    var recipePickerTarget by remember {
        mutableStateOf<Pair<ShoppingItem, List<SavedRecipe>>?>(null)
    }
    var pantrySelection by remember { mutableStateOf<List<ShoppingItem>?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedItemIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var draggingListId by remember { mutableStateOf<String?>(null) }
    var dragOffsetX by remember { mutableStateOf(0f) }
    var dragPreviewOrder by remember { mutableStateOf<List<ShoppingList>?>(null) }
    var pendingOrderIds by remember { mutableStateOf<List<String>?>(null) }
    val chipWidths = remember { mutableStateMapOf<String, Int>() }
    val chipSpacingPx = with(LocalDensity.current) { 8.dp.toPx() }
    val listChipsScrollState = rememberScrollState()
    val listHaptics = LocalHapticFeedback.current
    val displayedLists = dragPreviewOrder ?: data.shoppingLists
    // The pointer-input block outlives recompositions: read the latest list
    // through a State instead of capturing this parameter by value.
    val latestLists by rememberUpdatedState(data.shoppingLists)

    // Keep the dragged order visible until Firestore emits the saved one.
    LaunchedEffect(data.shoppingLists, pendingOrderIds) {
        val pending = pendingOrderIds ?: return@LaunchedEffect
        if (data.shoppingLists.map { it.id } == pending) {
            dragPreviewOrder = null
            pendingOrderIds = null
        }
    }
    LaunchedEffect(pendingOrderIds) {
        if (pendingOrderIds == null) return@LaunchedEffect
        delay(2500)
        if (pendingOrderIds != null) {
            dragPreviewOrder = null
            pendingOrderIds = null
        }
    }
    val listItems = data.shoppingItems.filter {
        it.listId.ifBlank { "default" } == activeListId
    }
    var draggingItemId by remember { mutableStateOf<String?>(null) }
    var itemDragOffset by remember { mutableStateOf(0f) }
    var itemDragPreviewOrder by remember { mutableStateOf<List<ShoppingItem>?>(null) }
    var pendingItemOrderIds by remember { mutableStateOf<List<String>?>(null) }
    val itemHeights = remember { mutableStateMapOf<String, Int>() }
    val itemSpacingPx = with(LocalDensity.current) { 10.dp.toPx() }
    LaunchedEffect(activeListId) {
        selectionMode = false
        selectedItemIds = emptySet()
        showBulkDeleteConfirm = false
        draggingItemId = null
        itemDragOffset = 0f
        itemDragPreviewOrder = null
        pendingItemOrderIds = null
    }
    LaunchedEffect(listItems) {
        if (selectionMode) {
            val validIds = listItems.map { it.id }.toSet()
            selectedItemIds = selectedItemIds.intersect(validIds)
        }
    }
    val activeItems = listItems.filter { !it.checked }
    val doneItems = listItems.filter { it.checked }
    val displayedActiveItems = itemDragPreviewOrder ?: activeItems
    val latestActiveItems by rememberUpdatedState(activeItems)

    // Keep the dragged order visible until Firestore emits the saved one.
    LaunchedEffect(data.shoppingItems, activeListId, pendingItemOrderIds) {
        val pending = pendingItemOrderIds ?: return@LaunchedEffect
        val activeIds = data.shoppingItems
            .filter { it.listId.ifBlank { "default" } == activeListId && !it.checked }
            .map { it.id }
        if (activeIds == pending) {
            itemDragPreviewOrder = null
            pendingItemOrderIds = null
        }
    }
    LaunchedEffect(pendingItemOrderIds) {
        if (pendingItemOrderIds == null) return@LaunchedEffect
        delay(2500)
        if (pendingItemOrderIds != null) {
            itemDragPreviewOrder = null
            pendingItemOrderIds = null
        }
    }
    val hasRecipeChips = remember(listItems, data.savedRecipes) {
        listItems.any { item ->
            RecipeShoppingLinks.candidates(item, data.savedRecipes).isNotEmpty()
        }
    }
    val totalItems = listItems.size
    val completedItems = doneItems.size
    val completionRatio = if (totalItems == 0) 0f else completedItems.toFloat() / totalItems
    val allDone = totalItems > 0 && completedItems == totalItems

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TabHeaderCard(
                title = stringResource(R.string.nav_shopping),
                subtitle = stringResource(R.string.shopping_shared_with, data.activeHouse?.name ?: stringResource(R.string.house_your_house)),
                icon = { TabHeaderIcon(Icons.Rounded.ShoppingCart) }
            )
        }

        item(key = "shopping_lists") {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(
                            state = listChipsScrollState,
                            enabled = draggingListId == null
                        ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    displayedLists.forEach { list ->
                        key(list.id) {
                            val isDragging = draggingListId == list.id
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            if (isDragging) dragOffsetX.roundToInt() else 0,
                                            0
                                        )
                                    }
                                    .zIndex(if (isDragging) 100f else 0f)
                            ) {
                            DispensaFilterChip(
                                selected = list.id == activeListId,
                                onClick = { onSelectList(list.id) },
                                label = { Text(list.name) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = ShoppingListIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier
                                    .onSizeChanged { chipWidths[list.id] = it.width }
                                    .pointerInput(list.id) {
                                        detectQuickDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggingListId = list.id
                                                dragOffsetX = 0f
                                                pendingOrderIds = null
                                                dragPreviewOrder = latestLists
                                                listHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffsetX += dragAmount.x
                                                val current = dragPreviewOrder ?: latestLists
                                                val from = current.indexOfFirst { it.id == list.id }
                                                if (from >= 0 &&
                                                    current.all { (chipWidths[it.id] ?: 0) > 0 }
                                                ) {
                                                    fun widthOf(item: ShoppingList): Float =
                                                        (chipWidths[item.id] ?: 0).toFloat()

                                                    fun leftOf(index: Int, items: List<ShoppingList>): Float {
                                                        var x = 0f
                                                        for (i in 0 until index) {
                                                            x += widthOf(items[i]) + chipSpacingPx
                                                        }
                                                        return x
                                                    }

                                                    fun centerOf(index: Int, items: List<ShoppingList>): Float =
                                                        leftOf(index, items) + widthOf(items[index]) / 2f

                                                    val fingerX = centerOf(from, current) + dragOffsetX
                                                    var target = from
                                                    while (target < current.lastIndex &&
                                                        fingerX > centerOf(target + 1, current)
                                                    ) {
                                                        target++
                                                    }
                                                    while (target > 0 &&
                                                        fingerX < centerOf(target - 1, current)
                                                    ) {
                                                        target--
                                                    }
                                                    if (target != from) {
                                                        val reordered = current.toMutableList().apply {
                                                            add(target, removeAt(from))
                                                        }
                                                        dragPreviewOrder = reordered
                                                        dragOffsetX = fingerX - centerOf(target, reordered)
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                val finalOrder = dragPreviewOrder
                                                if (finalOrder != null &&
                                                    finalOrder.map { it.id } != latestLists.map { it.id }
                                                ) {
                                                    pendingOrderIds = finalOrder.map { it.id }
                                                    onReorderLists(finalOrder)
                                                } else {
                                                    dragPreviewOrder = null
                                                    pendingOrderIds = null
                                                }
                                                draggingListId = null
                                                dragOffsetX = 0f
                                            },
                                            onDragCancel = {
                                                draggingListId = null
                                                dragOffsetX = 0f
                                                dragPreviewOrder = null
                                                pendingOrderIds = null
                                            }
                                        )
                                    }
                            )
                            }
                        }
                    }
                }
                if (data.shoppingLists.size > 1) {
                    Text(
                        text = stringResource(R.string.shopping_lists_reorder_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                    )
                }
            }
        }

        if (totalItems > 0) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant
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
                                modifier = Modifier.size(20.dp)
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
                                    onClick = { onAcceptSuggestion(suggestion, activeListId) },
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
                        MaterialTheme.colorScheme.outlineVariant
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
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingCart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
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
                        MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        if (selectionMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.shopping_selected_count,
                                        selectedItemIds.size
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (selectedItemIds.isEmpty()) {
                                        TextButton(
                                            onClick = {
                                                selectedItemIds = listItems.map { it.id }.toSet()
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            colors = ButtonDefaults.textButtonColors(
                                                contentColor = MaterialTheme.colorScheme.onSurface
                                            )
                                        ) {
                                            Text(stringResource(R.string.shopping_select_all))
                                        }
                                    } else {
                                        TextButton(
                                            onClick = { showBulkDeleteConfirm = true },
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            colors = ButtonDefaults.textButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error
                                            )
                                        ) {
                                            Text(stringResource(R.string.action_delete))
                                        }
                                    }
                                    TextButton(
                                        onClick = {
                                            selectionMode = false
                                            selectedItemIds = emptySet()
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    ) {
                                        Text(stringResource(R.string.update_cancel))
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.shopping_list_section),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                TextButton(
                                    onClick = {
                                        selectionMode = true
                                        selectedItemIds = emptySet()
                                    },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    Text(stringResource(R.string.shopping_select))
                                }
                            }
                        }
                        if (!selectionMode && activeItems.size > 1) {
                            Text(
                                text = stringResource(R.string.shopping_lists_reorder_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        if (hasRecipeChips) {
                            RecipeChipHint()
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (activeItems.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                displayedActiveItems.forEach { item ->
                                    val isDragging = draggingItemId == item.id
                                    key(item.id) {
                                        SwipeActionRow(
                                            onSwipeStartToEnd = { onDeleteShoppingItem(item) },
                                            onSwipeEndToStart = { onToggleChecked(item) },
                                            startIcon = Icons.Rounded.DeleteOutline,
                                            startLabel = stringResource(R.string.action_delete),
                                            endIcon = Icons.Rounded.CheckCircle,
                                            endLabel = stringResource(R.string.shopping_mark_bought),
                                            enableStartToEnd = !selectionMode,
                                            enableEndToStart = !selectionMode,
                                            shape = RoundedCornerShape(18.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .zIndex(if (isDragging) 1f else 0f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .offset {
                                                        IntOffset(
                                                            0,
                                                            if (isDragging) itemDragOffset.roundToInt() else 0
                                                        )
                                                    }
                                                    .onSizeChanged { itemHeights[item.id] = it.height }
                                                    .pointerInput(item.id, selectionMode) {
                                                        if (!selectionMode) {
                                                            detectQuickDragGesturesAfterLongPress(
                                                                onDragStart = {
                                                                    draggingItemId = item.id
                                                                    itemDragOffset = 0f
                                                                    pendingItemOrderIds = null
                                                                    itemDragPreviewOrder =
                                                                        itemDragPreviewOrder ?: latestActiveItems
                                                                    listHaptics.performHapticFeedback(
                                                                        HapticFeedbackType.LongPress
                                                                    )
                                                                },
                                                                onDrag = { change, amount ->
                                                                    change.consume()
                                                                    itemDragOffset += amount.y
                                                                    val current =
                                                                        itemDragPreviewOrder ?: latestActiveItems
                                                                    val from =
                                                                        current.indexOfFirst { it.id == item.id }
                                                                    if (from >= 0) {
                                                                        fun heightOf(entry: ShoppingItem): Float =
                                                                            (itemHeights[entry.id] ?: 0).toFloat()
                                                                        if (current.all { heightOf(it) > 0f }) {
                                                                            fun centerOf(
                                                                                index: Int,
                                                                                entries: List<ShoppingItem>
                                                                            ): Float {
                                                                                var y = 0f
                                                                                for (i in 0 until index) {
                                                                                    y += heightOf(entries[i]) +
                                                                                        itemSpacingPx
                                                                                }
                                                                                return y + heightOf(entries[index]) / 2f
                                                                            }
                                                                            val fingerCenter =
                                                                                centerOf(from, current) + itemDragOffset
                                                                            var target = from
                                                                            while (target < current.lastIndex &&
                                                                                fingerCenter >
                                                                                centerOf(target + 1, current)
                                                                            ) {
                                                                                target++
                                                                            }
                                                                            while (target > 0 &&
                                                                                fingerCenter <
                                                                                centerOf(target - 1, current)
                                                                            ) {
                                                                                target--
                                                                            }
                                                                            if (target != from) {
                                                                                val reordered =
                                                                                    current.toMutableList().apply {
                                                                                        add(target, removeAt(from))
                                                                                    }
                                                                                itemDragPreviewOrder = reordered
                                                                                itemDragOffset =
                                                                                    fingerCenter -
                                                                                    centerOf(target, reordered)
                                                                            }
                                                                        }
                                                                    }
                                                                },
                                                                onDragEnd = {
                                                                    val finalOrder = itemDragPreviewOrder
                                                                    if (finalOrder != null &&
                                                                        finalOrder.map { it.id } !=
                                                                        latestActiveItems.map { it.id }
                                                                    ) {
                                                                        pendingItemOrderIds =
                                                                            finalOrder.map { it.id }
                                                                        onReorderShoppingItems(finalOrder)
                                                                    } else {
                                                                        itemDragPreviewOrder = null
                                                                        pendingItemOrderIds = null
                                                                    }
                                                                    draggingItemId = null
                                                                    itemDragOffset = 0f
                                                                },
                                                                onDragCancel = {
                                                                    draggingItemId = null
                                                                    itemDragOffset = 0f
                                                                    itemDragPreviewOrder = null
                                                                    pendingItemOrderIds = null
                                                                }
                                                            )
                                                        }
                                                    }
                                            ) {
                                                ShoppingItemRow(
                                                    item = item,
                                                    selectionMode = selectionMode,
                                                    selected = item.id in selectedItemIds,
                                                    onToggle = { onToggleChecked(item) },
                                                    onSelect = {
                                                        selectedItemIds = if (item.id in selectedItemIds) {
                                                            selectedItemIds - item.id
                                                        } else {
                                                            selectedItemIds + item.id
                                                        }
                                                    },
                                                    onOpenActions = { shoppingActionsTarget = item },
                                                    savedRecipes = data.savedRecipes,
                                                    onOpenRecipeChip = { recipes ->
                                                        when {
                                                            recipes.size == 1 ->
                                                                onOpenRecipe(recipes.first().id)
                                                            recipes.size > 1 ->
                                                                recipePickerTarget = item to recipes
                                                        }
                                                    },
                                                    dragLongPressEnabled = !selectionMode
                                                )
                                            }
                                        }
                                    }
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
                            if (!selectionMode) {
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = { pantrySelection = doneItems },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp)
                                ) {
                                    Text(stringResource(R.string.shopping_add_to_pantry))
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = { onRemoveCompleted(doneItems) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.shopping_remove_completed))
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                doneItems.forEach { item ->
                                    key(item.id) {
                                        SwipeActionRow(
                                            onSwipeStartToEnd = { onDeleteShoppingItem(item) },
                                            onSwipeEndToStart = { onToggleChecked(item) },
                                            startIcon = Icons.Rounded.DeleteOutline,
                                            startLabel = stringResource(R.string.action_delete),
                                            endIcon = Icons.Rounded.RadioButtonUnchecked,
                                            endLabel = stringResource(R.string.shopping_deselect),
                                            enableStartToEnd = !selectionMode,
                                            enableEndToStart = !selectionMode,
                                            shape = RoundedCornerShape(18.dp)
                                        ) {
                                            ShoppingItemRow(
                                                item = item,
                                                selectionMode = selectionMode,
                                                selected = item.id in selectedItemIds,
                                                onToggle = { onToggleChecked(item) },
                                                onSelect = {
                                                    selectedItemIds = if (item.id in selectedItemIds) {
                                                        selectedItemIds - item.id
                                                    } else {
                                                        selectedItemIds + item.id
                                                    }
                                                },
                                                onOpenActions = { shoppingActionsTarget = item },
                                                savedRecipes = data.savedRecipes,
                                                onOpenRecipeChip = { recipes ->
                                                    when {
                                                        recipes.size == 1 ->
                                                            onOpenRecipe(recipes.first().id)
                                                        recipes.size > 1 ->
                                                            recipePickerTarget = item to recipes
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showAddDialog) {
        ShoppingAddDialog(
            spaces = data.spaces,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, quantity, unit, packageSize, spaceId ->
                onAddManualShoppingItem(name, quantity, unit, packageSize, spaceId, activeListId)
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
                if (data.shoppingLists.size > 1) {
                    add(
                        ContextAction(
                            icon = ShoppingListIcon,
                            label = stringResource(R.string.shopping_move_to_list)
                        ) { movingItem = item }
                    )
                }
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

    recipePickerTarget?.let { (item, recipes) ->
        ContextActionsSheet(
            title = item.name,
            subtitle = stringResource(R.string.shopping_recipe_picker_subtitle),
            icon = Icons.Rounded.Restaurant,
            actions = recipes.map { recipe ->
                ContextAction(
                    icon = Icons.Rounded.Restaurant,
                    label = recipe.title.ifBlank {
                        stringResource(R.string.shopping_source_ai_recipe)
                    }
                ) { onOpenRecipe(recipe.id) }
            },
            onDismiss = { recipePickerTarget = null }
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

    if (showBulkDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text(stringResource(R.string.shopping_bulk_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.shopping_bulk_delete_message,
                        selectedItemIds.size
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val items = listItems.filter { it.id in selectedItemIds }
                        onDeleteShoppingItems(items)
                        showBulkDeleteConfirm = false
                        selectionMode = false
                        selectedItemIds = emptySet()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) {
                    Text(stringResource(R.string.update_cancel))
                }
            }
        )
    }

    movingItem?.let { item ->
        ShoppingListPickerDialog(
            lists = data.shoppingLists.filter { it.id != activeListId },
            onDismiss = { movingItem = null },
            onSelect = { target ->
                onMoveShoppingItems(listOf(item), target.id)
                movingItem = null
            }
        )
    }

    if (showListsSheet) {
        ShoppingListsSheet(
            lists = data.shoppingLists,
            selectedListId = activeListId,
            items = data.shoppingItems,
            onSelect = {
                onSelectList(it)
                showListsSheet = false
            },
            onDismiss = { showListsSheet = false },
            onCreate = {
                nameDialogList = null
                listNameDraft = ""
                showNameDialog = true
            },
            onEdit = { list ->
                nameDialogList = list
                listNameDraft = list.name
                showNameDialog = true
            },
            onDelete = { deletingList = it }
        )
    }

    if (showNameDialog) {
        ShoppingListNameDialog(
            title = if (nameDialogList == null) {
                stringResource(R.string.shopping_new_list)
            } else {
                stringResource(R.string.shopping_rename_list)
            },
            initialName = listNameDraft,
            onDismiss = { showNameDialog = false },
            onConfirm = { name ->
                if (nameDialogList == null) {
                    onCreateList(
                        name,
                        (data.shoppingLists.maxOfOrNull { it.sortOrder } ?: -1) + 1
                    )
                } else {
                    onRenameList(nameDialogList!!, name)
                }
                showNameDialog = false
            }
        )
    }

    deletingList?.let { list ->
        val listItems = data.shoppingItems.filter {
            it.listId.ifBlank { "default" } == list.id
        }
        ShoppingListDeleteDialog(
            list = list,
            otherLists = data.shoppingLists.filter { it.id != list.id },
            itemCount = listItems.size,
            canDelete = data.shoppingLists.size > 1,
            onDismiss = { deletingList = null },
            onDelete = { moveTo, deleteItems ->
                onDeleteList(list, moveTo, listItems, deleteItems)
                deletingList = null
            }
        )
    }
}

@Composable
private fun ShoppingListPickerDialog(
    lists: List<ShoppingList>,
    onDismiss: () -> Unit,
    onSelect: (ShoppingList) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.shopping_select_list)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                lists.forEach { list ->
                    Surface(
                        onClick = { onSelect(list) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = ShoppingListIcon,
                                contentDescription = null,
                                tint = LocalDispensaAccent.current
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(list.name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.update_cancel))
            }
        }
    )
}

@Composable
private fun ShoppingListsSheet(
    lists: List<ShoppingList>,
    selectedListId: String,
    items: List<ShoppingItem>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    onCreate: () -> Unit,
    onEdit: (ShoppingList) -> Unit,
    onDelete: (ShoppingList) -> Unit
) {
    FormPopup(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.shopping_lists_title),
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.update_close))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            lists.forEach { list ->
                val count = items.count { it.listId.ifBlank { "default" } == list.id }
                key(list.id) {
                    var actionsOpen by remember(list.id) { mutableStateOf(false) }
                    Box {
                        SwipeActionRow(
                            onSwipeStartToEnd = { onDelete(list) },
                            onSwipeEndToStart = { onEdit(list) },
                            startIcon = Icons.Rounded.DeleteOutline,
                            startLabel = stringResource(R.string.action_delete),
                            endIcon = Icons.Rounded.Edit,
                            endLabel = stringResource(R.string.shopping_rename_list),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (list.id == selectedListId) {
                                            LocalDispensaAccent.current.copy(alpha = 0.12f)
                                                .compositeOver(MaterialTheme.colorScheme.surface)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        }
                                    )
                                    .combinedClickable(
                                        onClick = { onSelect(list.id) },
                                        onLongClick = { actionsOpen = true }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = ShoppingListIcon,
                                    contentDescription = null,
                                    tint = if (list.id == selectedListId) {
                                        LocalDispensaAccent.current
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(list.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (list.id == selectedListId) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = LocalDispensaAccent.current,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { actionsOpen = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.shopping_list_actions)
                                    )
                                }
                            }
                        }
                        if (actionsOpen) {
                            ContextActionsSheet(
                                title = list.name,
                                subtitle = pluralStringResource(
                                    R.plurals.shopping_list_items_count,
                                    count,
                                    count
                                ),
                                icon = ShoppingListIcon,
                                actions = listOf(
                                    ContextAction(
                                        icon = Icons.Rounded.Edit,
                                        label = stringResource(R.string.shopping_rename_list)
                                    ) { onEdit(list) },
                                    ContextAction(
                                        icon = Icons.Rounded.DeleteOutline,
                                        label = stringResource(R.string.shopping_delete_list),
                                        destructive = true
                                    ) { onDelete(list) }
                                ),
                                onDismiss = { actionsOpen = false }
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onCreate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LocalDispensaAccent.current,
                    contentColor = LocalOnDispensaAccent.current
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.shopping_new_list))
            }
        }
    }
}

@Composable
private fun ShoppingListNameDialog(
    title: String,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text(stringResource(R.string.shopping_list_name)) },
                singleLine = true,
                keyboardOptions = SentenceCaseKeyboardOptions,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim().withCapitalInitial()) },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LocalDispensaAccent.current,
                    contentColor = LocalOnDispensaAccent.current
                )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShoppingListDeleteDialog(
    list: ShoppingList,
    otherLists: List<ShoppingList>,
    itemCount: Int,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onDelete: (moveTo: ShoppingList?, deleteItems: Boolean) -> Unit
) {
    var moveTarget by remember(list.id) { mutableStateOf<ShoppingList?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.shopping_delete_list)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(list.name, style = MaterialTheme.typography.titleSmall)
                if (!canDelete) {
                    Text(stringResource(R.string.shopping_last_list))
                } else if (itemCount > 0) {
                    Text(stringResource(R.string.shopping_delete_list_message))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        otherLists.forEach { target ->
                            DispensaFilterChip(
                                selected = moveTarget?.id == target.id,
                                onClick = { moveTarget = target },
                                label = { Text(target.name) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            when {
                !canDelete -> {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.update_close))
                    }
                }
                itemCount == 0 -> {
                    Button(
                        onClick = { onDelete(null, false) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text(stringResource(R.string.action_delete))
                    }
                }
                else -> {
                    Button(
                        onClick = { moveTarget?.let { onDelete(it, false) } },
                        enabled = moveTarget != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text(stringResource(R.string.shopping_move_and_delete))
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.update_cancel))
                }
                if (canDelete && itemCount > 0) {
                    TextButton(onClick = { onDelete(null, true) }) {
                        Text(
                            text = stringResource(R.string.shopping_delete_items),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShoppingAddDialog(
    spaces: List<StorageSpace>,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, String, Double, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("1") }
    var packageSizeText by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("pz") }
    var unitExpanded by remember { mutableStateOf(false) }
    var spaceId by remember(spaces) { mutableStateOf(spaces.firstOrNull()?.id.orEmpty()) }
    var spaceExpanded by remember { mutableStateOf(false) }
    val units = Units.common

    val scrollState = rememberScrollState()
    FabPopup(onDismissRequest = onDismiss) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val maxSheetHeight = maxHeight * 0.9f
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.shopping_add_to_list),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.update_close)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
                val context = androidx.compose.ui.platform.LocalContext.current
                val haptics = LocalHapticFeedback.current
                var frequent by remember { mutableStateOf(FrequentProductsStore.top(context, 5)) }
                if (frequent.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.shopping_frequent),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.shopping_frequent_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                        Row(
                            modifier = Modifier
                                .height(34.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            frequent.forEach { suggestion ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .combinedClickable(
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
                                            onLongClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                FrequentProductsStore.remove(context, suggestion.name)
                                                frequent = FrequentProductsStore.top(context, 5)
                                            }
                                        )
                                        .testTag("shopping_frequent_${suggestion.name}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = suggestion.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                LabeledField(
                    label = stringResource(R.string.label_name),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(80) },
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
                }
                val selectedSpace = spaces.firstOrNull { it.id == spaceId }
                Spacer(modifier = Modifier.height(8.dp))
                LabeledField(
                    label = stringResource(R.string.space_default_other_name),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExposedDropdownMenuBox(
                        expanded = spaceExpanded,
                        onExpandedChange = { spaceExpanded = it },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedSpace?.let {
                                it.name.ifBlank { spaceDefaultName(it.iconKey) }
                            } ?: "",
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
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
                                .height(52.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = spaceExpanded,
                            onDismissRequest = { spaceExpanded = false }
                        ) {
                            spaces.forEach { sp ->
                                DropdownMenuItem(
                                    text = {
                                        Text(sp.name.ifBlank { spaceDefaultName(sp.iconKey) })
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
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledField(
                        label = stringResource(R.string.product_size_label),
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = packageSizeText,
                            onValueChange = { input ->
                                packageSizeText = input.filter { it.isDigit() || it == '.' || it == ',' }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    LabeledField(
                        label = stringResource(R.string.label_unit),
                        modifier = Modifier.weight(1f)
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = unitExpanded,
                            onExpandedChange = { unitExpanded = it },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = unit,
                                onValueChange = {},
                                readOnly = true,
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
                    LabeledField(
                        label = stringResource(R.string.label_quantity),
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = quantityText,
                            onValueChange = { input ->
                                quantityText = input.filter { it.isDigit() || it == '.' || it == ',' }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                ) {
                    Text(stringResource(R.string.update_cancel))
                }
                Button(
                    onClick = {
                        onConfirm(
                            name.trim().withCapitalInitial(),
                            quantityText.replace(',', '.').toDoubleOrNull()?.coerceIn(0.1, 10000.0) ?: 1.0,
                            unit,
                            packageSizeText.replace(',', '.').toDoubleOrNull()?.coerceIn(0.1, 10000.0) ?: 1.0,
                            spaceId
                        )
                    },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LocalDispensaAccent.current,
                        contentColor = LocalOnDispensaAccent.current
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("shopping_add_dialog_confirm")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
            }
        }
    }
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
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 44.dp)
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
                enabled = selectedIds.isNotEmpty() && spaceId.isNotBlank(),
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Text(stringResource(R.string.shopping_move_count, selectedIds.size))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Text(stringResource(R.string.update_cancel))
            }
        }
    )
}

@Composable
private fun RecipeChipHint() {
    val accent = LocalDispensaAccent.current
    val onAccent = LocalOnDispensaAccent.current
    val template = stringResource(R.string.shopping_recipe_chip_hint)
    val alternative = stringResource(R.string.shopping_source_ai_recipe)
    val hint = remember(template, alternative) {
        val parts = template.split("{icon}")
        buildAnnotatedString {
            append(parts.firstOrNull().orEmpty())
            appendInlineContent("recipeIcon", alternative)
            append(parts.getOrElse(1) { "" })
        }
    }
    val inlineIcon = remember(accent, onAccent) {
        InlineTextContent(
            Placeholder(
                width = 16.sp,
                height = 16.sp,
                placeholderVerticalAlign = PlaceholderVerticalAlign.Center
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Restaurant,
                    contentDescription = null,
                    tint = onAccent,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
    Text(
        text = hint,
        inlineContent = mapOf("recipeIcon" to inlineIcon),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
    )
}

@Composable
private fun ShoppingItemRow(
    item: ShoppingItem,
    savedRecipes: List<SavedRecipe>,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onToggle: () -> Unit,
    onSelect: () -> Unit = {},
    onOpenActions: () -> Unit,
    onOpenRecipeChip: (List<SavedRecipe>) -> Unit,
    dragLongPressEnabled: Boolean = false
) {
    val linkedRecipes = remember(item.id, item.name, item.sourceRecipeIds, savedRecipes) {
        RecipeShoppingLinks.candidates(item, savedRecipes)
    }
    val isRecipeChip = item.sourceReason == "AI_RECIPE" && linkedRecipes.isNotEmpty()
    val reasonLabel = when (item.sourceReason) {
        "EXPIRING" -> stringResource(R.string.filter_expiring)
        "LOW_STOCK" -> stringResource(R.string.shopping_source_low_stock)
        "AI_RECIPE" -> null
        "PLANNING" -> stringResource(R.string.nav_planning)
        "RESTOCK" -> stringResource(R.string.shopping_source_pantry)
        else -> null
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                selectionMode && selected -> {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        .compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
                }
                item.checked -> {
                    // Opaque blend: a translucent card would let the swipe
                    // background show through the whole row.
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        .compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
                }
                else -> MaterialTheme.colorScheme.surface
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = if (selectionMode) onSelect else onToggle,
                onLongClick = when {
                    selectionMode -> onSelect
                    dragLongPressEnabled -> null
                    else -> onOpenActions
                }
            )
            .testTag("shopping_item_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = if (selectionMode) onSelect else onToggle,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = when {
                        selectionMode && selected -> Icons.Rounded.CheckBox
                        selectionMode -> Icons.Rounded.CheckBoxOutlineBlank
                        item.checked -> Icons.Rounded.CheckCircle
                        else -> Icons.Rounded.RadioButtonUnchecked
                    },
                    contentDescription = when {
                        selectionMode && selected -> stringResource(R.string.shopping_deselect)
                        selectionMode -> stringResource(R.string.shopping_select)
                        item.checked -> stringResource(R.string.shopping_deselect)
                        else -> stringResource(R.string.shopping_mark_bought)
                    },
                    tint = if (selectionMode || item.checked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Column(modifier = Modifier.weight(1f)) {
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
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatQty(item.quantity, item.unit),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isRecipeChip) {
                        Surface(
                            onClick = { onOpenRecipeChip(linkedRecipes) },
                            color = LocalDispensaAccent.current,
                            contentColor = LocalOnDispensaAccent.current,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restaurant,
                                    contentDescription = stringResource(R.string.shopping_recipe_open),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    } else if (reasonLabel != null) {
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
            }

            if (!selectionMode) {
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
    var unit by remember(item.id) { mutableStateOf(Units.canonical(item.unit)) }
    var unitExpanded by remember { mutableStateOf(false) }
    var packageSizeText by remember(item.id) {
        mutableStateOf(
            if (item.packageSize % 1.0 == 0.0) item.packageSize.toInt().toString()
            else item.packageSize.toString()
        )
    }
    val units = Units.common
    val unitOptions = Units.options(unit)

    FormPopup(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.action_edit_product),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.update_close))
                }
            }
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
                            name = name.trim().withCapitalInitial(),
                            quantity = parsedQty,
                            unit = unit,
                            packageSize = parsedSize
                        )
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
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}
