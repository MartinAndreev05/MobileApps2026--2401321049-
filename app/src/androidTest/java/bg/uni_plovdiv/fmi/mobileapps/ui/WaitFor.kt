package bg.uni_plovdiv.fmi.mobileapps.ui

import android.os.SystemClock
import android.view.View
import androidx.test.espresso.ViewInteraction
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import org.hamcrest.Matcher

/*
 * Espresso waits for the main thread, but not for Room's background threads
 * or DiffUtil. After a database change the list updates a moment later, so
 * these checks are retried until they pass or the timeout runs out.
 */

private const val TIMEOUT_MS = 5_000L

/** Like check(matches(matcher)), but waits for the screen to catch up. */
fun ViewInteraction.eventually(matcher: Matcher<View>) = retry { check(matches(matcher)) }

/** Like check(doesNotExist()), but waits for the screen to catch up. */
fun ViewInteraction.eventuallyGone() = retry { check(doesNotExist()) }

private fun ViewInteraction.retry(check: ViewInteraction.() -> Unit) {
    val end = SystemClock.uptimeMillis() + TIMEOUT_MS
    while (true) {
        try {
            check()
            return
        } catch (e: Throwable) {
            if (SystemClock.uptimeMillis() > end) throw e
            SystemClock.sleep(100)
        }
    }
}
