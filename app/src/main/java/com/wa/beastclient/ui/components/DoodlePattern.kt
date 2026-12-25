package com.wa.beastclient.ui.components

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import androidx.core.graphics.PathParser
import kotlin.math.hypot
import kotlin.math.min
import kotlin.random.Random

/**
 * The chat background: small line drawings packed closely together, each turned a different way.
 * Every drawing here was made for this app. The layout is worked out once from a fixed seed, so it
 * is the same on every phone, and it wraps around so the tile repeats without a seam.
 */
internal object DoodlePattern {
    const val TILE_DP = 400f
    private const val GRID = 24f

    private class Spot(val x: Float, val y: Float, val radius: Float, val turn: Float, val art: Int)

    fun draw(canvas: Canvas, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = 1f
            this.color = color
        }
        val art = ART.map { PathParser.createPathFromPathData(it) }
        val matrix = Matrix()
        val placed = Path()
        for (spot in layOut(art.size)) {
            for (dx in -1..1) for (dy in -1..1) {
                val x = spot.x + dx * TILE_DP
                val y = spot.y + dy * TILE_DP
                if (x + spot.radius < 0f || y + spot.radius < 0f || x - spot.radius > TILE_DP || y - spot.radius > TILE_DP) continue
                if (spot.art < 0) {
                    drawFiller(canvas, paint, x, y, spot)
                } else {
                    val scale = spot.radius * 2f / GRID
                    matrix.setTranslate(-GRID / 2f, -GRID / 2f)
                    matrix.postScale(scale, scale)
                    matrix.postRotate(spot.turn)
                    matrix.postTranslate(x, y)
                    art[spot.art].transform(matrix, placed)
                    canvas.drawPath(placed, paint)
                }
            }
        }
    }

    /** Tiny rings, sparkles and dashes that fill the gaps between drawings. */
    private fun drawFiller(canvas: Canvas, paint: Paint, x: Float, y: Float, spot: Spot) {
        val r = spot.radius
        when (spot.art) {
            -1 -> canvas.drawCircle(x, y, r * 0.6f, paint)
            -2 -> {
                val p = Path().apply {
                    moveTo(x, y - r)
                    quadTo(x, y, x + r, y)
                    quadTo(x, y, x, y + r)
                    quadTo(x, y, x - r, y)
                    quadTo(x, y, x, y - r)
                }
                canvas.drawPath(p, paint)
            }
            else -> {
                canvas.save()
                canvas.rotate(spot.turn, x, y)
                canvas.drawLine(x - r * 0.8f, y, x + r * 0.8f, y, paint)
                canvas.restore()
            }
        }
    }

    /** Big drawings first, then smaller ones, then fillers, each where it touches nothing else. */
    private fun layOut(artCount: Int): List<Spot> {
        val random = Random(20261225)
        val spots = ArrayList<Spot>()
        fun gapAt(x: Float, y: Float): Float {
            var gap = Float.MAX_VALUE
            for (s in spots) {
                var dx = kotlin.math.abs(s.x - x)
                var dy = kotlin.math.abs(s.y - y)
                dx = min(dx, TILE_DP - dx)
                dy = min(dy, TILE_DP - dy)
                gap = min(gap, hypot(dx, dy) - s.radius)
            }
            return gap
        }
        var next = 0
        fun fill(radius: Float, tries: Int, margin: Float, art: () -> Int) {
            repeat(tries) {
                val x = random.nextFloat() * TILE_DP
                val y = random.nextFloat() * TILE_DP
                val r = radius * (0.9f + random.nextFloat() * 0.2f)
                if (gapAt(x, y) >= r + margin) {
                    spots.add(Spot(x, y, r, random.nextFloat() * 70f - 35f, art()))
                }
            }
        }
        val drawing = { (next++) % artCount }
        fill(19f, 3000, -2.2f, drawing)
        fill(14f, 5000, -1.8f, drawing)
        fill(9.5f, 6000, -1.2f, drawing)
        fill(2.8f, 5000, 1.2f) { -1 - random.nextInt(3) }
        return spots
    }

    /** Each drawing on a 24 x 24 grid. */
    private val ART = listOf(
        "M5 8h11v7a4 4 0 0 1-4 4H9a4 4 0 0 1-4-4z M16 10h2a2 2 0 0 1 0 5h-2 M8 5q-1-1 0-2.5 M12 5q-1-1 0-2.5",
        "M12 2L19 9L12 18L5 9z M12 2V18 M5 9H19 M12 18q3 2 0 4",
        "M14 10L20 4 M19 3l2 2 M13 9q3 2 1 5q-1 1.5-2.5 1.5q-.5 4-4 4.5q-4 0-4.5-4q0-3.5 4-4q0-2 2-3q2-1.5 4 0z M8 14.5a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0-3 0",
        "M4 20q0-14 16-16q0 15-14 14 M4 20L14 10 M9 15v-4 M11 13h4",
        "M3 16h18l-3 4H6z M11 14V3L4 14z M13 14V6l6 8z",
        "M12 3a9 9 0 0 1 9 9H3a9 9 0 0 1 9-9z M12 12v7a2 2 0 0 1-4 0 M12 3q-4 4-4 9 M12 3q4 4 4 9",
        "M3 12q6-7 13 0q-7 7-13 0z M16 12l5-4v8z M7 11v.2 M10 8.5q2 3.5 0 7",
        "M9 17a6 6 0 1 1 6 0v2H9z M9.5 21h5 M10 12l2 2l2-2",
        "M12 6q-4-3-9-1.5V18q5-1.5 9 1q4-2.5 9-1V4.5Q16 3 12 6z M12 6v13",
        "M12 2a6 7 0 0 1 0 14a6 7 0 0 1 0-14z M11 16l-1 2h4l-1-2 M12 18q-3 2 0 4 M9 7q.5-2 2-2.5",
        "M10 20V6a2 2 0 0 1 4 0v14z M10 14H8a2 2 0 0 1-2-2v-2 M14 12h2a2 2 0 0 0 2-2V8 M7 20h10",
        "M12 7q-2.5 0-3 4q-4 2-4 6q0 5 7 5t7-5q0-4-4-6q-.5-4-3-4z M12 7q0-3 2-4 M14 4q3-1 4 1q-2 1.5-4-1z",
        "M6 13a4 4 0 1 0 .1 0z M18 13a4 4 0 1 0 .1 0z M6 17l3-7h6l3 7 M9 10l3 7l3-7 M8 8h3 M15 10l-1-3h3",
        "M2 19L9 7l4 6l2-3l7 9z M7 10.5l2 1.5l2-1.5 M17 5a1.8 1.8 0 1 0 .1 0z",
        "M4 20l1-5L16 4l4 4L9 19z M14 6l4 4 M5 15l4 4",
        "M4 9h16v4H4z M5.5 13v8h13v-8 M12 9v12 M12 9q-5 0-5-3t5 3q0-6 3-5.5T12 9",
        "M3 19h14q4 0 4-5V9 M21 9l1.5-3 M21 9l-1.5-3 M16 13a5 5 0 1 0-5 5 M11 18a5 5 0 0 0 5-5 M13 13a2 2 0 1 0-2 2",
        "M7 18a4 4 0 0 1 0-8a5.5 5.5 0 0 1 10.5 1a3.5 3.5 0 0 1 0 7z",
        "M8 8a4.5 4.5 0 1 0 .1 0z M11.5 11.5L20 3 M17 6l2.5 2.5 M14.5 8.5l2 2 M7 12.5h.2",
        "M7 10a5 5 0 0 1 10 0z M7.5 10L12 22l4.5-12 M9.5 15.5l5-5 M11 19l4.5-5",
        "M12 3a9 9 0 1 0 .1 0z M12 7v5l3.5 2 M12 4.5v.2 M19.5 12h-.2 M4.5 12h.2 M12 19.5v-.2",
        "M5 21q-1-6 1-9l-1-7l4 3h6l4-3l-1 7q2 3 1 9z M9 12v.3 M15 12v.3 M11 14.5h2l-1 1.2z M4 15l3-.5 M20 15l-3-.5",
        "M7 15h10l-1.5 7h-7z M12 15V8 M12 11q-6 0-6-6q6 0 6 6 M12 9q0-5 6-6q0 6-6 6",
        "M8 3h7v10l-1 1l5 3q2 4-2 4h-3q-7-2-6-8z M8 6h7 M14 21q0-3 4-3.5",
        "M6 3h12a2 2 0 0 1 2 2v10a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V5a2 2 0 0 1 2-2z M4 10h16 M12 3v7 M8 14v.2 M16 14v.2 M8 18l-2 3 M16 18l2 3",
        "M8 14a3.5 3.5 0 1 0 .1 0z M17 13a3.5 3.5 0 1 0 .1 0z M8 14Q9 7 14 3Q17 8 17 13 M14 3q5-1 7 2q-4 2-7-2z",
        "M6 10a4 4 0 1 0 .1 0z M18 10a4 4 0 1 0 .1 0z M10 13.5q2-1.5 4 0 M2 13L4 7 M22 13l-2-6",
        "M4 5h16v11H4z M4 9h16 M8 5v4 M16 5v4 M9 12.5h6 M8 16l-2 4 M16 16l2 4",
        "M12 6.5a5.5 5.5 0 1 0 .1 0z M7 15q-6 4-4 5q3 1.5 12-5t7-11q-1-2-6 1.5",
        "M6 4h9l-1 16H7z M15 8h3v7h-3.5 M6.5 9h8.300",
        "M6 8h12v10H6z M12 8V4 M12 4a1 1 0 1 0-.1 0 M9.5 12v.5 M14.5 12v.5 M9.5 15.5h5 M3 11v4 M21 11v4 M9 18v3 M15 18v3",
        "M3 6q9-5 18 0L12 21z M5 9q7-3.5 14 0 M11 12v.2 M14 11.5v.2 M12 16v.2",
        "M2 9q3-4 6 0t6 0t6 0 M2 14q3-4 6 0t6 0t6 0",
        "M8 21h9v-2H8z M9 19q0-4 2-6l-4 1l-1.5-2L10 6V3l3 2q5 3 3.5 14 M11.5 8v.2",
        "M3 8h4l2-3h6l2 3h4v11H3z M12 10a3.5 3.5 0 1 0 .1 0z M18 10.5h.3",
        "M12 20Q2 13 4 7.5Q7 3 12 8Q17 3 20 7.5Q22 13 12 20z",
        "M12 4L2 20h20z M12 4v0 M12 11l-4 9h8z M10.5 3L12 4l1.5-1",
        "M3 13q4 1 6-1q-2-6 3-7q5 0 4 6q5 1 4 5q-2 4-9 4q-7 0-8-7z M13 8v.2 M16 8l4 .5l-4 1.5",
        "M4 13h16v8H4z M4 16q2 2 4 0t4 0t4 0t4 0 M8 13V9 M12 13V9 M16 13V9 M8 6.5v.3 M12 6.5v.3 M16 6.5v.3",
        "M12 2l9 5v10l-9 5l-9-5V7z M12 12l9-5 M12 12L3 7 M12 12v10 M12 6.5v.2 M7 13v.2 M17 13v.2"
    )
}
