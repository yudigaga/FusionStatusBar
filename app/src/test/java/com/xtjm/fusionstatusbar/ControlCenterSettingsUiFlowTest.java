package com.xtjm.fusionstatusbar;

import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.SeekBar;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.Shadows;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "zh-rCN-w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ControlCenterSettingsUiFlowTest {
    @org.junit.Rule public final androidx.compose.ui.test.junit4.ComposeTestRule compose = MiuixTestActions.rule();

    private Dialog latestDialog() { compose.waitForIdle(); return MiuixTestWindows.latest(); }
    @Test public void aboutSectionShowsRepositoryAndMiuixCreditLinks() throws Exception {
        launchOverview();
        MiuixTestActions.click(compose, "navigation_5");
        assertTrue(MiuixTestActions.exists(compose, "项目仓库"));
        assertTrue(MiuixTestActions.exists(compose, "FusionStatusBar"));
        assertEquals(1, texts(activity.getWindow().getDecorView(),
                activity.getString(R.string.about_project_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)).size());
        assertTrue(MiuixTestActions.exists(compose, activity.getString(R.string.about_miuix_credit)));
        assertEquals(1, texts(activity.getWindow().getDecorView(), "https://github.com/yudigaga/FusionStatusBar").size());
        assertEquals(1, texts(activity.getWindow().getDecorView(), activity.getString(R.string.about_miuix_summary)).size());
    }

    private void launchOverview() throws Exception {
        FusionConfigStore.write(RuntimeEnvironment.getApplication(), FusionConfig.defaults());
        controller = Robolectric.buildActivity(MainActivity.class).setup().visible();
        activity = controller.get();
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
        while (!activity.settingsLoaded() && System.nanoTime() < deadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
            Thread.sleep(5);
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertTrue(activity.settingsLoaded());
        assertEquals(View.VISIBLE, ((LinearLayout[]) field("pages"))[0].getVisibility());
    }


    @Test public void addPopupUsesTheExistingRoundedBottomSheet() throws Exception {
        launch();
        String before = activity.editorSession().draft().layoutPlan;
        texts(activity.getWindow().getDecorView(), activity.getString(R.string.editor_add)).get(0).performClick();
        Dialog dialog = latestDialog();
        assertNotNull(dialog);
        assertTrue(MiuixTestActions.exists(compose, "取消"));
        assertTrue(dialog.getWindow().getDecorView().getHeight() > 0);
        assertFalse("Tile choices use the same shell as the existing settings pages", dialog instanceof AlertDialog);
        dialog.cancel();
        assertEquals(before, activity.editorSession().draft().layoutPlan);
    }

    @Test public void freshAddCatalogOffersTheModuleOwned5gComponent() throws Exception {
        launch();
        java.lang.reflect.Method available = MainActivity.class.getDeclaredMethod(
                "availableControlGridSpecs");
        available.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<String> specs = (List<String>) available.invoke(activity);

        assertTrue(specs.contains(ControlCenterComponentSpec.FIVE_G));
        assertFalse(specs.contains("custom_5g"));
        assertEquals("5G", activity.tileLabel(ControlCenterComponentSpec.FIVE_G));
    }

    @Test public void morePopupUsesTheExistingSettingsSheet() throws Exception {
        LinearLayout page = launch();
        texts(page, "更多 ···").get(0).performClick();
        Dialog dialog = latestDialog();
        assertNotNull("More actions must use the settings sheet instead of an OEM popup", dialog);
        assertTrue(MiuixTestActions.exists(compose, "取消"));
        assertTrue(dialog.getWindow().getDecorView().getHeight() > 0);
        dialog.cancel();
        assertFalse(activity.editorSession().isDirty());
    }

    private ActivityController<MainActivity> controller;
    private MainActivity activity;
    private int fixtureEdits;

    @Before public void isolateApplicationRepository() throws Exception {
        // Robolectric replaces Application between methods while ordinary static fields survive.
        Field repository = FusionConfigRepository.class.getDeclaredField("application");
        repository.setAccessible(true);
        repository.set(null, null);
    }

    private LinearLayout launch() throws Exception {
        ControlCenterLayoutPlan plan = ControlCenterLayoutPlan.of(
                new ControlCenterLayoutPlan.Mode(5, Collections.emptyList()),
                new ControlCenterLayoutPlan.Mode(3, Collections.emptyList())).forPublication(false);
        FusionConfigStore.write(RuntimeEnvironment.getApplication(), FusionConfig.defaults()
                .withControlCenter(ControlCenterConfig.defaults().withLayoutPlan(plan.encode())));
        controller = Robolectric.buildActivity(MainActivity.class).setup().visible();
        activity = controller.get();
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
        while ((!activity.settingsLoaded() || (boolean) field("controlCenterAppTilesLoading")) && System.nanoTime() < deadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
            Thread.sleep(5);
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertFalse((boolean) field("controlCenterAppTilesLoading"));
        assertTrue(activity.settingsLoaded());
        LinearLayout page = ((LinearLayout[]) field("pages"))[3];
        // Exercise the visible navigation entry rather than only the private page field.
        findDescription(activity.getWindow().getDecorView(), "控制中心").performClick();
        assertEquals(View.VISIBLE, page.getVisibility());
        return page;
    }

    @After public void close() {
        if (controller != null) controller.pause().stop().destroy();
    }

    @Test public void coldStartKeepsLegacyLayoutCoveredUntilOverviewIsReady() throws Exception {
        FusionConfigStore.write(RuntimeEnvironment.getApplication(), FusionConfig.defaults());
        controller = Robolectric.buildActivity(MainActivity.class).create();
        activity = controller.get();

        View content = activity.findViewById(android.R.id.content);
        assertEquals(View.VISIBLE, content.getVisibility());
        assertFalse(activity.settingsLoaded());
        View startup = (View) field("startupOverlay");
        assertEquals(View.VISIBLE, startup.getVisibility());
        assertNotNull(findDescription(startup, "正在加载设置"));
        assertSame(startup, ((ViewGroup) content).getChildAt(((ViewGroup) content).getChildCount() - 1));

        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
        while (!activity.settingsLoaded() && System.nanoTime() < deadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
            Thread.sleep(5);
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper();

        assertTrue(activity.settingsLoaded());
        assertEquals(View.VISIBLE, content.getVisibility());
        assertNull(startup.getParent());
        assertEquals(0, field("selectedPage"));
        assertEquals(View.VISIBLE, ((LinearLayout[]) field("pages"))[0].getVisibility());
        assertEquals(View.GONE, ((LinearLayout[]) field("pages"))[1].getVisibility());
    }

    @Test public void activityRestoredFromBackgroundStartsOnOverview() throws Exception {
        launch();
        findDescription(activity.getWindow().getDecorView(), "状态栏").performClick();
        assertEquals(View.VISIBLE, ((LinearLayout[]) field("pages"))[1].getVisibility());

        android.os.Bundle state = new android.os.Bundle();
        controller.saveInstanceState(state).pause().stop().destroy();
        controller = Robolectric.buildActivity(MainActivity.class).create(state).start().resume().visible();
        activity = controller.get();
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
        while (!activity.settingsLoaded() && System.nanoTime() < deadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
            Thread.sleep(5);
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper();

        assertTrue(activity.settingsLoaded());
        LinearLayout[] pages = (LinearLayout[]) field("pages");
        assertEquals(View.VISIBLE, pages[0].getVisibility());
        assertEquals(View.GONE, pages[1].getVisibility());
        assertEquals(0, field("selectedPage"));
    }

    @Test public void selectedCanvasSummaryUsesItsOwnColumns() throws Exception {
        launch();
        TextView summary = (TextView) field("controlCenterSummary");
        assertTrue(summary.getText().toString().startsWith("5 列"));
        ((Button) field("controlCenterCompactModeButton")).performClick();
        assertTrue(summary.getText().toString().startsWith("3 列"));
        assertTrue(((TextView) field("controlCenterCanvasSummary")).getText()
                .toString().startsWith("紧凑布局 · 3 列"));
        ((Button) field("controlCenterRegularModeButton")).performClick();
        assertTrue(summary.getText().toString().startsWith("5 列"));
    }

    @Test public void enableSwitchEditsDraftUntilPush() throws Exception {
        launch();
        Switch toggle = (Switch) field("controlCenterEnabledSwitch");
        Button push = (Button) field("controlCenterPushButton");
        assertFalse(toggle.isChecked());
        assertFalse(push.isEnabled());
        toggle.performClick();
        assertTrue(activity.editorSession().draft().enabled);
        assertFalse(FusionConfigStore.read(activity).controlCenter.enabled);
        assertTrue(push.isEnabled());
        assertEquals("推送修改", push.getText().toString());
    }

    @Test public void consolidatedAppearanceDialogHasOnlyEffectiveSettings() throws Exception {
        LinearLayout page = launch();
        assertEquals(1, texts(page, "布局与外观").size());
        findDescription(page, "布局与外观").performClick();
        Dialog dialog = latestDialog();
        assertNotNull(dialog);
        assertTrue(dialog.isShowing());
        View dialogContent = dialog.getWindow().getDecorView();
        assertTrue(texts(dialogContent, "磁贴风格").isEmpty());
        for (String label : new String[] {"画布列数", "隐藏日期", "隐藏运营商", "全局容器背景", "折射强度", "全局描边", "描边粗细", "内容缩放", "默认圆角", "项目间距", "背景模糊", "卡片模糊", "磁贴模糊"}) {
            assertEquals(label, 1, texts(dialogContent, label).size());
        }
        assertEquals(0, texts(page, "控制中心设置").size());
    }

    @Test public void hideEditButtonChangesOnlyTheDraftUntilPush() throws Exception {
        LinearLayout page = launch();
        findDescription(page, "布局与外观").performClick();
        View sheet = latestDialog().getWindow().getDecorView();
        String title = activity.getString(R.string.cc_hide_edit_button);
        assertEquals(1, texts(sheet, title).size());
        assertEquals(1, texts(sheet, activity.getString(R.string.cc_hide_edit_button_summary)).size());
        Switch toggle = (Switch) findDescription(sheet, title);
        assertFalse(toggle.isChecked());
        toggle.performClick();
        assertTrue(activity.editorSession().draft().hideEditButton);
        assertFalse(FusionConfigStore.read(activity).controlCenter.hideEditButton);
        assertTrue(((Button) field("controlCenterPushButton")).isEnabled());
        toggle.performClick();
        assertFalse(activity.editorSession().draft().hideEditButton);
    }

    @Test public void columnAdjustmentEditsOnlySelectedCanvasDraft() throws Exception {
        LinearLayout page = launch();
        ((Button) field("controlCenterCompactModeButton")).performClick();
        findDescription(page, "布局与外观").performClick();
        Dialog dialog = latestDialog();
        View columnRow = (View) texts(dialog.getWindow().getDecorView(), "画布列数")
                .get(0).getParent().getParent();
        SeekBar columns = findSeekBar(columnRow);
        assertNotNull(columns);
        // Dispatch a user-origin progress change through the widget's installed listener.
        columns.setProgress(1);
        Shadows.shadowOf(columns).getOnSeekBarChangeListener().onProgressChanged(columns, 1, true);
        ControlCenterLayoutPlan draft = ControlCenterLayoutPlan.decode(
                activity.editorSession().draft().layoutPlan);
        assertEquals(4, draft.compact.columns);
        assertEquals(5, draft.regular.columns);
        assertEquals(3, ControlCenterLayoutPlan.decode(
                FusionConfigStore.read(activity).controlCenter.layoutPlan).compact.columns);
        assertTrue(((TextView) field("controlCenterSummary")).getText().toString().startsWith("4 列"));
        assertTrue(((Button) field("controlCenterPushButton")).isEnabled());
    }

    @Test public void globalSurfaceSelectionUsesUndoableDraftAndRequiresPush() throws Exception {
        LinearLayout page = launch();
        String plan = activity.editorSession().draft().layoutPlan;
        findDescription(page, "布局与外观").performClick();
        Dialog dialog = latestDialog();
        View selector = findDescription(dialog.getWindow().getDecorView(), "全局容器背景");
        assertNotNull(selector);
        selector.performClick();
        findDescription(selector, "深色").performClick();
        assertEquals(ControlCenterSurface.DARK, activity.editorSession().draft().surface);
        assertEquals(ControlCenterSurface.DEFAULT, FusionConfigStore.read(activity).controlCenter.surface);
        assertEquals(plan, activity.editorSession().draft().layoutPlan);
        assertTrue(activity.editorSession().isDirty());
        assertTrue(activity.editorSession().canUndo());
        assertTrue(activity.editorSession().undo());
        assertEquals(ControlCenterSurface.DEFAULT, activity.editorSession().draft().surface);
    }

    @Test public void unifiedGlassSlidersFollowTheHighlightSwitchAndEditOnlyTheDraft() throws Exception {
        LinearLayout page = launch();
        findDescription(page, "布局与外观").performClick();
        View root = latestDialog().getWindow().getDecorView();
        var styles = (SettingsChoiceSelector) findDescription(root, "全局容器背景");
        Switch toggle = (Switch) findDescription(root, "统一高光玻璃");
        var section = (View) toggle.getParent().getParent();
        assertEquals(View.GONE, section.getVisibility());
        styles.optionView(ControlCenterSurface.HIGHLIGHT_GLASS.ordinal()).performClick();
        assertEquals(View.VISIBLE, section.getVisibility());
        assertFalse(toggle.isChecked());
        MiuixControls.Range base = (MiuixControls.Range) findDescription(root, "玻璃底色强度");
        MiuixControls.Range tint = (MiuixControls.Range) findDescription(root, "开启状态染色强度");
        MiuixControls.Range edge = (MiuixControls.Range) findDescription(root, "边缘高光强度");
        var levels = (View) base.getParent().getParent();
        assertEquals(View.GONE, levels.getVisibility());
        toggle.performClick();
        assertEquals(View.VISIBLE, levels.getVisibility());
        assertEquals(10, base.getValue());
        assertEquals(12, tint.getValue());
        assertEquals(100, edge.getValue());
        assertEquals(200, edge.getMax());
        base.changeFromUi(5);
        tint.changeFromUi(0);
        edge.changeFromUi(175);
        var draft = activity.editorSession().draft();
        assertTrue(draft.usesUnifiedGlass());
        assertEquals(5, draft.glassBasePercent);
        assertEquals(0, draft.glassTintPercent);
        assertEquals(175, draft.glassEdgePercent);
        assertFalse(FusionConfigStore.read(activity).controlCenter.unifiedGlass);
        styles.optionView(ControlCenterSurface.SOFT_GLASS.ordinal()).performClick();
        assertEquals(View.GONE, section.getVisibility());
        assertFalse(activity.editorSession().draft().usesUnifiedGlass());
        styles.optionView(ControlCenterSurface.HIGHLIGHT_GLASS.ordinal()).performClick();
        assertTrue(activity.editorSession().draft().usesUnifiedGlass());
        toggle.performClick();
        assertEquals(View.GONE, levels.getVisibility());
        assertFalse(activity.editorSession().draft().usesUnifiedGlass());
        assertEquals(175, activity.editorSession().draft().glassEdgePercent);
        assertTrue(activity.editorSession().undo());
        assertTrue(ControlCenterEditorSession.sameConfig(draft, activity.editorSession().draft()));
    }

    @Test public void refractionSliderFollowsEachGlassStyleWithoutChangingSamplingOrAddingHistory() throws Exception {
        LinearLayout page = launch();
        findDescription(page, "布局与外观").performClick();
        View root = latestDialog().getWindow().getDecorView();
        var styles = (SettingsChoiceSelector) findDescription(root, "全局容器背景");
        View row = (View) texts(root, "折射强度").get(0).getParent().getParent();
        var slider = (MiuixControls.Range) findSeekBar(row);
        assertFalse(slider.isEnabled());
        assertEquals(200, slider.getMax());
        int changes = historyCount();
        ControlCenterSurface[] glass = {ControlCenterSurface.SOFT_GLASS, ControlCenterSurface.HIGHLIGHT_GLASS,
                ControlCenterSurface.ADAPTIVE_GLASS};
        int[] amounts = {0, 200, 73};
        for (int i = 0; i < glass.length; i++) {
            styles.optionView(glass[i].ordinal()).performClick();
            assertEquals(++changes, historyCount());
            assertTrue(slider.isEnabled());
            assertEquals(100, slider.getValue());
            assertEquals(1, texts(row, "100%").size());
            slider.changeFromUi(amounts[i]);
            assertEquals(++changes, historyCount());
            assertEquals(amounts[i], activity.editorSession().draft().refractionPercent());
            assertFalse(activity.editorSession().draft().sampleGlassBackdrop);
        }
        styles.optionView(ControlCenterSurface.ICE.ordinal()).performClick();
        assertFalse(slider.isEnabled());
        slider.changeFromUi(50);
        assertEquals(++changes, historyCount());
        for (int i = 0; i < glass.length; i++) {
            styles.optionView(glass[i].ordinal()).performClick();
            assertEquals(++changes, historyCount());
            assertEquals(amounts[i], slider.getValue());
            assertEquals(1, texts(row, amounts[i] + "%").size());
            assertEquals(amounts[i], activity.editorSession().draft().refractionPercent());
            assertEquals(100, FusionConfigStore.read(activity).controlCenter.withSurface(glass[i]).refractionPercent());
        }
    }

    @Test public void backdropSamplingRequiresAnExplicitGlassDraftEdit() throws Exception {
        LinearLayout page = launch();
        findDescription(page, "布局与外观").performClick();
        View root = latestDialog().getWindow().getDecorView();
        var styles = (SettingsChoiceSelector) findDescription(root, "全局容器背景");
        ViewGroup row = (ViewGroup) texts(root, "展开时采样背景").get(0).getParent().getParent();
        Switch sample = (Switch) row.getChildAt(1);
        assertFalse(sample.isEnabled());
        assertFalse(sample.isChecked());
        for (ControlCenterSurface style : new ControlCenterSurface[] {
                ControlCenterSurface.SOFT_GLASS, ControlCenterSurface.HIGHLIGHT_GLASS,
                ControlCenterSurface.ADAPTIVE_GLASS}) {
            styles.optionView(style.ordinal()).performClick();
            assertTrue(sample.isEnabled());
            assertFalse(activity.editorSession().draft().sampleGlassBackdrop);
        }
        sample.setChecked(true);
        assertTrue(activity.editorSession().draft().sampleGlassBackdrop);
        assertFalse(FusionConfigStore.read(activity).controlCenter.sampleGlassBackdrop);
        styles.optionView(ControlCenterSurface.ICE.ordinal()).performClick();
        assertFalse(sample.isEnabled());
        styles.optionView(ControlCenterSurface.SOFT_GLASS.ordinal()).performClick();
        assertTrue(sample.isChecked());
        sample.setChecked(false);
        assertFalse(activity.editorSession().draft().sampleGlassBackdrop);
    }

    @Test public void transparentStylePausesContainerBlurControlsAndGlobalBorderEditsTheDraft() throws Exception {
        LinearLayout page = launch();
        activity.updateControlCenterDraft(activity.editorSession().draft().withBlur(35, 60, 85));
        findDescription(page, "布局与外观").performClick();
        View root = latestDialog().getWindow().getDecorView();
        SettingsChoiceSelector styles = (SettingsChoiceSelector) findDescription(root, "全局容器背景");
        SeekBar background = findSeekBar((View) texts(root, "背景模糊").get(0).getParent().getParent());
        SeekBar card = findSeekBar((View) texts(root, "卡片模糊").get(0).getParent().getParent());
        SeekBar tile = findSeekBar((View) texts(root, "磁贴模糊").get(0).getParent().getParent());
        assertTrue(background.isEnabled()); assertTrue(card.isEnabled()); assertTrue(tile.isEnabled());
        styles.optionView(ControlCenterSurface.CLEAR.ordinal()).performClick();
        assertEquals(ControlCenterSurface.CLEAR, activity.editorSession().draft().surface);
        assertTrue(background.isEnabled()); assertFalse(card.isEnabled()); assertFalse(tile.isEnabled());
        assertEquals(35, activity.editorSession().draft().backgroundBlur);
        assertEquals(60, activity.editorSession().draft().cardBlur);
        assertEquals(85, activity.editorSession().draft().tileBlur);
        styles.optionView(ControlCenterSurface.ICE.ordinal()).performClick();
        assertTrue(card.isEnabled()); assertTrue(tile.isEnabled());

        ViewGroup borderRow = (ViewGroup) texts(root, "全局描边").get(0).getParent().getParent();
        Switch border = (Switch) borderRow.getChildAt(1);
        SeekBar width = findSeekBar((View) texts(root, "描边粗细").get(0).getParent().getParent());
        assertFalse(border.isChecked()); assertFalse(width.isEnabled());
        border.setChecked(true);
        assertTrue(width.isEnabled());
        width.setProgress(2);
        Shadows.shadowOf(width).getOnSeekBarChangeListener().onProgressChanged(width, 2, true);
        assertTrue(activity.editorSession().draft().borderEnabled);
        assertEquals(3, activity.editorSession().draft().borderWidthDp);
        assertEquals(ControlCenterSurface.ICE, activity.editorSession().draft().surface);
        assertFalse(FusionConfigStore.read(activity).controlCenter.borderEnabled);
        assertEquals(ControlCenterSurface.DEFAULT, FusionConfigStore.read(activity).controlCenter.surface);
    }

    @Test public void addAndMoreEntriesExposeDistinctActions() throws Exception {
        LinearLayout page = launch();
        texts(page, activity.getString(R.string.editor_add)).get(0).performClick();
        Dialog add = latestDialog();
        assertNotNull(add);
        assertTrue(choiceList(add).getAdapter().getCount() > 2);
        assertEquals("组合卡片 · 将两个磁贴合并", choiceList(add).getAdapter().getItem(0));
        assertEquals("空白组合卡", choiceList(add).getAdapter().getItem(1));
        assertFalse(choiceList(add).getAdapter().getItem(2).toString().startsWith("系统快捷开关 · "));
        assertFalse(choiceList(add).getAdapter().getItem(2).toString().startsWith("应用快捷开关 · "));
        add.dismiss();
        texts(page, "更多 ···").get(0).performClick();
        Dialog more = latestDialog();
        assertNotNull(more);
        android.widget.ListAdapter actions = choiceList(more).getAdapter();
        assertEquals(4, actions.getCount());
        assertEquals("全局磁贴开关", actions.getItem(0));
        assertEquals("清空当前画布", actions.getItem(1));
        assertEquals("恢复原生布局", actions.getItem(2));
        assertEquals(activity.getString(R.string.editor_layout_presets), actions.getItem(3));
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void addTileRowsRenderReadableGlyphsInLightMode() throws Exception {
        assertAddTileGlyphContrast(android.graphics.Color.WHITE, android.graphics.Color.WHITE);
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "zh-rCN-w360dp-h800dp-night-mdpi")
    public void addTileRowsRenderReadableGlyphsInDarkMode() throws Exception {
        assertAddTileGlyphContrast(android.graphics.Color.BLACK, 0xff1c1c1e);
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void addTileRowsPreferCapturedArtworkOverApplicationFallback() throws Exception {
        launch();
        String spec = installTileChoiceFixture(android.graphics.Color.BLUE);
        ControlCenterCapturedStyle style = new ControlCenterCapturedStyle(
                ControlCenterLayoutPlan.Shape.CIRCLE, 0, 1, "测试磁贴", "", -1,
                tileChoiceGlyph(android.graphics.Color.RED));
        String encoded = android.util.Base64.encodeToString(spec.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                android.util.Base64.NO_WRAP);
        String capture = new org.json.JSONObject().put("version", 3).put("iconSampling", 2)
                .put("bounds", "v1|360|800|" + encoded + ",0,0,80,80")
                .put("styles", new org.json.JSONObject().put(spec, style.toJson())).toString();
        ((ControlCenterActualEditor) field("controlCenterActualPreview")).setPreview(null, capture);
        Dialog choices = openTileChoices();
        LinearLayout row = (LinearLayout) choiceRow(choices, "测试磁贴 · 测试应用");
        android.graphics.drawable.Drawable icon = ((android.widget.ImageView) row.getChildAt(0)).getDrawable();
        assertTrue(icon instanceof android.graphics.drawable.BitmapDrawable);
        Bitmap bitmap = ((android.graphics.drawable.BitmapDrawable) icon).getBitmap();
        assertEquals(android.graphics.Color.RED, bitmap.getPixel(bitmap.getWidth() / 2, bitmap.getHeight() / 2));
    }

    @Test public void choosingALocalizedHostTilePreservesItsSpecInTheDraft() throws Exception {
        launch();
        String stored = FusionConfigStore.read(activity).controlCenter.layoutPlan;
        @SuppressWarnings("unchecked")
        var catalog = (List<String>) field("controlCenterNativeCatalog");
        catalog.addAll(List.of("dtmdtm", "uwb_shp", "camerahandle", "hearingassisttile"));
        Dialog add = openTileChoices();
        for (String title : List.of("工作台", "一指连", "手柄充电", "耳机辅助收听"))
            assertTrue(choiceIndex(add, title) >= 0);
        int index = choiceIndex(add, "一指连");
        choiceList(add).performItemClick(null, index, index);
        assertEquals("uwb_shp", draftPlan().regular.items.get(0).firstSpec);
        assertEquals(stored, FusionConfigStore.read(activity).controlCenter.layoutPlan);
    }

    @Test public void pairTileChoicesKeepApplicationAndSystemIconsAtTheSameFixedSize() throws Exception {
        launch();
        installTileChoiceFixture(android.graphics.Color.WHITE);
        Dialog add = openTileChoices();
        choiceList(add).performItemClick(null, 0, 0);
        Dialog first = latestDialog();
        assertChoiceIconSize(choiceRow(first, "测试磁贴 · 测试应用"));
        assertChoiceIconSize(choiceRow(first, "Wi-Fi"));
        int selected = choiceIndex(first, "测试磁贴 · 测试应用");
        choiceList(first).performItemClick(null, selected, selected);
        assertChoiceIconSize(choiceRow(latestDialog(), "Wi-Fi"));
    }

    private void assertAddTileGlyphContrast(int sourceColor, int surface) throws Exception {
        launch();
        installTileChoiceFixture(sourceColor);
        Dialog choices = openTileChoices();
        for (String label : new String[] {"Wi-Fi", "测试磁贴 · 测试应用"}) {
            LinearLayout row = (LinearLayout) choiceRow(choices, label);
            assertNotNull(row.getBackground());

            row.measure(View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            row.layout(0, 0, 320, row.getMeasuredHeight());
            android.widget.ImageView icon = (android.widget.ImageView) row.getChildAt(0);
            int expectedSize = Math.round(28 * activity.getResources().getDisplayMetrics().density);
            assertEquals(expectedSize, icon.getWidth());
            assertEquals(expectedSize, icon.getHeight());
            Bitmap rendered = Bitmap.createBitmap(320, row.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(rendered);
            canvas.drawColor(surface);
            row.draw(canvas);
            assertEquals(surface, rendered.getPixel(row.getWidth() - 1, row.getHeight() / 2));
            int visible = 0;
            for (int y = icon.getTop(); y < icon.getBottom(); y++) {
                for (int x = icon.getLeft(); x < icon.getRight(); x++) {
                    int pixel = rendered.getPixel(x, y);
                    if (Math.abs(android.graphics.Color.luminance(pixel)
                            - android.graphics.Color.luminance(surface)) > 0.25f) visible++;
                }
            }
            assertTrue(label + " must show a readable glyph", visible > 20);
            assertEquals(label, ((TextView) row.getChildAt(1)).getText().toString());
            rendered.recycle();
        }
    }

    private String installTileChoiceFixture(int color) throws Exception {
        String spec = "custom(com.example/.tile)";
        Field entries = MainActivity.class.getDeclaredField("controlCenterAppTiles");
        entries.setAccessible(true);
        entries.set(activity, java.util.List.of(new ControlCenterAppTiles.Entry(
                spec, "测试磁贴", "测试应用", tileChoiceGlyph(color))));
        return spec;
    }

    private static Bitmap tileChoiceGlyph(int color) {
        Bitmap bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
        android.graphics.Paint paint = new android.graphics.Paint();
        paint.setColor(color);
        new Canvas(bitmap).drawRect(24, 24, 72, 72, paint);
        return bitmap;
    }

    private Dialog openTileChoices() {
        texts(activity.getWindow().getDecorView(), activity.getString(R.string.editor_add)).get(0).performClick();
        return latestDialog();
    }

    private static int choiceIndex(Dialog dialog, String label) {
        android.widget.ListAdapter adapter = choiceList(dialog).getAdapter();
        for (int i = 0; i < adapter.getCount(); i++) if (label.equals(adapter.getItem(i).toString())) return i;
        throw new AssertionError("Missing tile choice: " + label);
    }

    private static View choiceRow(Dialog dialog, String label) {
        return choiceList(dialog).getAdapter().getView(choiceIndex(dialog, label), null, choiceList(dialog));
    }

    private static android.widget.ListView choiceList(Dialog dialog) {
        android.widget.ListView list = dialog.findViewById(android.R.id.list);
        assertNotNull("A choice sheet exposes one scrolling list", list);
        return list;
    }

    private void assertChoiceIconSize(View row) {
        row.measure(View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.AT_MOST));
        row.layout(0, 0, 320, row.getMeasuredHeight());
        android.widget.ImageView icon = (android.widget.ImageView) ((ViewGroup) row).getChildAt(0);
        assertNotNull(icon.getDrawable());
        int size = Math.round(28 * activity.getResources().getDisplayMetrics().density);
        assertEquals(size, icon.getWidth());
        assertEquals(size, icon.getHeight());
    }

    @Test public void importingCapturedLayoutCanUndoToCompletePreviousDraft() throws Exception {
        launch();
        ControlCenterLayoutPlan previous = ControlCenterLayoutPlan.of(
                new ControlCenterLayoutPlan.Mode(5, Collections.singletonList(
                        ControlCenterLayoutPlan.Item.tile("bt", 2, 1, 1, 1))),
                new ControlCenterLayoutPlan.Mode(3, Collections.singletonList(
                        ControlCenterLayoutPlan.Item.tile("flashlight", 1, 2, 1, 1))))
                .forPublication(false);
        java.lang.reflect.Method apply = MainActivity.class.getDeclaredMethod(
                "applyControlGridPlan", ControlCenterLayoutPlan.class);
        apply.setAccessible(true);
        apply.invoke(activity, previous);
        String beforeImport = activity.editorSession().draft().layoutPlan;
        ControlCenterActualEditor reference = (ControlCenterActualEditor) field("controlCenterActualPreview");
        reference.setPreview(null, "v1|360|800|d2lmaQ==,0,0,100,100");
        java.lang.reflect.Method importLayout = MainActivity.class.getDeclaredMethod("importActualControlCenterDraft");
        importLayout.setAccessible(true);
        importLayout.invoke(activity);
        assertNotEquals(beforeImport, activity.editorSession().draft().layoutPlan);
        assertEquals(2, historyCount());
        ((Button) field("controlCenterUndoButton")).performClick();
        assertEquals(beforeImport, activity.editorSession().draft().layoutPlan);
        assertEquals(1, historyCount());
        assertFalse(FusionConfigStore.read(activity).controlCenter.enabled);
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void exportNarrowLightPage() throws Exception { exportPage("light"); }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "zh-rCN-w360dp-h800dp-night-mdpi")
    public void exportNarrowDarkPage() throws Exception { exportPage("dark"); }

    private void exportPage(String name) throws Exception {
        LinearLayout page = launch();
        ControlCenterLayoutPlan plan = ControlCenterLayoutPlan.of(
                new ControlCenterLayoutPlan.Mode(5, java.util.Arrays.asList(
                        ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 2, 1),
                        ControlCenterLayoutPlan.Item.tile("bt", 2, 0, 1, 1)
                                .withShape(ControlCenterLayoutPlan.Shape.CIRCLE, 0),
                        ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.VOLUME,
                                3, 0, 1, 2))),
                new ControlCenterLayoutPlan.Mode(3, Collections.emptyList())).forPublication(false);
        activity.updateControlCenterDraft(activity.editorSession().draft()
                .withEnabled(true).withLayoutPlan(plan.encode()));
        int width = 328;
        page.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        page.layout(0, 0, width, page.getMeasuredHeight());
        assertTrue(page.getHeight() > 0);
        Bitmap bitmap = Bitmap.createBitmap(width, page.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(name.equals("dark") ? 0xff101113 : 0xfff5f6f8);
        page.draw(canvas);
        File directory = new File("build/reports/control-center-ui");
        assertTrue(directory.isDirectory() || directory.mkdirs());
        try (FileOutputStream out = new FileOutputStream(new File(directory, name + "-360dp.png"))) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out));
        }
        bitmap.recycle();
    }

    private ControlCenterGridEditor prepareOverlayPlan(boolean paired) throws Exception {
        launch();
        ControlCenterLayoutPlan.Item item = paired
                ? ControlCenterLayoutPlan.Item.pair("wifi", "bt", ControlCenterLayoutPlan.Direction.HORIZONTAL, 0, 1, 2, 1)
                : ControlCenterLayoutPlan.Item.tile("wifi", 0, 1, 1, 1);
        ControlCenterLayoutPlan plan = ControlCenterLayoutPlan.of(
                new ControlCenterLayoutPlan.Mode(5, Collections.singletonList(item)),
                new ControlCenterLayoutPlan.Mode(3, Collections.singletonList(
                        ControlCenterLayoutPlan.Item.tile("wifi", 1, 0, 1, 1))));
        activity.updateControlCenterDraft(activity.editorSession().draft()
                .withEnabled(true).withLayoutPlan(plan.encode()));
        ControlCenterGridEditor editor = (ControlCenterGridEditor) field("controlCenterGridEditor");
        layoutEditor(editor);
        fixtureEdits = activity.editorSession().undoCount();
        return editor;
    }
    private int historyCount() { return activity.editorSession().undoCount() - fixtureEdits; }
    private void layoutEditor(ControlCenterGridEditor editor) {
        editor.measure(View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        editor.layout(0, 0, 360, editor.getMeasuredHeight());
    }
    private ControlCenterLayoutPlan draftPlan() throws Exception {
        return ControlCenterLayoutPlan.decode(activity.editorSession().draft().layoutPlan);
    }
    @Test public void overlayRemoveIsOneUndoableDraftEditAndDoesNotSave() throws Exception {
        ControlCenterGridEditor editor = prepareOverlayPlan(false);
        String persisted = FusionConfigStore.read(activity).controlCenter.layoutPlan;
        String before = activity.editorSession().draft().layoutPlan;
        editor.getChildAt(0).performLongClick();
        layoutEditor(editor);
        findDescription(editor, "移除项目").performClick();
        assertEquals(0, draftPlan().regular.items.size());
        assertEquals(1, draftPlan().compact.items.size());
        assertEquals(1, historyCount());
        assertNull(findDescription(editor, "完成画布编辑"));
        assertEquals(persisted, FusionConfigStore.read(activity).controlCenter.layoutPlan);
        ((Button) field("controlCenterUndoButton")).performClick();
        assertEquals(before, activity.editorSession().draft().layoutPlan);
    }
    @Test public void overlayLockHideAndRestoreUseTheExistingDraftOnly() throws Exception {
        ControlCenterGridEditor editor = prepareOverlayPlan(false);
        String persisted = FusionConfigStore.read(activity).controlCenter.layoutPlan;
        editor.getChildAt(0).performLongClick();
        layoutEditor(editor);
        findDescription(editor, "锁定项目").performClick();
        assertTrue(draftPlan().regular.items.get(0).locked);
        assertFalse(findDescription(editor, "移除项目").isEnabled());
        findDescription(editor, "解锁项目").performClick();
        assertFalse(draftPlan().regular.items.get(0).locked);
        findDescription(editor, "隐藏项目").performClick();
        assertTrue(draftPlan().regular.items.get(0).hidden);
        findDescription(editor, "显示项目").performClick();
        assertFalse(draftPlan().regular.items.get(0).hidden);
        assertEquals(4, historyCount());
        assertEquals(persisted, FusionConfigStore.read(activity).controlCenter.layoutPlan);
    }
    @Test public void pairOverlayRotationAndSplitRemainValidAndUndoable() throws Exception {
        ControlCenterGridEditor editor = prepareOverlayPlan(true);
        String persisted = FusionConfigStore.read(activity).controlCenter.layoutPlan;
        editor.getChildAt(0).performLongClick();
        layoutEditor(editor);
        findDescription(editor, "切换组合排列").performClick();
        ControlCenterLayoutPlan.Item pair = draftPlan().regular.items.get(0);
        assertEquals(ControlCenterLayoutPlan.Direction.VERTICAL, pair.direction);
        assertEquals(1, pair.width);
        assertEquals(2, pair.height);
        assertTrue(draftPlan().regular.validate().isEmpty());
        findDescription(editor, "拆分组合卡片").performClick();
        assertEquals(2, draftPlan().regular.items.size());
        assertTrue(draftPlan().regular.validate().isEmpty());
        assertEquals(2, historyCount());
        assertEquals(persisted, FusionConfigStore.read(activity).controlCenter.layoutPlan);
        ((Button) field("controlCenterUndoButton")).performClick();
        assertEquals(ControlCenterLayoutPlan.Type.PAIR, draftPlan().regular.items.get(0).type);
    }
    @Test public void canvasSwitchClearsSelectionEvenForTheSameItemId() throws Exception {
        ControlCenterGridEditor editor = prepareOverlayPlan(false);
        String before = activity.editorSession().draft().layoutPlan;
        editor.getChildAt(0).performLongClick();
        layoutEditor(editor);
        assertNotNull(findDescription(editor, "移除项目"));
        ((Button) field("controlCenterCompactModeButton")).performClick();
        layoutEditor(editor);
        assertNull(findDescription(editor, "移除项目"));
        assertEquals(before, activity.editorSession().draft().layoutPlan);
        assertEquals(0, historyCount());
    }
    @Test public void invalidPlacementCommitDoesNotDirtyUndoOrPersist() throws Exception {
        prepareOverlayPlan(false);
        String before = activity.editorSession().draft().layoutPlan;
        java.lang.reflect.Method commit = MainActivity.class.getDeclaredMethod("commitControlGridGesture",
                String.class, int.class, int.class, int.class, int.class);
        commit.setAccessible(true);
        commit.invoke(activity, "wifi", 5, 0, 1, 1);
        assertEquals(before, activity.editorSession().draft().layoutPlan);
        assertEquals(0, historyCount());
        commit.invoke(activity, "wifi", 1, 1, 1, 1);
        assertEquals(1, draftPlan().regular.items.get(0).x);
        assertEquals(1, historyCount());
        assertTrue(draftPlan().regular.validate().isEmpty());
        assertEquals(1, draftPlan().compact.items.get(0).x);
    }

    @Test public void contentScaleSliderUpdatesTheEditorAndFollowsWallpaperUndo() throws Exception {
        var editor = prepareOverlayPlan(false);
        var parent = editor.getParent();
        findDescription(activity.getWindow().getDecorView(), "布局与外观").performClick();
        Dialog settings = latestDialog();
        View row = (View) texts(settings.getWindow().getDecorView(), "内容缩放").get(0).getParent().getParent();
        SeekBar slider = findSeekBar(row);
        for (int percent : new int[] {70, 130}) {
            slider.setProgress(percent - 70);
            Shadows.shadowOf(slider).getOnSeekBarChangeListener().onProgressChanged(slider, percent - 70, true);
            assertEditorScale(editor, percent / 100f);
        }
        settings.dismiss();
        compose.waitForIdle();
        texts(activity.getWindow().getDecorView(), "壁纸画布").get(0).performClick();
        assertNotSame(parent, editor.getParent());
        assertEditorScale(editor, 1.3f);
        View workspace = findDescription(activity.getWindow().getDecorView(), "控制中心编辑画布");
        texts(workspace, "撤销").get(0).performClick();
        assertEditorScale(editor, .7f);
        texts(workspace, "返回设置").get(0).performClick();
        assertEditorRestored(editor, parent);
        assertEditorScale(editor, .7f);
        assertEquals(100, FusionConfigStore.read(activity).controlCenter.tileScale);
    }

    @Test public void footprintEditorConvertsAPairAndKeepsItsPropertySheetUseful() throws Exception {
        var editor = prepareOverlayPlan(true);
        String original = activity.editorSession().draft().layoutPlan;
        editor.getChildAt(0).performClick();
        View properties = latestDialog().getWindow().getDecorView();
        String edit = activity.getString(R.string.cc_footprint_edit);
        texts(properties, edit).get(0).performClick();
        View picker = latestDialog().getWindow().getDecorView();
        View preset = findDescription(picker, activity.getString(R.string.cc_footprint_top_left));
        assertTrue(preset.getWidth() > 0 && preset.getHeight() > 0);
        preset.performClick();
        findDescription(picker, activity.getString(R.string.cc_footprint_rotate)).performClick();
        assertEquals(0, historyCount());
        MiuixTestActions.confirmSheet(compose, activity.getString(R.string.ui_control_group_apply));
        var group = draftPlan().regular.items.get(0);
        assertEquals(ControlCenterLayoutPlan.Type.GROUP, group.type);
        assertEquals(List.of("wifi", "bt"), group.specs());
        assertEquals(ControlCenterFootprint.rectangle(2, 2) ^ ControlCenterFootprint.bit(0, 1), group.footprint);
        assertEquals(1, historyCount());
        assertEquals(1, texts(properties, "添加成员").size());
        String followLabel = activity.getString(R.string.cc_inner_follow_outer);
        assertTrue(((Switch) findDescription(properties, followLabel)).isChecked());
        texts(properties, edit).get(0).performClick();
        picker = latestDialog().getWindow().getDecorView();
        findDescription(picker, activity.getString(R.string.cc_footprint_cell, 2, 1)).performClick();
        MiuixTestActions.confirmSheet(compose, activity.getString(R.string.ui_control_group_apply));
        assertEquals(0L, draftPlan().regular.items.get(0).footprint);
        assertNull(findDescription(properties, followLabel));
        assertEquals(2, historyCount());
        MiuixTestActions.click(compose, "miuix_sheet_confirm");
        compose.waitForIdle();
        ((Button) field("controlCenterUndoButton")).performClick();
        assertEquals(group.footprint, draftPlan().regular.items.get(0).footprint);
        ((Button) field("controlCenterUndoButton")).performClick();
        assertEquals(original, activity.editorSession().draft().layoutPlan);
    }

    @Test public void separateUCornersSupportMultiSelectFollowResetAndUndo() throws Exception {
        launch();
        long u = ControlCenterFootprint.rectangle(3, 3)
                ^ ControlCenterFootprint.bit(1, 0) ^ ControlCenterFootprint.bit(1, 1);
        var group = ControlCenterLayoutPlan.Item.group("group:u", ControlCenterGroupData.empty(),
                0, 0, 3, 3).withFootprint(3, 3, u).withInnerCornerRadius(18);
        var plan = ControlCenterLayoutPlan.blank(4).withItem(false, group)
                .withItem(false, ControlCenterLayoutPlan.Item.tile("mute", 1, 0, 1, 1)).forPublication(false);
        activity.updateControlCenterDraft(activity.editorSession().draft()
                .withEnabled(true).withSpacing(0).withLayoutPlan(plan.encode()));
        var editor = (ControlCenterGridEditor) field("controlCenterGridEditor");
        layoutEditor(editor);
        fixtureEdits = activity.editorSession().undoCount();
        editor.findViewWithTag(group.id).performClick();
        View properties = latestDialog().getWindow().getDecorView();
        String edit = activity.getString(R.string.cc_corner_edit);
        String radius = activity.getString(R.string.cc_corner_radius);
        String apply = activity.getString(R.string.ui_control_group_apply);
        int left = ControlCenterCorners.key(1, 2, 1, true);
        int right = ControlCenterCorners.key(2, 2, 0, true);
        texts(properties, edit).get(0).performClick();
        View picker = latestDialog().getWindow().getDecorView();
        var slider = (MiuixControls.Range) findDescription(picker, radius);
        assertFalse(slider.isEnabled());
        tapCorner(picker, left);
        assertTrue(slider.isEnabled());
        assertEquals(18, slider.getProgress());
        slider.changeFromUi(12);
        tapCorner(picker, left);
        tapCorner(picker, right);
        slider.changeFromUi(28);
        assertEquals(0, historyCount());
        MiuixTestActions.confirmSheet(compose, apply);
        var independent = java.util.Map.of(left, 12, right, 28);
        assertEquals(independent, draftPlan().regular.items.get(0).cornerRadii);
        assertEquals(1, historyCount());
        texts(properties, edit).get(0).performClick();
        picker = latestDialog().getWindow().getDecorView();
        picker.findViewWithTag(left).performClick();
        picker.findViewWithTag(right).performClick();
        ((MiuixControls.Range) findDescription(picker, radius)).changeFromUi(6);
        picker.findViewWithTag(right).performClick();
        texts(picker, activity.getString(R.string.cc_corner_follow)).get(0).performClick();
        MiuixTestActions.confirmSheet(compose, apply);
        assertEquals(java.util.Map.of(right, 6), draftPlan().regular.items.get(0).cornerRadii);
        texts(properties, edit).get(0).performClick();
        picker = latestDialog().getWindow().getDecorView();
        texts(picker, activity.getString(R.string.cc_corner_reset)).get(0).performClick();
        MiuixTestActions.confirmSheet(compose, apply);
        assertEquals(plan.encode(), activity.editorSession().draft().layoutPlan);
        assertEquals(3, historyCount());
        MiuixTestActions.click(compose, "miuix_sheet_confirm");
        compose.waitForIdle();
        ((Button) field("controlCenterUndoButton")).performClick();
        assertEquals(java.util.Map.of(right, 6), draftPlan().regular.items.get(0).cornerRadii);
        ((Button) field("controlCenterUndoButton")).performClick();
        assertEquals(independent, draftPlan().regular.items.get(0).cornerRadii);
    }

    private void tapCorner(View sheet, int key) {
        View dot = sheet.findViewWithTag("corner:" + key);
        assertNotNull(dot);
        var outline = (ViewGroup) dot.getParent();
        for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}) {
            MotionEvent event = MotionEvent.obtain(0, 0, action, dot.getX() + dot.getWidth() / 2f,
                    dot.getY() + dot.getHeight() / 2f, 0);
            try { assertTrue(outline.dispatchTouchEvent(event)); }
            finally { event.recycle(); }
        }
        compose.waitForIdle();
        assertEquals(dot.isSelected(), sheet.<View>findViewWithTag(key).isSelected());
    }

    @Test public void innerCornerControlsUpdateOnlyThisGroupAndPreviewUntilFollowIsRestored() throws Exception {
        launch();
        long corner = ControlCenterFootprint.rectangle(2, 2) ^ ControlCenterFootprint.bit(1, 1);
        var left = ControlCenterLayoutPlan.Item.group("group:left", ControlCenterGroupData.empty(), 0, 0, 2, 2)
                .withFootprint(2, 2, corner);
        var right = ControlCenterLayoutPlan.Item.group("group:right", ControlCenterGroupData.empty(), 2, 0, 2, 2)
                .withFootprint(2, 2, corner);
        var mode = new ControlCenterLayoutPlan.Mode(4, List.of(left, right));
        String plan = ControlCenterLayoutPlan.of(mode, mode).forPublication(false).encode();
        activity.updateControlCenterDraft(activity.editorSession().draft().withEnabled(true)
                .withLayoutPlan(plan).withSpacing(0));
        String persisted = FusionConfigStore.read(activity).controlCenter.layoutPlan;
        var editor = (ControlCenterGridEditor) field("controlCenterGridEditor");
        layoutEditor(editor);
        editor.findViewWithTag(left.id).performClick();
        View sheet = latestDialog().getWindow().getDecorView();
        Switch follow = (Switch) findDescription(sheet, activity.getString(R.string.cc_inner_follow_outer));
        var inner = (MiuixControls.Range) findDescription(sheet, activity.getString(R.string.cc_inner_radius));
        var outer = (MiuixControls.Range) findDescription(sheet, activity.getString(R.string.cc_outer_radius));
        View preview = findDescription(sheet, activity.getString(R.string.cc_corner_preview));
        assertTrue(follow.isChecked());
        assertEquals(View.GONE, ((View) inner.getParent()).getVisibility());
        assertEquals(64, inner.getMax());
        outer.changeFromUi(32);
        assertEquals(ControlCenterLayoutPlan.FOLLOW_OUTER_RADIUS, draftPlan().regular.items.get(0).innerCornerRadius);
        follow.performClick();
        assertEquals(View.VISIBLE, ((View) inner.getParent()).getVisibility());
        assertEquals(32, inner.getProgress());
        Bitmap rounded = cornerPreview(preview);
        inner.changeFromUi(0);
        Bitmap square = cornerPreview(preview);
        assertFalse(rounded.sameAs(square));
        rounded.recycle();
        square.recycle();
        assertEquals(32, outer.getProgress());
        assertEquals(0, draftPlan().regular.items.get(0).innerCornerRadius);
        inner.changeFromUi(12);
        outer.changeFromUi(16);
        assertEquals(12, draftPlan().regular.items.get(0).innerCornerRadius);
        assertEquals(16, draftPlan().regular.items.get(0).cornerRadius);
        assertEquals(ControlCenterLayoutPlan.FOLLOW_OUTER_RADIUS, draftPlan().regular.items.get(1).innerCornerRadius);
        assertEquals(ControlCenterLayoutPlan.FOLLOW_OUTER_RADIUS, draftPlan().compact.items.get(0).innerCornerRadius);
        texts(sheet, "锁定此项目").get(0).performClick();
        assertFalse(follow.isEnabled());
        assertFalse(inner.isEnabled());
        texts(sheet, "解锁此项目").get(0).performClick();
        MiuixTestActions.click(compose, "miuix_sheet_confirm");
        compose.waitForIdle();
        editor.findViewWithTag(left.id).performClick();
        sheet = latestDialog().getWindow().getDecorView();
        follow = (Switch) findDescription(sheet, activity.getString(R.string.cc_inner_follow_outer));
        assertFalse(follow.isChecked());
        inner = (MiuixControls.Range) findDescription(sheet, activity.getString(R.string.cc_inner_radius));
        assertEquals(12, inner.getProgress());
        follow.performClick();
        assertEquals(View.GONE, ((View) inner.getParent()).getVisibility());
        assertEquals(ControlCenterLayoutPlan.FOLLOW_OUTER_RADIUS, draftPlan().regular.items.get(0).innerCornerRadius);
        assertEquals(16, draftPlan().regular.items.get(0).cornerRadius);
        assertEquals(persisted, FusionConfigStore.read(activity).controlCenter.layoutPlan);
    }

    private static Bitmap cornerPreview(View view) {
        assertTrue(view.getWidth() > 0 && view.getHeight() > 0);
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        return bitmap;
    }

    @Test public void aTileInACornerCutoutKeepsItsOwnPropertiesAndBackup() throws Exception {
        launch();
        var members = ControlCenterGroupData.empty().add("wifi").add("bt").add("cell")
                .arrange(ControlCenterGroupData.Arrangement.GRID);
        long corner = ControlCenterFootprint.rectangle(2, 2) ^ ControlCenterFootprint.bit(1, 1);
        var group = ControlCenterLayoutPlan.Item.group("group:radio", members, 0, 0, 2, 2)
                .withFootprint(2, 2, corner).withZIndex(4);
        var mute = ControlCenterLayoutPlan.Item.tile("mute", 1, 1, 1, 1)
                .withShape(ControlCenterLayoutPlan.Shape.CIRCLE, 0);
        var mode = new ControlCenterLayoutPlan.Mode(4, List.of(group, mute,
                ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.BRIGHTNESS, 2, 0, 1, 2),
                ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.VOLUME, 3, 0, 1, 2)));
        String plan = ControlCenterLayoutPlan.of(mode, mode).forPublication(false).encode();
        var settings = activity.editorSession().draft().withEnabled(true).withLayoutPlan(plan)
                .withGlobalBorder(true, 2).withSpacing(0);
        activity.updateControlCenterDraft(settings);
        var editor = (ControlCenterGridEditor) field("controlCenterGridEditor");
        compose.waitForIdle();
        layoutEditor(editor);
        Bitmap bitmap = Bitmap.createBitmap(editor.getWidth(), editor.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(0xff364254);
        editor.draw(canvas);
        File directory = new File("build/reports/control-center-ui");
        assertTrue(directory.isDirectory() || directory.mkdirs());
        try (FileOutputStream out = new FileOutputStream(new File(directory, "group-corner-360dp.png"))) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out));
        }
        bitmap.recycle();
        tapTile(editor, editor.findViewWithTag("mute"));
        View properties = latestDialog().getWindow().getDecorView();
        assertNotNull(findDescription(properties, "卡片样式"));
        assertTrue(texts(properties, activity.getString(R.string.cc_footprint_edit)).isEmpty());
        MiuixTestActions.click(compose, "miuix_sheet_confirm");
        compose.waitForIdle();
        layoutEditor(editor);
        sendTouch(editor, MotionEvent.ACTION_DOWN, 35, 35);
        sendTouch(editor, MotionEvent.ACTION_UP, 35, 35);
        properties = latestDialog().getWindow().getDecorView();
        assertEquals(1, texts(properties, activity.getString(R.string.cc_footprint_edit)).size());
        var restored = ConfigurationBackupCodec.decode(ConfigurationBackupCodec.encode(
                FusionConfig.defaults().withControlCenter(settings)));
        assertEquals(plan, restored.controlCenter.layoutPlan);
    }

    @Test public void idlePreviewPacksAWideCardAndTwoShortcutsWithoutEditingThePlayingGrid() throws Exception {
        launch();
        var mode = new ControlCenterLayoutPlan.Mode(4, List.of(
                ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2),
                ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.BRIGHTNESS, 2, 0, 1, 2),
                ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.VOLUME, 3, 0, 1, 2),
                ControlCenterLayoutPlan.Item.tile("wifi", 0, 2, 3, 1),
                ControlCenterLayoutPlan.Item.tile("bt", 3, 2, 1, 1),
                ControlCenterLayoutPlan.Item.tile("mute", 0, 3, 1, 1)));
        String plan = ControlCenterLayoutPlan.of(mode, mode).forPublication(false).encode();
        activity.updateControlCenterDraft(activity.editorSession().draft()
                .withEnabled(true).withLayoutPlan(plan).withSpacing(4).withCollapseMedia(true));
        compose.waitForIdle();
        var playing = (ControlCenterGridEditor) field("controlCenterGridEditor");
        layoutEditor(playing);
        View original = playing.findViewWithTag("wifi");
        int fullWidth = original.getWidth();
        assertEquals(3 * 87 + 8, fullWidth);
        ((Button) field("mediaPreviewButton")).performClick();
        Dialog sheet = latestDialog();
        View card = sheet.getWindow().getDecorView().findViewWithTag("wifi");
        var folded = (ControlCenterGridEditor) card.getParent();
        layoutEditor(folded);
        assertEquals(2 * 87 + 4, card.getWidth());
        assertEquals(0, card.getTop());
        assertEquals(0, card.getLeft());
        View mute = folded.findViewWithTag("mute"), bt = folded.findViewWithTag("bt");
        assertEquals(bt.getTop(), mute.getTop());
        assertEquals(card.getRight(), mute.getRight());
        assertEquals(folded.getHeight(), mute.getBottom());
        assertEquals(playing.getHeight(), folded.getHeight() * 2 + 4);
        File directory = new File("build/reports/control-center-ui");
        assertTrue(directory.isDirectory() || directory.mkdirs());
        for (var grid : List.of(playing, folded)) {
            var image = Bitmap.createBitmap(grid.getWidth(), grid.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(image);
            canvas.drawColor(0xff364254);
            grid.draw(canvas);
            try (var out = new FileOutputStream(new File(directory,
                    grid == playing ? "media-wide-playing.png" : "media-wide-idle.png"))) {
                assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, out));
            }
            image.recycle();
        }
        sheet.dismiss();
        assertEquals(fullWidth, original.getWidth());
        assertEquals(plan, activity.editorSession().draft().layoutPlan);
        assertTrue(activity.editorSession().draft().foldedPlan.isEmpty());
    }

    @Test public void idleCanvasSwapsTilesAndResetsWithoutChangingPlayback() throws Exception {
        launch();
        var mode = new ControlCenterLayoutPlan.Mode(4, List.of(
                ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2),
                ControlCenterLayoutPlan.Item.tile("wifi", 0, 2, 1, 1),
                ControlCenterLayoutPlan.Item.tile("bt", 1, 2, 1, 1)));
        String plan = ControlCenterLayoutPlan.of(mode, mode).forPublication(false).encode();
        activity.updateControlCenterDraft(activity.editorSession().draft()
                .withEnabled(true).withLayoutPlan(plan).withCollapseMedia(true));
        fixtureEdits = activity.editorSession().undoCount();
        Button open = (Button) field("mediaPreviewButton");
        open.performClick();
        Dialog sheet = latestDialog();
        View root = sheet.getWindow().getDecorView();
        View wifi = root.findViewWithTag("wifi");
        View bt = root.findViewWithTag("bt");
        assertTrue(wifi.getLeft() < bt.getLeft());
        var editor = (ControlCenterGridEditor) wifi.getParent();
        tapTile(editor, wifi);
        tapTile(editor, wifi);
        tapTile(editor, bt);
        assertEquals(0, historyCount());
        tapTile(editor, wifi);
        assertEquals(1, historyCount());
        var draft = activity.editorSession().draft();
        assertEquals(plan, draft.layoutPlan);
        assertTrue(FusionConfigStore.read(activity).controlCenter.foldedPlan.isEmpty());
        assertEquals("bt", ControlCenterLayoutPlan.decode(draft.foldedPlan).regular.items.get(0).id);
        sheet.dismiss();
        compose.waitForIdle();
        open.performClick();
        sheet = latestDialog();
        root = sheet.getWindow().getDecorView();
        assertTrue(root.findViewWithTag("bt").getLeft() < root.findViewWithTag("wifi").getLeft());
        bt = root.findViewWithTag("bt");
        editor = (ControlCenterGridEditor) bt.getParent();
        float y = bt.getHeight() / 2f;
        float end = editor.getWidth() - bt.getWidth() / 2f;
        sendTouch(editor, MotionEvent.ACTION_DOWN, bt.getWidth() / 2f, y);
        assertTrue(bt.performLongClick());
        sendTouch(editor, MotionEvent.ACTION_MOVE, end, y);
        sendTouch(editor, MotionEvent.ACTION_UP, end, y);
        draft = activity.editorSession().draft();
        assertEquals(3, ControlCenterLayoutPlan.decode(draft.foldedPlan).regular.items.get(1).x);
        tapTile(editor, root.findViewWithTag("wifi"));
        assertEquals(2, historyCount());
        texts(root, activity.getString(R.string.cc_media_auto)).get(0).performClick();
        assertTrue(activity.editorSession().draft().foldedPlan.isEmpty());
        assertEquals(plan, activity.editorSession().draft().layoutPlan);
        sheet.dismiss();
        compose.waitForIdle();
        ((Button) field("controlCenterUndoButton")).performClick();
        assertEquals(draft.foldedPlan, activity.editorSession().draft().foldedPlan);
    }

    private static void tapTile(ControlCenterGridEditor editor, View tile) {
        for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}) {
            sendTouch(editor, action, tile.getX() + tile.getWidth() / 2f, tile.getY() + tile.getHeight() / 2f);
        }
    }

    private static void sendTouch(ControlCenterGridEditor editor, int action, float x, float y) {
        MotionEvent event = MotionEvent.obtain(0, 0, action, x, y, 0);
        try { assertTrue(editor.dispatchTouchEvent(event)); }
        finally { event.recycle(); }
    }

    @Test public void foldedAndLandscapePreviewsReserveTheScaledCanvasHeight() throws Exception {
        launch();
        var mode = new ControlCenterLayoutPlan.Mode(4, List.of(
                ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2),
                ControlCenterLayoutPlan.Item.tile("wifi", 0, 2, 1, 1),
                ControlCenterLayoutPlan.Item.tile("bt", 2, 0, 1, 1)));
        String plan = ControlCenterLayoutPlan.of(mode, mode).forPublication(false).encode();
        activity.updateControlCenterDraft(activity.editorSession().draft().withEnabled(true)
                .withLayoutPlan(plan).withLandscapePlan(plan).withCollapseMedia(true).withTileScale(70));
        ((Button) field("mediaPreviewButton")).performClick();
        Dialog folded = latestDialog();
        assertEquals(1, checkPreviewScales(folded.getWindow().getDecorView(), .7f));
        folded.dismiss();
        compose.waitForIdle();
        activity.updateControlCenterDraft(activity.editorSession().draft().withTileScale(130));
        ((Button) field("landscapeCanvasButton")).performClick();
        ((Button) field("landscapePreviewButton")).performClick();
        Dialog landscape = latestDialog();
        assertEquals(2, checkPreviewScales(landscape.getWindow().getDecorView(), 1.3f));
        landscape.dismiss();
    }

    private static int checkPreviewScales(View view, float scale) {
        if (view instanceof ControlCenterGridEditor editor) {
            assertEditorScale(editor, scale);
            return 1;
        }
        int count = 0;
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) count += checkPreviewScales(group.getChildAt(i), scale);
        }
        return count;
    }

    private static void assertEditorScale(ControlCenterGridEditor editor, float scale) {
        var viewport = (ControlCenterScaleViewport) editor.getParent().getParent();
        viewport.measure(View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        viewport.layout(0, 0, 360, viewport.getMeasuredHeight());
        assertEquals(scale, editor.getScaleX(), 0f);
        assertEquals(scale, editor.getScaleY(), 0f);
        assertEquals(Math.round(editor.getMeasuredHeight() * scale), viewport.getMeasuredHeight());
    }

    private void assertEditorRestored(ControlCenterGridEditor editor, ViewParent parent) throws Exception {
        assertSame(parent, editor.getParent());
        assertSame(field("controlCenterGridPanel"), parent.getParent().getParent());
    }

    @Test public void wallpaperWorkspaceOpensPropertiesAfterEditingAndAgainOnReturn() throws Exception {
        ControlCenterGridEditor editor = prepareOverlayPlan(false);
        tapTile(editor, editor.findViewWithTag("wifi"));
        Dialog first = latestDialog();
        SeekBar radius = (SeekBar) findDescription(first.getWindow().getDecorView(), "独立圆角");
        Shadows.shadowOf(radius).getOnSeekBarChangeListener().onProgressChanged(radius, 17, true);
        assertEquals(17, draftPlan().regular.items.get(0).cornerRadius);
        MiuixTestActions.click(compose, "miuix_sheet_confirm");
        compose.waitForIdle();
        MiuixSheetHost sheets = org.robolectric.util.ReflectionHelpers.getField(field("settingsDialogs"), "miuix");
        View host = org.robolectric.util.ReflectionHelpers.getField(sheets, "host");
        assertNotNull(host.getWindowToken());
        View root = activity.getWindow().getDecorView();
        texts(root, "壁纸画布").get(0).performClick();
        compose.waitForIdle();
        layoutEditor(editor);
        assertSame("The editor and its sheet host must share a window", editor.getWindowToken(), host.getWindowToken());
        tapTile(editor, editor.findViewWithTag("wifi"));
        Dialog direct = latestDialog();
        assertNotSame(first, direct);
        assertEquals(17, ((SeekBar) findDescription(direct.getWindow().getDecorView(), "独立圆角")).getProgress());
        MiuixTestActions.click(compose, "miuix_sheet_confirm");
        compose.waitForIdle();
        layoutEditor(editor);
        View wifi = editor.findViewWithTag("wifi");
        float x = wifi.getX() + wifi.getWidth() / 2f, y = wifi.getY() + wifi.getHeight() / 2f;
        sendTouch(editor, MotionEvent.ACTION_DOWN, x, y);
        org.robolectric.shadows.ShadowLooper.idleMainLooper(android.view.ViewConfiguration.getLongPressTimeout() + 32,
                java.util.concurrent.TimeUnit.MILLISECONDS);
        sendTouch(editor, MotionEvent.ACTION_UP, x, y);
        layoutEditor(editor);
        tapTile(editor, findDescription(editor, "锁定项目"));
        compose.waitForIdle();
        assertTrue(draftPlan().regular.items.get(0).locked);
        layoutEditor(editor);
        tapTile(editor, findDescription(editor, "解锁项目"));
        compose.waitForIdle();
        assertFalse(draftPlan().regular.items.get(0).locked);
        layoutEditor(editor);
        View properties = findDescription(editor, "调整项目属性");
        assertNotNull(properties);
        tapTile(editor, properties);
        Dialog onWallpaper = latestDialog();
        assertNotSame(direct, onWallpaper);
        radius = (SeekBar) findDescription(onWallpaper.getWindow().getDecorView(), "独立圆角");
        Shadows.shadowOf(radius).getOnSeekBarChangeListener().onProgressChanged(radius, 23, true);
        MiuixTestActions.click(compose, "miuix_sheet_confirm");
        compose.waitForIdle();
        texts(root, "返回设置").get(0).performClick();
        compose.waitForIdle();
        layoutEditor(editor);
        tapTile(editor, editor.findViewWithTag("wifi"));
        assertTrue(host.isShown());
        Dialog restored = latestDialog();
        assertNotSame(onWallpaper, restored);
        assertEquals(23, ((SeekBar) findDescription(restored.getWindow().getDecorView(), "独立圆角")).getProgress());
    }

    @Test public void wallpaperWorkspaceBackRestoresEditorAndDoesNotSave() throws Exception {
        ControlCenterGridEditor editor = prepareOverlayPlan(false);
        var parent = editor.getParent();
        String before = activity.editorSession().draft().layoutPlan;
        String persisted = FusionConfigStore.read(activity).controlCenter.layoutPlan;
        texts(activity.getWindow().getDecorView(), "壁纸画布").get(0).performClick();
        ControlCenterWallpaperWorkspace workspace = (ControlCenterWallpaperWorkspace) field("controlCenterWallpaperWorkspace");
        assertTrue(workspace.isOpen());
        assertNotSame(parent, editor.getParent());
        activity.onBackPressed();
        assertFalse(workspace.isOpen());
        assertFalse(activity.isFinishing());
        assertEditorRestored(editor, parent);
        assertEquals(before, activity.editorSession().draft().layoutPlan);
        assertEquals(persisted, FusionConfigStore.read(activity).controlCenter.layoutPlan);
        assertEquals(0, historyCount());
    }
    @Test public void wallpaperWorkspaceReusesDraftActionsAndUndo() throws Exception {
        ControlCenterGridEditor editor = prepareOverlayPlan(false);
        var parent = editor.getParent();
        String before = activity.editorSession().draft().layoutPlan;
        String persisted = FusionConfigStore.read(activity).controlCenter.layoutPlan;
        texts(activity.getWindow().getDecorView(), "壁纸画布").get(0).performClick();
        layoutEditor(editor);
        editor.getChildAt(0).performLongClick();
        layoutEditor(editor);
        findDescription(editor, "移除项目").performClick();
        assertTrue(draftPlan().regular.items.isEmpty());
        View workspace = findDescription(activity.getWindow().getDecorView(), "控制中心编辑画布");
        texts(workspace, "撤销").get(0).performClick();
        assertEquals(before, activity.editorSession().draft().layoutPlan);
        texts(workspace, "返回设置").get(0).performClick();
        assertEditorRestored(editor, parent);
        assertEquals(persisted, FusionConfigStore.read(activity).controlCenter.layoutPlan);
    }
    @Test public void wallpaperWorkspacePauseRestoresPageAndClearsSelection() throws Exception {
        ControlCenterGridEditor editor = prepareOverlayPlan(false);
        var parent = editor.getParent();
        texts(activity.getWindow().getDecorView(), "壁纸画布").get(0).performClick();
        layoutEditor(editor);
        editor.getChildAt(0).performLongClick();
        controller.pause();
        assertFalse(((ControlCenterWallpaperWorkspace) field("controlCenterWallpaperWorkspace")).isOpen());
        assertEditorRestored(editor, parent);
        assertNull(findDescription(editor, "移除项目"));
        controller.resume();
    }
    @Test public void wallpaperWorkspaceStateSaveRestoresOriginalHierarchy() throws Exception {
        ControlCenterGridEditor editor = prepareOverlayPlan(false);
        var parent = editor.getParent();
        texts(activity.getWindow().getDecorView(), "壁纸画布").get(0).performClick();
        activity.onSaveInstanceState(new android.os.Bundle());
        assertFalse(((ControlCenterWallpaperWorkspace) field("controlCenterWallpaperWorkspace")).isOpen());
        assertEditorRestored(editor, parent);
    }

    @Test public void wallpaperWorkspaceRemovesActualSettingsRootEvenAfterDraftRefresh() throws Exception {
        prepareOverlayPlan(false);
        ViewGroup content = activity.findViewById(android.R.id.content);
        View settingsRoot = content.getChildAt(0);
        int originalRootCount = content.getChildCount();
        texts(activity.getWindow().getDecorView(), "壁纸画布").get(0).performClick();
        assertNull(settingsRoot.getParent());
        assertEquals(1, content.getChildCount());
        // Refreshing settings while editing must not put their root behind the canvas.
        activity.updateControlCenterDraft(activity.editorSession().draft());
        settingsRoot.setVisibility(View.VISIBLE);
        assertNull(settingsRoot.getParent());
        assertTrue(texts(content, "布局与外观").isEmpty());
        activity.onBackPressed();
        assertSame(settingsRoot, content.getChildAt(0));
        assertEquals(originalRootCount, content.getChildCount());
        assertEquals(View.VISIBLE, settingsRoot.getVisibility());
    }

    @Test public void importUsesCapturedBoundsInsteadOfPackingAllTilesBeforeComponents() throws Exception {
        launch();
        int spacingBefore = activity.editorSession().draft().spacing;
        String compactBefore = draftPlan().compact.items.toString();
        ControlCenterActualEditor reference = (ControlCenterActualEditor) field("controlCenterActualPreview");
        reference.setPreview(null, "v2|440|900|86|188|290|392"
                + "|d2lmaQ==,24,120,188,86|Y2VsbA==,228,120,188,86"
                + "|Y29udHJvbDptZWRpYQ==,24,222,188,188,2,2"
                + "|Y29udHJvbDpicmlnaHRuZXNz,228,222,86,188,1,2"
                + "|Y29udHJvbDp2b2x1bWU=,330,222,86,188,1,2"
                + "|Y29udHJvbDpkZXZpY2UtY2VudGVy,24,426,392,86,4,1"
                + "|YnQ=,24,528,86,86|YWlycGxhbmU=,126,528,86,86"
                + "|bXV0ZQ==,228,528,86,86|Zmxhc2hsaWdodA==,330,528,86,86");
        java.lang.reflect.Method importer = MainActivity.class.getDeclaredMethod("importActualControlCenterDraft");
        importer.setAccessible(true);
        importer.invoke(activity);
        ControlCenterLayoutPlan.Mode mode = draftPlan().regular;
        ControlCenterLayoutPlan.Item wifi = mode.items.stream().filter(i -> i.firstSpec.equals("wifi")).findFirst().get();
        ControlCenterLayoutPlan.Item media = mode.items.stream().filter(i -> i.firstSpec.equals("control:media")).findFirst().get();
        ControlCenterLayoutPlan.Item bt = mode.items.stream().filter(i -> i.firstSpec.equals("bt")).findFirst().get();
        assertEquals(4, mode.columns);
        assertEquals(2, wifi.width);
        assertEquals(0, wifi.y);
        assertEquals(1, media.y);
        assertEquals(4, bt.y);
        assertEquals(ControlCenterLayoutPlan.Shape.CIRCLE, bt.shape);
        assertTrue(wifi.cornerRadius > 0);
        assertTrue(mode.validate().isEmpty());
        assertEquals(compactBefore, draftPlan().compact.items.toString());
        assertEquals(16, activity.editorSession().draft().spacing);
        ((Button) field("controlCenterUndoButton")).performClick();
        assertEquals(spacingBefore, activity.editorSession().draft().spacing);
    }

    @Test public void draggingIntoAnUnlockedSlotReflowsLikePropertyEditing() throws Exception {
        prepareOverlayPlan(false);
        ControlCenterLayoutPlan.Mode mode = new ControlCenterLayoutPlan.Mode(4, java.util.Arrays.asList(
                ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 1, 1),
                ControlCenterLayoutPlan.Item.tile("bt", 1, 0, 1, 1)));
        activity.updateControlCenterDraft(activity.editorSession().draft()
                .withLayoutPlan(ControlCenterLayoutPlan.of(mode, mode).encode()));
        fixtureEdits = activity.editorSession().undoCount();
        java.lang.reflect.Method commit = MainActivity.class.getDeclaredMethod("commitControlGridGesture",
                String.class, int.class, int.class, int.class, int.class);
        commit.setAccessible(true);
        commit.invoke(activity, "wifi", 1, 0, -1, -1);
        ControlCenterLayoutPlan.Item wifi = draftPlan().regular.items.stream().filter(i -> i.firstSpec.equals("wifi")).findFirst().get();
        assertEquals(1, wifi.x);
        assertTrue(draftPlan().regular.validate().isEmpty());
        assertEquals(1, historyCount());
    }

    @Test public void cardStylePresetIsOneUndoableDraftEditAndDoesNotPublish() throws Exception {
        ControlCenterGridEditor editor = prepareOverlayPlan(false);
        String before = activity.editorSession().draft().layoutPlan;
        String persisted = FusionConfigStore.read(activity).controlCenter.layoutPlan;
        editor.getChildAt(0).performClick();
        Dialog dialog = latestDialog();
        SettingsChoiceSelector presets = (SettingsChoiceSelector) findDescription(
                dialog.getWindow().getDecorView(), "卡片样式");
        assertEquals(8, ControlCenterCardStyle.values().length);
        assertEquals(0, historyCount());
        presets.performClick();
        presets.optionView(ControlCenterCardStyle.SOFT.ordinal()).performClick();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertEquals(28, draftPlan().regular.items.get(0).cornerRadius);
        assertEquals(ControlCenterLayoutPlan.Shape.RECTANGLE, draftPlan().regular.items.get(0).shape);
        assertEquals(1, historyCount());
        assertEquals(persisted, FusionConfigStore.read(activity).controlCenter.layoutPlan);
        assertEquals(0, draftPlan().compact.items.get(0).cornerRadius);
        SeekBar radius = (SeekBar) findDescription(dialog.getWindow().getDecorView(), "独立圆角");
        assertEquals(28, radius.getProgress());
        dialog.dismiss();
        ((Button) field("controlCenterUndoButton")).performClick();
        assertEquals(before, activity.editorSession().draft().layoutPlan);
    }

    @Test public void cardStyleEditChangesOnlyTheSelectedCompactCanvas() throws Exception {
        ControlCenterGridEditor editor = prepareOverlayPlan(false);
        ((Button) field("controlCenterCompactModeButton")).performClick();
        String persisted = FusionConfigStore.read(activity).controlCenter.layoutPlan;
        editor.getChildAt(0).performClick();
        Dialog dialog = latestDialog();
        SettingsChoiceSelector presets = (SettingsChoiceSelector) findDescription(
                dialog.getWindow().getDecorView(), "卡片样式");

        presets.performClick();
        presets.optionView(ControlCenterCardStyle.CAPSULE.ordinal()).performClick();

        assertEquals(ControlCenterLayoutPlan.Shape.RECTANGLE, draftPlan().regular.items.get(0).shape);
        assertEquals(ControlCenterLayoutPlan.Shape.CAPSULE, draftPlan().compact.items.get(0).shape);
        assertEquals(persisted, FusionConfigStore.read(activity).controlCenter.layoutPlan);
        assertEquals(1, historyCount());
        ((Button) field("controlCenterUndoButton")).performClick();
        assertEquals(ControlCenterLayoutPlan.Shape.RECTANGLE, draftPlan().compact.items.get(0).shape);
        assertEquals(0, historyCount());
    }

    @Test public void legacyTelemetryPositionsUseInlineChoicesWithoutOpeningAnotherWindow() throws Exception {
        launch();
        SettingsChoiceSelector[] positions = (SettingsChoiceSelector[]) field("telemetryPositions");
        assertEquals(3, positions.length);
        for (int index = 0; index < positions.length; index++) {
            SettingsChoiceSelector position = positions[index];
            assertNotNull(position);
            assertEquals(0, countSpinners(position));
            assertEquals(position, findDescription(position, position.getContentDescription().toString()));
            Switch toggle = ((Switch[]) field("telemetrySwitches"))[index];
            if (!toggle.isChecked()) toggle.performClick();
            int before = ((FusionConfig) field("config")).telemetry.position(index);
            position.performClick();
            position.optionView(1).performClick();
            assertEquals(1, ((FusionConfig) field("config")).telemetry.position(index));
            if (before == 1) assertEquals(before, ((FusionConfig) field("config")).telemetry.position(index));
        }
    }

    @Test public void manualRadiusAndLockKeepStyleControlsInSync() throws Exception {
        ControlCenterGridEditor editor = prepareOverlayPlan(false);
        editor.getChildAt(0).performClick();
        View root = latestDialog().getWindow().getDecorView();
        SettingsChoiceSelector presets = (SettingsChoiceSelector) findDescription(root, "卡片样式");
        SeekBar radius = (SeekBar) findDescription(root, "独立圆角");
        Shadows.shadowOf(radius).getOnSeekBarChangeListener().onProgressChanged(radius, 17, true);
        assertEquals(ControlCenterCardStyle.CUSTOM.ordinal(), presets.selectedIndex());
        assertEquals(17, draftPlan().regular.items.get(0).cornerRadius);
        presets.performClick();
        presets.optionView(ControlCenterCardStyle.CAPSULE.ordinal()).performClick();
        assertFalse(radius.isEnabled());
        assertEquals(ControlCenterLayoutPlan.Shape.CAPSULE, draftPlan().regular.items.get(0).shape);
        texts(root, "锁定此项目").get(0).performClick();
        assertFalse(presets.isEnabled());
        texts(root, "解锁此项目").get(0).performClick();
        assertTrue(presets.isEnabled());
        presets.performClick();
        presets.optionView(ControlCenterCardStyle.DEFAULT.ordinal()).performClick();
        assertTrue(radius.isEnabled());
        assertEquals(0, radius.getProgress());
    }

    @Test public void blankGroupMembersArrangementAndSplitAreDraftOnlyAndUndoable() throws Exception {
        launch();
        String persisted = FusionConfigStore.read(activity).controlCenter.layoutPlan;
        String compactBefore = draftPlan().compact.items.toString();
        texts(activity.getWindow().getDecorView(), activity.getString(R.string.editor_add)).get(0).performClick();
        Dialog add = latestDialog();
        choiceList(add).performItemClick(null, 1, 1);
        Dialog properties = latestDialog();
        assertEquals(1, draftPlan().regular.items.size());
        assertEquals(ControlCenterLayoutPlan.Type.GROUP, draftPlan().regular.items.get(0).type);
        String empty = activity.editorSession().draft().layoutPlan;
        for (int i = 0; i < 3; i++) {
            texts(properties.getWindow().getDecorView(), "添加成员").get(0).performClick();
            Dialog members = latestDialog();
            choiceList(members).performItemClick(null, 0, 0);
        }
        assertEquals(3, draftPlan().regular.items.get(0).group.members.size());
        SettingsChoiceSelector mode = (SettingsChoiceSelector) findDescription(properties.getWindow().getDecorView(), "内部排列");
        mode.performClick();
        mode.optionView(ControlCenterGroupData.Arrangement.MIXED.ordinal()).performClick();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertEquals(ControlCenterGroupData.Arrangement.MIXED, draftPlan().regular.items.get(0).group.arrangement);
        assertEquals(persisted, FusionConfigStore.read(activity).controlCenter.layoutPlan);
        assertEquals(compactBefore, draftPlan().compact.items.toString());
        texts(properties.getWindow().getDecorView(), "拆分卡片").get(0).performClick();
        assertEquals(3, draftPlan().regular.items.size());
        assertTrue(draftPlan().regular.items.stream().allMatch(item -> item.type == ControlCenterLayoutPlan.Type.TILE));
        ((Button) field("controlCenterUndoButton")).performClick();
        assertEquals(ControlCenterLayoutPlan.Type.GROUP, draftPlan().regular.items.get(0).type);
        for (int i = 0; i < 4; i++) ((Button) field("controlCenterUndoButton")).performClick();
        assertEquals(empty, activity.editorSession().draft().layoutPlan);
    }

    @Test public void miuixGroupMemberIconScaleInputAndSliderStayInSyncUntilConfirmation() throws Exception {
        launch();
        var group = ControlCenterLayoutPlan.Item.group("group:test", ControlCenterGroupData.empty().add("wifi"), 0, 0, 2, 2);
        activity.updateControlCenterDraft(activity.editorSession().draft()
                .withLayoutPlan(ControlCenterLayoutPlan.blank(4).withItem(false, group).encode()));
        String draftBefore = activity.editorSession().draft().layoutPlan;
        String persisted = FusionConfigStore.read(activity).controlCenter.layoutPlan;
        ControlCenterGridEditor editor = (ControlCenterGridEditor) field("controlCenterGridEditor");
        layoutEditor(editor);
        editor.getChildAt(0).performClick();
        Dialog properties = latestDialog();
        findDescription(properties.getWindow().getDecorView(), "编辑 " + activity.tileLabel("wifi")).performClick();
        Dialog member = latestDialog();
        View root = member.getWindow().getDecorView();
        var input = (android.widget.EditText) findDescription(root, "图标与圆圈大小 (%)");
        var slider = (MiuixControls.Range) findDescription(root, "图标与圆圈大小滑杆");
        assertTrue(input instanceof MiuixControls.Input);

        input.setText("150");
        assertEquals(150 - ControlCenterGroupData.MIN_ICON_SCALE, slider.getProgress());
        assertTrue(MiuixTestActions.exists(compose, "150%"));
        input.setText("999");
        assertEquals(150 - ControlCenterGroupData.MIN_ICON_SCALE, slider.getProgress());
        input.setText("");
        assertEquals(150 - ControlCenterGroupData.MIN_ICON_SCALE, slider.getProgress());
        slider.changeFromUi(75 - ControlCenterGroupData.MIN_ICON_SCALE);
        assertEquals("75", input.getText().toString());
        assertTrue(MiuixTestActions.exists(compose, "75%"));
        assertEquals(draftBefore, activity.editorSession().draft().layoutPlan);
        member.cancel();
        assertEquals(draftBefore, activity.editorSession().draft().layoutPlan);
        assertEquals(persisted, FusionConfigStore.read(activity).controlCenter.layoutPlan);
    }

    @Test public void existingGroupWaitsForApplicationTilesAndUsesTheFirstCompleteChoiceList() throws Exception {
        launch();
        var group = ControlCenterLayoutPlan.Item.group("group:test", ControlCenterGroupData.empty().add("wifi"), 0, 0, 2, 2);
        activity.updateControlCenterDraft(activity.editorSession().draft()
                .withLayoutPlan(ControlCenterLayoutPlan.blank(4).withItem(false, group).encode()));
        var loading = MainActivity.class.getDeclaredMethod("setControlCenterAppTilesLoading", boolean.class);
        loading.setAccessible(true);
        loading.invoke(activity, true);
        var editor = (ControlCenterGridEditor) field("controlCenterGridEditor");
        layoutEditor(editor);
        editor.getChildAt(0).performClick();
        View properties = latestDialog().getWindow().getDecorView();
        TextView add = texts(properties, activity.getString(R.string.ui_main_cd832cba04)).get(0);
        assertFalse(add.isEnabled());
        add.performClick();
        String spec = installTileChoiceFixture(android.graphics.Color.BLUE);
        loading.invoke(activity, false);
        assertSame(properties, latestDialog().getWindow().getDecorView());
        assertSame(add, texts(properties, "添加成员").get(0));
        assertTrue(add.isEnabled());
        add.performClick();
        Dialog choices = latestDialog();
        int index = choiceIndex(choices, "测试磁贴 · 测试应用");
        choiceList(choices).performItemClick(null, index, index);
        assertEquals(List.of("wifi", spec), draftPlan().regular.items.get(0).specs());
    }

    @Test public void groupPickerMovesStandaloneFiveGOnceAlongsideSystemAndApplicationChoices() throws Exception {
        launch();
        String spec = ControlCenterComponentSpec.FIVE_G;
        var group = ControlCenterLayoutPlan.Item.group("group:test", ControlCenterGroupData.empty(), 0, 0, 2, 2);
        var standalone = ControlCenterLayoutPlan.Item.component(spec, 2, 0, 1, 1)
                .withShape(ControlCenterLayoutPlan.Shape.CIRCLE, 0);
        var plan = ControlCenterLayoutPlan.blank(4).withItem(false, group).withItem(false, standalone);
        activity.updateControlCenterDraft(activity.editorSession().draft().withLayoutPlan(plan.encode()));
        var editor = (ControlCenterGridEditor) field("controlCenterGridEditor");
        layoutEditor(editor);
        editor.getChildAt(0).performClick();
        View properties = latestDialog().getWindow().getDecorView();
        installTileChoiceFixture(android.graphics.Color.BLUE);
        texts(properties, "添加成员").get(0).performClick();
        Dialog choices = latestDialog();
        assertChoiceIconSize(choiceRow(choices, "Wi-Fi"));
        assertChoiceIconSize(choiceRow(choices, "测试磁贴 · 测试应用"));
        assertChoiceIconSize(choiceRow(choices, "5G"));
        int index = choiceIndex(choices, "5G");
        choiceList(choices).performItemClick(null, index, index);
        assertEquals(1, draftPlan().regular.items.size());
        assertEquals(List.of(spec), draftPlan().regular.items.get(0).specs());
        assertNotNull(findDescription(properties, "编辑 5G"));
        texts(properties, "添加成员").get(0).performClick();
        var remaining = choiceList(latestDialog()).getAdapter();
        for (int i = 0; i < remaining.getCount(); i++) assertNotEquals("5G", remaining.getItem(i));
    }

    @Test public void editingAnotherMemberPreservesGloballyHiddenFiveGWhenPublished() throws Exception {
        launch();
        String spec = ControlCenterComponentSpec.FIVE_G;
        var data = ControlCenterGroupData.empty().add("wifi").add(spec).add("bt");
        var group = ControlCenterLayoutPlan.Item.group("group:mobile", data, 0, 0, 2, 2);
        activity.updateControlCenterDraft(activity.editorSession().draft().withEnabled(true)
                .withLayoutPlan(ControlCenterLayoutPlan.blank(4).withItem(false, group).encode()));
        ((Button) field("controlCenterPushButton")).performClick();
        awaitPublication();

        setGlobalFiveGEnabled(false);
        assertEquals(List.of("wifi", "bt"), activity.resolvedGridMode(false).items.get(0).specs());
        var editor = (ControlCenterGridEditor) field("controlCenterGridEditor");
        layoutEditor(editor);
        editor.getChildAt(0).performClick();
        Dialog properties = latestDialog();
        View root = properties.getWindow().getDecorView();
        findDescription(root, activity.getString(R.string.ui_control_group_remove_action, activity.tileLabel("bt")))
                .performClick();
        assertEquals(List.of("wifi", spec), draftPlan().regular.items.get(0).specs());
        assertEquals(List.of("wifi"), activity.resolvedGridMode(false).items.get(0).specs());
        properties.dismiss();
        compose.waitForIdle();

        setGlobalFiveGEnabled(true);
        assertEquals(List.of("wifi", spec), activity.resolvedGridMode(false).items.get(0).specs());
        ((Button) field("controlCenterPushButton")).performClick();
        awaitPublication();
        var saved = ControlCenterLayoutPlan.decode(FusionConfigStore.read(activity).controlCenter.layoutPlan);
        assertEquals(List.of("wifi", spec), saved.regular.items.get(0).specs());
    }

    private void setGlobalFiveGEnabled(boolean enabled) {
        activity.showControlCenterTilesDialog();
        Dialog panel = latestDialog();
        Switch toggle = (Switch) findDescription(panel.getWindow().getDecorView(),
                activity.getString(R.string.ui_main_c513c6b4d7) + "5G");
        assertEquals(!enabled, toggle.isChecked());
        toggle.performClick();
        assertEquals(!enabled, activity.editorSession().draft().isHidden(ControlCenterComponentSpec.FIVE_G));
        panel.dismiss();
        compose.waitForIdle();
    }

    @Test public void groupCannotTakeFiveGFromALockedComponentOrAnotherGroup() throws Exception {
        launch();
        String spec = ControlCenterComponentSpec.FIVE_G;
        var group = ControlCenterLayoutPlan.Item.group("group:test", ControlCenterGroupData.empty(), 0, 0, 2, 2);
        var members = group.group.add(spec);
        var change = MainActivity.class.getDeclaredMethod("changeControlGroup", String.class, ControlCenterGroupData.class);
        change.setAccessible(true);
        for (var owner : List.of(ControlCenterLayoutPlan.Item.component(spec, 2, 0, 1, 1).withLocked(true),
                ControlCenterLayoutPlan.Item.group("group:radio", members, 2, 0, 2, 2))) {
            var plan = ControlCenterLayoutPlan.blank(4).withItem(false, group).withItem(false, owner);
            activity.updateControlCenterDraft(activity.editorSession().draft().withLayoutPlan(plan.encode()));
            change.invoke(activity, group.id, members);
            assertEquals(plan.encode(), activity.editorSession().draft().layoutPlan);
        }
    }

    @Test public void groupCannotClaimLockedOrGroupedTilesButCanMoveStandaloneTiles() throws Exception {
        launch();
        var group = ControlCenterLayoutPlan.Item.group("group:test", ControlCenterGroupData.empty(), 0, 0, 2, 2);
        var mode = new ControlCenterLayoutPlan.Mode(4, java.util.Arrays.asList(group,
                ControlCenterLayoutPlan.Item.tile("wifi", 3, 0, 1, 1),
                ControlCenterLayoutPlan.Item.tile("bt", 3, 1, 1, 1).withLocked(true)));
        activity.updateControlCenterDraft(activity.editorSession().draft()
                .withLayoutPlan(ControlCenterLayoutPlan.of(mode, mode).encode()));
        java.lang.reflect.Method change = MainActivity.class.getDeclaredMethod("changeControlGroup", String.class, ControlCenterGroupData.class);
        change.setAccessible(true);
        change.invoke(activity, "group:test", ControlCenterGroupData.empty().add("bt"));
        assertEquals(3, draftPlan().regular.items.size());
        change.invoke(activity, "group:test", ControlCenterGroupData.empty().add("wifi"));
        assertEquals(2, draftPlan().regular.items.size());
        assertEquals(java.util.List.of("wifi"), draftPlan().regular.items.get(0).specs());
        ((Button) field("controlCenterUndoButton")).performClick();
        assertEquals(3, draftPlan().regular.items.size());
    }

    @Test public void groupPublishesOnlyOnExplicitPushAndLockedPropertiesCannotRemoveIt() throws Exception {
        launch();
        var group = ControlCenterLayoutPlan.Item.group("group:test", ControlCenterGroupData.empty().add("wifi"), 0, 0, 2, 2).withLocked(true);
        activity.updateControlCenterDraft(activity.editorSession().draft().withEnabled(true)
                .withLayoutPlan(ControlCenterLayoutPlan.blank(4).withItem(false, group).encode()));
        ControlCenterGridEditor editor = (ControlCenterGridEditor) field("controlCenterGridEditor");
        layoutEditor(editor);
        editor.getChildAt(0).performClick();
        Dialog properties = latestDialog();
        View root = properties.getWindow().getDecorView();
        assertFalse(texts(root, "添加成员").get(0).isEnabled());
        assertFalse(texts(root, "从网格移除").get(0).isEnabled());
        assertFalse(FusionConfigStore.read(activity).controlCenter.enabled);
        properties.dismiss();
        ((Button) field("controlCenterPushButton")).performClick();
        awaitPublication();
        ControlCenterConfig persisted = FusionConfigStore.read(activity).controlCenter;
        assertTrue(persisted.enabled);
        var plan = ControlCenterLayoutPlan.decode(persisted.layoutPlan);
        assertNotNull(plan);
        assertEquals(ControlCenterLayoutPlan.RuntimeLayout.REGULAR, plan.runtimeLayout);
        assertEquals(group.group, plan.regular.items.get(0).group);
        assertTrue(plan.regular.items.get(0).locked);
    }

    @Test public void optionalComponentsShowCaptureAvailabilityWithoutDeletingDraftItems() throws Exception {
        launch();
        texts(activity.getWindow().getDecorView(), activity.getString(R.string.editor_add)).get(0).performClick();
        Dialog choices = latestDialog();
        List<String> initial = new ArrayList<>();
        for (int i = 0; i < choiceList(choices).getAdapter().getCount(); i++) {
            initial.add(choiceList(choices).getAdapter().getItem(i).toString());
        }
        assertTrue(initial.contains("组件 · 设备控制 · 未验证"));
        choices.dismiss();
        ControlCenterActualEditor reference = (ControlCenterActualEditor) field("controlCenterActualPreview");
        reference.setPreview(null, "v1|360|800|Y29udHJvbDptZWRpYQ==,0,0,180,180");
        texts(activity.getWindow().getDecorView(), activity.getString(R.string.editor_add)).get(0).performClick();
        choices = latestDialog();
        List<String> captured = new ArrayList<>();
        for (int i = 0; i < choiceList(choices).getAdapter().getCount(); i++) {
            captured.add(choiceList(choices).getAdapter().getItem(i).toString());
        }
        assertTrue(captured.contains("组件 · 音乐"));
        assertTrue("Module-owned 5G must not be reported missing from a native layout capture",
                captured.contains("组件 · 5G"));
        assertFalse(captured.stream().anyMatch(label -> label.startsWith("组件 · 5G ·")));
        assertTrue(captured.contains("组件 · 设备控制 · 参考布局未包含"));
        assertTrue(captured.contains("组件 · 控制中心卡片 · 参考布局未包含"));
        String absent = "组件 · 设备控制 · 参考布局未包含";
        assertTrue(captured.contains(absent));
        choiceList(choices).performItemClick(null, captured.indexOf(absent), captured.indexOf(absent));
        assertEquals(ControlCenterComponentSpec.DEVICE_CONTROLS, draftPlan().regular.items.get(0).firstSpec);
        assertTrue(ControlCenterLayoutPlan.decode(FusionConfigStore.read(activity).controlCenter.layoutPlan).regular.items.isEmpty());
        ((Button) field("controlCenterUndoButton")).performClick();
        assertTrue(draftPlan().regular.items.isEmpty());
    }

    @Test public void applicationShortcutAppearsWithoutCaptureAndCanBeAddedToDraft() throws Exception {
        android.content.pm.ResolveInfo info = new android.content.pm.ResolveInfo();
        info.serviceInfo = new android.content.pm.ServiceInfo();
        info.serviceInfo.packageName = "com.example.shortcut"; info.serviceInfo.name = "com.example.shortcut.AppTile";
        info.serviceInfo.permission = "android.permission.BIND_QUICK_SETTINGS_TILE";
        info.serviceInfo.exported = true; info.serviceInfo.enabled = true;
        info.serviceInfo.nonLocalizedLabel = "应用测试开关";
        info.serviceInfo.applicationInfo = new android.content.pm.ApplicationInfo();
        info.serviceInfo.applicationInfo.packageName = info.serviceInfo.packageName;
        info.serviceInfo.applicationInfo.enabled = true; info.serviceInfo.applicationInfo.nonLocalizedLabel = "测试应用";
        Shadows.shadowOf(RuntimeEnvironment.getApplication().getPackageManager()).addResolveInfoForIntent(
                new android.content.Intent(android.service.quicksettings.TileService.ACTION_QS_TILE), info);
        launch();
        String persisted = FusionConfigStore.read(activity).controlCenter.layoutPlan;
        texts(activity.getWindow().getDecorView(), activity.getString(R.string.editor_add)).get(0).performClick();
        Dialog choices = latestDialog();
        int target = -1;
        for (int i = 0; i < choiceList(choices).getAdapter().getCount(); i++) {
            String label = choiceList(choices).getAdapter().getItem(i).toString();
            if (label.equals("应用测试开关 · 测试应用")) target = i;
        }
        assertTrue(target >= 0);
        choiceList(choices).performItemClick(null, target, target);
        assertEquals("custom(com.example.shortcut/.apptile)", draftPlan().regular.items.get(0).firstSpec);
        assertEquals(persisted, FusionConfigStore.read(activity).controlCenter.layoutPlan);
    }

    @Test public void threeBlurSlidersEditIndependentDraftFieldsUntilPush() throws Exception {
        launch();
        findDescription(activity.getWindow().getDecorView(), "布局与外观").performClick();
        Dialog dialog = latestDialog();
        View root = dialog.getWindow().getDecorView();
        String[] titles = {"背景模糊", "卡片模糊", "磁贴模糊"};
        int[] values = {0, 40, 75};
        for (int i = 0; i < titles.length; i++) {
            View row = (View) texts(root, titles[i]).get(0).getParent().getParent();
            SeekBar slider = findSeekBar(row);
            assertEquals(100, slider.getMax()); assertEquals(100, slider.getProgress());
            slider.setProgress(values[i]);
            Shadows.shadowOf(slider).getOnSeekBarChangeListener().onProgressChanged(slider, values[i], true);
        }
        ControlCenterConfig draft = activity.editorSession().draft();
        assertEquals(0, draft.backgroundBlur); assertEquals(40, draft.cardBlur); assertEquals(75, draft.tileBlur);
        assertEquals(100, FusionConfigStore.read(activity).controlCenter.cardBlur);
        dialog.dismiss();
        ((Button) field("controlCenterPushButton")).performClick();
        awaitPublication();
        ControlCenterConfig saved = FusionConfigStore.read(activity).controlCenter;
        assertEquals(0, saved.backgroundBlur); assertEquals(40, saved.cardBlur); assertEquals(75, saved.tileBlur);
    }

    private void awaitPublication() throws Exception {
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
        while (activity.savingControlCenter() && System.nanoTime() < deadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
            Thread.sleep(5);
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertFalse(activity.savingControlCenter());
    }

    private void awaitSettings() throws Exception {
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
        while (!activity.settingsLoaded() && System.nanoTime() < deadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
            Thread.sleep(5);
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertTrue(activity.settingsLoaded());
    }

    @Test public void activityRecreationKeepsDraftModeAndRedoWithoutPublishing() throws Exception {
        launch();
        ((Button) field("controlCenterCompactModeButton")).performClick();
        ((Switch) field("controlCenterEnabledSwitch")).performClick();
        activity.updateControlCenterDraft(activity.editorSession().draft().withSpacing(17));
        ((Button) field("controlCenterUndoButton")).performClick();
        android.os.Bundle state = new android.os.Bundle();
        controller.saveInstanceState(state).pause().stop().destroy();
        controller = Robolectric.buildActivity(MainActivity.class).create(state).start().resume().visible();
        activity = controller.get();
        awaitSettings();
        assertTrue(activity.editorSession().compact());
        assertTrue(activity.editorSession().draft().enabled);
        assertTrue(((Button) field("controlCenterRedoButton")).isEnabled());
        ((Button) field("controlCenterRedoButton")).performClick();
        assertEquals(17, activity.editorSession().draft().spacing);
        assertFalse(FusionConfigStore.read(activity).controlCenter.enabled);
    }

    @Test public void newActivityRestoresIndependentDraftAfterPreviousInstanceIsDestroyed() throws Exception {
        launch();
        activity.updateControlCenterDraft(activity.editorSession().draft().withEnabled(true).withBlur(0, 45, 70));
        controller.pause().stop().destroy();
        controller = Robolectric.buildActivity(MainActivity.class).setup().visible();
        activity = controller.get();
        awaitSettings();
        assertTrue(activity.editorSession().isDirty());
        assertEquals(45, activity.editorSession().draft().cardBlur);
        assertTrue(activity.editorSession().canUndo());
        assertFalse(FusionConfigStore.read(activity).controlCenter.enabled);
    }

    @Test public void selectedItemReturnsAfterActivityRecreation() throws Exception {
        ControlCenterGridEditor editor = prepareOverlayPlan(false);
        editor.getChildAt(0).performLongClick();
        assertEquals("wifi", activity.editorSession().selection());
        android.os.Bundle state = new android.os.Bundle();
        controller.saveInstanceState(state).pause().stop().destroy();
        controller = Robolectric.buildActivity(MainActivity.class).create(state).start().resume().visible();
        activity = controller.get();
        awaitSettings();
        editor = (ControlCenterGridEditor) field("controlCenterGridEditor");
        layoutEditor(editor);
        assertEquals("wifi", activity.editorSession().selection());
        assertNotNull(findDescription(editor, "完成画布编辑"));
    }

    @Test public void failedPublicationKeepsUndoAndRetryCommitsTheSameDraft() throws Exception {
        launch();
        activity.updateControlCenterDraft(activity.editorSession().draft().withEnabled(true).withSpacing(17));
        final int[] attempts = {0};
        FusionConfigRepository repository = new FusionConfigRepository(new FusionConfigRepository.Storage() {
            @Override public FusionConfig read() { return FusionConfigStore.read(activity); }
            @Override public FusionConfigStore.WriteResult write(FusionConfig value) {
                return attempts[0]++ == 0
                        ? new FusionConfigStore.WriteResult(false, read(), "disk_failure")
                        : FusionConfigStore.write(activity, value);
            }
        }, Runnable::run, Runnable::run);
        Field storage = MainActivity.class.getDeclaredField("configSession");
        storage.setAccessible(true);
        ((FusionConfigRepository.Session) storage.get(activity)).close();
        storage.set(activity, repository.newSession());
        int history = activity.editorSession().undoCount();
        ((Button) field("controlCenterPushButton")).performClick();
        assertTrue(activity.editorSession().isDirty());
        assertEquals(history, activity.editorSession().undoCount());
        assertEquals(activity.getString(R.string.editor_save_failed),
                ((TextView) field("controlCenterPublishHint")).getText().toString());
        assertFalse(FusionConfigStore.read(activity).controlCenter.enabled);
        ((Button) field("controlCenterPushButton")).performClick();
        assertFalse(activity.editorSession().isDirty());
        assertEquals(17, FusionConfigStore.read(activity).controlCenter.spacing);
        assertEquals(activity.getString(R.string.editor_saved_waiting),
                ((TextView) field("controlCenterPublishHint")).getText().toString());
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void exportBlurSettingsAtNarrowWidth() throws Exception {
        launch();
        findDescription(activity.getWindow().getDecorView(), "布局与外观").performClick();
        View root = latestDialog().getWindow().getDecorView();
        View row = (View) texts(root, "背景模糊").get(0).getParent().getParent();
        ViewGroup content = (ViewGroup) row.getParent();
        content.measure(View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        content.layout(0, 0, 300, content.getMeasuredHeight());
        for (String title : new String[] {"背景模糊", "卡片模糊", "磁贴模糊"}) {
            ViewGroup sliderRow = (ViewGroup) texts(content, title).get(0).getParent().getParent();
            assertEquals(1, texts(sliderRow, "透明").size());
            assertEquals(1, texts(sliderRow, "模糊").size());
            SeekBar slider = findSeekBar(sliderRow);
            assertTrue(MiuixTestActions.width(compose, "slider_" + title) > 100);
            assertTrue(sliderRow.getBottom() <= content.getHeight());
        }
        Bitmap bitmap = Bitmap.createBitmap(300, content.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap); canvas.drawColor(android.graphics.Color.WHITE); content.draw(canvas);
        File directory = new File("build/reports/control-center-materials");
        assertTrue(directory.isDirectory() || directory.mkdirs());
        try (FileOutputStream out = new FileOutputStream(new File(directory, "settings-300.png"))) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out));
        }
        bitmap.recycle();
    }

    private Object field(String name) throws Exception {
        Field field = MainActivity.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(activity);
    }

    private static View findDescription(View view, String description) {
        if (description.contentEquals(view.getContentDescription() == null
                ? "" : view.getContentDescription())) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View match = findDescription(group.getChildAt(i), description);
                if (match != null) return match;
            }
        }
        return null;
    }

    private static SeekBar findSeekBar(View view) {
        if (view instanceof SeekBar) return (SeekBar) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                SeekBar found = findSeekBar(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static int countSpinners(View view) {
        int count = view instanceof android.widget.Spinner ? 1 : 0;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) count += countSpinners(group.getChildAt(i));
        }
        return count;
    }

    private static List<TextView> texts(View view, String text) {
        List<TextView> result = new ArrayList<>();
        if (view instanceof TextView && text.contentEquals(((TextView) view).getText())) {
            result.add((TextView) view);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                result.addAll(texts(group.getChildAt(i), text));
            }
        }
        return result;
    }
}
