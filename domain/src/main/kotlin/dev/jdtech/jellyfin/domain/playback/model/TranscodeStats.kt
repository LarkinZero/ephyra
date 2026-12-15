package dev.jdtech.jellyfin.domain.playback.model
data class TranscodeStats(
    val videoCodec: String?,
    val audioCodec: String?,
    val width: Int?,
    val height: Int?,
    val container: String?,
    val bitrate: Int?,
    val framerate: Float?,
    val hardwareAccelerationType: String?,
    val isVideoDirect: Boolean,
    val isAudioDirect: Boolean,
)
