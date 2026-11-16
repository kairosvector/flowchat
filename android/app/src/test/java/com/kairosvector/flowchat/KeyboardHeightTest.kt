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

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Round 23: the user-adjustable keyboard panel height. */
class KeyboardHeightTest {

    @Test
    fun thePresetsAreTheFourTheSettingsPageShows() {
        assertEquals(listOf(270, 280, 320, 360), KeyboardHeight.presets)
        assertEquals(280, KeyboardHeight.DEFAULT_DP)
        assertEquals(270, KeyboardHeight.MIN_DP)
        assertEquals(360, KeyboardHeight.MAX_DP)
    }

    @Test
    fun aRequestInsideTheRangeIsKept() {
        assertEquals(280, KeyboardHeight.clampDp(900f, 280))
        assertEquals(300, KeyboardHeight.clampDp(900f, 300))
        assertEquals(360, KeyboardHeight.clampDp(900f, 360))
        assertEquals(270, KeyboardHeight.clampDp(900f, 270))
    }

    @Test
    fun aRequestAboveTheRangeIsCapped() {
        assertEquals(360, KeyboardHeight.clampDp(900f, 500))
        // 42% of 900 is 378, so the hard maximum 360 wins.
        assertEquals(360, KeyboardHeight.clampDp(900f, 400))
        // 42% of 800 is 336.
        assertEquals(336, KeyboardHeight.clampDp(800f, 360))
    }

    @Test
    fun aRequestBelowTheRangeGetsTheMinimum() {
        assertEquals(270, KeyboardHeight.clampDp(900f, 100))
        assertEquals(270, KeyboardHeight.clampDp(900f, 0))
    }

    @Test
    fun aShortScreenStillGetsTheMinimumHeight() {
        // 42% of 320 is 134: below MIN, so the minimum wins (the voice tab must fit).
        assertEquals(270, KeyboardHeight.clampDp(320f, 360))
        assertEquals(270, KeyboardHeight.maxDp(320f))
        assertEquals(270, KeyboardHeight.clampDp(600f, 280))
    }

    @Test
    fun theOverlaysStayBelowTheTopRow() {
        assertEquals(224, KeyboardHeight.overlayMaxDp(280))
        assertEquals(214, KeyboardHeight.overlayMaxDp(270))
        assertEquals(44, KeyboardHeight.overlayMaxDp(100))
        assertEquals(0, KeyboardHeight.overlayMaxDp(56))
        assertEquals(0, KeyboardHeight.overlayMaxDp(0))
        assertEquals(0, KeyboardHeight.overlayMaxDp(-20))
    }

    @Test
    fun theStoredHeightHighlightsTheNearestPreset() {
        assertEquals(270, KeyboardHeight.nearestPreset(100))
        assertEquals(270, KeyboardHeight.nearestPreset(273))
        assertEquals(280, KeyboardHeight.nearestPreset(276))
        assertEquals(280, KeyboardHeight.nearestPreset(300))
        assertEquals(320, KeyboardHeight.nearestPreset(330))
        assertEquals(360, KeyboardHeight.nearestPreset(355))
        assertEquals(360, KeyboardHeight.nearestPreset(900))
    }

    @Test
    fun thePreferenceKeyIsTheOneTheSpecNames() {
        assertEquals("kb-panel-height-dp", KB_PANEL_HEIGHT_DP.name)
    }

    @Test
    fun thePanelHeightComesFromTheDimen() {
        val layout = File("src/main/res/layout/keyboard_view.xml").readText(Charsets.UTF_8)
        assertTrue(layout.contains("android:id=\"@+id/panel_root\""))
        assertTrue(layout.contains("android:layout_height=\"@dimen/kb_panel_height\""))
        assertTrue(layout.contains("android:id=\"@+id/kb_resize_handle\""))
        val dimens = File("src/main/res/values/dimens.xml").readText(Charsets.UTF_8)
        assertTrue(dimens.contains("<dimen name=\"kb_panel_height\">280dp</dimen>"))
    }

    @Test
    fun theLanguageAndSettingsLabelsFollowTheirIcons() {
        val layout = File("src/main/res/layout/keyboard_view.xml").readText(Charsets.UTF_8)
        // ROUND 23 fix: the labels used a fixed 96dp offset designed for the 280dp panel,
        // which pushed them into the icon once the panel grew. They are now stacked under
        // the icon inside a vertical LinearLayout, so no fixed offset may come back.
        assertFalse(layout.contains("android:layout_marginTop=\"96dp\""))
        assertTrue(
            Regex("<LinearLayout\\s+android:id=\"@\\+id/key_language_col\"").containsMatchIn(layout)
        )
        assertTrue(
            Regex("<LinearLayout\\s+android:id=\"@\\+id/key_settings_col\"").containsMatchIn(layout)
        )
    }

    @Test
    fun thePanelStringsExist() {
        val strings = File("src/main/res/values/strings.xml").readText(Charsets.UTF_8)
        for (name in listOf(
            "set_panel_section", "set_panel_height", "set_panel_height_helper",
            "set_panel_current", "set_panel_compact", "set_panel_standard",
            "set_panel_comfort", "set_panel_large",
            "kb_resize_handle_cd", "kb_resize_indicator"
        )) {
            assertTrue("missing string $name", strings.contains("name=\"$name\""))
        }
    }
}
