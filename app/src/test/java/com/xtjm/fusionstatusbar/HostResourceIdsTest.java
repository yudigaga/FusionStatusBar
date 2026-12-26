package com.xtjm.fusionstatusbar;

import android.content.res.Resources;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.assertEquals;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class HostResourceIdsTest {
    @Test public void retriesMissingPluginIdsAndReusesResolvedIds() {
        NamedResources host = new NamedResources();
        assertEquals(0, HostResourceIds.find(host, "clock", "id", "plugin"));
        host.answer = 13;
        for (int frame = 0; frame < 60; frame++) {
            assertEquals(13, HostResourceIds.find(host, "clock", "id", "plugin"));
        }
        assertEquals(2, host.calls);
    }

    @Test public void separatesResourcesPackageTypeAndName() {
        NamedResources first = new NamedResources();
        NamedResources next = new NamedResources();
        first.answer = 11;
        assertEquals(11, HostResourceIds.find(first, "clock", "id", "systemui"));
        first.answer = 12;
        assertEquals(12, HostResourceIds.find(first, "clock", "id", "plugin"));
        first.answer = 13;
        assertEquals(13, HostResourceIds.find(first, "clock", "dimen", "systemui"));
        first.answer = 14;
        assertEquals(14, HostResourceIds.find(first, "date", "id", "systemui"));
        next.answer = 22;
        assertEquals(22, HostResourceIds.find(next, "clock", "id", "systemui"));
        assertEquals(11, HostResourceIds.find(first, "clock", "id", "systemui"));
        assertEquals(4, first.calls);
        assertEquals(1, next.calls);
    }

    private static final class NamedResources extends Resources {
        int answer;
        int calls;

        NamedResources() { this(RuntimeEnvironment.getApplication().getResources()); }

        @SuppressWarnings("deprecation")
        NamedResources(Resources base) {
            super(base.getAssets(), base.getDisplayMetrics(), base.getConfiguration());
        }

        @Override public int getIdentifier(String name, String type, String owner) {
            calls++;
            return answer;
        }
    }
}
