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

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.first

/** ROUND 23: the requested panel height. Not the clamped one: a small screen must not
 *  overwrite what the user chose. */
val KB_PANEL_HEIGHT_DP = intPreferencesKey("kb-panel-height-dp")

/**
 * Stores the chosen keyboard panel height (ROUND 23) next to the other settings, and keeps
 * a process-wide copy so a keyboard that is already inflated can apply it at once.
 */
object KeyboardLayoutPrefs {
    /** The last known choice, so the first frame after inflation already uses it. */
    @Volatile
    var cachedDp: Int = KeyboardHeight.DEFAULT_DP
        private set

    suspend fun panelHeightDp(context: Context): Int = try {
        val dp = context.applicationContext.dataStore.data.first()[KB_PANEL_HEIGHT_DP]
            ?: KeyboardHeight.DEFAULT_DP
        cachedDp = dp
        dp
    } catch (_: Exception) {
        cachedDp
    }

    suspend fun setPanelHeightDp(context: Context, dp: Int) {
        cachedDp = dp
        try {
            context.applicationContext.dataStore.edit { it[KB_PANEL_HEIGHT_DP] = dp }
        } catch (_: Exception) {
            // Best effort, like the other settings.
        }
    }
}
