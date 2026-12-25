package com.wa.beastclient.ui.icons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Tab and button icons of the Standard look, drawn for this app. */
object StockIcons {
    private const val BUBBLE =
        "M1.4 3.6 H20 A2.4 2.4 0 0 1 22.4 6 V18 A2.4 2.4 0 0 1 20 20.4 H6.4 A2.4 2.4 0 0 1 4 18 V7.6 Z "

    val Chats: ImageVector by lazy {
        filled("StockChats", BUBBLE + bar(7.8f, 9f, 10.6f) + bar(7.8f, 13.2f, 7f))
    }

    /** The outline shown while another tab is open. */
    val ChatsOutline: ImageVector by lazy {
        stroked(
            "StockChatsOutline",
            "M2.6 4.6 H19.6 A1.8 1.8 0 0 1 21.4 6.4 V17.6 A1.8 1.8 0 0 1 19.6 19.4 H6.8 A1.8 1.8 0 0 1 5 17.6 V7.6 Z",
            "M9 10 H17.4",
            "M9 14.2 H14.4"
        )
    }

    val NewChat: ImageVector by lazy {
        filled("StockNewChat", BUBBLE + "M12.3 8 H14.1 V11.1 H17.2 V12.9 H14.1 V16 H12.3 V12.9 H9.2 V11.1 H12.3 Z")
    }

    private val updatesRing = arrayOf(
        "M7.14 4.33 A9 9 0 0 1 17.46 4.33",
        "M19.85 6.8 A9 9 0 0 1 19.85 16.6",
        "M17.2 19.25 A9 9 0 0 1 8.07 19.65 L3 21 L4.84 16.73 A9 9 0 0 1 4.75 6.8"
    )

    val Updates: ImageVector by lazy {
        stroked("StockUpdates", "M12.3 7.1 A4.6 4.6 0 1 1 12.29 7.1 Z", *updatesRing)
    }

    val UpdatesFilled: ImageVector by lazy {
        base("StockUpdatesFilled")
            .addPath(addPathNodes("M12.3 6.1 A5.6 5.6 0 1 1 12.29 6.1 Z"), fill = SolidColor(Color.Black))
            .strokes(2f, *updatesRing)
            .build()
    }

    val People: ImageVector by lazy {
        stroked(
            "StockPeople",
            "M12 5.6 A2.3 2.3 0 1 1 11.99 5.6 Z",
            "M4.7 8.4 A1.4 1.4 0 1 1 4.69 8.4 Z",
            "M19.3 8.4 A1.4 1.4 0 1 1 19.29 8.4 Z",
            "M7.4 18.4 V17.2 C7.4 15 9.5 13.9 12 13.9 S16.6 15 16.6 17.2 V18.4 Z",
            "M4.4 18.4 H1.4 V17 C1.4 15.4 2.7 14.6 4.4 14.5",
            "M19.6 18.4 H22.6 V17 C22.6 15.4 21.3 14.6 19.6 14.5",
            width = 1.6f
        )
    }

    val Star: ImageVector by lazy { stroked("StockStar", "M12 3.6 L14.6 9 L20.5 9.8 L16.2 13.9 L17.3 19.8 L12 16.9 L6.7 19.8 L7.8 13.9 L3.5 9.8 L9.4 9 Z", width = 1.8f) }

    val StarOff: ImageVector by lazy { stroked("StockStarOff", "M12 3.6 L14.6 9 L20.5 9.8 L16.2 13.9 L17.3 19.8 L12 16.9 L6.7 19.8 L7.8 13.9 L3.5 9.8 L9.4 9 Z", "M4 3.5 L20.5 20", width = 1.8f) }

    /** Null for tabs the stock app doesn't have. */
    fun forTab(tab: Int, selected: Boolean): ImageVector? = when (tab) {
        0 -> if (selected) Chats else ChatsOutline
        1 -> if (selected) UpdatesFilled else Updates
        2, 4 -> People
        5 -> Icons.Outlined.Call
        else -> null
    }

    /** A line with round ends, [y] being its top. */
    private fun bar(x: Float, y: Float, length: Float) =
        "M$x $y h$length a0.9 0.9 0 0 1 0 1.8 h-$length a0.9 0.9 0 0 1 0 -1.8 Z "

    private fun base(name: String) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)

    private fun filled(name: String, path: String) = base(name)
        .addPath(addPathNodes(path), pathFillType = PathFillType.EvenOdd, fill = SolidColor(Color.Black))
        .build()

    private fun stroked(name: String, vararg paths: String, width: Float = 2f) = base(name).strokes(width, *paths).build()

    private fun ImageVector.Builder.strokes(width: Float, vararg paths: String) = apply {
        paths.forEach {
            addPath(
                addPathNodes(it),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
    }
}
