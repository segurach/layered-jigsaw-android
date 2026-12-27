package com.layeredjigsaw.app.core.ui.effects

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class DeviceTiltParallaxTest {

    @Test
    fun `first sample calibrates neutral posture at zero tilt`() {
        val filter = TiltParallaxFilter()

        val initial = filter.update(rawX = 0.4f, rawY = 6.2f)

        assertThat(initial).isEqualTo(DeviceTilt(tiltX = 0f, tiltY = 0f))
    }

    @Test
    fun `tilting right and left produces opposite bounded horizontal parallax`() {
        val filter = TiltParallaxFilter()
        filter.update(rawX = 0f, rawY = 6.5f)

        var tiltRight = DeviceTilt()
        repeat(12) {
            tiltRight = filter.update(rawX = -2.5f, rawY = 6.5f)
        }
        assertThat(tiltRight.tiltX).isGreaterThan(0.4f)
        assertThat(tiltRight.tiltX).isAtMost(1f)

        filter.reset()
        filter.update(rawX = 0f, rawY = 6.5f)

        var tiltLeft = DeviceTilt()
        repeat(12) {
            tiltLeft = filter.update(rawX = 2.5f, rawY = 6.5f)
        }
        assertThat(tiltLeft.tiltX).isLessThan(-0.4f)
        assertThat(tiltLeft.tiltX).isAtLeast(-1f)
    }

    @Test
    fun `holding a new posture steadily re-centers tilt smoothly toward zero`() {
        val filter = TiltParallaxFilter()
        filter.update(rawX = 0f, rawY = 6f)

        var peak = DeviceTilt()
        repeat(8) {
            peak = filter.update(rawX = -2.4f, rawY = 6f)
        }
        assertThat(peak.tiltX).isGreaterThan(0.35f)

        var settled = peak
        repeat(260) {
            settled = filter.update(rawX = -2.4f, rawY = 6f)
        }
        assertThat(kotlin.math.abs(settled.tiltX)).isLessThan(0.05f)
    }
}
