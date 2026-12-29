package com.xtjm.fusionstatusbar;

import io.github.libxposed.api.XposedInterface;
import java.lang.ref.WeakReference;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class ControlCenterEditButtonRuntimeTest {
    @Test public void toggleRedistributesOnlyTheEditRowAndRestoresCurrentNativeAvailability() throws Throwable {
        var settings = ControlCenterConfig.defaults();
        var base = FusionConfig.defaults().withControlCenter(settings);
        var hidden = base.withControlCenter(settings.withHideEditButton(true));
        var changes = RuntimeConfigDiff.between(base, hidden);
        assertTrue(changes.controlCenterEditButton);
        assertFalse(changes.controlCenterLayout);
        assertFalse(changes.controlCenterMaterials);
        assertFalse(changes.controlCenterHeader);
        assertFalse(changes.statusBar);
        assertFalse(changes.systemMenus);
        assertFalse(changes.notificationSurfaces);
        var distributor = new Distributor();
        var hooks = SystemUiHooks.class;
        FusionConfig previous = ReflectionHelpers.getStaticField(hooks, "currentConfig");
        boolean applied = ReflectionHelpers.getStaticField(hooks, "configApplied");
        WeakReference<?> original = ReflectionHelpers.getStaticField(hooks, "controlCenterDistributorRef");
        try {
            ReflectionHelpers.setStaticField(hooks, "currentConfig", base);
            ReflectionHelpers.setStaticField(hooks, "configApplied", true);
            ReflectionHelpers.setStaticField(hooks, "controlCenterDistributorRef", new WeakReference<>(distributor));
            assertTrue(distributor.available());
            apply(hidden);
            assertEquals(List.of("devices", "footer"), distributor.displayed);
            assertEquals(1, distributor.refreshes);
            apply(hidden.withRevision(12));
            assertEquals(1, distributor.refreshes);
            apply(base);
            assertEquals(List.of("devices", "edit", "footer"), distributor.displayed);
            apply(hidden);
            distributor.nativeAvailable = false;
            apply(base);
            assertEquals(List.of("devices", "footer"), distributor.displayed);
            assertEquals(4, distributor.refreshes);
        } finally {
            ReflectionHelpers.setStaticField(hooks, "controlCenterDistributorRef", original);
            ReflectionHelpers.setStaticField(hooks, "currentConfig", previous);
            ReflectionHelpers.setStaticField(hooks, "configApplied", applied);
        }
    }

    @Test public void hideWorksWithAPublishedCanvasAndLeavesTheTilePlanUntouched() throws Throwable {
        var settings = ControlCenterConfig.defaults().withEnabled(true).withLayoutPlan(
                ControlCenterLayoutPlan.blank(4).withItem(false,
                        ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 2, 1)).encode());
        FusionConfig original = ReflectionHelpers.getStaticField(SystemUiHooks.class, "currentConfig");
        try {
            var next = original.withControlCenter(settings.withHideEditButton(true));
            ReflectionHelpers.setStaticField(SystemUiHooks.class, "currentConfig", next);
            assertFalse(new Distributor().available());
            assertEquals(settings.layoutPlan, next.controlCenter.layoutPlan);
        } finally {
            ReflectionHelpers.setStaticField(SystemUiHooks.class, "currentConfig", original);
        }
    }

    private static void apply(FusionConfig value) {
        ReflectionHelpers.callStaticMethod(SystemUiHooks.class, "applyLoadedConfig",
                ClassParameter.from(FusionConfig.class, value));
    }

    public static final class Distributor {
        final List<String> rows = new ArrayList<>();
        List<String> displayed = List.of();
        int refreshes;
        boolean nativeAvailable = true;
        final XposedInterface.Hooker hook = ReflectionHelpers.callStaticMethod(
                SystemUiHooks.class, "controlCenterPluginHooker",
                ClassParameter.from(ControlCenterPluginHookInstaller.Callback.class,
                        ControlCenterPluginHookInstaller.Callback.EDIT_BUTTON_AVAILABLE));

        boolean available() throws Throwable {
            var chain = (XposedInterface.Chain) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{XposedInterface.Chain.class}, (proxy, method, args) -> {
                        if (method.getName().equals("proceed")) return nativeAvailable;
                        throw new AssertionError(method.getName());
                    });
            return (boolean) hook.intercept(chain);
        }

        public static void distributePanels$default(Distributor self, boolean split, int mask, Object marker)
                throws Throwable {
            self.rows.clear();
            self.rows.add("devices");
            if (self.available()) self.rows.add("edit");
            self.rows.add("footer");
        }

        public void handleNotifyChanged(boolean animate, boolean preload) {
            displayed = List.copyOf(rows);
            refreshes++;
        }
    }
}
