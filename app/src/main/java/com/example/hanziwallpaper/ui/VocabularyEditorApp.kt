package com.example.hanziwallpaper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hanziwallpaper.data.WordEntry
import com.example.hanziwallpaper.data.WordRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabularyEditorApp(
    repository: WordRepository,
    onSetWallpaper: () -> Unit,
) {
    val words by repository.words.collectAsState()
    var showEditor by remember { mutableStateOf(false) }
    var editingWord by remember { mutableStateOf<WordEntry?>(null) }
    var pendingDelete by remember { mutableStateOf<WordEntry?>(null) }

    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Hanzi Wallpaper")
                            Text(
                                text = "Your own tap-to-reveal vocabulary",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingWord = null
                        showEditor = true
                    },
                    text = { Text("Add word") },
                    icon = { Text("＋", fontSize = 22.sp) },
                )
            },
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 12.dp,
                    end = 16.dp,
                    bottom = 104.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    IntroCard(
                        activeCount = words.count { it.enabled },
                        onSetWallpaper = onSetWallpaper,
                    )
                }

                item {
                    Text(
                        text = "My words",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (words.isEmpty()) {
                    item {
                        EmptyListCard()
                    }
                } else {
                    items(words, key = { it.id }) { word ->
                        WordCard(
                            word = word,
                            onEnabledChange = { enabled ->
                                repository.update(word.copy(enabled = enabled))
                            },
                            onEdit = {
                                editingWord = word
                                showEditor = true
                            },
                            onDelete = { pendingDelete = word },
                        )
                    }
                }
            }
        }

        if (showEditor) {
            WordEditorDialog(
                existing = editingWord,
                onDismiss = { showEditor = false },
                onSave = { hanzi, pinyin, meaning ->
                    val existing = editingWord
                    if (existing == null) {
                        repository.add(hanzi, pinyin, meaning)
                    } else {
                        repository.update(
                            existing.copy(
                                hanzi = hanzi.trim(),
                                pinyin = pinyin.trim(),
                                meaning = meaning.trim(),
                            )
                        )
                    }
                    showEditor = false
                },
            )
        }

        pendingDelete?.let { word ->
            AlertDialog(
                onDismissRequest = { pendingDelete = null },
                title = { Text("Delete ${word.hanzi}?") },
                text = { Text("This removes the word from the editor and wallpaper rotation.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            repository.delete(word.id)
                            pendingDelete = null
                        }
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDelete = null }) {
                        Text("Cancel")
                    }
                },
            )
        }
    }
}

@Composable
private fun IntroCard(
    activeCount: Int,
    onSetWallpaper: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "认识",
                fontSize = 50.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Tap the card on your wallpaper to reveal pinyin and meaning. " +
                    "Leave the Home Screen, return, and the next shuffled word appears.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = "$activeCount active ${if (activeCount == 1) "word" else "words"}",
                style = MaterialTheme.typography.labelLarge,
            )
            Button(
                onClick = onSetWallpaper,
                enabled = activeCount > 0,
            ) {
                Text("Set live wallpaper")
            }
        }
    }
}

@Composable
private fun EmptyListCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("No words yet", fontWeight = FontWeight.Bold)
            Text("Press “Add word” to create your first custom flashcard.")
        }
    }
}

@Composable
private fun WordCard(
    word: WordEntry,
    onEnabledChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (word.enabled) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = word.hanzi,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = word.pinyin,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Switch(
                    checked = word.enabled,
                    onCheckedChange = onEnabledChange,
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = word.meaning,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onEdit) {
                    Text("Edit")
                }
                Spacer(Modifier.width(4.dp))
                TextButton(onClick = onDelete) {
                    Text("Delete")
                }
            }
        }
    }
}

@Composable
private fun WordEditorDialog(
    existing: WordEntry?,
    onDismiss: () -> Unit,
    onSave: (hanzi: String, pinyin: String, meaning: String) -> Unit,
) {
    var hanzi by remember(existing?.id) { mutableStateOf(existing?.hanzi.orEmpty()) }
    var pinyin by remember(existing?.id) { mutableStateOf(existing?.pinyin.orEmpty()) }
    var meaning by remember(existing?.id) { mutableStateOf(existing?.meaning.orEmpty()) }

    val canSave = hanzi.isNotBlank() && pinyin.isNotBlank() && meaning.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add word" else "Edit word") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = hanzi,
                    onValueChange = { hanzi = it },
                    label = { Text("Chinese word") },
                    placeholder = { Text("认识") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = pinyin,
                    onValueChange = { pinyin = it },
                    label = { Text("Pinyin") },
                    placeholder = { Text("rènshi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = meaning,
                    onValueChange = { meaning = it },
                    label = { Text("Meaning") },
                    placeholder = { Text("to know; to recognise") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(hanzi, pinyin, meaning) },
                enabled = canSave,
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
