package com.example.bookcircle

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import com.example.bookcircle.data.BookEntity
import com.example.bookcircle.ui.BookViewModel
import com.example.bookcircle.ui.ProfileScreen
import com.example.bookcircle.ui.theme.BookCircleTheme

/* Simple in-app navigation */
private enum class Screen { HOME, PROFILE }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BookCircleTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    var screen by remember { mutableStateOf(Screen.HOME) }
    when (screen) {
        Screen.HOME -> BookApp(onOpenProfile = { screen = Screen.PROFILE })
        Screen.PROFILE -> ProfileScreen(onBack = { screen = Screen.HOME })
    }
}

@Composable
fun BookApp(
    onOpenProfile: () -> Unit,
    vm: BookViewModel = viewModel()
) {
    var titleInput by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val books by vm.books.collectAsState()
    val filtered = remember(books, searchQuery) {
        if (searchQuery.isBlank()) books
        else books.filter { it.title.contains(searchQuery.trim(), ignoreCase = true) }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (titleInput.isNotBlank()) {
                        vm.addBook(titleInput.trim())
                        titleInput = ""
                    }
                }
            ) { Text("+") }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            // Background photo
            Image(
                painter = painterResource(id = R.drawable.bacground),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            Column(
                Modifier
                    .padding(padding)
                    .padding(16.dp)
            ) {
                // TOP BAR: Profile (left) + Search (right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Profile icon (left)
                    IconButton(onClick = onOpenProfile) {
                        Icon(Icons.Filled.AccountCircle, contentDescription = "Profile")
                    }

                    Spacer(Modifier.weight(1f))

                    // Search area (right)
                    AnimatedVisibility(
                        visible = searchOpen,
                        enter = expandHorizontally(),
                        exit = shrinkHorizontally()
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .border(
                                    width = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(6.dp)
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { Text("Search book") },
                                modifier = Modifier
                                    .widthIn(min = 200.dp)
                                    .padding(end = 4.dp),
                                singleLine = true,
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                                        }
                                    }
                                }
                            )
                            IconButton(onClick = {
                                searchQuery = ""
                                searchOpen = false
                            }) {
                                Icon(Icons.Filled.Close, contentDescription = "Close search")
                            }
                        }
                    }

                    if (!searchOpen) {
                        IconButton(onClick = { searchOpen = true }) {
                            Icon(Icons.Filled.Search, contentDescription = "Search")
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Thicker border for "Book Title"
                Box(
                    Modifier
                        .fillMaxWidth()
                        .border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(6.dp)
                        )
                ) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Book Title") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                Spacer(Modifier.height(16.dp))

                LazyColumn {
                    items(filtered, key = { it.id }) { book ->
                        BookCard(
                            book = book,
                            onUpdate = { updated -> vm.updateBook(updated) },
                            onDelete = { toDelete -> vm.deleteBook(toDelete) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BookCard(
    book: BookEntity,
    onUpdate: (BookEntity) -> Unit,
    onDelete: (BookEntity) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var localNotes by remember(book.id) { mutableStateOf(book.notes) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val context = LocalContext.current  // ✅ read once here

    // SAF picker with persistable read permission
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) { }
            onUpdate(book.copy(photoUri = uri.toString()))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Book") },
            text = { Text("Are you sure you want to delete “${book.title}”?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(book)
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    Card(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { expanded = !expanded }
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                book.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (!book.photoUri.isNullOrEmpty()) {
                Image(
                    painter = rememberAsyncImagePainter(book.photoUri),
                    contentDescription = "Book cover",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .padding(top = 8.dp)
                )
            }

            if (expanded) {
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = localNotes,
                    onValueChange = { localNotes = it },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { onUpdate(book.copy(notes = localNotes)) }) {
                        Text("Save Notes")
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Rating: ")
                    Spacer(Modifier.width(8.dp))
                    repeat(5) { i ->
                        Text(
                            if (i < book.rating) "★" else "☆",
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .clickable { onUpdate(book.copy(rating = i + 1)) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Button(onClick = { photoPicker.launch(arrayOf("image/*")) }) {
                    Text("Add / Change Photo")
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(onClick = { onUpdate(book.copy(isRead = !book.isRead)) }) {
                        Text(if (book.isRead) "Mark as Unread" else "Mark as Read")
                    }

                    // ✅ Little status text on the right
                    Text(
                        text = if (book.isRead) "Already Read" else "Not Read Yet",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Light
                    )
                }

                Spacer(Modifier.height(8.dp))


                Spacer(Modifier.height(8.dp))

                // ✅ Use the captured context (not LocalContext.current here)
                Button(onClick = { shareBook(context, book) }) {
                    Text("Share")
                }

                Spacer(Modifier.height(8.dp))

                Button(onClick = { showDeleteConfirm = true }) {
                    Text("Delete")
                }
            }
        }
    }
}

/* ---------- Share helper ---------- */
private fun shareBook(context: Context, book: BookEntity) {
    val safeRating = book.rating.coerceIn(0, 5)
    val stars = "★".repeat(safeRating) + "☆".repeat(5 - safeRating)

    val message = buildString {
        appendLine("📚 ${book.title}")
        appendLine("⭐ Rating: $stars")
        if (book.notes.isNotBlank()) {
            appendLine()
            appendLine("📝 Notes:")
            appendLine(book.notes)
        }
        appendLine()
        append("— Shared from BookCircle")
    }

    val intent = if (!book.photoUri.isNullOrEmpty()) {
        Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_TEXT, message)
            putExtra(Intent.EXTRA_STREAM, Uri.parse(book.photoUri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
    }
    context.startActivity(Intent.createChooser(intent, "Share book"))
}
