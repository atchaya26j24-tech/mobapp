package com.dropora.app

import com.dropora.app.data.AuthValidator
import com.dropora.app.data.PasswordStrength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun validateLogin_validCredentials_passes() {
        val result = AuthValidator.validateLogin("atchaya@dropora.app", "secure123")
        assertTrue(result.isValid)
        assertNull(result.emailError)
        assertNull(result.passwordError)
    }

    @Test
    fun validateLogin_invalidEmailAndShortPassword_returnsErrors() {
        val result = AuthValidator.validateLogin("not-an-email", "123")
        assertFalse(result.isValid)
        assertNotNull(result.emailError)
        assertNotNull(result.passwordError)
    }

    @Test
    fun validateEmail_blank_returnsRequiredError() {
        assertEquals("Email address is required", AuthValidator.validateEmail("   "))
    }

    @Test
    fun displayNameFromEmail_formatsHumanReadableName() {
        assertEquals("Alex Carter", AuthValidator.displayNameFromEmail("alex.carter@dropora.app"))
        assertEquals("Priya", AuthValidator.displayNameFromEmail("priya@example.com"))
    }

    @Test
    fun validateSignUp_validInput_passes() {
        val result = AuthValidator.validateSignUp(
            fullName = "Atchaya Govind",
            email = "atchaya@dropora.app",
            phone = "+91 98400 12345",
            password = "StrongPassword1!",
            confirmPassword = "StrongPassword1!",
            acceptedTerms = true
        )
        assertTrue(result.isValid)
    }

    @Test
    fun validateSignUp_mismatchedPasswordsAndUncheckedTerms_returnsErrors() {
        val result = AuthValidator.validateSignUp(
            fullName = "A",
            email = "bad-email",
            phone = "abc",
            password = "password123",
            confirmPassword = "password999",
            acceptedTerms = false
        )
        assertFalse(result.isValid)
        assertNotNull(result.nameError)
        assertNotNull(result.emailError)
        assertNotNull(result.phoneError)
        assertNotNull(result.confirmPasswordError)
        assertNotNull(result.termsError)
    }

    @Test
    fun passwordStrength_classifiesWeakMediumStrong() {
        assertEquals(PasswordStrength.WEAK, AuthValidator.passwordStrength("1234"))
        assertEquals(PasswordStrength.MEDIUM, AuthValidator.passwordStrength("abcdef1"))
        assertEquals(PasswordStrength.STRONG, AuthValidator.passwordStrength("Dropora@2026"))
    }
}
