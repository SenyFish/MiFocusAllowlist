package io.onefish.mifocus

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.content.pm.ResolveInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.assertEquals
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLog
import org.robolectric.shadows.ShadowToast
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditorRegressionTest {
    @get:Rule val ui = createEmptyComposeRule()

    private val app get() = RuntimeEnvironment.getApplication() as ModuleApplication
    private val prefs get() = app.getSharedPreferences("remote", Context.MODE_PRIVATE)
    private fun label(index: Int) = "Demo " + index.toString().padStart(2, '0')
    private fun pkg(index: Int) = "test.editor.p" + index.toString().padStart(2, '0')
    private fun row(index: Int) = ui.onNodeWithText(label(index))

    @Suppress("DEPRECATION")
    private fun install(count: Int, start: Int = 0) {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        for (index in start until start + count) {
            shadowOf(app.packageManager).addResolveInfoForIntent(launcher, ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    name = pkg(index) + ".Main"
                    packageName = pkg(index)
                    exported = true
                    enabled = true
                    applicationInfo = ApplicationInfo().apply {
                        packageName = pkg(index)
                        nonLocalizedLabel = label(index)
                        enabled = true
                    }
                }
            })
        }
    }

    @Suppress("DEPRECATION")
    @Test
    fun distributionOwnsItsProviderSettingsAndAboutLink() {
        val id = if (BuildConfig.LSPOSED_REPO) "io.github.senyfish.mifocus" else "io.onefish.mifocus"
        assertEquals(id, app.packageName)
        assertEquals(id, Allowlist.MODULE)
        assertEquals("$id.allowlist", Allowlist.PREFERENCES)
        assertEquals(id, app.packageManager.resolveContentProvider("$id.XposedService", 0)?.packageName)
        val link = if (BuildConfig.LSPOSED_REPO) "Xposed-Modules-Repo/$id" else "SenyFish/MiFocusAllowlist"
        assertEquals("https://github.com/$link", RepositoryUrl)
        val sample = setOf(pkg(1), "io.onefish.mifocus", "io.github.senyfish.mifocus")
        val storage = app.createDeviceProtectedStorageContext()
        storage.getSharedPreferences(Allowlist.PREFERENCES, Context.MODE_PRIVATE).edit()
            .putStringSet(Allowlist.PACKAGES, sample).commit()
        assertEquals(if (BuildConfig.LSPOSED_REPO) emptySet() else setOf(pkg(1)), Allowlist.readLegacy(app))
        bind()
        ActivityScenario.launch(LauncherActivity::class.java).use {
            ui.onNodeWithText("白名单").performClick()
            val legacy = ui.onNodeWithText("导入旧版白名单")
            if (BuildConfig.LSPOSED_REPO) legacy.assertDoesNotExist() else legacy.assertIsDisplayed()
        }
    }

    private fun bind(remote: SharedPreferences? = prefs) {
        ReflectionHelpers.setField(app, "preferences", remote)
        ReflectionHelpers.setField(app, "apiVersion", if (remote != null) 102 else 0)
        ReflectionHelpers.callInstanceMethod<Unit>(app, "notifyObservers")
    }

    private fun waitForRow(index: Int) {
        ui.waitUntil(timeoutMillis = 8_000) {
            ui.onAllNodesWithText(label(index)).fetchSemanticsNodes().isNotEmpty()
        }
        row(index).assertIsDisplayed()
    }

    private fun scrollTo(index: Int) = ui.onNode(hasScrollToIndexAction()).performScrollToIndex(index)
    private fun scans() = ShadowLog.getLogsForTag("MiFocusAllowlist").count { it.msg.startsWith("应用目录") }

    @Test
    fun keepsBothPositionsAcrossNavigationRecreationAndSearch() {
        install(70)
        val saved = (0 until 70 step 2).map(::pkg).toSet()
        prefs.edit().putStringSet(Allowlist.PACKAGES, saved).commit()
        bind()
        ActivityScenario.launch(LauncherActivity::class.java).use { scenario ->
            ui.onNodeWithText("白名单").performClick()
            waitForRow(0)
            scrollTo(18)
            val top = row(18).assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top
            ui.onNodeWithText("已选 35").performClick()
            scrollTo(21)
            val checkedTop = row(42).assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top
            ui.onNodeWithText("设置").performClick()
            ui.onNodeWithText("专注设置").assertIsDisplayed()
            ui.onNodeWithText("白名单").performClick()
            assertEquals(checkedTop, row(42).assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top)
            ui.onNodeWithText("全部").performClick()
            assertEquals(top, row(18).assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top)
            ui.onNodeWithContentDescription("搜索应用").performClick()
            ui.onNode(hasSetTextAction()).performTextInput("P66")
            row(66).assertIsOn()
            ui.onNodeWithContentDescription("关闭搜索").performClick()
            assertEquals(top, row(18).assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top)
            scenario.recreate()
            waitForRow(18)
            assertEquals(top, row(18).fetchSemanticsNode().boundsInRoot.top)
            ui.onNodeWithText("已选 35").performClick()
            assertEquals(checkedTop, row(42).assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top)
        }
    }

    @Test
    fun editsBeforeFirstConnectionDoNotReplaceSavedPackages() {
        install(3)
        prefs.edit().putStringSet(Allowlist.PACKAGES, setOf(pkg(0))).commit()
        ActivityScenario.launch(LauncherActivity::class.java).use { scenario ->
            ui.onNodeWithText("白名单").performClick()
            waitForRow(1)
            row(1).performClick().assertIsOn()
            ui.onNodeWithText("保存").assertIsNotEnabled()
            scenario.recreate()
            waitForRow(1)
            scenario.onActivity { bind() }
            row(0).assertIsOn()
            row(1).assertIsOn()
            ui.onNodeWithText("保存").assertIsEnabled().performClick()
            ui.waitForIdle()
            assertEquals(setOf(pkg(0), pkg(1)), prefs.getStringSet(Allowlist.PACKAGES, null))
        }
    }

    @Test
    fun reconnectReappliesOnlyUserChangesOverTheLatestList() {
        install(4)
        prefs.edit().putStringSet(Allowlist.PACKAGES, setOf(pkg(0), pkg(1))).commit()
        bind()
        ActivityScenario.launch(LauncherActivity::class.java).use { scenario ->
            ui.onNodeWithText("白名单").performClick()
            waitForRow(0)
            row(0).performClick().assertIsOff()
            row(2).performClick().assertIsOn()
            scenario.onActivity { bind(null) }
            scenario.recreate()
            waitForRow(0)
            prefs.edit().putStringSet(Allowlist.PACKAGES, setOf(pkg(0), pkg(3))).commit()
            scenario.onActivity { bind() }
            row(0).assertIsOff()
            row(1).assertIsOff()
            row(2).assertIsOn()
            row(3).assertIsOn()
            ui.onNodeWithText("保存").performClick()
            ui.waitForIdle()
            assertEquals(setOf(pkg(2), pkg(3)), prefs.getStringSet(Allowlist.PACKAGES, null))
        }
    }

    @Test
    fun homeDoesNotScanPackagesAndSwitchingTabsReusesTheCatalog() {
        install(3)
        bind()
        ActivityScenario.launch(LauncherActivity::class.java).use { scenario ->
            ui.onNodeWithText("破境").assertIsDisplayed()
            ui.onNodeWithText("设置").performClick()
            ui.waitForIdle()
            assertEquals(0, scans())
            ui.onNodeWithText("白名单").performClick()
            waitForRow(0)
            assertEquals(1, scans())
            ui.onNodeWithText("首页").performClick()
            ui.onNodeWithText("白名单").performClick()
            row(0).assertIsDisplayed()
            assertEquals(1, scans())
            scenario.moveToState(Lifecycle.State.CREATED)
            install(count = 1, start = 3)
            scenario.moveToState(Lifecycle.State.RESUMED)
            waitForRow(3)
            assertEquals(2, scans())
            row(0).assertIsDisplayed()
        }
    }

    @Test
    fun saveFeedbackDoesNotShiftTheListOrRemainOnOtherTabs() {
        install(3)
        prefs.edit().putStringSet(Allowlist.PACKAGES, emptySet()).commit()
        bind()
        ActivityScenario.launch(LauncherActivity::class.java).use {
            ui.onNodeWithText("白名单").performClick()
            waitForRow(0)
            val before = row(0).fetchSemanticsNode().boundsInRoot
            row(0).performClick()
            ui.onNodeWithText("保存").performClick()
            ui.waitForIdle()
            assertEquals(before, row(0).fetchSemanticsNode().boundsInRoot)
            assertEquals("已保存 1 个应用", ShadowToast.getTextOfLatestToast())
            ui.onNodeWithText("设置").performClick()
            ui.onNodeWithText("已保存 1 个应用").assertDoesNotExist()
        }
    }

    @Test
    fun cancellingNewAndExistingChoicesKeepsOnlyTheRightRows() {
        install(3)
        prefs.edit().putStringSet(Allowlist.PACKAGES, setOf(pkg(0))).commit()
        bind()
        ActivityScenario.launch(LauncherActivity::class.java).use {
            ui.onNodeWithText("白名单").performClick()
            waitForRow(0)
            row(1).performClick()
            ui.onNodeWithText("已选 2").performClick()
            val bounds = row(1).fetchSemanticsNode().boundsInRoot
            row(1).performClick().assertIsOff()
            assertEquals(bounds, row(1).fetchSemanticsNode().boundsInRoot)
            ui.onNodeWithText("保存").assertIsNotEnabled()
            ui.onNodeWithText("全部").performClick()
            ui.onNodeWithText("已选 1").performClick()
            row(1).assertDoesNotExist()
            row(0).performClick().assertIsOff()
            ui.onNodeWithText("设置").performClick()
            ui.onNodeWithText("白名单").performClick()
            row(0).assertIsOff()
            ui.onNodeWithText("保存").performClick()
            ui.onNodeWithText("还没有选择白名单应用").assertIsDisplayed()
            assertEquals(emptySet<String>(), prefs.getStringSet(Allowlist.PACKAGES, null))
        }
    }

    private fun installMiSettings(name: String?, code: Long) {
        shadowOf(app.packageManager).installPackage(PackageInfo().apply {
            packageName = Allowlist.TARGET
            versionName = name
            longVersionCode = code
        })
    }

    @Test
    fun miSettingsWarningSkipsVerifiedAndMissingPackages() {
        ActivityScenario.launch(LauncherActivity::class.java).use { scenario ->
            ui.onNodeWithText("小米设置版本未经验证").assertDoesNotExist()
            scenario.moveToState(Lifecycle.State.CREATED)
            installMiSettings("16.3.260120.00", 260120300L)
            scenario.moveToState(Lifecycle.State.RESUMED)
            ui.onNodeWithText("小米设置版本未经验证").assertDoesNotExist()
        }
    }

    @Test
    fun miSettingsWarningAllowsSavingAndRemembersOnlyTheAcknowledgedVersion() {
        installMiSettings("16.3.260120.01", 260120300L)
        install(1)
        bind()
        ActivityScenario.launch(LauncherActivity::class.java).use { scenario ->
            ui.onNodeWithText("小米设置版本未经验证").assertIsDisplayed()
            ui.onNodeWithText("16.3.260120.01（260120300）", substring = true).assertIsDisplayed()
            ui.onNodeWithText("16.3.260120.00（260120300）", substring = true).assertIsDisplayed()
            scenario.recreate()
            ui.onNodeWithText("继续使用").performClick()
            ui.onNodeWithText("小米设置版本未经验证").assertDoesNotExist()
            ui.onNodeWithText("白名单").performClick()
            waitForRow(0)
            row(0).performClick()
            ui.onNodeWithText("保存").performClick()
            ui.waitForIdle()
            assertEquals(setOf(pkg(0)), prefs.getStringSet(Allowlist.PACKAGES, null))
        }
        ActivityScenario.launch(LauncherActivity::class.java).use { scenario ->
            ui.onNodeWithText("小米设置版本未经验证").assertDoesNotExist()
            scenario.moveToState(Lifecycle.State.CREATED)
            installMiSettings("16.3.260120.01", 260120301L)
            scenario.moveToState(Lifecycle.State.RESUMED)
            ui.onNodeWithText("16.3.260120.01（260120301）", substring = true).assertIsDisplayed()
        }
    }

    @Test
    fun miSettingsWarningUsesTheFullCodeAndHandlesAMissingName() {
        val code = (1L shl 32) + 260120300L
        installMiSettings("16.3.260120.00", code)
        ActivityScenario.launch(LauncherActivity::class.java).use { scenario ->
            ui.onNodeWithText("16.3.260120.00（$code）", substring = true).assertIsDisplayed()
            ui.onNodeWithText("继续使用").performClick()
            scenario.moveToState(Lifecycle.State.CREATED)
            installMiSettings(null, code)
            scenario.moveToState(Lifecycle.State.RESUMED)
            ui.onNodeWithText("未知版本名（$code）", substring = true).assertIsDisplayed()
        }
    }

    @Suppress("DEPRECATION")
    private fun installAppListPermission(): String {
        val permission = "com.android.permission.GET_INSTALLED_APPS"
        shadowOf(app.packageManager).addPermissionInfo(PermissionInfo().apply {
            name = permission
            packageName = "com.lbe.security.miui"
            protectionLevel = PermissionInfo.PROTECTION_DANGEROUS
        })
        return permission
    }

    @Test
    fun miSettingsWarningPrecedesFirstAppListPermissionRequest() {
        installMiSettings("16.3.260120.00", 260120301L)
        val permission = installAppListPermission()
        ActivityScenario.launch(LauncherActivity::class.java).use { scenario ->
            ui.onNodeWithText("小米设置版本未经验证").assertIsDisplayed()
            scenario.onActivity { assertNull(shadowOf(it).lastRequestedPermission) }
            ui.onNodeWithText("继续使用").performClick()
            scenario.onActivity { activity ->
                val request = shadowOf(activity).lastRequestedPermission
                assertEquals(listOf(permission), request.requestedPermissions.toList())
            }
            scenario.recreate()
            ui.onNodeWithText("小米设置版本未经验证").assertDoesNotExist()
            scenario.onActivity { assertNull(shadowOf(it).lastRequestedPermission) }
        }
    }

    @Suppress("DEPRECATION")
    @Test
    fun denialExplanationCanBeCancelledAndGrantReloadsOnlyOnce() {
        val permission = installAppListPermission()
        val pm = shadowOf(app.packageManager)
        install(1)
        bind()
        ActivityScenario.launch(LauncherActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val request = shadowOf(activity).lastRequestedPermission
                pm.setShouldShowRequestPermissionRationale(permission, true)
                activity.onRequestPermissionsResult(request.requestCode, arrayOf(permission),
                    intArrayOf(PackageManager.PERMISSION_DENIED))
            }
            ui.waitForIdle()
            assertEquals(0, scans())
            ui.onNodeWithText("白名单").performClick()
            waitForRow(0)
            assertEquals(1, scans())
            ui.onNodeWithText("授权").performClick()
            ui.onNodeWithText("取消").performClick()
            ui.onNodeWithText("继续").assertDoesNotExist()
            ui.onNodeWithText("授权").performClick()
            ui.onNodeWithText("继续").performClick()
            scenario.moveToState(Lifecycle.State.STARTED)
            scenario.onActivity { activity ->
                val request = shadowOf(activity).lastRequestedPermission
                shadowOf(app).grantPermissions(permission)
                activity.onRequestPermissionsResult(request.requestCode, arrayOf(permission),
                    intArrayOf(PackageManager.PERMISSION_GRANTED))
            }
            scenario.moveToState(Lifecycle.State.RESUMED)
            waitForRow(0)
            ui.onNodeWithText("授权").assertDoesNotExist()
            assertEquals(2, scans())
        }
    }

    @Test
    fun iconCacheUsesPixelSizeAndCatalogIdentity() {
        install(1)
        val entry = Allowlist.selectable(app).single { it.pkg == pkg(0) }
        val icons = AppIconLoader(app.packageManager, 46.dp, 92)
        val shortcuts = AppIconLoader(app.packageManager, 56.dp, 112)
        runBlocking {
            val first = icons.load(entry)
            assertEquals(92, first.width)
            assertSame(first, icons.cached(entry))
            assertSame(first, icons.load(entry))
            assertNull(shortcuts.cached(entry))
            assertEquals(112, shortcuts.load(entry).width)
            val refreshed = Allowlist.selectable(app).single { it.pkg == pkg(0) }
            assertNull(icons.cached(refreshed))
        }
    }
}
