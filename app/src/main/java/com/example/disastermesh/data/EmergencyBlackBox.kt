package com.example.disastermesh.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.disastermesh.model.BlackBoxEvent
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Module 11 & 14: Encrypted local Emergency Black Box.
 * Persists SOS events, messages, voice metadata, connection drops, ACKs, and security audit logs
 * encrypted at rest using AES-256-GCM (AndroidKeyStore with device-bound fallback).
 */
class EmergencyBlackBox(context: Context) {

    private class Helper(ctx: Context) :
        SQLiteOpenHelper(ctx, "disaster_black_box.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE events (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    timestamp_ms INTEGER NOT NULL,
                    category TEXT NOT NULL,
                    summary_enc TEXT NOT NULL,
                    details_enc TEXT NOT NULL,
                    is_encrypted INTEGER NOT NULL,
                    synced INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    private val appContext = context.applicationContext
    private val helper = Helper(appContext)
    private val secretKey: SecretKey by lazy { loadOrCreateKey() }

    @Synchronized
    fun recordEvent(category: String, summary: String, details: String, synced: Boolean = false) {
        val db = helper.writableDatabase
        val encSummary = encryptText(summary)
        val encDetails = encryptText(details)
        val values = ContentValues().apply {
            put("timestamp_ms", System.currentTimeMillis())
            put("category", category)
            put("summary_enc", encSummary.first)
            put("details_enc", encDetails.first)
            put("is_encrypted", if (encSummary.second && encDetails.second) 1 else 0)
            put("synced", if (synced) 1 else 0)
        }
        db.insert("events", null, values)
        trimOldEvents(db)
    }

    @Synchronized
    fun loadEvents(limit: Int = 100): List<BlackBoxEvent> {
        val db = helper.readableDatabase
        val out = mutableListOf<BlackBoxEvent>()
        db.rawQuery(
            "SELECT id, timestamp_ms, category, summary_enc, details_enc, is_encrypted, synced FROM events ORDER BY timestamp_ms DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val encrypted = c.getInt(5) == 1
                val summary = if (encrypted) decryptText(c.getString(3)) else c.getString(3)
                val details = if (encrypted) decryptText(c.getString(4)) else c.getString(4)
                out.add(
                    BlackBoxEvent(
                        id = c.getLong(0),
                        timestampMs = c.getLong(1),
                        category = c.getString(2),
                        summary = summary,
                        details = details,
                        isEncrypted = encrypted,
                        synced = c.getInt(6) == 1
                    )
                )
            }
        }
        return out
    }

    @Synchronized
    fun clearAll() {
        helper.writableDatabase.delete("events", null, null)
    }

    private fun trimOldEvents(db: SQLiteDatabase, maxRows: Int = 500) {
        db.rawQuery("SELECT COUNT(*) FROM events", null).use { c ->
            if (!c.moveToFirst()) return
            val count = c.getInt(0)
            if (count <= maxRows) return
            val removeCount = count - maxRows
            db.execSQL(
                "DELETE FROM events WHERE id IN (SELECT id FROM events ORDER BY timestamp_ms ASC LIMIT $removeCount)"
            )
        }
    }

    private fun encryptText(plain: String): Pair<String, Boolean> = runCatching {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val packed = byteArrayOf(iv.size.toByte()) + iv + ct
        Base64.encodeToString(packed, Base64.NO_WRAP) to true
    }.getOrElse {
        plain to false
    }

    private fun decryptText(encoded: String): String = runCatching {
        val raw = Base64.decode(encoded, Base64.NO_WRAP)
        val ivLen = raw[0].toInt() and 0xFF
        val iv = raw.copyOfRange(1, 1 + ivLen)
        val ct = raw.copyOfRange(1 + ivLen, raw.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        String(cipher.doFinal(ct), Charsets.UTF_8)
    }.getOrElse { encoded }

    private fun loadOrCreateKey(): SecretKey {
        return runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing
            val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            gen.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            gen.generateKey()
        }.getOrElse {
            val prefs = appContext.getSharedPreferences("disaster_black_box_key", Context.MODE_PRIVATE)
            val saved = prefs.getString("fallback_seed", null)
            val seed = if (saved != null) {
                Base64.decode(saved, Base64.NO_WRAP)
            } else {
                ByteArray(32).also {
                    SecureRandom().nextBytes(it)
                    prefs.edit().putString("fallback_seed", Base64.encodeToString(it, Base64.NO_WRAP)).apply()
                }
            }
            val digest = MessageDigest.getInstance("SHA-256").digest(seed)
            SecretKeySpec(digest, "AES")
        }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "disaster_mesh_blackbox_aes256"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
