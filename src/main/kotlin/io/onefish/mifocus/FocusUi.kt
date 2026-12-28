package io.onefish.mifocus

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import android.os.UserManager
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.View
import android.view.ViewGroup
import android.widget.RelativeLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.function.Supplier
import kotlin.math.roundToInt

object FocusUi {
    private const val TITLE = "白名单应用"
    private const val TAG = "MiFocusAllowlist"
    private const val GRID_TAG = "io.onefish.mifocus.grid"
    private const val PAGE_COLUMNS = 3
    private const val PAGE_ROWS = 2

    private val labelShadow = Shadow(color = Color(0xCC000000), blurRadius = 6f)

    private val shortcutColors = darkColorScheme(
        onSurface = Color.White,
        onSurfaceVariant = Color(0xFFE9E9E9),
    )

    @JvmStatic
    fun attach(
        activity: Activity,
        summary: View,
        camera: View,
        emergencyPhone: View,
        phoneShortcut: Boolean,
        selected: Supplier<Set<String>>,
    ) {
        val row = camera.parent as RelativeLayout
        val root = row.parent as RelativeLayout
        if (root.findViewWithTag<View>(GRID_TAG) != null) return

        val resourcesContext = activity.createPackageContext(Allowlist.MODULE, 0)
        // Compose uses the activity's window and callbacks with the module's resource IDs.
        val moduleContext = object : ContextThemeWrapper(activity, resourcesContext.theme) {
            override fun getResources(): Resources = resourcesContext.resources
        }
        val controls = CountdownShortcuts(activity, selected)
        if (phoneShortcut && emergencyPhone.visibility == View.VISIBLE) {
            val cameraParams = camera.layoutParams as RelativeLayout.LayoutParams
            val phone = FocusComposeHost(moduleContext) {
                MaterialTheme(colorScheme = shortcutColors) {
                    IconButton(onClick = controls::dial, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            painter = painterResource(R.drawable.ic_focus_phone),
                            contentDescription = "电话",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }.apply { tag = "io.onefish.mifocus.phone" }
            val phonePlacement = RelativeLayout.LayoutParams(cameraParams.width, cameraParams.height).apply {
                addRule(RelativeLayout.ALIGN_PARENT_START)
                addRule(RelativeLayout.CENTER_VERTICAL)
                marginStart = cameraParams.marginEnd
            }
            row.addView(phone, phonePlacement)
        }

        val entries = controls.currentEntries()
        val grid = FocusComposeHost(moduleContext) {
            MaterialTheme(colorScheme = shortcutColors) {
                CountdownGrid(entries, controls.message, controls::open)
            }
        }.apply {
            tag = GRID_TAG
        }

        if (row.id == View.NO_ID) row.id = View.generateViewId()
        val density = activity.resources.displayMetrics.density
        val placement = RelativeLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            addRule(RelativeLayout.BELOW, summary.id)
            addRule(RelativeLayout.ABOVE, row.id)
            marginStart = (16 * density).roundToInt()
            marginEnd = marginStart
            topMargin = (8 * density).roundToInt()
            bottomMargin = (16 * density).roundToInt()
        }
        root.addView(grid, placement)
    }

    private class CountdownShortcuts(
        private val activity: Activity,
        private val selected: Supplier<Set<String>>,
    ) {
        var message by mutableStateOf<String?>(null)
            private set

        fun currentEntries(): List<Allowlist.Entry> {
            try {
                if (!Allowlist.isActive(activity)) {
                    message = "本轮专注已结束"
                    return emptyList()
                }

                val packages = selected.get()
                val entries = Allowlist.launchable(activity, packages)
                if (packages.isNotEmpty() && entries.isEmpty()) {
                    message = "白名单中的应用当前不可启动。"
                }
                return entries
            } catch (error: RuntimeException) {
                Log.w(TAG, "无法读取白名单应用", error)
                message = "无法读取白名单应用。"
                return emptyList()
            }
        }

        fun open(entry: Allowlist.Entry) = afterUnlock {
            if (Allowlist.isActive(activity) && entry.pkg in selected.get()) {
                launch(Intent(entry.launch), "无法打开该应用。")
            } else {
                message = "当前无法打开此白名单应用。"
            }
        }

        fun dial() = afterUnlock {
            val dialer = Allowlist.defaultDialer(activity)
            if (dialer == null) {
                message = "设备未设置默认电话应用。"
            } else {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:")).setPackage(dialer)
                launch(intent, "无法打开默认电话应用。")
            }
        }

        private fun afterUnlock(action: () -> Unit) {
            val open = {
                if (!activity.isFinishing && !activity.isDestroyed) {
                    val users = activity.getSystemService(UserManager::class.java)
                    if (users?.isUserUnlocked == false) {
                        message = "请先解锁屏幕再打开应用。"
                    } else {
                        action()
                    }
                }
            }
            val keyguard = activity.getSystemService(KeyguardManager::class.java)
            if (keyguard != null && keyguard.isKeyguardLocked) {
                keyguard.requestDismissKeyguard(activity, object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() = open()

                    override fun onDismissError() {
                        message = "请先解锁屏幕再打开应用。"
                    }
                })
            } else {
                open()
            }
        }

        private fun launch(intent: Intent, errorMessage: String) {
            try {
                activity.startActivity(intent)
                message = null
            } catch (error: RuntimeException) {
                Log.w(TAG, errorMessage, error)
                message = errorMessage
            }
        }
    }

    @Composable
    private fun CountdownGrid(
        entries: List<Allowlist.Entry>,
        message: String?,
        onOpen: (Allowlist.Entry) -> Unit,
    ) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().heightIn(max = 360.dp)
                .semantics { paneTitle = TITLE },
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            if (message != null) {
                item(key = "message", contentType = "message") {
                    Text(
                        text = message,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodyMedium.copy(shadow = labelShadow),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            if (entries.isNotEmpty()) {
                item(key = "shortcuts", contentType = "shortcuts") {
                    AppPages(entries, onOpen)
                }
            }
        }
    }

    @Composable
    private fun AppPages(entries: List<Allowlist.Entry>, onOpen: (Allowlist.Entry) -> Unit) {
        val pages = remember(entries) { entries.chunked(PAGE_COLUMNS).chunked(PAGE_ROWS) }
        val pager = rememberPagerState { pages.size }
        val icons = rememberAppIconLoader(56.dp)

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxWidth(),
                pageSpacing = 12.dp,
                verticalAlignment = Alignment.Top,
            ) { page ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    for (row in pages[page]) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (entry in row) {
                                key(entry.pkg) {
                                    AppShortcut(entry, Modifier.weight(1f), icons, onOpen)
                                }
                            }
                            repeat(PAGE_COLUMNS - row.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (pages.size > 1) {
                Text(
                    text = "第 " + (pager.currentPage + 1) + " / " + pages.size + " 页",
                    modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.labelSmall.copy(shadow = labelShadow),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    @Composable
    private fun AppShortcut(
        entry: Allowlist.Entry,
        modifier: Modifier,
        icons: AppIconLoader,
        onOpen: (Allowlist.Entry) -> Unit,
    ) {
        Surface(
            modifier = modifier,
            onClick = { onOpen(entry) },
            shape = MaterialTheme.shapes.medium,
            color = Color.Transparent,
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AppIcon(entry, icons)
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.labelMedium.copy(shadow = labelShadow),
                    color = Color.White,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
