package com.chefos.app.data
import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.chefos.app.domain.auth.Access
import com.chefos.app.domain.auth.Permission
import com.chefos.app.domain.auth.Role
import com.chefos.app.domain.auth.UserSession
import org.json.JSONArray
import org.json.JSONObject

/** Encrypted JSON backup and all-or-nothing restore of the local database. */
class BackupManager(private val db: ChefDatabase, private val currentUser: () -> UserSession?) {
    private suspend fun authorize() {
        val session = requireNotNull(currentUser()) { "Silakan masuk terlebih dahulu." }
        val persisted = requireNotNull(db.kitchenDao().user(session.userId)) {
            "Akun tidak lagi tersedia. Silakan masuk kembali."
        }
        require(persisted.active) { "Akun ini telah dinonaktifkan. Silakan masuk kembali." }
        val role = Role.valueOf(persisted.role)
        require(Access.can(role, Permission.BACKUP_RESTORE)) {
            "Hanya Admin yang boleh backup dan pulihkan data."
        }
    }

    suspend fun export(password: String): String {
        authorize()
        BackupCrypto.validatePassword(password)
        val tables = JSONObject()
        db.runInTransaction {
            val sql = db.openHelper.writableDatabase
            for (table in TABLES) {
                val rows = JSONArray()
                sql.query("SELECT * FROM `$table`").use { cursor -> while (cursor.moveToNext()) rows.put(row(cursor)) }
                tables.put(table, rows)
            }
        }
        val payload = JSONObject().put("app", APP).put("version", VERSION).put("tables", tables).toString()
        val encrypted = BackupCrypto.encrypt(payload, password)
        require(encrypted.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_BYTES) { "Ukuran backup melebihi batas 32 MB." }
        return encrypted
    }

    /** Old plaintext v2/v3 backups remain importable; all new exports use authenticated encryption. */
    suspend fun restore(encoded: String, password: String): Boolean {
        authorize()
        require(encoded.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_BYTES) { "File backup terlalu besar (maksimal 32 MB)." }
        val json = BackupCrypto.decryptOrLegacy(encoded, password)
        val root = runCatching { JSONObject(json) }.getOrNull()
        require(root != null && root.optString("app") == APP) { "File ini bukan backup CHEF OS." }
        val version = root.optInt("version")
        require(version == 2 || version == VERSION) { "Versi backup tidak didukung." }
        val tables = root.getJSONObject("tables")
        val expected = if (version == 2) V2_TABLES else TABLES
        require(expected.all { tables.has(it) }) { "File backup tidak lengkap." }
        val replaceUsers = "users" in expected
        if (replaceUsers) {
            val users = tables.getJSONArray("users")
            require((0 until users.length()).any { i ->
                val user = users.getJSONObject(i)
                user.optString("role") == Role.ADMIN.name && user.optInt("active") == 1
            }) { "Backup tidak memiliki akun Admin aktif." }
        }
        db.runInTransaction {
            val sql = db.openHelper.writableDatabase
            TABLES.asReversed().filter { it != "users" || replaceUsers }.forEach { sql.execSQL("DELETE FROM `$it`") }
            for (table in expected) {
                val columns = sql.query("SELECT * FROM `$table` LIMIT 0").use { it.columnNames.toSet() }
                val rows = tables.getJSONArray(table)
                for (i in 0 until rows.length()) {
                    val source = rows.getJSONObject(i)
                    val values = ContentValues()
                    for (key in source.keys()) {
                        require(key in columns) { "Kolom tidak dikenal di backup: $key" }
                        when (val value = source.get(key)) {
                            JSONObject.NULL -> values.putNull(key)
                            is Int -> values.put(key, value.toLong())
                            is Long -> values.put(key, value)
                            is Number -> values.put(key, value.toDouble())
                            else -> values.put(key, value.toString())
                        }
                    }
                    sql.insert(table, SQLiteDatabase.CONFLICT_ABORT, values)
                }
            }
            sql.execSQL(INSERT_DEFAULT_LOCATION)
        }
        return replaceUsers
    }

    private fun row(cursor: Cursor): JSONObject {
        val result = JSONObject()
        for (i in 0 until cursor.columnCount) {
            val value: Any = when (cursor.getType(i)) {
                Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(i)
                Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(i)
                else -> cursor.getString(i)
            }
            result.put(cursor.getColumnName(i), value)
        }
        return result
    }

    companion object {
        const val MAX_BACKUP_BYTES = 32 * 1024 * 1024
        private const val APP = "CHEF OS"
        private const val VERSION = 3
        val V2_TABLES = listOf("ingredients", "suppliers", "recipes", "recipe_items", "stock_batches", "stock_movements",
            "purchase_orders", "purchase_order_lines", "productions", "waste_logs", "tasks", "food_safety_logs", "audit_events")
        val TABLES = listOf("locations", "users") + V2_TABLES +
            listOf("purchase_receipts", "sales", "sale_lines", "shifts", "training_records")
    }
}
