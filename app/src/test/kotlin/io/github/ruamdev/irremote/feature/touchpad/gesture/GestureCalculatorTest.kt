package io.github.ruamdev.irremote.feature.touchpad.gesture

import io.github.ruamdev.irremote.core.model.CommandKey
import io.github.ruamdev.irremote.core.model.GestureEvent
import io.github.ruamdev.irremote.core.model.TouchpadMode
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class GestureCalculatorTest {

    // deadZonePx = 4dp * 3 density = 12px, tapMaxDistancePx = 6dp * 3 = 18px
    private val density = 3f
    private lateinit var calculator: GestureCalculator

    @Before
    fun setUp() {
        calculator = GestureCalculator(
            sensitivity      = 1.5f,
            mode             = TouchpadMode.CURSOR,
            deadZonePx       = GestureCalculator.DEAD_ZONE_DP * density,
            tapMaxDistancePx = GestureCalculator.TAP_MAX_DISTANCE_DP * density
        )
    }

    @Test
    fun `tap within distance and time returns Tap`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onUp(102f, 101f, 200L)
        assertTrue("Expected Tap, got $result", result is GestureEvent.Tap)
    }

    @Test
    fun `tap exceeding duration returns Release`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onUp(100f, 100f, 300L)  // > TAP_MAX_DURATION_MS
        assertTrue("Expected Release, got $result", result is GestureEvent.Release)
    }

    @Test
    fun `tap exceeding distance returns Release`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onUp(200f, 100f, 100L)  // 100px > 18px
        assertTrue("Expected Release, got $result", result is GestureEvent.Release)
    }

    @Test
    fun `onMove below deadZone returns null`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onMove(105f, 100f, 50L)  // 5px < 12px deadZone
        assertNull("Expected null for sub-deadZone move", result)
    }

    @Test
    fun `horizontal drag right returns NAV_RIGHT`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onMove(120f, 101f, 50L)  // dx=20 > dy=1
        assertNotNull(result)
        assertEquals(CommandKey.NAV_RIGHT, result!!.direction)
    }

    @Test
    fun `horizontal drag left returns NAV_LEFT`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onMove(78f, 100f, 50L)  // dx=-22, dy=0
        assertNotNull(result)
        assertEquals(CommandKey.NAV_LEFT, result!!.direction)
    }

    @Test
    fun `vertical drag down returns NAV_DOWN`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onMove(100f, 125f, 50L)  // dy=25 > dx=0
        assertNotNull(result)
        assertEquals(CommandKey.NAV_DOWN, result!!.direction)
    }

    @Test
    fun `vertical drag up returns NAV_UP`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onMove(101f, 75f, 50L)  // dy=-25 > dx=1
        assertNotNull(result)
        assertEquals(CommandKey.NAV_UP, result!!.direction)
    }

    @Test
    fun `intervalMs respects minimum floor`() {
        calculator.onDown(100f, 100f, 0L)
        // velocidade muito alta → intervalo deve ser >= min (80ms para CURSOR)
        val result = calculator.onMove(1000f, 100f, 1L)  // 900px em 1ms = 900 px/ms
        assertNotNull(result)
        assertTrue("intervalMs deve ser >= 80ms", result!!.intervalMs >= 80L)
    }

    @Test
    fun `scroll mode has lower minimum interval than cursor`() {
        val scrollCalc = GestureCalculator(
            sensitivity      = 1.5f,
            mode             = TouchpadMode.SCROLL,
            deadZonePx       = GestureCalculator.DEAD_ZONE_DP * density,
            tapMaxDistancePx = GestureCalculator.TAP_MAX_DISTANCE_DP * density
        )
        scrollCalc.onDown(100f, 100f, 0L)
        val result = scrollCalc.onMove(1000f, 100f, 1L)
        assertNotNull(result)
        assertTrue("SCROLL min deve ser 40ms", result!!.intervalMs >= 40L)
        assertTrue("SCROLL min deve ser < 80ms (CURSOR min)", result.intervalMs < 80L || result.intervalMs == 40L)
    }

    @Test
    fun `velocity is positive`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onMove(130f, 100f, 50L)
        assertNotNull(result)
        assertTrue("velocity deve ser positivo", result!!.velocity > 0f)
    }
}
