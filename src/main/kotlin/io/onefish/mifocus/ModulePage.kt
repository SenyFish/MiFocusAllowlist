package io.onefish.mifocus

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlin.math.PI
import kotlin.math.cos

private val HeroSize = 192.dp
private val EntranceMotion = spring<Float>(
    stiffness = Spring.StiffnessVeryLow,
    visibilityThreshold = 0.001f,
)

private enum class ModuleTab(val label: String, val icon: Int) {
    Home("首页", R.drawable.ic_nav_home),
    Allowlist("白名单", R.drawable.ic_nav_apps),
    Settings("设置", R.drawable.ic_nav_settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ModulePage(
    state: EditorState,
    theme: ThemeMode,
    playEntrance: Boolean,
    onQueryChange: (String) -> Unit,
    onToggle: (String) -> Unit,
    onImport: () -> Unit,
    onSave: () -> Unit,
    restarting: Boolean,
    onRestartFocus: () -> Unit,
    onOpenRepository: () -> Unit,
    onRequestCatalogAccess: () -> Unit,
    onAppPermissionSettings: () -> Unit,
    onCatalogVisibility: (Boolean) -> Unit,
    onRetryCatalog: () -> Unit,
    onOptionChange: (String, Boolean) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
) {
    var page by rememberSaveable { mutableStateOf(ModuleTab.Home) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var selectedOnly by rememberSaveable { mutableStateOf(false) }
    val allowlistState = rememberSaveableStateHolder()
    val focusManager = LocalFocusManager.current
    val layoutDirection = LocalLayoutDirection.current
    val hero = painterResource(R.drawable.focus_meditator)
    val icons = rememberAppIconLoader(46.dp)
    var opening by remember { mutableStateOf(playEntrance) }
    var interrupted by remember { mutableStateOf(false) }
    var homeHeroPosition by remember { mutableStateOf<Offset?>(null) }
    val entrance = remember { Animatable(if (playEntrance) 0f else 1f) }
    val showEntrance = opening && page == ModuleTab.Home
    if (showEntrance) {
        LaunchedEffect(Unit) {
            withFrameNanos { }
            entrance.animateTo(1f, EntranceMotion)
            opening = false
        }
    }

    fun closeSearch() {
        focusManager.clearFocus()
        searching = false
        onQueryChange("")
    }

    fun openTab(tab: ModuleTab) {
        if (tab != page && searching) closeSearch()
        if (tab == ModuleTab.Home) {
            interrupted = false
        } else if (opening) {
            interrupted = true
            opening = false
        }
        page = tab
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = page != ModuleTab.Home,
        onBackCompleted = {
            if (searching) closeSearch() else openTab(ModuleTab.Home)
        },
    )
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val useRail = maxWidth >= 600.dp
        val heroPixels = with(LocalDensity.current) { HeroSize.roundToPx().toFloat() }
        val centeredHero = Offset(
            (constraints.maxWidth - heroPixels) / 2f,
            (constraints.maxHeight - heroPixels) / 2f,
        )
        Scaffold(
            modifier = Modifier.graphicsLayer { alpha = if (showEntrance) entrance.value else 1f },
            topBar = {
                when (page) {
                    ModuleTab.Home -> TopAppBar(title = { PageTitle("首页") })
                    ModuleTab.Allowlist -> AllowlistBar(
                        state = state,
                        searching = searching,
                        onOpenSearch = { searching = true },
                        onCloseSearch = ::closeSearch,
                        onQueryChange = onQueryChange,
                        onSave = onSave,
                    )
                    ModuleTab.Settings -> TopAppBar(title = { PageTitle("专注设置") })
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        ModuleTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = page == tab,
                                onClick = { openTab(tab) },
                                icon = { PageIcon(tab.icon) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
            },
        ) { insets ->
            Row(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets).imePadding()) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        windowInsets = WindowInsets(0, 0, 0, 0),
                    ) {
                        ModuleTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = page == tab,
                                onClick = { openTab(tab) },
                                icon = { PageIcon(tab.icon) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
                AnimatedContent(
                    targetState = page,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                    transitionSpec = {
                        val ordinalDirection = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        val direction = if (layoutDirection == LayoutDirection.Ltr) ordinalDirection else -ordinalDirection
                        val enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) +
                            slideInHorizontally(initialOffsetX = { it * direction / 10 })
                        val exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                            slideOutHorizontally(targetOffsetX = { -it * direction / 10 })
                        enter togetherWith exit
                    },
                    label = "module tabs",
                ) { tab ->
                    val pageModifier = if (tab == ModuleTab.Allowlist) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier.widthIn(max = 680.dp).fillMaxSize().padding(horizontal = 20.dp)
                    }
                    Box(pageModifier) {
                        when (tab) {
                            ModuleTab.Home -> HomePage(
                                state = state,
                                hero = hero,
                                restarting = restarting,
                                animateHero = !opening && page == ModuleTab.Home,
                                onRestartFocus = onRestartFocus,
                                onOpenRepository = onOpenRepository,
                                onOpenAllowlist = { openTab(ModuleTab.Allowlist) },
                                modifier = when {
                                    showEntrance -> Modifier.onPlaced {
                                        homeHeroPosition = it.positionInRoot()
                                    }.graphicsLayer { alpha = 0f }
                                    interrupted -> Modifier.graphicsLayer { alpha = 0f }
                                    else -> Modifier
                                },
                            )
                            ModuleTab.Allowlist -> allowlistState.SaveableStateProvider(tab.name) {
                                AllowlistEditor(
                                    state = state,
                                    selectedOnly = selectedOnly,
                                    onFilterChange = { selectedOnly = it },
                                    onToggle = onToggle,
                                    onImport = onImport,
                                    onRequestCatalogAccess = onRequestCatalogAccess,
                                    onAppPermissionSettings = onAppPermissionSettings,
                                    onCatalogVisibility = onCatalogVisibility,
                                    onRetryCatalog = onRetryCatalog,
                                    icons = icons,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            ModuleTab.Settings -> OptionsPage(state, theme, onOptionChange, onThemeChange)
                        }
                    }
                }
            }
        }
        if (showEntrance) {
            Image(
                painter = hero,
                contentDescription = null,
                modifier = Modifier.align(Alignment.Center).size(HeroSize).testTag("launch-hero").graphicsLayer {
                    val fraction = entrance.value
                    val target = homeHeroPosition ?: centeredHero
                    translationX = (target.x - centeredHero.x) * fraction
                    translationY = (target.y - centeredHero.y) * fraction
                    scaleX = 0.70f + 0.30f * fraction
                    scaleY = scaleX
                },
            )
        }
    }
}

@Composable
private fun HomePage(
    state: EditorState,
    hero: Painter,
    restarting: Boolean,
    animateHero: Boolean,
    onRestartFocus: () -> Unit,
    onOpenRepository: () -> Unit,
    onOpenAllowlist: () -> Unit,
    modifier: Modifier,
) {
    var showAbout by rememberSaveable { mutableStateOf(false) }
    val summary = when {
        state.dirty -> "有未保存的更改"
        state.saved != null -> "已保存 " + state.saved.size + " 个应用"
        state.apiVersion != null -> "尚未保存白名单"
        else -> null
    }
    val breathModifier = if (animateHero) {
        val cycle = rememberInfiniteTransition(label = "首页人物呼吸")
        val phase by cycle.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(5600, easing = LinearEasing)),
            label = "呼吸周期",
        )
        Modifier.graphicsLayer {
            val breath = (0.5 - 0.5 * cos(2.0 * PI * phase)).toFloat()
            translationY = -4.dp.toPx() * breath
            scaleX = 1f + 0.018f * breath
            scaleY = scaleX
        }
    } else {
        Modifier
    }
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(top = 24.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(bottom = 6.dp),
        ) {
            Image(
                painter = hero,
                contentDescription = null,
                modifier = Modifier.size(HeroSize).then(modifier).then(breathModifier),
            )
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
        Button(
            onClick = onRestartFocus,
            enabled = !state.dirty && !restarting,
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
        ) {
            Text(
                if (restarting) "正在重新启动…" else "重新启动专注模式",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            val colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            Column {
                ListItem(
                    headlineContent = { Text("LSP 连接状态") },
                    supportingContent = {
                        val version = state.apiVersion
                        Text(
                            if (version == null) "未连接" else "已连接 · API $version",
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    },
                    leadingContent = {
                        Box(
                            Modifier.size(16.dp).background(
                                if (state.apiVersion == null) MaterialTheme.colorScheme.outline
                                else MaterialTheme.colorScheme.primary,
                                CircleShape,
                            ),
                        )
                    },
                    colors = colors,
                )
                ListItem(
                    modifier = Modifier.clickable(role = Role.Button, onClick = onOpenAllowlist),
                    headlineContent = { Text("白名单应用") },
                    supportingContent = summary?.let { { Text(it) } },
                    leadingContent = { PageIcon(R.drawable.ic_nav_apps) },
                    trailingContent = { PageIcon(R.drawable.ic_chevron_end) },
                    colors = colors,
                )
                ListItem(
                    modifier = Modifier.clickable(role = Role.Button) { showAbout = true },
                    headlineContent = { Text("关于") },
                    leadingContent = { PageIcon(R.drawable.ic_about) },
                    trailingContent = { PageIcon(R.drawable.ic_chevron_end) },
                    colors = colors,
                )
            }
        }

    }
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("关于破境") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("版本 " + BuildConfig.VERSION_NAME)
                    Column {
                        Text("仓库地址", style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = onOpenRepository) {
                            Text(RepositoryUrl)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("关闭") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AllowlistBar(
    state: EditorState,
    searching: Boolean,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSave: () -> Unit,
) {
    TopAppBar(
        navigationIcon = {
            if (searching) {
                IconButton(onClick = onCloseSearch) {
                    Icon(painterResource(R.drawable.ic_search_close), contentDescription = "关闭搜索")
                }
            }
        },
        title = {
            AnimatedContent(
                targetState = searching,
                transitionSpec = {
                    fadeIn(spring(stiffness = Spring.StiffnessMedium)) togetherWith
                        fadeOut(spring(stiffness = Spring.StiffnessMedium))
                },
                label = "allowlist search",
            ) { showSearch ->
                if (showSearch) {
                    val requester = remember { FocusRequester() }
                    val focusManager = LocalFocusManager.current
                    TextField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        placeholder = {
                            Text("搜索应用名或包名", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().focusRequester(requester),
                        shape = RoundedCornerShape(24.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    )
                    LaunchedEffect(requester) {
                        withFrameNanos { }
                        requester.requestFocus()
                    }
                } else {
                    PageTitle("白名单应用")
                }
            }
        },
        actions = {
            if (!searching) {
                IconButton(onClick = onOpenSearch) {
                    Icon(painterResource(R.drawable.ic_search), contentDescription = "搜索应用")
                }
            }
            TextButton(onClick = onSave, enabled = state.canSave) {
                Text("保存")
            }
        },
    )
}

@Composable
private fun PageIcon(resource: Int) {
    Icon(painter = painterResource(resource), contentDescription = null)
}

@Composable
private fun PageTitle(text: String) {
    Text(text, modifier = Modifier.semantics { heading() }, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun OptionsPage(
    state: EditorState,
    theme: ThemeMode,
    onOptionChange: (String, Boolean) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
) {
    val connected = state.apiVersion != null
    var chooseTheme by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 8.dp),
    ) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column {
                ListItem(
                    modifier = Modifier.clickable(role = Role.Button) { chooseTheme = true },
                    headlineContent = { Text("主题") },
                    supportingContent = { Text(theme.label) },
                    trailingContent = { PageIcon(R.drawable.ic_chevron_end) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
                OptionRow(
                    title = "扩展自定义时长",
                    description = "开启后可新增 1–180 分钟的时长，关闭时新增范围为 20–180 分钟。",
                    checked = state.customDuration,
                    enabled = connected,
                    onChange = { onOptionChange(Allowlist.CUSTOM_DURATION, it) },
                )
                OptionRow(
                    title = "倒计时电话图标",
                    description = "控制倒计时页左下角的普通拨号入口，下次进入倒计时页时生效。",
                    checked = state.phoneShortcut,
                    enabled = connected,
                    onChange = { onOptionChange(Allowlist.PHONE_SHORTCUT, it) },
                )
            }
        }
    }
    if (chooseTheme) {
        AlertDialog(
            onDismissRequest = { chooseTheme = false },
            title = { Text("选择主题") },
            text = {
                Column(Modifier.selectableGroup()) {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).selectable(
                                selected = mode == theme,
                                role = Role.RadioButton,
                                onClick = {
                                    chooseTheme = false
                                    if (mode != theme) onThemeChange(mode)
                                },
                            ),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(mode == theme, onClick = null)
                            Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { chooseTheme = false }) { Text("关闭") }
            },
        )
    }
}

@Composable
private fun OptionRow(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    ListItem(
        modifier = Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onChange,
        ),
        headlineContent = { Text(title) },
        supportingContent = { Text(description) },
        trailingContent = { Switch(checked, onCheckedChange = null, enabled = enabled) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}
