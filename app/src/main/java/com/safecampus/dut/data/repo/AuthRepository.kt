package com.safecampus.dut.data.repo

import com.safecampus.dut.data.db.UserDao
import com.safecampus.dut.data.db.UserEntity
import com.safecampus.dut.data.model.Role
import com.safecampus.dut.util.PasswordHasher
import com.safecampus.dut.util.Validation

data class Registration(
    val fullName: String,
    val email: String,
    val studentNumber: String,
    val phone: String,
    val campus: String,
    val role: Role,
    val password: String,
    val officerCode: String = "",
)

sealed interface AuthResult {
    data class Success(val user: UserEntity) : AuthResult
    data class Failure(val message: String) : AuthResult
}

/**
 * Registration and sign-in against the users table. Passwords are salted and hashed; repeated wrong
 * passwords lock the account for a short while to slow down guessing.
 */
class AuthRepository(
    private val users: UserDao,
    private val officerAccessCode: String,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val failures = HashMap<String, MutableList<Long>>()

    suspend fun register(r: Registration): AuthResult {
        val email = r.email.trim().lowercase()
        val error = Validation.name(r.fullName)
            ?: Validation.email(email)
            ?: Validation.studentNumber(r.studentNumber, staff = r.role != Role.STUDENT)
            ?: Validation.phone(r.phone)
            ?: Validation.password(r.password)
            ?: if (r.campus.isBlank()) "Choose your campus" else null
        if (error != null) return AuthResult.Failure(error)
        if (r.role == Role.SECURITY && r.officerCode.trim() != officerAccessCode) {
            return AuthResult.Failure("The officer access code is not correct")
        }
        if (users.findByEmail(email) != null) return AuthResult.Failure("An account with this email already exists")
        val salt = PasswordHasher.newSalt()
        val user = UserEntity(
            fullName = r.fullName.trim(),
            email = email,
            studentNumber = r.studentNumber.trim(),
            phone = Validation.normalisePhone(r.phone),
            role = r.role,
            campus = r.campus,
            passwordHash = PasswordHasher.hash(r.password, salt),
            salt = salt,
            createdAt = clock(),
        )
        val id = users.insert(user)
        return AuthResult.Success(user.copy(id = id))
    }

    suspend fun login(emailInput: String, password: String): AuthResult {
        val email = emailInput.trim().lowercase()
        if (email.isEmpty() || password.isEmpty()) return AuthResult.Failure("Enter your email and password")
        val now = clock()
        val recent = failures.getOrPut(email) { mutableListOf() }.apply { removeAll { now - it > LOCK_WINDOW_MS } }
        if (recent.size >= MAX_ATTEMPTS) {
            val wait = ((recent.first() + LOCK_WINDOW_MS - now) / 1000).coerceAtLeast(1)
            return AuthResult.Failure("Too many attempts. Try again in $wait seconds.")
        }
        val user = users.findByEmail(email)
        if (user == null || !PasswordHasher.verify(password, user.salt, user.passwordHash)) {
            recent += now
            val left = MAX_ATTEMPTS - recent.size
            return AuthResult.Failure(
                if (left > 0) "Email or password is incorrect ($left attempts left)" else "Too many attempts. Try again in 60 seconds.",
            )
        }
        failures.remove(email)
        return AuthResult.Success(user)
    }

    suspend fun changePassword(userId: Long, current: String, new: String): String? {
        val user = users.findById(userId) ?: return "Account not found"
        if (!PasswordHasher.verify(current, user.salt, user.passwordHash)) return "Your current password is incorrect"
        Validation.password(new)?.let { return it }
        val salt = PasswordHasher.newSalt()
        users.update(user.copy(salt = salt, passwordHash = PasswordHasher.hash(new, salt)))
        return null
    }

    suspend fun updateProfile(userId: Long, fullName: String, phone: String, campus: String): String? {
        val user = users.findById(userId) ?: return "Account not found"
        Validation.name(fullName)?.let { return it }
        Validation.phone(phone)?.let { return it }
        users.update(user.copy(fullName = fullName.trim(), phone = Validation.normalisePhone(phone), campus = campus))
        return null
    }

    companion object {
        const val MAX_ATTEMPTS = 5
        const val LOCK_WINDOW_MS = 60_000L
    }
}
