package com.example.apnselector

import com.example.apnselector.util.ProbeGate
import org.junit.Assert.*
import org.junit.Test

class ProbeGateTest {
    @Test fun automaticCooldown() {
        val gate = ProbeGate()
        assertTrue(gate.allow(0, false))
        assertFalse(gate.allow(59999, false))
        assertTrue(gate.allow(60000, false))
    }
    @Test fun explicitSettingsReturnBypassesCooldown() {
        val gate = ProbeGate()
        assertTrue(gate.allow(0, false))
        assertTrue(gate.allow(100, true))
        assertFalse(gate.allow(60000, false))
        assertTrue(gate.allow(60100, false))
    }
}
