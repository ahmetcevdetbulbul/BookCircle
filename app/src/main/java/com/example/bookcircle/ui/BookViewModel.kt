package com.example.bookcircle.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookcircle.data.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BookViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = BookDatabase.getDatabase(app).bookDao()

    val books = dao.getAllBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addBook(title: String) {
        viewModelScope.launch {
            dao.insert(BookEntity(title = title))
        }
    }

    fun updateBook(book: BookEntity) {
        viewModelScope.launch { dao.update(book) }
    }

    fun deleteBook(book: BookEntity) {
        viewModelScope.launch { dao.delete(book) }
    }

    fun toggleRead(book: BookEntity) = viewModelScope.launch {
        updateBook(book.copy(isRead = !book.isRead))
    }
}
