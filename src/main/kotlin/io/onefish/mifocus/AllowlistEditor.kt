package io.onefish.mifocus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

internal data class EditorState(
    val apps: List<Allowlist.Entry> = emptyList(),
    val selected: Set<String> = emptySet(),
    val query: String = "",
    val apiVersion: Int? = null,
    val active: Boolean = false,
    val configured: Boolean = false,
    val dirty: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AllowlistEditor(
    state: EditorState,
    snackbar: SnackbarHostState,
    onQueryChange: (String) -> Unit,
    onToggle: (String) -> Unit,
    onImport: () -> Unit,
    onSave: () -> Unit,
    onOpenFocus: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val apps = remember(state.apps, state.query) {
        val query = state.query.trim()
        state.apps.filter { it.name.contains(query, ignoreCase = true) || it.pkg.contains(query) }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { EditorActions(state, onSave, onOpenFocus) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
            ) {
                EditorStatus(state, onImport)
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                    label = { Text("搜索应用名或包名") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    trailingIcon = if (state.query.isNotEmpty()) {
                        { TextButton(onClick = { onQueryChange("") }) { Text("清除") } }
                    } else {
                        null
                    },
                )

                if (apps.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("没有匹配的应用", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                        items(apps, key = { it.pkg }) { app ->
                            val checked = app.pkg in state.selected
                            ListItem(
                                headlineContent = { Text(app.name) },
                                supportingContent = {
                                    Text(app.pkg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                trailingContent = {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = null,
                                        enabled = !state.active,
                                    )
                                },
                                modifier = Modifier.toggleable(
                                    value = checked,
                                    enabled = !state.active,
                                    role = Role.Checkbox,
                                    onValueChange = { onToggle(app.pkg) },
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorStatus(state: EditorState, onImport: () -> Unit) {
    val status = when {
        state.active -> "本轮专注结束后可修改白名单。"
        state.apiVersion != null -> "已连接 LSPosed · API " + state.apiVersion
        else -> "等待 LSPosed 连接。请启用模块并勾选「小米设置」。"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            text = status,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(14.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    if (state.apiVersion != null && !state.configured && !state.active) {
        TextButton(onClick = onImport, enabled = !state.dirty) {
            Text("导入旧版白名单")
        }
    }
}

@Composable
private fun EditorActions(state: EditorState, onSave: () -> Unit, onOpenFocus: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
        Box(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()
                    .padding(horizontal = 20.dp).padding(top = 6.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                HorizontalDivider()
                val count = state.selected.size
                val suffix = if (state.dirty) " · 未保存" else ""
                Text(
                    text = "已选 $count 个应用" + suffix,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Button(
                    onClick = onSave,
                    enabled = state.apiVersion != null && !state.active && (state.dirty || !state.configured),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("保存白名单")
                }
                OutlinedButton(
                    onClick = onOpenFocus,
                    enabled = !state.dirty,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("打开小米专注模式")
                }
            }
        }
    }
}
