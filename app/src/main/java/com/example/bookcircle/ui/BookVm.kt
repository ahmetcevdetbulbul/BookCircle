package com.example.bookcircle.ui

import androidx.lifecycle.ViewModel
import com.example.bookcircle.data.Book
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class BookVm : ViewModel() {
    private val _books = MutableStateFlow(
        listOf(
            Book(title = "Clean Code", author = "Robert C. Martin"),
            Book(title = "The Pragmatic Programmer", author = "Andrew Hunt"),
            Book(title = "Gödel, Escher, Bach", author = "Douglas Hofstadter")
        )
    )
    val books = _books.asStateFlow()

    fun addBook(title: String, author: String?) {
        _books.value = _books.value + Book(title = title.trim(), author = author?.trim())
    }

    fun deleteBook(id: Long) {
        _books.value = _books.value.filterNot { it.id == id }
    }

    fun toggleRead(id: Long) {
        _books.value = _books.value.map { if (it.id == id) it.copy(isRead = !it.isRead) else it }
    }

    fun rate(id: Long, r: Int) {
        _books.value = _books.value.map { if (it.id == id) it.copy(rating = r.coerceIn(0,5)) else it }
    }

    fun updateNotes(id: Long, notes: String) {
        _books.value = _books.value.map { if (it.id == id) it.copy(notes = notes) else it }
    }

    fun find(id: Long) = _books.value.first { it.id == id }
}
