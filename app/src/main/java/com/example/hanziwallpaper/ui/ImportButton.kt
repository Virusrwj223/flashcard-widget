package com.example.hanziwallpaper.ui

import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import com.example.hanziwallpaper.R
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.hanziwallpaper.data.*
import java.io.File
import kotlinx.coroutines.*

@Composable
fun ImportButton(repository: WordRepository, words: List<WordEntry>, defaults: Languages) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by rememberSaveable { mutableStateOf(false) }
    var from by rememberSaveable { mutableStateOf(defaults.from) }
    var to by rememberSaveable { mutableStateOf(defaults.to) }
    var source by rememberSaveable { mutableStateOf<Uri?>(null) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var cards by remember { mutableStateOf(listOf<Suggestion>()) }
    var replaceIds by remember { mutableStateOf(emptySet<String>()) }
    val photo = File(context.cacheDir, "photos/capture.jpg")
    fun photoUri() = FileProvider.getUriForFile(context, "${context.packageName}.photos", photo)
    fun close() {
        open = false
        cards = emptyList()
        replaceIds = emptySet()
        source = null
        error = ""
        photo.delete()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) {
            source = it
            error = ""
            photo.delete()
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) {
        if (it) source = photoUri() else photo.delete()
    }
    OutlinedButton(onClick = {
        from = defaults.from
        to = defaults.to
        open = true
    }, modifier = Modifier.fillMaxWidth()) {
        Icon(painterResource(R.drawable.ic_upload), null)
        Spacer(Modifier.width(8.dp))
        Text("Import")
    }
    if (!open) return
    val languages = Languages(from.trim(), to.trim())
    val reviewing = cards.isNotEmpty()
    val plan = remember(words, cards, replaceIds) {
        planChanges(words, cards.map { it.card }, replaceIds)
    }
    AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(if (reviewing) "Review" else "Import") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (reviewing) {
                    Text("${plan.added} new · ${plan.duplicates} duplicates · ${plan.updated} updated",
                        style = MaterialTheme.typography.labelLarge)
                    plan.changes.forEach { change ->
                        val card = change.incoming
                        val suggestion = cards.first { it.card.id == card.id }
                        HorizontalDivider()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(card.term, style = MaterialTheme.typography.titleLarge)
                                if (card.pronunciation.isNotBlank()) Text(card.pronunciation)
                                if (change.conflict) {
                                    Text("Current · ${change.previous?.translation}",
                                        style = MaterialTheme.typography.bodySmall)
                                }
                                Text(change.result.translation.takeUnless { change.conflict } ?: card.translation)
                                if (change.conflict) {
                                    val replacing = card.id in replaceIds
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChip(!replacing, { replaceIds = replaceIds - card.id },
                                            label = { Text("Merge") })
                                        FilterChip(replacing, { replaceIds = replaceIds + card.id },
                                            label = { Text("Replace") })
                                    }
                                }
                                if (suggestion.generated.isNotEmpty()) {
                                    Text("AI · ${suggestion.generated.joinToString()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            IconButton(onClick = {
                                cards = cards.filterNot {
                                    it.card.identity == card.identity &&
                                        normalized(it.card.translation) == normalized(card.translation)
                                }
                                replaceIds = replaceIds - cards.filter {
                                    it.card.identity == card.identity
                                }.map { it.card.id }.toSet()
                            }) {
                                Icon(painterResource(R.drawable.ic_close), "Remove ${card.term}")
                            }
                        }
                    }
                } else if (busy) {
                    LinearProgressIndicator()
                    Text("Extracting...")
                } else {
                    LanguagePicker("From", from) { from = it }
                    LanguagePicker("To", to) { to = it }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SourceTile(R.drawable.ic_folder, "PDF / image", Modifier.weight(1f)) {
                            try {
                                picker.launch(arrayOf("application/pdf", "image/*"))
                            } catch (_: android.content.ActivityNotFoundException) {
                                error = "No file picker available."
                            }
                        }
                        SourceTile(R.drawable.ic_camera, "Camera", Modifier.weight(1f)) {
                            source = null
                            error = ""
                            photo.parentFile?.mkdirs()
                            try {
                                camera.launch(photoUri())
                            } catch (_: Exception) {
                                error = "Camera unavailable. Choose an image instead."
                            }
                        }
                    }
                    source?.let { key(it) { FilePreview(it) } }
                    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (reviewing) {
                Button(onClick = {
                    repository.importWords(cards.map { it.card }, replaceIds)
                    close()
                }) { Text(if (plan.changes.isEmpty()) "Done" else "Save ${plan.added + plan.updated}") }
            } else if (!busy) {
                Button(enabled = source != null && languages.recognized,
                    onClick = {
                        val uri = source ?: return@Button
                        busy = true
                        scope.launch {
                            try {
                                val found = withContext(Dispatchers.IO) {
                                    extract(context, uri, languages)
                                }
                                cards = found
                                if (cards.isEmpty()) error = "No new words found."
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: ImportError) {
                                error = e.message.orEmpty()
                            } catch (_: Exception) {
                                error = "Import failed. Try again."
                            } finally {
                                busy = false
                            }
                        }
                    }) {
                    Icon(painterResource(R.drawable.ic_upload), null)
                    Spacer(Modifier.width(6.dp))
                    Text("Send to Gemini")
                }
            }
        },
        dismissButton = { if (!busy) TextButton(onClick = { close() }) { Text("Cancel") } },
    )
}

@Composable
private fun SourceTile(icon: Int, label: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = modifier) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(painterResource(icon), null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun FilePreview(uri: Uri) {
    val resolver = LocalContext.current.contentResolver
    val preview by produceState<Pair<String, android.graphics.Bitmap?>?>(null, uri) {
        value = withContext(Dispatchers.IO) {
            val name = runCatching {
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                    if (it.moveToFirst()) it.getString(0) else null
                }
            }.getOrNull() ?: "Selected file"
            val image = if (Build.VERSION.SDK_INT >= 29) {
                runCatching { resolver.loadThumbnail(uri, Size(640, 400), null) }.getOrNull()
            } else null
            name to image
        }
    }
    preview?.let { (name, image) ->
        image?.let {
            Image(it.asImageBitmap(), name, Modifier.fillMaxWidth().height(128.dp))
        }
        Text(name, style = MaterialTheme.typography.labelMedium,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
