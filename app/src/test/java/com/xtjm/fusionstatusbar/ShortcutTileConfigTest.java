package com.xtjm.fusionstatusbar;

import android.os.Bundle;

import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ShortcutTileConfigTest {
    private static final ShortcutTileAction NONE = ShortcutTileAction.none();

    private static ShortcutTileConfig.Binding binding(String name, ShortcutTileAction action) {
        return new ShortcutTileConfig.Binding(name, "star", 0xff345678, action,
                ShortcutTileAction.system(DesktopConfig.ACTION_RECENTS), NONE);
    }

    @Test public void reorderedAndDuplicatedTilesHaveIndependentActionsAcrossUndoAndRestore() {
        String first = ShortcutTileConfig.newId(), second = ShortcutTileConfig.newId();
        var target = binding("出行", ShortcutTileAction.app("com.example.route"));
        var copy = binding("车票", ShortcutTileAction.link("reader://ticket#Intent;package=com.example.reader;end", true));
        String one = ShortcutTileConfig.put("", first, target);
        String both = ShortcutTileConfig.put(one, second, copy);
        var regular = new ControlCenterLayoutPlan.Mode(4, List.of(
                ControlCenterLayoutPlan.Item.tile(second, 0, 0, 1, 1),
                ControlCenterLayoutPlan.Item.tile(first, 1, 0, 2, 1)));
        var plan = ControlCenterLayoutPlan.of(regular, new ControlCenterLayoutPlan.Mode(3, List.of()));
        var config = ControlCenterConfig.defaults().withEnabled(true).withLayoutPlan(plan.encode())
                .withShortcutActions(both);
        var session = new ControlCenterEditorSession(config);
        assertTrue(session.edit(ShortcutTileConfig.retainPlaced(config.withLayoutPlan(
                plan.removeItem(false, first).encode()))));
        assertNull(ShortcutTileConfig.read(session.draft().shortcutActions).get(first));
        assertEquals(copy, ShortcutTileConfig.read(session.draft().shortcutActions).get(second));
        var restored = ControlCenterEditorSession.restore(config, session.serialize());
        assertTrue(restored.undo());
        assertEquals(target, ShortcutTileConfig.read(restored.draft().shortcutActions).get(first));
        assertEquals(copy, ShortcutTileConfig.read(restored.draft().shortcutActions).get(second));
        assertTrue(restored.redo());
        assertNull(ShortcutTileConfig.read(restored.draft().shortcutActions).get(first));
    }

    @Test public void aLandscapeOnlyBindingPersistsUntilTheLastCopyIsRemoved() {
        var action = binding("", ShortcutTileAction.system(DesktopConfig.ACTION_NOTIFICATIONS));
        var mode = new ControlCenterLayoutPlan.Mode(4, List.of(ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 1, 1)));
        var layout = ControlCenterLayoutPlan.of(mode, mode);
        var config = ControlCenterConfig.defaults().withLandscapePlan(layout.encode())
                .withShortcutActions(ShortcutTileConfig.put("", "wifi", action));
        assertEquals(config.shortcutActions, ShortcutTileConfig.retainPlaced(config).shortcutActions);
        Bundle snapshot = new Bundle();
        config.writeTo(snapshot);
        assertEquals(action, ShortcutTileConfig.read(ControlCenterConfig.fromBundle(snapshot).shortcutActions).get("wifi"));
        assertTrue(ShortcutTileConfig.retainPlaced(config.withLandscapePlan("")).shortcutActions.isEmpty());
        assertTrue(ShortcutTileConfig.put(config.shortcutActions, "wifi", ShortcutTileConfig.Binding.empty()).isEmpty());
    }

    @Test public void rootBelongsOnlyToAValidatedIntentAndOnlyFixedPresetsAreAccepted() {
        assertFalse(new ShortcutTileAction(DesktopConfig.ACTION_LAUNCH_APP, "org.sample.app", true).valid());
        assertFalse(new ShortcutTileAction(DesktopConfig.ACTION_LOCK_DEVICE, "custom", false).valid());
        assertFalse(ShortcutTileAction.link("shell cmd media_session dispatch next", true).valid());
        assertFalse(ShortcutTileAction.system(DesktopConfig.ACTION_CLEAR_MEMORY).valid());
        var link = ShortcutTileAction.link("searchevo://main/shortcutsAdd?pkgName=com.example.reader&url=reader%253A%252F%252Fbook", false);
        assertTrue(link.valid());
        assertEquals("com.example.reader", link.packageName());
        assertEquals(link, ShortcutTileAction.decode(link.encode()));
    }

    @Test public void oversizedEditDoesNotReplaceThePreviousSnapshot() {
        String id = ShortcutTileConfig.newId();
        String payload = "example://item?q=" + "a".repeat(18000) + "#Intent;package=com.example.target;end";
        var bound = binding("大链接", ShortcutTileAction.link(payload, false));
        String stored = ShortcutTileConfig.put("", id, bound);
        stored = ShortcutTileConfig.put(stored, ShortcutTileConfig.newId(), bound);
        assertTrue(ShortcutTileConfig.valid(stored));
        assertNull(ShortcutTileConfig.put(stored, ShortcutTileConfig.newId(), bound));
        assertEquals(bound, ShortcutTileConfig.read(stored).get(id));
        assertFalse(ShortcutTileConfig.valid("[[\"wifi\",\"bad\"]]"));
    }
}
