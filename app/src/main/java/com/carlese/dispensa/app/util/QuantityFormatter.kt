package com.carlese.dispensa.app.util

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

/**
 * Shared quantity formatting for pantry, shopping and recipe ingredient lines.
 */
object QuantityFormatter {
    private val cookingFractions = listOf(
        1.0 / 16.0 to "1/16",
        1.0 / 10.0 to "1/10",
        1.0 / 8.0 to "1/8",
        1.0 / 6.0 to "1/6",
        1.0 / 5.0 to "1/5",
        1.0 / 4.0 to "1/4",
        1.0 / 3.0 to "1/3",
        3.0 / 8.0 to "3/8",
        2.0 / 5.0 to "2/5",
        1.0 / 2.0 to "1/2",
        3.0 / 5.0 to "3/5",
        2.0 / 3.0 to "2/3",
        5.0 / 8.0 to "5/8",
        3.0 / 4.0 to "3/4",
        4.0 / 5.0 to "4/5",
        5.0 / 6.0 to "5/6",
        7.0 / 8.0 to "7/8",
        9.0 / 10.0 to "9/10"
    )

    fun format(value: Double, unit: String): String {
        val canonical = Units.canonical(unit)
        if (canonical == Units.QB) return Units.QB
        // Weights and volumes are clearer as decimals; kitchen units keep fractions.
        if (Units.isMeasurement(canonical)) {
            return if (value % 1.0 == 0.0) {
                value.toInt().toString()
            } else {
                String.format(Locale.getDefault(), "%.1f", value)
            }
        }

        val rounded = Math.round(value * 1000.0) / 1000.0
        if (rounded % 1.0 == 0.0) return rounded.toInt().toString()

        val whole = floor(rounded).toInt()
        val fraction = rounded - whole
        val match = cookingFractions.minByOrNull { (fractionValue, _) ->
            abs(fractionValue - fraction)
        }
        if (match != null && abs(match.first - fraction) <= 0.015) {
            return if (whole > 0) "$whole ${match.second}" else match.second
        }

        return String.format(Locale.getDefault(), "%.1f", rounded)
    }
}
