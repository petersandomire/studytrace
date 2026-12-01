package com.cs407.studytrace.Helpers.live

import java.security.SecureRandom


//CITE: used Claude Opus in order to actully make the code secure using SecureRandom
object SessionCode {
    private const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    private val random = SecureRandom()

    fun new():String = buildString {
        repeat(6){append(ALPHABET[random.nextInt(ALPHABET.length)])}
    }

    fun normalise(input :String): String?{
        val cleaned = input.uppercase().filter { !it.isWhitespace() && it != '-' }
        return cleaned.takeIf { it.length==6 && it.all{ch->ch in ALPHABET} }
    }
}