package com.wa.beastclient.data.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory

/** Reads a picture no larger than Android can draw, so a huge photo can't close the app. */
internal object ScreenBitmap {
    private const val MAX_SIDE = 4096

    /** Halves the size until both sides fit. */
    fun sampleFor(width: Int, height: Int): Int {
        var sample = 1
        while (width / sample > MAX_SIDE || height / sample > MAX_SIDE) sample *= 2
        return sample
    }

    fun decode(path: String): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sampleFor(bounds.outWidth, bounds.outHeight) })
    } catch (_: OutOfMemoryError) {
        null
    }
}
