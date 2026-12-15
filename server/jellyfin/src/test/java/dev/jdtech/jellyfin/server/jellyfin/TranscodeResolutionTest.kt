package dev.jdtech.jellyfin.server.jellyfin

import dev.jdtech.jellyfin.domain.playback.model.VideoResolution
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.jupiter.api.Test

class TranscodeResolutionTest {
    @Test
    fun capsPreserveSessionAndReplaceExistingDimensions() {
        val cap = requireNotNull(VideoResolution.resolution(4_000_000))
        assertEquals(
            "master.m3u8?PlaySessionId=abc&MaxWidth=1280&MaxHeight=720",
            "master.m3u8?MaxWidth=1920&PlaySessionId=abc&maxheight=1080".withResolution(cap),
        )
        assertEquals("stream.mp4?MaxWidth=1280&MaxHeight=720", "stream.mp4".withResolution(cap))
    }

    @Test
    fun originalAndUnknownHaveNoSizeLimit() {
        assertNull(VideoResolution.resolution(null))
        assertNull(VideoResolution.resolution(0))
        assertNull(VideoResolution.resolution(987654))
    }
}
