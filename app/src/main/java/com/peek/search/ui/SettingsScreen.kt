package com.peek.search.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.os.Build
import com.peek.search.data.Engines
import com.peek.search.data.PeekPrefs
import com.peek.search.data.PrefsRepository
import com.peek.search.data.Regions
import com.peek.search.data.SearchEngine
import com.peek.search.data.ThemeMode
import com.peek.search.util.LinkOpener
import kotlinx.coroutines.launch

private const val REPO_URL = "https://github.com/NielSync/peek"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: PeekPrefs,
    repository: PrefsRepository,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val versionLabel = remember {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                info.versionCode.toLong()
            }
            "Version ${info.versionName} ($code)"
        }.getOrDefault("")
    }
    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
        ) {
            SectionLabel("Search engine")
            Engines.all.forEach { engine ->
                EngineCard(
                    engine = engine,
                    selected = engine.id == prefs.engine.id,
                    onSelect = { scope.launch { repository.setEngine(engine.id) } },
                )
            }

            SectionLabel("Behavior")
            SwitchRow(
                title = "Open links in your browser",
                supporting = "Tapping a result leaves Peek for your browser",
                checked = prefs.openLinksExternally,
                onChange = { scope.launch { repository.setOpenLinksExternally(it) } },
            )
            SwitchRow(
                title = "Search suggestions",
                supporting = "Live suggestions from the engine as you type",
                checked = prefs.showSuggestions,
                onChange = { scope.launch { repository.setShowSuggestions(it) } },
            )
            SwitchRow(
                title = "Remember searches",
                supporting = "Keeps a private recent-search list on this device",
                checked = prefs.rememberSearches,
                onChange = { scope.launch { repository.setRememberSearches(it) } },
            )
            SwitchRow(
                title = "Clear web data on exit",
                supporting = "Cookies never cross engines; wiped on switch and exit",
                checked = prefs.clearWebDataOnExit,
                onChange = { scope.launch { repository.setClearWebData(it) } },
            )
            if (prefs.recents.isNotEmpty()) {
                TextButton(onClick = { scope.launch { repository.clearRecents() } }) {
                    Icon(Icons.Outlined.Delete, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clear recent searches")
                }
            }

            SectionLabel("Region tools")
            SwitchRow(
                title = "Override search region",
                supporting = "One region for every engine — no VPN. Persists until turned off.",
                checked = prefs.region != null,
                onChange = { enabled ->
                    scope.launch {
                        repository.setRegion(if (enabled) Regions.all.first().id else null)
                    }
                },
            )
            AnimatedVisibility(visible = prefs.region != null) {
                Column {
                    Text(
                        text = "Region shown to engines",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Regions.all.forEach { region ->
                            FilterChip(
                                selected = prefs.region?.id == region.id,
                                onClick = { scope.launch { repository.setRegion(region.id) } },
                                label = { Text(region.label) },
                            )
                        }
                    }
                    Text(
                        text = "Applied through each engine's own region parameter " +
                            "(DuckDuckGo, Brave, Qwant, Google, Bing, SearXNG). " +
                            "Yandex follows the language only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                    )
                    SwitchRow(
                        title = "Reset region when I exit",
                        supporting = "Per-session mode — turns off when Peek closes",
                        checked = prefs.regionPerSession,
                        onChange = { scope.launch { repository.setRegionPerSession(it) } },
                    )
                }
            }

            SectionLabel("Appearance")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = prefs.themeMode == mode,
                        onClick = { scope.launch { repository.setThemeMode(mode) } },
                        shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                    ) {
                        Text(mode.label)
                    }
                }
            }

            Spacer(modifier = Modifier.padding(top = 24.dp))
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Peek", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.padding(top = 4.dp))
                    Text(
                        text = "Search privately, open outside. Results render from your chosen " +
                            "engine; every link opens in your own browser. $versionLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.padding(top = 8.dp))
                    Text(
                        text = "Open source — available on GitHub.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { LinkOpener.openExternal(context, REPO_URL) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("github.com/NielSync/peek")
                    }
                }
            }
        }
    }
}

private val ThemeMode.label: String
    get() = name.lowercase().replaceFirstChar { it.uppercase() }

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EngineCard(
    engine: SearchEngine,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Card(
        onClick = onSelect,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = engine.name.first().toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = engine.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = engine.privacyNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            RadioButton(selected = selected, onClick = null)
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    supporting: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
