package com.example.ime

data class EmojiItem(
    val emoji: String,
    val keywords: String
)

enum class EmojiCategory(val label: String, val icon: String) {
    RECENT("Recent", "🕘"),
    SMILEYS("Smileys", "😊"),
    GESTURES("Gestures", "👋"),
    HEARTS("Hearts", "❤️"),
    NATURE("Nature", "🌿"),
    FOOD("Food", "☕"),
    OBJECTS("Objects", "✨"),
    SYMBOLS("Symbols", "🇧🇩")
}

object EmojiCatalog {

    val byCategory: Map<EmojiCategory, List<EmojiItem>> = mapOf(
        EmojiCategory.SMILEYS to listOf(
            EmojiItem("😀", "grin happy smile হাসি"),
            EmojiItem("😃", "smile joy happy খুশি"),
            EmojiItem("😄", "laugh smile happy"),
            EmojiItem("😁", "beam grin"),
            EmojiItem("😆", "laugh lol"),
            EmojiItem("😅", "sweat relief"),
            EmojiItem("😂", "tears joy laugh lol"),
            EmojiItem("🤣", "rofl laugh"),
            EmojiItem("😊", "blush smile happy ভালো"),
            EmojiItem("😇", "angel innocent"),
            EmojiItem("🙂", "slight smile ok"),
            EmojiItem("😉", "wink"),
            EmojiItem("😌", "relieved calm"),
            EmojiItem("😍", "heart eyes love ভালোবাসা"),
            EmojiItem("🥰", "love hearts adore ভালোবাসি"),
            EmojiItem("😘", "kiss love"),
            EmojiItem("😋", "yum tasty"),
            EmojiItem("😎", "cool sunglasses"),
            EmojiItem("🤩", "star struck wow"),
            EmojiItem("🥳", "party birthday জন্মদিন"),
            EmojiItem("🤔", "thinking hmm"),
            EmojiItem("🤗", "hug warm"),
            EmojiItem("😴", "sleep tired রাত"),
            EmojiItem("😢", "cry sad দুঃখ"),
            EmojiItem("😭", "sob cry"),
            EmojiItem("😔", "pensive sorry দুঃখিত"),
            EmojiItem("😤", "triumph huff"),
            EmojiItem("😮", "wow surprised"),
            EmojiItem("🥺", "pleading cute"),
            EmojiItem("🤓", "nerd study")
        ),
        EmojiCategory.GESTURES to listOf(
            EmojiItem("👋", "wave hello hi salam সালাম"),
            EmojiItem("🙏", "pray thanks please dhonnobad ধন্যবাদ"),
            EmojiItem("👍", "thumbs up ok good ভালো"),
            EmojiItem("👎", "thumbs down"),
            EmojiItem("👏", "clap applause great"),
            EmojiItem("🙌", "celebrate praise"),
            EmojiItem("🤝", "handshake deal friend বন্ধু"),
            EmojiItem("👌", "ok perfect ঠিক"),
            EmojiItem("✌️", "peace victory"),
            EmojiItem("🤞", "fingers crossed luck"),
            EmojiItem("💪", "strong muscle power শক্তি"),
            EmojiItem("🫶", "heart hands love"),
            EmojiItem("✍️", "writing pen type লেখা"),
            EmojiItem("🫡", "salute respect"),
            EmojiItem("👆", "point up"),
            EmojiItem("👇", "point down"),
            EmojiItem("👉", "point right"),
            EmojiItem("👈", "point left")
        ),
        EmojiCategory.HEARTS to listOf(
            EmojiItem("❤️", "red heart love ভালোবাসি"),
            EmojiItem("🧡", "orange heart"),
            EmojiItem("💛", "yellow heart gold"),
            EmojiItem("💚", "green heart"),
            EmojiItem("💙", "blue heart"),
            EmojiItem("💜", "purple heart"),
            EmojiItem("🤍", "white heart pure"),
            EmojiItem("🖤", "black heart"),
            EmojiItem("💖", "sparkling heart"),
            EmojiItem("💝", "ribbon heart gift"),
            EmojiItem("💞", "revolving hearts"),
            EmojiItem("💌", "love letter"),
            EmojiItem("🌸", "cherry blossom flower ফুল"),
            EmojiItem("🌹", "rose flower love"),
            EmojiItem("✨", "sparkles magic shine আলো"),
            EmojiItem("🔥", "fire hot lit")
        ),
        EmojiCategory.NATURE to listOf(
            EmojiItem("🌅", "sunrise morning সকাল"),
            EmojiItem("☀️", "sun bright day সূর্য"),
            EmojiItem("🌙", "moon night চাঁদ রাত"),
            EmojiItem("⭐", "star night"),
            EmojiItem("🌧️", "rain weather বৃষ্টি"),
            EmojiItem("🌈", "rainbow color"),
            EmojiItem("🌊", "ocean river wave নদী"),
            EmojiItem("🌿", "herb leaf nature পাতা"),
            EmojiItem("🌻", "sunflower flower"),
            EmojiItem("🌺", "hibiscus flower"),
            EmojiItem("🌳", "tree nature গাছ"),
            EmojiItem("🦋", "butterfly"),
            EmojiItem("🕊️", "dove peace পাখি"),
            EmojiItem("🐱", "cat"),
            EmojiItem("🐶", "dog")
        ),
        EmojiCategory.FOOD to listOf(
            EmojiItem("☕", "coffee tea cha চা"),
            EmojiItem("🍵", "green tea"),
            EmojiItem("🍰", "cake sweet"),
            EmojiItem("🎂", "birthday cake জন্মদিন"),
            EmojiItem("🍛", "curry rice meal ভাত খাবার"),
            EmojiItem("🍚", "rice"),
            EmojiItem("🍕", "pizza"),
            EmojiItem("🍔", "burger"),
            EmojiItem("🍜", "noodles"),
            EmojiItem("🥗", "salad"),
            EmojiItem("🥭", "mango fruit"),
            EmojiItem("🍓", "strawberry"),
            EmojiItem("🍫", "chocolate"),
            EmojiItem("🍦", "ice cream"),
            EmojiItem("🥤", "drink juice")
        ),
        EmojiCategory.OBJECTS to listOf(
            EmojiItem("🖋️", "fountain pen calligraphy art"),
            EmojiItem("🎨", "art palette painting classic"),
            EmojiItem("📜", "scroll parchment vintage"),
            EmojiItem("📚", "books study read বই"),
            EmojiItem("📝", "memo note write"),
            EmojiItem("📋", "clipboard paste smart"),
            EmojiItem("⌨️", "keyboard typing"),
            EmojiItem("📱", "phone mobile"),
            EmojiItem("💻", "laptop work"),
            EmojiItem("🎵", "music song গান"),
            EmojiItem("📷", "camera photo ছবি"),
            EmojiItem("🎉", "party celebration"),
            EmojiItem("🎁", "gift present"),
            EmojiItem("⏰", "alarm clock time সময়"),
            EmojiItem("💡", "idea bulb light")
        ),
        EmojiCategory.SYMBOLS to listOf(
            EmojiItem("🇧🇩", "bangladesh flag দেশ বাংলাদেশ"),
            EmojiItem("🇺🇸", "usa flag"),
            EmojiItem("🇬🇧", "uk flag"),
            EmojiItem("🇮🇳", "india flag"),
            EmojiItem("✅", "check done ok"),
            EmojiItem("❌", "cross cancel stop"),
            EmojiItem("⚡", "fast lightning speed"),
            EmojiItem("💯", "hundred perfect"),
            EmojiItem("🔔", "bell alert"),
            EmojiItem("🔒", "lock privacy safe"),
            EmojiItem("🛡️", "shield secure privacy"),
            EmojiItem("➡️", "arrow right"),
            EmojiItem("⬅️", "arrow left"),
            EmojiItem("♾️", "infinity"),
            EmojiItem("©️", "copyright")
        )
    )

    val allSearchable: List<EmojiItem> = byCategory.values.flatten()

    fun search(query: String): List<EmojiItem> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allSearchable.take(36)
        return allSearchable.filter { it.keywords.lowercase().contains(q) || it.emoji.contains(q) }
    }
}
