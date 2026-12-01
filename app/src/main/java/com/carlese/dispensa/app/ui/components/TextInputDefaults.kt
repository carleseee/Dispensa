package com.carlese.dispensa.app.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization

/** Keyboard options that auto-capitalize the first letter of each sentence. */
val SentenceCaseKeyboardOptions = KeyboardOptions(
    capitalization = KeyboardCapitalization.Sentences
)
