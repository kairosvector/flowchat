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

import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

/**
 * 釘選管理 (ROUND 22): the pinned clips of the 📋 tab, opened from the keyboard's pin header
 * and from the settings page. Adding, editing the text and renaming happen here because an
 * IME cannot hold a reliable EditText; the keyboard only pins, pastes and unpins.
 * Nothing is written until 儲存, and every rule of [ClipPins] is checked on the way in.
 */
class ClipPinsActivity : AppCompatActivity() {
    private lateinit var listHeader: View
    private lateinit var editHeader: View
    private lateinit var listScroll: View
    private lateinit var editorScroll: View
    private lateinit var pinList: LinearLayout
    private lateinit var empty: TextView
    private lateinit var countLabel: TextView
    private lateinit var addButton: View
    private lateinit var editTitle: TextView
    private lateinit var tilName: TextInputLayout
    private lateinit var tilText: TextInputLayout
    private lateinit var editName: EditText
    private lateinit var editText: EditText
    private lateinit var textCount: TextView

    private var pins: List<ClipPin> = emptyList()
    private var editingId: String? = null
    private var deleteArmedId: String? = null
    private var baseName = ""
    private var baseText = ""
    private val handler = Handler(Looper.getMainLooper())
    private val disarmRunnable = Runnable {
        deleteArmedId = null
        renderList()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_clip_pins)
        listHeader = findViewById(R.id.pin_list_header)
        editHeader = findViewById(R.id.pin_edit_header)
        listScroll = findViewById(R.id.pin_list_scroll)
        editorScroll = findViewById(R.id.pin_editor_scroll)
        pinList = findViewById(R.id.pin_list)
        empty = findViewById(R.id.text_pin_empty)
        countLabel = findViewById(R.id.text_pin_count)
        addButton = findViewById(R.id.btn_pin_add)
        editTitle = findViewById(R.id.text_pin_edit_title)
        tilName = findViewById(R.id.til_pin_name)
        tilText = findViewById(R.id.til_pin_text)
        editName = findViewById(R.id.edit_pin_name)
        editText = findViewById(R.id.edit_pin_text)
        textCount = findViewById(R.id.text_pin_text_count)

        findViewById<View>(R.id.btn_pin_back).setOnClickListener { finish() }
        findViewById<View>(R.id.btn_pin_edit_back).setOnClickListener { leaveEditor() }
        findViewById<View>(R.id.btn_pin_save).setOnClickListener { save() }
        addButton.setOnClickListener { openEditor(null) }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (editorScroll.visibility == View.VISIBLE) leaveEditor() else finish()
            }
        })

        editText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = updateCount()
        })

        renderList()
        lifecycleScope.launch {
            pins = ClipStore.pins(this@ClipPinsActivity)
            renderList()
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            pins = ClipStore.pins(this@ClipPinsActivity)
            renderList()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(disarmRunnable)
        super.onDestroy()
    }

    // ---- the list -------------------------------------------------------------------

    private fun renderList() {
        countLabel.text = getString(R.string.pin_count, pins.size)
        empty.visibility = if (pins.isEmpty()) View.VISIBLE else View.GONE
        addButton.isEnabled = pins.size < ClipPins.MAX_PINS
        pinList.removeAllViews()
        pins.forEachIndexed { index, pin -> pinList.addView(pinRow(index, pin)) }
    }

    private fun pinRow(index: Int, pin: ClipPin): View {
        val row = layoutInflater.inflate(R.layout.item_clip_pin, pinList, false)
        row.findViewById<TextView>(R.id.pin_row_title).apply {
            text = pin.title.ifEmpty { getString(R.string.kb_pin_untitled) }
            setTypeface(null, if (pin.title.isEmpty()) Typeface.NORMAL else Typeface.BOLD)
        }
        row.findViewById<TextView>(R.id.pin_row_subtitle).text =
            getString(R.string.pin_row_subtitle, pin.text.length, ClipPreview.of(pin.text))

        val delete = row.findViewById<TextView>(R.id.pin_row_delete)
        val armed = pin.id == deleteArmedId
        delete.text = getString(if (armed) R.string.pin_delete_confirm else R.string.pin_delete)
        delete.contentDescription = getString(
            if (armed) R.string.pin_delete_armed_cd else R.string.pin_delete_cd
        )
        delete.setOnClickListener {
            if (!armed) {
                deleteArmedId = pin.id
                renderList()
                handler.removeCallbacks(disarmRunnable)
                handler.postDelayed(disarmRunnable, 3000L)
                return@setOnClickListener
            }
            handler.removeCallbacks(disarmRunnable)
            deleteArmedId = null
            lifecycleScope.launch {
                ClipStore.removePin(this@ClipPinsActivity, pin.id)
                pins = ClipStore.pins(this@ClipPinsActivity)
                renderList()
            }
        }
        row.setOnClickListener { openEditor(pin) }
        return row
    }

    // ---- the editor -----------------------------------------------------------------

    private fun openEditor(pin: ClipPin?) {
        if (pin == null && pins.size >= ClipPins.MAX_PINS) {
            toast(getString(R.string.pin_add_full))
            return
        }
        editingId = pin?.id
        editTitle.text = getString(if (pin == null) R.string.pin_new_title else R.string.pin_edit_title)
        tilName.error = null
        tilText.error = null
        editName.setText(pin?.title.orEmpty())
        editText.setText(pin?.text.orEmpty())
        editText.setSelection(editText.text?.length ?: 0)
        baseName = editName.text?.toString().orEmpty()
        baseText = editText.text?.toString().orEmpty()
        updateCount()
        listHeader.visibility = View.GONE
        listScroll.visibility = View.GONE
        editHeader.visibility = View.VISIBLE
        editorScroll.visibility = View.VISIBLE
        (if (pin == null) editName else editText).requestFocus()
    }

    private fun closeEditor() {
        listHeader.visibility = View.VISIBLE
        listScroll.visibility = View.VISIBLE
        editHeader.visibility = View.GONE
        editorScroll.visibility = View.GONE
        editingId = null
    }

    private fun leaveEditor() {
        val changed = editName.text?.toString().orEmpty() != baseName ||
            editText.text?.toString().orEmpty() != baseText
        if (!changed) {
            closeEditor()
            return
        }
        MaterialAlertDialogBuilder(this)
            .setMessage(R.string.pin_discard)
            .setNegativeButton(R.string.set_cancel, null)
            .setPositiveButton(R.string.pin_discard_btn) { _, _ -> closeEditor() }
            .show()
    }

    private fun updateCount() {
        val length = editText.text?.length ?: 0
        textCount.text = getString(R.string.pin_text_count, length)
        textCount.setTextColor(
            getColor(if (length > ClipPins.MAX_TEXT) R.color.kb_recording else R.color.kb_on_surface_variant)
        )
    }

    private fun save() {
        val name = editName.text?.toString().orEmpty()
        val text = editText.text?.toString().orEmpty()
        tilName.error = null
        tilText.error = null
        val id = editingId
        lifecycleScope.launch {
            val result = if (id == null) {
                ClipStore.addPin(this@ClipPinsActivity, name, text)
            } else {
                ClipStore.editPin(this@ClipPinsActivity, id, name, text)
            }
            when (result) {
                is ClipPinResult.Added -> {
                    pins = result.pins
                    closeEditor()
                    renderList()
                }
                is ClipPinResult.Updated -> {
                    pins = result.pins
                    closeEditor()
                    renderList()
                }
                ClipPinResult.Empty -> tilText.error = getString(R.string.pin_err_empty)
                ClipPinResult.TooLong -> tilText.error = getString(R.string.pin_err_too_long)
                ClipPinResult.Sensitive -> tilText.error = getString(R.string.pin_err_sensitive)
                ClipPinResult.AlreadyPinned -> tilText.error = getString(R.string.pin_err_exists)
                ClipPinResult.Full -> tilText.error = getString(R.string.pin_err_full)
                ClipPinResult.TitleTooLong -> tilName.error = getString(R.string.pin_err_title_long)
                ClipPinResult.NotFound -> {
                    tilText.error = getString(R.string.pin_err_not_found)
                    pins = ClipStore.pins(this@ClipPinsActivity)
                    renderList()
                }
                ClipPinResult.Failed -> tilText.error = getString(R.string.pin_err_failed)
            }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
