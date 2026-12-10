package com.example.engine.smartpaste

/**
 * Unicode-safe grapheme cluster segmenter tailored for multilingual text,
 * Bangla Unicode (combining kars, nukta, chandrabindu, and hasanta-joined conjuncts),
 * and complex multi-codepoint emoji sequences (ZWJ, skin-tone modifiers, flags, VS16).
 *
 * Guarantees that Smart Paste never splits a Bangla conjunct (যুক্তাক্ষর),
 * vowel sign (কার), or multi-codepoint emoji across separate InputConnection commits.
 */
object GraphemeSegmenter {

    /**
     * Splits [text] into indivisible visual clusters safe for progressive insertion.
     * Normalizes CRLF (`\r\n`) to `\n` for reliable multiline InputConnection commits.
     */
    fun segment(text: String): List<String> {
        if (text.isEmpty()) return emptyList()
        val normalized = text.replace("\r\n", "\n").replace("\r", "\n")
        val codePoints = toCodePoints(normalized)
        val clusters = mutableListOf<String>()
        var i = 0
        val n = codePoints.size

        while (i < n) {
            val cluster = StringBuilder()
            val first = codePoints[i]
            cluster.appendCodePoint(first)
            i++

            // Handle Regional Indicator pairs (flags like 🇧🇩, 🇺🇸)
            if (isRegionalIndicator(first) && i < n && isRegionalIndicator(codePoints[i])) {
                cluster.appendCodePoint(codePoints[i])
                i++
                clusters.add(cluster.toString())
                continue
            }

            // Extend cluster for combining marks, Bangla virama/hasanta conjuncts, ZWJ, VS16, skin tones
            var previous = first
            while (i < n) {
                val curr = codePoints[i]
                val shouldAttach = when {
                    // Combining marks, Bangla kars, chandrabindu, bisarga, nukta, keycap enclosing
                    isCombiningOrDependentMark(curr) -> true
                    // Variation selectors (FE0E/FE0F) & skin tone modifiers
                    isVariationSelector(curr) || isEmojiModifier(curr) -> true
                    // ZWJ / ZWNJ stays attached and pulls the next base character too
                    curr == 0x200D || curr == 0x200C -> true
                    // Character immediately after ZWJ stays in the same emoji / Bangla cluster
                    previous == 0x200D -> true
                    // Bangla Hasanta / Virama (্ = U+09CD): joins the following Bangla consonant into one conjunct
                    curr == 0x09CD -> true
                    previous == 0x09CD && isBanglaConsonantOrLetter(curr) -> true
                    // Emoji tag sequences (e.g. subdivision flags)
                    curr in 0xE0020..0xE007F -> true
                    else -> false
                }
                if (shouldAttach) {
                    cluster.appendCodePoint(curr)
                    previous = curr
                    i++
                } else {
                    break
                }
            }
            clusters.add(cluster.toString())
        }
        return clusters
    }

    fun countWords(text: String): Int {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return 0
        return trimmed.split(Regex("\\s+")).count { it.isNotEmpty() }
    }

    private fun toCodePoints(text: String): IntArray {
        val list = ArrayList<Int>(text.length)
        var i = 0
        while (i < text.length) {
            val cp = Character.codePointAt(text, i)
            list.add(cp)
            i += Character.charCount(cp)
        }
        return list.toIntArray()
    }

    private fun isRegionalIndicator(cp: Int): Boolean = cp in 0x1F1E6..0x1F1FF

    private fun isVariationSelector(cp: Int): Boolean = cp in 0xFE00..0xFE0F

    private fun isEmojiModifier(cp: Int): Boolean = cp in 0x1F3FB..0x1F3FF

    private fun isBanglaConsonantOrLetter(cp: Int): Boolean = cp in 0x0985..0x09B9 || cp in 0x09DC..0x09DF

    private fun isCombiningOrDependentMark(cp: Int): Boolean {
        val type = Character.getType(cp)
        if (type == Character.NON_SPACING_MARK.toInt() ||
            type == Character.COMBINING_SPACING_MARK.toInt() ||
            type == Character.ENCLOSING_MARK.toInt()
        ) {
            return true
        }
        // Explicit Bangla dependent vowel signs (কার) & modifiers
        return cp in 0x0981..0x0983 ||
            cp == 0x09BC ||
            cp in 0x09BE..0x09CC ||
            cp == 0x09D7 ||
            cp in 0x09E2..0x09E3
    }
}
