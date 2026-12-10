package com.example.engine.suggestion

import com.example.core.model.KeyboardLanguage
import com.example.core.model.SuggestionCandidate
import com.example.engine.avro.AvroDictionary
import com.example.engine.avro.AvroPhoneticEngine
import kotlin.math.abs
import kotlin.math.min

/**
 * Multilingual suggestion, autocorrect, word completion, next-word prediction,
 * frequent phrase, and emoji suggestion engine for English and Bangla Avro.
 */
class SuggestionEngine(
    private val avroEngine: AvroPhoneticEngine = AvroPhoneticEngine()
) {
    private val englishCommonWords: List<String> = listOf(
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "I",
        "it", "for", "not", "on", "with", "he", "as", "you", "do", "at",
        "this", "but", "his", "by", "from", "they", "we", "say", "her", "she",
        "or", "an", "will", "my", "one", "all", "would", "there", "their", "what",
        "so", "up", "out", "if", "about", "who", "get", "which", "go", "me",
        "when", "make", "can", "like", "time", "no", "just", "him", "know", "take",
        "people", "into", "year", "your", "good", "some", "could", "them", "see", "other",
        "than", "then", "now", "look", "only", "come", "its", "over", "think", "also",
        "back", "after", "use", "two", "how", "our", "work", "first", "well", "way",
        "even", "new", "want", "because", "any", "these", "give", "day", "most", "us",
        "hello", "thanks", "thank", "please", "sorry", "morning", "evening", "night",
        "today", "tomorrow", "yesterday", "always", "never", "maybe", "really", "great",
        "awesome", "beautiful", "happy", "love", "friend", "friends", "family", "home",
        "message", "typing", "keyboard", "paste", "smart", "write", "writing", "letter",
        "meeting", "schedule", "project", "update", "ready", "almost", "there", "soon",
        "welcome", "congratulations", "wonderful", "perfect", "definitely", "probably",
        "interesting", "important", "together", "understand", "remember", "question",
        "answer", "everything", "something", "nothing", "everyone", "someone", "anyone",
        "between", "through", "without", "before", "around", "during", "however",
        "already", "still", "should", "might", "must", "where", "while", "world",
        "music", "coffee", "water", "lunch", "dinner", "weekend", "weather", "picture"
    )

    private val englishTypoCorrections: Map<String, String> = mapOf(
        "teh" to "the",
        "adn" to "and",
        "taht" to "that",
        "wiht" to "with",
        "recieve" to "receive",
        "beleive" to "believe",
        "becuase" to "because",
        "definately" to "definitely",
        "seperate" to "separate",
        "occured" to "occurred",
        "untill" to "until",
        "thier" to "their",
        "freind" to "friend",
        "wierd" to "weird",
        "tommorow" to "tomorrow",
        "tomorow" to "tomorrow",
        "dont" to "don't",
        "cant" to "can't",
        "wont" to "won't",
        "didnt" to "didn't",
        "doesnt" to "doesn't",
        "isnt" to "isn't",
        "arent" to "aren't",
        "wasnt" to "wasn't",
        "werent" to "weren't",
        "havent" to "haven't",
        "hasnt" to "hasn't",
        "im" to "I'm",
        "ive" to "I've",
        "ill" to "I'll",
        "id" to "I'd",
        "youre" to "you're",
        "theyre" to "they're",
        "weve" to "we've",
        "thats" to "that's",
        "whats" to "what's",
        "heres" to "here's",
        "theres" to "there's",
        "lets" to "let's",
        "helol" to "hello",
        "helo" to "hello",
        "thnaks" to "thanks",
        "thx" to "thanks",
        "plz" to "please",
        "pls" to "please",
        "beutiful" to "beautiful",
        "beautifull" to "beautiful",
        "languge" to "language",
        "keybord" to "keyboard",
        "mesage" to "message"
    )

    private val englishBigrams: Map<String, List<String>> = mapOf(
        "i" to listOf("am", "have", "will", "think", "love"),
        "i'm" to listOf("doing", "here", "ready", "sorry", "happy"),
        "how" to listOf("are", "do", "much", "is", "about"),
        "are" to listOf("you", "we", "they", "going"),
        "thank" to listOf("you", "goodness"),
        "thanks" to listOf("a lot", "so much", "again"),
        "good" to listOf("morning", "night", "afternoon", "idea", "luck"),
        "see" to listOf("you", "that", "what", "how"),
        "you" to listOf("are", "can", "have", "know", "soon"),
        "on" to listOf("my way", "the", "time", "Monday"),
        "let" to listOf("me know", "us", "me"),
        "looking" to listOf("forward", "for", "at"),
        "please" to listOf("let me know", "check", "send", "help"),
        "have" to listOf("a great", "you", "to", "been"),
        "happy" to listOf("birthday", "to help", "new year"),
        "best" to listOf("regards", "wishes", "friend"),
        "nice" to listOf("to meet", "work", "day")
    )

    private val banglaBigrams: Map<String, List<String>> = mapOf(
        "আমি" to listOf("ভালো", "বাংলা", "তোমাকে", "এখন", "আছি"),
        "কেমন" to listOf("আছো", "আছেন", "লাগছে", "হয়েছে"),
        "ভালো" to listOf("আছি", "লাগে", "থেকো", "কাজ"),
        "শুভ" to listOf("সকাল", "রাত্রি", "জন্মদিন", "নববর্ষ"),
        "আমার" to listOf("সোনার", "নাম", "মনে", "কাছে"),
        "তোমার" to listOf("নাম", "খবর", "সাথে", "জন্য"),
        "বাংলা" to listOf("ভাষা", "লিখছি", "দেশ", "কবিতা"),
        "বাংলাদেশ" to listOf("আমার", "একটি", "সুন্দর"),
        "ধন্যবাদ" to listOf("আপনাকে", "তোমাকে", "ভাই", "বন্ধু"),
        "তুমি" to listOf("কেমন", "কোথায়", "কি", "আমার"),
        "আপনি" to listOf("কেমন", "কোথায়", "ভালো"),
        "আসসালামু" to listOf("আলাইকুম"),
        "অনেক" to listOf("ধন্যবাদ", "সুন্দর", "ভালো", "দিন"),
        "খুব" to listOf("সুন্দর", "ভালো", "খুশি", "দরকার")
    )

    private val emojiTriggers: Map<String, String> = mapOf(
        "love" to "❤️",
        "ভালোবাসি" to "❤️",
        "ভালোবাসা" to "❤️",
        "happy" to "😊",
        "খুশি" to "😊",
        "thanks" to "🙏",
        "thank" to "🙏",
        "ধন্যবাদ" to "🙏",
        "fire" to "🔥",
        "congratulations" to "🎉",
        "birthday" to "🎂",
        "জন্মদিন" to "🎂",
        "morning" to "🌅",
        "সকাল" to "🌅",
        "night" to "🌙",
        "রাত" to "🌙",
        "coffee" to "☕",
        "চা" to "☕",
        "rain" to "🌧️",
        "বৃষ্টি" to "🌧️",
        "flower" to "🌸",
        "ফুল" to "🌸",
        "bangladesh" to "🇧🇩",
        "বাংলাদেশ" to "🇧🇩",
        "smile" to "😄",
        "sad" to "😢",
        "sorry" to "😔",
        "ok" to "👌",
        "great" to "👏"
    )

    private val defaultEnglishStarters = listOf("I", "Hello", "Thanks", "Good morning")
    private val defaultBanglaStarters = listOf("আমি", "কেমন", "ধন্যবাদ", "শুভ সকাল")

    fun suggest(
        language: KeyboardLanguage,
        composingWord: String,
        previousWord: String,
        personalWords: List<String>,
        autocorrectEnabled: Boolean,
        nextWordEnabled: Boolean
    ): List<SuggestionCandidate> {
        return when (language) {
            KeyboardLanguage.ENGLISH -> suggestEnglish(
                composing = composingWord,
                previousWord = previousWord,
                personalWords = personalWords,
                autocorrectEnabled = autocorrectEnabled,
                nextWordEnabled = nextWordEnabled
            )
            KeyboardLanguage.BANGLA_AVRO -> suggestBanglaAvro(
                romanComposing = composingWord,
                previousWord = previousWord,
                personalWords = personalWords,
                nextWordEnabled = nextWordEnabled
            )
        }
    }

    /**
     * Returns an automatic replacement when user presses Space/Punctuation on an English word.
     */
    fun autoCorrectEnglishWord(word: String, autocorrectEnabled: Boolean): String {
        if (!autocorrectEnabled || word.length < 2) return word
        val lower = word.lowercase()
        val direct = englishTypoCorrections[lower]
        if (direct != null) {
            return matchCapitalization(word, direct)
        }
        return word
    }

    private fun suggestEnglish(
        composing: String,
        previousWord: String,
        personalWords: List<String>,
        autocorrectEnabled: Boolean,
        nextWordEnabled: Boolean
    ): List<SuggestionCandidate> {
        if (composing.isBlank()) {
            if (!nextWordEnabled) return emptyList()
            val prevKey = previousWord.trim().lowercase()
            val predictions = englishBigrams[prevKey] ?: defaultEnglishStarters
            return predictions.take(4).mapIndexed { index, text ->
                SuggestionCandidate(text = text, isPrimary = index == 0)
            }
        }

        val results = LinkedHashMap<String, SuggestionCandidate>()
        val lower = composing.lowercase()

        // 1. Direct autocorrect typo match
        if (autocorrectEnabled) {
            englishTypoCorrections[lower]?.let { fixed ->
                val cased = matchCapitalization(composing, fixed)
                results[cased.lowercase()] = SuggestionCandidate(
                    text = cased,
                    isPrimary = true,
                    isCorrection = true
                )
            }
        }

        // 2. Exact typed word always offered if not overridden
        if (!results.containsKey(lower)) {
            results[lower] = SuggestionCandidate(text = composing, isPrimary = results.isEmpty())
        }

        // 3. Personal dictionary prefix completions
        personalWords
            .filter { it.startsWith(lower, ignoreCase = true) && !it.equals(composing, ignoreCase = true) }
            .take(2)
            .forEach { word ->
                val cased = matchCapitalization(composing, word)
                results.putIfAbsent(cased.lowercase(), SuggestionCandidate(text = cased))
            }

        // 4. Built-in dictionary prefix completions
        englishCommonWords
            .filter { it.startsWith(lower, ignoreCase = true) && !it.equals(composing, ignoreCase = true) }
            .take(3)
            .forEach { word ->
                val cased = matchCapitalization(composing, word)
                results.putIfAbsent(cased.lowercase(), SuggestionCandidate(text = cased))
            }

        // 5. Fuzzy spelling correction for length >= 3
        if (autocorrectEnabled && composing.length >= 3 && results.size < 4) {
            val fuzzy = findClosestEnglishWord(lower)
            if (fuzzy != null && !results.containsKey(fuzzy.lowercase())) {
                val cased = matchCapitalization(composing, fuzzy)
                results[cased.lowercase()] = SuggestionCandidate(text = cased, isCorrection = true)
            }
        }

        // 6. Contextual emoji chip
        emojiTriggers[lower]?.let { emoji ->
            results[emoji] = SuggestionCandidate(text = emoji, isEmoji = true)
        }

        return results.values.take(5)
    }

    private fun suggestBanglaAvro(
        romanComposing: String,
        previousWord: String,
        personalWords: List<String>,
        nextWordEnabled: Boolean
    ): List<SuggestionCandidate> {
        if (romanComposing.isBlank()) {
            if (!nextWordEnabled) return emptyList()
            val prevKey = previousWord.trim()
            val predictions = banglaBigrams[prevKey] ?: defaultBanglaStarters
            return predictions.take(4).mapIndexed { index, text ->
                SuggestionCandidate(text = text, isPrimary = index == 0)
            }
        }

        val avro = avroEngine.transliterateWord(romanComposing)
        val results = LinkedHashMap<String, SuggestionCandidate>()

        // 1. Primary Avro transliteration
        if (avro.primary.isNotEmpty()) {
            results[avro.primary] = SuggestionCandidate(
                text = avro.primary,
                isPrimary = true,
                subtitle = romanComposing
            )
        }

        // 2. Alternative transliterations
        avro.alternatives.forEach { alt ->
            results.putIfAbsent(alt, SuggestionCandidate(text = alt))
        }

        // 3. Dictionary prefix completions in Bangla
        AvroDictionary.prefixCompletions(romanComposing, limit = 3).forEach { completion ->
            results.putIfAbsent(completion, SuggestionCandidate(text = completion))
        }

        // 4. Personal dictionary Bangla matches
        personalWords
            .filter { it.startsWith(avro.primary) && it != avro.primary }
            .take(2)
            .forEach { word ->
                results.putIfAbsent(word, SuggestionCandidate(text = word))
            }

        // 5. Contextual emoji chip
        emojiTriggers[avro.primary]?.let { emoji ->
            results.putIfAbsent(emoji, SuggestionCandidate(text = emoji, isEmoji = true))
        }

        return results.values.take(5)
    }

    private fun findClosestEnglishWord(input: String): String? {
        var best: String? = null
        var bestDist = 2 // Max edit distance of 1–2 for fast responsive autocorrect
        for (candidate in englishCommonWords) {
            if (abs(candidate.length - input.length) > 2) continue
            val dist = levenshtein(input, candidate.lowercase())
            if (dist in 1 until bestDist) {
                bestDist = dist
                best = candidate
            } else if (dist == 1 && best == null) {
                best = candidate
                bestDist = 1
            }
        }
        return best
    }

    private fun levenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        val dp = IntArray(n + 1) { it }
        for (i in 1..m) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..n) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[n]
    }

    private fun matchCapitalization(source: String, target: String): String {
        if (source.isEmpty() || target.isEmpty()) return target
        return when {
            source.length > 1 && source.all { !it.isLetter() || it.isUpperCase() } -> target.uppercase()
            source[0].isUpperCase() -> target.replaceFirstChar { it.uppercaseChar() }
            else -> target
        }
    }
}
