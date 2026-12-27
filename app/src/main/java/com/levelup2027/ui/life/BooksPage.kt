package com.levelup2027.ui.life

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.data.Book
import com.levelup2027.domain.BookStatus
import com.levelup2027.ui.ButtonRow
import com.levelup2027.ui.ChipRow
import com.levelup2027.ui.DateButton
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.SwitchRow
import com.levelup2027.ui.TextEntry
import com.levelup2027.ui.formatDate

private fun BookStatus.labelRes(): Int = when (this) {
    BookStatus.WANT -> R.string.book_want
    BookStatus.READING -> R.string.book_reading
    BookStatus.DONE -> R.string.done
}

@Composable
fun BooksPage(state: LifeState, viewModel: LifeViewModel) {
    var editing by remember { mutableStateOf<Book?>(null) }
    var deleting by remember { mutableStateOf<Book?>(null) }
    val books = state.data.books

    OutlinedButton(onClick = { editing = Book(viewModel.newId(), "") }) { Text(stringResource(R.string.add_book)) }
    if (books.isEmpty()) Text(stringResource(R.string.nothing_yet))

    listOf(BookStatus.READING, BookStatus.WANT, BookStatus.DONE).forEach { status ->
        val rows = books.filter { it.status == status }.sortedBy { it.title.lowercase() }
        if (rows.isNotEmpty()) Text(stringResource(status.labelRes()), style = MaterialTheme.typography.titleLarge)
        rows.forEach { book ->
            SectionCard {
                Text(book.title, style = MaterialTheme.typography.titleMedium)
                if (book.author.isNotBlank()) Text(book.author)
                if (book.technical) Text(stringResource(R.string.technical))
                book.finishedOn?.let { Text(stringResource(R.string.finished_on, formatDate(it))) }
                if (book.note.isNotBlank()) Text(book.note)
                ButtonRow {
                    TextButton(onClick = { editing = book }) { Text(stringResource(R.string.edit)) }
                    TextButton(onClick = { deleting = book }) { Text(stringResource(R.string.delete)) }
                }
            }
        }
    }

    editing?.let { book ->
        var title by remember(book) { mutableStateOf(book.title) }
        var author by remember(book) { mutableStateOf(book.author) }
        var technical by remember(book) { mutableStateOf(book.technical) }
        var status by remember(book) { mutableStateOf(book.status) }
        var finished by remember(book) { mutableStateOf(book.finishedOn) }
        var note by remember(book) { mutableStateOf(book.note) }
        EditDialog(
            title = stringResource(R.string.book),
            canSave = title.isNotBlank(),
            onDismiss = { editing = null },
            onSave = {
                editing = null
                val saved = book.copy(
                    title = title.trim(),
                    author = author.trim(),
                    technical = technical,
                    status = status,
                    finishedOn = if (status == BookStatus.DONE) finished ?: state.today else null,
                    note = note.trim(),
                )
                viewModel.write { it.saveBook(saved) }
            },
        ) {
            TextEntry(stringResource(R.string.block_title), title) { title = it }
            TextEntry(stringResource(R.string.author), author) { author = it }
            SwitchRow(stringResource(R.string.technical), technical) { technical = it }
            ChipRow(BookStatus.entries.map { it to stringResource(it.labelRes()) }, status) { status = it }
            if (status == BookStatus.DONE) {
                DateButton(stringResource(R.string.date), finished ?: state.today, state.today) {
                    finished = it.coerceIn(0L, 100_000L)
                }
            }
            TextEntry(stringResource(R.string.note), note) { note = it }
        }
    }

    deleting?.let { book ->
        DeleteDialog(book.title, onDismiss = { deleting = null }) {
            deleting = null
            viewModel.write { it.deleteBook(book) }
        }
    }
}
