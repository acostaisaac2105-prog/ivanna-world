package com.example

import com.example.domain.model.LetterItem
import com.example.domain.model.LetterStatus
import com.example.domain.model.SurpriseItem
import com.example.domain.model.SurpriseUnlockType
import com.example.domain.model.UserRole
import com.example.domain.security.DomainSecurityGuards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ExampleUnitTest {

    @Test
    fun `email and password validation enforces constraints`() {
        assertNotNull(DomainSecurityGuards.validateEmail(""))
        assertNotNull(DomainSecurityGuards.validateEmail("ivanna-invalido"))
        assertNull(DomainSecurityGuards.validateEmail("ivanna@universo.com"))

        assertNotNull(DomainSecurityGuards.validatePassword("12345"))
        assertNull(DomainSecurityGuards.validatePassword("123456"))
    }

    @Test
    fun `scheduled letter stays hidden before publishedAt for USER but visible for ADMIN`() {
        val now = Instant.parse("2026-12-13T12:00:00Z")
        val futureLetter = LetterItem(
            id = "l1",
            title = "Para Navidad",
            body = "Mensaje futuro",
            coverImagePath = null,
            status = LetterStatus.SCHEDULED,
            publishedAt = "2026-12-25T00:00:00Z",
            createdAt = "2026-12-10T00:00:00Z"
        )
        val pastScheduledLetter = futureLetter.copy(publishedAt = "2026-12-12T00:00:00Z")
        val draftLetter = futureLetter.copy(status = LetterStatus.DRAFT)

        assertFalse(DomainSecurityGuards.isLetterVisibleToUser(futureLetter, UserRole.USER, now))
        assertTrue(DomainSecurityGuards.isLetterVisibleToUser(futureLetter, UserRole.ADMIN, now))
        assertTrue(DomainSecurityGuards.isLetterVisibleToUser(pastScheduledLetter, UserRole.USER, now))
        assertFalse(DomainSecurityGuards.isLetterVisibleToUser(draftLetter, UserRole.USER, now))
    }

    @Test
    fun `offline mode never grants admin panel access`() {
        assertFalse(DomainSecurityGuards.canAccessAdminPanel(UserRole.USER, isOfflineMode = false))
        assertFalse(DomainSecurityGuards.canAccessAdminPanel(UserRole.ADMIN, isOfflineMode = true))
        assertTrue(DomainSecurityGuards.canAccessAdminPanel(UserRole.ADMIN, isOfflineMode = false))
    }

    @Test
    fun `hybrid surprise cannot attempt riddle before server unlock time`() {
        val serverNow = Instant.parse("2026-12-13T12:00:00Z")
        val lockedHybrid = SurpriseItem(
            id = "s1",
            title = "Cápsula",
            description = "",
            unlockType = SurpriseUnlockType.HYBRID,
            unlockAt = "2026-12-20T00:00:00Z",
            riddleQuestion = "¿Dónde nos conocimos?",
            contentType = "text",
            contentText = null,
            contentMediaPath = null,
            isActive = true,
            isUnlocked = false,
            serverTimeIso = serverNow.toString()
        )
        assertFalse(DomainSecurityGuards.canAttemptRiddleOnServer(lockedHybrid, serverNow))

        val unlockedTimeHybrid = lockedHybrid.copy(unlockAt = "2026-12-10T00:00:00Z")
        assertTrue(DomainSecurityGuards.canAttemptRiddleOnServer(unlockedTimeHybrid, serverNow))
    }

    @Test
    fun `auth errors never expose technical internals`() {
        val msg = DomainSecurityGuards.sanitizeAuthError(401, "JWT invalid signature at postgres")
        assertEquals("Correo o contraseña incorrectos.", msg)
    }
}
