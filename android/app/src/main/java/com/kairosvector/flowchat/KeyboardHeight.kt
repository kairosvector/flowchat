/*
 * This file is part of Whisper To Input, see <https://github.com/j3soon/whisper-to-input>.
 *
 * Copyright (c) 2023-2025 Yan-Bin Diau, Johnson Sun
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package com.kairosvector.flowchat

import kotlin.math.abs
import kotlin.math.floor

/**
 * The keyboard panel height (ROUND 23). One height is shared by the voice, emoji and
 * clipboard tabs; the rows below the top row all fill the middle area, so raising the
 * panel gives every tab more room. Pure, so every rule is a unit test.
 */
object KeyboardHeight {
    const val DEFAULT_DP = 280

    /**
     * 48 (top row) + 132 (mic frame) + 24 (hint row) + 52 (bottom row) + 6 + 8 (padding):
     * below this the voice tab would be clipped.
     */
    const val MIN_DP = 270
    const val MAX_DP = 360

    /** Never taller than this share of the screen, so the app above keeps some room. */
    const val MAX_SCREEN_FRACTION = 0.42f

    const val COMPACT_DP = 270
    const val COMFORT_DP = 320
    const val LARGE_DP = 360

    /** The four presets on the settings page, small to large. */
    val presets: List<Int> = listOf(COMPACT_DP, DEFAULT_DP, COMFORT_DP, LARGE_DP)

    /** The tallest panel this screen may have; a very short screen still gets [MIN_DP]. */
    fun maxDp(screenHeightDp: Float): Int =
        minOf(MAX_DP, floor(screenHeightDp * MAX_SCREEN_FRACTION).toInt()).coerceAtLeast(MIN_DP)

    /** [requestedDp] inside [MIN_DP] .. [maxDp]; the stored value itself is never rewritten. */
    fun clampDp(screenHeightDp: Float, requestedDp: Int): Int =
        requestedDp.coerceIn(MIN_DP, maxDp(screenHeightDp))

    /**
     * The overlays (tone menu, prompt sheet, scrim) start below the top row at y = 56dp,
     * so they may be at most this tall on a [panelDp] panel.
     */
    fun overlayMaxDp(panelDp: Int): Int = (panelDp - 56).coerceAtLeast(0)

    /** The preset that best matches [dp] (for highlighting the stored choice). */
    fun nearestPreset(dp: Int): Int = presets.minByOrNull { abs(it - dp) } ?: DEFAULT_DP
}
