package bg.uni_plovdiv.fmi.mobileapps.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class RatingStarsTest {

    @Test
    fun rating_isShownAsFiveStars() {
        assertEquals("★★★☆☆", ratingStars(3))
        assertEquals("★★★★★", ratingStars(5))
        assertEquals("☆☆☆☆☆", ratingStars(0))
    }

    @Test
    fun ratingOutOfRange_isClamped() {
        assertEquals("★★★★★", ratingStars(9))
        assertEquals("☆☆☆☆☆", ratingStars(-1))
    }
}
