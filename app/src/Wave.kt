package tm.partsez.player

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import androidx.media3.common.MediaItem
import java.nio.ByteOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

private val waves = android.util.LruCache<String, List<Float>>(50)

// Aýdymyň 48 ýerinden gysga bölek okap, hakyky ses güýjüni ölçeýär
suspend fun waveform(context: Context, item: MediaItem): List<Float>? = withContext(Dispatchers.IO) {
    waves.get(item.mediaId) ?: runCatching {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, item.requestMetadata.mediaUri!!, null)
            val format = extractor.getTrackFormat(0)
            val duration = format.getLong(MediaFormat.KEY_DURATION)
            extractor.selectTrack(0)
            val decoder = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
            codec = decoder
            decoder.configure(format, null, null, 0)
            decoder.start()
            val info = MediaCodec.BufferInfo()
            val levels = FloatArray(48)
            for (i in levels.indices) {
                ensureActive()
                extractor.seekTo(duration * i / 48, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                decoder.flush()
                var sum = 0.0
                var count = 0
                var frames = 0
                var tries = 0
                while (frames < 6 && tries++ < 40) {
                    val input = decoder.dequeueInputBuffer(5000)
                    if (input >= 0) {
                        val size = extractor.readSampleData(decoder.getInputBuffer(input)!!, 0)
                        if (size < 0) decoder.queueInputBuffer(input, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        else {
                            decoder.queueInputBuffer(input, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                    val output = decoder.dequeueOutputBuffer(info, 5000)
                    if (output >= 0) {
                        // Ilkinji iki bölek köplenç ümsüm bolýar
                        if (frames >= 2) {
                            val data = decoder.getOutputBuffer(output)!!
                                .order(ByteOrder.nativeOrder()).asShortBuffer()
                            while (data.hasRemaining()) {
                                val v = data.get() / 32768.0
                                sum += v * v
                                count++
                            }
                        }
                        decoder.releaseOutputBuffer(output, false)
                        frames++
                    }
                }
                if (count > 0) levels[i] = kotlin.math.sqrt(sum / count).toFloat()
            }
            val top = levels.max().coerceAtLeast(0.001f)
            levels.map { it / top }.also { waves.put(item.mediaId, it) }
        } finally {
            codec?.release()
            extractor.release()
        }
    }.getOrNull()
}
