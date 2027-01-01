package br.com.pitinga.widgetweather.route

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Pure JVM 8-direction anti-collision solver for floating weather callout cards on the map.
 */
object LabelPlacementSolver {

    data class ScreenPoint(val x: Float, val y: Float)

    data class BoxRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        fun intersects(other: BoxRect, gap: Float = 0f): Boolean =
            left - gap < other.right &&
                right + gap > other.left &&
                top - gap < other.bottom &&
                bottom + gap > other.top

        fun overlapArea(other: BoxRect, gap: Float = 0f): Float {
            val ix = min(right + gap, other.right) - max(left - gap, other.left)
            val iy = min(bottom + gap, other.bottom) - max(top - gap, other.top)
            return if (ix > 0f && iy > 0f) ix * iy else 0f
        }

        fun contains(p: ScreenPoint, margin: Float = 0f): Boolean =
            p.x >= left - margin && p.x <= right + margin && p.y >= top - margin && p.y <= bottom + margin
    }

    data class LabelItem(
        val id: String,
        val anchor: ScreenPoint,
        val width: Float,
        val height: Float,
        val priority: Int = 0
    )

    data class PlacedLabel(
        val id: String,
        val anchor: ScreenPoint,
        val rect: BoxRect,
        val directionIndex: Int,
        val hasOverlap: Boolean
    )

    fun solve(
        items: List<LabelItem>,
        viewportWidth: Float,
        viewportHeight: Float,
        routePolylineScreen: List<ScreenPoint> = emptyList(),
        paddingPx: Float = 8f,
        pinOffsetPx: Float = 16f,
        topSafeMarginPx: Float = 0f,
        bottomSafeMarginPx: Float = 0f
    ): List<PlacedLabel> {
        if (items.isEmpty() || viewportWidth <= 0f || viewportHeight <= 0f) return emptyList()

        val sorted = items.sortedWith(compareByDescending<LabelItem> { it.priority }.thenBy { it.anchor.y })
        val placedRects = mutableListOf<BoxRect>()
        val allAnchors = items.map { it.anchor }
        val results = mutableListOf<PlacedLabel>()

        // Sample polyline to keep penalty checks fast even for detailed road shapes.
        val step = max(1, routePolylineScreen.size / 120)
        val sampledRoute = routePolylineScreen.filterIndexed { idx, _ -> idx % step == 0 }

        val minX = paddingPx
        val maxX = max(minX + 10f, viewportWidth - paddingPx)
        val minY = topSafeMarginPx + paddingPx
        val maxY = max(minY + 10f, viewportHeight - bottomSafeMarginPx - paddingPx)

        for (item in sorted) {
            val candidates = buildCandidates(item.anchor, item.width, item.height, pinOffsetPx)
            var bestIdx = 0
            var bestRect = clampRect(candidates[0], minX, maxX, minY, maxY)
            var bestScore = Float.MAX_VALUE
            var bestHasOverlap = true

            for ((dirIdx, rawRect) in candidates.withIndex()) {
                val rect = clampRect(rawRect, minX, maxX, minY, maxY)

                var cardOverlapArea = 0f
                var overlapsAny = false
                for (other in placedRects) {
                    val area = rect.overlapArea(other, gap = 6f)
                    if (area > 0f) {
                        overlapsAny = true
                        cardOverlapArea += area
                    }
                }

                // Strongly penalize clamping far off the anchor (e.g. offscreen overflow).
                val shiftPenalty = hypot(rect.left - rawRect.left, rect.top - rawRect.top) * 20f

                // Penalize covering other city pins.
                var pinPenalty = 0f
                for (anchor in allAnchors) {
                    if (anchor == item.anchor) continue
                    if (rect.contains(anchor, margin = 10f)) {
                        pinPenalty += 4000f
                    }
                }

                // Mildly penalize covering the orange road polyline.
                var routePenalty = 0f
                for (rp in sampledRoute) {
                    if (rect.contains(rp, margin = 4f)) {
                        routePenalty += 90f
                    }
                }

                // Slight preference for cardinal directions (N, E, S, W) over diagonals when tied.
                val directionBias = dirIdx * 12f
                val totalPenalty = cardOverlapArea * 5f + shiftPenalty + pinPenalty + routePenalty + directionBias

                if (totalPenalty < bestScore) {
                    bestScore = totalPenalty
                    bestIdx = dirIdx
                    bestRect = rect
                    bestHasOverlap = overlapsAny
                }
            }

            placedRects.add(bestRect)
            results.add(
                PlacedLabel(
                    id = item.id,
                    anchor = item.anchor,
                    rect = bestRect,
                    directionIndex = bestIdx,
                    hasOverlap = bestHasOverlap
                )
            )
        }
        return results
    }

    /**
     * Generates 8 placements around [anchor]: N, E, S, W, NE, SE, SW, NW (with extra spread).
     */
    private fun buildCandidates(
        anchor: ScreenPoint,
        w: Float,
        h: Float,
        offset: Float
    ): List<BoxRect> {
        val diag = offset * 0.85f
        return listOf(
            // 0: N
            BoxRect(anchor.x - w / 2f, anchor.y - offset - h, anchor.x + w / 2f, anchor.y - offset),
            // 1: E
            BoxRect(anchor.x + offset, anchor.y - h / 2f, anchor.x + offset + w, anchor.y + h / 2f),
            // 2: S
            BoxRect(anchor.x - w / 2f, anchor.y + offset, anchor.x + w / 2f, anchor.y + offset + h),
            // 3: W
            BoxRect(anchor.x - offset - w, anchor.y - h / 2f, anchor.x - offset, anchor.y + h / 2f),
            // 4: NE
            BoxRect(anchor.x + diag, anchor.y - diag - h, anchor.x + diag + w, anchor.y - diag),
            // 5: SE
            BoxRect(anchor.x + diag, anchor.y + diag, anchor.x + diag + w, anchor.y + diag + h),
            // 6: SW
            BoxRect(anchor.x - diag - w, anchor.y + diag, anchor.x - diag, anchor.y + diag + h),
            // 7: NW
            BoxRect(anchor.x - diag - w, anchor.y - diag - h, anchor.x - diag, anchor.y - diag)
        )
    }

    private fun clampRect(
        r: BoxRect,
        minX: Float,
        maxX: Float,
        minY: Float,
        maxY: Float
    ): BoxRect {
        val w = r.right - r.left
        val h = r.bottom - r.top
        val left = r.left.coerceIn(minX, max(minX, maxX - w))
        val top = r.top.coerceIn(minY, max(minY, maxY - h))
        return BoxRect(left, top, left + w, top + h)
    }
}
