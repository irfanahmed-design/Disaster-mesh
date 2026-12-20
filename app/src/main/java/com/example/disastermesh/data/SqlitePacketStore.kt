package com.example.disastermesh.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.disastermesh.model.AiLanguage
import com.example.disastermesh.model.DeliveryStatus
import com.example.disastermesh.model.PendingAiRequest
import com.example.disastermesh.model.TriageLevel
import com.example.disastermesh.protocol.MeshWirePacket
import java.nio.ByteBuffer

data class StoredMeshPacket(
    val packet: MeshWirePacket,
    val rawBytes: ByteArray,
    val isMine: Boolean,
    val receivedAtMs: Long,
    val deliveryStatus: DeliveryStatus = DeliveryStatus.QUEUED,
    val ackCount: Int = 0
)

/**
 * Persistent SQLite store for Disaster Mesh packets with deduplication, ACK tracking,
 * urgent-first eviction, and offline pending AI request queue.
 */
class SqlitePacketStore(context: Context) {

    private class Helper(ctx: Context) :
        SQLiteOpenHelper(ctx, "disaster_mesh.db", null, 2) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE packets (
                    msg_id INTEGER PRIMARY KEY,
                    triage INTEGER NOT NULL,
                    timestamp_ms INTEGER NOT NULL,
                    received_at_ms INTEGER NOT NULL,
                    is_mine INTEGER NOT NULL,
                    raw_bytes BLOB NOT NULL,
                    delivery_status TEXT NOT NULL DEFAULT 'QUEUED',
                    ack_count INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
            createPendingAiTable(db)
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            if (oldVersion < 2) {
                runCatching {
                    db.execSQL("ALTER TABLE packets ADD COLUMN delivery_status TEXT NOT NULL DEFAULT 'QUEUED'")
                }
                runCatching {
                    db.execSQL("ALTER TABLE packets ADD COLUMN ack_count INTEGER NOT NULL DEFAULT 0")
                }
                createPendingAiTable(db)
            }
        }

        private fun createPendingAiTable(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS pending_ai_requests (
                    id TEXT PRIMARY KEY,
                    query TEXT NOT NULL,
                    language_code TEXT NOT NULL,
                    created_at_ms INTEGER NOT NULL,
                    synced INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
        }
    }

    private val helper = Helper(context.applicationContext)

    @Synchronized
    fun contains(messageId: Long): Boolean {
        val db = helper.readableDatabase
        db.rawQuery("SELECT 1 FROM packets WHERE msg_id = ? LIMIT 1", arrayOf(messageId.toString())).use { c ->
            return c.moveToFirst()
        }
    }

    @Synchronized
    fun insert(packet: MeshWirePacket, rawBytes: ByteArray, isMine: Boolean, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (contains(packet.messageId)) return false
        val db = helper.writableDatabase
        val values = ContentValues().apply {
            put("msg_id", packet.messageId)
            put("triage", packet.triage.priority)
            put("timestamp_ms", packet.timestampMs)
            put("received_at_ms", nowMs)
            put("is_mine", if (isMine) 1 else 0)
            put("raw_bytes", rawBytes)
            put("delivery_status", if (isMine) DeliveryStatus.QUEUED.name else DeliveryStatus.RELAYED.name)
            put("ack_count", 0)
        }
        db.insertWithOnConflict("packets", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        packet.ackedMessageIdOrNull()?.let { ackedId ->
            recordAck(ackedId)
        }
        evictIfOverCapacity(db)
        return true
    }

    @Synchronized
    fun recordAck(ackedMessageId: Long) {
        val db = helper.writableDatabase
        db.execSQL(
            "UPDATE packets SET ack_count = ack_count + 1, delivery_status = ? WHERE msg_id = ?",
            arrayOf(DeliveryStatus.ACKED.name, ackedMessageId.toString())
        )
    }

    @Synchronized
    fun updateDeliveryStatus(messageId: Long, status: DeliveryStatus) {
        val db = helper.writableDatabase
        db.execSQL(
            "UPDATE packets SET delivery_status = ? WHERE msg_id = ? AND delivery_status != ?",
            arrayOf(status.name, messageId.toString(), DeliveryStatus.ACKED.name)
        )
    }

    @Synchronized
    fun loadAll(): List<StoredMeshPacket> {
        val db = helper.readableDatabase
        val out = mutableListOf<StoredMeshPacket>()
        db.rawQuery(
            "SELECT raw_bytes, is_mine, received_at_ms, delivery_status, ack_count FROM packets ORDER BY triage DESC, timestamp_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val raw = c.getBlob(0)
                val isMine = c.getInt(1) == 1
                val receivedAt = c.getLong(2)
                val statusStr = c.getString(3)
                val ackCount = c.getInt(4)
                val status = runCatching { DeliveryStatus.valueOf(statusStr) }.getOrDefault(DeliveryStatus.QUEUED)
                val decoded = MeshWirePacket.decodeOrNull(raw) ?: continue
                if (decoded.isAckPacket) continue
                out.add(StoredMeshPacket(decoded, raw, isMine, receivedAt, status, ackCount))
            }
        }
        return out
    }

    @Synchronized
    fun queuePendingAiRequest(id: String, query: String, language: AiLanguage) {
        val db = helper.writableDatabase
        val cv = ContentValues().apply {
            put("id", id)
            put("query", query)
            put("language_code", language.code)
            put("created_at_ms", System.currentTimeMillis())
            put("synced", 0)
        }
        db.insertWithOnConflict("pending_ai_requests", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
    }

    @Synchronized
    fun loadPendingAiRequests(): List<PendingAiRequest> {
        val db = helper.readableDatabase
        val out = mutableListOf<PendingAiRequest>()
        db.rawQuery(
            "SELECT id, query, language_code, created_at_ms, synced FROM pending_ai_requests ORDER BY created_at_ms DESC LIMIT 50",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val langCode = c.getString(2)
                val lang = AiLanguage.entries.firstOrNull { it.code == langCode } ?: AiLanguage.ENGLISH
                out.add(
                    PendingAiRequest(
                        id = c.getString(0),
                        query = c.getString(1),
                        language = lang,
                        createdAtMs = c.getLong(3),
                        synced = c.getInt(4) == 1
                    )
                )
            }
        }
        return out
    }

    @Synchronized
    fun markPendingAiSynced(id: String) {
        helper.writableDatabase.execSQL(
            "UPDATE pending_ai_requests SET synced = 1 WHERE id = ?",
            arrayOf(id)
        )
    }

    @Synchronized
    fun clearAll() {
        helper.writableDatabase.delete("packets", null, null)
    }

    /**
     * Encodes up to 50 held message IDs as [count(1B) | 8-byte IDs] for GATT INVENTORY reads.
     */
    @Synchronized
    fun encodeInventoryBytes(limit: Int = 50): ByteArray {
        val ids = loadAll()
            .filter { it.packet.ttl > 0 }
            .take(limit)
            .map { it.packet.messageId }
        val buf = ByteBuffer.allocate(1 + ids.size * 8)
        buf.put(ids.size.toByte())
        ids.forEach { buf.putLong(it) }
        return buf.array()
    }

    /**
     * Returns packets not listed in the remote peer's inventory, highest triage first.
     */
    @Synchronized
    fun packetsMissingFrom(remoteInventoryBytes: ByteArray): List<StoredMeshPacket> {
        val remoteIds = decodeInventoryIds(remoteInventoryBytes)
        val now = System.currentTimeMillis()
        return loadAll().filter { stored ->
            val p = stored.packet
            val notExpired = (now - p.timestampMs) <= MeshWirePacket.relayHorizonMs(p.triage)
            p.ttl > 0 && notExpired && !remoteIds.contains(p.messageId)
        }
    }

    private fun decodeInventoryIds(bytes: ByteArray): Set<Long> {
        if (bytes.isEmpty()) return emptySet()
        val count = (bytes[0].toInt() and 0xFF).coerceAtMost((bytes.size - 1) / 8)
        val buf = ByteBuffer.wrap(bytes, 1, count * 8)
        return buildSet {
            repeat(count) { add(buf.long) }
        }
    }

    private fun evictIfOverCapacity(db: SQLiteDatabase, maxRows: Int = 500) {
        db.rawQuery("SELECT COUNT(*) FROM packets", null).use { c ->
            if (!c.moveToFirst()) return
            val count = c.getInt(0)
            if (count <= maxRows) return
            val toDelete = count - maxRows
            db.execSQL(
                """
                DELETE FROM packets WHERE msg_id IN (
                    SELECT msg_id FROM packets ORDER BY triage ASC, timestamp_ms ASC LIMIT $toDelete
                )
                """.trimIndent()
            )
        }
    }
}
