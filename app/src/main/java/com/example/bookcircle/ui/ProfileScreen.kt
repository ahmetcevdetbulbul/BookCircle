package com.example.bookcircle.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/* ---------- DataStore setup ---------- */
val Context.dataStore by preferencesDataStore(name = "profile_prefs")

private object ProfileKeys {
    val USERNAME = stringPreferencesKey("username")
    val PHOTO_URI = stringPreferencesKey("photo_uri")
}

/* ---------- ViewModel for profile ---------- */
class ProfileViewModel(app: Application) : AndroidViewModel(app) {
    private val ds = app.applicationContext.dataStore

    val usernameFlow = ds.data.map { it[ProfileKeys.USERNAME] ?: "" }
    val photoUriFlow = ds.data.map { it[ProfileKeys.PHOTO_URI] ?: "" }

    suspend fun saveUsername(name: String) {
        ds.edit { it[ProfileKeys.USERNAME] = name }
    }

    suspend fun savePhoto(uri: String) {
        ds.edit { it[ProfileKeys.PHOTO_URI] = uri }
    }
}

/* ---------- UI ---------- */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    vm: ProfileViewModel = viewModel(),
    bookVm: BookViewModel = viewModel() // <- use your existing Room-backed VM
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Profile data
    val username by vm.usernameFlow.collectAsState(initial = "")
    val photoUri by vm.photoUriFlow.collectAsState(initial = "")
    var localName by remember(username) { mutableStateOf(username) }

    // Books stats from Room
    val books by bookVm.books.collectAsState(initial = emptyList())
    val totalBooks = books.size
    val readBooks = books.count { it.isRead }
    val unreadBooks = totalBooks - readBooks
    val readPercent: Int = if (totalBooks == 0) 0 else ((readBooks * 100f) / totalBooks).toInt()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) { }
            scope.launch { vm.savePhoto(uri.toString()) }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Top row (Back + Title)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Profile",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)
            )
            Spacer(Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))

        // Greeting (optional)
        if (username.isNotBlank()) {
            Text(
                text = "Hello, $username 👋",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // --- Stats row ---
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(title = "Total", value = totalBooks.toString(), modifier = Modifier.weight(1f))
            StatCard(title = "Read", value = readBooks.toString(), modifier = Modifier.weight(1f))
            StatCard(title = "Unread", value = unreadBooks.toString(), modifier = Modifier.weight(1f))
        }

        // Progress toward reading all books (nice touch)
        if (totalBooks > 0) {
            Text("Reading Progress: $readPercent%", style = MaterialTheme.typography.bodyMedium)
            LinearProgressIndicator(
                progress = readBooks / (totalBooks.coerceAtLeast(1)).toFloat(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        // Photo
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (photoUri.isNotEmpty()) {
                Image(
                    painter = rememberAsyncImagePainter(photoUri),
                    contentDescription = "Profile photo",
                    modifier = Modifier.size(120.dp)
                )
            } else {
                Surface(
                    tonalElevation = 2.dp,
                    modifier = Modifier.size(120.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No Photo")
                    }
                }
            }
        }
        Button(
            onClick = { photoPicker.launch(arrayOf("image/*")) },
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 8.dp)
        ) { Text("Change Photo") }

        Spacer(Modifier.height(16.dp))

        // Username edit
        OutlinedTextField(
            value = localName,
            onValueChange = { localName = it },
            label = { Text("Username") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Button(
            onClick = { scope.launch { vm.saveUsername(localName.trim()) } },
            enabled = localName.isNotBlank(),
            modifier = Modifier
                .align(Alignment.End)
                .padding(top = 8.dp)
        ) { Text("Save") }
    }
}

/* ---------- Small reusable stat card ---------- */
@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}
