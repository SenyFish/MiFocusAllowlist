package io.onefish.mifocus

import android.app.Activity
import android.app.UiModeManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

internal val RepositoryUrl = if (BuildConfig.LSPOSED_REPO) {
    "https://github.com/Xposed-Modules-Repo/" + BuildConfig.APPLICATION_ID
} else {
    "https://github.com/SenyFish/MiFocusAllowlist"
}

class LauncherActivity : ComponentActivity() {
    private val module: ModuleApplication
        get() = application as ModuleApplication

    private var versionWarning by mutableStateOf<MiSettingsVersion?>(null)
    private var showCatalogRationale by mutableStateOf(false)
    private var catalogVisible = false
    private var catalogStale = true
    private var restarting by mutableStateOf(false)
    private var catalogLoad: Job? = null
    private val requestCatalogAccess = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        refreshAppCatalog()
        if (!it && state.needsAppListPermission && !shouldShowRequestPermissionRationale(APP_LIST_PERMISSION)) {
            feedback("可在应用权限设置中允许获取应用列表")
        }
    }
    private val hasHyperOsListPermission by lazy {
        try {
            packageManager.getPermissionInfo(APP_LIST_PERMISSION, 0).packageName == "com.lbe.security.miui"
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }
    private val serviceObserver = Runnable { refreshPreferences() }
    private val legacyImport = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
        ::handleLegacyImport,
    )

    private var state by mutableStateOf(EditorState())
    private var theme by mutableStateOf(ThemeMode.System)
    private val appearance by lazy { getSharedPreferences("appearance", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        theme = appearance.getString(THEME, null)?.let(ThemeMode::valueOf) ?: ThemeMode.System
        state = state.copy(
            query = savedInstanceState?.getString(QUERY).orEmpty(),
            draft = savedInstanceState?.getStringArrayList(DRAFT)?.toSet(),
            saved = savedInstanceState?.getStringArrayList(SAVED)?.toSet(),
        )

        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            val dark = if (theme == ThemeMode.System) systemDark else theme == ThemeMode.Dark
            SideEffect(dark) {
                val bars = WindowCompat.getInsetsController(window, window.decorView)
                bars.isAppearanceLightStatusBars = !dark
                bars.isAppearanceLightNavigationBars = !dark
            }
            ModuleTheme(dark) {
                ModulePage(
                    state = state,
                    theme = theme,
                    playEntrance = savedInstanceState == null,
                    onQueryChange = { state = state.copy(query = it) },
                    onToggle = ::toggle,
                    onImport = ::importLegacy,
                    onSave = ::save,
                    restarting = restarting,
                    onRestartFocus = ::restartFocus,
                    onOpenRepository = ::openRepository,
                    onRequestCatalogAccess = ::requestAppListPermission,
                    onCatalogVisibility = ::setCatalogVisible,
                    onRetryCatalog = {
                        catalogStale = true
                        refreshAppCatalog()
                    },
                    onAppPermissionSettings = ::openAppPermissionSettings,
                    onOptionChange = ::saveOption,
                    onThemeChange = ::saveTheme,
                )
                val version = versionWarning
                if (version != null) {
                    AlertDialog(
                        onDismissRequest = ::dismissVersionWarning,
                        title = { Text("小米设置版本未经验证") },
                        text = {
                            Column(
                                modifier = Modifier.verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text("白名单、自定义时长等功能可能失效。")
                                Text("当前版本\n$version")
                                Text("已验证版本\n${MiSettingsVersion.VERIFIED}")
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = ::dismissVersionWarning) { Text("继续使用") }
                        },
                    )
                } else if (showCatalogRationale) {
                    AlertDialog(
                        onDismissRequest = { showCatalogRationale = false },
                        title = { Text("获取应用列表") },
                        text = { Text("允许后，白名单可显示系统应用和组件。") },
                        confirmButton = {
                            TextButton(onClick = {
                                showCatalogRationale = false
                                requestCatalogAccess.launch(APP_LIST_PERMISSION)
                            }) { Text("继续") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showCatalogRationale = false }) { Text("取消") }
                        },
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        module.observe(serviceObserver)
    }

    override fun onResume() {
        super.onResume()
        refreshAvailability()
        refreshAppCatalog()
    }

    override fun onPostResume() {
        super.onPostResume()
        versionWarning = pendingVersionWarning()
        if (versionWarning == null) promptForCatalogAccessOnce()
    }

    private fun pendingVersionWarning(): MiSettingsVersion? {
        val version = try {
            MiSettingsVersion.installed(packageManager)
        } catch (_: PackageManager.NameNotFoundException) {
            Log.w(TAG, "未找到小米设置，无法核对版本")
            return null
        } catch (error: SecurityException) {
            Log.w(TAG, "小米设置版本读取被拒绝", error)
            return null
        }
        return version.takeUnless {
            it == MiSettingsVersion.VERIFIED || it.key() == appearance.getString(ACKNOWLEDGED_VERSION, null)
        }
    }

    private fun dismissVersionWarning() {
        val version = versionWarning ?: return
        appearance.edit { putString(ACKNOWLEDGED_VERSION, version.key()) }
        versionWarning = null
        promptForCatalogAccessOnce()
    }

    private fun promptForCatalogAccessOnce() {
        if (appearance.getBoolean(CATALOG_PERMISSION_PROMPTED, false)) return
        appearance.edit { putBoolean(CATALOG_PERMISSION_PROMPTED, true) }
        if (state.needsAppListPermission) requestAppListPermission()
    }

    override fun onStop() {
        catalogStale = true
        module.removeObserver(serviceObserver)
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        state.draft?.let { draft ->
            outState.putStringArrayList(DRAFT, ArrayList(draft))
            state.saved?.let { outState.putStringArrayList(SAVED, ArrayList(it)) }
        }
        outState.putString(QUERY, state.query)
        super.onSaveInstanceState(outState)
    }

    private fun needsCatalogAccess() = hasHyperOsListPermission &&
        checkSelfPermission(APP_LIST_PERMISSION) != PackageManager.PERMISSION_GRANTED

    private fun requestAppListPermission() {
        when {
            !needsCatalogAccess() -> refreshAppCatalog()
            shouldShowRequestPermissionRationale(APP_LIST_PERMISSION) -> showCatalogRationale = true
            else -> requestCatalogAccess.launch(APP_LIST_PERMISSION)
        }
    }

    private fun setCatalogVisible(visible: Boolean) {
        catalogVisible = visible
        if (visible) refreshAppCatalog()
    }

    private fun refreshAppCatalog() {
        val needsAccess = needsCatalogAccess()
        if (needsAccess != state.needsAppListPermission) {
            catalogLoad?.cancel()
            catalogStale = true
            state = state.copy(needsAppListPermission = needsAccess, apps = null, catalogError = false)
        }
        // Permission results can be followed immediately by onResume.
        if (!catalogVisible || !catalogStale) return
        catalogStale = false
        catalogLoad?.cancel()
        if (state.catalogError) state = state.copy(catalogError = false)
        catalogLoad = lifecycleScope.launch {
            val apps = try {
                withContext(Dispatchers.IO) {
                    if (needsAccess) Allowlist.launchable(applicationContext, null)
                    else Allowlist.selectable(applicationContext)
                }
            } catch (error: SecurityException) {
                Log.e(TAG, "应用目录读取被拒绝", error)
                state = state.copy(apps = null, catalogError = true, needsAppListPermission = needsCatalogAccess())
                return@launch
            }
            val system = apps.count { it.system }
            val apex = apps.count { it.availability == Allowlist.Availability.APEX }
            Log.i(TAG, "应用目录：总计 " + apps.size + "，系统条目 $system，APEX $apex，需要授权 $needsAccess")
            state = state.copy(apps = apps)
        }
    }

    private fun openAppPermissionSettings() {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }

    private fun refreshPreferences() {
        val preferences = module.preferences()
        if (preferences != null) {
            val saved = if (preferences.contains(Allowlist.PACKAGES)) Allowlist.read(preferences) else null
            state = state.withRemoteList(saved).copy(
                customDuration = preferences.getBoolean(Allowlist.CUSTOM_DURATION, true),
                phoneShortcut = preferences.getBoolean(Allowlist.PHONE_SHORTCUT, true),
            )
        }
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
        state = state.withSelection(selected)
    }

    private fun save() {
        val preferences = module.preferences()
        if (preferences == null || Allowlist.isActive(this)) {
            refreshAvailability()
            return
        }

        try {
            val latest = if (preferences.contains(Allowlist.PACKAGES)) Allowlist.read(preferences) else null
            state = state.withRemoteList(latest)
            val selected = state.selected
            val saved = preferences.edit()
                .putStringSet(Allowlist.PACKAGES, HashSet(selected))
                .commit()
            if (saved) {
                state = state.copy(saved = selected, draft = null)
                refreshAvailability()
                feedback("已保存 " + selected.size + " 个应用")
                return
            }
        } catch (error: RuntimeException) {
            Log.w(TAG, "保存白名单失败", error)
        }
        feedback("白名单保存失败，请确认 LSPosed 已连接后重试。")
    }

    private fun saveTheme(mode: ThemeMode) {
        appearance.edit { putString(THEME, mode.name) }
        theme = mode
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(UiModeManager::class.java).setApplicationNightMode(mode.platformMode)
        }
    }

    private fun saveOption(key: String, enabled: Boolean) {
        val preferences = module.preferences()
        if (preferences == null) {
            refreshAvailability()
            feedback("无法保存，LSPosed 未连接。")
            return
        }
        try {
            if (preferences.edit().putBoolean(key, enabled).commit()) {
                refreshPreferences()
                return
            }
        } catch (error: RuntimeException) {
            Log.w(TAG, "保存专注设置失败", error)
        }
        feedback("专注设置保存失败。")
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

        state = state.withSelection(packages.toSet())
        refreshAvailability()
        feedback("已载入旧版白名单，保存后生效。")
    }

    private fun restartFocus() {
        if (restarting) return
        restarting = true
        lifecycleScope.launch {
            try {
                when (withContext(Dispatchers.IO) { stopFocusWithRoot() }) {
                    RootStop.Stopped -> openFocusSettings()
                    RootStop.NoPermission -> feedback("请在 Root 管理器中授权「破境」")
                    RootStop.Failed -> feedback("重启专注模式失败，请查看日志")
                }
            } finally {
                restarting = false
            }
        }
    }

    private fun stopFocusWithRoot(): RootStop {
        val command = "test \"\$(id -u)\" = 0 || exit 126; " +
            "printf '%s\\n' '$ROOT_GRANTED'; exec /system/bin/am force-stop --user current " + Allowlist.TARGET
        val process = try {
            ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
        } catch (error: IOException) {
            Log.w(TAG, "无法启动 su", error)
            return RootStop.NoPermission
        }
        try {
            val output = process.inputStream.bufferedReader().use { it.readText() }
            val code = process.waitFor()
            if (output.lineSequence().none { it == ROOT_GRANTED }) {
                Log.w(TAG, "Root 授权失败（退出码 $code）：$output")
                return RootStop.NoPermission
            }
            if (code != 0) {
                Log.w(TAG, "停止小米专注模式失败（退出码 $code）：$output")
                return RootStop.Failed
            }
            return RootStop.Stopped
        } catch (error: IOException) {
            Log.w(TAG, "无法读取小米专注模式重启结果", error)
            return RootStop.Failed
        } finally {
            process.destroy()
        }
    }

    private fun openFocusSettings() {
        try {
            startActivity(focusSettingsIntent())
            feedback("已重新打开专注模式")
        } catch (_: ActivityNotFoundException) {
            feedback("无法打开小米专注模式入口")
        } catch (_: SecurityException) {
            feedback("无法打开小米专注模式入口")
        }
    }

    private fun openRepository() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RepositoryUrl)))
        } catch (_: ActivityNotFoundException) {
            feedback("手机上没有可以打开仓库地址的浏览器。")
        }
    }

    private fun focusSettingsIntent() =
        Intent().setClassName(Allowlist.TARGET, Allowlist.FOCUS_SETTINGS)

    private fun feedback(message: String) {
        Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
    }

    private enum class RootStop { Stopped, NoPermission, Failed }

    private companion object {
        const val ROOT_GRANTED = "FOCUS_RESTART_ROOT_GRANTED"
        const val TAG = "MiFocusAllowlist"
        const val APP_LIST_PERMISSION = "com.android.permission.GET_INSTALLED_APPS"
        const val ACKNOWLEDGED_VERSION = "acknowledged_misettings_version"
        const val CATALOG_PERMISSION_PROMPTED = "catalog_permission_prompted"
        const val DRAFT = "draft"
        const val SAVED = "saved"
        const val QUERY = "query"
        const val THEME = "theme"
    }
}
