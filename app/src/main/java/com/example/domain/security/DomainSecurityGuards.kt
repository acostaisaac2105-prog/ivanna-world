package com.example.domain.security

import com.example.domain.model.LetterItem
import com.example.domain.model.LetterStatus
import com.example.domain.model.SurpriseItem
import com.example.domain.model.SurpriseUnlockType
import com.example.domain.model.UserRole
import java.time.Instant

object DomainSecurityGuards {

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        if (trimmed.isEmpty()) return "Ingresa tu correo electrónico."
        val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        if (!emailRegex.matches(trimmed)) return "El formato del correo no es válido."
        return null
    }

    fun validatePassword(password: String): String? {
        if (password.length < 6) return "La contraseña debe tener al menos 6 caracteres."
        return null
    }

    fun sanitizeAuthError(httpCode: Int?, rawMessage: String?): String {
        return when (httpCode) {
            400, 401 -> "Correo o contraseña incorrectos."
            403 -> "Tu acceso se encuentra restringido. Consulta con Isaac."
            429 -> "Demasiados intentos. Espera un momento antes de volver a intentar."
            in 500..599 -> "El servicio no está disponible temporalmente. Intenta más tarde."
            else -> {
                if (rawMessage?.contains("Unable to resolve host", ignoreCase = true) == true ||
                    rawMessage?.contains("timeout", ignoreCase = true) == true
                ) {
                    "Sin conexión a internet. Verifica tu red."
                } else {
                    "No se pudo completar la operación. Intenta nuevamente."
                }
            }
        }
    }

    fun canAccessAdminPanel(role: UserRole, isOfflineMode: Boolean): Boolean {
        // Offline mode must NEVER grant administrative privileges.
        return !isOfflineMode && role == UserRole.ADMIN
    }

    fun isLetterVisibleToUser(letter: LetterItem, role: UserRole, serverInstant: Instant): Boolean {
        if (role == UserRole.ADMIN) return true
        return when (letter.status) {
            LetterStatus.DRAFT -> false
            LetterStatus.PUBLISHED -> {
                val pub = letter.publishedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
                pub == null || !pub.isAfter(serverInstant)
            }
            LetterStatus.SCHEDULED -> {
                val pub = letter.publishedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
                pub != null && !pub.isAfter(serverInstant)
            }
        }
    }

    fun canAttemptRiddleOnServer(surprise: SurpriseItem, serverInstant: Instant): Boolean {
        if (!surprise.isActive) return false
        return when (surprise.unlockType) {
            SurpriseUnlockType.DATE -> false
            SurpriseUnlockType.RIDDLE -> true
            SurpriseUnlockType.HYBRID -> {
                val unlockAt = surprise.unlockAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
                unlockAt != null && !serverInstant.isBefore(unlockAt)
            }
        }
    }
}
