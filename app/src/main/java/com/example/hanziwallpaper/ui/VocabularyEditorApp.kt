package com.example.hanziwallpaper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.hanziwallpaper.R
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hanziwallpaper.data.Languages
import java.util.UUID
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import kotlinx.coroutines.launch
import com.example.hanziwallpaper.data.WordEntry
import com.example.hanziwallpaper.data.WordRepository
import com.example.hanziwallpaper.data.combine
import com.example.hanziwallpaper.data.normalized
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabularyEditorApp(
    repository: WordRepository,
    onSetWallpaper: () -> Unit,
) {
    val allWords by repository.words.collectAsState()
    val selected by repository.selection.collectAsState()
    val pairs = remember(allWords) { allWords.map { it.languages }.distinctBy { it.key } }
    val pages = rememberSaveableStateHolder()
    val current = pairs.find { it.key == selected }
    val words = allWords.filter { current == null || it.languages.key == current.key }
    val defaults = current ?: pairs.firstOrNull() ?: Languages.legacy
    var showEditor by remember { mutableStateOf(false) }
    var editingWord by remember { mutableStateOf<WordEntry?>(null) }
    var pendingDelete by remember { mutableStateOf<WordEntry?>(null) }

    MaterialTheme {
        Scaffold(
            topBar = {
                Column {
                    TopAppBar(
                        title = { Text("Vocabulary Wallpaper") }
                    )
                    if (pairs.isNotEmpty()) {
                        PrimaryScrollableTabRow(
                            selectedTabIndex = pairs.indexOfFirst { it.key == selected } + 1,
                            edgePadding = 12.dp,
                        ) {
                            Tab(selected = current == null, onClick = { repository.select(null) },
                                text = { Text("All") })
                            pairs.forEach { pair ->
                                Tab(selected = current == pair, onClick = { repository.select(pair) },
                                    text = { Text(pair.badges, maxLines = 1) })
                            }
                        }
                    }
                }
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
            pages.SaveableStateProvider(current?.key ?: "all") {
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
                        WallpaperPreview(
                            sample = words.firstOrNull { it.enabled },
                            activeCount = words.count { it.enabled },
                            onSetWallpaper = onSetWallpaper,
                        )
                    }

                    item { ImportButton(repository, allWords, defaults) }

                    item {
                        Text(
                            text = current?.label ?: "All words",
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
        }

        if (showEditor) {
            WordEditorDialog(
                existing = editingWord,
                onDismiss = { showEditor = false },
                defaults = defaults,
                words = allWords,
                onSave = { word, replace ->
                    if (editingWord == null) {
                        repository.importWords(listOf(word), if (replace) setOf(word.id) else emptySet())
                    } else repository.update(word, replace)
                    showEditor = false
                },
            )
        }

        pendingDelete?.let { word ->
            AlertDialog(
                onDismissRequest = { pendingDelete = null },
                title = { Text("Delete ${word.term}?") },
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
private fun WallpaperPreview(
    sample: WordEntry?,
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
            if (sample != null) {
                var revealed by remember(sample) { mutableStateOf(false) }
                Column(
                    Modifier.fillMaxWidth().clickable(
                        onClickLabel = if (revealed) "Hide translation" else "Reveal translation"
                    ) { revealed = !revealed }.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(sample.term, style = MaterialTheme.typography.headlineLarge)
                    if (revealed) {
                        if (sample.pronunciation.isNotBlank()) Text(sample.pronunciation)
                        Text(sample.translation, fontWeight = FontWeight.Bold)
                    } else {
                        Text("Tap to reveal", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("$activeCount active", style = MaterialTheme.typography.labelLarge)
                Button(onClick = onSetWallpaper, enabled = activeCount > 0) {
                    Icon(painterResource(R.drawable.ic_phone), null)
                    Spacer(Modifier.width(6.dp))
                    Text("Set wallpaper")
                }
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
                        text = word.term,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (word.pronunciation.isNotBlank()) Text(
                        text = word.pronunciation,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Switch(
                    modifier = Modifier.semantics { contentDescription = "Show ${word.term} on wallpaper" },
                    checked = word.enabled,
                    onCheckedChange = onEnabledChange,
                )
            }

            Text(word.translation, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(word.languages.badges, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                IconButton(onClick = onEdit) {
                    Icon(painterResource(R.drawable.ic_edit), "Edit ${word.term}")
                }
                IconButton(onClick = onDelete) {
                    Icon(painterResource(R.drawable.ic_delete), "Delete ${word.term}")
                }
            }
        }
    }
}

@Composable
private fun WordEditorDialog(
    existing: WordEntry?,
    onDismiss: () -> Unit,
    defaults: Languages,
    words: List<WordEntry>,
    onSave: (WordEntry, Boolean) -> Unit,
) {
    val pair = existing?.languages ?: defaults
    var from by remember { mutableStateOf(pair.from) }
    var to by remember { mutableStateOf(pair.to) }
    var translation by remember { mutableStateOf(existing?.translation.orEmpty()) }
    var term by remember(existing?.id) { mutableStateOf(existing?.term.orEmpty()) }
    val languages = Languages(from.trim(), to.trim())
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var pending by remember { mutableStateOf<WordEntry?>(null) }
    val proposal = pending
    if (proposal != null) {
        val target = words.firstOrNull { it.id != proposal.id && it.identity == proposal.identity }
        val merged = target?.combine(proposal)
        val conflict = merged?.translation != target?.translation
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(proposal.term) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (existing != null) Text("Combine ${existing.term} with ${target?.term}?")
                    Text("Current", style = MaterialTheme.typography.labelMedium)
                    Text(target?.translation.orEmpty())
                    if (conflict) {
                        Spacer(Modifier.height(12.dp))
                        Text("Incoming", style = MaterialTheme.typography.labelMedium)
                        Text(proposal.translation)
                    }
                }
            },
            confirmButton = {
                if (conflict) TextButton(onClick = { onSave(proposal, true) }) { Text("Replace") }
                Button(onClick = { onSave(proposal, false) }) { Text("Merge") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Cancel") } },
        )
        return
    }
    val canSave = languages.recognized && term.isNotBlank() && translation.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add word" else "Edit word") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LanguagePicker("From", from) { from = it }
                LanguagePicker("To", to) { to = it }
                OutlinedTextField(
                    value = term,
                    onValueChange = { term = it },
                    label = { Text("Word or phrase") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = translation,
                    onValueChange = { translation = it },
                    label = { Text("Translation") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    saving = true
                    val source = term.trim()
                    val answer = translation.trim()
                    scope.launch {
                        val preserve = existing != null && normalized(existing.term) == normalized(source) &&
                            existing.languages.sourceKey == languages.sourceKey
                        val previous = if (preserve) existing?.pronunciation.orEmpty() else ""
                        val pronunciation = previous.ifBlank { offlineHint(languages, source) }
                        val candidate = WordEntry(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            term = source,
                            pronunciation = pronunciation,
                            translation = answer,
                            enabled = existing?.enabled ?: true,
                            languages = languages,
                        )
                        saving = false
                        val target = words.firstOrNull { it.id != candidate.id && it.identity == candidate.identity }
                        val merged = target?.combine(candidate)
                        when {
                            target == null -> onSave(candidate, false)
                            existing != null || merged?.translation != target.translation -> pending = candidate
                            merged == target -> {
                                Toast.makeText(context, "Already saved", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                            else -> onSave(candidate, false)
                        }
                    }
                },
                enabled = canSave && !saving,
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
