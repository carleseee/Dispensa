package com.carlese.dispensa.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Clipboard with a three-row checklist.
 *
 * The clipboard outline is continuous and the artwork fills most of the
 * viewport, so the icon stays legible at small sizes such as the list chips.
 */
val ShoppingListIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ShoppingList",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            // Continuous clipboard outline, with a gap only for the top clip.
            moveTo(7.8f, 3.6f)
            lineTo(4.4f, 3.6f)
            lineTo(2.8f, 5.2f)
            lineTo(2.8f, 20.2f)
            lineTo(4.4f, 21.8f)
            lineTo(19.6f, 21.8f)
            lineTo(21.2f, 20.2f)
            lineTo(21.2f, 5.2f)
            lineTo(19.6f, 3.6f)
            lineTo(16.2f, 3.6f)
        }

        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            // Top clip.
            moveTo(8.8f, 1.6f)
            lineTo(15.2f, 1.6f)
            lineTo(16.6f, 3f)
            lineTo(16.6f, 4.8f)
            lineTo(7.4f, 4.8f)
            lineTo(7.4f, 3f)
            close()
        }

        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.55f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            // Three checklist boxes.
            moveTo(5.8f, 7.8f)
            lineTo(8.2f, 7.8f)
            lineTo(8.2f, 10.2f)
            lineTo(5.8f, 10.2f)
            close()

            moveTo(5.8f, 12f)
            lineTo(8.2f, 12f)
            lineTo(8.2f, 14.4f)
            lineTo(5.8f, 14.4f)
            close()

            moveTo(5.8f, 16.2f)
            lineTo(8.2f, 16.2f)
            lineTo(8.2f, 18.6f)
            lineTo(5.8f, 18.6f)
            close()

            // Checklist lines, now full width because there is no check.
            moveTo(10.4f, 9f)
            lineTo(18.8f, 9f)
            moveTo(10.4f, 13.2f)
            lineTo(18.8f, 13.2f)
            moveTo(10.4f, 17.4f)
            lineTo(18.8f, 17.4f)
        }
    }.build()
}
