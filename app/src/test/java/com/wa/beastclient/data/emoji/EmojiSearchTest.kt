package com.wa.beastclient.data.emoji

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EmojiSearchTest {
    private fun words(code: String) = File("src/main/assets/emoji_words/$code.txt").readText()
    private fun search(vararg codes: String) = EmojiSearch.parse(codes.map(::words))

    @Test
    fun findsByMeaning() {
        val en = search("en")
        assertEquals("🍕", en.find("pizza").first())
        assertTrue("🎂" in en.find("birthday"))
        assertTrue("😂" in en.find("laugh"))
        assertTrue("🐱" in en.find("cat face"))
        assertEquals("🐶", en.find("dog face").first())
        assertTrue(en.find("zzzz").isEmpty())
        assertTrue(en.find("  ").isEmpty())
    }

    @Test
    fun findsInTheOtherLanguagesAndStillInEnglish() {
        val es = search("es", "en")
        assertTrue("❤️" in es.find("corazon"))
        assertTrue("❤️" in es.find("heart"))
        assertTrue("🍕" in search("he", "en").find("פיצה"))
        assertTrue("🍕" in search("ar", "en").find("بيتزا"))
        assertTrue("🍕" in search("tr", "en").find("PİZZA"))
        assertTrue("🍕" in search("fr", "en").find("pizz"))
        assertTrue("🍕" in search("it", "en").find("Pizza"))
    }
}
