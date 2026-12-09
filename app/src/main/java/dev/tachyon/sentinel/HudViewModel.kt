package dev.tachyon.sentinel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.AppsRepository
import dev.tachyon.sentinel.data.Fx
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.SettingsStore
import dev.tachyon.sentinel.data.UsageStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class View { HOME, INDEX, SETTINGS, LAUNCH }
enum class QuickTab { CHRONO, VIEW, SLOTS, DOCK }

/** Where the user is: the screen plus whatever sheet sits on top of it. */
data class Nav(val view: View = View.HOME, val quick: QuickTab? = null, val menuKey: String? = null, val launching: AppEntry? = null, val toast: String? = null)

data class UiState(val settings: Settings = Settings(), val apps: List<AppEntry> = emptyList(), val uses: Map<String, Int> = emptyMap(), val nav: Nav = Nav())

class HudViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SettingsStore(app)
    private val usage = UsageStore(app)
    val repo = AppsRepository(app, store, viewModelScope)
    private val nav = MutableStateFlow(Nav())

    val ui: StateFlow<UiState> = combine(store.settings, repo.apps, usage.uses, nav, ::UiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, UiState())

    fun open(view: View) = nav.update { Nav(view = view) }
    fun openQuick(tab: QuickTab) = nav.update { it.copy(quick = tab) }
    fun openMenu(key: String) = nav.update { it.copy(menuKey = key) }
    fun toast(text: String?) = nav.update { it.copy(toast = text) }

    /** Back: closes the top sheet first, then returns to home. */
    fun close() = nav.update {
        when {
            it.menuKey != null -> it.copy(menuKey = null)
            it.quick != null -> it.copy(quick = null)
            else -> Nav()
        }
    }

    fun update(change: (Settings) -> Settings) { viewModelScope.launch { store.update(change) } }

    /** Starts the app right away; the launch FX (if on) covers the transition. */
    fun launch(key: String) {
        repo.launch(key)
        viewModelScope.launch { usage.bump(key) }
        val app = ui.value.apps.firstOrNull { it.key == key }
        nav.update { if (app != null && ui.value.settings.fx != Fx.OFF) Nav(view = View.LAUNCH, launching = app) else Nav() }
    }

    fun openInfo(key: String) = repo.openInfo(key)
    fun uninstall(key: String) = repo.uninstall(key)

    fun act(action: Action) = when (action) {
        Action.INDEX -> open(View.INDEX)
        Action.QUICK -> openQuick(QuickTab.CHRONO)
        Action.FULL -> open(View.SETTINGS)
        Action.SIGNALS -> toast("SIGNALS // AVAILABLE IN v0.2")
        Action.LOCK -> toast("LOCK // AVAILABLE IN v0.3")
        Action.NONE -> Unit
    }
}
