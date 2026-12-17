package com.chefos.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DatabaseKeyStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val alias = "chef_os_test_${UUID.randomUUID()}"
    private val preferencesName = "chef_os_test_${UUID.randomUUID()}"
    private val store = DatabaseKeyStore(alias, preferencesName)
    private val databaseFile = File(context.cacheDir, "database-key-test-${UUID.randomUUID()}.db")

    @After
    fun cleanup() {
        context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE).edit().clear().commit()
        runCatching {
            java.security.KeyStore.getInstance("AndroidKeyStore").apply {
                load(null)
                deleteEntry(alias)
            }
        }
        databaseFile.delete()
    }

    @Test
    fun passphraseIsStableAcrossRetrievalAndIs32Bytes() {
        val first = store.getOrCreatePassphrase(context, databaseFile)
        val second = store.getOrCreatePassphrase(context, databaseFile)

        assertEquals(32, first.size)
        assertArrayEquals(first, second)
        first.fill(0)
        second.fill(0)
    }

    @Test
    fun existingDatabaseWithoutKeyMetadataFailsClosed() {
        databaseFile.writeText("existing database fixture")

        assertThrows(IllegalStateException::class.java) {
            store.getOrCreatePassphrase(context, databaseFile)
        }
        assertEquals("existing database fixture", databaseFile.readText())
    }

    @Test
    fun existingPlaintextDatabaseRequiresExplicitMigrationApproval() {
        databaseFile.writeText("verified plaintext fixture")

        assertThrows(IllegalStateException::class.java) {
            store.getOrCreatePassphrase(context, databaseFile)
        }
        val passphrase = store.getOrCreatePassphrase(
            context,
            databaseFile,
            existingDatabaseIsVerifiedPlaintext = true
        )
        assertEquals(32, passphrase.size)
        assertEquals("verified plaintext fixture", databaseFile.readText())
        passphrase.fill(0)
    }

    @Test
    fun missingWrappedMetadataWithExistingKeystoreAliasFailsClosed() {
        val passphrase = store.getOrCreatePassphrase(context, databaseFile)
        passphrase.fill(0)
        context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE).edit().clear().commit()

        assertThrows(IllegalStateException::class.java) {
            store.getOrCreatePassphrase(context, databaseFile)
        }
    }
}
