package com.wa.beastclient.core.service

/** Who is typing or recording in each chat, so one person stopping doesn't hide the others. */
internal class TypingPeople {
    /** [state] is what the chat shows for them, [name] is only known in groups. */
    data class Person(val state: String, val name: String)

    private val byChat = HashMap<String, LinkedHashMap<String, Person>>()

    /** Saves [sender]'s state (blank = stopped) and returns who the chat should show now, if anyone. */
    @Synchronized
    fun update(chatJid: String, sender: String, state: String, name: String): Person? {
        val people = byChat.getOrPut(chatJid) { LinkedHashMap() }
        people.remove(sender)
        if (state.isNotBlank()) people[sender] = Person(state, name)
        if (people.isEmpty()) byChat.remove(chatJid)
        return people.values.lastOrNull()
    }

    @Synchronized
    fun isTyping(chatJid: String, sender: String): Boolean = byChat[chatJid]?.containsKey(sender) == true

    @Synchronized
    fun clear() = byChat.clear()
}
