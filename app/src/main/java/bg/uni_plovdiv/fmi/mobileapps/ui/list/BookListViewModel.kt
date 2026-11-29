package bg.uni_plovdiv.fmi.mobileapps.ui.list

import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import bg.uni_plovdiv.fmi.mobileapps.data.BookRepository
import bg.uni_plovdiv.fmi.mobileapps.data.local.Book
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** State for the book list screen. Survives screen rotation and process death. */
@HiltViewModel
class BookListViewModel @Inject constructor(
    private val repository: BookRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val queryFlow = savedState.getStateFlow(KEY_QUERY, "")

    /** The text typed in the search field ("" while not searching). */
    val query: String get() = queryFlow.value

    /**
     * The books to show: all of them, or only those whose title or author
     * contains the search text. Updates by itself when the database changes.
     */
    val books: LiveData<List<Book>> = combine(repository.books, queryFlow) { books, query ->
        filterBooks(books, query)
    }.asLiveData()

    fun setQuery(query: String) {
        savedState[KEY_QUERY] = query
    }

    fun deleteBook(book: Book) {
        viewModelScope.launch { repository.deleteBook(book) }
    }

    /** Undo for [deleteBook]: puts the same book back. */
    fun restoreBook(book: Book) {
        viewModelScope.launch { repository.restoreBook(book) }
    }

    private companion object {
        const val KEY_QUERY = "query"
    }
}

/**
 * Books whose title or author contains [query], ignoring case (also for
 * Cyrillic, which SQL LIKE would not do). A blank query keeps every book.
 */
internal fun filterBooks(books: List<Book>, query: String): List<Book> {
    val text = query.trim()
    if (text.isEmpty()) return books
    return books.filter { it.title.contains(text, ignoreCase = true) || it.author.contains(text, ignoreCase = true) }
}
