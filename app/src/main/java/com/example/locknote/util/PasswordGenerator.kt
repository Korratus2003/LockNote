package com.example.locknote.util

import java.security.SecureRandom

object PasswordGenerator {
    private const val LOWERCASE = "abcdefghijklmnopqrstuvwxyz"
    private const val UPPERCASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val NUMBERS = "0123456789"
    private const val SYMBOLS = "!@#$%^&*()_+-=[]{}|;:,.<>?"

    fun generate(
        length: Int,
        useLowercase: Boolean,
        useUppercase: Boolean,
        useNumbers: Boolean,
        useSymbols: Boolean
    ): String {
        if (!useLowercase && !useUppercase && !useNumbers && !useSymbols) {
            return ""
        }

        val charPool = StringBuilder()
        if (useLowercase) charPool.append(LOWERCASE)
        if (useUppercase) charPool.append(UPPERCASE)
        if (useNumbers) charPool.append(NUMBERS)
        if (useSymbols) charPool.append(SYMBOLS)

        val random = SecureRandom()
        val password = StringBuilder()

        // Ensure at least one character from each selected category is included
        if (useLowercase) password.append(LOWERCASE[random.nextInt(LOWERCASE.length)])
        if (useUppercase) password.append(UPPERCASE[random.nextInt(UPPERCASE.length)])
        if (useNumbers) password.append(NUMBERS[random.nextInt(NUMBERS.length)])
        if (useSymbols) password.append(SYMBOLS[random.nextInt(SYMBOLS.length)])

        // Fill the rest of the password length
        for (i in password.length until length) {
            password.append(charPool[random.nextInt(charPool.length)])
        }

        // Shuffle the result to avoid predictable patterns (like categories always at the start)
        val passwordChars = password.toString().toCharArray()
        for (i in passwordChars.indices) {
            val j = random.nextInt(passwordChars.size)
            val temp = passwordChars[i]
            passwordChars[i] = passwordChars[j]
            passwordChars[j] = temp
        }

        return String(passwordChars)
    }
}
