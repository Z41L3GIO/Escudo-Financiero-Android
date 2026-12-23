package com.example.data.vault

import android.content.Context
import android.util.Base64
import com.example.data.model.ComplaintDraft
import com.example.data.model.VaultMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
private data class EncryptedVaultRecord(
    val id: String,
    val label: String,
    val kind: String,
    val createdAt: Long,
    val expiresAt: Long,
    val salt: String,
    val iv: String,
    val ciphertext: String
)

class EncryptedLocalVault(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val vaultDir: File
        get() = File(context.filesDir, "vault").apply { if (!exists()) mkdirs() }

    private val ttlMs: Long = 7L * 24L * 60L * 60L * 1000L

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 120_000, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    suspend fun saveDraft(id: String, label: String, passphrase: String, draft: ComplaintDraft): VaultMetadata =
        withContext(Dispatchers.IO) {
            require(passphrase.length >= 4) { "Define un PIN o frase de cifrado de al menos 4 caracteres." }

            val random = SecureRandom()
            val salt = ByteArray(16).also { random.nextBytes(it) }
            val iv = ByteArray(12).also { random.nextBytes(it) }
            val key = deriveKey(passphrase, salt)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            val plaintext = json.encodeToString(draft).toByteArray(Charsets.UTF_8)
            val encrypted = cipher.doFinal(plaintext)

            val now = System.currentTimeMillis()
            val safeId = id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val record = EncryptedVaultRecord(
                id = safeId,
                label = label.ifBlank { "Expediente $safeId" }.take(80),
                kind = "queja",
                createdAt = now,
                expiresAt = now + ttlMs,
                salt = Base64.encodeToString(salt, Base64.NO_WRAP),
                iv = Base64.encodeToString(iv, Base64.NO_WRAP),
                ciphertext = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            )
            File(vaultDir, "$safeId.enc.json").writeText(json.encodeToString(record), Charsets.UTF_8)
            VaultMetadata(record.id, record.label, record.kind, record.createdAt, record.expiresAt)
        }

    suspend fun loadDraft(id: String, passphrase: String): ComplaintDraft = withContext(Dispatchers.IO) {
        purgeExpired()
        val file = File(vaultDir, "$id.enc.json")
        if (!file.exists()) {
            throw IllegalStateException("Expediente no encontrado o expirado (vigencia máxima 7 días).")
        }
        val record = json.decodeFromString<EncryptedVaultRecord>(file.readText(Charsets.UTF_8))
        val salt = Base64.decode(record.salt, Base64.NO_WRAP)
        val iv = Base64.decode(record.iv, Base64.NO_WRAP)
        val ciphertext = Base64.decode(record.ciphertext, Base64.NO_WRAP)
        val key = deriveKey(passphrase, salt)
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            val decrypted = cipher.doFinal(ciphertext)
            json.decodeFromString<ComplaintDraft>(String(decrypted, Charsets.UTF_8))
        } catch (_: Exception) {
            throw IllegalArgumentException("PIN o frase incorrecta para descifrar el expediente.")
        }
    }

    suspend fun listMetadata(): List<VaultMetadata> = withContext(Dispatchers.IO) {
        purgeExpired()
        vaultDir.listFiles { f -> f.name.endsWith(".enc.json") }
            ?.mapNotNull { f ->
                runCatching {
                    val rec = json.decodeFromString<EncryptedVaultRecord>(f.readText(Charsets.UTF_8))
                    VaultMetadata(rec.id, rec.label, rec.kind, rec.createdAt, rec.expiresAt)
                }.getOrNull()
            }
            ?.sortedByDescending { it.createdAt }
            ?: emptyList()
    }

    suspend fun deleteRecord(id: String) = withContext(Dispatchers.IO) {
        File(vaultDir, "$id.enc.json").delete()
    }

    suspend fun purgeExpired() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        vaultDir.listFiles { f -> f.name.endsWith(".enc.json") }?.forEach { file ->
            val expired = runCatching {
                val rec = json.decodeFromString<EncryptedVaultRecord>(file.readText(Charsets.UTF_8))
                rec.expiresAt < now
            }.getOrDefault(false)
            if (expired) file.delete()
        }
    }

    suspend fun wipeAll() = withContext(Dispatchers.IO) {
        vaultDir.listFiles()?.forEach { it.delete() }
        File(context.cacheDir, "pdfs").listFiles()?.forEach { it.delete() }
    }
}
