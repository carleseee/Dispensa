package com.carlese.dispensa.app.ui.screens

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.model.GeneratedRecipeSuggestion
import com.carlese.dispensa.app.data.model.SavedRecipe
import com.carlese.dispensa.app.ui.components.SentenceCaseKeyboardOptions
import com.carlese.dispensa.app.ui.theme.FreshGreen
import com.carlese.dispensa.app.ui.theme.FreshGreenContainer
import com.carlese.dispensa.app.ui.viewmodel.AiRecipesUiState
import com.carlese.dispensa.app.ui.viewmodel.HouseDashboardData
import com.carlese.dispensa.app.util.DateUtils
import com.carlese.dispensa.app.util.IngredientMatcher
import kotlinx.coroutines.delay
import androidx.compose.ui.res.stringResource
import com.carlese.dispensa.app.ui.components.TabHeaderCard
import com.carlese.dispensa.app.ui.components.TabHeaderIcon
import com.carlese.dispensa.app.ui.components.DishTypes
import com.carlese.dispensa.app.ui.components.dishTypeLabel
import com.carlese.dispensa.app.ui.components.difficultyLabel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiChefTab(
    data: HouseDashboardData,
    isGuest: Boolean = false,
    aiState: AiRecipesUiState,
    initialAntiWasteTrigger: Boolean,
    onConsumeAntiWasteTrigger: () -> Unit,
    onGenerateRecipes: (mealFilter: String, antiWasteOnly: Boolean, preference: String) -> Unit,
    onReplaceRecipe: (index: Int, mealFilter: String, antiWasteOnly: Boolean, preference: String) -> Unit,
    replacingRecipeIndex: Int? = null,
    onSaveRecipe: (GeneratedRecipeSuggestion, favorite: Boolean) -> Unit,
    onToggleSavedFavorite: (SavedRecipe, Boolean) -> Unit,
    onSendToPlanning: (GeneratedRecipeSuggestion, String?, Long, String) -> Unit,
    onAddMissingToShopping: (List<String>) -> Unit,
    onDeleteGeneratedRecipe: (Int) -> Unit,
    onDeleteSavedRecipe: (SavedRecipe) -> Unit,
    onUpdateSavedRecipe: (SavedRecipe, String, String, Int, Int, String, String) -> Unit
) {
    var mealFilter by remember { mutableStateOf("Tutto") }
    var antiWasteOnly by remember { mutableStateOf(true) }
    var customPreference by remember { mutableStateOf("") }
    var preferenceFocused by remember { mutableStateOf(false) }
    val cardBringIntoView = remember { BringIntoViewRequester() }
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    LaunchedEffect(preferenceFocused, imeVisible) {
        if (preferenceFocused && imeVisible) {
            delay(120)
            cardBringIntoView.bringIntoView()
        }
    }
    var selectedRecipeForSheet by remember { mutableStateOf<Pair<GeneratedRecipeSuggestion, Boolean>?>(null) }
    var planningTarget by remember { mutableStateOf<PlanningTarget?>(null) }
    var savedSearch by remember { mutableStateOf("") }
    var savedDishFilter by remember { mutableStateOf("ALL") }
    var savedExpanded by remember { mutableStateOf(false) }
    var editingSavedRecipe by remember { mutableStateOf<SavedRecipe?>(null) }

    val mealOptions = listOf("Tutto", "Colazione", "Pranzo", "Cena", "Spuntino", "Dolce")

    LaunchedEffect(initialAntiWasteTrigger) {
        if (initialAntiWasteTrigger) {
            antiWasteOnly = true
            onConsumeAntiWasteTrigger()
            if (data.items.isNotEmpty()) {
                onGenerateRecipes(mealFilter, true, customPreference)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isGuest) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.ai_guest_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        // AI Chef header — clean Material 3 card, consistent with the rest of the app.
        item {
            TabHeaderCard(
                title = stringResource(R.string.ai_title),
                subtitle = stringResource(R.string.ai_subtitle),
                icon = { TabHeaderIcon(Icons.Rounded.Restaurant) }
            )
        }

        // Generator Controls Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(cardBringIntoView)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.ai_anti_waste),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = stringResource(R.string.ai_anti_waste_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = antiWasteOnly,
                            onCheckedChange = { antiWasteOnly = it },
                            modifier = Modifier.testTag("anti_waste_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        mealOptions.forEach { meal ->
                            FilterChip(
                                selected = mealFilter == meal,
                                onClick = { mealFilter = meal },
                                label = { Text(mealOptionLabel(meal)) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.ai_preferences),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (customPreference.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.ai_preferences_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = customPreference,
                                    onValueChange = { customPreference = it.take(100) },
                                    singleLine = true,
                                    keyboardOptions = SentenceCaseKeyboardOptions,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { focusState ->
                                            preferenceFocused = focusState.isFocused
                                        }
                                        .testTag("ai_preference_input")
                                )
                            }
                            if (customPreference.isNotEmpty()) {
                                IconButton(
                                    onClick = { customPreference = "" },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.ai_clear_preferences),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onGenerateRecipes(mealFilter, antiWasteOnly, customPreference) },
                        enabled = aiState !is AiRecipesUiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("generate_ai_recipes_button")
                    ) {
                        if (aiState is AiRecipesUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.ai_generating),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.ai_generate),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        // AI Results
        when (aiState) {
            is AiRecipesUiState.Error -> {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = aiState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is AiRecipesUiState.Success -> {
                item {
                    Text(
                        text = stringResource(R.string.ai_proposals),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                itemsIndexed(aiState.recipes) { index, rawRecipe ->
                    val recipe = IngredientMatcher.correctRecipe(rawRecipe, data.items)
                    RecipeSummaryCard(
                        recipe = recipe,
                        isSaved = false,
                        isFavorite = false,
                        isReplacing = replacingRecipeIndex == index,
                        onClick = { selectedRecipeForSheet = recipe to false },
                        onReplace = {
                            onReplaceRecipe(index, mealFilter, antiWasteOnly, customPreference)
                        },
                        onToggleFavorite = { onSaveRecipe(recipe, true) },
                        onSendToPlanning = { planningTarget = PlanningTarget(recipe, null) },
                        onDeleteGenerated = { onDeleteGeneratedRecipe(index) },
                        onDeleteSaved = null,
                        onEdit = null
                    )
                }
            }
            else -> Unit
        }

        // Personal recipes: saved AI favourites + dishes added by hand in Planning.
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.ai_recipe_book, data.savedRecipes.size),
                style = MaterialTheme.typography.titleLarge
            )
        }
        if (data.savedRecipes.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.recipe_personal_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            item {
                OutlinedTextField(
                    value = savedSearch,
                    onValueChange = { savedSearch = it },
                    label = { Text(stringResource(R.string.recipe_search_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    trailingIcon = {
                        if (savedSearch.isNotEmpty()) {
                            IconButton(onClick = { savedSearch = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = null)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val dishTypesPresent = data.savedRecipes.map { it.dishType }
                .filter { it.isNotBlank() }
                .distinct()
            if (dishTypesPresent.size > 1) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = savedDishFilter == "ALL",
                            onClick = { savedDishFilter = "ALL" },
                            label = { Text(stringResource(R.string.meal_all)) }
                        )
                        dishTypesPresent.forEach { type ->
                            FilterChip(
                                selected = savedDishFilter == type,
                                onClick = { savedDishFilter = type },
                                label = { Text(dishTypeLabel(type)) }
                            )
                        }
                    }
                }
            }

            val filtered = data.savedRecipes.filter { recipe ->
                (savedDishFilter == "ALL" || recipe.dishType == savedDishFilter) &&
                    (savedSearch.isBlank() ||
                        recipe.title.contains(savedSearch, ignoreCase = true) ||
                        recipe.description.contains(savedSearch, ignoreCase = true))
            }.sortedWith(
                compareByDescending<SavedRecipe> { it.favorite }.thenBy { it.title.lowercase() }
            )
            val visible = if (savedExpanded || savedSearch.isNotBlank() || savedDishFilter != "ALL") {
                filtered
            } else {
                filtered.take(6)
            }

            if (filtered.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (savedSearch.isNotBlank() || savedDishFilter != "ALL") {
                                stringResource(R.string.recipe_no_results)
                            } else {
                                stringResource(R.string.recipe_personal_empty)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(visible, key = { it.id }) { saved ->
                    val mappedRaw = GeneratedRecipeSuggestion(
                        title = saved.title,
                        description = saved.description,
                        prepTimeMinutes = saved.prepTimeMinutes,
                        servings = saved.servings,
                        difficulty = saved.difficulty,
                        availableIngredients = saved.availableIngredients,
                        missingIngredients = saved.missingIngredients,
                        steps = saved.steps,
                        dishType = saved.dishType
                    )
                    val mapped = IngredientMatcher.correctRecipe(mappedRaw, data.items)
                    RecipeSummaryCard(
                        recipe = mapped,
                        isSaved = true,
                        isFavorite = saved.favorite,
                        isReplacing = false,
                        onClick = { selectedRecipeForSheet = mapped to true },
                        onReplace = null,
                        onToggleFavorite = { onToggleSavedFavorite(saved, !saved.favorite) },
                        onSendToPlanning = { planningTarget = PlanningTarget(mapped, saved.id) },
                        onDeleteGenerated = null,
                        onDeleteSaved = { onDeleteSavedRecipe(saved) },
                        onEdit = { editingSavedRecipe = saved }
                    )
                }
            }

            if (!savedExpanded && filtered.size > 6 && savedSearch.isBlank() && savedDishFilter == "ALL") {
                item {
                    TextButton(onClick = { savedExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.recipe_show_all, filtered.size))
                    }
                }
            }
            if (savedExpanded && filtered.size > 6) {
                item {
                    TextButton(onClick = { savedExpanded = false }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.recipe_show_less))
                    }
                }
            }
        }
    }

    selectedRecipeForSheet?.let { (recipe, alreadySaved) ->
        RecipeDetailSheet(
            recipe = recipe,
            alreadySaved = alreadySaved,
            onDismiss = { selectedRecipeForSheet = null },
            onSaveRecipe = {
                onSaveRecipe(recipe, false)
                selectedRecipeForSheet = null
            },
            onAddMissingToShopping = {
                onAddMissingToShopping(recipe.missingIngredients)
            }
        )
    }

    planningTarget?.let { target ->
        SendToPlanningDialog(
            recipeTitle = target.recipe.title,
            onDismiss = { planningTarget = null },
            onConfirm = { dateEpochDay, mealType ->
                onSendToPlanning(
                    target.recipe,
                    target.recipeId,
                    dateEpochDay,
                    mealType
                )
                planningTarget = null
            }
        )
    }

    editingSavedRecipe?.let { saved ->
        RecipeEditDialog(
            recipe = saved,
            onDismiss = { editingSavedRecipe = null },
            onSave = { title, description, prep, servings, difficulty, dishType ->
                onUpdateSavedRecipe(
                    saved, title, description, prep, servings, difficulty, dishType
                )
                editingSavedRecipe = null
            }
        )
    }
}

private data class PlanningTarget(
    val recipe: GeneratedRecipeSuggestion,
    val recipeId: String?
)

@Composable
private fun RecipeSummaryCard(
    recipe: GeneratedRecipeSuggestion,
    isSaved: Boolean,
    isFavorite: Boolean,
    isReplacing: Boolean,
    onClick: () -> Unit,
    onReplace: (() -> Unit)?,
    onToggleFavorite: () -> Unit,
    onSendToPlanning: () -> Unit,
    onDeleteGenerated: (() -> Unit)?,
    onDeleteSaved: (() -> Unit)?,
    onEdit: (() -> Unit)? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { menuExpanded = true }
            )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = recipe.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (recipe.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = recipe.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isReplacing) {
                    Box(
                        modifier = Modifier.size(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    }
                } else {
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("recipe_actions")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.ai_recipe_actions),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            if (onReplace != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.ai_replace)) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onReplace()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isFavorite) stringResource(R.string.ai_remove_favorite)
                                        else stringResource(R.string.ai_save_favorite)
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Rounded.StarBorder
                                        else Icons.Rounded.Star,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onToggleFavorite()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.ai_send_planning)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onSendToPlanning()
                                }
                            )
                            if (onEdit != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.recipe_edit)) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Edit, contentDescription = null)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onEdit()
                                    }
                                )
                            }
                            if (onDeleteSaved != null || onDeleteGenerated != null) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (onDeleteSaved != null) stringResource(R.string.ai_delete_recipe)
                                            else stringResource(R.string.ai_remove_proposal),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        if (onDeleteSaved != null) onDeleteSaved() else onDeleteGenerated?.invoke()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetaBadge(icon = Icons.Rounded.Schedule, text = "${recipe.prepTimeMinutes} min")
                MetaBadge(icon = Icons.Rounded.Group, text = stringResource(R.string.recipe_servings_short, recipe.servings))
                MetaBadge(icon = Icons.Rounded.Restaurant, text = difficultyLabel(recipe.difficulty))
                if (recipe.dishType.isNotBlank()) {
                    MetaBadge(icon = Icons.Rounded.DinnerDining, text = dishTypeLabel(recipe.dishType))
                }
                if (isFavorite) {
                    MetaBadge(icon = Icons.Rounded.Star, text = stringResource(R.string.recipe_favorite_badge))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = FreshGreenContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = stringResource(R.string.recipe_available_count, recipe.availableIngredients.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = FreshGreen,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (recipe.missingIngredients.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = stringResource(R.string.recipe_missing_count, recipe.missingIngredients.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SendToPlanningDialog(
    recipeTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (dateEpochDay: Long, mealType: String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val today = remember { DateUtils.todayEpochDay() }
    var selectedDay by remember { mutableStateOf(today) }
    var mealType by remember { mutableStateOf("DINNER") }
    val days = remember(today) { (0L..6L).map { today + it } }
    val mealOptions = listOf(
        "BREAKFAST" to stringResource(R.string.meal_breakfast),
        "LUNCH" to stringResource(R.string.meal_lunch),
        "DINNER" to stringResource(R.string.meal_dinner)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ai_send_planning)) },
        text = {
            Column {
                Text(
                    text = recipeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.planning_day_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    days.forEach { day ->
                        FilterChip(
                            selected = selectedDay == day,
                            onClick = { selectedDay = day },
                            label = { Text(DateUtils.planningDayTitle(context, day, today)) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.ai_meal_time),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    mealOptions.forEach { (value, label) ->
                        FilterChip(
                            selected = mealType == value,
                            onClick = { mealType = value },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedDay, mealType) }) {
                Text(stringResource(R.string.action_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.update_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecipeDetailSheet(
    recipe: GeneratedRecipeSuggestion,
    alreadySaved: Boolean,
    onDismiss: () -> Unit,
    onSaveRecipe: () -> Unit,
    onAddMissingToShopping: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = recipe.title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.ai_close_recipe))
                }
            }

            if (recipe.description.isNotBlank()) {
                Text(
                    text = recipe.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetaBadge(Icons.Rounded.Schedule, "${recipe.prepTimeMinutes} min")
                MetaBadge(Icons.Rounded.Group, stringResource(R.string.planning_servings, recipe.servings))
                MetaBadge(Icons.Rounded.Restaurant, difficultyLabel(recipe.difficulty))
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.ai_ingredients_home),
                style = MaterialTheme.typography.titleMedium,
                color = FreshGreen
            )
            Spacer(modifier = Modifier.height(6.dp))
            recipe.availableIngredients.forEach { ing ->
                Row(
                    modifier = Modifier.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = FreshGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = ing, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (recipe.missingIngredients.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.ai_ingredients_missing),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                recipe.missingIngredients.forEach { ing ->
                    Text(
                        text = "• $ing",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onAddMissingToShopping(); onDismiss() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_missing_ingredients_button")
                ) {
                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.ai_add_missing))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.recipe_preparation),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            recipe.steps.forEachIndexed { index, step ->
                Row(
                    modifier = Modifier.padding(vertical = 5.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (!alreadySaved) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onSaveRecipe,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_ai_recipe_button")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.ai_save_recipe))
                }
            }
        }
    }
}

@Composable
private fun mealOptionLabel(meal: String): String = when (meal) {
    "Tutto" -> stringResource(R.string.meal_all)
    "Colazione" -> stringResource(R.string.meal_breakfast)
    "Pranzo" -> stringResource(R.string.meal_lunch)
    "Cena" -> stringResource(R.string.meal_dinner)
    "Spuntino" -> stringResource(R.string.meal_snack)
    "Dolce" -> stringResource(R.string.meal_dessert)
    else -> meal
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecipeEditDialog(
    recipe: SavedRecipe,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Int, String, String) -> Unit
) {
    var title by remember(recipe.id) { mutableStateOf(recipe.title) }
    var description by remember(recipe.id) { mutableStateOf(recipe.description) }
    var prepText by remember(recipe.id) { mutableStateOf(recipe.prepTimeMinutes.toString()) }
    var servingsText by remember(recipe.id) { mutableStateOf(recipe.servings.toString()) }
    var difficulty by remember(recipe.id) { mutableStateOf(recipe.difficulty.ifBlank { "Facile" }) }
    var dishType by remember(recipe.id) { mutableStateOf(recipe.dishType) }
    val difficulties = listOf("Facile", "Media", "Difficile")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.recipe_edit)) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text(stringResource(R.string.label_title)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(400) },
                    label = { Text(stringResource(R.string.recipe_description_label)) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = prepText,
                        onValueChange = { input -> prepText = input.filter { it.isDigit() }.take(3) },
                        label = { Text(stringResource(R.string.recipe_prep_label)) },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = servingsText,
                        onValueChange = { input -> servingsText = input.filter { it.isDigit() }.take(2) },
                        label = { Text(stringResource(R.string.recipe_servings_label)) },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.recipe_difficulty_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    difficulties.forEach { option ->
                        FilterChip(
                            selected = difficulty == option,
                            onClick = { difficulty = option },
                            label = { Text(difficultyLabel(option)) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.dish_type_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DishTypes.forEach { type ->
                        FilterChip(
                            selected = dishType == type,
                            onClick = { dishType = if (dishType == type) "" else type },
                            label = { Text(dishTypeLabel(type)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        title.trim(),
                        description.trim(),
                        prepText.toIntOrNull()?.coerceIn(1, 600) ?: recipe.prepTimeMinutes,
                        servingsText.toIntOrNull()?.coerceIn(1, 30) ?: recipe.servings,
                        difficulty,
                        dishType
                    )
                },
                enabled = title.isNotBlank()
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

