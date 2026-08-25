package com.example.autotyper.engine

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object TypingEngine {
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    private val _currentText = MutableStateFlow("")
    val currentText: StateFlow<String> = _currentText.asStateFlow()

    var textToType: String = ""
        set(value) {
            field = value
            currentIndex = 0
            _progress.value = 0f
            _currentText.value = value
        }

    var currentIndex = 0
    var typingDelayMs = 50L
    var isBulkMode = false

    // Callback returns true if typing was successful, false if e.g. no focused field is available
    var typeCallback: ((String, Boolean) -> Boolean)? = null

    suspend fun startTyping() {
        if (textToType.isEmpty() || currentIndex >= textToType.length) return
        _isPlaying.value = true

        var isFirst = true

        while (_isPlaying.value && currentIndex < textToType.length) {
            val chunk = if (isBulkMode) {
                val remaining = textToType.substring(currentIndex)
                currentIndex = textToType.length
                remaining
            } else {
                val cp = textToType.codePointAt(currentIndex)
                val charCount = Character.charCount(cp)
                val chunk = textToType.substring(currentIndex, currentIndex + charCount)
                currentIndex += charCount
                chunk
            }

            _progress.value = if (textToType.isNotEmpty()) currentIndex.toFloat() / textToType.length else 0f

            val success = typeCallback?.invoke(chunk, isFirst) ?: false
            isFirst = false
            
            if (!success) {
                pauseTyping()
                break
            }

            if (!isBulkMode) {
                delay(typingDelayMs)
            }
        }

        if (currentIndex >= textToType.length) {
            _isPlaying.value = false
            _progress.value = 1f
        }
    }

    fun pauseTyping() {
        _isPlaying.value = false
    }

    fun stopTyping() {
        _isPlaying.value = false
        currentIndex = 0
        _progress.value = 0f
    }
}
