package com.carlese.dispensa.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.carlese.dispensa.app.R

/** Canonical dish-type keys stored inside the encrypted recipe payload. */
val DishTypes = listOf("FIRST", "SECOND", "SIDE", "DESSERT", "BREAKFAST", "SNACK", "OTHER")

@Composable
fun dishTypeLabel(value: String): String = when (value) {
    "FIRST" -> stringResource(R.string.dish_first)
    "SECOND" -> stringResource(R.string.dish_second)
    "SIDE" -> stringResource(R.string.dish_side)
    "DESSERT" -> stringResource(R.string.dish_dessert)
    "BREAKFAST" -> stringResource(R.string.dish_breakfast)
    "SNACK" -> stringResource(R.string.dish_snack)
    "OTHER" -> stringResource(R.string.dish_other)
    else -> value
}

@Composable
fun difficultyLabel(value: String): String = when (value.trim().lowercase()) {
    "facile", "easy", "einfach", "fácil", "simple", "łatwe", "легко", "简单" ->
        stringResource(R.string.difficulty_easy)
    "media", "medium", "mittel", "moyen", "średnie", "средне", "中等" ->
        stringResource(R.string.difficulty_medium)
    "difficile", "hard", "schwer", "difícil", "trudne", "сложно", "困难" ->
        stringResource(R.string.difficulty_hard)
    else -> value
}
