package com.example.autotyper.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TypingEngineTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        TypingEngine.stopTyping()
        TypingEngine.typeCallback = null
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialState() {
        TypingEngine.textToType = "Hello"
        assertEquals(0, TypingEngine.currentIndex)
        assertEquals(0f, TypingEngine.progress.value, 0.001f)
        assertFalse(TypingEngine.isPlaying.value)
    }

    @Test
    fun testTypingInBulkMode() = runTest(testDispatcher) {
        TypingEngine.textToType = "Hello"
        TypingEngine.isBulkMode = true
        var typedText = ""
        TypingEngine.typeCallback = { chunk ->
            typedText += chunk
            true
        }

        val job = launch { TypingEngine.startTyping() }
        testScheduler.advanceUntilIdle()

        assertEquals("Hello", typedText)
        assertEquals(5, TypingEngine.currentIndex)
        assertFalse(TypingEngine.isPlaying.value)
        assertEquals(1f, TypingEngine.progress.value, 0.001f)
        job.cancel()
    }
}
