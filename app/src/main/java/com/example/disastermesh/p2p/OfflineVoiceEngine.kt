package com.example.disastermesh.p2p

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/**
 * Real Android AudioRecord + AudioTrack PCM 16kHz mono engine for:
 * 1) Live UDP voice streaming (Direct Offline Voice Calling & Walkie-Talkie) over Wi-Fi Direct
 * 2) Local offline Voice Message recording & playback (store-and-forward)
 */
class OfflineVoiceEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var txJob: Job? = null
    private var rxJob: Job? = null
    private var recordMsgJob: Job? = null
    private var playbackJob: Job? = null
    private var udpSocket: DatagramSocket? = null

    @Volatile
    var isMuted: Boolean = false

    @Volatile
    private var recordingVoiceMsg = false
    private var recordedStream: ByteArrayOutputStream? = null
    private var recordStartMs: Long = 0L

    fun hasRecordPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun startLiveStream(targetAddress: InetAddress, transmitEnabled: Boolean, receiveEnabled: Boolean) {
        stopLiveStream()
        runCatching {
            val sock = DatagramSocket(WifiDirectTransport.AUDIO_UDP_PORT)
            udpSocket = sock

            if (receiveEnabled) {
                rxJob = scope.launch {
                    val minBuf = AudioTrack.getMinBufferSize(
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    ).coerceAtLeast(FRAME_BYTES * 2)

                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(SAMPLE_RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(minBuf)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build()

                    track.play()
                    val buf = ByteArray(FRAME_BYTES)
                    try {
                        while (isActive && !sock.isClosed) {
                            val packet = DatagramPacket(buf, buf.size)
                            sock.receive(packet)
                            track.write(packet.data, 0, packet.length)
                        }
                    } finally {
                        runCatching { track.stop() }
                        runCatching { track.release() }
                    }
                }
            }

            if (transmitEnabled && hasRecordPermission()) {
                txJob = scope.launch {
                    val minBuf = AudioRecord.getMinBufferSize(
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    ).coerceAtLeast(FRAME_BYTES * 2)

                    val recorder = AudioRecord(
                        MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        minBuf
                    )
                    if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                        recorder.release()
                        return@launch
                    }
                    recorder.startRecording()
                    val buf = ByteArray(FRAME_BYTES)
                    try {
                        while (isActive && !sock.isClosed) {
                            val read = recorder.read(buf, 0, buf.size)
                            if (read > 0 && !isMuted) {
                                val pkt = DatagramPacket(buf, read, targetAddress, WifiDirectTransport.AUDIO_UDP_PORT)
                                sock.send(pkt)
                            }
                        }
                    } finally {
                        runCatching { recorder.stop() }
                        runCatching { recorder.release() }
                    }
                }
            }
        }
    }

    fun stopLiveStream() {
        txJob?.cancel()
        rxJob?.cancel()
        txJob = null
        rxJob = null
        runCatching { udpSocket?.close() }
        udpSocket = null
    }

    @SuppressLint("MissingPermission")
    fun startRecordingVoiceMessage(): Boolean {
        if (!hasRecordPermission() || recordingVoiceMsg) return false
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(FRAME_BYTES * 2)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return false
        }

        val baos = ByteArrayOutputStream()
        recordedStream = baos
        recordingVoiceMsg = true
        recordStartMs = System.currentTimeMillis()
        recorder.startRecording()

        recordMsgJob = scope.launch {
            val buf = ByteArray(FRAME_BYTES)
            try {
                while (isActive && recordingVoiceMsg) {
                    val read = recorder.read(buf, 0, buf.size)
                    if (read > 0) baos.write(buf, 0, read)
                }
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
            }
        }
        return true
    }

    fun stopRecordingVoiceMessage(): Pair<File, Int>? {
        if (!recordingVoiceMsg) return null
        recordingVoiceMsg = false
        recordMsgJob?.cancel()
        recordMsgJob = null
        val bytes = recordedStream?.toByteArray() ?: return null
        recordedStream = null
        if (bytes.isEmpty()) return null
        val durationSec = ((System.currentTimeMillis() - recordStartMs) / 1000L).toInt().coerceAtLeast(1)
        val dir = File(context.filesDir, "voice_msgs").apply { mkdirs() }
        val file = File(dir, "vm_${System.currentTimeMillis()}.pcm")
        file.writeBytes(bytes)
        return file to durationSec
    }

    fun playVoiceMessage(file: File, onFinished: () -> Unit) {
        stopPlayback()
        if (!file.exists()) {
            onFinished()
            return
        }
        playbackJob = scope.launch {
            val pcm = file.readBytes()
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(FRAME_BYTES * 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            try {
                track.play()
                var offset = 0
                while (isActive && offset < pcm.size) {
                    val len = minOf(FRAME_BYTES, pcm.size - offset)
                    track.write(pcm, offset, len)
                    offset += len
                }
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
                onFinished()
            }
        }
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
    }

    fun release() {
        stopLiveStream()
        stopPlayback()
        recordingVoiceMsg = false
        recordMsgJob?.cancel()
    }

    companion object {
        private const val SAMPLE_RATE = 16_000
        private const val FRAME_BYTES = 1280
    }
}
