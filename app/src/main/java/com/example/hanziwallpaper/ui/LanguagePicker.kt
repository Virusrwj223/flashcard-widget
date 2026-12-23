package com.example.hanziwallpaper.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import com.example.hanziwallpaper.data.languageCode
import com.example.hanziwallpaper.data.searchLanguages

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LanguagePicker(label: String, selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val scroll = rememberScrollState()
    val code = remember(selected) { languageCode(selected) }
    val selection = remember(code) {
        searchLanguages("").find { it.code == code }
    }
    fun close() {
        expanded = false
        query = ""
        focus.clearFocus()
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (it) expanded = true else close() },
    ) {
        OutlinedTextField(
            value = if (expanded) query else selection?.name ?: selected,
            onValueChange = {
                query = it.take(64)
                expanded = true
            },
            label = { Text(label) },
            placeholder = { Text("Search languages") },
            isError = !expanded && code == null,
            supportingText = if (!expanded && code == null) ({ Text("Choose a language") }) else null,
            leadingIcon = if (expanded || code == null) null else ({ Text(badge(selected)) }),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
        )
        val matches = remember(query) { searchLanguages(query) }
        LaunchedEffect(query, expanded) { scroll.scrollTo(0) }
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = ::close, scrollState = scroll) {
            if (matches.isEmpty()) {
                DropdownMenuItem(text = { Text("No matches") }, onClick = {}, enabled = false)
            }
            matches.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.name) },
                    leadingIcon = { Text(remember(option.code) { badge(option.code) }) },
                    onClick = {
                        onSelect(option.value)
                        close()
                    },
                )
            }
        }
    }
}
