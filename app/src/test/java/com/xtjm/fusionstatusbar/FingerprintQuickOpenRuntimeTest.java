package com.xtjm.fusionstatusbar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.os.UserManager;
import android.view.KeyEvent;

import com.xtjm.fusionstatusbar.FingerprintQuickOpenConfig.Entry;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowContentResolver;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class FingerprintQuickOpenRuntimeTest {
    private static final String SYSTEM_UI = "com.android.systemui";
    private static final Entry ITEM = new Entry("#Intent;component=com.example.app/.Main;i.page=1;end", "行程", "");
    private static final FingerprintQuickOpenConfig CONFIG =
            new FingerprintQuickOpenConfig(true, List.of(Entry.EMPTY, ITEM), 80, 160);
    private Context module;
    private Host host;
    private UserManager users;

    @Before public void unlock() {
        module = RuntimeEnvironment.getApplication();
        host = new Host(module, SYSTEM_UI);
        users = module.getSystemService(UserManager.class);
        shadowOf(users).setIsSystemUser(true);
        shadowOf(users).setUserForeground(true);
        shadowOf(users).setUserUnlocked(true);
        var keyguard = shadowOf(module.getSystemService(KeyguardManager.class));
        keyguard.setIsDeviceLocked(false);
        keyguard.setKeyguardLocked(false);
    }

    @After public void restoreModule() {
        module.getPackageManager().setApplicationEnabledSetting(BuildConfig.APPLICATION_ID,
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, 0);
    }

    @Test public void publicationIsScopedToSystemUiAndRequiresTheModuleSignature() {
        var received = new AtomicReference<Boolean>();
        assertTrue(FingerprintQuickOpenRuntime.register(host, new Handler(Looper.getMainLooper()),
                () -> received.set(true)));
        assertEquals(RuntimeConfigExchange.PUBLISH_PERMISSION, host.permission);
        assertTrue((host.flags & Context.RECEIVER_EXPORTED) != 0);
        FingerprintQuickOpenRuntime.publish(module, CONFIG, null);
        var broadcasts = shadowOf(RuntimeEnvironment.getApplication()).getBroadcastIntents();
        Intent sent = broadcasts.get(broadcasts.size() - 1);
        assertEquals(SYSTEM_UI, sent.getPackage());
        assertTrue(host.filter.hasAction(sent.getAction()));
        host.receiver.onReceive(host, new Intent(sent).setPackage("com.example.other"));
        assertNull(received.get());
        host.receiver.onReceive(host, sent);
        assertEquals(Boolean.TRUE, received.get());
        disableModule();
        assertEquals(CONFIG, FingerprintQuickOpenRuntime.load(host));
    }

    @Test public void reportsMissingHostWithoutClaimingTheSettingsWereSynced() {
        var stored = new AtomicReference<Boolean>();
        FingerprintQuickOpenRuntime.publish(module, CONFIG, stored::set);
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals(Boolean.FALSE, stored.get());
    }

    @Test public void mediaPresetUsesHostServicesWhenTheModuleIsDisabled() {
        var action = new Entry(FingerprintQuickOpenShell.MEDIA_NEXT.input(), "", "");
        disableModule();
        assertTrue(FingerprintQuickOpenRuntime.store(host,
                new FingerprintQuickOpenConfig(true, List.of(action)).encode()));
        assertEquals(R.string.fingerprint_shell_success, FingerprintQuickOpenExecution.launchSaved(host, 0, action));
        var events = shadowOf(host.getSystemService(AudioManager.class)).getDispatchedMediaKeyEvents();
        assertEquals(2, events.size());
        assertEquals(KeyEvent.KEYCODE_MEDIA_NEXT, events.get(0).getKeyCode());
        assertEquals(KeyEvent.ACTION_DOWN, events.get(0).getAction());
        assertEquals(KeyEvent.ACTION_UP, events.get(1).getAction());
        assertTrue(RuntimeConfigCache.settingsPackageDisabled(host));
    }

    @Test public void providerRefreshSurvivesModuleDisableAndANewHostContext() {
        String authority = FingerprintQuickOpenConfig.contentUri().getAuthority();
        var provider = Robolectric.buildContentProvider(FusionConfigProvider.class).create(authority).get();
        shadowOf(provider).setCallingPackage(SYSTEM_UI);
        ShadowContentResolver.registerProviderInternal(authority, provider);
        assertTrue(CONFIG.save(module));
        host.allowProvider = true;
        assertEquals(CONFIG, FingerprintQuickOpenRuntime.load(host));
        assertFalse(FingerprintQuickOpenRuntime.matches(host, 1, ITEM));

        disableModule();
        Host restarted = new Host(module, SYSTEM_UI);
        assertEquals(CONFIG, FingerprintQuickOpenRuntime.load(restarted));
        assertTrue(FingerprintQuickOpenRuntime.matches(restarted, 1, ITEM));
        assertFalse(FingerprintQuickOpenRuntime.matches(restarted, 0, ITEM));
        assertFalse(FingerprintQuickOpenRuntime.matches(restarted, 1, new Entry(ITEM.uri(), "行程", "", true)));
        assertFalse(FingerprintQuickOpenRuntime.matches(restarted, 1,
                new Entry(ITEM.uri().replace("page=1", "page=2"), "行程", "")));
    }

    @Test public void disablingOrClearingTheSnapshotRevokesTheSelection() {
        disableModule();
        assertTrue(FingerprintQuickOpenRuntime.store(host, CONFIG.encode()));
        assertFalse(FingerprintQuickOpenRuntime.store(host, "{}"));
        assertTrue(FingerprintQuickOpenRuntime.matches(host, 1, ITEM));
        var disabled = new FingerprintQuickOpenConfig(false, CONFIG.entries());
        assertTrue(FingerprintQuickOpenRuntime.store(host, disabled.encode()));
        assertFalse(FingerprintQuickOpenRuntime.matches(host, 1, ITEM));
        assertTrue(FingerprintQuickOpenRuntime.store(host, CONFIG.encode()));
        assertTrue(FingerprintQuickOpenRuntime.clear(host));
        assertNull(FingerprintQuickOpenRuntime.load(host));
        assertFalse(FingerprintQuickOpenRuntime.matches(host, 1, ITEM));
    }

    @Test public void frozenModuleDispatchesOnlyTheCurrentPublicEntryAndRemainsDisabled() {
        installTarget(true);
        disableModule();
        assertTrue(FingerprintQuickOpenRuntime.store(host, CONFIG.encode()));
        var manager = module.getPackageManager();
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions("android.permission.CHANGE_COMPONENT_ENABLED_STATE");
        manager.setApplicationEnabledSetting("com.example.app", PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER, 0);
        var stale = new Entry(ITEM.uri().replace("page=1", "page=2"), "行程", "");
        assertEquals(R.string.fingerprint_quick_open_launch_failed,
                FingerprintQuickOpenExecution.launchSaved(host, 1, stale));
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER, manager.getApplicationEnabledSetting("com.example.app"));
        assertNull(host.launched);
        assertEquals(R.string.fingerprint_quick_open_submitted,
                FingerprintQuickOpenExecution.launchSaved(host, 1, ITEM));
        assertEquals(ComponentName.createRelative("com.example.app", ".Main"), host.launched.getComponent());
        assertEquals(1, host.launched.getIntExtra("page", 0));
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, manager.getApplicationEnabledSetting("com.example.app"));
        assertTrue(RuntimeConfigCache.settingsPackageDisabled(host));
    }

    @Test public void frozenRootSelectionIsCheckedAgainBeforeSendingTheIntent() throws Exception {
        installTarget(false);
        disableModule();
        assertTrue(FingerprintQuickOpenRuntime.store(host, CONFIG.encode()));
        assertEquals(R.string.fingerprint_quick_open_target_private,
                FingerprintQuickOpenExecution.launchSaved(host, 1, ITEM));
        assertNull(host.launched);
        var rooted = new Entry(ITEM.uri(), ITEM.label(), "", true);
        var config = new FingerprintQuickOpenConfig(true, List.of(Entry.EMPTY, rooted));
        assertTrue(FingerprintQuickOpenRuntime.store(host, config.encode()));
        var output = new ByteArrayOutputStream();
        assertEquals(R.string.fingerprint_quick_open_submitted,
                FingerprintQuickOpenRoot.sendAuthorized(host, rooted, 1, output));
        var launched = Intent.parseUri(output.toString(StandardCharsets.UTF_8).trim(), Intent.URI_INTENT_SCHEME);
        assertEquals(ComponentName.createRelative("com.example.app", ".Main"), launched.getComponent());
        assertEquals(1, launched.getIntExtra("page", 0));
        output.reset();
        assertTrue(FingerprintQuickOpenRuntime.store(host, CONFIG.encode()));
        assertEquals(R.string.fingerprint_quick_open_launch_failed,
                FingerprintQuickOpenRoot.sendAuthorized(host, rooted, 1, output));
        assertEquals(0, output.size());
        assertTrue(RuntimeConfigCache.settingsPackageDisabled(host));
    }

    private void installTarget(boolean exported) {
        PackageInfo target = new PackageInfo();
        target.packageName = "com.example.app";
        target.applicationInfo = new ApplicationInfo();
        target.applicationInfo.packageName = target.packageName;
        target.applicationInfo.enabled = true;
        target.applicationInfo.flags = ApplicationInfo.FLAG_INSTALLED;
        var packages = shadowOf(module.getPackageManager());
        packages.installPackage(target);
        ActivityInfo page = new ActivityInfo();
        page.packageName = target.packageName;
        page.name = target.packageName + ".Main";
        page.applicationInfo = target.applicationInfo;
        page.enabled = true;
        page.exported = exported;
        packages.addOrUpdateActivity(page);
    }

    @Test public void cachedEntriesAreUnavailableOutsideTheUnlockedSystemUiSession() {
        disableModule();
        assertTrue(FingerprintQuickOpenRuntime.store(host, CONFIG.encode()));
        Host other = new Host(module, "com.example.other");
        assertNull(FingerprintQuickOpenRuntime.load(other));
        assertFalse(FingerprintQuickOpenRuntime.matches(other, 1, ITEM));
        var keyguard = shadowOf(module.getSystemService(KeyguardManager.class));
        keyguard.setIsDeviceLocked(true);
        assertFalse(FingerprintQuickOpenRuntime.matches(host, 1, ITEM));
        keyguard.setIsDeviceLocked(false);
        shadowOf(users).setUserUnlocked(false);
        assertNull(FingerprintQuickOpenRuntime.load(host));
        assertFalse(FingerprintQuickOpenRuntime.matches(host, 1, ITEM));
        shadowOf(users).setUserUnlocked(true);
        shadowOf(users).setIsSystemUser(false);
        assertNull(FingerprintQuickOpenRuntime.load(host));
        assertFalse(FingerprintQuickOpenRuntime.matches(host, 1, ITEM));
    }

    private void disableModule() {
        module.getPackageManager().setApplicationEnabledSetting(BuildConfig.APPLICATION_ID,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER, 0);
    }

    private static final class Host extends ContextWrapper {
        final String name;
        boolean allowProvider;
        Intent launched;
        BroadcastReceiver receiver;
        IntentFilter filter;
        String permission;
        int flags;

        Host(Context module, String name) { super(module); this.name = name; }
        @Override public String getPackageName() { return name; }
        @Override public Context getApplicationContext() { return this; }
        @Override public void startActivity(Intent intent) { launched = intent; }
        @Override public ContentResolver getContentResolver() {
            if (!allowProvider) throw new AssertionError("unexpected_settings_provider_access");
            return super.getContentResolver();
        }
        @Override public Intent registerReceiver(BroadcastReceiver receiver, IntentFilter filter,
                String permission, Handler scheduler, int flags) {
            this.receiver = receiver;
            this.filter = filter;
            this.permission = permission;
            this.flags = flags;
            return null;
        }
    }
}
