package com.xtjm.fusionstatusbar;

import android.app.Activity;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class ControlCenter5GRuntimeTest {
    @Test public void runtimeGridCreatesAndReleasesModuleOwnedTileWithoutNativeRecord() throws Exception {
        ControlCenterRuntimeAvailabilityTest.Adapter adapter =
                new ControlCenterRuntimeAvailabilityTest.Adapter();
        adapter.redistribute(false);
        ControlCenterLayoutPlan.Item item = ControlCenterLayoutPlan.Item.component(
                ControlCenterComponentSpec.FIVE_G, 0, 0, 1, 1)
                .withShape(ControlCenterLayoutPlan.Shape.CIRCLE, 0);
        ControlCenterConfig settings = ControlCenterConfig.defaults().withEnabled(true)
                .withLayoutPlan(ControlCenterLayoutPlan.blank(4)
                        .withMode(false, new ControlCenterLayoutPlan.Mode(4, List.of(item)))
                        .forPublication(false).encode());

        ControlCenterRuntimeGrid.GridView grid = bind(adapter, settings);
        assertEquals(1, grid.getChildCount());
        assertTrue(grid.getChildAt(0) instanceof ControlCenter5GTileView);
        assertTrue(adapter.qsListController.addedTiles.stream()
                .noneMatch(record -> "custom_5g".equals(record.getSpec())));

        ControlCenter5GTileView tile = (ControlCenter5GTileView) grid.getChildAt(0);
        assertTrue(tile.hasOnClickListeners());
        ControlCenterRuntimeGrid.clear(adapter, false);
        assertFalse(tile.hasOnClickListeners());
    }

    private ControlCenterRuntimeGrid.GridView bind(ControlCenterRuntimeAvailabilityTest.Adapter adapter,
            ControlCenterConfig settings) throws Exception {
        assertTrue(ControlCenterRuntimeGrid.apply(adapter, settings, getClass().getClassLoader()));
        Object state = ControlCenterRuntimeGrid.retain(adapter);
        assertNotNull(state);
        Field outerHolder = state.getClass().getDeclaredField("outerHolder");
        outerHolder.setAccessible(true);
        outerHolder.set(state, new GridHolder(new FrameLayout(RuntimeEnvironment.getApplication())));
        Method bind = state.getClass().getDeclaredMethod("bind");
        bind.setAccessible(true);
        bind.invoke(state);
        var grid = (ControlCenterRuntimeGrid.GridView) ControlCenterRuntimeGrid.readField(state, "grid");
        assertNotNull(grid);
        return grid;
    }

    @Test public void groupedFiveGKeepsNativeNeighborAndOwnsItsShortcutUntilUnbound() throws Exception {
        var adapter = new ControlCenterRuntimeAvailabilityTest.Adapter();
        var factory = new ControlCenterRuntimeAvailabilityTest.AppController();
        adapter.qsListController.qsController = factory;
        adapter.qsListController.bindViews = true;
        String spec = ControlCenterComponentSpec.FIVE_G;
        var group = ControlCenterLayoutPlan.Item.group("group:network",
                ControlCenterGroupData.empty().add("wifi").add(spec), 0, 0, 2, 2);
        var action = new ShortcutTileConfig.Binding("", "auto", ShortcutTileConfig.DEFAULT_COLOR,
                ShortcutTileAction.none(), ShortcutTileAction.none(),
                ShortcutTileAction.system(DesktopConfig.ACTION_NOTIFICATIONS));
        var settings = ControlCenterConfig.defaults().withEnabled(true)
                .withShortcutActions(ShortcutTileConfig.put("", spec, action))
                .withLayoutPlan(ControlCenterLayoutPlan.blank(4)
                        .withItem(false, group).forPublication(false).encode());
        try {
            var grid = bind(adapter, settings);
            assertEquals(0, factory.created);
            var records = (Map<?, ?>) ControlCenterRuntimeGrid.readField(
                    ControlCenterRuntimeGrid.retain(adapter), "records");
            assertEquals(Set.of("wifi"), records.keySet());
            var surface = (ControlCenterGroupView) grid.getChildAt(0);
            assertEquals(2, surface.getChildCount());
            assertNull(surface.getChildAt(0).getAccessibilityDelegate());
            var entry = (ControlCenterGroupEntry) surface.getChildAt(1);
            var tile = (ControlCenter5GTileView) entry.iconView();
            assertTrue(tile.hasOnClickListeners());
            assertNotNull(entry.getAccessibilityDelegate());
            assertEquals("5G", ((TextView) entry.getChildAt(1)).getText().toString());
            assertEquals(tile.getStateDescription(), ((TextView) entry.getChildAt(2)).getText().toString());

            ControlCenterRuntimeGrid.clear(adapter, false);
            assertFalse(tile.hasOnClickListeners());
            assertFalse(entry.hasOnClickListeners());
            assertNull(entry.getAccessibilityDelegate());

            adapter.redistribute(false);
            var hidden = bind(adapter, settings.withHidden(spec));
            var remaining = (ControlCenterGroupView) hidden.getChildAt(0);
            assertEquals(List.of("wifi"), remaining.item().specs());
            assertEquals(List.of("wifi", spec),
                    ControlCenterLayoutPlan.decode(settings.layoutPlan).regular.items.get(0).specs());
        } finally {
            ControlCenterRuntimeGrid.clear(adapter, false);
        }
    }

    @Test @Config(qualifiers = "zh-rCN")
    public void groupedFiveGLabelAndIconBothToggleAndRefreshTheSubtitle() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        var radio = new ControlCenter5GTileViewTest.FakeRadio();
        var tile = new ControlCenter5GTileView(activity, new ControlCenter5GController(radio));
        var entry = new ControlCenterGroupEntry(activity, tile, true, false,
                () -> new String[]{"5G", tile.getStateDescription().toString()});
        try {
            activity.setContentView(entry);
            var subtitle = (TextView) entry.getChildAt(2);
            assertEquals("已关闭", subtitle.getText().toString());
            assertTrue(entry.performClick());
            assertTrue(radio.enabled);
            assertEquals("已开启", subtitle.getText().toString());
            assertTrue(tile.performClick());
            assertFalse(radio.enabled);
            assertEquals("已关闭", subtitle.getText().toString());
        } finally {
            tile.release();
            entry.release();
            activity.finish();
        }
    }

    @Test public void disabledFiveGComponentIsOmittedFromTheRuntimeGrid() throws Exception {
        ControlCenterRuntimeAvailabilityTest.Adapter adapter =
                new ControlCenterRuntimeAvailabilityTest.Adapter();
        adapter.redistribute(false);
        ControlCenterLayoutPlan.Item fiveG = ControlCenterLayoutPlan.Item.component(
                ControlCenterComponentSpec.FIVE_G, 1, 0, 1, 1)
                .withShape(ControlCenterLayoutPlan.Shape.CIRCLE, 0);
        ControlCenterLayoutPlan.Item wifi = ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 1, 1);
        ControlCenterConfig settings = ControlCenterConfig.defaults().withEnabled(true)
                .withHidden(ControlCenterComponentSpec.FIVE_G)
                .withLayoutPlan(ControlCenterLayoutPlan.blank(4)
                        .withMode(false, new ControlCenterLayoutPlan.Mode(4, List.of(wifi, fiveG)))
                        .forPublication(false).encode());

        assertTrue(ControlCenterRuntimeGrid.apply(adapter, settings, getClass().getClassLoader()));
        Object state = ControlCenterRuntimeGrid.retain(adapter);
        assertNotNull(state);
        @SuppressWarnings("unchecked")
        List<ControlCenterLayoutPlan.Item> installed = (List<ControlCenterLayoutPlan.Item>)
                ControlCenterRuntimeGrid.readField(state, "items");
        assertEquals(1, installed.size());
        assertEquals("wifi", installed.get(0).firstSpec);
        assertFalse(installed.stream().anyMatch(item ->
                ControlCenterComponentSpec.FIVE_G.equals(item.firstSpec)));
    }

    public static final class GridHolder {
        public final FrameLayout itemView;
        GridHolder(FrameLayout itemView) { this.itemView = itemView; }
        public boolean getAttached$miui_controlcenter_release() { return false; }
    }
}
