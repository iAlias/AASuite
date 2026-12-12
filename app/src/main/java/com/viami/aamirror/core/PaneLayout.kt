package com.viami.aamirror.core

/** How two apps share the car screen. The first one is the main app's place. */
enum class PaneLayout(val key: String) {
    HALVES("halves"),
    THIRDS("thirds"),
    CORNER_RIGHT("cornerRight"),
    CORNER_LEFT("cornerLeft");

    /** The second app lies on top of the main one. */
    val isCorner: Boolean get() = this == CORNER_RIGHT || this == CORNER_LEFT

    /**
     * Where the main and the second app go on a [width] x [height] screen.
     * [free] is the part the car draws nothing over, where a corner has to
     * stay; [aspect] is the width over height the second app would like there.
     */
    fun places(width: Int, height: Int, free: FitRect, aspect: Float): Pair<FitRect, FitRect> {
        if (isCorner) {
            val room = AspectFit.fit(
                (aspect * 1000).toInt().coerceAtLeast(1), 1000,
                (width * CORNER_WIDTH).toInt(), (height * CORNER_HEIGHT).toInt(),
            )
            val x = if (this == CORNER_LEFT) free.x + MARGIN
            else free.x + free.width - MARGIN - room.width
            val y = free.y + free.height - MARGIN - room.height
            return FitRect(0, 0, width, height) to
                FitRect(x.coerceAtLeast(0), y.coerceAtLeast(0), room.width, room.height)
        }
        val first = ((width - GAP) * if (this == HALVES) 0.5f else 0.66f).toInt()
        return FitRect(0, 0, first, height) to
            FitRect(first + GAP, 0, width - GAP - first, height)
    }

    companion object {
        private const val GAP = 4
        private const val MARGIN = 8
        private const val CORNER_WIDTH = 0.4f
        private const val CORNER_HEIGHT = 0.7f

        fun fromKey(key: String?): PaneLayout = entries.firstOrNull { it.key == key } ?: HALVES
    }
}
