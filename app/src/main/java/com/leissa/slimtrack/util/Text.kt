package com.leissa.slimtrack.util

/**
 * Folds case and umlauts so "Brotchen", "Brötchen" and "Broetchen" all match.
 * Everything that is compared goes through this, so it only needs to be
 * consistent rather than linguistically perfect.
 */
fun foldForMatching(text: String): String {
    val folded = buildString(text.length) {
        for (character in text.lowercase()) {
            when (character) {
                'ä' -> append('a')
                'ö' -> append('o')
                'ü' -> append('u')
                'ß' -> append("ss")
                else -> append(character)
            }
        }
    }
    return folded
        .replace("ae", "a")
        .replace("oe", "o")
        .replace("ue", "u")
        .trim()
        .replace(Regex("\\s+"), " ")
}
