package com.example.disastermesh.protocol

import com.example.disastermesh.model.TriageLevel
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Compact binary wire packet encoder/decoder + GATT chunk fragmenter/reassembler.
 */
data class MeshWirePacket(
    val version: Int = VERSION,
    val triage: TriageLevel,
    val isEncrypted: Boolean,
    val ttl: Int,
    val hop: Int,
    val messageId: Long,
    val timestampMs: Long,
    val senderId: ByteArray,
    val latitude: Double?,
    val longitude: Double?,
    val payloadBytes: ByteArray,
    val isAckPacket: Boolean = false,
    val isGroupPacket: Boolean = false
) {
    val senderFingerprint: String
        get() {
            val hash = MessageDigest.getInstance("SHA-256").digest(senderId)
            return hash.take(4).joinToString("") { "%02X".format(it) }.chunked(4).joinToString("·")
        }

    val coordinatesText: String?
        get() = if (latitude != null && longitude != null) {
            String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
        } else {
            null
        }

    fun toBytes(): ByteArray {
        val hasLoc = latitude != null && longitude != null
        val flags = (if (isEncrypted) FLAG_ENCRYPTED else 0) or
            (if (hasLoc) FLAG_LOCATION else 0) or
            (if (isAckPacket) FLAG_ACK else 0) or
            (if (isGroupPacket) FLAG_GROUP else 0)
        val bodySize = 1 + 1 + 1 + 1 + 1 + 8 + 8 + 8 + (if (hasLoc) 8 else 0) + 2 + payloadBytes.size
        val buf = ByteBuffer.allocate(bodySize + TAG_SIZE).order(ByteOrder.BIG_ENDIAN)

        buf.put(version.toByte())
        buf.put(triageToByte(triage))
        buf.put(flags.toByte())
        buf.put(ttl.coerceIn(0, 15).toByte())
        buf.put(hop.coerceIn(0, 64).toByte())
        buf.putLong(messageId)
        buf.putLong(timestampMs)
        buf.put(senderId.copyOf(8))
        if (hasLoc) {
            buf.putInt((latitude!! * 1e7).roundToInt())
            buf.putInt((longitude!! * 1e7).roundToInt())
        }
        buf.putShort(payloadBytes.size.toShort())
        buf.put(payloadBytes)

        val tag = computeIntegrityTag(
            version = version,
            triageByte = triageToByte(triage),
            flags = flags,
            messageId = messageId,
            timestampMs = timestampMs,
            senderId = senderId.copyOf(8),
            lat = latitude,
            lon = longitude,
            payload = payloadBytes
        )
        buf.put(tag)
        return buf.array()
    }

    fun relayedCopy(): MeshWirePacket? {
        if (ttl <= 1) return null
        return copy(ttl = ttl - 1, hop = hop + 1)
    }

    fun ackedMessageIdOrNull(): Long? {
        if (!isAckPacket || payloadBytes.size < 8) return null
        return ByteBuffer.wrap(payloadBytes, 0, 8).order(ByteOrder.BIG_ENDIAN).long
    }

    companion object {
        const val VERSION = 1
        private const val FLAG_ENCRYPTED = 1
        private const val FLAG_LOCATION = 2
        private const val FLAG_ACK = 4
        private const val FLAG_GROUP = 8
        private const val TAG_SIZE = 16
        private const val MAX_PACKET_BYTES = 512

        fun createAck(ackedMessageId: Long, senderId: ByteArray): MeshWirePacket {
            val payload = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putLong(ackedMessageId).array()
            return MeshWirePacket(
                triage = TriageLevel.SAFE,
                isEncrypted = false,
                ttl = 4,
                hop = 0,
                messageId = newMessageId(),
                timestampMs = System.currentTimeMillis(),
                senderId = senderId,
                latitude = null,
                longitude = null,
                payloadBytes = payload,
                isAckPacket = true
            )
        }

        fun defaultTtlFor(triage: TriageLevel): Int = when (triage) {
            TriageLevel.CRITICAL_SOS -> 7
            TriageLevel.HIGH_MEDICAL -> 6
            TriageLevel.SUPPLIES -> 4
            TriageLevel.SAFE -> 3
        }

        fun relayHorizonMs(triage: TriageLevel): Long = when (triage) {
            TriageLevel.CRITICAL_SOS, TriageLevel.HIGH_MEDICAL -> 72L * 3_600_000L
            TriageLevel.SUPPLIES -> 48L * 3_600_000L
            TriageLevel.SAFE -> 24L * 3_600_000L
        }

        fun newMessageId(): Long = SecureRandom().nextLong()

        fun decodeOrNull(raw: ByteArray): MeshWirePacket? {
            if (raw.size < 31 + TAG_SIZE || raw.size > MAX_PACKET_BYTES) return null
            return runCatching {
                val buf = ByteBuffer.wrap(raw).order(ByteOrder.BIG_ENDIAN)
                val version = buf.get().toInt() and 0xFF
                if (version != VERSION) return null
                val triageByte = buf.get()
                val triage = byteToTriage(triageByte)
                val flags = buf.get().toInt() and 0xFF
                val ttl = buf.get().toInt() and 0xFF
                val hop = buf.get().toInt() and 0xFF
                val msgId = buf.long
                val ts = buf.long
                val sender = ByteArray(8).also { buf.get(it) }

                val hasLoc = (flags and FLAG_LOCATION) != 0
                val lat = if (hasLoc) buf.int / 1e7 else null
                val lon = if (hasLoc) buf.int / 1e7 else null

                val payloadLen = buf.short.toInt() and 0xFFFF
                if (buf.remaining() != payloadLen + TAG_SIZE) return null
                val payload = ByteArray(payloadLen).also { buf.get(it) }
                val actualTag = ByteArray(TAG_SIZE).also { buf.get(it) }

                val expectedTag = computeIntegrityTag(
                    version = version,
                    triageByte = triageByte,
                    flags = flags,
                    messageId = msgId,
                    timestampMs = ts,
                    senderId = sender,
                    lat = lat,
                    lon = lon,
                    payload = payload
                )
                if (!actualTag.contentEquals(expectedTag)) return null

                MeshWirePacket(
                    version = version,
                    triage = triage,
                    isEncrypted = (flags and FLAG_ENCRYPTED) != 0,
                    ttl = ttl,
                    hop = hop,
                    messageId = msgId,
                    timestampMs = ts,
                    senderId = sender,
                    latitude = lat,
                    longitude = lon,
                    payloadBytes = payload,
                    isAckPacket = (flags and FLAG_ACK) != 0,
                    isGroupPacket = (flags and FLAG_GROUP) != 0
                )
            }.getOrNull()
        }

        private fun triageToByte(triage: TriageLevel): Byte = when (triage) {
            TriageLevel.CRITICAL_SOS -> 1
            TriageLevel.HIGH_MEDICAL -> 2
            TriageLevel.SUPPLIES -> 3
            TriageLevel.SAFE -> 4
        }

        private fun byteToTriage(b: Byte): TriageLevel = when (b.toInt()) {
            1 -> TriageLevel.CRITICAL_SOS
            2 -> TriageLevel.HIGH_MEDICAL
            3 -> TriageLevel.SUPPLIES
            else -> TriageLevel.SAFE
        }

        private fun computeIntegrityTag(
            version: Int,
            triageByte: Byte,
            flags: Int,
            messageId: Long,
            timestampMs: Long,
            senderId: ByteArray,
            lat: Double?,
            lon: Double?,
            payload: ByteArray
        ): ByteArray {
            val md = MessageDigest.getInstance("SHA-256")
            md.update(version.toByte())
            md.update(triageByte)
            md.update(flags.toByte())
            val numBuf = ByteBuffer.allocate(24).order(ByteOrder.BIG_ENDIAN)
            numBuf.putLong(messageId)
            numBuf.putLong(timestampMs)
            if (lat != null && lon != null) {
                numBuf.putInt((lat * 1e7).roundToInt())
                numBuf.putInt((lon * 1e7).roundToInt())
            }
            md.update(numBuf.array(), 0, if (lat != null && lon != null) 24 else 16)
            md.update(senderId)
            md.update(payload)
            return md.digest().copyOfRange(0, TAG_SIZE)
        }
    }
}

/**
 * Splits a wire packet into MTU-sized GATT write chunks [tag(4B) | index(1B) | count(1B) | data].
 */
object PacketFragmenter {
    fun fragment(packetBytes: ByteArray, mtu: Int): List<ByteArray> {
        val maxPayload = (mtu - 9).coerceIn(14, 240)
        val totalChunks = ((packetBytes.size + maxPayload - 1) / maxPayload).coerceAtLeast(1)
        val tag = ByteBuffer.allocate(4).putInt(packetBytes.contentHashCode()).array()

        return (0 until totalChunks).map { idx ->
            val start = idx * maxPayload
            val end = (start + maxPayload).coerceAtMost(packetBytes.size)
            val slice = packetBytes.copyOfRange(start, end)
            ByteArray(6 + slice.size).apply {
                System.arraycopy(tag, 0, this, 0, 4)
                this[4] = idx.toByte()
                this[5] = totalChunks.toByte()
                System.arraycopy(slice, 0, this, 6, slice.size)
            }
        }
    }
}

/**
 * Reassembles incoming GATT write chunks per peer address into complete wire packets.
 */
class PacketReassembler {
    private data class Partial(
        val tag: Int,
        val count: Int,
        val chunks: MutableMap<Int, ByteArray> = mutableMapOf(),
        val createdAtMs: Long = System.currentTimeMillis()
    )

    private val partials = mutableMapOf<String, Partial>()

    @Synchronized
    fun onChunk(peerKey: String, chunk: ByteArray): ByteArray? {
        if (chunk.size < 7) return null
        val tag = ByteBuffer.wrap(chunk, 0, 4).int
        val index = chunk[4].toInt() and 0xFF
        val count = chunk[5].toInt() and 0xFF
        if (count <= 0 || index >= count || count > 32) return null

        val data = chunk.copyOfRange(6, chunk.size)
        val key = "$peerKey:$tag"
        val partial = partials.getOrPut(key) { Partial(tag, count) }
        partial.chunks[index] = data

        if (partial.chunks.size == count) {
            partials.remove(key)
            val totalSize = (0 until count).sumOf { partial.chunks[it]?.size ?: 0 }
            val out = ByteArray(totalSize)
            var offset = 0
            for (i in 0 until count) {
                val part = partial.chunks[i] ?: return null
                System.arraycopy(part, 0, out, offset, part.size)
                offset += part.size
            }
            return out
        }

        // Prune stale partials older than 30s
        val now = System.currentTimeMillis()
        partials.entries.removeAll { now - it.value.createdAtMs > 30_000L }
        return null
    }
}
