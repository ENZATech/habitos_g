package com.enzatech.habitos.data.db

import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersTest {
    private val converters = Converters()

    @Test
    fun taskStatus_roundTrips() {
        TaskStatus.entries.forEach { status ->
            val stored = converters.fromTaskStatus(status)
            assertEquals(status, converters.toTaskStatus(stored))
        }
    }

    @Test
    fun focusSessionStatus_roundTrips() {
        FocusSessionStatus.entries.forEach { status ->
            val stored = converters.fromFocusSessionStatus(status)
            assertEquals(status, converters.toFocusSessionStatus(stored))
        }
    }
}