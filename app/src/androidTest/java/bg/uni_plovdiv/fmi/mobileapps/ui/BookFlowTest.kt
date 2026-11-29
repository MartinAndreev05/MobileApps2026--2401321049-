package bg.uni_plovdiv.fmi.mobileapps.ui

import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.action.ViewActions.swipeLeft
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions.actionOnItemAtPosition
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import bg.uni_plovdiv.fmi.mobileapps.MainActivity
import bg.uni_plovdiv.fmi.mobileapps.R
import bg.uni_plovdiv.fmi.mobileapps.data.BookRepository
import bg.uni_plovdiv.fmi.mobileapps.data.local.Book
import bg.uni_plovdiv.fmi.mobileapps.data.local.ReadingStatus
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.not
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject

/**
 * UI tests of the main flows through the real screens (list → form → list).
 * Hilt swaps the database for an empty in-memory one (see TestDatabaseModule).
 */
@HiltAndroidTest
class BookFlowTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var repository: BookRepository

    private var scenario: ActivityScenario<MainActivity>? = null

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    @After
    fun tearDown() {
        scenario?.close()
    }

    private fun launchApp() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    private fun addBookToDatabase(title: String, author: String) = runBlocking {
        repository.addBook(Book(title = title, author = author, status = ReadingStatus.READING))
    }

    @Test
    fun addBook_appearsInTheList() {
        launchApp()
        onView(withId(R.id.emptyState)).check(matches(isDisplayed()))

        onView(withId(R.id.addBookFab)).perform(click())
        onView(withId(R.id.titleInput)).perform(replaceText("Под игото"))
        onView(withId(R.id.authorInput)).perform(replaceText("Иван Вазов"))
        onView(withId(R.id.statusRead)).perform(click())
        onView(withId(R.id.notesInput)).perform(replaceText("Любима книга"), closeSoftKeyboard())
        onView(withId(R.id.saveButton)).perform(scrollTo(), click())

        // Back on the list: the empty state is gone and the new card shows the values.
        onView(withId(R.id.emptyState)).eventually(not(isDisplayed()))
        onView(withId(R.id.bookList)).eventually(
            hasDescendant(
                allOf(
                    hasDescendant(withText("Под игото")),
                    hasDescendant(withText("Иван Вазов")),
                    hasDescendant(withText(R.string.status_read)),
                )
            )
        )
    }

    @Test
    fun saveWithEmptyForm_showsErrorsAndStaysOnTheForm() {
        launchApp()
        onView(withId(R.id.addBookFab)).perform(click())

        onView(withId(R.id.saveButton)).perform(scrollTo(), click())

        onView(allOf(withText(R.string.error_required), isDescendantOfA(withId(R.id.titleLayout))))
            .check(matches(isDisplayed()))
        onView(allOf(withText(R.string.error_required), isDescendantOfA(withId(R.id.authorLayout))))
            .check(matches(isDisplayed()))
        onView(withId(R.id.saveButton)).check(matches(isDisplayed()))
    }

    @Test
    fun editBook_showsTheNewTitleInTheList() {
        addBookToDatabase("Тютюн", "Димитър Димов")
        launchApp()

        onView(withText("Тютюн")).eventually(isDisplayed())
        onView(withText("Тютюн")).perform(click())
        onView(withId(R.id.titleInput)).eventually(withText("Тютюн"))
        onView(withId(R.id.titleInput)).perform(replaceText("Тютюн (второ издание)"), closeSoftKeyboard())
        onView(withId(R.id.saveButton)).perform(scrollTo(), click())

        onView(withText("Тютюн (второ издание)")).eventually(isDisplayed())
        onView(withText("Тютюн")).eventuallyGone()
    }

    @Test
    fun swipeToDelete_thenUndo_bringsTheBookBack() {
        addBookToDatabase("Железният светилник", "Димитър Талев")
        launchApp()
        onView(withText("Железният светилник")).eventually(isDisplayed())

        onView(withId(R.id.bookList))
            .perform(actionOnItemAtPosition<RecyclerView.ViewHolder>(0, swipeLeft()))
        // An empty list is hidden (not cleared), so check the list itself.
        onView(withId(R.id.bookList)).eventually(not(isDisplayed()))
        onView(withId(R.id.emptyState)).eventually(isDisplayed())

        onView(withText(R.string.action_undo)).perform(click())
        onView(withText("Железният светилник")).eventually(isDisplayed())
    }
}
