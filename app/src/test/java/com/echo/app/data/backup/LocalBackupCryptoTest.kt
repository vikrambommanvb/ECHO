package com.echo.app.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class LocalBackupCryptoTest {

    @Test
    fun encryptAndDecryptArchiveRoundTripsCleanly() {
        val original = EchoBackupArchive(
            exportedAtMs = 1_700_000_000_000L,
            categories = listOf(
                BackupCategoryDto("c1", "Work & study", "briefcase", true, 100L, 200L),
            ),
            memories = listOf(
                BackupMemoryDto(
                    id = "m1",
                    type = "TASK",
                    title = "Review RFC",
                    content = "Check offline sync edge cases",
                    categoryId = "c1",
                    importance = 0.85f,
                    posX = 0.2f,
                    posY = -0.1f,
                    posZ = 0.3f,
                    createdAt = 150L,
                    dueAt = 300L,
                ),
            ),
            reminders = listOf(
                BackupReminderDto("r1", "m1", 300L, true),
            ),
        )

        val encrypted = BackupCryptoCodec.encryptArchive(original, "quiet-passphrase")
        // Verify binary header magic & ciphertext isn't plaintext JSON
        assertEquals('E'.code.toByte(), encrypted[0])
        assertNotEquals('{'.code.toByte(), encrypted[0])

        val restored = BackupCryptoCodec.decryptArchive(encrypted, "quiet-passphrase")
        assertEquals(original, restored)
    }

    @Test(expected = Exception::class)
    fun wrongPassphraseFailsDecryption() {
        val archive = EchoBackupArchive(
            exportedAtMs = 1L,
            categories = emptyList(),
            memories = emptyList(),
            reminders = emptyList(),
        )
        val encrypted = BackupCryptoCodec.encryptArchive(archive, "correct-key")
        BackupCryptoCodec.decryptArchive(encrypted, "wrong-key")
    }
}
