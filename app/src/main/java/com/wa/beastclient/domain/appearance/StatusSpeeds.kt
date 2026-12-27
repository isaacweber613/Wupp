package com.wa.beastclient.domain.appearance

import kotlin.math.abs

/** Speeds for video statuses: which ones the button steps through, and how they are written. */
internal object StatusSpeeds {
    val ALL = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f)
    val DEFAULT = listOf(1f, 1.25f, 1.5f, 2f)

    private fun number(speed: Float) = speed.toString().removeSuffix(".0")

    /** 1f -> "1x", 1.25f -> "1.25x" */
    fun label(speed: Float): String = number(speed) + "x"

    /** Where a video starts: normal speed, or the closest one that is turned on. */
    fun start(enabled: List<Float>): Float = enabled.minByOrNull { abs(it - 1f) } ?: 1f

    /** The next faster speed; after the fastest, back to the slowest one. */
    fun next(current: Float, enabled: List<Float>): Float {
        val sorted = enabled.sorted()
        return sorted.firstOrNull { it > current } ?: sorted.firstOrNull() ?: 1f
    }

    /** Turns [speed] on or off. The last one stays on. */
    fun toggle(speed: Float, enabled: List<Float>): List<Float> = when {
        speed !in enabled -> (enabled + speed).sorted()
        enabled.size > 1 -> enabled - speed
        else -> enabled
    }

    fun toText(enabled: List<Float>): String = enabled.joinToString(",") { number(it) }

    fun fromText(text: String?): List<Float> =
        text.orEmpty().split(",").mapNotNull { it.trim().toFloatOrNull() }.filter { it in ALL }.distinct().sorted().ifEmpty { DEFAULT }
}
