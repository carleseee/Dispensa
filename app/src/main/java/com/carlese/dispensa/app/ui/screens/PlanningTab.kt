package com.carlese.dispensa.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import com.carlese.dispensa.app.ui.components.dishTypeLabel
import com.carlese.dispensa.app.ui.components.difficultyLabel
import com.carlese.dispensa.app.ui.components.DishTypes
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FreeBreakfast
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import com.carlese.dispensa.app.ui.components.DispensaFilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.carlese.dispensa.app.data.model.GeneratedRecipeSuggestion
import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.data.model.PlannedMeal
import com.carlese.dispensa.app.data.model.SavedRecipe
import com.carlese.dispensa.app.data.model.ShoppingItem
import com.carlese.dispensa.app.data.model.toSuggestion
import com.carlese.dispensa.app.ui.components.ClearTextTrailingIcon
import com.carlese.dispensa.app.ui.components.FormPopup
import com.carlese.dispensa.app.ui.components.LabeledField
import com.carlese.dispensa.app.ui.components.PeopleStepper
import com.carlese.dispensa.app.ui.components.SentenceCaseKeyboardOptions
import com.carlese.dispensa.app.ui.viewmodel.AiRecipesUiState
import com.carlese.dispensa.app.ui.viewmodel.HouseDashboardData
import com.carlese.dispensa.app.util.DateUtils
import com.carlese.dispensa.app.util.IngredientMatcher
import com.carlese.dispensa.app.util.IngredientScaler
import com.carlese.dispensa.app.util.XlsxWriter
import androidx.compose.ui.res.stringResource
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.ui.theme.LocalDispensaAccent
import com.carlese.dispensa.app.ui.theme.LocalOnDispensaAccent
import androidx.compose.material.icons.rounded.CalendarMonth
import com.carlese.dispensa.app.ui.components.TabHeaderCard
import com.carlese.dispensa.app.ui.components.TabHeaderIcon
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

private data class MealSection(
    val value: String,
    val labelRes: Int,
    val icon: ImageVector
)

private val mealSections = listOf(
    MealSection("BREAKFAST", R.string.meal_breakfast, Icons.Rounded.FreeBreakfast),
    MealSection("LUNCH", R.string.meal_lunch, Icons.Rounded.LunchDining),
    MealSection("DINNER", R.string.meal_dinner, Icons.Rounded.DinnerDining)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanningTab(
    data: HouseDashboardData,
    aiState: AiRecipesUiState,
    isGuest: Boolean = false,
    onAddGeneratedRecipe: (GeneratedRecipeSuggestion, Long, String) -> Unit,
    onAddSavedRecipe: (SavedRecipe, GeneratedRecipeSuggestion, Long, String) -> Unit,
    onAddFreeMeal: (String, List<String>, List<String>, Long, String, String, Int, Int, String) -> Unit,
    onDeletePlannedMeal: (PlannedMeal) -> Unit,
    onUpdatePlannedMeal: (PlannedMeal, Long, String) -> Unit,
    onAddMissingToShopping: (List<String>) -> Unit,
    onOpenChefAi: () -> Unit,
    addRequestToken: Int = 0,
    onAddRequestConsumed: () -> Unit = {}
) {
    val today = remember { DateUtils.todayEpochDay() }
    var selectedDay by rememberSaveable { mutableStateOf(today) }
    var monthView by rememberSaveable { mutableStateOf(false) }
    var pickerSlot by remember { mutableStateOf<MealSection?>(null) }
    var detailMeal by remember { mutableStateOf<PlannedMeal?>(null) }
    var mealActionsTarget by remember { mutableStateOf<PlannedMeal?>(null) }
    var editingMeal by remember { mutableStateOf<PlannedMeal?>(null) }
    LaunchedEffect(addRequestToken) {
        if (addRequestToken > 0) {
            pickerSlot = mealSections.firstOrNull { it.value == "LUNCH" } ?: mealSections.first()
            onAddRequestConsumed()
        }
    }
    val weekStart = DateUtils.startOfWeek(selectedDay)
    val monthStart = DateUtils.monthStart(selectedDay)
    val monthLength = DateUtils.daysInMonth(monthStart)
    val periodStart = if (monthView) monthStart else weekStart
    val periodEnd = if (monthView) monthStart + monthLength - 1 else weekStart + 6
    val periodMeals = data.plannedMeals.filter { it.dateEpochDay in periodStart..periodEnd }
    val selectedMeals = data.plannedMeals.filter { it.dateEpochDay == selectedDay }
    val displayMeals = remember(selectedMeals, data.items) {
        selectedMeals.map { meal ->
            val allIngredients = (meal.availableIngredients + meal.missingIngredients)
                .distinctBy { IngredientMatcher.normalize(it) }
            val (available, missing) = IngredientMatcher.classify(allIngredients, data.items)
            meal.copy(
                availableIngredients = available,
                missingIngredients = missing
            )
        }
    }
    val plannedDays = data.plannedMeals.map { it.dateEpochDay }.toSet()
    val missingForPeriod = remember(periodMeals, data.items, data.shoppingItems) {
        calculateMissing(periodMeals, data.items, data.shoppingItems)
    }
    val generatedRecipes = (aiState as? AiRecipesUiState.Success)?.recipes.orEmpty()

    val context = LocalContext.current
    var exportBytes by remember { mutableStateOf<ByteArray?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri ->
        if (uri != null && exportBytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(exportBytes!!)
                }
            }
        }
        exportBytes = null
    }

    val exportMealLabels = listOf(
        "BREAKFAST" to stringResource(R.string.meal_breakfast),
        "LUNCH" to stringResource(R.string.meal_lunch),
        "DINNER" to stringResource(R.string.meal_dinner)
    )
    val exportPlanningSheetName = stringResource(R.string.nav_planning)
    val exportShoppingSheetName = stringResource(R.string.nav_shopping)
    val exportIngredientsHeader = stringResource(R.string.planning_export_ingredients)

    fun exportPlanning() {
        val days = (periodStart..periodEnd).toList()
        val header = mutableListOf("")
        days.forEach { day ->
            header.add(
                DateUtils.planningWeekdayShort(day) + " " + DateUtils.formatDayMonth(day)
            )
        }
        val planningRows = mutableListOf(header)
        exportMealLabels.forEach { (mealType, label) ->
            val row = mutableListOf(label)
            days.forEach { day ->
                row.add(
                    periodMeals
                        .filter { it.dateEpochDay == day && it.mealType == mealType }
                        .joinToString(", ") { it.title }
                )
            }
            planningRows.add(row)
        }
        val shoppingRows = mutableListOf(listOf(exportIngredientsHeader))
        missingForPeriod.forEach { shoppingRows.add(listOf(it)) }

        val sheets = listOf(
            XlsxWriter.Sheet(
                name = exportPlanningSheetName,
                rows = planningRows,
                headerRows = setOf(0),
                headerColumns = setOf(0),
                headerRowHeight = 28.0,
                dataRowHeight = 32.0,
                columnWidths = listOf(14.0) + List(days.size) { 24.0 }
            ),
            XlsxWriter.Sheet(
                name = exportShoppingSheetName,
                rows = shoppingRows,
                headerRows = setOf(0),
                dataRowHeight = 22.0,
                columnWidths = listOf(34.0)
            )
        )
        val baos = java.io.ByteArrayOutputStream()
        XlsxWriter.write(baos, sheets)
        exportBytes = baos.toByteArray()

        val fileName = if (monthView) {
            "Planning-${DateUtils.monthTitle(selectedDay)}.xlsx"
        } else {
            "Planning-${DateUtils.formatEpochDay(periodStart)}-${DateUtils.formatEpochDay(periodEnd)}.xlsx"
        }
        exportLauncher.launch(fileName)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TabHeaderCard(
                title = stringResource(R.string.nav_planning),
                subtitle = stringResource(R.string.planning_subtitle),
                icon = { TabHeaderIcon(Icons.Rounded.CalendarMonth) }
            )
        }

        if (isGuest) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.planning_guest_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        item {
            PlanningCalendarCard(
                selectedDay = selectedDay,
                today = today,
                monthView = monthView,
                plannedDays = plannedDays,
                onToggleView = { monthView = it },
                onSelectDay = { selectedDay = it },
                onPrevious = {
                    selectedDay = if (monthView) {
                        DateUtils.plusMonths(DateUtils.monthStart(selectedDay), -1)
                    } else {
                        DateUtils.plusDays(selectedDay, -7)
                    }
                },
                onNext = {
                    selectedDay = if (monthView) {
                        DateUtils.plusMonths(DateUtils.monthStart(selectedDay), 1)
                    } else {
                        DateUtils.plusDays(selectedDay, 7)
                    }
                },
                onExport = { exportPlanning() }
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingCart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (monthView) stringResource(R.string.planning_shopping_month) else stringResource(R.string.planning_shopping_week),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (missingForPeriod.isEmpty()) {
                                    stringResource(R.string.planning_shopping_done)
                                } else {
                                    stringResource(R.string.planning_ingredients_to_buy, missingForPeriod.size)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (missingForPeriod.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            missingForPeriod.take(10).forEach { ingredient ->
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = ingredient,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onAddMissingToShopping(missingForPeriod) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LocalDispensaAccent.current,
                                contentColor = LocalOnDispensaAccent.current
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.AddShoppingCart, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.shopping_add_to_list))
                        }
                    }
                }
            }
        }

        item(key = "planning_meals") {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.ai_meals_box),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    mealSections.forEachIndexed { index, section ->
                        if (index > 0) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        }
                        MealSectionBlock(
                            section = section,
                            meals = displayMeals.filter { it.mealType == section.value },
                            onAdd = { pickerSlot = section },
                            onOpen = { detailMeal = it },
                            onActions = { mealActionsTarget = it }
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.planning_ai_title),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = stringResource(R.string.planning_ai_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onOpenChefAi, enabled = !isGuest) {
                        Text(stringResource(R.string.nav_chef))
                    }
                }
            }
        }
    }

    pickerSlot?.let { slot ->
        AddMealPickerSheet(
            slotLabel = stringResource(slot.labelRes),
            savedRecipes = data.savedRecipes,
            pantryItems = data.items,
            generatedRecipes = generatedRecipes,
            isGuest = isGuest,
            houseMemberCount = data.members.size,
            onDismiss = { pickerSlot = null },
            onPickSaved = { recipe, corrected ->
                onAddSavedRecipe(recipe, corrected, selectedDay, slot.value)
                pickerSlot = null
            },
            onPickGenerated = {
                onAddGeneratedRecipe(it, selectedDay, slot.value)
                pickerSlot = null
            },
            onAddFree = { title, ingredients, dishType, prep, servings, difficulty ->
                val (available, missing) = IngredientMatcher.classify(ingredients, data.items)
                onAddFreeMeal(
                    title, available, missing, selectedDay, slot.value,
                    dishType, prep, servings, difficulty
                )
                pickerSlot = null
            },
            onOpenChefAi = {
                pickerSlot = null
                onOpenChefAi()
            }
        )
    }

    detailMeal?.let { meal ->
        PlannedMealDetailSheet(
            meal = meal,
            onDismiss = { detailMeal = null },
            onDelete = {
                onDeletePlannedMeal(meal)
                detailMeal = null
            },
            onAddMissingToShopping = {
                onAddMissingToShopping(
                    calculateMissing(listOf(meal), data.items, data.shoppingItems)
                )
            }
        )
    }

    mealActionsTarget?.let { meal ->
        ContextActionsSheet(
            title = meal.title,
            subtitle = DateUtils.planningDayTitle(context, meal.dateEpochDay) +
                " · " + mealTypeLabel(meal.mealType),
            icon = Icons.Rounded.Restaurant,
            actions = listOf(
                ContextAction(
                    icon = Icons.Rounded.Edit,
                    label = stringResource(R.string.planning_edit_meal),
                    onClick = { editingMeal = meal }
                ),
                ContextAction(
                    icon = Icons.Rounded.DeleteOutline,
                    label = stringResource(R.string.planning_remove),
                    destructive = true,
                    onClick = { onDeletePlannedMeal(meal) }
                )
            ),
            onDismiss = { mealActionsTarget = null }
        )
    }

    editingMeal?.let { meal ->
        EditPlannedMealSheet(
            meal = meal,
            onDismiss = { editingMeal = null },
            onConfirm = { dateEpochDay, mealType ->
                onUpdatePlannedMeal(meal, dateEpochDay, mealType)
                editingMeal = null
            }
        )
    }
}

@Composable
private fun mealTypeLabel(value: String): String = when (value) {
    "BREAKFAST" -> stringResource(R.string.meal_breakfast)
    "LUNCH" -> stringResource(R.string.meal_lunch)
    "DINNER" -> stringResource(R.string.meal_dinner)
    else -> stringResource(R.string.planning_untitled_meal)
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun EditPlannedMealSheet(
    meal: PlannedMeal,
    onDismiss: () -> Unit,
    onConfirm: (dateEpochDay: Long, mealType: String) -> Unit
) {
    val context = LocalContext.current
    var selectedDay by remember(meal) { mutableStateOf(meal.dateEpochDay) }
    var mealType by remember(meal) { mutableStateOf(meal.mealType) }
    var showDatePicker by remember { mutableStateOf(false) }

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.planning_edit_meal),
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = meal.title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.planning_day_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = DateUtils.planningDayTitle(context, selectedDay),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.ai_meal_time),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                mealSections.forEach { section ->
                    DispensaFilterChip(
                        selected = mealType == section.value,
                        onClick = { mealType = section.value },
                        label = { Text(stringResource(section.labelRes)) },
                        leadingIcon = {
                            Icon(
                                imageVector = section.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = { onConfirm(selectedDay, mealType) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LocalDispensaAccent.current,
                    contentColor = LocalOnDispensaAccent.current
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(stringResource(R.string.product_save_changes))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(selectedDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            selectedDay = DateUtils.utcMillisToEpochDay(it)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun PlanningCalendarCard(
    selectedDay: Long,
    today: Long,
    monthView: Boolean,
    plannedDays: Set<Long>,
    onToggleView: (Boolean) -> Unit,
    onSelectDay: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onExport: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DispensaFilterChip(
                    selected = !monthView,
                    onClick = { onToggleView(false) },
                    label = { Text(stringResource(R.string.planning_view_week)) }
                )
                Spacer(modifier = Modifier.width(8.dp))
                DispensaFilterChip(
                    selected = monthView,
                    onClick = { onToggleView(true) },
                    label = { Text(stringResource(R.string.planning_view_month)) }
                )
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = onExport,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("planning_export_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileDownload,
                        contentDescription = stringResource(R.string.planning_export_excel),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevious, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = stringResource(R.string.planning_prev_period)
                    )
                }
                Text(
                    text = if (monthView) DateUtils.monthTitle(selectedDay)
                    else DateUtils.weekRangeTitle(selectedDay),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(R.string.planning_next_period)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            if (monthView) {
                MonthGrid(
                    selectedDay = selectedDay,
                    today = today,
                    plannedDays = plannedDays,
                    onSelectDay = onSelectDay
                )
            } else {
                WeekGrid(
                    selectedDay = selectedDay,
                    plannedDays = plannedDays,
                    onSelectDay = onSelectDay
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = DateUtils.planningDayTitle(context, selectedDay, today),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WeekGrid(
    selectedDay: Long,
    plannedDays: Set<Long>,
    onSelectDay: (Long) -> Unit
) {
    val weekStart = DateUtils.startOfWeek(selectedDay)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        (0L..6L).forEach { offset ->
            val day = weekStart + offset
            val selected = day == selectedDay
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) LocalDispensaAccent.current
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                contentColor = if (selected) LocalOnDispensaAccent.current
                else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp)
                    .clickable { onSelectDay(day) }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = DateUtils.planningWeekdayShort(day),
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = DateUtils.planningDayNumber(day),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (day in plannedDays) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) LocalOnDispensaAccent.current
                                    else LocalDispensaAccent.current
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(
    selectedDay: Long,
    today: Long,
    plannedDays: Set<Long>,
    onSelectDay: (Long) -> Unit
) {
    val monthStart = DateUtils.monthStart(selectedDay)
    val firstOffset = DateUtils.weekdayIndexMondayFirst(monthStart)
    val dayCount = DateUtils.daysInMonth(monthStart)
    val rowCount = (firstOffset + dayCount + 6) / 7
    val weekLabels = remember { (0L..6L).map { DateUtils.planningWeekdayShort(4L + it) } }

    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            weekLabels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        for (row in 0 until rowCount) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (column in 0 until 7) {
                    val cellIndex = row * 7 + column
                    val dayNumber = cellIndex - firstOffset + 1
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (dayNumber in 1..dayCount) {
                            val day = monthStart + (dayNumber - 1)
                            val selected = day == selectedDay
                            val isToday = day == today
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) LocalDispensaAccent.current
                                        else Color.Transparent
                                    )
                                    .then(
                                        if (isToday && !selected) {
                                            Modifier.border(
                                                1.dp,
                                                LocalDispensaAccent.current,
                                                CircleShape
                                            )
                                        } else Modifier
                                    )
                                    .clickable { onSelectDay(day) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = dayNumber.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) LocalOnDispensaAccent.current
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (day in plannedDays) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 1.dp)
                                                .size(3.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) LocalOnDispensaAccent.current
                                                    else LocalDispensaAccent.current
                                                )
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

@Composable
private fun MealSectionBlock(
    section: MealSection,
    meals: List<PlannedMeal>,
    onAdd: () -> Unit,
    onOpen: (PlannedMeal) -> Unit,
    onActions: (PlannedMeal) -> Unit
) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = section.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(section.labelRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (meals.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = meals.size.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                IconButton(
                    onClick = onAdd,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("planning_add_" + section.value)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.planning_add_to, stringResource(section.labelRes)),
                        tint = LocalDispensaAccent.current
                    )
                }
            }

            if (meals.isEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.planning_no_meals),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Spacer(modifier = Modifier.height(4.dp))
                meals.forEach { meal ->
                    PlannedMealRow(
                        meal = meal,
                        onClick = { onOpen(meal) },
                        onActions = { onActions(meal) }
                    )
                }
            }
        }
}

@Composable
private fun PlannedMealRow(
    meal: PlannedMeal,
    onClick: () -> Unit,
    onActions: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onActions
            )
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Icon(
                imageVector = Icons.Rounded.Restaurant,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(7.dp)
                    .size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = meal.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = buildList {
                if (meal.prepTimeMinutes > 0) add(meal.prepTimeMinutes.toString() + " min")
                if (meal.dishType.isNotBlank()) add(dishTypeLabel(meal.dishType))
                if (meal.difficulty.isNotBlank()) add(difficultyLabel(meal.difficulty))
                if (meal.missingIngredients.isNotEmpty()) {
                    add(stringResource(R.string.recipe_missing_count, meal.missingIngredients.size))
                }
            }.joinToString(" · ")
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onActions, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.planning_meal_actions),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddMealPickerSheet(
    slotLabel: String,
    savedRecipes: List<SavedRecipe>,
    pantryItems: List<PantryItem>,
    generatedRecipes: List<GeneratedRecipeSuggestion>,
    isGuest: Boolean,
    houseMemberCount: Int,
    onDismiss: () -> Unit,
    onPickSaved: (SavedRecipe, GeneratedRecipeSuggestion) -> Unit,
    onPickGenerated: (GeneratedRecipeSuggestion) -> Unit,
    onAddFree: (String, List<String>, String, Int, Int, String) -> Unit,
    onOpenChefAi: () -> Unit
) {
    var freeTitle by remember { mutableStateOf("") }
    val freeIngredients = remember { mutableStateListOf<String>() }
    var ingredientDraft by remember { mutableStateOf("") }
    var freeDishType by remember { mutableStateOf("") }
    var freePrep by remember { mutableStateOf("20") }
    var freeServings by remember { mutableStateOf("2") }
    var freeDifficulty by remember { mutableStateOf("Facile") }
    var savedSearch by remember { mutableStateOf("") }
    var showAllSaved by remember { mutableStateOf(false) }
    var peopleCount by remember {
        mutableStateOf(
            (if (!isGuest && houseMemberCount > 0) houseMemberCount else 2)
                .coerceIn(1, 20)
        )
    }

    fun commitIngredient() {
        val clean = ingredientDraft.trim().take(80)
        if (clean.isBlank()) return
        if (freeIngredients.none { IngredientMatcher.normalize(it) == IngredientMatcher.normalize(clean) }) {
            freeIngredients.add(clean)
        }
        ingredientDraft = ""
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.planning_add_to, slotLabel),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = stringResource(R.string.planning_choose_recipe),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.recipe_people_label),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    PeopleStepper(
                        people = peopleCount,
                        onPeopleChange = { peopleCount = it }
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            if (savedRecipes.isNotEmpty()) {
                Text(stringResource(R.string.planning_recipe_book), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = savedSearch,
                    onValueChange = { savedSearch = it },
                    label = { Text(stringResource(R.string.planning_search_hint)) },
                    singleLine = true,
                    keyboardOptions = SentenceCaseKeyboardOptions,
                    shape = RoundedCornerShape(14.dp),
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (savedSearch.isNotEmpty()) {
                            IconButton(onClick = { savedSearch = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = null)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                val matches = savedRecipes.filter { recipe ->
                    savedSearch.isBlank() ||
                        recipe.title.contains(savedSearch, ignoreCase = true) ||
                        recipe.description.contains(savedSearch, ignoreCase = true)
                }.sortedBy { it.title.lowercase() }
                val shown = if (showAllSaved || savedSearch.isNotBlank()) matches else matches.take(6)
                shown.forEach { recipe ->
                    val corrected = IngredientMatcher.correctRecipe(recipe.toSuggestion(), pantryItems)
                    RecipePickerRow(
                        title = recipe.title,
                        subtitle = buildString {
                            append(recipe.prepTimeMinutes).append(" min")
                            if (recipe.dishType.isNotBlank()) {
                                append(" · ").append(dishTypeLabel(recipe.dishType))
                            }
                            append(" · ")
                            append(stringResource(R.string.planning_to_buy, corrected.missingIngredients.size))
                        },
                        onClick = {
                            onPickSaved(
                                recipe,
                                IngredientScaler.scaledForPeople(corrected, peopleCount)
                            )
                        }
                    )
                }
                if (matches.isEmpty() && savedSearch.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.recipe_no_results),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!showAllSaved && savedSearch.isBlank() && matches.size > 6) {
                    TextButton(onClick = { showAllSaved = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.recipe_show_all, matches.size))
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (generatedRecipes.isNotEmpty()) {
                Text(stringResource(R.string.planning_ai_proposals), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                generatedRecipes.forEach { rawRecipe ->
                    val recipe = IngredientMatcher.correctRecipe(rawRecipe, pantryItems)
                    RecipePickerRow(
                        title = recipe.title,
                        subtitle = recipe.prepTimeMinutes.toString() + " min · " +
                            stringResource(R.string.planning_to_buy, recipe.missingIngredients.size),
                        onClick = {
                            onPickGenerated(IngredientScaler.scaledForPeople(recipe, peopleCount))
                        }
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (savedRecipes.isEmpty() && generatedRecipes.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isGuest) {
                            stringResource(R.string.planning_no_recipes_guest)
                        } else {
                            stringResource(R.string.planning_no_recipes)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            HorizontalDivider()
            Spacer(modifier = Modifier.height(14.dp))
            Text(stringResource(R.string.planning_free_dish), style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            LabeledField(
                label = stringResource(R.string.label_title),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = freeTitle,
                    onValueChange = { freeTitle = it.take(80) },
                    placeholder = { Text(stringResource(R.string.planning_free_dish_hint)) },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    trailingIcon = {
                        ClearTextTrailingIcon(freeTitle) { freeTitle = "" }
                    },
                    shape = RoundedCornerShape(14.dp),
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
                        .testTag("planning_add_ingredient")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.planning_add_ingredient)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            if (freeIngredients.isEmpty()) {
                Text(
                    text = stringResource(R.string.planning_no_ingredients),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    freeIngredients.forEachIndexed { index, ingredient ->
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
                                        freeIngredients.removeAt(index)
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
                                    onClick = { freeIngredients.removeAt(index) },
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
                                    selected = freeDishType == type,
                                    onClick = { freeDishType = if (freeDishType == type) "" else type },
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
                        value = freePrep,
                        onValueChange = { freePrep = it.filter { ch -> ch.isDigit() }.take(3) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    )
                }
                LabeledField(
                    label = stringResource(R.string.recipe_servings_label),
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = freeServings,
                        onValueChange = { freeServings = it.filter { ch -> ch.isDigit() }.take(2) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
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
                listOf("Facile", "Media", "Difficile").forEach { option ->
                    DispensaFilterChip(
                        selected = freeDifficulty == option,
                        onClick = { freeDifficulty = option },
                        label = { Text(difficultyLabel(option)) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    val pending = ingredientDraft.trim().take(80)
                    val ingredients = freeIngredients.toMutableList()
                    if (pending.isNotBlank() &&
                        ingredients.none { IngredientMatcher.normalize(it) == IngredientMatcher.normalize(pending) }
                    ) {
                        ingredients.add(pending)
                    }
                    onAddFree(
                        freeTitle,
                        ingredients,
                        freeDishType,
                        freePrep.toIntOrNull()?.coerceIn(1, 600) ?: 20,
                        freeServings.toIntOrNull()?.coerceIn(1, 30) ?: 2,
                        freeDifficulty
                    )
                },
                enabled = freeTitle.isNotBlank() ||
                    freeIngredients.isNotEmpty() ||
                    ingredientDraft.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LocalDispensaAccent.current,
                    contentColor = LocalOnDispensaAccent.current
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.planning_add_to))
            }

            Spacer(modifier = Modifier.height(10.dp))
            TextButton(onClick = onOpenChefAi, enabled = !isGuest) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.planning_open_ai))
            }
        }
    }
}

@Composable
private fun RecipePickerRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Icon(
                imageVector = Icons.Rounded.Restaurant,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(7.dp)
                    .size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlannedMealDetailSheet(
    meal: PlannedMeal,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onAddMissingToShopping: (List<String>) -> Unit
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
                    text = meal.title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }

            if (meal.description.isNotBlank()) {
                Text(
                    text = meal.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlanningMetaBadge(Icons.Rounded.Schedule, meal.prepTimeMinutes.toString() + " min")
                PlanningMetaBadge(Icons.Rounded.Group, stringResource(R.string.planning_servings, meal.servings))
                PlanningMetaBadge(Icons.Rounded.Restaurant, difficultyLabel(meal.difficulty))
            }

            if (meal.availableIngredients.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.planning_ingredients_home),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                meal.availableIngredients.forEach { ingredient ->
                    Row(
                        modifier = Modifier.padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = ingredient, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (meal.missingIngredients.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.planning_ingredients_missing),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                meal.missingIngredients.forEach { ingredient ->
                    Text(
                        text = "• " + ingredient,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onAddMissingToShopping(meal.missingIngredients); onDismiss() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LocalDispensaAccent.current,
                        contentColor = LocalOnDispensaAccent.current
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.planning_add_missing),
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (meal.steps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))
                Text(stringResource(R.string.recipe_preparation), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                meal.steps.forEachIndexed { index, step ->
                    Row(
                        modifier = Modifier.padding(vertical = 5.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = (index + 1).toString(),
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
            }

            Spacer(modifier = Modifier.height(18.dp))
            OutlinedButton(
                onClick = onDelete,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.planning_remove))
            }
        }
    }
}

@Composable
private fun PlanningMetaBadge(icon: ImageVector, text: String) {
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

private fun calculateMissing(
    meals: List<PlannedMeal>,
    pantry: List<PantryItem>,
    shopping: List<ShoppingItem>
): List<String> {
    val pantryNames = IngredientMatcher.pantryNames(pantry)
    val shoppingNames = shopping.map { IngredientMatcher.canonicalName(it.name) }
        .filter { it.isNotBlank() }
    return meals.flatMap { meal ->
        meal.availableIngredients + meal.missingIngredients
    }
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .filterNot { IngredientMatcher.isAvailable(it, shoppingNames) }
        .filterNot { IngredientMatcher.isAvailable(it, pantryNames) }
        .distinctBy { IngredientMatcher.normalize(it) }
}
