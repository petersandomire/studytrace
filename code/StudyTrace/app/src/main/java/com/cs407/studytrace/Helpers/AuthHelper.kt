package com.cs407.studytrace.Helpers

import com.cs407.studytrace.R

data class AuthenticatedUser(
    val uid: String,
    val displayName: String? = null
)
enum class EmailResult { Valid, Empty, Invalid }
enum class PasswordResult { Valid, Empty, Short, Invalid }
fun emailChecker(email: String): EmailResult {
    val cleaned = email.trim()
    if (cleaned.isEmpty()) return EmailResult.Empty
    if(cleaned.count{it == '@'} != 1) return EmailResult.Invalid
    val (user, domain) = cleaned.split("@")
    if (!Regex("[\\w.]+").matches(user)) return EmailResult.Invalid
    if (!Regex("([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}").matches(domain)) return EmailResult.Invalid

    val pattern = Regex("^[\\w.]+@([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}$")
    return if (pattern.matches(cleaned)) EmailResult.Valid else EmailResult.Invalid
}

fun checkPassword(password: String): PasswordResult {
    if (password.isEmpty()) return PasswordResult.Empty
    if (password.length < 6) return PasswordResult.Short
    val hasDigit = Regex("\\d").containsMatchIn(password)
    val hasLower = Regex("[a-z]").containsMatchIn(password)
    val hasUpper = Regex("[A-Z]").containsMatchIn(password)
    if(hasDigit && hasLower && hasUpper) return PasswordResult.Valid
    return PasswordResult.Invalid
}

