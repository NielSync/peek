package com.peek.search.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
    if (screen == Screen.Settings.name) {
        SettingsScreen(
            prefs = prefs,
            repository = repository,
            onBack = { screen = Screen.Search.name },
        )
    } else {
        SearchScreen(
            prefs = prefs,
            repository = repository,
            focusTrigger = focusTrigger,
            onOpenSettings = { screen = Screen.Settings.name },
        )
    }
}
