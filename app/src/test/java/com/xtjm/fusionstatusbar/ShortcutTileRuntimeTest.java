package com.xtjm.fusionstatusbar;

import android.app.Activity;
import android.content.Context;
import android.graphics.Rect;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import com.xtjm.fusionstatusbar.ControlCenterGroupRuntimeTest.Adapter;
import com.xtjm.fusionstatusbar.ControlCenterGroupRuntimeTest.Factory;
import com.xtjm.fusionstatusbar.ControlCenterGroupRuntimeTest.Holder;
import com.xtjm.fusionstatusbar.ControlCenterGroupRuntimeTest.Item;
import com.xtjm.fusionstatusbar.ControlCenterGroupRuntimeTest.Owner;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ShortcutTileRuntimeTest {
    @Test public void customTilesMountWithoutNativeRecordsAndDetachTheirListeners() throws Exception {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        var tile = ControlCenterLayoutPlan.Item.tile(ShortcutTileConfig.newId(), 0, 0, 2, 1);
        var shortcut = new ShortcutTileConfig.Binding("相机", "camera", 0xff134572,
                ShortcutTileAction.app("com.example.camera"), ShortcutTileAction.none(), ShortcutTileAction.none());
        var settings = ControlCenterConfig.defaults().withEnabled(true)
                .withShortcutActions(ShortcutTileConfig.put("", tile.id, shortcut));
        Adapter adapter = new Adapter();
        Factory factory = new Factory();
        var host = new ControlCenterHostAdapter.Panel(
                new ControlCenterHostAdapter.State(adapter, null, "NORMAL", "VERTICAL"),
                new LinkedHashMap<>(), new LinkedHashMap<>(), new Owner(), factory, Item.class,
                false, false, new LinkedHashMap<>());
        Class<?> type = Class.forName(ControlCenterRuntimeGrid.class.getName() + "$GridState");
        var constructor = type.getDeclaredConstructors()[0];
        constructor.setAccessible(true);
        Object state = constructor.newInstance(adapter, host, Item.class, settings,
                false, 4, List.of(tile), Map.of(), Map.of(), 0, 1);
        Holder carrier = new Holder(new FrameLayout(activity));
        Field field = type.getDeclaredField("outerHolder");
        field.setAccessible(true);
        field.set(state, carrier);
        Method bind = type.getDeclaredMethod("bind");
        bind.setAccessible(true);
        Method dispose = type.getDeclaredMethod("dispose");
        dispose.setAccessible(true);
        View view;
        try {
            bind.invoke(state);
            var viewport = (ControlCenterScaleViewport) carrier.itemView.getChildAt(0);
            var grid = (ViewGroup) ((ViewGroup) viewport.getChildAt(0)).getChildAt(0);
            view = grid.getChildAt(0);
            assertTrue(view instanceof ShortcutTileView);
            assertEquals("相机", view.getContentDescription());
            assertTrue(view.hasOnClickListeners());
            assertTrue(factory.records.isEmpty());
        } finally { dispose.invoke(state); }
        assertFalse(view.hasOnClickListeners());
        assertNull(view.getAccessibilityDelegate());
    }

    @Test public void unboundTapFiresOnceAndRebindingCancelsPendingGestures() throws Exception {
        var field = SystemUiHooks.class.getDeclaredField("currentConfig");
        field.setAccessible(true);
        var previous = field.get(null);
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        var view = new NativeView(activity);
        int[] counts = new int[2];
        view.setOnClickListener(v -> counts[0]++);
        view.setOnLongClickListener(v -> { counts[1]++; return true; });
        activity.setContentView(view);
        View decor = activity.getWindow().getDecorView();
        int size = View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.EXACTLY);
        decor.measure(size, size); decor.layout(0, 0, 500, 500);
        var controller = new ShortcutTileController();
        var binding = new ShortcutTileConfig.Binding("", "auto", 0xff154678, ShortcutTileAction.none(),
                ShortcutTileAction.system(DesktopConfig.ACTION_RECENTS), ShortcutTileAction.none());
        var settings = ControlCenterConfig.defaults().withEnabled(true)
                .withShortcutActions(ShortcutTileConfig.put("", "wifi", binding));
        try {
            field.set(null, FusionConfig.defaults().withControlCenter(settings));
            controller.bind(view, "wifi", binding, settings);
            Rect area = new Rect();
            assertTrue(view.getGlobalVisibleRect(area));
            send(controller, area, MotionEvent.ACTION_DOWN, 10, true);
            send(controller, area, MotionEvent.ACTION_UP, 70, true);
            assertEquals(0, counts[0]);
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ViewConfiguration.getDoubleTapTimeout() + 5L));
            assertEquals(1, counts[0]);
            send(controller, area, MotionEvent.ACTION_DOWN, 500, true);
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ViewConfiguration.getLongPressTimeout() + 5L));
            send(controller, area, MotionEvent.ACTION_UP, 1100, true);
            assertEquals(1, counts[1]);
            view.mode = "EDIT";
            send(controller, area, MotionEvent.ACTION_DOWN, 1200, false);
            view.mode = "NORMAL";
            send(controller, area, MotionEvent.ACTION_DOWN, 1250, true);
            send(controller, area, MotionEvent.ACTION_UP, 1310, true);
            field.set(null, FusionConfig.defaults());
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
            assertEquals(1, counts[0]);
        } finally {
            controller.release();
            field.set(null, previous);
        }
    }

    public static final class NativeView extends FrameLayout {
        public String mode = "NORMAL";
        NativeView(Context context) { super(context); }
    }

    private static void send(ShortcutTileController controller, Rect rect, int action, long time, boolean expected) {
        MotionEvent event = MotionEvent.obtain(time, time, action, rect.centerX(), rect.centerY(), 0);
        try { assertEquals(expected, controller.dispatch(event)); }
        finally { event.recycle(); }
    }
}
