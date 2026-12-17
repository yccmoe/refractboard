/*
 * Copyright (C) 2026 The FlorisBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.patrickgold.florisboard.ime.keyboard3

import android.content.ClipDescription
import android.content.ContentUris
import android.content.Intent
import android.os.SystemClock
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import dev.patrickgold.florisboard.FlorisApplication
import dev.patrickgold.florisboard.ime.clipboard.provider.ClipboardFileStorage
import dev.patrickgold.florisboard.ime.clipboard.provider.ClipboardItem
import dev.patrickgold.florisboard.ime.editor.FlorisEditorInfo
import dev.patrickgold.florisboard.ime.editor.ImeOptions
import dev.patrickgold.florisboard.lib.devtools.flogDebug
import org.florisboard.lib.android.AndroidVersion
import org.k3lp.runtime.K3Editor
import org.k3lp.runtime.K3SurroundingText
import org.k3lp.runtime.K3TextRange
import java.lang.ref.WeakReference
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

open class ImeEditor(
    val ic: WeakReference<InputConnection>,
    val info: FlorisEditorInfo,
) : K3Editor {
    fun getSurroundingText(charsBefore: Int, charsAfter: Int): K3SurroundingText {
        val ic = ic.get() ?: return K3SurroundingText.Empty
        // TODO maybe use eet for getSurroundingText??
//        val eet = ic.getExtractedText(
//            ExtractedTextRequest().apply {
//                token = -1
//                flags = 0
//                hintMaxLines = 10
//                hintMaxChars = 10000
//            },
//            0,
//        )
//        eet.
        val textBeforeCursor = ic.getTextBeforeCursor(charsBefore, 0) ?: return K3SurroundingText.Empty
        val textAfterCursor = ic.getTextAfterCursor(charsAfter, 0) ?: return K3SurroundingText.Empty
        val textSelected = ic.getSelectedText(0) ?: ""
        //val surroundingText = TextUtils.concat(textBeforeCursor, textSelected, textAfterCursor)
        return K3SurroundingText(
            textBefore = textBeforeCursor.toString(),
            textSelected = textSelected.toString(),
            textAfter = textAfterCursor.toString(),
        )
    }

    data class HangulEditResult(
        val deletedBefore: Int,
        val insertedLength: Int,
    )

    data class BackspaceResult(
        val deletedBefore: Int = 0,
        val insertedLength: Int = 0,
        val stillComposingHangul: Boolean = false,
        val fallbackToKeyEvent: Boolean = false,
    )

    override fun replaceSelection(text: String, newComposition: K3TextRange?) {
        val ic = ic.get() ?: return
        ic.batchEdit {
            ic.finishComposingText()
            ic.commitText(text, 1)
            if (newComposition != null) {
                ic.setCompositionAssumingNoneSet(newComposition)
            }
        }
    }

    fun commitHangulJamo(jamo: Char, shouldCompose: Boolean): HangulEditResult? {
        val ic = ic.get() ?: return null
        var deletedBefore = 0
        var insertedLength = 0
        ic.batchEdit {
            ic.finishComposingText()
            val hasSelection = !ic.getSelectedText(0).isNullOrEmpty()
            if (shouldCompose && !hasSelection) {
                val prev = ic.getTextBeforeCursor(1, 0)?.toString().orEmpty()
                val composed = moe.ycc.refractboard.core.hangul.HangulAutomata.append(prev, jamo)
                if (prev.isNotEmpty() && composed != prev + jamo) {
                    ic.deleteSurroundingText(1, 0)
                    ic.commitText(composed, 1)
                    deletedBefore = 1
                    insertedLength = composed.length
                } else {
                    ic.commitText(jamo.toString(), 1)
                    insertedLength = 1
                }
            } else {
                ic.commitText(jamo.toString(), 1)
                insertedLength = 1
            }
        }
        return HangulEditResult(deletedBefore = deletedBefore, insertedLength = insertedLength)
    }

    fun performBackspace(decomposeHangul: Boolean): BackspaceResult? {
        val ic = ic.get() ?: return null
        var result = BackspaceResult()
        ic.batchEdit {
            ic.finishComposingText()
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                ic.commitText("", 1)
                result = BackspaceResult(stillComposingHangul = false)
                return@batchEdit
            }
            val prev = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
            if (prev.isEmpty()) {
                result = BackspaceResult(fallbackToKeyEvent = true)
                return@batchEdit
            }
            val lastChar = prev.last()
            if (lastChar == '\n') {
                result = BackspaceResult(fallbackToKeyEvent = true)
                return@batchEdit
            }
            val isHangul = lastChar.code in 0xAC00..0xD7A3 || lastChar.code in 0x3131..0x3163
            if (decomposeHangul && isHangul) {
                val updated = moe.ycc.refractboard.core.hangul.HangulAutomata.backspace(lastChar.toString())
                ic.deleteSurroundingText(1, 0)
                if (updated.isNotEmpty()) {
                    ic.commitText(updated, 1)
                    result = BackspaceResult(
                        deletedBefore = 1,
                        insertedLength = updated.length,
                        stillComposingHangul = true,
                    )
                } else {
                    result = BackspaceResult(
                        deletedBefore = 1,
                        insertedLength = 0,
                        stillComposingHangul = false,
                    )
                }
            } else {
                val deleteCount = if (Character.isLowSurrogate(lastChar) && prev.length >= 2 &&
                    Character.isHighSurrogate(prev[prev.length - 2])
                ) 2 else 1
                ic.deleteSurroundingText(deleteCount, 0)
                result = BackspaceResult(
                    deletedBefore = deleteCount,
                    insertedLength = 0,
                    stillComposingHangul = false,
                )
            }
        }
        return result
    }

    override fun replaceText(
        range: IntRange,
        text: String,
        newSelection: K3TextRange,
        newComposition: K3TextRange?,
    ) {
        val ic = ic.get() ?: return
        val isNewCursorBeforeText = newSelection.isCollapsed() && newSelection.start <= range.first
        val isNewCursorAfterText = newSelection.isCollapsed() && newSelection.end >= range.first + text.length
        val isNewCursorWithinText = !isNewCursorBeforeText && !isNewCursorAfterText
        val newCursorPosition = when {
            isNewCursorBeforeText -> newSelection.start - range.first
            isNewCursorAfterText -> newSelection.end - (range.first + text.length) + 1
            else -> 1 // isNewCursorWithinText
        }
        flogDebug { "isNewCursor beforeText=$isNewCursorBeforeText afterText=$isNewCursorAfterText withinText=$isNewCursorWithinText, newCursorPosition = $newCursorPosition" }
        ic.batchEdit {
            if (AndroidVersion.ATLEAST_API34_U) {
                ic.replaceText(range.first, range.last + 1, text, newCursorPosition, null)
            } else {
                ic.finishComposingText()
                ic.setSelection(range.first, range.last + 1)
                ic.commitText(text, newCursorPosition)
            }
            if (isNewCursorWithinText) {
                ic.setSelection(newSelection.start, newSelection.end)
            }
            if (newComposition != null) {
                ic.setCompositionAssumingNoneSet(newComposition)
            }
        }
    }

    fun performClipboardCopy(): Boolean {
        val ic = ic.get() ?: return false
        return ic.performContextMenuAction(android.R.id.copy)
    }

    fun performClipboardCut(): Boolean {
        val ic = ic.get() ?: return false
        return ic.performContextMenuAction(android.R.id.cut)
    }

    fun performClipboardPaste(): Boolean {
        val ic = ic.get() ?: return false
        return ic.performContextMenuAction(android.R.id.paste)
    }

    fun performClipboardPasteMedia(item: ClipboardItem): Boolean {
        val ic = ic.get() ?: return false
        val uri = item.uri ?: return false
        val mimeTypes = item.mimeTypes
        val id = ContentUris.parseId(uri)
        val appContext = FlorisApplication.getHack() // TODO this is a hack
        val file = ClipboardFileStorage.getFileForId(appContext, id)
        if (!file.exists()) return false
        val inputContentInfo = InputContentInfoCompat(
            uri,
            ClipDescription("clipboard media file", mimeTypes.toTypedArray()),
            null,
        )
        ic.finishComposingText()
        val flags = InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
        return InputConnectionCompat.commitContent(ic, info.base, inputContentInfo, flags, null)
    }

    fun performSelectAll(): Boolean {
        val ic = ic.get() ?: return false
        ic.finishComposingText()
        return if (info.isRawInputEditor) {
            sendDownUpKeyEvent(KeyEvent.KEYCODE_A, meta(ctrl = true))
        } else {
            ic.performContextMenuAction(android.R.id.selectAll)
        }
    }

    fun performTextShare(): Boolean {
        val selectedText = getSurroundingText(0, 0).textSelected

        if (selectedText.isEmpty()) return false

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, selectedText)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val chooser = Intent.createChooser(intent, null).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            val appContext = FlorisApplication.getHack()  // TODO this is a hack
            appContext.startActivity(chooser)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun performUndo(): Boolean {
        return sendDownUpKeyEvent(KeyEvent.KEYCODE_Z, meta(ctrl = true))
    }

    fun performRedo(): Boolean {
        return sendDownUpKeyEvent(KeyEvent.KEYCODE_Z, meta(ctrl = true, shift = true))
    }

    fun performEditorAction(action: ImeOptions.Action) {
        val ic = ic.get() ?: return
        ic.performEditorAction(action.toInt())
    }

    private fun meta(
        ctrl: Boolean = false,
        alt: Boolean = false,
        shift: Boolean = false,
    ): Int {
        var metaState = 0
        if (ctrl) {
            metaState = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        }
        if (alt) {
            metaState = metaState or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
        }
        if (shift) {
            metaState = metaState or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        }
        return metaState
    }

    private fun InputConnection.sendDownKeyEvent(keyCode: Int, metaState: Int, downTime: Long) {
        sendKeyEvent(
            KeyEvent(
                downTime, downTime,
                KeyEvent.ACTION_DOWN, keyCode, 0, metaState, KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
            )
        )
    }

    private fun InputConnection.sendUpKeyEvent(keyCode: Int, metaState: Int, downTime: Long, upTime: Long) {
        sendKeyEvent(
            KeyEvent(
                downTime, upTime,
                KeyEvent.ACTION_UP, keyCode, 0, metaState, KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
            )
        )
    }

    fun sendDownUpKeyEvent(keyCode: Int, metaState: Int = 0): Boolean {
        val ic = ic.get() ?: return false
        val downTime = SystemClock.uptimeMillis()
        ic.sendDownKeyEvent(keyCode, metaState, downTime)
        val upTime = SystemClock.uptimeMillis()
        ic.sendUpKeyEvent(keyCode, metaState, downTime, upTime)
        return true
    }

    override fun setComposition(newComposition: K3TextRange?) {
        val ic = ic.get() ?: return
        if (newComposition == null || newComposition.isCollapsed()) {
            ic.finishComposingText()
        } else {
            ic.setComposingRegion(newComposition.start, newComposition.end)
        }
    }

    private fun InputConnection.setCompositionAssumingNoneSet(newComposition: K3TextRange) {
        if (newComposition.isCollapsed()) return
        setComposingRegion(newComposition.start, newComposition.end)
    }

    private inline fun InputConnection.batchEdit(block: () -> Unit) {
        contract {
            callsInPlace(block, InvocationKind.EXACTLY_ONCE)
        }
        beginBatchEdit()
        try {
            block()
        } finally {
            endBatchEdit()
        }
    }

    companion object {
        /**
         * The input connection update cursor flags.
         *
         * MUST NOT contain filter flags, as these behave strangely with some editors!!
         */
        const val CURSOR_UPDATES = InputConnection.CURSOR_UPDATE_MONITOR or InputConnection.CURSOR_UPDATE_IMMEDIATE

        val Disconnected = ImeEditor(
            ic = WeakReference(null),
            info = FlorisEditorInfo.Unspecified,
        )
    }
}
