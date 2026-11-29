package bg.uni_plovdiv.fmi.mobileapps.ui.list

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.SearchView
import androidx.core.view.MenuProvider
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import bg.uni_plovdiv.fmi.mobileapps.R
import bg.uni_plovdiv.fmi.mobileapps.data.local.Book
import bg.uni_plovdiv.fmi.mobileapps.databinding.FragmentBookListBinding
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint

/** Start screen: the list of the user's books. All state lives in [BookListViewModel]. */
@AndroidEntryPoint
class BookListFragment : Fragment() {

    // The binding is only valid between onCreateView and onDestroyView;
    // clearing it afterwards prevents leaking the view hierarchy.
    private var _binding: FragmentBookListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: BookListViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBookListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val adapter = BookAdapter(onBookClick = ::openBook)
        binding.bookList.adapter = adapter
        swipeToDelete(adapter).attachToRecyclerView(binding.bookList)

        // viewLifecycleOwner stops the observer when the view is destroyed (no leaks).
        viewModel.books.observe(viewLifecycleOwner) { books ->
            adapter.submitList(books)
            binding.emptyState.isVisible = books.isEmpty()
            binding.bookList.isVisible = books.isNotEmpty()
            if (books.isEmpty()) showEmptyState(viewModel.query.trim())
        }

        // Toolbar search icons, only while this screen is visible.
        requireActivity().addMenuProvider(
            object : MenuProvider {
                override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                    menuInflater.inflate(R.menu.menu_book_list, menu)
                    setUpLocalSearch(menu.findItem(R.id.action_search_my_books))
                }

                override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                    if (menuItem.itemId != R.id.action_search_online) return false
                    findNavController().navigate(BookListFragmentDirections.actionBookListToBookSearch())
                    return true
                }
            },
            viewLifecycleOwner,
            Lifecycle.State.RESUMED,
        )

        binding.addBookFab.setOnClickListener {
            // Default bookId (-1): the detail screen opens in "new book" mode.
            findNavController().navigate(BookListFragmentDirections.actionBookListToBookDetail())
        }
    }

    /**
     * The search field in the toolbar filters the list as the user types.
     * The menu is rebuilt each time the screen comes back (e.g. from a book's
     * details), so an unfinished search is reopened with its text.
     */
    private fun setUpLocalSearch(item: MenuItem) {
        val searchView = item.actionView as SearchView
        searchView.queryHint = getString(R.string.hint_search_my_books)

        val savedQuery = viewModel.query
        if (savedQuery.isNotEmpty()) {
            item.expandActionView()
            searchView.setQuery(savedQuery, false)
            searchView.clearFocus() // no keyboard popping up on return
        }

        // Set after restoring: expanding the field clears its text, which must not wipe the saved query.
        searchView.setOnQueryTextListener(
            object : SearchView.OnQueryTextListener {
                override fun onQueryTextChange(newText: String): Boolean {
                    // When the screen is left, the toolbar collapses the field and empties it;
                    // that is not the user clearing the search, so it is ignored.
                    if (isResumed) viewModel.setQuery(newText)
                    return true
                }

                override fun onQueryTextSubmit(query: String): Boolean {
                    searchView.clearFocus() // hides the keyboard, the list is already filtered
                    return true
                }
            },
        )
    }

    /** Empty diary, or a search that matched nothing. */
    private fun showEmptyState(query: String) {
        val searching = query.isNotEmpty()
        binding.emptyIcon.setImageResource(if (searching) R.drawable.ic_search else R.drawable.ic_book_empty)
        binding.emptyTitle.text =
            if (searching) getString(R.string.no_matches_title, query) else getString(R.string.empty_list_title)
        binding.emptyHint.setText(if (searching) R.string.no_matches_hint else R.string.empty_list_hint)
    }

    private fun openBook(book: Book) {
        // Safe Args: the bookId argument is type-checked at compile time.
        findNavController().navigate(
            BookListFragmentDirections.actionBookListToBookDetail(bookId = book.id),
        )
    }

    /** Swiping a card left or right deletes the book; the Snackbar offers Undo. */
    private fun swipeToDelete(adapter: BookAdapter) = ItemTouchHelper(
        object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder,
            ) = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return
                val book = adapter.bookAt(position)
                viewModel.deleteBook(book)
                Snackbar.make(binding.root, getString(R.string.book_deleted, book.title), Snackbar.LENGTH_LONG)
                    .setAnchorView(binding.addBookFab)
                    .setAction(R.string.action_undo) { viewModel.restoreBook(book) }
                    .show()
            }
        },
    )

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
