package dev.jdtech.jellyfin.domain.playback.model

data class VideoResolution(val width: Int, val height: Int) {
    companion object {
        /**
         * Largest picture a rung delivers, or null when the rung caps nothing (0, or a bitrate off
         * the ladder). The server fits the source into this box, keeping its aspect ratio, and
         * never upscales.
         */
        fun resolution(bitrate: Int?): VideoResolution? =
            when (bitrate) {
                120_000_000,
                80_000_000 -> VideoResolution(3840, 2160)
                40_000_000,
                20_000_000,
                10_000_000 -> VideoResolution(1920, 1080)
                8_000_000,
                6_000_000,
                4_000_000 -> VideoResolution(1280, 720)
                3_000_000,
                1_500_000 -> VideoResolution(854, 480)
                720_000 -> VideoResolution(640, 360)
                else -> null
            }
    }
}
