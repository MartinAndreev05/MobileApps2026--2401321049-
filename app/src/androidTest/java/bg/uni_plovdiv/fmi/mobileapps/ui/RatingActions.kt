package bg.uni_plovdiv.fmi.mobileapps.ui

import android.view.View
import android.widget.RatingBar
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import org.hamcrest.Matcher

/** Picks [stars] on a RatingBar, as if the user tapped that star. */
fun setRating(stars: Int): ViewAction = object : ViewAction {
    override fun getConstraints(): Matcher<View> = isAssignableFrom(RatingBar::class.java)

    override fun getDescription() = "set rating to $stars"

    override fun perform(uiController: UiController, view: View) {
        (view as RatingBar).rating = stars.toFloat()
    }
}
