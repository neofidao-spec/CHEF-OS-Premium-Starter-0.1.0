package com.chefos.app.data

import androidx.room.withTransaction
import com.chefos.app.domain.auth.Access
import com.chefos.app.domain.auth.Permission
import com.chefos.app.domain.auth.PinHasher
import com.chefos.app.domain.auth.Role
import com.chefos.app.domain.auth.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Local accounts. This controls access inside the app; it does not encrypt the database. */
class AuthRepository(
    private val db: ChefDatabase,
    private val currentUser: () -> UserSession?,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val dao = db.kitchenDao()

    suspend fun hasUsers(): Boolean = dao.userCount() > 0

    private suspend fun audit(actor: String, action: String, detail: String) =
        dao.insertAudit(AuditEventEntity(atEpochMillis = clock(), actor = actor, action = action, detail = detail))

    private suspend fun manager(): UserSession {
        val session = requireNotNull(currentUser()) { "Silakan masuk terlebih dahulu." }
        val persisted = requireNotNull(dao.user(session.userId)) { "Akun tidak lagi tersedia. Silakan masuk kembali." }
        require(persisted.active) { "Akun ini telah dinonaktifkan. Silakan masuk kembali." }
        val role = Role.valueOf(persisted.role)
        require(Access.can(role, Permission.MANAGE_USERS)) { "Hanya Admin yang boleh mengelola pengguna." }
        return UserSession(persisted.id, persisted.name, role)
    }

    private suspend fun newUser(name: String, role: Role, pin: String): UserEntity {
        require(name.isNotBlank()) { "Nama wajib diisi." }
        PinHasher.requireValid(pin)
        val salt = PinHasher.newSalt()
        val hash = withContext(Dispatchers.Default) { PinHasher.hash(pin, salt) }
        return UserEntity(name = name.trim(), role = role.name, pinSalt = salt, pinHash = hash,
            active = true, failedAttempts = 0, lockedUntilEpochMillis = 0)
    }

    /** First start only. */
    suspend fun createFirstAdmin(name: String, pin: String): UserSession {
        val user = newUser(name, Role.ADMIN, pin)
        return db.withTransaction {
            require(dao.userCount() == 0) { "Akun sudah ada. Silakan masuk." }
            val id = dao.insertUser(user)
            audit(user.name, "Buat akun", "${user.name} (Admin)")
            UserSession(id, user.name, Role.ADMIN)
        }
    }

    suspend fun login(userId: Long, pin: String): UserSession {
        val initial = requireNotNull(dao.user(userId)) { "Pengguna tidak ditemukan." }
        require(initial.active) { "Akun ini dinonaktifkan." }
        require(clock() >= initial.lockedUntilEpochMillis) { "Terlalu banyak percobaan. Coba lagi sebentar." }

        // Derive outside the transaction, then re-check the credential version inside it.
        val matches = withContext(Dispatchers.Default) {
            PinHasher.matches(pin, initial.pinSalt, initial.pinHash)
        }
        val outcome = db.withTransaction {
            val current = requireNotNull(dao.user(userId)) { "Pengguna tidak ditemukan." }
            require(current.active) { "Akun ini dinonaktifkan." }
            require(clock() >= current.lockedUntilEpochMillis) {
                "Terlalu banyak percobaan. Coba lagi sebentar."
            }
            require(current.pinSalt == initial.pinSalt && current.pinHash == initial.pinHash) {
                "PIN berubah. Silakan coba masuk kembali."
            }

            if (matches) {
                dao.updateUser(current.copy(failedAttempts = 0, lockedUntilEpochMillis = 0))
                UserSession(current.id, current.name, Role.valueOf(current.role)) to false
            } else {
                val failures = current.failedAttempts + 1
                val locked = failures >= MAX_ATTEMPTS
                dao.updateUser(current.copy(
                    failedAttempts = if (locked) 0 else failures,
                    lockedUntilEpochMillis = if (locked) clock() + LOCK_MILLIS else 0
                ))
                null to locked
            }
        }
        outcome.first?.let { return it }
        throw IllegalArgumentException(
            if (outcome.second) "PIN salah 5 kali. Akun dikunci 1 menit." else "PIN salah."
        )
    }

    suspend fun createUser(name: String, role: Role, pin: String) {
        val user = newUser(name, role, pin)
        db.withTransaction {
            val admin = manager()
            dao.insertUser(user)
            audit(admin.name, "Buat akun", "${user.name} (${role.label})")
        }
    }

    suspend fun setActive(userId: Long, active: Boolean) = db.withTransaction {
        val admin = manager()
        val user = requireNotNull(dao.user(userId)) { "Pengguna tidak ditemukan." }
        if (!active && user.role == Role.ADMIN.name) {
            require(dao.activeAdminCount() > 1) { "Harus ada minimal satu Admin aktif." }
        }
        require(active || userId != admin.userId) { "Tidak bisa menonaktifkan akun sendiri." }
        dao.updateUser(user.copy(active = active, failedAttempts = 0, lockedUntilEpochMillis = 0))
        audit(admin.name, if (active) "Aktifkan akun" else "Nonaktifkan akun", user.name)
    }

    /** Admins may set anyone's PIN; everyone may change their own. */
    suspend fun setPin(userId: Long, pin: String) {
        val session = requireNotNull(currentUser()) { "Silakan masuk terlebih dahulu." }
        PinHasher.requireValid(pin)
        val salt = PinHasher.newSalt()
        val hash = withContext(Dispatchers.Default) { PinHasher.hash(pin, salt) }
        db.withTransaction {
            val actor = requireNotNull(dao.user(session.userId)) { "Akun tidak lagi tersedia. Silakan masuk kembali." }
            require(actor.active) { "Akun ini telah dinonaktifkan. Silakan masuk kembali." }
            val actorRole = Role.valueOf(actor.role)
            if (actor.id != userId) {
                require(Access.can(actorRole, Permission.MANAGE_USERS)) { "Hanya Admin yang boleh mengelola pengguna." }
            }
            val user = requireNotNull(dao.user(userId)) { "Pengguna tidak ditemukan." }
            dao.updateUser(user.copy(pinSalt = salt, pinHash = hash, failedAttempts = 0, lockedUntilEpochMillis = 0))
            audit(actor.name, "Ganti PIN", user.name)
        }
    }

    private companion object {
        const val MAX_ATTEMPTS = 5
        const val LOCK_MILLIS = 60_000L
    }
}
