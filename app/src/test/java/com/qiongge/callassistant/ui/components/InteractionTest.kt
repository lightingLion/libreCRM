package com.qiongge.callassistant.ui.components

import org.junit.Assert.*
import org.junit.Test

class InteractionTest {
    @Test fun phoneGroupingIsDisplayOnly() {
        assertEquals("138 0013 8000", phoneLabel("13800138000"))
        for (number in listOf("", "010-88888888", "+86 13800138000", "12345678901", "13800138000#123")) {
            assertEquals(number, phoneLabel(number))
        }
    }

    @Test fun customerInitialRespectsUnicode() {
        assertEquals("李", monogram(" 李先生"))
        assertEquals("𠮷", monogram("𠮷田"))
        assertEquals("客", monogram(" "))
    }

    @Test fun progressCannotOverflow() {
        assertEquals(0f, fraction(1, 0))
        assertEquals(0f, fraction(-1, 2))
        assertEquals(0.5f, fraction(2, 4))
        assertEquals(1f, fraction(31, 30))
        assertEquals(0, percent(1, 0))
        assertEquals(29, percent(29, 100))
        assertEquals(99, percent(Int.MAX_VALUE - 1, Int.MAX_VALUE))
        assertEquals(100, percent(Int.MAX_VALUE, Int.MAX_VALUE))
    }

    @Test fun warningTakesPriorityOverTapWithoutRepeating() {
        val gate = PulseGate()
        assertTrue(gate.accept(Pulse.Select, 0))
        assertTrue(gate.accept(Pulse.Warning, 10))
        assertFalse(gate.accept(Pulse.Warning, 20))
        assertFalse(gate.accept(Pulse.Tick, 31))
        assertTrue(gate.accept(Pulse.Warning, 260))
    }

    @Test fun repeatedFeedbackIsThrottled() {
        val gate = PulseGate()
        assertTrue(gate.accept(Pulse.Tick, 0))
        assertFalse(gate.accept(Pulse.Tick, 10))
        assertFalse(gate.accept(Pulse.Tick, 64))
        assertTrue(gate.accept(Pulse.Tick, 65))
        assertFalse(gate.accept(Pulse.Select, 66))
        assertTrue(gate.accept(Pulse.Confirm, 110))
    }
}
