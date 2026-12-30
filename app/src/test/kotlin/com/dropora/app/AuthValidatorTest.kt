package com.dropora.app

import com.dropora.app.data.AuthValidator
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
}
