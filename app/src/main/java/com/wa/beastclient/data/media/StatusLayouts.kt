package com.wa.beastclient.data.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import java.io.File

/** Where one photo sits in a layout, as shares (0..1) of the picture's width and height. */
internal data class LayoutCell(val x: Float, val y: Float, val w: Float, val h: Float)

/** Ways to put 2 to 6 photos on one status. */
internal object StatusLayouts {
    const val MIN_PHOTOS = 2
    const val MAX_PHOTOS = 6
    const val WIDTH = 1080
    const val HEIGHT = 1920
    const val GAP = 10

    /** Full-width rows, each cut into that many equal photos. */
    private fun rows(vararg perRow: Int): List<LayoutCell> = perRow.flatMapIndexed { row, n ->
        List(n) { i -> LayoutCell(i / n.toFloat(), row / perRow.size.toFloat(), 1f / n, 1f / perRow.size) }
    }

    /** Full-height columns, each cut into that many equal photos. */
    private fun columns(vararg perColumn: Int): List<LayoutCell> = perColumn.flatMapIndexed { col, n ->
        List(n) { i -> LayoutCell(col / perColumn.size.toFloat(), i / n.toFloat(), 1f / perColumn.size, 1f / n) }
    }

    fun forCount(count: Int): List<List<LayoutCell>> = when (count) {
        2 -> listOf(rows(1, 1), columns(1, 1))
        3 -> listOf(rows(1, 2), rows(2, 1), rows(1, 1, 1), columns(1, 2))
        4 -> listOf(rows(2, 2), rows(1, 2, 1), columns(1, 3), rows(1, 1, 1, 1))
        5 -> listOf(rows(2, 1, 2), rows(1, 2, 2), columns(2, 3))
        6 -> listOf(rows(2, 2, 2), columns(3, 3), rows(1, 2, 1, 2))
        else -> emptyList()
    }

    /** The middle part of a [width] x [height] photo that fills a cell of [cellW] x [cellH]. */
    fun centerCrop(width: Int, height: Int, cellW: Float, cellH: Float): IntArray {
        val scale = maxOf(cellW / width, cellH / height)
        val w = (cellW / scale).toInt().coerceIn(1, width)
        val h = (cellH / scale).toInt().coerceIn(1, height)
        val left = (width - w) / 2
        val top = (height - h) / 2
        return intArrayOf(left, top, left + w, top + h)
    }

    /** Draws the photos into one JPEG. Call it off the main thread. */
    fun render(photos: List<Bitmap>, cells: List<LayoutCell>, out: File): Boolean {
        val page = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(page)
            canvas.drawColor(Color.BLACK)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            val half = GAP / 2f
            cells.zip(photos).forEach { (cell, photo) ->
                val to = RectF(
                    cell.x * WIDTH + if (cell.x > 0f) half else 0f,
                    cell.y * HEIGHT + if (cell.y > 0f) half else 0f,
                    (cell.x + cell.w) * WIDTH - if (cell.x + cell.w < 0.999f) half else 0f,
                    (cell.y + cell.h) * HEIGHT - if (cell.y + cell.h < 0.999f) half else 0f
                )
                val from = centerCrop(photo.width, photo.height, to.width(), to.height())
                canvas.drawBitmap(photo, Rect(from[0], from[1], from[2], from[3]), to, paint)
            }
            out.outputStream().use { page.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        } finally {
            page.recycle()
        }
    }
}
