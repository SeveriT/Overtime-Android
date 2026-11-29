package dev.anilbeesetti.nextplayer.feature.player.streaminfo

import androidx.annotation.OptIn
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import dev.anilbeesetti.nextplayer.feature.player.timeshift.Timeshift

/** Snapshot for the stream info panel. Unknown values are null. */
data class StreamStats(
    val width: Int?,
    val height: Int?,
    /** Frame rate declared by the stream. */
    val frameRate: Float?,
    val videoCodec: String?,
    val bitrateKbps: Int?,
    val droppedFrames: Int?,
    /** Frames drawn so far; the panel turns its change per second into the measured frame rate. */
    val renderedFrames: Int?,
    val audioCodec: String?,
    val audioChannels: Int?,
    val audioSampleRate: Int?,
    /** How the stream reaches the player, e.g. "HLS" or "MPEG-TS"; the panel adds "recorded for rewind". */
    val source: String?,
    val recorded: Boolean,
    val bufferMs: Long?,
    val bufferBytes: Long?,
    val url: String?,
)

/**
 * Overtime: the stream info panel (as in Overtime for Windows). The player screen talks to the
 * service through a MediaController, which can't read decoder counters (dropped and drawn frames),
 * so the service hands its ExoPlayer here. Same process; read on the main thread.
 */
@OptIn(UnstableApi::class)
object StreamInfo {
    @Volatile private var player: ExoPlayer? = null

    @Volatile private var timeshift: Timeshift? = null

    fun attach(player: ExoPlayer, timeshift: Timeshift) {
        this.player = player
        this.timeshift = timeshift
    }

    fun detach() {
        player = null
        timeshift = null
    }

    /** Current numbers, or null with nothing playing. Call on the main thread. */
    fun snapshot(): StreamStats? {
        val p = player ?: return null
        val item = p.currentMediaItem ?: return null
        val url = item.localConfiguration?.uri?.toString()
        val video = p.videoFormat
        val audio = p.audioFormat
        val counters = p.videoDecoderCounters?.also { it.ensureUpdated() }
        val session = timeshift?.session?.takeIf { url != null && it.uri == url }
        val recorder = session?.recorder
        val bufferBytes = recorder?.let { it.latestOffset - it.earliestOffset }
        val bufferMs = recorder?.let { it.liveWall - it.earliestWall }
        // A recorded live channel plays from a file, so the stream's own rate comes from the recording.
        val recordedKbps = if (bufferBytes != null && bufferMs != null && bufferMs > 2_000) {
            (bufferBytes * 8 / bufferMs).toInt()
        } else {
            null
        }
        return StreamStats(
            width = p.videoSize.width.takeIf { it > 0 } ?: video?.width?.takeIf { it > 0 },
            height = p.videoSize.height.takeIf { it > 0 } ?: video?.height?.takeIf { it > 0 },
            frameRate = video?.frameRate?.takeIf { it > 0 },
            videoCodec = video?.let(::codecName),
            bitrateKbps = video?.let(::bitrateOf)?.let { it / 1000 } ?: recordedKbps,
            droppedFrames = counters?.droppedBufferCount,
            renderedFrames = counters?.renderedOutputBufferCount,
            audioCodec = audio?.let(::codecName),
            audioChannels = audio?.channelCount?.takeIf { it != Format.NO_VALUE },
            audioSampleRate = audio?.sampleRate?.takeIf { it != Format.NO_VALUE },
            source = sourceName(url, item.localConfiguration?.mimeType),
            recorded = session != null,
            bufferMs = bufferMs,
            bufferBytes = bufferBytes,
            url = url,
        )
    }

    private fun bitrateOf(format: Format): Int? =
        listOf(format.averageBitrate, format.bitrate, format.peakBitrate).firstOrNull { it > 0 }

    private fun codecName(format: Format): String? {
        val mime = format.sampleMimeType ?: return format.codecs
        return when (mime) {
            MimeTypes.VIDEO_H264 -> "H.264 AVC"
            MimeTypes.VIDEO_H265 -> "H.265 HEVC"
            MimeTypes.VIDEO_AV1 -> "AV1"
            MimeTypes.VIDEO_VP9 -> "VP9"
            MimeTypes.VIDEO_VP8 -> "VP8"
            MimeTypes.VIDEO_MPEG2 -> "MPEG-2"
            MimeTypes.VIDEO_MP4V -> "MPEG-4"
            MimeTypes.AUDIO_AAC -> "AAC"
            MimeTypes.AUDIO_AC3 -> "AC-3"
            MimeTypes.AUDIO_E_AC3, MimeTypes.AUDIO_E_AC3_JOC -> "E-AC-3"
            MimeTypes.AUDIO_AC4 -> "AC-4"
            MimeTypes.AUDIO_MPEG, MimeTypes.AUDIO_MPEG_L2 -> "MPEG audio"
            MimeTypes.AUDIO_OPUS -> "Opus"
            MimeTypes.AUDIO_DTS, MimeTypes.AUDIO_DTS_HD -> "DTS"
            MimeTypes.AUDIO_TRUEHD -> "TrueHD"
            MimeTypes.AUDIO_FLAC -> "FLAC"
            MimeTypes.AUDIO_VORBIS -> "Vorbis"
            else -> mime.substringAfter('/').uppercase()
        }
    }

    private fun sourceName(url: String?, mimeType: String?): String? {
        val path = url?.substringBefore('?')?.lowercase() ?: return null
        return when {
            mimeType == MimeTypes.APPLICATION_M3U8 || path.endsWith(".m3u8") -> "HLS"
            mimeType == MimeTypes.APPLICATION_MPD || path.endsWith(".mpd") -> "DASH"
            path.endsWith(".ts") -> "MPEG-TS"
            path.startsWith("http") -> path.substringAfterLast('.', "").takeIf { it.length in 2..4 }
                ?.let { "HTTP · ${it.uppercase()}" } ?: "HTTP stream"
            else -> "File"
        }
    }
}
