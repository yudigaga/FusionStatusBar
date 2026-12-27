package com.xtjm.fusionstatusbar;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "zh-rCN-w360dp-h800dp-mdpi")
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
public class ControlCenterGlobalTileAvailabilityTest {
    @org.junit.Rule public final androidx.compose.ui.test.junit4.ComposeTestRule compose = MiuixTestActions.rule();
    private static final String APPLICATION_SPEC = "custom(com.example.global/.apptile)";
    private static final String APPLICATION_LABEL = "测试应用开关 · 测试应用";
    private ActivityController<MainActivity> controller;
    private MainActivity activity;

    @Test public void freshAddCatalogOffersTheModuleOwnedFiveGTIleWithoutTheOtherModulesSpec() throws Exception {
        launch("");
        List<String> available = candidates();
        assertTrue(available.contains(ControlCenterComponentSpec.FIVE_G));
        assertFalse(available.contains("custom_5g"));
    }

    @Test public void capturedHostStockTilesEnterTheAddListWithoutBeingInTheVisibleLayout() throws Exception {
        launch("");
        strings("controlCenterNativeCatalog").addAll(List.of("aitranslate", "aisubtitles", "modes_dnd"));

        List<String> available = candidates();
        assertTrue(available.contains("aitranslate"));
        assertTrue(available.contains("aisubtitles"));
        assertTrue(available.contains("modes_dnd"));
        assertFalse(activity.editorSession().draft().layoutPlan.contains("aitranslate"));
        assertFalse(activity.editorSession().draft().layoutPlan.contains("aisubtitles"));
        assertFalse(activity.editorSession().draft().layoutPlan.contains("modes_dnd"));
    }

    @Test public void hostTranslationAndCaptionTilesHaveRecognizableLabelsWhileUnknownSpecsStayUnchanged() throws Exception {
        launch("");

        assertEquals("翻译", activity.tileLabel("aitranslate"));
        assertEquals("实时字幕", activity.tileLabel("aisubtitles"));
        assertEquals("模式", activity.tileLabel("dnd"));
        assertEquals("勿扰", activity.tileLabel("modes_dnd"));
        assertEquals("oem_new_toggle", activity.tileLabel("oem_new_toggle"));
    }

    @Test public void hostCatalogTitlesDoNotDependOnAnExistingCanvasOrInstalledTileServices() throws Exception {
        launch("");
        setField("controlCenterAppTiles", List.of());
        String[] specs = ("bt,autobrightness,night,papermode,custom(com.miui.screenrecorder/.service.quickservice),"
                + "hotspot,wirelesspower,custom(com.miui.mishare.connectivity/.tile.misharetileservice),"
                + "custom(tornaco.apps.shortx/.ui.service.tile.tile2),aisubtitles,vowifi1,vowifi2,googlehome,"
                + "googlepay,cell,wifi,airplane,mute,screenshot,flashlight,rotation,screenlock,dtmdtm,scanner,"
                + "quietmode,batterysaver,uwb_shp,aitranslate,voicetrans,freeformhang,vibrate,sync,nfc,"
                + "dolbyatomssound,gps,work,edit,hearingassisttile,controls,wallet,satellite,taskmanager,"
                + "settings,camerahandle,carsickness,internet,dnd,modes_dnd,cast,saver,cameratoggle,mictoggle,"
                + "alarm,dark,qr_code_scanner,record_issue,notes,inversion,reduce_brightness,onehanded,"
                + "color_correction,dream,font_scaling,hearing_devices").split(",");
        strings("controlCenterNativeCatalog").addAll(List.of(specs));
        assertTrue(candidates().containsAll(List.of(specs)));
        for (String key : specs) {
            String label = activity.tileLabel(key);
            assertFalse(key, label.isBlank());
            assertNotEquals(key, label);
        }
        assertEquals("工作台", activity.tileLabel(" DtmDtm "));
        assertEquals("谷歌智能家居", activity.tileLabel("googlehome"));
        assertEquals("谷歌支付", activity.tileLabel("googlepay"));
        assertEquals("一指连", activity.tileLabel("uwb_shp"));
        assertEquals("同声传译", activity.tileLabel("voicetrans"));
        assertEquals("迷你小窗", activity.tileLabel("freeformhang"));
        assertEquals("杜比全景声", activity.tileLabel("dolbyatomssound"));
        assertEquals("工作应用", activity.tileLabel("work"));
        assertEquals("耳机辅助收听", activity.tileLabel("hearingassisttile"));
        assertEquals("助听装置", activity.tileLabel("hearing_devices"));
        assertEquals("手柄充电", activity.tileLabel("camerahandle"));
        assertEquals("晕车缓解", activity.tileLabel("carsickness"));
        assertEquals("投屏", activity.tileLabel("custom(com.milink.service/com.milink.ui.service.MiLinkTileService)"));
        assertEquals("小米互传", activity.tileLabel("custom(com.miui.mishare.connectivity/com.miui.mishare.connectivity.tile.MiShareTileService)"));
        assertEquals("录屏", activity.tileLabel("custom(com.miui.screenrecorder/.service.QuickService)"));
        assertEquals("ShortX 磁贴 2", activity.tileLabel("custom(tornaco.apps.shortx/.ui.service.tile.Tile2)"));
    }

    @Test public void rawServiceClassFallsBackButAnAppDefinedNameWins() throws Exception {
        launch("");
        String service = "custom(tornaco.apps.shortx/.ui.service.tile.Tile2)";
        setField("controlCenterAppTiles", List.of(new ControlCenterAppTiles.Entry(
                service, "tornaco.apps.shortx.ui.service.tile.Tile2", "tornaco.apps.shortx", null)));
        assertEquals("ShortX 磁贴 2", activity.tileLabel(service));
        setField("controlCenterAppTiles", List.of(new ControlCenterAppTiles.Entry(
                service, "打开工具箱", "ShortX", null)));
        assertEquals("打开工具箱 · ShortX", activity.tileLabel(service));
    }

    @Test public void capturedSystemLabelOverridesTheFallbackWithoutChangingTheNativeSpec() throws Exception {
        launch("");
        ControlCenterCapturedStyle style = new ControlCenterCapturedStyle(
                ControlCenterLayoutPlan.Shape.CIRCLE, 0, 1, "原生模式", "", -1, null);
        String capture = new org.json.JSONObject().put("version", 3)
                .put("bounds", "v1|360|800|ZG5k,0,0,80,80")
                .put("styles", new org.json.JSONObject().put("dnd", style.toJson())).toString();
        ((ControlCenterActualEditor) field("controlCenterActualPreview")).setPreview(null, capture);

        assertEquals("原生模式", activity.tileLabel("dnd"));
    }

    @Test public void capturedConnectionStateKeepsStableTitlesWhileNativeOnlyTilesKeepTheirHostLabels() throws Exception {
        launch("");
        String[] specs = {"wifi", "bt", "dnd", "oem_new_toggle", "dtmdtm", "uwb_shp"};
        String[] labels = {"Home network", "Buds device", "原生模式", "原生传感器", " DTMDTM ", "uwb_shp"};
        org.json.JSONObject styles = new org.json.JSONObject();
        StringBuilder bounds = new StringBuilder("v1|540|800");
        for (int i = 0; i < specs.length; i++) {
            ControlCenterCapturedStyle style = new ControlCenterCapturedStyle(
                    ControlCenterLayoutPlan.Shape.CIRCLE, 0, 1, labels[i], "", -1, null);
            styles.put(specs[i], style.toJson());
            String encoded = android.util.Base64.encodeToString(
                    specs[i].getBytes(java.nio.charset.StandardCharsets.UTF_8), android.util.Base64.NO_WRAP);
            bounds.append('|').append(encoded).append(',').append(i * 80).append(",0,80,80");
        }
        String capture = new org.json.JSONObject().put("version", 3)
                .put("bounds", bounds.toString()).put("styles", styles).toString();
        ((ControlCenterActualEditor) field("controlCenterActualPreview")).setPreview(null, capture);

        assertEquals("Wi-Fi", activity.tileLabel("wifi"));
        assertEquals("蓝牙", activity.tileLabel("bt"));
        assertEquals("原生模式", activity.tileLabel("dnd"));
        assertEquals("原生传感器", activity.tileLabel("oem_new_toggle"));
        assertEquals("工作台", activity.tileLabel("dtmdtm"));
        assertEquals("一指连", activity.tileLabel("uwb_shp"));
    }

    @Test public void moduleOwnedFiveGSwitchAddsAndRemovesTheTileFromTheCatalog() throws Exception {
        launch("");
        Dialog panel = openPanel();
        Switch toggle = requiredSwitch(panel, "5G");
        assertTrue(toggle.isChecked());
        assertTrue(candidates().contains(ControlCenterComponentSpec.FIVE_G));

        toggle.performClick();
        assertTrue(activity.editorSession().draft().isHidden(ControlCenterComponentSpec.FIVE_G));
        assertFalse(candidates().contains(ControlCenterComponentSpec.FIVE_G));
        panel.dismiss();

        Dialog reopened = openPanel();
        Switch disabled = requiredSwitch(reopened, "5G");
        assertFalse(disabled.isChecked());
        disabled.performClick();
        assertFalse(activity.editorSession().draft().isHidden(ControlCenterComponentSpec.FIVE_G));
        assertTrue(candidates().contains(ControlCenterComponentSpec.FIVE_G));
    }

    @Test public void applicationAliasesHaveOneRecoverableGlobalSwitch() throws Exception {
        String full = "custom(com.example.global/com.example.global.apptile)";
        launch(full);
        setField("controlCenterAppTiles", List.of(new ControlCenterAppTiles.Entry(
                "custom(com.example.global/.AppTile)", "测试应用开关", "测试应用", null)));
        strings("controlCenterCapturedSpecs").add(full);
        Dialog panel = openPanel();
        assertEquals(1, countLabels(panel.getWindow().getDecorView(), APPLICATION_LABEL));
        Switch toggle = requiredSwitch(panel, APPLICATION_LABEL);
        assertFalse(toggle.isChecked());
        assertTrue(activity.editorSession().draft().isHidden(full));
        assertTrue(activity.editorSession().draft().isHidden(APPLICATION_SPEC));
        toggle.performClick();
        assertFalse(activity.editorSession().draft().isHidden(full));
        assertFalse(activity.editorSession().draft().isHidden(APPLICATION_SPEC));
        assertEquals(1, candidates().stream().filter(spec -> spec.equals(full) || spec.equals(APPLICATION_SPEC)).count());
    }

    private static int countLabels(View view, String label) {
        int count = view instanceof TextView text && label.contentEquals(text.getText()) ? 1 : 0;
        if (view instanceof ViewGroup group) for (int i = 0; i < group.getChildCount(); i++) {
            count += countLabels(group.getChildAt(i), label);
        }
        return count;
    }

    @Before public void isolateApplicationRepository() throws Exception {
        Field repository = FusionConfigRepository.class.getDeclaredField("application");
        repository.setAccessible(true);
        repository.set(null, null);
    }

    @After public void close() {
        if (controller != null) controller.pause().stop().destroy();
    }

    @Test public void discoveredApplicationCanBeDisabledAndRestoredWithoutPublishingOrChangingEitherLayout() throws Exception {
        launch("");
        setField("controlCenterAppTiles", List.of(new ControlCenterAppTiles.Entry(
                "custom(com.example.global/.AppTile)", "测试应用开关", "测试应用", null)));
        ControlCenterConfig originalDraft = activity.editorSession().draft();
        ControlCenterConfig published = FusionConfigStore.read(activity).controlCenter;
        assertTrue(candidates().contains(APPLICATION_SPEC));

        Dialog first = openPanel();
        Switch available = requiredSwitch(first, APPLICATION_LABEL);
        assertTrue(available.isChecked());
        available.performClick();
        assertTrue(activity.editorSession().draft().isHidden(APPLICATION_SPEC));
        assertFalse(candidates().contains(APPLICATION_SPEC));
        assertConfigEquals(originalDraft, activity.editorSession().draft(), true);
        assertConfigEquals(published, FusionConfigStore.read(activity).controlCenter, false);
        first.dismiss();

        Dialog reopened = openPanel();
        Switch disabled = requiredSwitch(reopened, APPLICATION_LABEL);
        assertFalse("A disabled application must remain reachable in the global panel", disabled.isChecked());
        disabled.performClick();
        assertFalse(activity.editorSession().draft().isHidden(APPLICATION_SPEC));
        assertTrue("Re-enabling an application returns it to add candidates", candidates().contains(APPLICATION_SPEC));
        assertConfigEquals(originalDraft, activity.editorSession().draft(), false);
        assertConfigEquals(published, FusionConfigStore.read(activity).controlCenter, false);
    }

    @Test public void undiscoveredLegacyHiddenApplicationRetainsARecoverySwitch() throws Exception {
        String missing = "custom(com.example.uninstalled/.oldtile)";
        launch(missing);
        setField("controlCenterAppTiles", List.of());
        ControlCenterConfig originalDraft = activity.editorSession().draft();
        ControlCenterConfig published = FusionConfigStore.read(activity).controlCenter;
        assertFalse(candidates().contains(missing));

        Dialog panel = openPanel();
        Switch recovery = requiredSwitch(panel, missing);
        assertFalse(recovery.isChecked());
        recovery.performClick();
        assertFalse(activity.editorSession().draft().isHidden(missing));
        assertConfigEquals(originalDraft, activity.editorSession().draft(), true);
        assertConfigEquals(published, FusionConfigStore.read(activity).controlCenter, false);
        assertTrue("Recovery remains a draft until explicitly published", published.isHidden(missing));
    }

    @Test public void capturedTilesAreManageableWhileLargeComponentsStayOutsideTheGlobalTilePanel() throws Exception {
        launch("");
        String captured = "oem_sensor_toggle";
        strings("controlCenterCapturedSpecs").add(captured);
        String[] components = {ControlCenterComponentSpec.MEDIA, ControlCenterComponentSpec.BRIGHTNESS,
                ControlCenterComponentSpec.VOLUME, ControlCenterComponentSpec.DEVICE_CENTER};
        strings("controlCenterNativeCatalog").addAll(List.of(components));
        ControlCenterConfig originalDraft = activity.editorSession().draft();
        ControlCenterConfig published = FusionConfigStore.read(activity).controlCenter;

        Dialog panel = openPanel();
        Switch toggle = requiredSwitch(panel, captured);
        assertTrue(toggle.isChecked());
        for (String component : components) {
            assertNull("Large components are controlled through the canvas: " + component,
                    findSwitch(panel.getWindow().getDecorView(), ControlCenterComponentSpec.label(component)));
        }
        toggle.performClick();
        assertTrue(activity.editorSession().draft().isHidden(captured));
        assertFalse(candidates().contains(captured));
        assertConfigEquals(originalDraft, activity.editorSession().draft(), true);
        assertConfigEquals(published, FusionConfigStore.read(activity).controlCenter, false);
    }

    private void launch(String hidden) throws Exception {
        ControlCenterLayoutPlan plan = ControlCenterLayoutPlan.of(
                new ControlCenterLayoutPlan.Mode(5, List.of(
                        ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 2, 1),
                        ControlCenterLayoutPlan.Item.tile(APPLICATION_SPEC, 2, 0, 1, 1))),
                new ControlCenterLayoutPlan.Mode(3, List.of(
                        ControlCenterLayoutPlan.Item.tile("bt", 0, 0, 1, 1),
                        ControlCenterLayoutPlan.Item.tile(APPLICATION_SPEC, 1, 0, 1, 2)))).forPublication(false);
        ControlCenterConfig config = ControlCenterConfig.defaults().withEnabled(true)
                .withHidden(hidden).withLayoutPlan(plan.encode());
        FusionConfigStore.write(RuntimeEnvironment.getApplication(), FusionConfig.defaults().withControlCenter(config));
        controller = Robolectric.buildActivity(MainActivity.class).setup().visible();
        activity = controller.get();
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
        while ((!activity.settingsLoaded() || (boolean) field("controlCenterAppTilesLoading"))
                && System.nanoTime() < deadline) {
            ShadowLooper.idleMainLooper();
            Thread.sleep(5);
        }
        ShadowLooper.idleMainLooper();
        assertTrue(activity.settingsLoaded());
        assertFalse((boolean) field("controlCenterAppTilesLoading"));
        assertEquals(plan.encode(), activity.editorSession().draft().layoutPlan);
    }

    private Dialog openPanel() {
        activity.showControlCenterTilesDialog();
        compose.waitForIdle();
        ShadowLooper.idleMainLooper();
        Dialog dialog = MiuixTestWindows.latest();
        assertNotNull(dialog);
        assertTrue(dialog.isShowing());
        return dialog;
    }

    private static Switch requiredSwitch(Dialog dialog, String title) {
        Switch toggle = findSwitch(dialog.getWindow().getDecorView(), title);
        assertNotNull("Missing global switch for " + title, toggle);
        return toggle;
    }

    private static Switch findSwitch(View view, String title) {
        if (view instanceof LinearLayout row && row.getChildCount() >= 2
                && row.getChildAt(0) instanceof LinearLayout texts
                && texts.getChildCount() > 0 && texts.getChildAt(0) instanceof TextView label
                && title.contentEquals(label.getText()) && row.getChildAt(1) instanceof Switch toggle) {
            return toggle;
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                Switch match = findSwitch(group.getChildAt(i), title);
                if (match != null) return match;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private List<String> candidates() throws Exception {
        Method method = MainActivity.class.getDeclaredMethod("availableControlGridSpecs");
        method.setAccessible(true);
        return (List<String>) method.invoke(activity);
    }

    @SuppressWarnings("unchecked")
    private List<String> strings(String name) throws Exception { return (List<String>) field(name); }

    private Object field(String name) throws Exception {
        Field field = MainActivity.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(activity);
    }

    private void setField(String name, Object value) throws Exception {
        Field field = MainActivity.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(activity, value);
    }

    private static void assertConfigEquals(ControlCenterConfig expected, ControlCenterConfig actual, boolean allowHiddenChange) {
        Bundle before = new Bundle(), after = new Bundle();
        expected.writeTo(before);
        actual.writeTo(after);
        assertEquals(before.keySet(), after.keySet());
        for (String key : before.keySet()) {
            if (allowHiddenChange && ControlCenterConfig.KEY_HIDDEN.equals(key)) continue;
            assertEquals(key, before.get(key), after.get(key));
        }
    }
}
