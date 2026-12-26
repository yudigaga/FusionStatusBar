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
class SceneEditorFlowTest {
    @get:Rule(order = 0) val configuration = FusionTestConfigRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    private fun settle() {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    @Test fun editedRuleAndGestureSurviveTheTwoSheetsWithoutReplacingTheDefault() {
        compose.waitUntil(10_000) { compose.activity.settingsLoaded() }
        val a = compose.activity
        compose.runOnIdle { SceneEditor.gestures(a) }
        settle()
        compose.onNodeWithTag("status_gesture_lock").performClick()
        compose.onNodeWithTag("status_gesture_slide").performClick()
        compose.onNodeWithTag("miuix_sheet_confirm").performClick()
        settle()
        compose.runOnIdle {
            assertTrue(a.sceneBase().scenes.doubleTapLock)
            assertTrue(a.sceneBase().scenes.swipeBrightness)
            SceneEditor.rules(a)
        }
        settle()
        compose.onNodeWithTag("scene_add").performClick()
        settle()
        compose.onAllNodesWithText(a.getString(R.string.layout_title)).onLast().performScrollTo().performClick()
        settle()
        compose.onNodeWithTag("miuix_choice_2").performClick()
        settle()
        compose.onAllNodesWithTag("miuix_sheet_confirm").onLast().performClick()
        settle()
        compose.onNodeWithTag("scene_0").assertExists()
        compose.runOnIdle { assertTrue(a.sceneBase().scenes.rules.isEmpty()) }
        compose.onNodeWithTag("miuix_sheet_confirm").performClick()
        settle()
        compose.runOnIdle {
            val base = a.sceneBase()
            assertFalse(base.doubleRow)
            assertTrue(base.scenes.doubleTapLock)
            assertEquals(1, base.scenes.rules.size)
            assertTrue(base.scenes.select(SceneConfig.Environment("test.app", "", 20, 1)).apply(base).doubleRow)
        }
    }
}
