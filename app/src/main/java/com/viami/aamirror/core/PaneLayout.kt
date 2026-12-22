package com.viami.aamirror.core

/** How two apps share the car screen. The first one is the main app's place. */
enum class PaneLayout(val key: String) {
    STACKED("stacked"),
    HALVES("halves"),
    THIRDS("thirds"),
    CORNER_RIGHT("cornerRight"),
    CORNER_LEFT("cornerLeft");

    /** The second app lies on top of the main one. */
    val isCorner: Boolean get() = this == CORNER_RIGHT || this == CORNER_LEFT

    /**
     * Where the main and the second app go in [area]. [free] is the part the
     * car never draws over, where a corner has to stay; [aspect] is the width
     * over height the second app would like there.
     */
    fun places(area: FitRect, free: FitRect, aspect: Float): Pair<FitRect, FitRect> {
        if (isCorner) {
            val room = AspectFit.fit(
                (aspect * 1000).toInt().coerceAtLeast(1), 1000,
                (area.width * CORNER_WIDTH).toInt(), (area.height * CORNER_HEIGHT).toInt(),
            )
            val x = if (this == CORNER_LEFT) free.x + MARGIN
            else free.x + free.width - MARGIN - room.width
            val y = free.y + free.height - MARGIN - room.height
            return area to
                FitRect(x.coerceAtLeast(0), y.coerceAtLeast(0), room.width, room.height)
        }
        if (this == STACKED) {
            val top = ((area.height - GAP) * 0.62f).toInt()
            return area.copy(height = top) to
                area.copy(y = area.y + top + GAP, height = area.height - GAP - top)
        }
        val first = ((area.width - GAP) * if (this == HALVES) 0.5f else 0.66f).toInt()
        return area.copy(width = first) to
            area.copy(x = area.x + first + GAP, width = area.width - GAP - first)
    }

    companion object {
        private const val GAP = 4
        private const val MARGIN = 8
        private const val CORNER_WIDTH = 0.4f
        private const val CORNER_HEIGHT = 0.7f
        private const val DASH_HEIGHT = 0.335f
        private const val DASH_SHARE = 0.52f
        private const val STRIP_HEIGHT = 0.25f
        private const val STRIP_SHARE = 0.42f

        /**
         * Where a dashboard goes to look at [area] over it, as from the
         * driver's seat: high enough for its instruments, and no higher.
         */
        fun belowWindscreen(area: FitRect): FitRect {
            val height = minOf(area.width * DASH_HEIGHT, area.height * DASH_SHARE).toInt()
            return area.copy(y = area.y + area.height - height, height = height)
        }

        /**
         * The map above and the instruments at its foot, a strip as wide as
         * [area]. What the car keeps below [free] is no use to them: they get
         * that much more.
         */
        fun aboveInstruments(area: FitRect, free: FitRect): Pair<FitRect, FitRect> {
            val hidden = (area.y + area.height - free.y - free.height).coerceIn(0, area.height / 4)
            val height = minOf(area.width * STRIP_HEIGHT, (area.height - hidden) * STRIP_SHARE).toInt() + hidden
            val top = area.height - height
            return area.copy(height = top) to area.copy(y = area.y + top, height = height)
        }

        fun fromKey(key: String?, default: PaneLayout = HALVES): PaneLayout =
            entries.firstOrNull { it.key == key } ?: default
    }
}
