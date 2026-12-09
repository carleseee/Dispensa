package com.carlese.dispensa.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.Edit
import com.carlese.dispensa.app.ui.icons.ShoppingListIcon
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import com.carlese.dispensa.app.ui.components.DispensaFilterChip
import com.carlese.dispensa.app.ui.components.DispensaSwitch
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.model.GeneratedRecipeSuggestion
import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.data.model.SavedRecipe
import com.carlese.dispensa.app.data.model.ShoppingItem
import com.carlese.dispensa.app.data.model.ShoppingList
import com.carlese.dispensa.app.data.model.toSuggestion
import com.carlese.dispensa.app.ui.components.FormPopup
import com.carlese.dispensa.app.ui.components.PeopleStepper
import com.carlese.dispensa.app.ui.components.RecipeCreateActionsSheet
import com.carlese.dispensa.app.ui.components.ClearTextTrailingIcon
import com.carlese.dispensa.app.ui.components.LabeledField
import com.carlese.dispensa.app.ui.components.SentenceCaseKeyboardOptions
import com.carlese.dispensa.app.ui.theme.FreshGreen
import com.carlese.dispensa.app.ui.theme.FreshGreenContainer
import com.carlese.dispensa.app.ui.theme.LocalDispensaAccent
import com.carlese.dispensa.app.ui.theme.LocalOnDispensaAccent
import com.carlese.dispensa.app.ui.viewmodel.AiRecipesUiState
import com.carlese.dispensa.app.ui.viewmodel.HouseDashboardData
import com.carlese.dispensa.app.ui.viewmodel.RecipeImportUiState
import com.carlese.dispensa.app.util.DateUtils
import com.carlese.dispensa.app.util.IngredientMatcher
import com.carlese.dispensa.app.util.IngredientScaler
import com.carlese.dispensa.app.util.RecipeShoppingLinks
import com.carlese.dispensa.app.util.withCapitalInitial
import kotlinx.coroutines.delay
import androidx.compose.ui.res.stringResource
import com.carlese.dispensa.app.ui.components.SwipeActionRow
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
    recipeImportState: RecipeImportUiState,
    initialImportUrl: String?,
    onConsumeImportUrl: () -> Unit,
    onAnalyzeImport: (String) -> Unit,
    onResetImport: () -> Unit,
    initialAntiWasteTrigger: Boolean,
    onConsumeAntiWasteTrigger: () -> Unit,
    initialNewRecipeTrigger: Boolean,
    onConsumeNewRecipeTrigger: () -> Unit,
    initialChefAiTrigger: Boolean,
    onConsumeChefAiTrigger: () -> Unit,
    initialOpenRecipeId: String?,
    onConsumeOpenRecipe: () -> Unit,
    onGenerateRecipes: (mealFilter: String, antiWasteOnly: Boolean, preference: String) -> Unit,
    onReplaceRecipe: (index: Int, mealFilter: String, antiWasteOnly: Boolean, preference: String) -> Unit,
    replacingRecipeIndex: Int? = null,
    onSaveRecipe: (GeneratedRecipeSuggestion) -> Unit,
    onSendToPlanning: (GeneratedRecipeSuggestion, String?, Long, String) -> Unit,
    onAddMissingToShopping: (List<String>, String, String?) -> Unit,
    onUpdateRecipeShopping: (String, List<String>, List<String>) -> Unit,
    onDeleteGeneratedRecipe: (Int) -> Unit,
    onDeleteSavedRecipe: (SavedRecipe, List<String>) -> Unit,
    onUpdateSavedRecipe: (SavedRecipe, String, List<String>, List<String>, Int, Int, String, String) -> Unit,
    onCreateRecipe: (String, List<String>, List<String>, Int, Int, String, String) -> Unit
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
    var selectedRecipeForSheet by remember { mutableStateOf<RecipeSheetTarget?>(null) }
    var planningTarget by remember { mutableStateOf<PlanningTarget?>(null) }
    var pendingShoppingIngredients by remember { mutableStateOf<PendingShoppingIngredients?>(null) }
    var shoppingPeopleTarget by remember { mutableStateOf<ShoppingPeopleTarget?>(null) }
    var savingPeopleTarget by remember { mutableStateOf<GeneratedRecipeSuggestion?>(null) }
    var savedSearch by remember { mutableStateOf("") }
    var savedDishFilter by remember { mutableStateOf("ALL") }
    var savedExpanded by remember { mutableStateOf(false) }
    var savedSectionExpanded by remember { mutableStateOf(true) }
    var aiSectionExpanded by remember { mutableStateOf(true) }
    var editingSavedRecipe by remember { mutableStateOf<SavedRecipe?>(null) }
    var deletingSavedRecipe by remember { mutableStateOf<SavedRecipe?>(null) }
    var creatingRecipe by remember { mutableStateOf(false) }
    var showChefAi by remember { mutableStateOf(false) }
    var showRecipeActions by rememberSaveable { mutableStateOf(false) }
    var importSheetOpen by rememberSaveable { mutableStateOf(false) }
    var importUrlDraft by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val recipeUnavailableMessage = stringResource(R.string.msg_recipe_unavailable)

    val mealOptions = listOf("Tutto", "Colazione", "Pranzo", "Cena", "Spuntino", "Dolce")

    LaunchedEffect(aiState) {
        if (aiState !is AiRecipesUiState.Idle) aiSectionExpanded = true
    }

    LaunchedEffect(initialAntiWasteTrigger) {
        if (initialAntiWasteTrigger) {
            antiWasteOnly = true
            onConsumeAntiWasteTrigger()
            if (data.items.isNotEmpty()) {
                onGenerateRecipes(mealFilter, true, customPreference)
            }
        }
    }

    LaunchedEffect(initialNewRecipeTrigger) {
        if (initialNewRecipeTrigger) {
            showRecipeActions = true
            onConsumeNewRecipeTrigger()
        }
    }

    LaunchedEffect(initialImportUrl) {
        val url = initialImportUrl
        if (!url.isNullOrBlank()) {
            importUrlDraft = url
            importSheetOpen = true
            onAnalyzeImport(url)
            onConsumeImportUrl()
        }
    }

    LaunchedEffect(initialChefAiTrigger) {
        if (initialChefAiTrigger) {
            showChefAi = !showChefAi
            if (showChefAi) {
                savedSectionExpanded = false
                savedExpanded = false
            }
            onConsumeChefAiTrigger()
        }
    }

    LaunchedEffect(initialOpenRecipeId, data.savedRecipes) {
        val recipeId = initialOpenRecipeId ?: return@LaunchedEffect
        val saved = data.savedRecipes.firstOrNull { it.id == recipeId }
        if (saved != null) {
            val mapped = IngredientMatcher.correctRecipe(saved.toSuggestion(), data.items)
            selectedRecipeForSheet = RecipeSheetTarget(
                recipe = mapped,
                alreadySaved = true,
                recipeId = saved.id
            )
        } else {
            Toast.makeText(
                context,
                recipeUnavailableMessage,
                Toast.LENGTH_SHORT
            ).show()
        }
        onConsumeOpenRecipe()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // AI Chef header — clean Material 3 card, consistent with the rest of the app.
        item {
            TabHeaderCard(
                title = stringResource(R.string.nav_chef),
                subtitle = stringResource(R.string.ai_subtitle),
                icon = { TabHeaderIcon(Icons.Rounded.Restaurant) }
            )
        }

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

        if (showChefAi) {
        // Compact meal selection box
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = stringResource(R.string.ai_meals_box),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            mealOptions.forEach { meal ->
                                DispensaFilterChip(
                                    selected = mealFilter == meal,
                                    onClick = { mealFilter = meal },
                                    label = { Text(mealOptionLabel(meal)) },
                                    modifier = Modifier.height(32.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Generator Controls Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant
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
                        DispensaSwitch(
                            checked = antiWasteOnly,
                            onCheckedChange = { antiWasteOnly = it },
                            modifier = Modifier.testTag("anti_waste_switch")
                        )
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LocalDispensaAccent.current,
                            contentColor = LocalOnDispensaAccent.current
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("generate_ai_recipes_button")
                    ) {
                        if (aiState is AiRecipesUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = LocalOnDispensaAccent.current,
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
                                modifier = Modifier.size(20.dp)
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

        // AI recipes box
        if (aiState !is AiRecipesUiState.Idle) {
            item {
                RecipeSectionBox(
                    title = stringResource(R.string.ai_recipes_box),
                    count = (aiState as? AiRecipesUiState.Success)?.recipes?.size,
                    expanded = aiSectionExpanded,
                    onToggle = { aiSectionExpanded = !aiSectionExpanded }
                ) {
                    when (aiState) {
                        is AiRecipesUiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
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
                        is AiRecipesUiState.Success -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                aiState.recipes.forEachIndexed { index, rawRecipe ->
                                    val recipe = IngredientMatcher.correctRecipe(rawRecipe, data.items)
                                    key(index, recipe.title) {
                                        SwipeActionRow(
                                            onSwipeStartToEnd = { onDeleteGeneratedRecipe(index) },
                                            onSwipeEndToStart = {
                                                planningTarget = PlanningTarget(recipe, null)
                                            },
                                            startIcon = Icons.Rounded.DeleteOutline,
                                            startLabel = stringResource(R.string.action_delete),
                                            endIcon = Icons.Rounded.CalendarMonth,
                                            endLabel = stringResource(R.string.ai_send_planning),
                                            shape = RoundedCornerShape(20.dp)
                                        ) {
                                            RecipeSummaryCard(
                                                recipe = recipe,
                                                isReplacing = replacingRecipeIndex == index,
                                                onClick = {
                                                    selectedRecipeForSheet = RecipeSheetTarget(recipe, false)
                                                },
                                                onReplace = {
                                                    onReplaceRecipe(
                                                        index,
                                                        mealFilter,
                                                        antiWasteOnly,
                                                        customPreference
                                                    )
                                                },
                                                onSave = { savingPeopleTarget = recipe },
                                                onSendToPlanning = {
                                                    planningTarget = PlanningTarget(recipe, null)
                                                },
                                                onSendMissingToShopping = {
                                                    shoppingPeopleTarget =
                                                        ShoppingPeopleTarget(recipe, null)
                                                },
                                                onDeleteGenerated = { onDeleteGeneratedRecipe(index) },
                                                onDeleteSaved = null,
                                                onEdit = null
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        is AiRecipesUiState.Loading -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = stringResource(R.string.ai_generating),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        AiRecipesUiState.Idle -> Unit
                    }
                }
            }
        }
        }

        // Personal recipes box
        item {
            RecipeSectionBox(
                title = stringResource(R.string.ai_recipe_book, data.savedRecipes.size),
                expanded = savedSectionExpanded,
                onToggle = { savedSectionExpanded = !savedSectionExpanded }
            ) {
                Spacer(modifier = Modifier.height(4.dp))
                if (data.savedRecipes.isEmpty()) {
                    Text(
                        text = stringResource(R.string.recipe_personal_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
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
                            .testTag("saved_recipe_search")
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
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (savedSearch.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.recipe_search_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = savedSearch,
                                    onValueChange = { savedSearch = it },
                                    singleLine = true,
                                    keyboardOptions = SentenceCaseKeyboardOptions,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (savedSearch.isNotEmpty()) {
                                IconButton(
                                    onClick = { savedSearch = "" },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    val dishTypesPresent = data.savedRecipes.map { it.dishType }
                        .filter { it.isNotBlank() }
                        .distinct()
                    if (dishTypesPresent.size > 1) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DispensaFilterChip(
                                selected = savedDishFilter == "ALL",
                                onClick = { savedDishFilter = "ALL" },
                                label = { Text(stringResource(R.string.meal_all)) }
                            )
                            dishTypesPresent.forEach { type ->
                                DispensaFilterChip(
                                    selected = savedDishFilter == type,
                                    onClick = { savedDishFilter = type },
                                    label = { Text(dishTypeLabel(type)) }
                                )
                            }
                        }
                    }

                    val filtered = data.savedRecipes.filter { recipe ->
                        (savedDishFilter == "ALL" || recipe.dishType == savedDishFilter) &&
                            (savedSearch.isBlank() ||
                                recipe.title.contains(savedSearch, ignoreCase = true) ||
                                recipe.description.contains(savedSearch, ignoreCase = true))
                    }.sortedBy { it.title.lowercase() }
                    val visible = if (savedExpanded || savedSearch.isNotBlank() || savedDishFilter != "ALL") {
                        filtered
                    } else {
                        filtered.take(6)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    if (filtered.isEmpty()) {
                        Text(
                            text = if (savedSearch.isNotBlank() || savedDishFilter != "ALL") {
                                stringResource(R.string.recipe_no_results)
                            } else {
                                stringResource(R.string.recipe_personal_empty)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            visible.forEach { saved ->
                                val mappedRaw = GeneratedRecipeSuggestion(
                                    title = saved.title,
                                    description = saved.description,
                                    prepTimeMinutes = saved.prepTimeMinutes,
                                    servings = saved.servings,
                                    difficulty = saved.difficulty,
                                    availableIngredients = saved.availableIngredients,
                                    missingIngredients = saved.missingIngredients,
                                    steps = saved.steps,
                                    dishType = saved.dishType,
                                    sourceUrl = saved.sourceUrl,
                                    sourceName = saved.sourceName,
                                    sourceLanguage = saved.sourceLanguage,
                                    imageUrl = saved.imageUrl,
                                    originalTitle = saved.originalTitle,
                                    originalDescription = saved.originalDescription,
                                    originalIngredients = saved.originalIngredients,
                                    originalSteps = saved.originalSteps
                                )
                                val mapped = IngredientMatcher.correctRecipe(mappedRaw, data.items)
                                key(saved.id) {
                                    SwipeActionRow(
                                        onSwipeStartToEnd = { deletingSavedRecipe = saved },
                                        onSwipeEndToStart = {
                                            planningTarget = PlanningTarget(mapped, saved.id)
                                        },
                                        startIcon = Icons.Rounded.DeleteOutline,
                                        startLabel = stringResource(R.string.action_delete),
                                        endIcon = Icons.Rounded.CalendarMonth,
                                        endLabel = stringResource(R.string.ai_send_planning),
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        RecipeSummaryCard(
                                            recipe = mapped,
                                            isReplacing = false,
                                            onClick = {
                                                selectedRecipeForSheet = RecipeSheetTarget(
                                                    mapped,
                                                    alreadySaved = true,
                                                    recipeId = saved.id
                                                )
                                            },
                                            onReplace = null,
                                            onSendToPlanning = {
                                                planningTarget = PlanningTarget(mapped, saved.id)
                                            },
                                            onSendMissingToShopping = {
                                                shoppingPeopleTarget = ShoppingPeopleTarget(mapped, saved.id)
                                            },
                                            onDeleteGenerated = null,
                                            onDeleteSaved = { deletingSavedRecipe = saved },
                                            onEdit = { editingSavedRecipe = saved }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!savedExpanded && filtered.size > 6 && savedSearch.isBlank() && savedDishFilter == "ALL") {
                        TextButton(onClick = { savedExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.recipe_show_all, filtered.size))
                        }
                    }
                    if (savedExpanded && filtered.size > 6) {
                        TextButton(onClick = { savedExpanded = false }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.recipe_show_less))
                        }
                    }
                }
            }
        }
    }

    selectedRecipeForSheet?.let { target ->
        val recipe = IngredientMatcher.correctRecipe(target.recipe, data.items)
        RecipeDetailSheet(
            recipe = recipe,
            pantryItems = data.items,
            alreadySaved = target.alreadySaved,
            isGuest = isGuest,
            houseMemberCount = data.members.size,
            recipeId = target.recipeId,
            shoppingItems = data.shoppingItems,
            onDismiss = { selectedRecipeForSheet = null },
            onSaveRecipe = { scaled ->
                onSaveRecipe(scaled)
                selectedRecipeForSheet = null
            },
            onAddMissingToShopping = { missing ->
                pendingShoppingIngredients = PendingShoppingIngredients(missing, target.recipeId)
            },
            onUpdateShoppingList = { scaledMissing ->
                target.recipeId?.let { id ->
                    onUpdateRecipeShopping(id, recipe.missingIngredients, scaledMissing)
                }
                selectedRecipeForSheet = null
            }
        )
    }

    planningTarget?.let { target ->
        val recipe = IngredientMatcher.correctRecipe(target.recipe, data.items)
        SendToPlanningDialog(
            recipeTitle = recipe.title,
            recipeServings = recipe.servings,
            defaultPeopleCount = defaultPeopleFor(recipe.servings, isGuest, data.members.size),
            onDismiss = { planningTarget = null },
            onConfirm = { dateEpochDay, mealType, peopleCount ->
                val scaled = IngredientScaler.scaledForPeople(recipe, peopleCount)
                onSendToPlanning(
                    scaled,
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
            onSave = { title, ingredients, prep, servings, difficulty, dishType ->
                val (available, missing) = IngredientMatcher.classify(ingredients, data.items)
                onUpdateSavedRecipe(
                    saved, title, available, missing, prep, servings, difficulty, dishType
                )
                editingSavedRecipe = null
            }
        )
    }

    if (creatingRecipe) {
        RecipeEditDialog(
            recipe = SavedRecipe(),
            isNew = true,
            onDismiss = { creatingRecipe = false },
            onSave = { title, ingredients, prep, servings, difficulty, dishType ->
                val (available, missing) = IngredientMatcher.classify(ingredients, data.items)
                onCreateRecipe(title, available, missing, prep, servings, difficulty, dishType)
                creatingRecipe = false
            }
        )
    }

    if (showRecipeActions) {
        RecipeCreateActionsSheet(
            onDismiss = { showRecipeActions = false },
            onManualEntry = {
                showRecipeActions = false
                creatingRecipe = true
            },
            onImportLink = {
                showRecipeActions = false
                importUrlDraft = ""
                importSheetOpen = true
            }
        )
    }

    if (importSheetOpen) {
        ImportRecipeSheet(
            state = recipeImportState,
            initialUrl = importUrlDraft,
            pantryItems = data.items,
            isGuest = isGuest,
            houseMemberCount = data.members.size,
            onDismiss = {
                importSheetOpen = false
                onResetImport()
            },
            onAnalyze = onAnalyzeImport,
            onSave = { suggestion, addMissing ->
                onSaveRecipe(suggestion)
                if (addMissing) {
                    pendingShoppingIngredients = PendingShoppingIngredients(
                        suggestion.missingIngredients,
                        null
                    )
                }
                importSheetOpen = false
                onResetImport()
            }
        )
    }

    deletingSavedRecipe?.let { recipe ->
        val associated = associatedShoppingItems(recipe, data.shoppingItems, data.savedRecipes)
        DeleteSavedRecipeDialog(
            recipeTitle = recipe.title,
            associatedCount = associated.size,
            onDismiss = { deletingSavedRecipe = null },
            onDelete = { removeIngredients ->
                onDeleteSavedRecipe(
                    recipe,
                    if (removeIngredients) associated.map { it.id } else emptyList()
                )
                deletingSavedRecipe = null
            }
        )
    }

    savingPeopleTarget?.let { recipe ->
        PeopleCountDialog(
            recipeTitle = recipe.title,
            recipeServings = recipe.servings,
            defaultPeopleCount = defaultPeopleFor(recipe.servings, isGuest, data.members.size),
            confirmLabel = stringResource(R.string.ai_save_recipe),
            onDismiss = { savingPeopleTarget = null },
            onConfirm = { people ->
                onSaveRecipe(IngredientScaler.scaledForPeople(recipe, people))
                savingPeopleTarget = null
            }
        )
    }

    shoppingPeopleTarget?.let { target ->
        val recipe = target.recipe
        PeopleCountDialog(
            recipeTitle = recipe.title,
            recipeServings = recipe.servings,
            defaultPeopleCount = defaultPeopleFor(recipe.servings, isGuest, data.members.size),
            confirmLabel = stringResource(R.string.action_add),
            onDismiss = { shoppingPeopleTarget = null },
            onConfirm = { people ->
                val scaled = IngredientScaler.scaledForPeople(recipe, people)
                pendingShoppingIngredients = PendingShoppingIngredients(
                    scaled.missingIngredients,
                    target.recipeId
                )
                shoppingPeopleTarget = null
            }
        )
    }

    pendingShoppingIngredients?.let { pending ->
        ShoppingListPickerDialog(
            lists = data.shoppingLists,
            onDismiss = { pendingShoppingIngredients = null },
            onSelect = { list ->
                onAddMissingToShopping(pending.ingredients, list.id, pending.recipeId)
                pendingShoppingIngredients = null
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

private fun associatedShoppingItems(
    recipe: SavedRecipe,
    shoppingItems: List<ShoppingItem>,
    savedRecipes: List<SavedRecipe>
): List<ShoppingItem> {
    val explicitOrMissing = RecipeShoppingLinks.itemsGeneratedBy(recipe, shoppingItems)
    val originalKeys = recipe.originalIngredients
        .map { IngredientMatcher.canonicalName(it) }
        .filter { it.isNotBlank() }
        .toSet()
    val legacyOriginalNames = shoppingItems.filter { item ->
        item.sourceReason == "AI_RECIPE" &&
            item.sourceRecipeIds.isEmpty() &&
            IngredientMatcher.canonicalName(item.name) in originalKeys
    }
    return (explicitOrMissing + legacyOriginalNames)
        .distinctBy { it.id }
        .filter { item ->
            RecipeShoppingLinks.candidates(item, savedRecipes).none { it.id != recipe.id }
        }
}

@Composable
private fun DeleteSavedRecipeDialog(
    recipeTitle: String,
    associatedCount: Int,
    onDismiss: () -> Unit,
    onDelete: (removeIngredients: Boolean) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.recipe_delete_title)) },
        text = {
            Text(recipeTitle, style = MaterialTheme.typography.titleSmall)
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.update_cancel),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                TextButton(
                    onClick = { onDelete(false) },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.recipe_delete_only),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                TextButton(
                    onClick = { onDelete(true) },
                    enabled = associatedCount > 0,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.recipe_delete_with_shopping),
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    )
}

@Composable
private fun RecipeSectionBox(
    title: String,
    count: Int? = null,
    expanded: Boolean = true,
    onToggle: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (onToggle != null) {
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggle() }
                                .padding(vertical = 2.dp)
                        } else {
                            Modifier
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )
                if (count != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "($count)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (onToggle != null) {
                    Icon(
                        imageVector = if (expanded) {
                            Icons.Rounded.KeyboardArrowUp
                        } else {
                            Icons.Rounded.KeyboardArrowDown
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (expanded) {
                Spacer(modifier = Modifier.height(12.dp))
                content()
            }
        }
    }
}

private data class PlanningTarget(
    val recipe: GeneratedRecipeSuggestion,
    val recipeId: String?
)

private data class RecipeSheetTarget(
    val recipe: GeneratedRecipeSuggestion,
    val alreadySaved: Boolean,
    val recipeId: String? = null
)

private data class ShoppingPeopleTarget(
    val recipe: GeneratedRecipeSuggestion,
    val recipeId: String?
)

private data class PendingShoppingIngredients(
    val ingredients: List<String>,
    val recipeId: String?
)

private fun defaultPeopleFor(
    servings: Int,
    isGuest: Boolean,
    houseMemberCount: Int
): Int = (if (!isGuest && houseMemberCount > 0) houseMemberCount else servings)
    .coerceIn(1, 20)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecipeSummaryCard(
    recipe: GeneratedRecipeSuggestion,
    isReplacing: Boolean,
    onClick: () -> Unit,
    onReplace: (() -> Unit)?,
    onSave: (() -> Unit)? = null,
    onSendToPlanning: () -> Unit,
    onSendMissingToShopping: (() -> Unit)? = null,
    onDeleteGenerated: (() -> Unit)?,
    onDeleteSaved: (() -> Unit)?,
    onEdit: (() -> Unit)? = null
) {
    var actionsOpen by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { actionsOpen = true }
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
                    IconButton(
                        onClick = { actionsOpen = true },
                        modifier = Modifier.testTag("recipe_actions")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.ai_recipe_actions),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MetaBadge(icon = Icons.Rounded.Schedule, text = "${recipe.prepTimeMinutes} min")
                MetaBadge(icon = Icons.Rounded.Group, text = stringResource(R.string.recipe_servings_short, recipe.servings))
                MetaBadge(icon = Icons.Rounded.Restaurant, text = difficultyLabel(recipe.difficulty))
                if (recipe.dishType.isNotBlank()) {
                    MetaBadge(icon = Icons.Rounded.DinnerDining, text = dishTypeLabel(recipe.dishType))
                }
                if (recipe.sourceLanguage.isNotBlank()) {
                    MetaBadge(
                        icon = Icons.Rounded.Language,
                        text = recipe.sourceLanguage.uppercase()
                    )
                }
                if (recipe.originalTitle.isNotBlank()) {
                    MetaBadge(
                        icon = Icons.Rounded.Translate,
                        text = stringResource(R.string.recipe_translated_badge)
                    )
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

    if (actionsOpen) {
        ContextActionsSheet(
            title = recipe.title,
            subtitle = "${recipe.prepTimeMinutes} min · " +
                stringResource(R.string.recipe_servings_short, recipe.servings),
            icon = Icons.Rounded.Restaurant,
            actions = buildList {
                if (onReplace != null) {
                    add(
                        ContextAction(
                            icon = Icons.Rounded.Refresh,
                            label = stringResource(R.string.ai_replace),
                            onClick = onReplace
                        )
                    )
                }
                if (onSave != null) {
                    add(
                        ContextAction(
                            icon = Icons.Rounded.BookmarkAdd,
                            label = stringResource(R.string.ai_save_recipe),
                            onClick = onSave
                        )
                    )
                }
                add(
                    ContextAction(
                        icon = Icons.Rounded.CalendarMonth,
                        label = stringResource(R.string.ai_send_planning),
                        onClick = onSendToPlanning
                    )
                )
                if (onSendMissingToShopping != null && recipe.missingIngredients.isNotEmpty()) {
                    add(
                        ContextAction(
                            icon = Icons.Rounded.AddShoppingCart,
                            label = stringResource(R.string.recipe_send_to_shopping),
                            onClick = onSendMissingToShopping
                        )
                    )
                }
                if (onEdit != null) {
                    add(
                        ContextAction(
                            icon = Icons.Rounded.Edit,
                            label = stringResource(R.string.recipe_edit),
                            onClick = onEdit
                        )
                    )
                }
                if (onDeleteSaved != null || onDeleteGenerated != null) {
                    add(
                        ContextAction(
                            icon = Icons.Rounded.DeleteOutline,
                            label = stringResource(
                                if (onDeleteSaved != null) R.string.ai_delete_recipe
                                else R.string.ai_remove_proposal
                            ),
                            destructive = true,
                            onClick = {
                                if (onDeleteSaved != null) onDeleteSaved()
                                else onDeleteGenerated?.invoke()
                            }
                        )
                    )
                }
            },
            onDismiss = { actionsOpen = false }
        )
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
    recipeServings: Int,
    defaultPeopleCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (dateEpochDay: Long, mealType: String, peopleCount: Int) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val today = remember { DateUtils.todayEpochDay() }
    var selectedDay by remember { mutableStateOf(today) }
    var mealType by remember { mutableStateOf("DINNER") }
    var peopleCount by remember { mutableStateOf(defaultPeopleCount) }
    val days = remember(today) { (0L..6L).map { today + it } }
    val mealOptions = listOf(
        "BREAKFAST" to stringResource(R.string.meal_breakfast),
        "LUNCH" to stringResource(R.string.meal_lunch),
        "DINNER" to stringResource(R.string.meal_dinner)
    )

    FormPopup(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.ai_send_planning),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.update_close))
                }
            }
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
                    DispensaFilterChip(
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
                    DispensaFilterChip(
                        selected = mealType == value,
                        onClick = { mealType = value },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.recipe_people_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        R.string.recipe_people_summary,
                        peopleCount,
                        recipeServings
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                PeopleStepper(
                    people = peopleCount,
                    onPeopleChange = { peopleCount = it }
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = { onConfirm(selectedDay, mealType, peopleCount) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LocalDispensaAccent.current,
                    contentColor = LocalOnDispensaAccent.current
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(stringResource(R.string.action_add))
            }
        }
    }
}

@Composable
private fun PeopleCountDialog(
    recipeTitle: String,
    recipeServings: Int,
    defaultPeopleCount: Int,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var people by remember { mutableStateOf(defaultPeopleCount) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.recipe_people_label)) },
        text = {
            Column {
                Text(recipeTitle, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.recipe_people_summary, people, recipeServings),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    PeopleStepper(
                        people = people,
                        onPeopleChange = { people = it }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(people) }) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.update_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RecipeDetailSheet(
    recipe: GeneratedRecipeSuggestion,
    pantryItems: List<PantryItem>,
    alreadySaved: Boolean,
    isGuest: Boolean,
    houseMemberCount: Int,
    recipeId: String?,
    shoppingItems: List<ShoppingItem>,
    onDismiss: () -> Unit,
    onSaveRecipe: (GeneratedRecipeSuggestion) -> Unit,
    onAddMissingToShopping: (List<String>) -> Unit,
    onUpdateShoppingList: (List<String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    var showOriginal by remember(recipe) { mutableStateOf(false) }
    val hasOriginal = recipe.originalTitle.isNotBlank()
    val displayTitle = if (showOriginal) recipe.originalTitle.ifBlank { recipe.title } else recipe.title
    val displayDescription = if (showOriginal) {
        recipe.originalDescription.ifBlank { recipe.description }
    } else {
        recipe.description
    }
    val (baseAvailable, baseMissing) = if (showOriginal && recipe.originalIngredients.isNotEmpty()) {
        IngredientMatcher.classify(recipe.originalIngredients, pantryItems)
    } else {
        recipe.availableIngredients to recipe.missingIngredients
    }
    val defaultPeople = remember(recipe.servings, isGuest, houseMemberCount) {
        defaultPeopleFor(recipe.servings, isGuest, houseMemberCount)
    }
    var peopleCount by remember(recipe, defaultPeople) { mutableStateOf(defaultPeople) }
    val scaleFactor = if (recipe.servings > 0) {
        peopleCount.toDouble() / recipe.servings
    } else {
        1.0
    }
    val displayAvailable = IngredientScaler.scaleLines(baseAvailable, scaleFactor)
    val displayMissing = IngredientScaler.scaleLines(baseMissing, scaleFactor)
    val baseMissingNames = recipe.missingIngredients
        .map { IngredientMatcher.canonicalName(it) }
        .filter { it.isNotBlank() }
        .toSet()
    val hasShoppingItems = recipeId != null &&
        shoppingItems.any { item ->
            item.sourceReason == "AI_RECIPE" &&
                (recipeId in item.sourceRecipeIds ||
                    IngredientMatcher.canonicalName(item.name) in baseMissingNames)
        }
    val displaySteps = if (showOriginal) {
        recipe.originalSteps.ifEmpty { recipe.steps }
    } else {
        recipe.steps
    }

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
                    text = displayTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.ai_close_recipe))
                }
            }

            if (recipe.sourceUrl.isNotBlank()) {
                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(recipe.sourceUrl)))
                        }
                    }
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(recipe.sourceName.ifBlank { stringResource(R.string.recipe_import_open_source) })
                }
            }

            if (hasOriginal) {
                AssistChip(
                    onClick = { showOriginal = !showOriginal },
                    label = {
                        Text(
                            stringResource(
                                if (showOriginal) R.string.recipe_import_show_translation
                                else R.string.recipe_import_show_original
                            )
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = LocalDispensaAccent.current,
                        labelColor = LocalOnDispensaAccent.current,
                        leadingIconContentColor = LocalOnDispensaAccent.current
                    ),
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            if (displayDescription.isNotBlank()) {
                Text(
                    text = displayDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MetaBadge(Icons.Rounded.Schedule, "${recipe.prepTimeMinutes} min")
                MetaBadge(Icons.Rounded.Group, stringResource(R.string.planning_servings, recipe.servings))
                MetaBadge(Icons.Rounded.Restaurant, difficultyLabel(recipe.difficulty))
                if (recipe.sourceLanguage.isNotBlank()) {
                    MetaBadge(Icons.Rounded.Language, recipe.sourceLanguage.uppercase())
                }
                if (hasOriginal && !showOriginal) {
                    MetaBadge(
                        Icons.Rounded.Translate,
                        stringResource(R.string.recipe_translated_badge)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.recipe_people_label),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = stringResource(
                                R.string.recipe_people_summary,
                                peopleCount,
                                recipe.servings
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PeopleStepper(
                        people = peopleCount,
                        onPeopleChange = { peopleCount = it }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.ai_ingredients_home),
                style = MaterialTheme.typography.titleMedium,
                color = FreshGreen
            )
            Spacer(modifier = Modifier.height(6.dp))
            displayAvailable.forEach { ing ->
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

            if (displayMissing.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.ai_ingredients_missing),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                displayMissing.forEach { ing ->
                    Text(
                        text = "• $ing",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (hasShoppingItems) {
                    Button(
                        onClick = { onUpdateShoppingList(displayMissing); onDismiss() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LocalDispensaAccent.current,
                            contentColor = LocalOnDispensaAccent.current
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("update_recipe_shopping_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.recipe_update_shopping))
                    }
                } else {
                    Button(
                        onClick = { onAddMissingToShopping(displayMissing); onDismiss() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LocalDispensaAccent.current,
                            contentColor = LocalOnDispensaAccent.current
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("add_missing_ingredients_button")
                    ) {
                        Icon(Icons.Rounded.AddShoppingCart, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.ai_add_missing))
                    }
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
            displaySteps.forEachIndexed { index, step ->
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
                    onClick = {
                        onSaveRecipe(IngredientScaler.scaledForPeople(recipe, peopleCount))
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LocalDispensaAccent.current,
                        contentColor = LocalOnDispensaAccent.current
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
    isNew: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (String, List<String>, Int, Int, String, String) -> Unit
) {
    var title by remember(recipe.id) { mutableStateOf(recipe.title) }
    val initialIngredients = remember(recipe.id) {
        (recipe.availableIngredients + recipe.missingIngredients)
            .distinctBy { IngredientMatcher.normalize(it) }
    }
    val ingredients = remember(recipe.id) {
        mutableStateListOf<String>().apply { addAll(initialIngredients) }
    }
    var baseIngredients by remember(recipe.id) { mutableStateOf(initialIngredients) }
    var basePeople by remember(recipe.id) {
        mutableStateOf(recipe.servings.coerceIn(1, 20))
    }
    var ingredientDraft by remember(recipe.id) { mutableStateOf("") }
    var prepText by remember(recipe.id) { mutableStateOf(recipe.prepTimeMinutes.toString()) }
    var peopleCount by remember(recipe.id) { mutableStateOf(recipe.servings.coerceIn(1, 20)) }
    var difficulty by remember(recipe.id) { mutableStateOf(recipe.difficulty.ifBlank { "Facile" }) }
    var dishType by remember(recipe.id) { mutableStateOf(recipe.dishType) }
    val difficulties = listOf("Facile", "Media", "Difficile")

    fun syncBase() {
        baseIngredients = ingredients.toList()
        basePeople = peopleCount
    }

    fun commitIngredient() {
        val clean = ingredientDraft.trim().take(80)
        if (clean.isBlank()) return
        if (ingredients.none { IngredientMatcher.normalize(it) == IngredientMatcher.normalize(clean) }) {
            ingredients.add(clean)
        }
        ingredientDraft = ""
        syncBase()
    }

    fun changePeople(newPeople: Int) {
        if (newPeople == peopleCount) return
        val factor = newPeople.toDouble() / basePeople.coerceAtLeast(1)
        val scaled = baseIngredients.map { IngredientScaler.scaleLine(it, factor) }
        ingredients.clear()
        ingredients.addAll(scaled)
        if (ingredientDraft.isNotBlank()) {
            val draftFactor = newPeople.toDouble() / peopleCount.coerceAtLeast(1)
            ingredientDraft = IngredientScaler.scaleLine(ingredientDraft, draftFactor)
        }
        peopleCount = newPeople
    }

    FormPopup(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(if (isNew) R.string.recipe_new else R.string.recipe_edit),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.update_close))
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            LabeledField(
                label = stringResource(R.string.label_title),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    placeholder = { Text(stringResource(R.string.planning_free_dish_hint)) },
                    singleLine = true,
                    keyboardOptions = SentenceCaseKeyboardOptions,
                    shape = RoundedCornerShape(14.dp),
                    trailingIcon = {
                        ClearTextTrailingIcon(title) { title = "" }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LabeledField(
                    label = stringResource(R.string.label_ingredient),
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = ingredientDraft,
                        onValueChange = { ingredientDraft = it.take(80) },
                        placeholder = { Text(stringResource(R.string.planning_ingredient_hint)) },
                        singleLine = true,
                        trailingIcon = {
                            ClearTextTrailingIcon(ingredientDraft) { ingredientDraft = "" }
                        },
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Done,
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        keyboardActions = KeyboardActions(onDone = { commitIngredient() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { commitIngredient() },
                    enabled = ingredientDraft.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LocalDispensaAccent.current,
                        contentColor = LocalOnDispensaAccent.current
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("recipe_add_ingredient")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.planning_add_ingredient)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            if (ingredients.isEmpty()) {
                Text(
                    text = stringResource(R.string.planning_no_ingredients),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ingredients.forEachIndexed { index, ingredient ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ingredient,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        ingredientDraft = ingredient
                                        ingredients.removeAt(index)
                                        syncBase()
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = stringResource(R.string.planning_edit_ingredient),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        ingredients.removeAt(index)
                                        syncBase()
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.planning_remove_ingredient),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.planning_ingredients_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.dish_type_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    DishTypes.chunked((DishTypes.size + 1) / 2).forEach { rowTypes ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowTypes.forEach { type ->
                                DispensaFilterChip(
                                    selected = dishType == type,
                                    onClick = { dishType = if (dishType == type) "" else type },
                                    label = { Text(dishTypeLabel(type)) },
                                    modifier = Modifier.height(32.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LabeledField(
                    label = stringResource(R.string.recipe_prep_label),
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = prepText,
                        onValueChange = { input -> prepText = input.filter { it.isDigit() }.take(3) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.recipe_people_label),
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (!isNew) {
                            Text(
                                text = stringResource(
                                    R.string.recipe_people_summary,
                                    peopleCount,
                                    recipe.servings.coerceAtLeast(1)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    PeopleStepper(
                        people = peopleCount,
                        onPeopleChange = ::changePeople
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.recipe_difficulty_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                difficulties.forEach { option ->
                    DispensaFilterChip(
                        selected = difficulty == option,
                        onClick = { difficulty = option },
                        label = { Text(difficultyLabel(option)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    val pending = ingredientDraft.trim().take(80)
                    val finalIngredients = ingredients.toMutableList()
                    if (pending.isNotBlank() &&
                        finalIngredients.none {
                            IngredientMatcher.normalize(it) == IngredientMatcher.normalize(pending)
                        }
                    ) {
                        finalIngredients.add(pending)
                    }
                    onSave(
                        title.trim().withCapitalInitial(),
                        finalIngredients,
                        prepText.toIntOrNull()?.coerceIn(1, 600) ?: recipe.prepTimeMinutes,
                        peopleCount,
                        difficulty,
                        dishType
                    )
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LocalDispensaAccent.current,
                    contentColor = LocalOnDispensaAccent.current
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_recipe_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}
