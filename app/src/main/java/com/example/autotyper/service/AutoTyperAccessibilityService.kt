package com.example.autotyper.service

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.autotyper.engine.TypingEngine

class AutoTyperAccessibilityService : AccessibilityService() {

    private var lastKnownText = ""

    override fun onServiceConnected() {
        super.onServiceConnected()
        TypingEngine.typeCallback = { chunk, isFirstChunk ->
            typeText(chunk, isFirstChunk)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Not strictly necessary as we find focus on demand
    }

    override fun onInterrupt() {
        TypingEngine.pauseTyping()
    }

    override fun onDestroy() {
        super.onDestroy()
        TypingEngine.typeCallback = null
    }

    private fun typeText(chunk: String, isFirstChunk: Boolean): Boolean {
        val root = rootInActiveWindow ?: return false
        val focusedNode = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false

        if (!focusedNode.isEditable) {
            focusedNode.recycle()
            root.recycle()
            return false
        }

        // Initialize local text buffer only when starting a new typing session or resuming
        if (isFirstChunk) {
            lastKnownText = focusedNode.text?.toString() ?: ""
        }

        lastKnownText += chunk
        val newText = lastKnownText

        val bundle = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, newText)
        }
        
        val success = focusedNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, bundle)
        
        // Move cursor to the end (some apps need this)
        val selectionBundle = Bundle().apply {
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, newText.length)
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, newText.length)
        }
        focusedNode.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, selectionBundle)

        focusedNode.recycle()
        root.recycle()
        return success
    }
}
