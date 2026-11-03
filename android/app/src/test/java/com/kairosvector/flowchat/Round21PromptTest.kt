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

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Round 21: Strict verbatim preservation constraint in Basic tone prompt (Part A).
 */
class Round21PromptTest {

    @Test
    fun basicToneContainsStrictVerbatimConstraint() {
        val basic = TonePrompts.BASIC_TEXT
        assertTrue(basic.contains("嚴禁替換詞彙或潤飾語句"))
        assertTrue(basic.contains("除刪除無意義贅字、結巴重複與保留改口修正外，其餘用字一律原封不動逐字保留。"))

        // Legacy v6 did not have this strict constraint
        val v6 = TonePrompts.BASIC_TEXT_V6
        assertFalse(v6.contains("嚴禁替換詞彙或潤飾語句"))
    }

    @Test
    fun basicToneFullPromptAssembledWithVerbatimConstraint() {
        val full = TonePrompts.BASIC
        assertTrue(full.startsWith("你是文字編輯，只輸出潤飾成果。"))
        assertTrue(full.contains("嚴禁替換詞彙或潤飾語句；除刪除無意義贅字、結巴重複與保留改口修正外，其餘用字一律原封不動逐字保留。"))
    }
}
