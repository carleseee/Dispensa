package com.carlese.dispensa.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.model.GeneratedRecipeSuggestion
import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.data.recipeimport.ImportedRecipe
import com.carlese.dispensa.app.ui.components.DishTypes
import com.carlese.dispensa.app.ui.components.DispensaFilterChip
import com.carlese.dispensa.app.ui.components.FormPopup
import com.carlese.dispensa.app.ui.components.difficultyLabel
import com.carlese.dispensa.app.ui.components.dishTypeLabel
import com.carlese.dispensa.app.ui.theme.LocalDispensaAccent
import com.carlese.dispensa.app.ui.theme.LocalOnDispensaAccent
import com.carlese.dispensa.app.ui.viewmodel.RecipeImportUiState
import com.carlese.dispensa.app.util.IngredientMatcher

@Composable
fun ImportRecipeSheet(
    state: RecipeImportUiState,
    initialUrl: String,
    pantryItems: List<PantryItem>,
    onDismiss: () -> Unit,
    onAnalyze: (String) -> Unit,
    onSave: (GeneratedRecipeSuggestion, Boolean) -> Unit
) {
    var url by rememberSaveable { mutableStateOf(initialUrl) }
    LaunchedEffect(initialUrl) {
        if (initialUrl.isNotBlank()) url = initialUrl
    }
    FormPopup(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.recipe_import_title),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.update_close))
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = url,
                onValueChange = { url = it.take(2048) },
                label = { Text(stringResource(R.string.recipe_import_url_hint)) },
                singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { onAnalyze(url) },
                enabled = url.isNotBlank() && state !is RecipeImportUiState.Loading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LocalDispensaAccent.current,
                    contentColor = LocalOnDispensaAccent.current
                ),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    stringResource(
                        if (state is RecipeImportUiState.Loading) R.string.recipe_import_loading
                        else R.string.recipe_import_analyze
                    )
                )
            }

            when (state) {
                is RecipeImportUiState.Idle -> {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.recipe_import_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                is RecipeImportUiState.Loading -> {
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is RecipeImportUiState.Error -> {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.recipe_import_paste_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                is RecipeImportUiState.Ready -> {
                    Spacer(modifier = Modifier.height(16.dp))
                    ImportPreview(
                        recipe = state.recipe,
                        pantryItems = pantryItems,
                        onSave = onSave
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImportPreview(
    recipe: ImportedRecipe,
    pantryItems: List<PantryItem>,
    onSave: (GeneratedRecipeSuggestion, Boolean) -> Unit
) {
    val context = LocalContext.current
    var title by remember(recipe) { mutableStateOf(recipe.title) }
    var ingredientsText by remember(recipe) { mutableStateOf(recipe.ingredients.joinToString("\n")) }
    var stepsText by remember(recipe) { mutableStateOf(recipe.steps.joinToString("\n")) }
    var prepText by remember(recipe) { mutableStateOf(recipe.prepTimeMinutes.toString()) }
    var servingsText by remember(recipe) { mutableStateOf(recipe.servings.toString()) }
    var difficulty by remember(recipe) { mutableStateOf(recipe.difficulty.ifBlank { "Facile" }) }
    var dishType by remember(recipe) { mutableStateOf(recipe.dishType) }
    var showOriginal by remember(recipe) { mutableStateOf(false) }

    LaunchedEffect(showOriginal) {
        if (recipe.isTranslated) {
            if (showOriginal) {
                title = recipe.originalTitle
                ingredientsText = recipe.originalIngredients.joinToString("\n")
                stepsText = recipe.originalSteps.joinToString("\n")
            } else {
                title = recipe.title
                ingredientsText = recipe.ingredients.joinToString("\n")
                stepsText = recipe.steps.joinToString("\n")
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = buildString {
                    append(recipe.sourceName.ifBlank { recipe.sourceUrl })
                    if (recipe.sourceLanguage.isNotBlank()) {
                        append(" · ")
                        append(recipe.sourceLanguage.uppercase())
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(recipe.sourceUrl)))
                    }
                }
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.height(16.dp))
                Spacer(modifier = Modifier.height(0.dp))
                Text(stringResource(R.string.recipe_import_open_source))
            }
        }

        if (recipe.isTranslated) {
            TextButton(onClick = { showOriginal = !showOriginal }) {
                Text(
                    stringResource(
                        if (showOriginal) R.string.recipe_import_show_translation
                        else R.string.recipe_import_show_original
                    )
                )
            }
        }

        if (recipe.steps.isEmpty()) {
            Card(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.recipe_import_steps_missing),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(120) },
            label = { Text(stringResource(R.string.label_title)) },
            singleLine = true,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = prepText,
                onValueChange = { prepText = it.filter(Char::isDigit).take(3) },
                label = { Text(stringResource(R.string.recipe_prep_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = servingsText,
                onValueChange = { servingsText = it.filter(Char::isDigit).take(2) },
                label = { Text(stringResource(R.string.recipe_servings_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.dish_type_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DishTypes.forEach { type ->
                DispensaFilterChip(
                    selected = dishType == type,
                    onClick = { dishType = if (dishType == type) "" else type },
                    label = { Text(dishTypeLabel(type)) }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.recipe_difficulty_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Facile", "Media", "Difficile").forEach { option ->
                DispensaFilterChip(
                    selected = difficulty == option,
                    onClick = { difficulty = option },
                    label = { Text(difficultyLabel(option)) }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = ingredientsText,
            onValueChange = { ingredientsText = it },
            label = { Text(stringResource(R.string.recipe_import_ingredients)) },
            minLines = 4,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = stepsText,
            onValueChange = { stepsText = it },
            label = { Text(stringResource(R.string.recipe_import_steps)) },
            minLines = 5,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))

        fun buildSuggestion(): GeneratedRecipeSuggestion {
            val ingredients = ingredientsText.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(40)
            val steps = stepsText.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(60)
            val (available, missing) = IngredientMatcher.classify(ingredients, pantryItems)
            return GeneratedRecipeSuggestion(
                title = title.trim().take(120).ifBlank { recipe.title },
                description = recipe.description,
                prepTimeMinutes = prepText.toIntOrNull()?.coerceIn(1, 600) ?: recipe.prepTimeMinutes,
                servings = servingsText.toIntOrNull()?.coerceIn(1, 30) ?: recipe.servings,
                difficulty = difficulty,
                availableIngredients = available,
                missingIngredients = missing,
                steps = steps,
                dishType = dishType,
                sourceUrl = recipe.sourceUrl,
                sourceName = recipe.sourceName,
                sourceLanguage = recipe.sourceLanguage,
                imageUrl = recipe.imageUrl,
                originalTitle = recipe.originalTitle,
                originalDescription = recipe.originalDescription,
                originalIngredients = recipe.originalIngredients,
                originalSteps = recipe.originalSteps
            )
        }

        Button(
            onClick = { onSave(buildSuggestion(), false) },
            enabled = title.isNotBlank() && ingredientsText.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = LocalDispensaAccent.current,
                contentColor = LocalOnDispensaAccent.current
            ),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.recipe_import_save))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { onSave(buildSuggestion(), true) },
            enabled = title.isNotBlank() && ingredientsText.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = LocalDispensaAccent.current,
                contentColor = LocalOnDispensaAccent.current
            ),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.recipe_import_save_add_missing))
        }
    }
}
