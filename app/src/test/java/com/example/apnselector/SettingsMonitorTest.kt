package com.example.apnselector
import com.example.apnselector.util.CachedRetryGate
import com.example.apnselector.util.MonitorWindow
import org.junit.Assert.*
import org.junit.Test
class SettingsMonitorTest {
    @Test fun retryOnlyOnTransition() {
        val gate = CachedRetryGate()
        assertFalse(gate.transition(false))
        assertTrue(gate.transition(true))
        assertFalse(gate.transition(true))
        assertFalse(gate.transition(false))
        assertTrue(gate.transition(true))
    }
    @Test fun windowExpiresAndStops() {
        val window = MonitorWindow()
        window.start(100)
        assertTrue(window.active(60099))
        assertFalse(window.active(60100))
        window.start(70000)
        window.stop()
        assertFalse(window.active(70001))
    }
}
