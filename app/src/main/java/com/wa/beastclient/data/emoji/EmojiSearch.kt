package com.wa.beastclient.data.emoji

import android.content.Context
import java.text.Normalizer
import java.util.Locale

/**
 * Finds emoji by what they mean, in the phone's language and in English.
 * The words come from the Unicode CLDR project (assets/emoji_words, made by docs/emoji_words.py).
 */
class EmojiSearch internal constructor(private val entries: List<Entry>) {
    internal class Entry(val emoji: String, val names: Set<String>, val terms: Set<String>, val words: Set<String>)

    /** Best matches first; the picker's own order breaks ties. */
    fun find(query: String): List<String> {
        val asked = split(query)
        if (asked.isEmpty()) return emptyList()
        val whole = asked.joinToString(" ")
        return entries.mapNotNull { e ->
            var score = 0
            for (q in asked) {
                score += when {
                    q in e.words -> 0
                    e.words.any { it.startsWith(q) } -> 2
                    else -> return@mapNotNull null
                }
            }
            // Its own name first, then a name that begins like this, then the other words for it.
            score += when {
                whole in e.names -> 0
                e.names.any { it.startsWith(whole) } -> 1
                whole in e.terms -> 2
                else -> 3
            }
            e.emoji to score
        }.sortedBy { it.second }.map { it.first }
    }

    companion object {
        private val LANGUAGES = setOf("en", "ar", "es", "fr", "he", "it", "tr")
        @Volatile private var cached: Pair<String, EmojiSearch>? = null

        /** Reads files; call off the main thread. */
        fun load(context: Context, language: String): EmojiSearch {
            // Java still calls Hebrew "iw" on some phones.
            val lang = (if (language == "iw") "he" else language).takeIf { it in LANGUAGES } ?: "en"
            cached?.let { if (it.first == lang) return it.second }
            val texts = listOf(lang, "en").distinct().map { code ->
                context.assets.open("emoji_words/$code.txt").bufferedReader().use { it.readText() }
            }
            return parse(texts).also { cached = lang to it }
        }

        internal fun parse(texts: List<String>): EmojiSearch {
            val found = LinkedHashMap<String, MutableList<List<String>>>()
            texts.forEach { text ->
                text.lineSequence().forEach { line ->
                    val tab = line.indexOf('\t')
                    if (tab > 0) found.getOrPut(line.substring(0, tab)) { mutableListOf() }.add(line.substring(tab + 1).split('|'))
                }
            }
            fun plain(term: String) = split(term).joinToString(" ")
            // On each line the emoji's name comes first.
            return EmojiSearch(found.map { (emoji, lines) ->
                val all = lines.flatten()
                Entry(emoji, lines.map { plain(it.first()) }.toSet(), all.map(::plain).toSet(), all.flatMap(::split).toSet())
            })
        }

        /** Lower case, without accents, so "corazon" finds "corazón". */
        internal fun split(text: String): List<String> =
            Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
                .replace(MARKS, "").replace('ı', 'i').split(BREAKS).filter { it.isNotEmpty() }

        private val MARKS = Regex("\\p{Mn}+")
        private val BREAKS = Regex("[^\\p{L}\\p{N}]+")
    }
}
