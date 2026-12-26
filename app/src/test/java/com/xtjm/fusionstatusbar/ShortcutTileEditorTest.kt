package com.xtjm.fusionstatusbar

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "zh-rCN-w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShortcutTileEditorTest {
    @get:Rule(order = 0) val configuration = FusionTestConfigRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    @Test fun addAndDuplicateKeepDistinctIdsAndUndoAsOneStep() {
        compose.waitUntil(10_000) { compose.activity.settingsLoaded() }
        val activity = compose.activity
        compose.runOnIdle { activity.editTileAction(null, null, false) }
        settle()
        compose.onNodeWithTag("shortcut_gesture_0").performScrollTo().performClick()
        settle()
        compose.onNodeWithText(activity.getString(R.string.shortcut_tile_preset)).performClick()
        settle()
        compose.onNodeWithText(activity.getString(R.string.desktop_action_notifications)).performClick()
        settle()
        compose.onNodeWithTag("shortcut_name").performScrollTo().performTextReplacement("查看通知")
        compose.onNodeWithTag("miuix_sheet_confirm").performClick()
        settle()
        val first = compose.runOnIdle {
            val bindings = ShortcutTileConfig.read(activity.controlCenterSettings().shortcutActions)
            val id = bindings.keys.single()
            assertEquals("查看通知", bindings.getValue(id).name())
            assertEquals(DesktopConfig.ACTION_NOTIFICATIONS, bindings.getValue(id).single().type())
            assertTrue(activity.currentGridPlan().mode(activity.editorSession().compact()).items.any { it.id == id })
            activity.editTileAction(id, id, true)
            id
        }
        settle()
        compose.onNodeWithTag("shortcut_name").performScrollTo().performTextReplacement("另一处")
        compose.onNodeWithTag("miuix_sheet_confirm").performClick()
        settle()
        compose.runOnIdle {
            val bindings = ShortcutTileConfig.read(activity.controlCenterSettings().shortcutActions)
            assertEquals(2, bindings.size)
            assertEquals("查看通知", bindings.getValue(first).name())
            assertEquals("另一处", bindings.values.single { it.name() != "查看通知" }.name())
            assertTrue(activity.editorSession().undo())
            assertEquals(setOf(first), ShortcutTileConfig.read(activity.controlCenterSettings().shortcutActions).keys)
            assertTrue(FusionConfigStore.read(activity).controlCenter.shortcutActions.isEmpty())
        }
    }

    private fun settle() { compose.waitForIdle(); compose.mainClock.advanceTimeBy(1000); compose.waitForIdle() }
}
