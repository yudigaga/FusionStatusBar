package com.xtjm.fusionstatusbar;

import android.app.KeyguardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.UserManager;
import android.provider.Settings;

import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ShortcutTileExecutorTest {
    private static final String PKG = "org.example.reader";
    private Context module;
    private SystemHost host;
    private KeyguardManager keyguard;

    @Before public void openSession() {
        module = RuntimeEnvironment.getApplication();
        host = new SystemHost(module);
        keyguard = module.getSystemService(KeyguardManager.class);
        shadowOf(keyguard).setIsDeviceLocked(false);
        shadowOf(keyguard).setKeyguardLocked(false);
        var users = shadowOf(module.getSystemService(UserManager.class));
        users.setUserUnlocked(true);
        users.setIsSystemUser(true);
        users.setUserForeground(true);
        PackageInfo pkg = new PackageInfo();
        pkg.packageName = PKG;
        pkg.applicationInfo = new ApplicationInfo();
        pkg.applicationInfo.flags = ApplicationInfo.FLAG_INSTALLED;
        pkg.applicationInfo.enabled = true;
        pkg.applicationInfo.packageName = PKG;
        var pm = shadowOf(module.getPackageManager());
        pm.installPackage(pkg);
        var page = new ActivityInfo();
        page.packageName = PKG;
        page.name = PKG + ".Main";
        page.applicationInfo = pkg.applicationInfo;
        page.exported = page.enabled = true;
        pm.addOrUpdateActivity(page);
        IntentFilter launcher = new IntentFilter(Intent.ACTION_MAIN);
        launcher.addCategory(Intent.CATEGORY_LAUNCHER);
        pm.addIntentFilterForActivity(new ComponentName(PKG, page.name), launcher);
    }

    @After public void restorePackage() {
        module.getPackageManager().setApplicationEnabledSetting(BuildConfig.APPLICATION_ID,
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, 0);
    }

    @Test public void boundAppAndIntentWorkWhileTheModuleRemainsDisabled() {
        var pm = module.getPackageManager();
        pm.setApplicationEnabledSetting(BuildConfig.APPLICATION_ID, PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER, 0);
        assertEquals(R.string.shortcut_tile_submitted, ShortcutTileExecutor.execute(host, ShortcutTileAction.app(PKG), () -> true));
        assertEquals(PKG + ".Main", host.launched.getComponent().getClassName());
        var link = ShortcutTileAction.link("#Intent;component=" + PKG + "/.Main;S.title=hello%20world;i.page=3;end", false);
        assertEquals(R.string.shortcut_tile_submitted, ShortcutTileExecutor.execute(host, link, () -> true));
        assertEquals(3, host.launched.getIntExtra("page", 0));
        assertEquals("hello world", host.launched.getStringExtra("title"));
        assertTrue(RuntimeConfigCache.settingsPackageDisabled(host));
    }

    @Test public void changedSelectionOrLockedDevicePreventsLaunch() {
        var app = ShortcutTileAction.app(PKG);
        var selected = new AtomicBoolean(true);
        assertEquals(R.string.shortcut_tile_unavailable, ShortcutTileExecutor.execute(host, app,
                () -> selected.getAndSet(false)));
        shadowOf(keyguard).setIsDeviceLocked(true);
        assertEquals(R.string.shortcut_tile_unavailable, ShortcutTileExecutor.execute(host, app, () -> true));
        shadowOf(keyguard).setIsDeviceLocked(false);
        shadowOf(module.getSystemService(UserManager.class)).setUserForeground(false);
        assertEquals(R.string.shortcut_tile_unavailable, ShortcutTileExecutor.execute(host, app, () -> true));
        assertNull(host.launched);
    }

    @Test public void missingAppAndPrivatePageAreReportedWithoutLaunching() {
        var link = ShortcutTileAction.link("#Intent;component=" + PKG + "/.Main;end", false);
        var target = new ActivityInfo();
        target.packageName = PKG;
        target.name = PKG + ".Main";
        target.applicationInfo = new ApplicationInfo();
        target.applicationInfo.packageName = PKG;
        target.applicationInfo.enabled = true;
        target.applicationInfo.flags = ApplicationInfo.FLAG_INSTALLED;
        target.enabled = true;
        target.exported = false;
        shadowOf(module.getPackageManager()).addOrUpdateActivity(target);
        assertEquals(R.string.fingerprint_quick_open_target_private, ShortcutTileExecutor.execute(host, link, () -> true));
        assertEquals(R.string.fingerprint_quick_open_target_missing,
                ShortcutTileExecutor.execute(host, ShortcutTileAction.app("com.example.missing"), () -> true));
        assertNull(host.launched);
    }

    @Test public void toggleConfirmsThePersistedValueAndIgnoresStaleGestures() {
        var key = Settings.System.ACCELEROMETER_ROTATION;
        var resolver = module.getContentResolver();
        Settings.System.putInt(resolver, key, 0);
        var action = ShortcutTileAction.toggle(ShortcutTileAction.ROTATION);
        assertEquals(R.string.shortcut_tile_completed, ShortcutTileExecutor.execute(host, action, () -> true));
        assertEquals(1, Settings.System.getInt(resolver, key, -1));
        assertEquals(R.string.shortcut_tile_unavailable, ShortcutTileExecutor.execute(host, action, () -> false));
        assertEquals(1, Settings.System.getInt(resolver, key, -1));
    }

    private static final class SystemHost extends ContextWrapper {
        Intent launched;
        SystemHost(Context base) { super(base); }
        @Override public String getPackageName() { return "com.android.systemui"; }
        @Override public void startActivity(Intent intent) { launched = intent; }
    }
}
