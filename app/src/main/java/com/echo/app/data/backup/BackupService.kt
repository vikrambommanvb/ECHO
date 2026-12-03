package com.echo.app.data.backup

import android.content.Context
import android.net.Uri
import com.echo.app.data.reminders.ReminderAlarmController
import com.echo.app.data.room.CategoryEntity
import com.echo.app.data.room.EchoDao
import com.echo.app.data.room.MemoryEntity
import com.echo.app.data.room.MemoryType
import com.echo.app.data.room.ReminderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

// BACKUP PLACEHOLDER: Cloud backup remains intentionally absent (privacy-first).
// Local encrypted export/import is implemented by LocalEncryptedBackupService.
interface BackupService {
    suspend fun exportEncryptedArchive(destinationUri: String): Result<Unit>
    suspend fun importEncryptedArchive(sourceUri: String): Result<Int>
}

@Serializable
data class EchoBackupArchive(
    val version: Int = 1,
    val exportedAtMs: Long,
    val categories: List<BackupCategoryDto>,
    val memories: List<BackupMemoryDto>,
    val reminders: List<BackupReminderDto>,
)

@Serializable
data class BackupCategoryDto(
    val id: String,
    val name: String,
    val iconKey: String,
    val isDefault: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class BackupMemoryDto(
    val id: String,
    val type: String,
    val title: String,
    val content: String,
    val audioPath: String? = null,
    val audioDurationMs: Long = 0L,
    val imageUri: String? = null,
    val categoryId: String,
    val importance: Float,
    val posX: Float,
    val posY: Float,
    val posZ: Float,
    val createdAt: Long,
    val dueAt: Long? = null,
    val completedAt: Long? = null,
)

@Serializable
data class BackupReminderDto(
    val id: String,
    val memoryId: String,
    val scheduledAt: Long,
    val isActive: Boolean,
)

/**
 * Pure AES-256-GCM + PBKDF2-HMAC-SHA256 codec for Echo encrypted local backups.
 * Wire format: MAGIC ("ECHO1", 5 bytes) || SALT (16 bytes) || IV (12 bytes) || CIPHERTEXT+TAG.
 */
object BackupCryptoCodec {
    private val MAGIC = byteArrayOf('E'.code.toByte(), 'C'.code.toByte(), 'H'.code.toByte(), 'O'.code.toByte(), '1'.code.toByte())
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val ITERATIONS = 65_536

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encryptArchive(archive: EchoBackupArchive, passphrase: String): ByteArray {
        require(passphrase.isNotBlank()) { "Backup passphrase cannot be empty." }
        val plaintext = json.encodeToString(archive).toByteArray(Charsets.UTF_8)

        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }

        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)

        return ByteArrayOutputStream(MAGIC.size + salt.size + iv.size + ciphertext.size).apply {
            write(MAGIC)
            write(salt)
            write(iv)
            write(ciphertext)
        }.toByteArray()
    }

    fun decryptArchive(bytes: ByteArray, passphrase: String): EchoBackupArchive {
        require(passphrase.isNotBlank()) { "Backup passphrase cannot be empty." }
        val headerSize = MAGIC.size + SALT_BYTES + IV_BYTES
        require(bytes.size > headerSize) { "Backup file is too short or corrupted." }
        for (i in MAGIC.indices) {
            require(bytes[i] == MAGIC[i]) { "Not a valid Echo encrypted backup file." }
        }

        val salt = bytes.copyOfRange(MAGIC.size, MAGIC.size + SALT_BYTES)
        val iv = bytes.copyOfRange(MAGIC.size + SALT_BYTES, headerSize)
        val ciphertext = bytes.copyOfRange(headerSize, bytes.size)

        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val plaintext = cipher.doFinal(ciphertext)

        return json.decodeFromString<EchoBackupArchive>(String(plaintext, Charsets.UTF_8))
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, ITERATIONS, 256)
        val secret = factory.generateSecret(spec).encoded
        return SecretKeySpec(secret, "AES")
    }
}

class LocalEncryptedBackupService(
    private val context: Context,
    private val dao: EchoDao,
    private val reminderController: ReminderAlarmController,
    private val defaultPassphraseProvider: () -> String = { "echo-local-device-backup" },
) : BackupService {

    override suspend fun exportEncryptedArchive(destinationUri: String): Result<Unit> =
        exportWithPassphrase(destinationUri, defaultPassphraseProvider())

    override suspend fun importEncryptedArchive(sourceUri: String): Result<Int> =
        importWithPassphrase(sourceUri, defaultPassphraseProvider())

    suspend fun exportWithPassphrase(destinationUri: String, passphrase: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val categories = dao.getAllCategories()
                val memories = dao.getAllMemoriesSync()
                val reminders = if (memories.isNotEmpty()) {
                    dao.getRemindersForMemories(memories.map { it.id })
                } else {
                    emptyList()
                }
                val archive = EchoBackupArchive(
                    exportedAtMs = System.currentTimeMillis(),
                    categories = categories.map {
                        BackupCategoryDto(it.id, it.name, it.iconKey, it.isDefault, it.createdAt, it.updatedAt)
                    },
                    memories = memories.map {
                        BackupMemoryDto(
                            id = it.id,
                            type = it.type.name,
                            title = it.title,
                            content = it.content,
                            audioPath = it.audioPath,
                            audioDurationMs = it.audioDurationMs,
                            imageUri = it.imageUri,
                            categoryId = it.categoryId,
                            importance = it.importance,
                            posX = it.posX,
                            posY = it.posY,
                            posZ = it.posZ,
                            createdAt = it.createdAt,
                            dueAt = it.dueAt,
                            completedAt = it.completedAt,
                        )
                    },
                    reminders = reminders.map {
                        BackupReminderDto(it.id, it.memoryId, it.scheduledAt, it.isActive)
                    },
                )
                val encrypted = BackupCryptoCodec.encryptArchive(archive, passphrase)
                val uri = Uri.parse(destinationUri)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(encrypted)
                    out.flush()
                } ?: error("Unable to open destination file.")
            }
        }

    suspend fun importWithPassphrase(sourceUri: String, passphrase: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(sourceUri)
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Unable to read backup file.")
                val archive = BackupCryptoCodec.decryptArchive(bytes, passphrase)

                val categories = archive.categories.map {
                    CategoryEntity(it.id, it.name, it.iconKey, it.isDefault, it.createdAt, it.updatedAt)
                }
                val memories = archive.memories.map {
                    MemoryEntity(
                        id = it.id,
                        type = runCatching { MemoryType.valueOf(it.type) }.getOrDefault(MemoryType.TEXT),
                        title = it.title,
                        content = it.content,
                        audioPath = it.audioPath,
                        audioDurationMs = it.audioDurationMs,
                        imageUri = it.imageUri,
                        categoryId = it.categoryId,
                        importance = it.importance.coerceIn(0f, 1f),
                        posX = it.posX,
                        posY = it.posY,
                        posZ = it.posZ,
                        createdAt = it.createdAt,
                        dueAt = it.dueAt,
                        completedAt = it.completedAt,
                    )
                }
                val reminders = archive.reminders.map {
                    ReminderEntity(it.id, it.memoryId, it.scheduledAt, it.isActive)
                }

                dao.insertCategories(categories)
                dao.insertMemories(memories)
                dao.insertReminders(reminders)

                val now = System.currentTimeMillis()
                val titles = memories.associate { it.id to it.title }
                reminders.filter { it.isActive && it.scheduledAt > now }.forEach { rem ->
                    reminderController.scheduleReminder(rem, titles[rem.memoryId] ?: "Echo reminder")
                }

                memories.size
            }
        }
}
