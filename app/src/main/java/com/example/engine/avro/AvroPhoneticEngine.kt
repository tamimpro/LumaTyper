package com.example.engine.avro

import com.example.core.model.AvroResult

/**
 * Clean-room Kotlin implementation of the OmicronLab Avro Phonetic specification
 * (inspired by the open Avro Phonetic rule grammar, MPL-1.1/GPL/LGPL open specification;
 * implemented independently in Kotlin with unit-tested Bangla Unicode rules).
 *
 * Supports:
 * - Independent vowels (স্বরবর্ণ) & dependent vowel signs (কার) based on left context
 * - Consonants (ব্যঞ্জনবর্ণ) including case-sensitive retroflexes (T/Th/D/Dh/N/R/Rh/Sh/S/Ng/NG)
 * - Automatic conjuncts (যুক্তাক্ষর) via hasanta (্) between consecutive consonants
 * - Pholas (ফলা): র-ফলা (্র), য-ফলা (Z -> ্য), ব-ফলা (w -> ্ব), এবং রেফ (র + ্ + C)
 * - Special signs: ঋ-কার (rri -> ৃ), অনুস্বার (ng -> ং), বিসর্গ (: -> ঃ), চন্দ্রবিন্দু (^ -> ঁ), খণ্ড ত (t` -> ৎ)
 * - Bangla numerals (0-9 -> ০-৯) and punctuation (. -> ।, .. -> ., ... -> ...)
 * - Ranked alternative transliterations combining rule-engine output with [AvroDictionary]
 */
class AvroPhoneticEngine {

    private enum class TokenType {
        NONE,
        CONSONANT,
        VOWEL,
        MODIFIER, // ং ঃ ঁ ৎ (does not take kar or auto-hasanta after it)
        PUNCTUATION,
        DIGIT
    }

    private data class Match(
        val consumed: Int,
        val output: String,
        val type: TokenType,
        val allowAutoHasantaBefore: Boolean = true,
        val suppressesNextHasanta: Boolean = false
    )

    /**
     * Transliterates a full Roman string (can contain multiple words, spaces, punctuation, newlines).
     */
    fun transliterateText(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder()
        val token = StringBuilder()
        for (ch in input) {
            if (isWordChar(ch)) {
                token.append(ch)
            } else {
                if (token.isNotEmpty()) {
                    sb.append(transliterateWord(token.toString()).primary)
                    token.setLength(0)
                }
                sb.append(transliteratePunctuationOrDigit(ch))
            }
        }
        if (token.isNotEmpty()) {
            sb.append(transliterateWord(token.toString()).primary)
        }
        return sb.toString()
    }

    /**
     * Transliterates a single Roman Avro word and returns the top Bangla candidate
     * along with alternative transliteration options for the suggestion strip.
     */
    fun transliterateWord(roman: String): AvroResult {
        if (roman.isEmpty()) return AvroResult("", emptyList())

        val ruleOutput = parsePhoneticRules(roman)
        val lower = roman.lowercase()
        val dictEntries = AvroDictionary.exactWords[lower]
        val altCandidates = LinkedHashSet<String>()

        // If the user explicitly used Avro case-sensitive overrides (like T, D, N, O, I, U, Z, Sh, Ng, NG)
        // prioritize exact rule output when it differs meaningfully from lowercase dictionary entry,
        // unless the uppercase was purely initial auto-capitalization (e.g., "Ami", "Bangla").
        val hasInternalAvroCase = roman.drop(1).any { it.isUpperCase() } ||
            roman.firstOrNull() in setOf('T', 'D', 'N', 'O', 'I', 'U', 'S', 'R', 'Z', 'G')

        if (dictEntries != null && !hasInternalAvroCase) {
            dictEntries.forEach { altCandidates.add(it) }
            if (ruleOutput.isNotEmpty()) altCandidates.add(ruleOutput)
        } else {
            if (ruleOutput.isNotEmpty()) altCandidates.add(ruleOutput)
            dictEntries?.forEach { altCandidates.add(it) }
        }

        // Generate helpful phonetic variants (e.g., trailing 'o' -> ো variant, 'i' -> ী variant, 'ch' -> ছ variant)
        generatePhoneticVariants(roman, ruleOutput).forEach { variant ->
            if (variant.isNotEmpty()) altCandidates.add(variant)
        }

        val ordered = altCandidates.toList()
        val primary = ordered.firstOrNull() ?: ruleOutput
        val alternatives = ordered.drop(1).take(4)
        return AvroResult(primary = primary, alternatives = alternatives)
    }

    /**
     * Core deterministic Avro Phonetic rule parser.
     */
    fun parsePhoneticRules(rawInput: String): String {
        if (rawInput.isEmpty()) return ""
        val input = normalizeCaseForAvro(rawInput)
        val out = StringBuilder()
        var i = 0
        var lastType = TokenType.NONE
        var suppressNextHasanta = false
        val n = input.length

        while (i < n) {
            // Check special multi-char punctuation first
            if (input.startsWith("...", i)) {
                out.append("...")
                i += 3
                lastType = TokenType.PUNCTUATION
                suppressNextHasanta = true
                continue
            }
            if (input.startsWith("..", i)) {
                out.append(".")
                i += 2
                lastType = TokenType.PUNCTUATION
                suppressNextHasanta = true
                continue
            }
            if (input.startsWith("`", i)) {
                // Backtick forces break / ends conjunct without emitting character
                i += 1
                lastType = TokenType.NONE
                suppressNextHasanta = true
                continue
            }
            if (input.startsWith(",,", i)) {
                // Explicit hasanta (্) in Avro
                out.append('\u09CD')
                i += 2
                lastType = TokenType.NONE
                suppressNextHasanta = true
                continue
            }

            val afterConsonant = lastType == TokenType.CONSONANT
            val match = matchLongestRule(input, i, afterConsonant)
            if (match != null) {
                if (afterConsonant &&
                    match.type == TokenType.CONSONANT &&
                    match.allowAutoHasantaBefore &&
                    !suppressNextHasanta
                ) {
                    out.append('\u09CD') // Insert hasanta (্) for conjunct / phola / ref
                }
                out.append(match.output)
                i += match.consumed
                lastType = match.type
                suppressNextHasanta = match.suppressesNextHasanta
            } else {
                val ch = input[i]
                out.append(transliteratePunctuationOrDigit(ch))
                i += 1
                lastType = if (ch.isDigit()) TokenType.DIGIT else TokenType.PUNCTUATION
                suppressNextHasanta = true
            }
        }
        return out.toString()
    }

    private fun matchLongestRule(input: String, pos: Int, afterConsonant: Boolean): Match? {
        val remaining = input.length - pos

        // 4-char rules
        if (remaining >= 4) {
            when (input.substring(pos, pos + 4)) {
                "ngkh" -> return Match(4, "ঙ্খ", TokenType.CONSONANT)
                "nggh" -> return Match(4, "ঙ্ঘ", TokenType.CONSONANT)
                "chhh" -> return Match(4, "ছ", TokenType.CONSONANT)
            }
        }

        // 3-char rules
        if (remaining >= 3) {
            when (input.substring(pos, pos + 3)) {
                "rri" -> return if (afterConsonant) {
                    Match(3, "\u09C3", TokenType.VOWEL) // ৃ (ri-kar)
                } else {
                    Match(3, "ঋ", TokenType.VOWEL)
                }
                "kkh" -> return Match(3, "ক্ষ", TokenType.CONSONANT)
                "kSh" -> return Match(3, "ক্ষ", TokenType.CONSONANT)
                "ksh" -> return Match(3, "ক্ষ", TokenType.CONSONANT)
                "chh" -> return Match(3, "ছ", TokenType.CONSONANT)
                "ngg" -> return Match(3, "ঙ্গ", TokenType.CONSONANT)
                "ngk" -> return Match(3, "ঙ্ক", TokenType.CONSONANT)
                "jNG" -> return Match(3, "জ্ঞ", TokenType.CONSONANT)
                "Ngk" -> return Match(3, "ঙ্ক", TokenType.CONSONANT)
                "Ngg" -> return Match(3, "ঙ্গ", TokenType.CONSONANT)
                "shh" -> return Match(3, "ষ", TokenType.CONSONANT)
                "nch" -> return Match(3, "ঞ্চ", TokenType.CONSONANT)
                "njh" -> return Match(3, "ঞ্ঝ", TokenType.CONSONANT)
            }
        }

        // 2-char rules
        if (remaining >= 2) {
            val sub2 = input.substring(pos, pos + 2)
            when (sub2) {
                // Special Diphthongs / Long Vowels
                "OI" -> return vowelMatch(2, "ঐ", "\u09C8", afterConsonant)
                "oi" -> return vowelMatch(2, "ঐ", "\u09C8", afterConsonant)
                "OU" -> return vowelMatch(2, "ঔ", "\u09CC", afterConsonant)
                "ou" -> return vowelMatch(2, "ঔ", "\u09CC", afterConsonant)
                "aa" -> return vowelMatch(2, "আ", "\u09BE", afterConsonant)
                "ee" -> return vowelMatch(2, "ঈ", "\u09C0", afterConsonant)
                "ii" -> return vowelMatch(2, "ঈ", "\u09C0", afterConsonant)
                "oo" -> return vowelMatch(2, "উ", "\u09C1", afterConsonant)
                "uu" -> return vowelMatch(2, "ঊ", "\u09C2", afterConsonant)

                // Khanda Ta (ৎ)
                "t`" -> return Match(2, "ৎ", TokenType.MODIFIER, allowAutoHasantaBefore = false, suppressesNextHasanta = true)
                "t\"" -> return Match(2, "ৎ", TokenType.MODIFIER, allowAutoHasantaBefore = false, suppressesNextHasanta = true)

                // Consonants (2-char)
                "kh" -> return Match(2, "খ", TokenType.CONSONANT)
                "gh" -> return Match(2, "ঘ", TokenType.CONSONANT)
                "Ng" -> return Match(2, "ঙ", TokenType.CONSONANT)
                "NG" -> return Match(2, "ঞ", TokenType.CONSONANT)
                "ng" -> {
                    // In Avro: "ng" -> ং (anusvara) unless immediately followed by vowel where ঙ is natural
                    val nextChar = input.getOrNull(pos + 2)
                    return if (nextChar != null && isAvroVowel(nextChar)) {
                        Match(2, "ঙ", TokenType.CONSONANT, allowAutoHasantaBefore = false)
                    } else {
                        Match(2, "ং", TokenType.MODIFIER, allowAutoHasantaBefore = false, suppressesNextHasanta = true)
                    }
                }
                "ch" -> return Match(2, "চ", TokenType.CONSONANT)
                "jh" -> return Match(2, "ঝ", TokenType.CONSONANT)
                "Th" -> return Match(2, "ঠ", TokenType.CONSONANT)
                "Dh" -> return Match(2, "ঢ", TokenType.CONSONANT)
                "th" -> return Match(2, "থ", TokenType.CONSONANT)
                "dh" -> return Match(2, "ধ", TokenType.CONSONANT)
                "ph" -> return Match(2, "ফ", TokenType.CONSONANT)
                "bh" -> return Match(2, "ভ", TokenType.CONSONANT)
                "sh" -> return Match(2, "শ", TokenType.CONSONANT)
                "Sh" -> return Match(2, "ষ", TokenType.CONSONANT)
                "Rh" -> return Match(2, "ঢ়", TokenType.CONSONANT)
                "rh" -> return Match(2, "ঢ়", TokenType.CONSONANT)
                "rr" -> {
                    // Ref before consonant, otherwise র
                    val nextChar = input.getOrNull(pos + 2)
                    return if (nextChar != null && !isAvroVowel(nextChar) && nextChar.isLetter()) {
                        Match(2, "র", TokenType.CONSONANT)
                    } else {
                        Match(2, "র", TokenType.CONSONANT)
                    }
                }
            }
        }

        // 1-char rules
        val ch = input[pos]
        return when (ch) {
            // Vowels
            'a' -> vowelMatch(1, "আ", "\u09BE", afterConsonant)
            'A' -> vowelMatch(1, "আ", "\u09BE", afterConsonant)
            'i' -> vowelMatch(1, "ই", "\u09BF", afterConsonant)
            'I' -> vowelMatch(1, "ঈ", "\u09C0", afterConsonant)
            'u' -> vowelMatch(1, "উ", "\u09C1", afterConsonant)
            'U' -> vowelMatch(1, "ঊ", "\u09C2", afterConsonant)
            'e' -> vowelMatch(1, "এ", "\u09C7", afterConsonant)
            'E' -> vowelMatch(1, "এ", "\u09C7", afterConsonant)
            'O' -> vowelMatch(1, "ও", "\u09CB", afterConsonant)
            'o' -> {
                if (afterConsonant) {
                    // Inherent vowel অ in Avro -> emits nothing, ends consonant cluster!
                    Match(1, "", TokenType.VOWEL)
                } else {
                    Match(1, "অ", TokenType.VOWEL)
                }
            }

            // Consonants
            'k' -> Match(1, "ক", TokenType.CONSONANT)
            'g' -> Match(1, "গ", TokenType.CONSONANT)
            'c' -> Match(1, "চ", TokenType.CONSONANT)
            'C' -> Match(1, "ছ", TokenType.CONSONANT)
            'j' -> Match(1, "জ", TokenType.CONSONANT)
            'J' -> Match(1, "ঝ", TokenType.CONSONANT)
            'T' -> Match(1, "ট", TokenType.CONSONANT)
            'D' -> Match(1, "ড", TokenType.CONSONANT)
            'N' -> Match(1, "ণ", TokenType.CONSONANT)
            't' -> Match(1, "ত", TokenType.CONSONANT)
            'd' -> Match(1, "দ", TokenType.CONSONANT)
            'n' -> Match(1, "ন", TokenType.CONSONANT)
            'p' -> Match(1, "প", TokenType.CONSONANT)
            'f' -> Match(1, "ফ", TokenType.CONSONANT)
            'b' -> Match(1, "ব", TokenType.CONSONANT)
            'v' -> Match(1, "ভ", TokenType.CONSONANT)
            'm' -> Match(1, "ম", TokenType.CONSONANT)
            'z' -> Match(1, "য", TokenType.CONSONANT)
            'Z' -> {
                // Jo-phola (্য) after consonant, else য
                if (afterConsonant) {
                    Match(1, "\u09CD\u09AF", TokenType.CONSONANT, allowAutoHasantaBefore = false)
                } else {
                    Match(1, "য", TokenType.CONSONANT)
                }
            }
            'r' -> Match(1, "র", TokenType.CONSONANT)
            'R' -> Match(1, "ড়", TokenType.CONSONANT)
            'l' -> Match(1, "ল", TokenType.CONSONANT)
            'S' -> Match(1, "শ", TokenType.CONSONANT)
            's' -> Match(1, "স", TokenType.CONSONANT)
            'h' -> Match(1, "হ", TokenType.CONSONANT)
            'y' -> {
                // 'y' after consonant forms jo-phola (্য) or য় after vowel
                if (afterConsonant) {
                    Match(1, "\u09CD\u09AF", TokenType.CONSONANT, allowAutoHasantaBefore = false)
                } else {
                    Match(1, "য়", TokenType.CONSONANT)
                }
            }
            'Y' -> Match(1, "য়", TokenType.CONSONANT)
            'w' -> {
                // Bo-phola (্ব) after consonant, else ও / ব
                if (afterConsonant) {
                    Match(1, "\u09CD\u09AC", TokenType.CONSONANT, allowAutoHasantaBefore = false)
                } else {
                    Match(1, "ও", TokenType.VOWEL)
                }
            }
            'q' -> Match(1, "ক", TokenType.CONSONANT)
            'x' -> Match(1, "ক্স", TokenType.CONSONANT)

            // Modifiers & Signs
            '^' -> Match(1, "\u0981", TokenType.MODIFIER, allowAutoHasantaBefore = false, suppressesNextHasanta = true) // ঁ
            ':' -> Match(1, "\u0983", TokenType.MODIFIER, allowAutoHasantaBefore = false, suppressesNextHasanta = true) // ঃ

            // Punctuation & Bangla digits
            '.' -> Match(1, "।", TokenType.PUNCTUATION, allowAutoHasantaBefore = false, suppressesNextHasanta = true)
            '$' -> Match(1, "৳", TokenType.PUNCTUATION, allowAutoHasantaBefore = false, suppressesNextHasanta = true)
            in '0'..'9' -> Match(
                1,
                ('\u09E6' + (ch - '0')).toString(),
                TokenType.DIGIT,
                allowAutoHasantaBefore = false,
                suppressesNextHasanta = true
            )
            else -> null
        }
    }

    private fun vowelMatch(
        consumed: Int,
        independent: String,
        kar: String,
        afterConsonant: Boolean
    ): Match {
        return Match(
            consumed = consumed,
            output = if (afterConsonant) kar else independent,
            type = TokenType.VOWEL
        )
    }

    /**
     * Generates natural Bengali phonetic alternatives for the suggestion bar
     * (e.g., final o-kar vs inherent o, long vs short vowel, ch -> ছ vs চ, s -> শ vs স).
     */
    private fun generatePhoneticVariants(roman: String, baseRule: String): List<String> {
        val variants = mutableListOf<String>()
        if (roman.endsWith("o") && roman.length >= 2 && !roman.endsWith("oo")) {
            val withFinalO = parsePhoneticRules(roman.dropLast(1) + "O")
            if (withFinalO != baseRule) variants.add(withFinalO)
        }
        if (roman.contains("ch") && !roman.contains("chh")) {
            val withChh = parsePhoneticRules(roman.replaceFirst("ch", "chh"))
            if (withChh != baseRule) variants.add(withChh)
        }
        if (roman.endsWith("i") && roman.length >= 2) {
            val withLongI = parsePhoneticRules(roman.dropLast(1) + "I")
            if (withLongI != baseRule) variants.add(withLongI)
        }
        if (roman.startsWith("s") && !roman.startsWith("sh")) {
            val withSh = parsePhoneticRules("sh" + roman.drop(1))
            if (withSh != baseRule) variants.add(withSh)
        }
        return variants
    }

    /**
     * Only keep uppercase for letters that carry distinct phonetic meaning in Avro.
     * Other uppercase letters (like capital A, B, K, M, P, etc. from Shift) normalize to lowercase.
     */
    private fun normalizeCaseForAvro(input: String): String {
        val caseSensitive = setOf('T', 'D', 'N', 'O', 'I', 'U', 'S', 'R', 'Z', 'G', 'C', 'J', 'Y')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch.isUpperCase() && ch !in caseSensitive) {
                sb.append(ch.lowercaseChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun isAvroVowel(ch: Char): Boolean =
        ch in setOf('a', 'A', 'e', 'E', 'i', 'I', 'o', 'O', 'u', 'U')

    private fun isWordChar(ch: Char): Boolean =
        ch.isLetter() || ch == '^' || ch == ':' || ch == '`'

    private fun transliteratePunctuationOrDigit(ch: Char): String = when (ch) {
        '.' -> "।"
        '$' -> "৳"
        in '0'..'9' -> ('\u09E6' + (ch - '0')).toString()
        else -> ch.toString()
    }
}
