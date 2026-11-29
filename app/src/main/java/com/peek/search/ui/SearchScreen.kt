package com.peek.search.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peek.search.data.Engines
import com.peek.search.data.PeekPrefs
import com.peek.search.data.Region
import com.peek.search.data.PrefsRepository
import com.peek.search.data.SearchEngine
import com.peek.search.data.SuggestClient
import com.peek.search.util.LinkOpener
import com.peek.search.web.EngineWebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class SuggestionItem(val text: String, val isRecent: Boolean)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    prefs: PeekPrefs,
    repository: PrefsRepository,
    focusTrigger: Int,
    onOpenSettings: () -> Unit,
) {
    val engine = prefs.engine
    // Suggestions may come from a different engine than the one being searched
    // (Settings → Behavior → Suggestion source). Null = follow the search engine.
    val suggestionEngine = prefs.suggestEngineId
        ?.let { id -> Engines.all.firstOrNull { it.id == id } }
        ?: engine
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var query by rememberSaveable { mutableStateOf("") }
    var searchFocused by rememberSaveable { mutableStateOf(false) }
    var submittedQuery by rememberSaveable { mutableStateOf<String?>(null) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var suggestLoading by remember { mutableStateOf(false) }
    var pageLoading by remember { mutableStateOf(false) }
    var pageRendered by remember { mutableStateOf(false) }
    var linkSheetUrl by remember { mutableStateOf<String?>(null) }
    var suggestJob by remember { mutableStateOf<Job?>(null) }
    var preloadUrl by remember { mutableStateOf<String?>(null) }
    var preloadJob by remember { mutableStateOf<Job?>(null) }
    val focusRequester = remember { FocusRequester() }
    val suggestClient = remember { SuggestClient() }

    fun hideKeyboard() {
        keyboard?.hide()
        focusManager.clearFocus()
    }

    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun onQueryChange(newQuery: String) {
        query = newQuery
        suggestJob?.cancel()
        preloadJob?.cancel()
        if (newQuery.isBlank()) {
            suggestions = emptyList()
            suggestLoading = false
            // Leaving the typed query entirely: drop any un-committed preload
            // (unless committed results are on screen — they stay).
            if (submittedQuery == null) preloadUrl = null
            return
        }
        // Opt-in background preload: once typing settles, start loading the
        // results page so submitting feels instant. The dots placeholder covers
        // it until it renders. Off = results load only on search (old behavior).
        if (prefs.preloadResults && newQuery.trim() != submittedQuery) {
            preloadJob = scope.launch {
                delay(600)
                val settled = newQuery.trim()
                if (settled.isNotEmpty() && settled != submittedQuery) {
                    preloadUrl = Engines.searchUrl(engine, settled, prefs.region, prefs.noAi)
                }
            }
        }
        if (!prefs.showSuggestions || newQuery.isBlank()) {
            suggestions = emptyList()
            suggestLoading = false
            return
        }
        suggestJob = scope.launch {
            suggestLoading = true
            delay(200) // debounce keystrokes
            val remote = withContext(Dispatchers.IO) { suggestClient.fetch(suggestionEngine, newQuery) }
            val localMatches = if (prefs.rememberSearches) {
                prefs.recents.filter {
                    it.contains(newQuery, ignoreCase = true) && !remote.contains(it)
                }
            } else {
                emptyList()
            }
            suggestions = (remote + localMatches).take(8)
            suggestLoading = false
        }
    }

    fun submit(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        query = trimmed
        submittedQuery = trimmed
        suggestions = emptyList()
        suggestLoading = false
        searchFocused = false
        preloadJob?.cancel()
        preloadUrl = null
        hideKeyboard()
        if (prefs.rememberSearches) scope.launch { repository.addRecent(trimmed) }
    }

    fun focusSearch() {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    /** Back to the home screen; leaving composition also wipes the web session. */
    fun goHome() {
        query = ""
        submittedQuery = null
        suggestions = emptyList()
        suggestLoading = false
        pageLoading = false
        linkSheetUrl = null
        searchFocused = false
        pageRendered = false
        if (prefs.autoKeyboard) {
            focusSearch()
        } else {
            hideKeyboard()
        }
    }

    fun openExternal(url: String) {
        LinkOpener.openExternal(context, url) { ok ->
            notify(if (ok) "Opened in your browser" else "No browser app found")
        }
    }

    // Widget / external intent: open with the keyboard raised, ready to type.
    LaunchedEffect(focusTrigger) {
        if (focusTrigger > 0) {
            focusRequester.requestFocus()
            delay(120)
            keyboard?.show()
        }
    }

    // Watchdog: never let the page spinner spin forever (e.g. a stalled load
    // after restore). The WebView keeps loading even if we stop showing it.
    LaunchedEffect(pageLoading) {
        if (pageLoading) {
            delay(20_000)
            pageLoading = false
        }
    }

    // Fresh start on the home page: raise the keyboard if the user opted in.
    // Runs once per composition — the settings round-trip doesn't re-trigger it.
    LaunchedEffect(Unit) {
        if (prefs.autoKeyboard && submittedQuery == null) {
            focusRequester.requestFocus()
            delay(120)
            keyboard?.show()
        }
    }

    val searchUrl = submittedQuery?.let { Engines.searchUrl(engine, it, prefs.region, prefs.noAi) }

    // A fresh WebView (new engine, or first search after home) starts with a blank
    // page — reset so the loading placeholder shows until the engine renders.
    // A stale preload URL from the previous engine/region/AI setting is dropped.
    LaunchedEffect(engine.id, prefs.region, prefs.noAi) {
        pageRendered = false
        preloadJob?.cancel()
        preloadUrl = null
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                // Consume what Scaffold already applied, then lift everything above
                // the keyboard so in-page inputs (AI chat bubbles, the engine's own
                // search fields) stay visible while typing.
                .consumeWindowInsets(padding)
                .imePadding()
                .fillMaxSize(),
        ) {
            SearchBarSection(
                query = query,
                engine = engine,
                focused = searchFocused,
                suggestions = suggestions.map { SuggestionItem(it, isRecent = false) },
                recents = if (prefs.rememberSearches) prefs.recents else emptyList(),
                suggestLoading = suggestLoading,
                showSuggestions = prefs.showSuggestions,
                focusRequester = focusRequester,
                onQueryChange = ::onQueryChange,
                onFocusChange = { searchFocused = it },
                onSubmit = ::submit,
                onClear = {
                    query = ""
                    suggestions = emptyList()
                    focusRequester.requestFocus()
                },
                onCollapse = { hideKeyboard() },
                onHome = ::goHome,
                onFocusSearch = ::focusSearch,
                onOpenSettings = { hideKeyboard(); onOpenSettings() },
            )

            AnimatedVisibility(visible = pageLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Box(modifier = Modifier.fillMaxSize()) {
                val activeUrl = searchUrl ?: preloadUrl
                if (activeUrl == null) {
                    EmptyState(
                        engine = engine,
                        region = prefs.region,
                        recents = if (prefs.rememberSearches) prefs.recents else emptyList(),
                        onRecentClick = ::submit,
                        onOpenSettings = onOpenSettings,
                    )
                } else {
                    // Fresh WebView per engine: switching engines starts clean, so one
                    // engine never sees another's cookies or storage. The URL is the
                    // committed search, or the in-flight background preload.
                    key(engine.id) {
                        EngineWebView(
                            engine = engine,
                            url = activeUrl,
                            openLinksExternally = prefs.openLinksExternally,
                            clearDataOnExit = prefs.clearWebDataOnExit,
                            onPageStarted = { pageLoading = true },
                            onPageFinished = {
                                pageLoading = false
                                pageRendered = true
                            },
                            onExternalOpen = { openExternal(it) },
                            onLinkContext = { linkSheetUrl = it },
                        )
                    }
                    // Chatbot-style placeholder: covers the blank WebView until the
                    // engine's page finishes rendering (fresh loads and preloads —
                    // in-page navigations keep the previous page visible, browser-style).
                    androidx.compose.animation.AnimatedVisibility(
                        visible = pageLoading && !pageRendered,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        LoadingResultsPlaceholder(engine = engine)
                    }
                }
            }
        }
    }

    LinkSheet(
        url = linkSheetUrl,
        onDismiss = { linkSheetUrl = null },
        onOpen = { link ->
            linkSheetUrl = null
            openExternal(link)
        },
        onCopy = { link ->
            clipboard.setText(AnnotatedString(link))
            linkSheetUrl = null
            notify("Link copied")
        },
        onShare = { link ->
            linkSheetUrl = null
            val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(android.content.Intent.EXTRA_TEXT, link)
            }
            context.startActivity(android.content.Intent.createChooser(send, "Share link"))
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchBarSection(
    query: String,
    engine: SearchEngine,
    focused: Boolean,
    suggestions: List<SuggestionItem>,
    recents: List<String>,
    suggestLoading: Boolean,
    showSuggestions: Boolean,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onSubmit: (String) -> Unit,
    onClear: () -> Unit,
    onCollapse: () -> Unit,
    onHome: () -> Unit,
    onFocusSearch: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(28.dp),
            color = if (focused) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            shadowElevation = if (focused) 4.dp else 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .height(56.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (focused) {
                    // Long-press also jumps home — handy without collapsing first.
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .combinedClickable(
                                onClick = onCollapse,
                                onLongClick = onHome,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Close search — long-press to go home",
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .combinedClickable(
                                onClick = onFocusSearch,
                                onLongClick = onHome,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = "Search — long-press to go home",
                            tint = onSurfaceVariant,
                        )
                    }
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .onFocusChanged { onFocusChange(it.isFocused) },
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit(query) }),
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search ${engine.name}",
                                    color = onSurfaceVariant,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            inner()
                        }
                    },
                )
                if (query.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear query")
                    }
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                }
            }
        }

        val showRecents = showSuggestions && query.isBlank() && recents.isNotEmpty()
        val showDropdown = focused && (suggestLoading || suggestions.isNotEmpty() || showRecents)
        if (showDropdown) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 4.dp,
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    if (showRecents) {
                        Text(
                            text = "Recent searches",
                            style = MaterialTheme.typography.labelSmall,
                            color = onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        )
                    }
                    val items = if (query.isBlank()) {
                        recents.map { SuggestionItem(it, isRecent = true) }
                    } else {
                        suggestions
                    }
                    if (suggestLoading && items.isEmpty()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                "Searching…",
                                style = MaterialTheme.typography.bodySmall,
                                color = onSurfaceVariant,
                            )
                        }
                    }
                    items.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSubmit(item.text) }
                                .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (item.isRecent) Icons.Outlined.History else Icons.Filled.Search,
                                contentDescription = null,
                                tint = onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            // Firefox-style fill arrow: pushes the suggestion into
                            // the search bar for editing instead of searching.
                            IconButton(
                                onClick = { onQueryChange(item.text) },
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    Icons.Filled.NorthWest,
                                    contentDescription = "Insert suggestion into the search bar",
                                    tint = onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(
    engine: SearchEngine,
    region: Region?,
    recents: List<String>,
    onRecentClick: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(88.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(40.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Search privately.\nOpen outside.",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Results come from ${engine.name}. Tap any link and it opens in your " +
                "browser — never in a trapped tab.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        FilledTonalButton(
            onClick = onOpenSettings,
            shape = RoundedCornerShape(20.dp),
        ) {
            Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Choose search engine")
        }
        if (region != null) {
            Spacer(modifier = Modifier.height(12.dp))
            AssistChip(
                onClick = onOpenSettings,
                label = { Text("Region: ${region.label}") },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Public,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }
        if (recents.isNotEmpty()) {
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "Recent searches",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                recents.take(8).forEach { recent ->
                    AssistChip(
                        onClick = { onRecentClick(recent) },
                        label = { Text(recent, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
        }
    }
}

/** Chatbot-style loading placeholder shown while the engine's page renders. */
@Composable
private fun LoadingResultsPlaceholder(engine: SearchEngine) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ThinkingDots()
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Loading results from ${engine.name}…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Three pulsing dots, staggered like an AI-chat "thinking" indicator. */
@Composable
private fun ThinkingDots() {
    val transition = rememberInfiniteTransition(label = "thinkingDots")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 500,
                        delayMillis = index * 150,
                        easing = LinearEasing,
                    ),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "dot$index",
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha)),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LinkSheet(
    url: String?,
    onDismiss: () -> Unit,
    onOpen: (String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
) {
    if (url == null) return
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Text(
                text = url,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            ListItem(
                headlineContent = { Text("Open in browser") },
                leadingContent = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
                modifier = Modifier.clickable { onOpen(url) },
            )
            ListItem(
                headlineContent = { Text("Copy link") },
                leadingContent = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                modifier = Modifier.clickable { onCopy(url) },
            )
            ListItem(
                headlineContent = { Text("Share link") },
                leadingContent = { Icon(Icons.Filled.Share, contentDescription = null) },
                modifier = Modifier.clickable { onShare(url) },
            )
        }
    }
}
