package at.clavierhaus.claviertuner.app

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import at.clavierhaus.claviertuner.audio.AudioSource
import at.clavierhaus.claviertuner.ui.ReadOnlyRow
import at.clavierhaus.claviertuner.ui.SettingsPage
import at.clavierhaus.claviertuner.ui.SettingsSection
import at.clavierhaus.claviertuner.ui.SwitchRow
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * The sound for a product video (Peter, 20 Dec 2026, 21:54: "I briefly need a record button, at best under settings -->
 * tuner, first entry, toggle default off, if toggled on audio recording starts. I can then use screen recorder and
 * synchronize it with this audio"). It reads nothing of the string and changes nothing the engine reads: it stands
 * between the microphone and the engine, copies each buffer the engine is handed into a file, and hands the same buffer
 * on, untouched. Android's debug build only (MainActivity), an internal tool like the probe and the red button that
 * left the open source app on 5 Oct 2026: never in a released build, never in Help, its words English only.
 *
 * The file is 16-bit mono WAV at the engine's rate, 48 kHz (the law of 7 Nov 2026), nothing processed. The app listens on
 * the tuning screen only, so where it does not (the settings, the home screen) the file holds silence for as long as
 * the clock ran: its length is the time from the switch on to the switch off, and the moment the switch flips on in
 * the screen recording is the file's first sample. A finished recording goes to Recordings › Clavier Tuner (Music ›
 * Clavier Tuner before Android 12), where the phone's Files app and a USB cable find it.
 */
class VideoRecorder(private val context: Context, private val inner: AudioSource) : AudioSource {

    override val sampleRateHz: Int get() = inner.sampleRateHz

    /** The switch: on while a file is being written. */
    var recording by mutableStateOf(false)
        private set

    /** What became of the last recording, shown under the switch. */
    var last by mutableStateOf<String?>(null)
        private set

    private val lock = Any()
    private var out: RandomAccessFile? = null
    private var path: File? = null
    private var startNanos = 0L
    private var started = Date()
    /** Samples in the file. */
    private var written = 0L
    /** Samples since the header last said how long the file is. */
    private var sinceHeader = 0L
    private var bytes = ByteArray(0)

    // --- AudioSource: the engine's microphone, passed through ---

    override fun start(bufferSize: Int, onBuffer: (FloatArray) -> Unit) {
        inner.start(bufferSize) { chunk ->
            write(chunk)
            onBuffer(chunk)
        }
    }

    override fun stop() = inner.stop()

    // --- the switch ---

    /** Settings › Tuning, first page: the switch, and the last recording under it. */
    val page = SettingsPage("Recording", left = {
        SettingsSection("Recording", info = INFO)
        SwitchRow("Record audio", recording) { on -> if (on) begin() else end() }
        last?.let { ReadOnlyRow("Last recording", it) }
    })

    fun begin() {
        synchronized(lock) {
            if (out != null) return
            started = Date()
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
            val f = File(dir, "video-" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(started) + ".wav")
            val raf = RandomAccessFile(f, "rw")
            raf.setLength(0)
            raf.write(header(0))
            out = raf
            path = f
            written = 0
            sinceHeader = 0
            startNanos = SystemClock.elapsedRealtimeNanos()
        }
        recording = true
    }

    fun end() {
        var finished: File? = null
        var seconds = 0L
        synchronized(lock) {
            val raf = out ?: return
            // the silence up to now, so the file ends where the switch went off
            padTo(dueSamples())
            raf.seek(0)
            raf.write(header(written * 2))
            raf.close()
            out = null
            finished = path
            seconds = written / sampleRateHz
        }
        recording = false
        val f = finished ?: return
        val stamp = SimpleDateFormat("HH:mm", Locale.ROOT).format(started)
        val length = "%d:%02d".format(Locale.ROOT, seconds / 60, seconds % 60)
        Thread {
            val saved = runCatching { publish(f) }.getOrDefault(false)
            if (saved) f.delete()
            val said = if (saved) "$stamp, $length, in Recordings" else "$stamp, $length, kept in the app's folder"
            Handler(Looper.getMainLooper()).post { last = said }
        }.start()
    }

    // --- the file ---

    /** Where the file stands by the clock: samples since the switch went on. */
    private fun dueSamples(): Long =
        (SystemClock.elapsedRealtimeNanos() - startNanos) * sampleRateHz / 1_000_000_000L

    /** Silence up to [due] samples, when the app has not listened for more than a quarter of a second. */
    private fun padTo(due: Long) {
        val raf = out ?: return
        val gap = due - written
        if (gap <= sampleRateHz / 4) return
        val zeros = ByteArray(8192)
        var left = gap * 2
        while (left > 0) {
            val n = minOf(left, zeros.size.toLong()).toInt()
            raf.write(zeros, 0, n)
            left -= n
        }
        written += gap
        sinceHeader += gap
    }

    private fun write(chunk: FloatArray) {
        synchronized(lock) {
            val raf = out ?: return
            // the chunk arrives as its last sample is heard: where its first sample belongs by the clock
            padTo(dueSamples() - chunk.size)
            val n = chunk.size
            if (bytes.size < n * 2) bytes = ByteArray(n * 2)
            for (i in 0 until n) {
                val v = (chunk[i] * 32767f).roundToInt().coerceIn(-32768, 32767)
                bytes[2 * i] = (v and 0xff).toByte()
                bytes[2 * i + 1] = ((v shr 8) and 0xff).toByte()
            }
            raf.write(bytes, 0, n * 2)
            written += n
            sinceHeader += n
            // the header says the length about once a second, so a file cut off by the app's end still opens
            if (sinceHeader >= sampleRateHz) {
                raf.seek(0)
                raf.write(header(written * 2))
                raf.seek(44 + written * 2)
                sinceHeader = 0
            }
        }
    }

    /** The 44 bytes of a PCM WAV header: mono, 16 bit, at the engine's rate, [dataBytes] of samples. */
    private fun header(dataBytes: Long): ByteArray {
        val b = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray(Charsets.US_ASCII)).putInt((36 + dataBytes).toInt())
        b.put("WAVE".toByteArray(Charsets.US_ASCII))
        b.put("fmt ".toByteArray(Charsets.US_ASCII)).putInt(16)
        b.putShort(1.toShort()).putShort(1.toShort())
        b.putInt(sampleRateHz).putInt(sampleRateHz * 2)
        b.putShort(2.toShort()).putShort(16.toShort())
        b.put("data".toByteArray(Charsets.US_ASCII)).putInt(dataBytes.toInt())
        return b.array()
    }

    /** The finished file into the phone's Recordings (Music before Android 12), where Files and a USB cable find it. */
    private fun publish(f: File): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val folder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Environment.DIRECTORY_RECORDINGS else Environment.DIRECTORY_MUSIC) + "/Clavier Tuner"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, f.name)
            put(MediaStore.MediaColumns.MIME_TYPE, "audio/x-wav")
            put(MediaStore.MediaColumns.RELATIVE_PATH, folder)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values) ?: return false
        val copied = resolver.openOutputStream(uri)?.use { sink -> f.inputStream().use { it.copyTo(sink) }; true } ?: false
        if (!copied) {
            resolver.delete(uri, null, null)
            return false
        }
        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return true
    }

    private companion object {
        const val INFO = "Records what the app hears, 48 kHz, 16 bit, unprocessed, for a screen recording. The file " +
            "starts when the switch goes on, so that moment in the screen recording is its first sample. The app listens " +
            "on the tuning screen only; elsewhere the file holds silence. Saved to Recordings › Clavier Tuner when the " +
            "switch goes off. Debug builds only."
    }
}
