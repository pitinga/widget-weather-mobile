package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.route.LabelPlacementSolver.LabelItem
import br.com.pitinga.widgetweather.route.LabelPlacementSolver.ScreenPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LabelPlacementSolverTest {

    @Test
    fun solve_closePairs_placesCardsWithoutOverlapAndInsideSafeViewport() {
        val items = listOf(
            LabelItem("gramado", ScreenPoint(520f, 520f), width = 180f, height = 64f, priority = 2),
            LabelItem("canela", ScreenPoint(565f, 515f), width = 180f, height = 64f, priority = 1),
            LabelItem("ivoti", ScreenPoint(310f, 700f), width = 180f, height = 64f, priority = 1),
            LabelItem("presidente_lucena", ScreenPoint(270f, 690f), width = 200f, height = 64f, priority = 1)
        )

        val placed = LabelPlacementSolver.solve(
            items = items,
            viewportWidth = 1080f,
            viewportHeight = 1920f,
            topSafeMarginPx = 180f,
            bottomSafeMarginPx = 280f
        )

        assertEquals(4, placed.size)
        for (p in placed) {
            assertTrue("Left inside viewport", p.rect.left >= 0f)
            assertTrue("Right inside viewport", p.rect.right <= 1080f)
            assertTrue("Top respects header safe margin", p.rect.top >= 180f)
            assertTrue("Bottom respects footer safe margin", p.rect.bottom <= 1640f)
        }
        for (i in placed.indices) {
            for (j in i + 1 until placed.size) {
                assertFalse(
                    "Cards ${placed[i].id} and ${placed[j].id} should not overlap",
                    placed[i].rect.intersects(placed[j].rect)
                )
            }
        }
    }
}
