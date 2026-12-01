package app.nota.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import app.nota.data.repository.NoteSearch
import app.nota.ui.components.NotaSecondaryButton
import app.nota.ui.components.NoteCard
import app.nota.ui.theme.NotaSpacing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.koin.androidx.compose.koinViewModel

/** Search (Phase 1b): FTS results as note cards + saved searches. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    onOpenNote: (String) -> Unit = {},
    onBack: () -> Unit = {},
    // Beginner AI Setup #1 (F7): where the "search by meaning is
    // off" hint goes (Settings → AI features).
    onOpenAiSettings: () -> Unit = {},
    viewModel: SearchViewModel = koinViewModel(),
) {
    val query by viewModel.query.collectAsState()
    val results by viewModel.results.collectAsState()
    val semanticHint by viewModel.semanticHint.collectAsState()
    val saved by viewModel.savedSearches.collectAsState()
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        viewModel.refreshSemanticHint()
    }
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveName by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Search") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(NotaSpacing.md)) {
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.setQuery(it) },
                label = { Text("Search notes") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
            // Beginner AI Setup #1 (F7), config-aware since fix
            // round 2: ONE quiet tappable line, present only
            // while search-by-meaning is off for want of AI
            // setup. Its wording names what is actually missing
            // — a key for a preset (whose setup a key completes),
            // the rest of setup otherwise — and the line is
            // absent once an embedding config resolves, so the
            // results layout below is exactly as it was.
            val hintText = when (semanticHint) {
                SemanticHint.NEEDS_KEY ->
                    "Search by meaning is off — add an API key to switch it on"
                SemanticHint.NEEDS_SETUP ->
                    "Search by meaning is off — finish setting up your AI provider to switch it on"
                SemanticHint.OFF -> null
            }
            if (hintText != null) {
                Text(
                    hintText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clickable { onOpenAiSettings() }
                        .padding(top = NotaSpacing.sm, bottom = NotaSpacing.xs),
                )
            }
            if (saved.isNotEmpty()) {
                Spacer(Modifier.height(NotaSpacing.sm))
                Text("Saved searches", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(NotaSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(NotaSpacing.xs),
                ) {
                    saved.forEach { search ->
                        InputChip(
                            selected = false,
                            onClick = { viewModel.applySaved(search) },
                            label = { Text(search.name) },
                            trailingIcon = {
                                IconButton(onClick = { viewModel.deleteSaved(search) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Delete ${search.name}")
                                }
                            },
                        )
                    }
                }
            }
            if (query.isNotBlank()) {
                Spacer(Modifier.height(NotaSpacing.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${results.size} result(s)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    NotaSecondaryButton(text = "Save this search", onClick = { showSaveDialog = true })
                }
                Spacer(Modifier.height(NotaSpacing.sm))
                if (results.isEmpty()) {
                    // First-run polish (approved copy, 2026-12-01):
                    // headline + guidance line, replacing the bare
                    // "No notes match …" sentence.
                    Column {
                        Text(
                            "No matching notes.",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(NotaSpacing.xs))
                        Text(
                            "Try a different word or phrasing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    // Search Quality Pass: ONE ranked list. Every
                    // card shows the match-window snippet with the
                    // query terms highlighted (1.x's <mark>);
                    // meaning-only hits carry the "By meaning"
                    // badge and show their matching passage.
                    val terms = NoteSearch.terms(query)
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = NotaSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(NotaSpacing.md),
                    ) {
                        items(results, key = { it.id }) { result ->
                            val note = result.row
                            NoteCard(
                                title = note.title,
                                snippet = result.snippet,
                                snippetAnnotated = if (result.snippet.isBlank()) null
                                    else highlightedSnippet(result.snippet, terms),
                                badgeText = if (result.byMeaning) "By meaning" else null,
                                updatedLabel = SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(note.updatedAt)),
                                pinned = note.pinned,
                                favourite = note.favourite,
                                locked = note.locked,
                                onClick = { onOpenNote(note.id) },
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(NotaSpacing.md))
                Text(
                    "Type to search titles and body text. Save a search to re-run it later.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save this search") },
            text = {
                OutlinedTextField(
                    value = saveName, onValueChange = { saveName = it },
                    label = { Text("Name") }, singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.saveCurrentSearch(saveName)
                        saveName = ""
                        showSaveDialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            },
        )
    }
}

/**
 * Search Quality Pass: the snippet with every query-term
 * occurrence styled — 1.x's `<mark>` (accent-soft background +
 * full-strength text) mapped onto Nota's palette: the term
 * reads at full onSurface strength in Medium weight against
 * the card's muted body text. Ranges come from the pure
 * [NoteSearch.highlightRanges] seam.
 */
@Composable
private fun highlightedSnippet(snippet: String, terms: List<String>): AnnotatedString {
    val markStyle = SpanStyle(
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Medium,
    )
    return remember(snippet, terms, markStyle) {
        val ranges = NoteSearch.highlightRanges(snippet, terms)
        if (ranges.isEmpty()) {
            AnnotatedString(snippet)
        } else {
            buildAnnotatedString {
                append(snippet)
                for (range in ranges) addStyle(markStyle, range.first, range.last + 1)
            }
        }
    }
}
