package com.peek.search.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.peek.search.data.PeekPrefs
import com.peek.search.data.PrefsRepository

private enum class Screen { Search, Settings }

@Composable
fun PeekApp(
    prefs: PeekPrefs,
    repository: PrefsRepository,
    focusTrigger: Int,
) {
    var screen by rememberSaveable { mutableStateOf(Screen.Search.name) }
    Box(modifier = Modifier.fillMaxSize()) {
        // The search screen stays composed underneath Settings so the current
        // session (results, scroll position, session cookies) survives a
        // settings visit — it is only cleared by going home or on exit.
        SearchScreen(
            prefs = prefs,
            repository = repository,
            focusTrigger = focusTrigger,
            onOpenSettings = { screen = Screen.Settings.name },
        )
        if (screen == Screen.Settings.name) {
            SettingsScreen(
                prefs = prefs,
                repository = repository,
                onBack = { screen = Screen.Search.name },
            )
        }
    }
}
