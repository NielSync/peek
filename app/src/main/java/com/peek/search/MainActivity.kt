package com.peek.search

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.peek.search.data.PrefsRepository
import com.peek.search.data.ThemeMode
import com.peek.search.ui.PeekApp
import com.peek.search.ui.theme.PeekTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /** Incremented whenever the widget (or an external intent) asks for keyboard-ready search. */
    private val focusTrigger = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        consumeAutoFocus(intent)
        val repository = PrefsRepository.get(this)
        setContent {
            val prefs by repository.prefs.collectAsState(initial = null)
            PeekTheme(themeMode = prefs?.themeMode ?: ThemeMode.SYSTEM) {
                prefs?.let { current ->
                    PeekApp(
                        prefs = current,
                        repository = repository,
                        focusTrigger = focusTrigger.intValue,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeAutoFocus(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            // Per-session region mode: revert the override to default on real exit
            // (best-effort, like the cookie wipe — process death skips it).
            val repo = PrefsRepository.get(this)
            CoroutineScope(Dispatchers.IO).launch {
                if (repo.prefs.first().regionPerSession) repo.setRegion(null)
            }
        }
    }

    private fun consumeAutoFocus(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_AUTO_FOCUS, false) == true) {
            focusTrigger.intValue++
            intent.putExtra(EXTRA_AUTO_FOCUS, false)
        }
    }

    companion object {
        const val EXTRA_AUTO_FOCUS = "com.peek.search.EXTRA_AUTO_FOCUS"
    }
}
