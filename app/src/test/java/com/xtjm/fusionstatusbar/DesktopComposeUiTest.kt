package com.xtjm.fusionstatusbar

import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.UserManager
import android.view.View
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "zh-rCN-w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DesktopComposeUiTest {
    @get:Rule(order = 0) val configuration = FusionTestConfigRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    @Before fun reset() {
        compose.waitUntil(10_000) { compose.activity.settingsLoaded() }
        compose.runOnIdle {
            DesktopConfig.save(compose.activity, DesktopConfig.defaults())
            page().refresh()
        }
    }

    @Test fun desktopUsesComposeAndMiuixControls() {
        compose.onNodeWithTag("desktop_page").assertIsDisplayed()
        compose.onNodeWithTag("desktop_hide_icons").performClick()
        compose.runOnIdle { assertTrue(DesktopConfig.read(compose.activity).hideIcons) }
        compose.onNodeWithTag("desktop_hidden_apps").assertExists()
        compose.onNodeWithTag("desktop_gesture_2").performScrollTo().assertExists()
    }

    @Test fun fingerprintQuickOpenEditsAndSavesTheTappedPreviewSlot() {
        install("com.tencent.mm", "微信")
        val raw = "intent:#Intent;extendedLaunchFlags=0x4;component=com.tencent.mm/.framework.app.UIPageFragmentActivity;" +
            "i.kinda_enter_animation=2130772185;B.check_wallet_lock=true;end"
        val setting = "fingerprint_quick_open"
        compose.onNodeWithTag("desktop_page").performScrollToNode(hasTestTag(setting))
        compose.onNodeWithTag(setting).performClick()
        compose.onNodeWithTag("fingerprint_quick_open_enabled").performScrollTo().performClick()
        val slot = compose.onNodeWithTag("fingerprint_quick_open_slot_2")
        slot.performScrollTo().assertContentDescriptionEquals("位置 3，空白").performClick()
        val url = compose.onNodeWithTag("fingerprint_quick_open_uri")
        val confirm = compose.onNodeWithTag("desktop_sheet_confirm")
        url.performScrollTo().performTextReplacement("https://example.com/%GG")
        confirm.performClick()
        compose.onNodeWithTag("fingerprint_quick_open_target_error").assertExists()
        url.performTextReplacement(raw)
        val targetStatus = "fingerprint_quick_open_target_status"
        compose.waitUntil(10_000) { compose.onAllNodesWithTag(targetStatus).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(targetStatus)
            .assertTextContains(compose.activity.getString(R.string.fingerprint_quick_open_target_missing))
        compose.onNodeWithText(compose.activity.getString(R.string.fingerprint_quick_open_wechat_wallet)).assertExists()
        compose.onNodeWithTag("fingerprint_quick_open_test").assertIsNotEnabled()
        compose.onNodeWithTag("fingerprint_quick_open_icon").assertExists()
        val folder = File("build/reports/fingerprint-preview").apply { mkdirs() }
        save("entry.png", folder, captureView(ShadowDialog.getLatestDialog().window!!.decorView))
        confirm.performClick()
        compose.onNodeWithTag("fingerprint_quick_open_preview").performScrollTo()
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasContentDescription("位置 3，微信")).fetchSemanticsNodes().isNotEmpty() &&
                compose.onAllNodesWithTag("fingerprint_quick_open_slot_status_2", useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
        }
        save("panel.png", folder, captureView(ShadowDialog.getLatestDialog().window!!.decorView))
        compose.runOnIdle {
            assertFalse(FingerprintQuickOpenConfig.read(compose.activity).enabled())
        }
        confirm.performClick()
        compose.runOnIdle {
            val config = FingerprintQuickOpenConfig.read(compose.activity)
            assertTrue(config.enabled())
            assertTrue(config.entries()[0].isEmpty())
            assertTrue(config.entries()[1].isEmpty())
            assertEquals("com.tencent.mm", config.entries()[2].packageName())
            assertEquals(raw, config.entries()[2].uri())
        }
    }

    @Test fun fingerprintLinksBindOneAppOrUseTheCurrentChoice() {
        install("test.first", "应用甲")
        install("test.second", "应用乙")
        unlockForFingerprintTest()
        compose.runOnIdle {
            val manager = Shadows.shadowOf(compose.activity.packageManager)
            for (pkg in listOf("test.first", "test.second")) {
                manager.addIntentFilterForActivity(ComponentName(pkg, "$pkg.Main"), IntentFilter(Intent.ACTION_VIEW).apply {
                    addCategory(Intent.CATEGORY_DEFAULT)
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    addDataScheme("sharedapp")
                    if (pkg == "test.first") addDataScheme("onlyapp")
                })
            }
        }
        compose.onNodeWithTag("desktop_page").performScrollToNode(hasTestTag("fingerprint_quick_open"))
        compose.onNodeWithTag("fingerprint_quick_open").performClick()
        compose.onNodeWithTag("fingerprint_quick_open_enabled").performScrollTo().performClick()
        val input = compose.onNodeWithTag("fingerprint_quick_open_uri")
        val root = compose.onNodeWithTag("fingerprint_quick_open_root_toggle")
        val test = compose.onNodeWithTag("fingerprint_quick_open_test")
        val confirm = compose.onNodeWithTag("desktop_sheet_confirm")
        fun awaitMessage(id: Int) {
            val message = compose.activity.getString(id)
            compose.waitUntil(10_000) { compose.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty() }
        }
        val only = "onlyapp://search?q=hello%20world"
        compose.onNodeWithTag("fingerprint_quick_open_slot_0").performScrollTo().performClick()
        input.performScrollTo().performTextReplacement("nohandler://scan")
        awaitMessage(R.string.fingerprint_quick_open_no_match)
        test.assertIsNotEnabled()
        root.assertIsNotEnabled()
        input.performTextReplacement(only)
        awaitMessage(R.string.fingerprint_quick_open_target_ready)
        input.assertTextContains(only)
        test.assertIsEnabled()
        confirm.performClick()

        val shared = "sharedapp://scan"
        val revised = "$shared?mode=qr"
        compose.onNodeWithTag("fingerprint_quick_open_slot_2").performScrollTo().performClick()
        input.performScrollTo().performTextReplacement(shared)
        awaitMessage(R.string.fingerprint_quick_open_choose_app)
        test.assertIsNotEnabled()
        root.assertIsNotEnabled()
        confirm.performClick()
        compose.onNodeWithTag("fingerprint_quick_open_package_test.first").performScrollTo().performClick()
        awaitMessage(R.string.fingerprint_quick_open_target_ready)
        root.performScrollTo().performClick()
        awaitMessage(R.string.fingerprint_quick_open_target_root)
        input.performScrollTo().performTextReplacement(revised)
        awaitMessage(R.string.fingerprint_quick_open_choose_app)
        test.assertIsNotEnabled()
        root.assertIsNotEnabled()
        compose.onNodeWithTag("fingerprint_quick_open_package_test.second").performScrollTo().performClick()
        awaitMessage(R.string.fingerprint_quick_open_target_ready)
        test.performScrollTo().performClick()
        awaitMessage(R.string.fingerprint_quick_open_submitted)
        compose.runOnIdle {
            val launch = Shadows.shadowOf(compose.activity.application).nextStartedActivity
            assertEquals("test.second", launch.`package`)
            assertEquals(revised, launch.dataString)
        }
        confirm.performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasContentDescription("位置 3，应用乙")).fetchSemanticsNodes().isNotEmpty()
        }
        confirm.performClick()
        compose.runOnIdle {
            val entries = FingerprintQuickOpenConfig.read(compose.activity).entries()
            assertEquals("test.first", entries[0].packageName())
            assertEquals(only, FingerprintQuickOpenIntent.parse(entries[0].uri()).dataString)
            assertEquals("test.second", entries[2].packageName())
            assertEquals(revised, FingerprintQuickOpenIntent.parse(entries[2].uri()).dataString)
            assertFalse(entries[2].useRoot())
        }
    }

    @Test fun fingerprintAlipayScanCanBePastedAndSaved() {
        val pkg = "com.eg.android.AlipayGphone"
        install(pkg, "支付宝")
        compose.runOnIdle {
            val manager = compose.activity.packageManager
            Shadows.shadowOf(manager).addOrUpdateActivity(ActivityInfo().apply {
                packageName = pkg
                name = "com.alipay.mobile.scan.as.main.MainCaptureActivity"
                applicationInfo = manager.getApplicationInfo(pkg, 0)
                enabled = true
                exported = true
            })
        }
        compose.onNodeWithTag("desktop_page").performScrollToNode(hasTestTag("fingerprint_quick_open"))
        compose.onNodeWithTag("fingerprint_quick_open").performClick()
        compose.onNodeWithTag("fingerprint_quick_open_enabled").performScrollTo().performClick()
        compose.onNodeWithTag("fingerprint_quick_open_slot_4").performScrollTo().performClick()
        val pasted = FingerprintQuickOpenIntentTest.ALIPAY_SCAN.replace("B.__", "B.\\_\\_")
        compose.onNodeWithTag("fingerprint_quick_open_uri").performScrollTo().performTextReplacement(pasted)
        compose.onNodeWithTag("fingerprint_quick_open_target_error").assertDoesNotExist()
        val ready = compose.activity.getString(R.string.fingerprint_quick_open_target_ready)
        compose.waitUntil(10_000) { compose.onAllNodesWithText(ready).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("fingerprint_quick_open_test").assertIsEnabled()
        val confirm = compose.onNodeWithTag("desktop_sheet_confirm")
        confirm.performClick()
        compose.onNodeWithTag("fingerprint_quick_open_preview").assertExists()
        confirm.performClick()
        compose.runOnIdle {
            val item = FingerprintQuickOpenConfig.read(compose.activity).entries()[4]
            assertEquals(pkg, item.packageName())
            assertEquals(pasted, item.uri())
        }
    }

    @Test fun fingerprintWalletLinksWorkInEverySlot() {
        install("com.tencent.mm", "微信")
        compose.runOnIdle {
            val manager = compose.activity.packageManager
            val shortcut = ActivityInfo().apply {
                packageName = "com.tencent.mm"
                name = "com.tencent.mm.ui.ShortCutDispatchActivity"
                applicationInfo = manager.getApplicationInfo(packageName, 0)
                enabled = true
                exported = true
            }
            Shadows.shadowOf(manager).addOrUpdateActivity(shortcut)
        }
        compose.onNodeWithTag("desktop_page").performScrollToNode(hasTestTag("fingerprint_quick_open"))
        compose.onNodeWithTag("fingerprint_quick_open").performClick()
        compose.onNodeWithTag("fingerprint_quick_open_enabled").performScrollTo().performClick()
        val original = FingerprintQuickOpenIntentTest.WECHAT_INTENT
        val alternate = original.replace("check_wallet_lock=true", "check_wallet_lock=false")
        val confirm = compose.onNodeWithTag("desktop_sheet_confirm")
        val ready = compose.activity.getString(R.string.fingerprint_quick_open_target_ready)
        repeat(FingerprintQuickOpenConfig.MAX_ENTRIES) { index ->
            compose.onNodeWithTag("fingerprint_quick_open_slot_$index").performScrollTo().performClick()
            val input = compose.onNodeWithTag("fingerprint_quick_open_uri")
            val links = if (index % 2 == 0) listOf(original, alternate) else listOf(alternate, original)
            for (link in links) {
                input.performScrollTo().performTextReplacement(link)
                compose.onNodeWithTag("fingerprint_quick_open_target_error").assertDoesNotExist()
                compose.waitUntil(10_000) { compose.onAllNodesWithText(ready).fetchSemanticsNodes().isNotEmpty() }
                compose.onNodeWithTag("fingerprint_quick_open_test").assertIsEnabled()
            }
            confirm.performClick()
        }
        confirm.performClick()
        compose.runOnIdle {
            val entries = FingerprintQuickOpenConfig.read(compose.activity).entries()
            assertEquals(FingerprintQuickOpenConfig.MAX_ENTRIES, entries.size)
            entries.forEachIndexed { index, entry ->
                assertEquals(if (index % 2 == 0) alternate else original, entry.uri())
                val launch = FingerprintQuickOpenIntent.parse(entry.uri())
                assertTrue(FingerprintQuickOpenIntent.isWechatWalletShortcut(launch))
                assertTrue(launch.getBooleanExtra("check_wallet_lock", false))
            }
        }
    }

    @Test fun fingerprintPrivateLaunchRequiresOptInForTheCurrentIntent() {
        install("test.internal", "内部页面", launcher = false, exported = false)
        compose.onNodeWithTag("desktop_page").performScrollToNode(hasTestTag("fingerprint_quick_open"))
        compose.onNodeWithTag("fingerprint_quick_open").performClick()
        compose.onNodeWithTag("fingerprint_quick_open_enabled").performScrollTo().performClick()
        val slot = compose.onNodeWithTag("fingerprint_quick_open_slot_1")
        slot.performScrollTo().performClick()
        val input = compose.onNodeWithTag("fingerprint_quick_open_uri")
        val root = compose.onNodeWithTag("fingerprint_quick_open_root_toggle")
        val test = compose.onNodeWithTag("fingerprint_quick_open_test")
        val confirm = compose.onNodeWithTag("desktop_sheet_confirm")
        fun awaitStatus(id: Int) {
            val text = compose.activity.getString(id)
            compose.waitUntil(10_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        }

        root.performScrollTo().assertIsDisplayed().assertIsNotEnabled()
        input.performScrollTo().performTextReplacement("intent:#Intent;component=test.internal/.Missing;end")
        awaitStatus(R.string.fingerprint_quick_open_target_missing)
        root.performScrollTo().assertIsDisplayed().assertIsNotEnabled()
        test.assertIsNotEnabled()

        val original = "intent:#Intent;component=test.internal/.Main;i.page=1;end"
        input.performScrollTo().performTextReplacement(original)
        awaitStatus(R.string.fingerprint_quick_open_target_private)
        test.assertIsNotEnabled()
        root.performScrollTo().assertIsEnabled().performClick()
        awaitStatus(R.string.fingerprint_quick_open_target_root)
        test.assertIsEnabled()

        val edited = original.replace("page=1", "page=2")
        input.performScrollTo().performTextReplacement(edited)
        awaitStatus(R.string.fingerprint_quick_open_target_private)
        test.assertIsNotEnabled()
        root.performScrollTo().performClick()
        awaitStatus(R.string.fingerprint_quick_open_target_root)
        confirm.performClick()
        slot.assertExists()
        confirm.performClick()
        compose.runOnIdle {
            val saved = FingerprintQuickOpenConfig.read(compose.activity).entries()[1]
            assertEquals(edited, saved.uri())
            assertTrue(saved.useRoot())
        }
    }

    @Test fun fingerprintShellSelectionFillsTheInputAndRetainsItsPosition() {
        compose.onNodeWithTag("desktop_page").performScrollToNode(hasTestTag("fingerprint_quick_open"))
        compose.onNodeWithTag("fingerprint_quick_open").performClick()
        compose.onNodeWithTag("fingerprint_quick_open_enabled").performScrollTo().performClick()
        val slot = compose.onNodeWithTag("fingerprint_quick_open_slot_1")
        slot.performScrollTo().performClick()
        val input = compose.onNodeWithTag("fingerprint_quick_open_uri")
        val confirm = compose.onNodeWithTag("desktop_sheet_confirm")
        input.performTextReplacement("shell unknown")
        confirm.performClick()
        compose.onNodeWithTag("fingerprint_quick_open_target_error")
            .assertTextContains(compose.activity.getString(R.string.fingerprint_shell_invalid))
        val action = FingerprintQuickOpenShell.MEDIA_TOGGLE
        compose.onNodeWithTag("fingerprint_shell_picker").performScrollTo().performClick()
        compose.onNodeWithTag("fingerprint_shell_choice_${action.ordinal}").performScrollTo().performClick()
        input.assertTextContains(action.input())
        compose.onNodeWithTag("fingerprint_quick_open_root_toggle").performScrollTo()
            .assertIsDisplayed().assertIsNotEnabled()
        confirm.performClick()
        slot.assertContentDescriptionEquals(compose.activity.getString(
            R.string.fingerprint_quick_open_slot_item, 2, compose.activity.getString(action.labelRes())))
        confirm.performClick()
        compose.runOnIdle {
            val config = FingerprintQuickOpenConfig.read(compose.activity)
            assertTrue(config.enabled())
            assertEquals(action.input(), config.entries()[1].uri())
            assertTrue(config.entries()[2].isEmpty())
        }
    }

    @Test fun fingerprintShellEditsAndTimingChangesShareThePreviewDraft() {
        compose.onNodeWithTag("desktop_page").performScrollToNode(hasTestTag("fingerprint_quick_open"))
        compose.onNodeWithTag("fingerprint_quick_open").performClick()
        val delay = compose.onNodeWithTag("fingerprint_quick_open_delay")
        val expand = compose.onNodeWithTag("fingerprint_quick_open_expand")
        delay.performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(400f) }
        expand.performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(205f) }
        val delayInput = compose.onNodeWithTag("fingerprint_quick_open_delay_input")
        delayInput.assertTextContains("400").performTextReplacement("635")
        compose.onNodeWithTag("fingerprint_quick_open_expand_input").assertTextContains("205")
            .performTextReplacement("275")

        val slot = compose.onNodeWithTag("fingerprint_quick_open_slot_4")
        val input = compose.onNodeWithTag("fingerprint_quick_open_uri")
        val confirm = compose.onNodeWithTag("desktop_sheet_confirm")
        slot.performScrollTo().performClick()
        input.performTextReplacement(FingerprintQuickOpenShell.MEDIA_PREVIOUS.input())
        confirm.performClick()
        slot.performScrollTo().performClick()
        input.assertTextContains(FingerprintQuickOpenShell.MEDIA_PREVIOUS.input())
        input.performTextReplacement(FingerprintQuickOpenShell.MEDIA_NEXT.input())
        confirm.performClick()
        compose.runOnIdle {
            val before = FingerprintQuickOpenConfig.read(compose.activity)
            assertEquals(FingerprintQuickOpenConfig.DEFAULT_SHOW_DELAY_MS, before.showDelayMs())
            assertEquals(FingerprintQuickOpenConfig.DEFAULT_EXPAND_DURATION_MS, before.expandDurationMs())
        }
        confirm.performClick()
        compose.runOnIdle {
            val saved = FingerprintQuickOpenConfig.read(compose.activity)
            assertEquals(635, saved.showDelayMs())
            assertEquals(275, saved.expandDurationMs())
            assertEquals(FingerprintQuickOpenShell.MEDIA_NEXT.input(), saved.entries()[4].uri())
        }
    }

    private fun unlockForFingerprintTest() {
        compose.runOnIdle {
            val activity = compose.activity
            val users = activity.getSystemService(UserManager::class.java)!!
            assertTrue(users.isSystemUser)
            Shadows.shadowOf(users).apply {
                setUserUnlocked(true)
                setUserForeground(true)
            }
            Shadows.shadowOf(activity.getSystemService(KeyguardManager::class.java)!!).apply {
                setIsDeviceLocked(false)
                setKeyguardLocked(false)
            }
        }
    }

    @Test fun fingerprintTestLaunchUsesTheCurrentInputWithoutSaving() {
        install("test.fingerprint", "指纹测试")
        unlockForFingerprintTest()
        compose.onNodeWithTag("desktop_page").performScrollToNode(hasTestTag("fingerprint_quick_open"))
        compose.onNodeWithTag("fingerprint_quick_open").performClick()
        compose.onNodeWithTag("fingerprint_quick_open_slot_0").performScrollTo().performClick()
        val input = compose.onNodeWithTag("fingerprint_quick_open_uri")
        input.performTextReplacement("shell am start -n test.fingerprint/.Main")
        val ready = compose.activity.getString(R.string.fingerprint_quick_open_target_ready)
        compose.waitUntil(10_000) { compose.onAllNodesWithText(ready).fetchSemanticsNodes().isNotEmpty() }
        val root = compose.onNodeWithTag("fingerprint_quick_open_root_toggle")
        root.performScrollTo().assertIsDisplayed().assertIsEnabled().performClick()
        val usingRoot = compose.activity.getString(R.string.fingerprint_quick_open_target_root)
        compose.waitUntil(10_000) { compose.onAllNodesWithText(usingRoot).fetchSemanticsNodes().isNotEmpty() }
        root.performScrollTo().performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText(ready).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("fingerprint_quick_open_test").performScrollTo().performClick()
        val result = "fingerprint_quick_open_test_result"
        compose.waitUntil(10_000) { compose.onAllNodesWithTag(result).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(result)
            .assertTextContains(compose.activity.getString(R.string.fingerprint_quick_open_submitted))
        compose.runOnIdle {
            val launch = Shadows.shadowOf(compose.activity.application).nextStartedActivity
            assertEquals(ComponentName("test.fingerprint", "test.fingerprint.Main"), launch.component)
            assertTrue(FingerprintQuickOpenConfig.read(compose.activity).entries().isEmpty())
        }
        input.performTextReplacement("shell unknown")
        compose.onNodeWithTag(result).assertDoesNotExist()
        compose.onNodeWithTag("fingerprint_quick_open_root_toggle").assertIsNotEnabled()
        compose.onNodeWithTag("fingerprint_quick_open_test").assertIsNotEnabled()
    }

    @Test fun actionSelectionStaysDraftUntilDone() {
        gestureEditor()
        compose.onNodeWithTag("desktop_editor_action").performClick()
        compose.onNodeWithTag("desktop_action_2").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(DesktopConfig.ACTION_NATIVE,
            DesktopConfig.read(compose.activity).gestureAction(2)) }
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.runOnIdle { assertEquals(DesktopConfig.ACTION_NOTIFICATIONS,
            DesktopConfig.read(compose.activity).gestureAction(2)) }
    }

    @Test fun backHoldRowEditsAndRestoresNativeWithoutChangingOtherGestures() {
        compose.runOnIdle {
            DesktopConfig.save(compose.activity, DesktopConfig.defaults()
                .withGesture(DesktopConfig.GESTURE_SINGLE_UP, DesktopConfig.ACTION_NOTIFICATIONS))
            page().refresh()
        }
        compose.onNodeWithTag("desktop_gesture_10").performScrollTo().performClick()
        compose.onNodeWithTag("desktop_back_hold_summary").assertIsDisplayed()
        compose.onNodeWithTag("desktop_editor_action").performClick()
        compose.onNodeWithTag("desktop_action_0").assertExists()
        compose.onNodeWithTag("desktop_action_1").assertDoesNotExist()
        compose.onNodeWithTag("desktop_action_6").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(DesktopConfig.ACTION_NATIVE,
            DesktopConfig.read(compose.activity).gestureAction(DesktopConfig.GESTURE_BACK_HOLD)) }
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.runOnIdle {
            val saved = DesktopConfig.read(compose.activity)
            assertEquals(DesktopConfig.ACTION_SCREENSHOT, saved.gestureAction(DesktopConfig.GESTURE_BACK_HOLD))
            assertEquals(DesktopConfig.ACTION_NOTIFICATIONS, saved.gestureAction(DesktopConfig.GESTURE_SINGLE_UP))
        }

        compose.onNodeWithTag("desktop_gesture_10").performScrollTo().performClick()
        compose.onNodeWithTag("desktop_editor_action").performClick()
        compose.onNodeWithTag("desktop_action_0").performScrollTo().performClick()
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.runOnIdle {
            val saved = DesktopConfig.read(compose.activity)
            assertEquals(DesktopConfig.ACTION_NATIVE, saved.gestureAction(DesktopConfig.GESTURE_BACK_HOLD))
            assertEquals(DesktopConfig.ACTION_NOTIFICATIONS, saved.gestureAction(DesktopConfig.GESTURE_SINGLE_UP))
        }
    }

    @Test fun backHoldThresholdEditsStayDraftUntilDoneAndReopenWithSavedValues() {
        backHoldEditor()
        editBackHoldDistance("72")
        editBackHoldDelay("850")
        compose.onNodeWithTag("desktop_back_hold_summary").performScrollTo()
            .assertTextContains("72 dp", substring = true)
            .assertTextContains("850 毫秒", substring = true)
        compose.runOnIdle {
            val saved = DesktopConfig.read(compose.activity)
            assertEquals(DesktopConfig.BACK_HOLD_DISTANCE_SYSTEM, saved.backHoldDistanceDp)
            assertEquals(DesktopConfig.DEFAULT_BACK_HOLD_DELAY_MS, saved.backHoldDelayMs)
        }
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.runOnIdle {
            val saved = DesktopConfig.read(compose.activity)
            assertEquals(72, saved.backHoldDistanceDp)
            assertEquals(850, saved.backHoldDelayMs)
        }
        backHoldEditor()
        openBackHoldThreshold("desktop_back_hold_distance")
        compose.onNodeWithTag("desktop_back_hold_threshold_input").assertTextContains("72")
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        openBackHoldThreshold("desktop_back_hold_delay")
        compose.onNodeWithTag("desktop_back_hold_threshold_input").assertTextContains("850")
    }

    @Test fun invalidBackHoldThresholdInputsCannotChangeDraftOrPersistentValues() {
        backHoldEditor()
        openBackHoldThreshold("desktop_back_hold_distance")
        compose.onNodeWithTag("desktop_back_hold_distance_system").performClick()
        for (invalid in listOf("", "abc", "15", "241", "-16", "16.5", "2147483648")) {
            compose.onNodeWithTag("desktop_back_hold_threshold_input").performTextReplacement(invalid)
            compose.onNodeWithTag("desktop_sheet_confirm").performClick()
            compose.onNodeWithTag("desktop_back_hold_threshold_error").performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithTag("desktop_sheet_cancel").performClick()
        openBackHoldThreshold("desktop_back_hold_delay")
        for (invalid in listOf("", "abc", "199", "3001", "-200", "200.5", "2147483648")) {
            compose.onNodeWithTag("desktop_back_hold_threshold_input").performTextReplacement(invalid)
            compose.onNodeWithTag("desktop_sheet_confirm").performClick()
            compose.onNodeWithTag("desktop_back_hold_threshold_error").performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithTag("desktop_sheet_cancel").performClick()
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.runOnIdle {
            val saved = DesktopConfig.read(compose.activity)
            assertEquals(DesktopConfig.BACK_HOLD_DISTANCE_SYSTEM, saved.backHoldDistanceDp)
            assertEquals(DesktopConfig.DEFAULT_BACK_HOLD_DELAY_MS, saved.backHoldDelayMs)
        }
    }

    @Test fun backHoldResetRestoresBothDefaultsOnlyAfterFinalConfirmation() {
        setBackHoldThresholds(88, 1100)
        backHoldEditor()
        compose.onNodeWithTag("desktop_back_hold_reset").performScrollTo().performClick()
        compose.onNodeWithTag("desktop_back_hold_summary").performScrollTo()
            .assertTextContains("跟随系统距离", substring = true)
            .assertTextContains("500 毫秒", substring = true)
        compose.runOnIdle {
            val saved = DesktopConfig.read(compose.activity)
            assertEquals(88, saved.backHoldDistanceDp)
            assertEquals(1100, saved.backHoldDelayMs)
        }
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.runOnIdle {
            val saved = DesktopConfig.read(compose.activity)
            assertEquals(DesktopConfig.BACK_HOLD_DISTANCE_SYSTEM, saved.backHoldDistanceDp)
            assertEquals(DesktopConfig.DEFAULT_BACK_HOLD_DELAY_MS, saved.backHoldDelayMs)
        }
    }

    @Test fun backHoldSubEditorsCanRestoreSystemDistanceAndDefaultDelay() {
        setBackHoldThresholds(80, 900)
        backHoldEditor()
        openBackHoldThreshold("desktop_back_hold_distance")
        compose.onNodeWithTag("desktop_back_hold_threshold_reset").performScrollTo().performClick()
        compose.onNodeWithTag("desktop_back_hold_threshold_input").assertDoesNotExist()
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        openBackHoldThreshold("desktop_back_hold_delay")
        compose.onNodeWithTag("desktop_back_hold_threshold_reset").performScrollTo().performClick()
        compose.onNodeWithTag("desktop_back_hold_threshold_input").assertTextContains("500")
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.runOnIdle {
            val saved = DesktopConfig.read(compose.activity)
            assertEquals(DesktopConfig.BACK_HOLD_DISTANCE_SYSTEM, saved.backHoldDistanceDp)
            assertEquals(DesktopConfig.DEFAULT_BACK_HOLD_DELAY_MS, saved.backHoldDelayMs)
        }
    }

    @Test fun cancellingBackHoldEditorDiscardsBothThresholdDrafts() {
        backHoldEditor()
        editBackHoldDistance("96")
        editBackHoldDelay("1200")
        compose.onNodeWithTag("desktop_sheet_cancel").performClick()
        backHoldEditor()
        compose.onNodeWithTag("desktop_back_hold_summary")
            .assertTextContains("跟随系统距离", substring = true)
            .assertTextContains("500 毫秒", substring = true)
        compose.runOnIdle {
            val saved = DesktopConfig.read(compose.activity)
            assertEquals(DesktopConfig.BACK_HOLD_DISTANCE_SYSTEM, saved.backHoldDistanceDp)
            assertEquals(DesktopConfig.DEFAULT_BACK_HOLD_DELAY_MS, saved.backHoldDelayMs)
        }
    }

    @Test fun cancellingANumericSubEditorPreservesTheLastAcceptedDraftValue() {
        backHoldEditor()
        editBackHoldDistance("64")
        openBackHoldThreshold("desktop_back_hold_distance")
        compose.onNodeWithTag("desktop_back_hold_threshold_input").performTextReplacement("100")
        compose.onNodeWithTag("desktop_sheet_cancel").performClick()
        openBackHoldThreshold("desktop_back_hold_distance")
        compose.onNodeWithTag("desktop_back_hold_threshold_input").assertTextContains("64")
        compose.runOnIdle { assertEquals(DesktopConfig.BACK_HOLD_DISTANCE_SYSTEM,
            DesktopConfig.read(compose.activity).backHoldDistanceDp) }
    }

    @Test fun choosingActionAndApplicationPreservesBothThresholdDrafts() {
        install("test.threshold", "阈值测试应用")
        backHoldEditor()
        editBackHoldDistance("76")
        editBackHoldDelay("700")
        compose.onNodeWithTag("desktop_editor_action").performScrollTo().performClick()
        compose.onNodeWithTag("desktop_action_list").performScrollToNode(
            hasTestTag("desktop_action_${DesktopConfig.ACTION_LAUNCH_APP}"))
        compose.onNodeWithTag("desktop_action_${DesktopConfig.ACTION_LAUNCH_APP}").performClick()
        compose.onNodeWithTag("desktop_editor_app").performScrollTo().performClick()
        awaitApp("test.threshold")
        compose.onNodeWithTag("desktop_app_search").performTextInput("test.threshold")
        compose.onNodeWithTag("desktop_app_test.threshold").performClick()
        compose.onNodeWithTag("desktop_back_hold_summary").performScrollTo()
            .assertTextContains("76 dp", substring = true)
            .assertTextContains("700 毫秒", substring = true)
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.runOnIdle {
            val saved = DesktopConfig.read(compose.activity)
            assertEquals(76, saved.backHoldDistanceDp)
            assertEquals(700, saved.backHoldDelayMs)
            assertEquals("test.threshold|test.threshold.Main",
                saved.gestureTarget(DesktopConfig.GESTURE_BACK_HOLD))
        }
    }

    @Test fun otherGestureEditorsDoNotExposeBackHoldThresholds() {
        gestureEditor()
        compose.onNodeWithTag("desktop_back_hold_distance").assertDoesNotExist()
        compose.onNodeWithTag("desktop_back_hold_delay").assertDoesNotExist()
        compose.onNodeWithTag("desktop_back_hold_reset").assertDoesNotExist()
    }

    @Test fun backAppearancePresetAndArgbColorsSaveWithoutChangingHoldAction() {
        compose.runOnIdle {
            DesktopConfig.save(compose.activity, DesktopConfig.defaults()
                .withGesture(DesktopConfig.GESTURE_BACK_HOLD, DesktopConfig.ACTION_SCREENSHOT))
            page().refresh()
        }
        openAppearanceRow("desktop_back_style")
        chooseBackStyle(DesktopConfig.BACK_STYLE_NEON)
        compose.runOnIdle {
            assertEquals(DesktopConfig.BACK_STYLE_NEON, DesktopConfig.read(compose.activity).backGestureStyle)
        }
        openAppearanceRow("desktop_back_background")
        compose.onNodeWithTag("desktop_back_color_hex").performTextReplacement("#804488CC")
        compose.runOnIdle { assertEquals(DesktopConfig.backGesturePresetBackground(DesktopConfig.BACK_STYLE_NEON),
            DesktopConfig.read(compose.activity).backGestureBackgroundColor) }
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        openAppearanceRow("desktop_back_arrow")
        compose.onNodeWithTag("desktop_back_color_hex").performTextReplacement("#12345")
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.onNodeWithTag("desktop_back_color_error").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertEquals(DesktopConfig.backGesturePresetArrow(DesktopConfig.BACK_STYLE_NEON),
            DesktopConfig.read(compose.activity).backGestureArrowColor) }
        compose.onNodeWithTag("desktop_back_color_hex").performTextReplacement("44AACC")
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.runOnIdle {
            val saved = DesktopConfig.read(compose.activity)
            assertEquals(DesktopConfig.BACK_STYLE_NEON, saved.backGestureStyle)
            assertEquals(0x804488CC.toInt(), saved.backGestureBackgroundColor)
            assertEquals(0xFF44AACC.toInt(), saved.backGestureArrowColor)
            assertEquals(DesktopConfig.ACTION_SCREENSHOT, saved.gestureAction(DesktopConfig.GESTURE_BACK_HOLD))
        }
    }

    @Test fun nativeAppearanceColorEditActivatesClassicAndNativePresetRestoresDefaults() {
        openAppearanceRow("desktop_back_background")
        compose.onNodeWithTag("desktop_back_color_hex").performTextReplacement("#40223344")
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.runOnIdle {
            val saved = DesktopConfig.read(compose.activity)
            assertEquals(DesktopConfig.BACK_STYLE_CLASSIC, saved.backGestureStyle)
            assertEquals(0x40223344, saved.backGestureBackgroundColor)
        }
        openAppearanceRow("desktop_back_style")
        chooseBackStyle(DesktopConfig.BACK_STYLE_NATIVE)
        compose.runOnIdle { assertEquals(DesktopConfig.defaults(), DesktopConfig.read(compose.activity)) }
    }

    @Test fun rainbowPresetIsSelectableAsTheSixthChoiceAndKeepsHoldAction() {
        compose.runOnIdle {
            DesktopConfig.save(compose.activity, DesktopConfig.defaults()
                .withGesture(DesktopConfig.GESTURE_BACK_HOLD, DesktopConfig.ACTION_SCREENSHOT))
            page().refresh()
        }
        openAppearanceRow("desktop_back_style")
        chooseBackStyle(DesktopConfig.BACK_STYLE_RAINBOW)
        compose.runOnIdle {
            val saved = DesktopConfig.read(compose.activity)
            assertEquals(DesktopConfig.BACK_STYLE_RAINBOW, saved.backGestureStyle)
            assertEquals(0xD94F6BEA.toInt(), saved.backGestureBackgroundColor)
            assertEquals(0xFFFFFFFF.toInt(), saved.backGestureArrowColor)
            assertEquals(DesktopConfig.ACTION_SCREENSHOT,
                saved.gestureAction(DesktopConfig.GESTURE_BACK_HOLD))
        }
        openAppearanceRow("desktop_back_background")
        compose.onNodeWithTag("desktop_back_color_hex").performTextReplacement("#804477CC")
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.runOnIdle {
            val saved = DesktopConfig.read(compose.activity)
            assertEquals(DesktopConfig.BACK_STYLE_RAINBOW, saved.backGestureStyle)
            assertEquals(0x804477CC.toInt(), saved.backGestureBackgroundColor)
            assertEquals(DesktopConfig.ACTION_SCREENSHOT,
                saved.gestureAction(DesktopConfig.GESTURE_BACK_HOLD))
        }
        openAppearanceRow("desktop_back_style")
        compose.onNodeWithTag("desktop_back_style_list").performScrollToNode(
            hasTestTag("desktop_back_style_5"))
        compose.onNodeWithTag("desktop_back_style_5").assertIsSelected()
    }

    @Test fun appSearchKeepsFrozenApplicationsAndSavesTheFilteredTarget() {
        install("test.alpha", "普通应用")
        install("test.frozen", "冻结应用")
        compose.runOnIdle { compose.activity.packageManager.setApplicationEnabledSetting("test.frozen",
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER, 0) }
        chooseAction(DesktopConfig.ACTION_LAUNCH_APP)
        compose.onNodeWithTag("desktop_editor_app").performClick()
        awaitApp("test.frozen")
        compose.onNodeWithTag("desktop_app_search").performTextInput("  TEST.FROZEN  ")
        compose.onNodeWithTag("desktop_app_test.alpha").assertDoesNotExist()
        compose.onNodeWithTag("desktop_icon_test.frozen", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("desktop_app_test.frozen").performClick()
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.runOnIdle {
            assertEquals("test.frozen|test.frozen.Main", DesktopConfig.read(compose.activity).gestureTarget(2))
            assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
                compose.activity.packageManager.getApplicationEnabledSetting("test.frozen"))
        }
    }

    @Test fun hiddenChoicesSurviveSearchingAndClearing() {
        install("test.alpha", "甲应用")
        install("test.beta", "乙应用")
        compose.onNodeWithTag("desktop_hidden_apps").performClick()
        awaitApp("test.alpha")
        compose.onNodeWithTag("desktop_app_search").performTextInput("test.alpha")
        compose.onNodeWithTag("desktop_app_test.alpha").performClick()
        compose.onNodeWithTag("desktop_app_search").performTextReplacement("test.beta")
        compose.onNodeWithTag("desktop_app_test.beta").performClick()
        compose.onNodeWithTag("desktop_search_clear").performClick()
        compose.onNodeWithTag("desktop_app_search").performTextInput("test.alpha")
        compose.onNodeWithTag("desktop_app_test.alpha").assertIsSelected()
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.runOnIdle { assertEquals(setOf("test.alpha", "test.beta"),
            DesktopConfig.read(compose.activity).hiddenPackages()) }
    }

    @Test fun emptySearchCanBeClearedAndCancelDoesNotSave() {
        install("test.alpha", "甲应用")
        compose.onNodeWithTag("desktop_hidden_apps").performClick()
        awaitApp("test.alpha")
        compose.onNodeWithTag("desktop_app_search").performTextInput("missing.application")
        compose.onNodeWithTag("desktop_search_empty").assertExists()
        compose.onNodeWithTag("desktop_search_clear").performClick()
        compose.onNodeWithTag("desktop_app_search").performTextInput("test.alpha")
        compose.onNodeWithTag("desktop_app_test.alpha").performClick()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.runOnIdle { assertTrue(DesktopConfig.read(compose.activity).hiddenPackages().isEmpty()) }
    }

    @Test fun activitySelectionIncludesPackagesWithoutLauncherAndDisabledExportedActivities() {
        install("test.background", "后台工具", launcher = false, enabled = false)
        chooseAction(DesktopConfig.ACTION_LAUNCH_ACTIVITY)
        compose.onNodeWithTag("desktop_editor_activity_app").performClick()
        awaitApp("test.background")
        compose.onNodeWithTag("desktop_app_search").performTextInput("test.background")
        compose.onNodeWithTag("desktop_app_test.background").performClick()
        compose.onNodeWithTag("desktop_editor_activity").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("desktop_activity_test.background.Main")
            .fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("desktop_activity_test.background.Main").performClick()
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.runOnIdle { assertEquals("test.background|test.background.Main",
            DesktopConfig.read(compose.activity).gestureTarget(2)) }
    }

    @Test fun toggleDependencyPersistsDarkModeChoice() {
        chooseAction(DesktopConfig.ACTION_TOGGLE)
        compose.onNodeWithTag("desktop_editor_toggle").performClick()
        compose.onNodeWithTag("desktop_toggle_list").performScrollToNode(hasTestTag("desktop_toggle_12"))
        compose.onNodeWithTag("desktop_toggle_12").performClick()
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.runOnIdle { assertEquals(12, DesktopConfig.read(compose.activity).gestureToggle(2)) }
    }

    @Test fun incompleteAppTargetCannotBeSaved() {
        chooseAction(DesktopConfig.ACTION_LAUNCH_APP)
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
        compose.onNodeWithTag("desktop_editor_app").assertExists()
        compose.runOnIdle { assertEquals(DesktopConfig.ACTION_NATIVE,
            DesktopConfig.read(compose.activity).gestureAction(2)) }
    }

    @Test fun exportsMiuixDesktopAndApplicationSheet() {
        install("test.visible", "应用示例")
        val folder = File("build/reports/desktop-miuix").apply { mkdirs() }
        save("desktop.png", folder, captureView(compose.activity.window.decorView))
        compose.onNodeWithTag("desktop_hidden_apps").performClick()
        awaitApp("test.visible")
        compose.onNodeWithTag("desktop_app_search").performTextInput("test.visible")
        save("applications.png", folder, captureView(ShadowDialog.getLatestDialog().window!!.decorView))
    }

    private fun captureView(view: View): Bitmap {
        lateinit var bitmap: Bitmap
        compose.runOnIdle {
            assertTrue(view.width > 0 && view.height > 0)
            bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
        }
        return bitmap
    }

    private fun save(name: String, folder: File, bitmap: Bitmap) {
        File(folder, name).outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }
    private fun page(): DesktopSettingsPage = MainActivity::class.java.getDeclaredField("desktopSettingsPage")
        .apply { isAccessible = true }.get(compose.activity) as DesktopSettingsPage
    private fun gestureEditor() = compose.onNodeWithTag("desktop_gesture_2").performScrollTo().performClick()
    private fun backHoldEditor() = compose.onNodeWithTag("desktop_gesture_10").performScrollTo().performClick()
    private fun setBackHoldThresholds(distanceDp: Int, delayMs: Int) {
        compose.runOnIdle {
            DesktopConfig.save(compose.activity, DesktopConfig.defaults().withBackHoldThresholds(distanceDp, delayMs))
            page().refresh()
        }
    }
    private fun openBackHoldThreshold(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
    private fun editBackHoldDistance(value: String) {
        openBackHoldThreshold("desktop_back_hold_distance")
        if (compose.onAllNodesWithTag("desktop_back_hold_threshold_input").fetchSemanticsNodes().isEmpty()) {
            compose.onNodeWithTag("desktop_back_hold_distance_system").performClick()
        }
        compose.onNodeWithTag("desktop_back_hold_threshold_input").performTextReplacement(value)
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
    }
    private fun editBackHoldDelay(value: String) {
        openBackHoldThreshold("desktop_back_hold_delay")
        compose.onNodeWithTag("desktop_back_hold_threshold_input").performTextReplacement(value)
        compose.onNodeWithTag("desktop_sheet_confirm").performClick()
    }
    private fun openAppearanceRow(tag: String) {
        compose.onNodeWithTag("desktop_page").performScrollToNode(hasTestTag(tag))
        compose.onNodeWithTag(tag).performScrollTo().performClick()
    }
    private fun chooseBackStyle(style: Int) {
        val tag = "desktop_back_style_$style"
        compose.onNodeWithTag("desktop_back_style_list").performScrollToNode(hasTestTag(tag))
        compose.onNodeWithTag(tag).performScrollTo().performClick()
    }
    private fun chooseAction(action: Int) {
        gestureEditor()
        compose.onNodeWithTag("desktop_editor_action").performClick()
        compose.onNodeWithTag("desktop_action_list").performScrollToNode(hasTestTag("desktop_action_$action"))
        compose.onNodeWithTag("desktop_action_$action").performClick()
    }
    private fun awaitApp(packageName: String) {
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("desktop_app_$packageName")
            .fetchSemanticsNodes().isNotEmpty() }
    }
    private fun install(packageName: String, label: String, launcher: Boolean = true, enabled: Boolean = true,
                        exported: Boolean = true) {
        compose.runOnIdle {
            val app = ApplicationInfo().apply {
                this.packageName = packageName
                this.enabled = true
                flags = ApplicationInfo.FLAG_INSTALLED
                nonLocalizedLabel = label
            }
            val target = ActivityInfo().apply {
                this.packageName = packageName
                name = "$packageName.Main"
                applicationInfo = app
                nonLocalizedLabel = label
                this.enabled = enabled
                this.exported = exported
            }
            val info = PackageInfo().apply { this.packageName = packageName; applicationInfo = app }
            val manager = Shadows.shadowOf(compose.activity.packageManager)
            manager.installPackage(info)
            manager.addOrUpdateActivity(target)
            if (launcher) manager.addIntentFilterForActivity(ComponentName(packageName, target.name),
                IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        }
    }
}
