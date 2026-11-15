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

/**
 * Round 22: the pinned clips (`clip-pins-json`). Only made-up test values are used, and
 * nothing here writes a file: the store rules are pure and the DataStore only saves them.
 */
class ClipPinsTest {
    private val now = 1_730_368_000_000L

    private fun added(result: ClipPinResult): ClipPinResult.Added =
        result as? ClipPinResult.Added ?: throw AssertionError("expected Added, got $result")

    private fun updated(result: ClipPinResult): ClipPinResult.Updated =
        result as? ClipPinResult.Updated ?: throw AssertionError("expected Updated, got $result")

    private fun pins(count: Int): List<ClipPin> =
        (0 until count).map { ClipPin("id-$it", "名稱 $it", "內容 $it", now + it) }

    // ---- add ------------------------------------------------------------------------

    @Test
    fun aNewPinGoesFirstAndKeepsWhatWasEntered() {
        val first = added(ClipPins.add(emptyList(), "客戶 A 報價", "這是報價內容", now, id = "p1"))
        assertEquals(listOf("p1"), first.pins.map { it.id })
        assertEquals("客戶 A 報價", first.pin.title)
        assertEquals("這是報價內容", first.pin.text)
        assertEquals(now, first.pin.createdAt)

        val second = added(ClipPins.add(first.pins, "", "第二段", now + 1, id = "p2"))
        assertEquals(listOf("p2", "p1"), second.pins.map { it.id })
    }

    @Test
    fun anEmptyTextCannotBePinned() {
        assertEquals(ClipPinResult.Empty, ClipPins.add(emptyList(), "名稱", "", now))
        assertEquals(ClipPinResult.Empty, ClipPins.add(emptyList(), "名稱", "   \n ", now))
    }

    @Test
    fun tenThousandCharactersAreAllowedAndTenThousandAndOneAreNot() {
        val exact = "字".repeat(ClipPins.MAX_TEXT)
        assertTrue(ClipPins.add(emptyList(), "", exact, now) is ClipPinResult.Added)

        val tooLong = "字".repeat(ClipPins.MAX_TEXT + 1)
        assertEquals(ClipPinResult.TooLong, ClipPins.add(emptyList(), "", tooLong, now))
        // Refused, never silently shortened.
        assertEquals(ClipPinResult.TooLong, ClipPins.add(pins(1), "", tooLong, now))
    }

    @Test
    fun aTitleOfTwentyCharactersIsAllowedAndTwentyOneIsNot() {
        val ok = "名".repeat(ClipPins.MAX_TITLE)
        assertTrue(ClipPins.add(emptyList(), ok, "內容", now) is ClipPinResult.Added)

        val tooLong = "名".repeat(ClipPins.MAX_TITLE + 1)
        assertEquals(ClipPinResult.TitleTooLong, ClipPins.add(emptyList(), tooLong, "內容", now))
    }

    @Test
    fun theSameTextIsPinnedOnlyOnce() {
        val existing = added(ClipPins.add(emptyList(), "", "同一段文字", now, id = "p1"))
        assertEquals(ClipPinResult.AlreadyPinned, ClipPins.add(existing.pins, "別名", "同一段文字", now))
        // Even when the list is full, "already pinned" is the answer.
        val full = pins(ClipPins.MAX_PINS)
        assertEquals(ClipPinResult.AlreadyPinned, ClipPins.add(full, "", full.first().text, now))
    }

    @Test
    fun twentyPinsAreAllowedAndTheTwentyFirstIsRefused() {
        val twenty = pins(ClipPins.MAX_PINS)
        val first = added(ClipPins.add(twenty.take(ClipPins.MAX_PINS - 1), "", "第二十則", now, id = "p20"))
        assertEquals(ClipPins.MAX_PINS, first.pins.size)
        assertEquals(ClipPinResult.Full, ClipPins.add(first.pins, "", "第二十一則", now))
    }

    @Test
    fun sensitiveTextCannotBePinned() {
        // A verification code, a card number, a password and an ID number.
        assertEquals(ClipPinResult.Sensitive, ClipPins.add(emptyList(), "", "482913", now))
        assertEquals(ClipPinResult.Sensitive, ClipPins.add(emptyList(), "", "4111 1111 1111 1111", now))
        assertEquals(ClipPinResult.Sensitive, ClipPins.add(emptyList(), "", "Abcd1234!", now))
        assertEquals(ClipPinResult.Sensitive, ClipPins.add(emptyList(), "", "A112345678", now))
        // The system's IS_SENSITIVE flag is handled in the UI: a masked row shows no pin button.
        assertEquals(ClipKind.SENSITIVE, ClipClassifier.classify("一般句子", sensitiveFlag = true))
    }

    // ---- edit / rename / remove -----------------------------------------------------

    @Test
    fun editingChangesNameAndTextInPlace() {
        val two = added(ClipPins.add(pins(1), "舊名稱", "舊內容", now, id = "p2")).pins
        val result = updated(ClipPins.edit(two, "p2", "新名稱", "新內容"))
        assertEquals(listOf("p2", "id-0"), result.pins.map { it.id })
        assertEquals("新名稱", result.pin.title)
        assertEquals("新內容", result.pin.text)
        assertEquals(now, result.pin.createdAt)
    }

    @Test
    fun editingStillChecksLengthSensitivityAndDuplicates() {
        val two = added(ClipPins.add(pins(1), "", "第一則內容", now, id = "p2")).pins
        assertEquals(
            ClipPinResult.TooLong,
            ClipPins.edit(two, "p2", "", "字".repeat(ClipPins.MAX_TEXT + 1))
        )
        assertEquals(ClipPinResult.Sensitive, ClipPins.edit(two, "p2", "", "482913"))
        assertEquals(ClipPinResult.Empty, ClipPins.edit(two, "p2", "", "  "))
        assertEquals(ClipPinResult.AlreadyPinned, ClipPins.edit(two, "p2", "", two.last().text))
        assertEquals(ClipPinResult.NotFound, ClipPins.edit(two, "missing", "", "內容"))
    }

    @Test
    fun renamingChecksTheTitleAndKeepsThePlace() {
        val two = added(ClipPins.add(pins(1), "舊名稱", "內容", now, id = "p2")).pins
        val result = updated(ClipPins.rename(two, "p2", "  新名稱  "))
        assertEquals("新名稱", result.pin.title)
        assertEquals("內容", result.pin.text)
        assertEquals(listOf("p2", "id-0"), result.pins.map { it.id })

        assertEquals(
            ClipPinResult.TitleTooLong,
            ClipPins.rename(two, "p2", "名".repeat(ClipPins.MAX_TITLE + 1))
        )
        assertEquals(ClipPinResult.NotFound, ClipPins.rename(two, "missing", "名稱"))
    }

    @Test
    fun removingDropsOnlyThatPin() {
        val two = added(ClipPins.add(pins(1), "", "內容", now, id = "p2")).pins
        assertEquals(listOf("id-0"), ClipPins.remove(two, "p2").map { it.id })
        assertEquals(two, ClipPins.remove(two, "missing"))
    }

    // ---- encode / parse -------------------------------------------------------------

    @Test
    fun encodeAndParseRoundTrip() {
        val list = listOf(
            ClipPin("p1", "報價", "第一行\n第二行 \"引號\" & <tag>", now),
            ClipPin("p2", "", "純內容", now + 1)
        )
        assertEquals(list, ClipPins.parse(ClipPins.encode(list)))
    }

    @Test
    fun badJsonGivesAnEmptyList() {
        assertEquals(emptyList<ClipPin>(), ClipPins.parse(null))
        assertEquals(emptyList<ClipPin>(), ClipPins.parse(""))
        assertEquals(emptyList<ClipPin>(), ClipPins.parse("{not json"))
        assertEquals(emptyList<ClipPin>(), ClipPins.parse("{\"text\":\"x\"}"))
    }

    @Test
    fun parseDropsEmptyTextAndCapsAtTwenty() {
        val json = (0 until ClipPins.MAX_PINS + 5).joinToString(",", "[", "]") {
            "{\"id\":\"p$it\",\"title\":\"\",\"text\":\"內容 $it\",\"ts\":1}"
        }
        assertEquals(ClipPins.MAX_PINS, ClipPins.parse(json).size)
        assertEquals(1, ClipPins.parse("[{\"text\":\"  \"},{\"text\":\"內容\"}]").size)
    }

    // ---- the pins are not the history -----------------------------------------------

    @Test
    fun thePinsKeyIsTheOneTheSpecNames() {
        assertEquals("clip-pins-json", CLIP_PINS_JSON.name)
    }

    @Test
    fun clearAllNeverRemovesThePins() {
        assertFalse(ClipStore.clearAllKeys.contains(CLIP_PINS_JSON.name))
        // The history and the dismissed chip are still cleared.
        assertTrue(ClipStore.clearAllKeys.contains(CLIP_HISTORY_JSON.name))
        assertTrue(ClipStore.clearAllKeys.contains(CLIP_DISMISSED.name))
    }

    @Test
    fun theClipListOmitsTextThatHasAPin() {
        val current = ClipItem("已釘選的內容", now, ClipKind.TEXT, isCurrent = true)
        val history = listOf(
            ClipRecord("已釘選的內容", now - 1_000),
            ClipRecord("另一段", now - 2_000)
        )
        val pin = ClipPin("p1", "名稱", "已釘選的內容", now)
        val items = ClipList.build(current, history, emptyList(), now, pins = listOf(pin))
        assertEquals(listOf("另一段"), items.map { it.text })
    }

    @Test
    fun withoutPinsTheClipListIsUnchanged() {
        val current = ClipItem("剪貼簿內容", now, ClipKind.TEXT, isCurrent = true)
        val items = ClipList.build(current, emptyList(), emptyList(), now)
        assertEquals(listOf("剪貼簿內容"), items.map { it.text })
        assertTrue(items.first().isCurrent)
    }

    // ---- the pins stay on this phone -------------------------------------------------

    @Test
    fun bothBackupRulesStillExcludeTheDataStore() {
        for (name in listOf("backup_rules.xml", "data_extraction_rules.xml")) {
            val content = File("src/main/res/xml/$name").readText(Charsets.UTF_8)
            assertTrue("$name must exclude datastore/", content.contains("path=\"datastore/\""))
        }
    }
}
