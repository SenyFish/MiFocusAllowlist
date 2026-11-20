package io.onefish.mifocus

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class LauncherActivity : ComponentActivity() {
    private val module: ModuleApplication
        get() = application as ModuleApplication

    private val snackbar = SnackbarHostState()
    private val serviceObserver = Runnable { refreshPreferences() }
    private val legacyImport = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
        ::handleLegacyImport,
    )

    private var state by mutableStateOf(EditorState())
    private var installed = emptySet<String>()
    private var loadedPreferences: SharedPreferences? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val draft = savedInstanceState?.getStringArrayList(DRAFT)
        state = state.copy(
            query = savedInstanceState?.getString(QUERY).orEmpty(),
            selected = draft?.toSet().orEmpty(),
            dirty = draft != null,
        )

        enableEdgeToEdge()
        setContent {
            ModuleTheme {
                AllowlistEditor(
                    state = state,
                    snackbar = snackbar,
                    onQueryChange = { state = state.copy(query = it) },
                    onToggle = ::toggle,
                    onImport = ::importLegacy,
                    onSave = ::save,
                    onOpenFocus = ::openFocus,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val apps = Allowlist.launchable(this, null)
        installed = apps.mapTo(HashSet()) { it.pkg }
        state = state.copy(apps = apps)
        module.observe(serviceObserver)
    }

    override fun onResume() {
        super.onResume()
        refreshAvailability()
    }

    override fun onStop() {
        module.removeObserver(serviceObserver)
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (state.dirty) {
            outState.putStringArrayList(DRAFT, ArrayList(state.selected))
        }
        outState.putString(QUERY, state.query)
        super.onSaveInstanceState(outState)
    }

    private fun refreshPreferences() {
        val preferences = module.preferences()
        if (preferences !== loadedPreferences) {
            loadedPreferences = preferences
            if (preferences != null) {
                state = state.copy(
                    configured = preferences.contains(Allowlist.PACKAGES),
                    selected = if (state.dirty) state.selected else Allowlist.read(preferences),
                )
            }
        }

        state = state.copy(selected = state.selected.intersect(installed))
        refreshAvailability()
    }

    private fun refreshAvailability() {
        state = state.copy(
            active = Allowlist.isActive(this),
            apiVersion = module.apiVersion().takeIf { module.preferences() != null },
        )
    }

    private fun toggle(pkg: String) {
        if (Allowlist.isActive(this)) {
            refreshAvailability()
            return
        }

        val selected = if (pkg in state.selected) state.selected - pkg else state.selected + pkg
        state = state.copy(selected = selected, dirty = true)
    }

    private fun save() {
        val preferences = module.preferences()
        if (preferences == null || Allowlist.isActive(this)) {
            refreshAvailability()
            return
        }

        try {
            val saved = preferences.edit()
                .putStringSet(Allowlist.PACKAGES, HashSet(state.selected))
                .commit()
            if (saved) {
                val count = state.selected.size
                state = state.copy(configured = true, dirty = false)
                refreshAvailability()
                feedback("已保存 $count 个应用")
                return
            }
        } catch (error: RuntimeException) {
            Log.w(TAG, "保存白名单失败", error)
        }
        feedback("白名单保存失败，请确认 LSPosed 已连接后重试。")
    }

    private fun importLegacy() {
        if (Allowlist.isActive(this)) {
            refreshAvailability()
            return
        }

        try {
            legacyImport.launch(focusSettingsIntent().setAction(Allowlist.IMPORT_LEGACY))
        } catch (_: ActivityNotFoundException) {
            feedback("这台设备无法读取旧版白名单。")
        } catch (_: SecurityException) {
            feedback("这台设备无法读取旧版白名单。")
        }
    }

    private fun handleLegacyImport(result: ActivityResult) {
        val response = result.data
        if (result.resultCode != Activity.RESULT_OK || response == null) {
            feedback("未读取到旧版白名单，请确认模块已启用并重启手机。")
            return
        }

        val packages = response.getStringArrayListExtra(Allowlist.PACKAGES)
        if (packages.isNullOrEmpty()) {
            feedback("没有已保存的旧版白名单。")
            return
        }

        val selected = packages.intersect(installed)
        state = state.copy(selected = selected, dirty = selected.isNotEmpty())
        refreshAvailability()
        feedback(
            if (selected.isNotEmpty()) "已载入旧版白名单，保存后生效。"
            else "旧版白名单中的应用当前不可选。",
        )
    }

    private fun openFocus() {
        try {
            startActivity(focusSettingsIntent())
        } catch (_: ActivityNotFoundException) {
            feedback("这台设备无法打开小米专注模式入口。")
        } catch (_: SecurityException) {
            feedback("这台设备无法打开小米专注模式入口。")
        }
    }

    private fun focusSettingsIntent() =
        Intent().setClassName(Allowlist.TARGET, Allowlist.FOCUS_SETTINGS)

    private fun feedback(message: String) {
        snackbar.currentSnackbarData?.dismiss()
        lifecycleScope.launch {
            snackbar.showSnackbar(message)
        }
    }

    private companion object {
        const val TAG = "MiFocusAllowlist"
        const val DRAFT = "draft"
        const val QUERY = "query"
    }
}
