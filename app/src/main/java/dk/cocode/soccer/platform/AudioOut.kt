package dk.cocode.soccer.platform

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.Process
import android.util.Log
import dk.cocode.soccer.core.audio.CHANNELS
import dk.cocode.soccer.core.audio.Mixer
import dk.cocode.soccer.core.audio.SAMPLE_RATE
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kotlin.math.max

private const val TAG = "AudioOut"
private const val CHUNK_FRAMES = SAMPLE_RATE / 100 // 10 ms
private const val BYTES_PER_FRAME = CHANNELS * Short.SIZE_BYTES
private const val JOIN_MS = 500L
private const val FIRST_CHUNKS = 4 // what the track holds at first
private const val MOST_CHUNKS = 30 // and may grow to, or to its minimum if that is more

// The audio thread's loop: render the next buffer of the mix, write it, again, until keepGoing says stop or a write fails
// (the track is dead). write returns what AudioTrack.write returns: the count written, or a negative error.
internal fun pumpAudio(mixer: Mixer, buffer: ShortArray, keepGoing: () -> Boolean, write: (ShortArray) -> Int) {
    while (keepGoing()) {
        mixer.render(buffer, buffer.size / CHANNELS)
        if (write(buffer) < 0) return
    }
}

// How many frames a track holds. It is one buffer more each time the track ran dry, which is heard as a click: a phone that is quick
// enough keeps the short wait, and another gets the longer one it needs after a click or two, for the tracks after this one too.
private class Cushion {
    private var frames = FIRST_CHUNKS * CHUNK_FRAMES
    private var dry = 0 // how often this track ran dry

    fun begin(track: AudioTrack) {
        dry = 0
        track.bufferSizeInFrames = frames
    }

    fun check(track: AudioTrack) {
        val now = track.underrunCount
        if (now <= dry) return
        dry = now
        track.bufferSizeInFrames += CHUNK_FRAMES
        frames = track.bufferSizeInFrames
        Log.i(TAG, "ran dry, $now in all: the track now holds $frames frames")
    }
}

// Plays the mixer through one AudioTrack (48000 Hz, stereo, 16 bits) fed by its own daemon thread. The mixer must be
// rendered for as long as the game can play sounds, since a sound played while nothing renders piles up in its pending
// list: so start() before the first sound and stop() only when none will come. What the track holds is how late a sound is
// heard (the tester, #148): it starts with 40 ms, less than the minimum a phone gives, and holds 10 ms more each time it runs dry
// (Cushion). On a Galaxy A52s a sound is then heard after 61 ms, where 44100 Hz and the minimum took 169.
// The thread owns its track: stop() only tells it to end, and it stops and releases the track itself within a buffer or two, so
// stop() never waits for the audio hardware. The mixer is rendered by one thread at a time:
// a start() right after a stop() waits for the old thread to end first (500 ms at most, so start() may block that
// long). If the track dies the thread ends the same way
// and the output stays silent until stop() and start() open a new one. A phone that will not open or play the track
// leaves the adapter stopped (logged); a later start() tries again.
class AudioOut(private val mixer: Mixer) : Audio {
    // The running thread's own flag, so a thread slow to end can never be revived by the next start().
    private var live: AtomicBoolean? = null

    // The latest thread, which may still be ending after stop().
    private var audioThread: Thread? = null
    private val cushion = Cushion() // of the one thread at a time

    @Synchronized
    override fun start() {
        if (live != null) return
        audioThread?.let {
            it.join(JOIN_MS)
            if (it.isAlive) {
                Log.w(TAG, "The last audio thread has not ended: not starting")
                return
            }
        }
        val minBytes = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT)
        val chunkBytes = CHUNK_FRAMES * BYTES_PER_FRAME
        val track = openTrack(bufferBytes = max(minBytes, MOST_CHUNKS * chunkBytes)) ?: return
        cushion.begin(track)
        val flag = AtomicBoolean(true)
        audioThread = thread(isDaemon = true, name = "audio-out") {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            try {
                pumpAudio(mixer, ShortArray(CHANNELS * CHUNK_FRAMES), flag::get) { track.write(it, 0, it.size).also { cushion.check(track) } }
            } finally {
                track.stop()
                track.release()
            }
        }
        live = flag
    }

    @Synchronized
    override fun stop() {
        live?.set(false)
        live = null
    }

    // A track that is playing, or null (logged). build() throws when the track comes up uninitialised, which leaves
    // nothing to release; play() throws when the track is not in a state to play.
    private fun openTrack(bufferBytes: Int): AudioTrack? {
        val track = try {
            newTrack(bufferBytes)
        } catch (e: UnsupportedOperationException) {
            return failed(e)
        }
        try {
            track.play()
        } catch (e: IllegalStateException) {
            track.release()
            return failed(e)
        }
        return track
    }

    private fun failed(e: Exception): AudioTrack? {
        Log.w(TAG, "The audio output cannot be opened: the game stays silent", e)
        return null
    }

    private fun newTrack(bufferBytes: Int): AudioTrack = AudioTrack.Builder()
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .setAudioFormat(
            AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                .build(),
        )
        .setBufferSizeInBytes(bufferBytes)
        .setTransferMode(AudioTrack.MODE_STREAM)
        .also { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) it.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY) }
        .build()
}
