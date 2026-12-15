package dev.jdtech.jellyfin.settings.domain

import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.jupiter.api.Test

class VideoQualitiesTest {
    @Test
    fun `labels name resolution and bitrate and keep stored values unchanged`() {
        val expected =
            listOf(
                0 to null,
                120_000_000 to "4K - 120 Mbps",
                80_000_000 to "4K - 80 Mbps",
                40_000_000 to "1080p - 40 Mbps",
                20_000_000 to "1080p - 20 Mbps",
                10_000_000 to "1080p - 10 Mbps",
                8_000_000 to "720p - 8 Mbps",
                6_000_000 to "720p - 6 Mbps",
                4_000_000 to "720p - 4 Mbps",
                3_000_000 to "480p - 3 Mbps",
                1_500_000 to "480p - 1.5 Mbps",
                720_000 to "360p - 720 kbps",
            )

        assertEquals(expected.map { it.first }, VideoQualities.bitrates)
        for ((bitrate, label) in expected) {
            assertEquals(label, VideoQualities.label(bitrate))
        }
        assertNull(VideoQualities.label(0))
    }
}
