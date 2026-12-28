package io.onefish.mifocus

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton

internal data class EditorState(
    val apps: List<Allowlist.Entry>? = null,
    val needsAppListPermission: Boolean = false,
    val saved: Set<String>? = null,
    val draft: Set<String>? = null,
    val catalogError: Boolean = false,
    val query: String = "",
    val apiVersion: Int? = null,
    val active: Boolean = false,
    val customDuration: Boolean = true,
    val phoneShortcut: Boolean = true,
) {
    val selected: Set<String> get() = draft ?: saved.orEmpty()
    val dirty: Boolean get() = draft != null
    val canSave: Boolean get() = apiVersion != null && !active && (dirty || saved == null)

    fun withSelection(packages: Set<String>) =
        copy(draft = packages.takeUnless { it == saved.orEmpty() })

    // LSPosed can connect after the first edit or return with a newer list.
    // Replay only additions and removals relative to the last snapshot.
    fun withRemoteList(packages: Set<String>?): EditorState {
        if (packages == saved) return this
        val updated = copy(saved = packages)
        val edits = draft ?: return updated
        val previous = saved.orEmpty()
        val added = edits - previous
        val removed = previous - edits
        return updated.withSelection((packages.orEmpty() - removed) + added)
    }
}

private enum class AppType(val label: String) {
    All("全部类型"),
    User("用户应用"),
    System("系统应用");

    fun includes(app: Allowlist.Entry): Boolean {
        if (this == All) return true
        return (this == System) == app.system
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AllowlistEditor(
    state: EditorState,
    selectedOnly: Boolean,
    onFilterChange: (Boolean) -> Unit,
    onToggle: (String) -> Unit,
    onImport: () -> Unit,
    onRequestCatalogAccess: () -> Unit,
    onAppPermissionSettings: () -> Unit,
    onCatalogVisibility: (Boolean) -> Unit,
    onRetryCatalog: () -> Unit,
    icons: AppIconLoader,
    modifier: Modifier = Modifier,
) {
    DisposableEffect(onCatalogVisibility) {
        onCatalogVisibility(true)
        onDispose { onCatalogVisibility(false) }
    }
    var appType by rememberSaveable { mutableStateOf(AppType.All) }
    var ascending by rememberSaveable { mutableStateOf(true) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val selected = state.selected
    val query = state.query.trim()
    // A search has its own viewport. Clearing it brings both browsing lists back.
    val (allList, selectedList) = key(appType, ascending) {
        val all = rememberLazyListState()
        val checked = rememberLazyListState()
        if (query.isEmpty()) all to checked else key(query) {
            rememberLazyListState() to rememberLazyListState()
        }
    }
    val apps = state.apps
    val matchingApps = remember(apps, query, appType, ascending) {
        val matches = when {
            appType == AppType.All && query.isEmpty() -> apps.orEmpty()
            else -> apps.orEmpty().filter {
                appType.includes(it) && (query.isEmpty() ||
                    it.name.contains(query, ignoreCase = true) || it.pkg.contains(query, ignoreCase = true))
            }
        }
        if (ascending) matches else matches.asReversed()
    }
    val available = remember(apps) { apps.orEmpty().mapTo(HashSet()) { it.pkg } }
    // Keep an unchecked new entry in place only while reviewing this selection.
    var retained by remember(selectedOnly, state.saved) { mutableStateOf(emptySet<String>()) }
    val toggle: (String) -> Unit = { pkg ->
        if (selectedOnly && pkg in selected && pkg !in state.saved.orEmpty()) retained = retained + pkg
        onToggle(pkg)
    }
    val listedPackages = remember(selected, state.saved, retained) {
        selected + state.saved.orEmpty() + retained
    }
    val unavailable = remember(available, listedPackages, query, appType, ascending) {
        if (appType == AppType.All) {
            val missing = listedPackages.filter { it !in available && it.contains(query, ignoreCase = true) }.sorted()
            if (ascending) missing else missing.asReversed()
        } else {
            emptyList()
        }
    }

    Column(modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (state.needsAppListPermission) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text("授权获取应用列表后，可查看完整的系统应用和组件。", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onRequestCatalogAccess) { Text("授权") }
                    TextButton(onClick = onAppPermissionSettings) { Text("应用权限设置") }
                }
            }
        }
        when {
            state.active -> Text(
                "本轮专注结束后可修改白名单。",
                modifier = Modifier.padding(horizontal = 20.dp),
                style = MaterialTheme.typography.bodySmall,
            )
            !BuildConfig.LSPOSED_REPO && state.apiVersion != null && state.saved == null -> TextButton(
                onClick = onImport,
                modifier = Modifier.padding(horizontal = 12.dp),
            ) { Text("导入旧版白名单") }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = !selectedOnly,
                onClick = { onFilterChange(false) },
                label = { Text("全部") },
            )
            FilterChip(
                selected = selectedOnly,
                onClick = { onFilterChange(true) },
                label = { Text("已选 " + selected.size) },
            )
            Spacer(Modifier.weight(1f))
            FilterChip(
                selected = appType != AppType.All || !ascending,
                onClick = { showFilters = true },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_filter_apps), contentDescription = null)
                },
                label = { Text("筛选") },
            )
        }
        Crossfade(
            targetState = selectedOnly,
            modifier = Modifier.fillMaxWidth().weight(1f),
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "白名单筛选",
        ) { showSelected ->
            val visibleApps = if (showSelected) {
                remember(matchingApps, listedPackages) { matchingApps.filter { it.pkg in listedPackages } }
            } else matchingApps
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when {
                    state.catalogError -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("无法读取应用列表")
                        TextButton(onClick = onRetryCatalog) { Text("重试") }
                    }
                    apps == null -> CircularProgressIndicator()
                    visibleApps.isEmpty() && unavailable.isEmpty() -> Text(
                        when {
                            query.isNotEmpty() || appType != AppType.All -> "没有匹配的应用"
                            showSelected -> "还没有选择白名单应用"
                            else -> "没有可选的应用"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> LazyColumn(
                        state = if (showSelected) selectedList else allList,
                        modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    ) {
                        items(visibleApps, key = { it.pkg }, contentType = { "app" }) { entry ->
                            val checked = entry.pkg in selected
                            AppRow(
                                entry.pkg, entry, checked,
                                !state.active && (checked || entry.availability == Allowlist.Availability.SELECTABLE),
                                toggle, icons,
                            )
                        }
                        items(unavailable, key = { it }, contentType = { "missing" }) { pkg ->
                            AppRow(pkg, null, pkg in selected, !state.active, toggle, icons)
                        }
                    }
                }
            }
        }
    }
    if (showFilters) {
        ModalBottomSheet(onDismissRequest = { showFilters = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("筛选与排序", style = MaterialTheme.typography.headlineSmall)
                Text("应用类型", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppType.entries.forEach { type ->
                        FilterChip(
                            selected = appType == type,
                            onClick = { appType = type },
                            label = { Text(type.label) },
                        )
                    }
                }
                Text("名称排序", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = ascending,
                        onClick = { ascending = true },
                        label = { Text("名称升序") },
                    )
                    FilterChip(
                        selected = !ascending,
                        onClick = { ascending = false },
                        label = { Text("名称降序") },
                    )
                }
                TextButton(
                    onClick = { showFilters = false },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text("完成")
                }
            }
        }
    }
}

@Composable
private fun AppRow(
    pkg: String,
    app: Allowlist.Entry?,
    checked: Boolean,
    enabled: Boolean,
    onToggle: (String) -> Unit,
    icons: AppIconLoader,
) {
    val colors = MaterialTheme.colorScheme
    val rowColor by animateColorAsState(
        targetValue = if (checked) colors.secondaryContainer.copy(alpha = 0.45f) else colors.surface,
        label = "allowlist selection",
    )
    Row(
        modifier = Modifier.fillMaxWidth()
            .drawBehind { drawRect(rowColor) }
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { onToggle(pkg) },
            )
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (app?.application == null) {
                Icon(
                    painterResource(R.drawable.ic_nav_apps),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                )
            } else {
                AppIcon(app, icons)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                app?.name ?: pkg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                when {
                    app == null -> "当前不可启动"
                    app.availability == Allowlist.Availability.APEX -> "APEX 系统模块 · $pkg"
                    app.availability == Allowlist.Availability.RESERVED -> "系统保留 · $pkg"
                    app.availability == Allowlist.Availability.NOT_INSTALLED -> "未为当前用户安装 · $pkg"
                    app.launch == null -> "系统组件 · $pkg"
                    else -> pkg
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}
