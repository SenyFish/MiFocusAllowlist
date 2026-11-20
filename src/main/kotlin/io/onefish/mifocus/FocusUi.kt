package io.onefish.mifocus

import android.app.Activity
import android.app.KeyguardManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.os.UserManager
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.View
import android.view.ViewGroup
import android.widget.RelativeLayout
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.function.Supplier
import kotlin.math.roundToInt

object FocusUi {
    private const val TITLE = "白名单应用"
    private const val TAG = "MiFocusAllowlist"
    private const val BUTTON_TAG = "io.onefish.mifocus.entry"

    private val panelColors = darkColorScheme(
        primary = Color(0xFF9FD4C8),
        surface = Color(0xFF172022),
        onSurface = Color(0xFFE2E9E8),
        surfaceContainerHigh = Color(0xFF222D2F),
        onSurfaceVariant = Color(0xFFBFCDCB),
    )

    @JvmStatic
    fun addButton(activity: Activity, camera: View?, selected: Supplier<Set<String>>) {
        val row = camera?.parent as? RelativeLayout ?: return
        val root = row.parent as? RelativeLayout ?: return
        if (row.findViewWithTag<View>(BUTTON_TAG) != null) return
        val cameraParams = camera.layoutParams as? RelativeLayout.LayoutParams ?: return

        val controls = CountdownControls(activity, root, row, selected)
        val button = FocusComposeHost(controls.moduleContext) {
            MaterialTheme(colorScheme = panelColors) {
                IconButton(onClick = controls::toggle, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        painter = painterResource(R.drawable.ic_allowlist),
                        contentDescription = TITLE,
                        tint = Color.White,
                    )
                }
            }
        }.apply {
            tag = BUTTON_TAG
        }
        val placement = RelativeLayout.LayoutParams(cameraParams.width, cameraParams.height).apply {
            addRule(RelativeLayout.ALIGN_PARENT_START)
            addRule(RelativeLayout.CENTER_VERTICAL)
            marginStart = cameraParams.marginEnd
        }
        row.addView(button, placement)
    }

    private class CountdownControls(
        private val activity: Activity,
        private val root: RelativeLayout,
        private val row: View,
        private val selected: Supplier<Set<String>>,
    ) {
        val moduleContext: Context =
            activity.createPackageContext(Allowlist.MODULE, 0).let { resourcesContext ->
                // Compose uses the activity's window and callbacks with the module's resource IDs.
                object : ContextThemeWrapper(activity, resourcesContext.theme) {
                    override fun getResources(): Resources = resourcesContext.resources
                }
            }
        private var panel: View? = null
        private var message by mutableStateOf<String?>(null)

        fun toggle() {
            if (panel != null) {
                close()
                return
            }

            message = null
            val entries = currentEntries()
            val density = activity.resources.displayMetrics.density
            val listHeight = (row.top / density - 110f).coerceIn(56f, 280f).dp
            val panelView = FocusComposeHost(moduleContext) {
                MaterialTheme(colorScheme = panelColors) {
                    CountdownPanel(entries, message, listHeight, ::close, ::open)
                }
            }

            if (row.id == View.NO_ID) row.id = View.generateViewId()
            val margin = maxOf((16 * density).roundToInt(), (root.width - (480 * density).roundToInt()) / 2)
            val placement = RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                addRule(RelativeLayout.ABOVE, row.id)
                marginStart = margin
                marginEnd = margin
                bottomMargin = (12 * density).roundToInt()
            }
            panel = panelView
            root.addView(panelView, placement)
        }

        private fun currentEntries(): List<Allowlist.Entry> {
            try {
                if (!Allowlist.isActive(activity)) {
                    message = "本轮专注已结束"
                    return emptyList()
                }

                val entries = Allowlist.launchable(activity, selected.get())
                if (entries.isEmpty()) {
                    message = "没有可打开的白名单应用。计时结束后可在模块首页设置。"
                }
                return entries
            } catch (error: RuntimeException) {
                Log.w(TAG, "无法读取白名单应用", error)
                message = "暂时无法读取白名单应用，请关闭后重试。"
                return emptyList()
            }
        }

        private fun close() {
            val current = panel ?: return
            panel = null
            root.removeView(current)
        }

        private fun open(entry: Allowlist.Entry) {
            val current = panel ?: return
            val keyguard = activity.getSystemService(KeyguardManager::class.java)
            if (keyguard != null && keyguard.isKeyguardLocked) {
                keyguard.requestDismissKeyguard(activity, object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                        launch(entry, current)
                    }

                    override fun onDismissError() {
                        if (panel === current) message = "请先解锁屏幕再打开应用。"
                    }
                })
                return
            }
            launch(entry, current)
        }

        private fun launch(entry: Allowlist.Entry, current: View) {
            if (activity.isFinishing || activity.isDestroyed || panel !== current) return

            val users = activity.getSystemService(UserManager::class.java)
            if (users?.isUserUnlocked == false) {
                message = "请先解锁屏幕再打开应用。"
                return
            }

            try {
                if (!Allowlist.isActive(activity) || entry.pkg !in selected.get()) {
                    message = "当前无法打开此白名单应用。"
                    return
                }
                activity.startActivity(Intent(entry.launch))
                close()
            } catch (_: ActivityNotFoundException) {
                message = "无法打开该应用。"
            } catch (_: SecurityException) {
                message = "无法打开该应用。"
            } catch (error: RuntimeException) {
                Log.w(TAG, "启动白名单应用失败", error)
                message = "暂时无法打开该应用，请重试。"
            }
        }
    }

    @Composable
    private fun CountdownPanel(
        entries: List<Allowlist.Entry>,
        message: String?,
        listHeight: Dp,
        onClose: () -> Unit,
        onOpen: (Allowlist.Entry) -> Unit,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().semantics { paneTitle = TITLE },
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.large,
        ) {
            Column(Modifier.padding(top = 4.dp, bottom = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = TITLE,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    TextButton(onClick = onClose) { Text("关闭") }
                }
                if (message != null) {
                    Text(
                        text = message,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (entries.isNotEmpty()) {
                    LazyColumn(Modifier.heightIn(max = listHeight)) {
                        items(entries, key = { it.pkg }) { entry ->
                            ListItem(
                                headlineContent = {
                                    Text(entry.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { onOpen(entry) },
                            )
                        }
                    }
                }
            }
        }
    }
}
