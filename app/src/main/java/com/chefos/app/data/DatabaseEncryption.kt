package com.chefos.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase as FrameworkDatabase
import net.zetetic.database.sqlcipher.SQLiteDatabase as CipherDatabase
import java.io.File
import java.io.FileInputStream

/**
 * Converts an existing plaintext Room database to SQLCipher before Room is allowed to open it.
 * The plaintext source is retained until Room has successfully opened the encrypted database.
 */
internal class DatabaseEncryption(
    private val keyStore: DatabaseKeyStore = DatabaseKeyStore()
) {
    fun prepare(context: Context): ByteArray {
        val app = context.applicationContext
        System.loadLibrary("sqlcipher")
        val database = app.getDatabasePath(ChefDatabase.NAME)
        val backup = File(database.parentFile, "${database.name}.plaintext-backup")
        val temporary = File(database.parentFile, "${database.name}.encrypted-tmp")
        database.parentFile?.mkdirs()

        if (!database.exists() && backup.exists()) {
            check(backup.renameTo(database)) { "Database recovery failed; original data is preserved." }
        }

        if (!database.exists()) {
            return keyStore.getOrCreatePassphrase(app, database)
        }

        val isPlaintext = readHeader(database).contentEquals(SQLITE_HEADER)
        val passphrase = keyStore.getOrCreatePassphrase(
            app,
            database,
            existingDatabaseIsVerifiedPlaintext = isPlaintext
        )

        try {
            if (isPlaintext) {
                checkpointPlaintext(database)
                temporary.delete()
                encryptCopy(database, temporary, passphrase)
                promote(database, temporary, backup)
            } else {
                check(isCipherDatabase(database, passphrase)) {
                    "Database format or key is invalid. Existing data has not been changed."
                }
            }
            return passphrase
        } catch (error: Exception) {
            passphrase.fill(0)
            temporary.delete()
            throw error
        }
    }

    /** Call only after Room has opened the encrypted database and completed schema migrations. */
    fun complete(context: Context) {
        val database = context.applicationContext.getDatabasePath(ChefDatabase.NAME)
        val backup = File(database.parentFile, "${database.name}.plaintext-backup")
        check(!database.exists() || isCipherHeader(database)) {
            "Refusing to remove the plaintext recovery copy."
        }
        if (backup.exists()) {
            check(backup.delete()) { "Encrypted database is ready, but the recovery copy could not be removed." }
        }
    }

    private fun checkpointPlaintext(file: File) {
        val wal = File(file.path + "-wal")
        val shm = File(file.path + "-shm")
        if (!wal.exists() && !shm.exists()) return
        val db = FrameworkDatabase.openDatabase(file.path, null, FrameworkDatabase.OPEN_READWRITE)
        try {
            db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { cursor ->
                check(cursor.moveToFirst()) { "Could not checkpoint the existing database." }
                check(cursor.getInt(0) == 0) { "Database is busy; retry encryption later." }
            }
        } finally {
            db.close()
        }
        check(!wal.exists() || wal.length() == 0L) {
            "Database WAL is not empty after checkpoint; refusing migration."
        }
        check(!shm.exists() || shm.delete() || shm.length() == 0L) {
            "Could not safely close the database shared-memory file."
        }
        if (wal.exists()) check(wal.delete() || wal.length() == 0L) {
            "Could not safely close the database WAL file."
        }
    }

    private fun encryptCopy(sourceFile: File, targetFile: File, passphrase: ByteArray) {
        val source = CipherDatabase.openDatabase(
            sourceFile.path, byteArrayOf(), null, CipherDatabase.OPEN_READWRITE, null
        )
        try {
            val sourceVersion = source.version
            val sourceTables = tableRowCounts(source)
            val keyHex = passphrase.joinToString("") { "%02x".format(it) }
            source.execSQL(
                "ATTACH DATABASE ? AS encrypted KEY ?",
                arrayOf<Any>(targetFile.absolutePath, "x'$keyHex'")
            )
            try {
                source.rawQuery("SELECT sqlcipher_export('encrypted')", null).use { cursor ->
                    check(cursor.moveToFirst()) { "SQLCipher export did not complete." }
                }
            } finally {
                source.execSQL("DETACH DATABASE encrypted")
            }

            val encrypted = CipherDatabase.openDatabase(
                targetFile.path, passphrase, null, CipherDatabase.OPEN_READWRITE, null
            )
            try {
                encrypted.version = sourceVersion
                check(encrypted.isDatabaseIntegrityOk) { "Encrypted database integrity check failed." }
                check(tableRowCounts(encrypted) == sourceTables) {
                    "Database verification failed; table row counts do not match."
                }
            } finally {
                encrypted.close()
            }
        } finally {
            source.close()
        }
    }

    private fun promote(original: File, encrypted: File, backup: File) {
        check(!backup.exists()) { "A previous plaintext recovery copy must be reviewed first." }
        check(original.renameTo(backup)) { "Could not preserve the original database." }
        if (!encrypted.renameTo(original)) {
            check(backup.renameTo(original)) { "Could not activate encrypted database or restore original." }
            throw IllegalStateException("Could not activate encrypted database; original data was restored.")
        }
        if (!isCipherHeader(original)) {
            original.delete()
            check(backup.renameTo(original)) { "Encrypted promotion failed and original restore failed." }
            throw IllegalStateException("Encrypted database promotion failed; original data was restored.")
        }
    }

    private fun isCipherDatabase(file: File, passphrase: ByteArray): Boolean = try {
        val db = CipherDatabase.openDatabase(
            file.path, passphrase, null, CipherDatabase.OPEN_READWRITE, null
        )
        try {
            db.rawQuery("SELECT count(*) FROM sqlite_master", null).use { it.moveToFirst() } &&
                db.isDatabaseIntegrityOk
        } finally {
            db.close()
        }
    } catch (_: Exception) {
        false
    }

    private fun tableRowCounts(db: CipherDatabase): Map<String, Long> {
        val tables = mutableListOf<String>()
        db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) tables += cursor.getString(0)
        }
        return tables.associateWith { table ->
            val safeName = table.replace("\"", "\"\"")
            db.rawQuery("SELECT COUNT(*) FROM \"$safeName\"", null).use { cursor ->
                check(cursor.moveToFirst())
                cursor.getLong(0)
            }
        }
    }

    private fun readHeader(file: File): ByteArray {
        val header = ByteArray(SQLITE_HEADER.size)
        FileInputStream(file).use { input ->
            var offset = 0
            while (offset < header.size) {
                val count = input.read(header, offset, header.size - offset)
                if (count < 0) break
                offset += count
            }
            check(offset == header.size) { "Database file is incomplete; refusing to replace it." }
        }
        return header
    }

    private fun isCipherHeader(file: File): Boolean =
        file.exists() && !readHeader(file).contentEquals(SQLITE_HEADER)

    private companion object {
        val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
    }
}
