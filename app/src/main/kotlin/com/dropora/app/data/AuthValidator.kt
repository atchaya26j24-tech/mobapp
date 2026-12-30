package com.dropora.app.data

data class LoginValidationResult(
    val emailError: String? = null,
    val passwordError: String? = null
) {
    val isValid: Boolean
        get() = emailError == null && passwordError == null
}

data class SignUpValidationResult(
    val nameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val termsError: String? = null
) {
    val isValid: Boolean
        get() = nameError == null &&
            emailError == null &&
            phoneError == null &&
            passwordError == null &&
            confirmPasswordError == null &&
            termsError == null
}

enum class PasswordStrength(val label: String, val score: Float) {
    WEAK("Weak", 0.33f),
    MEDIUM("Good", 0.66f),
    STRONG("Strong", 1.0f)
}

object AuthValidator {
    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val phoneRegex = Regex("^[+0-9\\s-]{7,18}$")

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Email address is required"
            !emailRegex.matches(trimmed) -> "Enter a valid email address"
            else -> null
        }
    }

    fun validatePassword(password: String): String? = when {
        password.isEmpty() -> "Password is required"
        password.length < 6 -> "Password must be at least 6 characters"
        else -> null
    }

    fun validateLogin(email: String, password: String): LoginValidationResult =
        LoginValidationResult(
            emailError = validateEmail(email),
            passwordError = validatePassword(password)
        )

    fun validateSignUp(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String,
        acceptedTerms: Boolean
    ): SignUpValidationResult = SignUpValidationResult(
        nameError = if (fullName.trim().length < 2) "Enter your full name" else null,
        emailError = validateEmail(email),
        phoneError = when {
            phone.isBlank() -> null
            !phoneRegex.matches(phone.trim()) -> "Enter a valid phone number"
            else -> null
        },
        passwordError = validatePassword(password),
        confirmPasswordError = when {
            confirmPassword.isEmpty() -> "Please confirm your password"
            confirmPassword != password -> "Passwords do not match"
            else -> null
        },
        termsError = if (!acceptedTerms) "Please accept the Terms & Privacy Policy" else null
    )

    fun passwordStrength(password: String): PasswordStrength {
        if (password.length < 6) return PasswordStrength.WEAK
        val hasUpper = password.any { it.isUpperCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSymbol = password.any { !it.isLetterOrDigit() }
        val criteria = listOf(password.length >= 8, hasUpper, hasDigit, hasSymbol).count { it }
        return when {
            criteria >= 3 -> PasswordStrength.STRONG
            criteria >= 1 -> PasswordStrength.MEDIUM
            else -> PasswordStrength.WEAK
        }
    }

    fun displayNameFromEmail(email: String): String {
        val local = email.trim().substringBefore("@")
        return local
            .split(".", "_", "-")
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { ch -> ch.uppercase() }
            }
            .ifEmpty { "Dropora User" }
    }
}
