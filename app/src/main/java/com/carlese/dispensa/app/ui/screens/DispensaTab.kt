package com.carlese.dispensa.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.model.ExpirationStatus
import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.data.model.StorageSpace
import com.carlese.dispensa.app.ui.components.formatPantryQuantity
import com.carlese.dispensa.app.ui.components.productEmojiFor
import com.carlese.dispensa.app.ui.components.SentenceCaseKeyboardOptions
import com.carlese.dispensa.app.ui.components.spaceAccentFor
import com.carlese.dispensa.app.ui.components.spaceDefaultName
import com.carlese.dispensa.app.ui.components.spaceIconFor
import com.carlese.dispensa.app.ui.theme.ExpiredCrimson
import com.carlese.dispensa.app.ui.theme.ExpiredCrimsonContainer
import com.carlese.dispensa.app.ui.theme.ExpiringAmber
import com.carlese.dispensa.app.ui.theme.ExpiringAmberContainer
import com.carlese.dispensa.app.ui.theme.FreshGreen
import com.carlese.dispensa.app.ui.theme.FreshGreenContainer
import com.carlese.dispensa.app.ui.viewmodel.HouseDashboardData
import com.carlese.dispensa.app.util.DateUtils
import com.carlese.dispensa.app.ui.components.TabHeaderCard
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

enum class ExpiryFilter(val labelRes: Int) {
    ALL(R.string.filter_all),
    EXPIRING(R.string.filter_expiring),
    EXPIRED(R.string.filter_expired)
}

enum class PantrySort(val labelRes: Int) {
    NAME(R.string.sort_name),
    EXPIRY(R.string.sort_expiry),
    QUANTITY(R.string.sort_quantity)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DispensaTab(
    data: HouseDashboardData,
    userDisplayName: String,
    userPhotoUrl: String?,
    isGuest: Boolean,
    activeHouseOverrideId: String?,
    onAccountClick: () -> Unit,
    onOpenSettings: () -> Unit,
    selectedSpaceId: String?,
    onSelectSpace: (String?) -> Unit,
    onAddSpaceClick: () -> Unit,
    onEditItem: (PantryItem) -> Unit,
    onChangeQuantity: (PantryItem, Double) -> Unit,
    onMoveToShopping: (PantryItem) -> Unit,
    onMoveItemToSpace: (PantryItem, String) -> Unit,
    onSetExpiryAlert: (PantryItem, Int) -> Unit,
    onDeleteItem: (PantryItem) -> Unit,
    onNavigateToAiChefAntiWaste: () -> Unit,
    onSelectHouse: (String) -> Unit,
    onNavigateToHouse: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    LaunchedEffect(searchFocused, imeBottom) {
        if (searchFocused && imeBottom > 0) {
            delay(100)
            // Come in Chef AI il campo non deve finire a filo del bordo:
            // item "Prodotti" (header=0, spazi=1, prodotti=2) con ~170dp di respiro sopra.
            val offset = with(density) { (-170).dp.roundToPx() }
            listState.animateScrollToItem(2, scrollOffset = offset)
        }
    }
    var expiryFilter by remember(data.activeHouse?.id) { mutableStateOf(ExpiryFilter.ALL) }
    var sortOrder by remember { mutableStateOf(PantrySort.NAME) }
    var sortExpanded by remember { mutableStateOf(false) }
    var spacesMenuExpanded by remember { mutableStateOf(false) }
    var actionItem by remember { mutableStateOf<PantryItem?>(null) }

    val today = DateUtils.todayEpochDay()
    val spaceMap = remember(data.spaces) { data.spaces.associateBy { it.id } }

    val expiringCount = remember(data.items, today) {
        data.items.count { DateUtils.expirationStatus(it.expirationEpochDay, today) == ExpirationStatus.EXPIRING_SOON }
    }
    val expiredCount = remember(data.items, today) {
        data.items.count { DateUtils.expirationStatus(it.expirationEpochDay, today) == ExpirationStatus.EXPIRED }
    }

    val filteredItems = remember(data.items, selectedSpaceId, searchQuery, expiryFilter, sortOrder, today) {        val matching = data.items.filter { item ->
            val matchesSpace = selectedSpaceId == null || item.spaceId == selectedSpaceId
            val matchesQuery = searchQuery.isBlank() ||
                item.name.contains(searchQuery, ignoreCase = true) ||
                item.brand.orEmpty().contains(searchQuery, ignoreCase = true) ||
                item.category.contains(searchQuery, ignoreCase = true)
            val status = DateUtils.expirationStatus(item.expirationEpochDay, today)
            val matchesExpiry = when (expiryFilter) {
                ExpiryFilter.ALL -> true
                ExpiryFilter.EXPIRING -> status == ExpirationStatus.EXPIRING_SOON
                ExpiryFilter.EXPIRED -> status == ExpirationStatus.EXPIRED
            }
            matchesSpace && matchesQuery && matchesExpiry
        }
        when (sortOrder) {
            PantrySort.NAME -> matching.sortedBy { it.name.lowercase() }
            PantrySort.EXPIRY -> matching.sortedWith(
                compareBy(
                    { if (it.expirationEpochDay < 0L) Long.MAX_VALUE else it.expirationEpochDay },
                    { it.name.lowercase() }
                )
            )
            PantrySort.QUANTITY -> matching.sortedWith(
                compareBy(
                    { it.quantity * it.packageSize },
                    { it.name.lowercase() }
                )
            )
        }
    }

    val activeHouseId = activeHouseOverrideId ?: data.activeHouse?.id
    val switchingHouse = activeHouseOverrideId != null &&
        activeHouseOverrideId != data.activeHouse?.id
    val visibleHouses = remember(data.houses, data.activeHouse, activeHouseOverrideId) {
        val active = data.houses.firstOrNull { it.id == activeHouseId } ?: data.activeHouse
        val others = data.houses.filter { it.id != active?.id }.take(2)
        (listOfNotNull(active) + others).take(3)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header: app name and account/settings on the same line, house pill below.
        item {
            TabHeaderCard(
                title = stringResource(R.string.nav_pantry),
                subtitle = stringResource(R.string.home_header_subtitle),
                icon = {
                    Image(
                        painter = painterResource(R.drawable.ic_dispensa_header),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                RoundedCornerShape(12.dp)
                            )
                    )
                },
                trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isGuest) {
                                Surface(
                                    onClick = onAccountClick,
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .width(100.dp)
                                        .height(30.dp)
                                        .testTag("header_account_button")
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.guest_badge),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    onClick = onAccountClick,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("header_account_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (!userPhotoUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = userPhotoUrl,
                                                contentDescription = userDisplayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(
                                                text = userDisplayName.trim().firstOrNull()?.uppercase() ?: "U",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                            Surface(
                                onClick = onOpenSettings,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("header_settings_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = stringResource(R.string.settings_title),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                },
                content = {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        visibleHouses.forEach { house ->
                            val active = house.id == activeHouseId
                            Surface(
                                onClick = {
                                    if (active) onNavigateToHouse() else onSelectHouse(house.id)
                                },
                                shape = RoundedCornerShape(50),
                                color = if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                },
                                contentColor = if (active) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.testTag("house_pill_${house.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Home,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = house.name.ifBlank { stringResource(R.string.house_my_home) },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (switchingHouse) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            )
        }

        // Gestione Spazi di Casa (Horizontal Selector)
        item {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.pantry_spaces_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Box {
                        IconButton(
                            onClick = { spacesMenuExpanded = true },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("spaces_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.pantry_menu_manage_spaces),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = spacesMenuExpanded,
                            onDismissRequest = { spacesMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.pantry_menu_add_space)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                },
                                onClick = {
                                    spacesMenuExpanded = false
                                    onAddSpaceClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.pantry_menu_edit_spaces)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Edit, contentDescription = null)
                                },
                                onClick = {
                                    spacesMenuExpanded = false
                                    onNavigateToHouse()
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        SpaceFilterCard(
                            title = stringResource(R.string.pantry_all_home),
                            count = data.items.size,
                            iconKey = "other",
                            selected = selectedSpaceId == null,
                            onClick = { onSelectSpace(null) }
                        )
                    }
                    items(data.spaces, key = { it.id }) { space ->
                        val count = data.items.count { it.spaceId == space.id }
                        SpaceFilterCard(
                            title = space.name,
                            count = count,
                            iconKey = space.iconKey,
                            selected = selectedSpaceId == space.id,
                            onClick = {
                                onSelectSpace(if (selectedSpaceId == space.id) null else space.id)
                            }
                        )
                    }
                }
                }
            }
        }

        // Prodotti: ricerca, filtri e lista in un unico contenitore
        item {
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {

                    Text(
                        text = stringResource(R.string.pantry_products_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.pantry_search_hint),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        keyboardOptions = SentenceCaseKeyboardOptions,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { searchFocused = it.isFocused }
                                            .testTag("pantry_search_input")
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("pantry_search_clear")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.pantry_clear_search),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Box(modifier = Modifier.widthIn(min = 100.dp, max = 132.dp)) {
                            Surface(
                                onClick = { sortExpanded = !sortExpanded },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .height(46.dp)
                                    .fillMaxWidth()
                                    .testTag("pantry_sort_dropdown")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Sort,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = stringResource(sortOrder.labelRes),
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        Icons.Rounded.ArrowDropDown,
                                        contentDescription = stringResource(R.string.sort_by),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = sortExpanded,
                                onDismissRequest = { sortExpanded = false }
                            ) {
                                PantrySort.entries.forEach { sort ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(sort.labelRes)) },
                                        onClick = {
                                            sortOrder = sort
                                            sortExpanded = false
                                        },
                                        leadingIcon = if (sortOrder == sort) {
                                            {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            null
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExpiryFilter.entries.forEach { filter ->
                            val count = when (filter) {
                                ExpiryFilter.ALL -> data.items.size
                                ExpiryFilter.EXPIRING -> expiringCount
                                ExpiryFilter.EXPIRED -> expiredCount
                            }
                            FilterChip(
                                selected = expiryFilter == filter,
                                onClick = { expiryFilter = filter },
                                label = { Text("${stringResource(filter.labelRes)} $count") }
                            )
                        }
                    }
            
                    Spacer(modifier = Modifier.height(6.dp))
                    if (filteredItems.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Inventory2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (data.items.isEmpty()) {
                                    stringResource(R.string.pantry_empty_title)
                                } else {
                                    stringResource(R.string.pantry_no_results)
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.pantry_empty_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filteredItems.forEach { item ->
                                PantryItemCard(
                                    item = item,
                                    space = spaceMap[item.spaceId],
                                    todayEpoch = today,
                                    onClick = { onEditItem(item) },
                                    onDecrement = { onChangeQuantity(item, -1.0) },
                                    onIncrement = { onChangeQuantity(item, 1.0) },
                                    onOpenActions = { actionItem = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    actionItem?.let { item ->
        ProductActionsSheet(
            item = item,
            spaces = data.spaces,
            onEdit = { onEditItem(item) },
            onAddToShopping = { onMoveToShopping(item) },
            onMoveToSpace = { spaceId -> onMoveItemToSpace(item, spaceId) },
            onSetExpiryAlert = { days -> onSetExpiryAlert(item, days) },
            onDelete = { onDeleteItem(item) },
            onDismiss = { actionItem = null }
        )
    }
}

@Composable
private fun SpaceFilterCard(
    title: String,
    count: Int,
    iconKey: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = spaceAccentFor(iconKey)
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.width(136.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) accent else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 3.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color.White.copy(alpha = 0.2f) else accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = spaceIconFor(iconKey),
                    contentDescription = null,
                    tint = if (selected) Color.White else accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title.ifBlank { spaceDefaultName(iconKey) },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (count == 1) "1 prodotto" else "$count prodotti",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PantryItemCard(
    item: PantryItem,
    space: StorageSpace?,
    todayEpoch: Long,
    onClick: () -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onOpenActions: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val status = DateUtils.expirationStatus(item.expirationEpochDay, todayEpoch)
    val badgeLabel = DateUtils.expirationBadgeLabel(context, item.expirationEpochDay, todayEpoch)

    val (badgeBg, badgeFg) = when (status) {
        ExpirationStatus.EXPIRED -> ExpiredCrimsonContainer to ExpiredCrimson
        ExpirationStatus.EXPIRING_SOON -> ExpiringAmberContainer to ExpiringAmber
        ExpirationStatus.FRESH -> FreshGreenContainer to FreshGreen
        ExpirationStatus.NO_DATE -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onOpenActions)
            .testTag("pantry_item_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!item.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                } else {
                    val accent = spaceAccentFor(space?.iconKey ?: "pantry")
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = productEmojiFor(item.name, item.category),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (status == ExpirationStatus.EXPIRED || status == ExpirationStatus.EXPIRING_SOON) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = badgeBg,
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = badgeFg,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeFg,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    val subtitleParts = listOfNotNull(
                        space?.name,
                        item.brand?.takeIf { it.isNotBlank() },
                        if (status == ExpirationStatus.NO_DATE) stringResource(R.string.pantry_no_expiry) else null
                    )
                    Text(
                        text = subtitleParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDecrement,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.pantry_decrease_qty),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = formatPantryQuantity(item.quantity, item.packageSize, item.unit),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    IconButton(
                        onClick = onIncrement,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.pantry_increase_qty),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onOpenActions,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("pantry_item_actions_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.action_product_actions),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}