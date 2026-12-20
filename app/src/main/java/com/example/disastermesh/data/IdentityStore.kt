package com.example.disastermesh.data

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Persists a stable 8-byte node ID and readable fingerprint for this device.
 */
class IdentityStore(context: Context) {
    private val prefs = context.getSharedPreferences("disaster_mesh_identity", Context.MODE_PRIVATE)

    val nodeIdBytes: ByteArray by lazy { loadOrCreateNodeId() }

    val fingerprint: String by lazy {
        val hash = MessageDigest.getInstance("SHA-256").digest(nodeIdBytes)
        val hex = hash.take(8).joinToString("") { "%02X".format(it) }
        hex.chunked(4).joinToString("·")
    }

    val shortId: String by lazy { fingerprint.take(9) }

    private fun loadOrCreateNodeId(): ByteArray {
        val saved = prefs.getString("node_id_hex", null)
        if (saved != null && saved.length == 16) {
            return ByteArray(8) { i ->
                saved.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        }
        val fresh = ByteArray(8).also { SecureRandom().nextBytes(it) }
        prefs.edit().putString("node_id_hex", fresh.joinToString("") { "%02x".format(it) }).apply()
        return fresh
    }
}
