package com.xtjm.fusionstatusbar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.xtjm.fusionstatusbar.FingerprintQuickOpenTarget.Reason;

import android.app.Application;
import android.app.KeyguardManager;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Process;
import android.os.UserManager;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowContentResolver;
import org.robolectric.shadows.ShadowPackageManager;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class FingerprintQuickOpenTargetTest {
    private static final String PACKAGE = "com.example.shortcuts";
    private static final String CHANGE_ENABLED_STATE = "android.permission.CHANGE_COMPONENT_ENABLED_STATE";
    private Context context;
    private ShadowPackageManager packages;
    private ApplicationInfo app;

    @Before public void installApp() {
        context = RuntimeEnvironment.getApplication();
        packages = Shadows.shadowOf(context.getPackageManager());
        app = new ApplicationInfo();
        app.packageName = PACKAGE;
        app.enabled = true;
        app.flags = ApplicationInfo.FLAG_INSTALLED;
        PackageInfo info = new PackageInfo();
        info.packageName = PACKAGE;
        info.applicationInfo = app;
        packages.installPackage(info);
    }

    @Test public void distinguishesMissingPrivateAndPermissionProtectedTargets() {
        addActivity(".Private", false, null);
        addActivity(".Protected", true, "com.example.shortcuts.permission.OPEN");

        assertEquals(Reason.PRIVATE, FingerprintQuickOpenTarget.inspectTarget(context, intent(".Private")).reason());
        assertEquals(Reason.PERMISSION, FingerprintQuickOpenTarget.inspectTarget(context, intent(".Protected")).reason());
        assertEquals(Reason.MISSING, FingerprintQuickOpenTarget.inspectTarget(context, intent(".Missing")).reason());
        assertNull(FingerprintQuickOpenTarget.inspect(context, intent(".Private")));
        assertNull(FingerprintQuickOpenTarget.inspect(context, intent(".Protected")));
        assertNull(FingerprintQuickOpenTarget.inspect(context, intent(".Missing")));
    }

    @Test public void distinguishesReadyTargetsFromDisabledComponentsAndPackages() {
        ComponentName component = addActivity(".Public", true, null);
        Intent intent = intent(".Public");
        PackageManager manager = context.getPackageManager();
        assertEquals(Reason.READY, FingerprintQuickOpenTarget.inspectTarget(context, intent).reason());

        manager.setComponentEnabledSetting(component, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, 0);
        assertEquals(Reason.COMPONENT_DISABLED, FingerprintQuickOpenTarget.inspectTarget(context, intent).reason());
        manager.setComponentEnabledSetting(component, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, 0);

        manager.setApplicationEnabledSetting(PACKAGE, PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED, 0);
        assertEquals(Reason.PACKAGE_DISABLED, FingerprintQuickOpenTarget.inspectTarget(context, intent).reason());
    }

    @Test public void rootIsOptInForBothPublicAndPrivatePages() {
        ComponentName component = addActivity(".Private", false, null);
        addActivity(".Public", true, null);
        addActivity(".Protected", false, "com.example.shortcuts.permission.OPEN");
        var entry = new FingerprintQuickOpenConfig.Entry(
                "#Intent;component=" + PACKAGE + "/.Private;end", "应用页面", "", true);
        assertTrue(new FingerprintQuickOpenConfig(true, List.of(entry)).save(context));
        assertEquals(entry, FingerprintQuickOpenConfig.read(context).entries().get(0));
        assertEquals(Reason.ROOT, FingerprintQuickOpenHooks.prepare(context, 0, entry).reason());
        assertEquals(Reason.READY, FingerprintQuickOpenTarget.inspectTarget(context, intent(".Public")).reason());
        assertEquals(Reason.ROOT, FingerprintQuickOpenTarget.inspectTarget(context, intent(".Public"), true).reason());
        assertEquals(Reason.PERMISSION, FingerprintQuickOpenTarget.inspectTarget(context, intent(".Protected"), true).reason());
        assertFalse(new FingerprintQuickOpenConfig.Entry(FingerprintQuickOpenShell.SETTINGS.input(), "", "", true).isValid());
        PackageManager pm = context.getPackageManager();
        pm.setApplicationEnabledSetting(PACKAGE, PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER, 0);
        assertEquals(Reason.FROZEN, FingerprintQuickOpenTarget.inspectTarget(context, intent(".Private"), true).reason());
        pm.setComponentEnabledSetting(component, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, 0);
        assertEquals(Reason.COMPONENT_DISABLED,
                FingerprintQuickOpenTarget.inspectTarget(context, intent(".Private"), true).reason());
    }

    @Test public void sendsOneTypedIntentAndRechecksTheSlotAfterGrant() throws Exception {
        var users = Shadows.shadowOf(context.getSystemService(UserManager.class));
        users.setUserUnlocked(true);
        users.setUserForeground(true);
        users.setIsSystemUser(true);
        var keyguard = Shadows.shadowOf(context.getSystemService(KeyguardManager.class));
        keyguard.setKeyguardLocked(false);
        keyguard.setIsDeviceLocked(false);
        ComponentName component = addActivity(".Internal$Page", false, null);
        String link = "example://open?q=a%20b#Intent;action=example.SHOW;category=example.CATEGORY;"
                + "component=" + PACKAGE + "/.Internal$Page;i.page=7;B.check_wallet_lock=true;"
                + "S.title=one%0Atwo%3B%24%28value%29%27;end";
        var entry = new FingerprintQuickOpenConfig.Entry(link, "", "", true);
        var output = new ByteArrayOutputStream();
        assertTrue(new FingerprintQuickOpenConfig(true, List.of(entry)).save(context));
        assertNull(FingerprintQuickOpenTarget.createImportedLaunch(context, request(0, link)));
        assertEquals(R.string.fingerprint_quick_open_submitted,
                FingerprintQuickOpenRoot.sendAuthorized(context, entry, 0, output));
        String line = output.toString(StandardCharsets.UTF_8);
        assertEquals(line.length() - 1, line.indexOf('\n'));
        Intent launched = Intent.parseUri(line.trim(), Intent.URI_INTENT_SCHEME | Intent.URI_ALLOW_UNSAFE);
        assertEquals(component, launched.getComponent());
        assertEquals("example.SHOW", launched.getAction());
        assertTrue(launched.hasCategory("example.CATEGORY"));
        assertEquals("example://open?q=a%20b", launched.getDataString());
        assertEquals(7, launched.getIntExtra("page", 0));
        assertTrue(launched.getBooleanExtra("check_wallet_lock", false));
        assertEquals("one\ntwo;$(value)'", launched.getStringExtra("title"));
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, launched.getFlags());
        output.reset();
        keyguard.setKeyguardLocked(true);
        assertEquals(R.string.fingerprint_quick_open_unlock_required,
                FingerprintQuickOpenRoot.sendAuthorized(context, entry, 0, output));
        keyguard.setKeyguardLocked(false);
        var revised = new FingerprintQuickOpenConfig.Entry(link.replace("page=7", "page=8"), "", "", true);
        assertTrue(new FingerprintQuickOpenConfig(true, List.of(revised)).save(context));
        assertEquals(R.string.fingerprint_quick_open_launch_failed,
                FingerprintQuickOpenRoot.sendAuthorized(context, entry, 0, output));
        var revoked = new FingerprintQuickOpenConfig.Entry(link, "", "");
        assertTrue(new FingerprintQuickOpenConfig(true, List.of(revoked)).save(context));
        Bundle requested = request(0, link);
        requested.putBoolean("useRoot", true);
        assertNull(FingerprintQuickOpenTarget.createImportedLaunch(context, requested));
        assertEquals(R.string.fingerprint_quick_open_launch_failed,
                FingerprintQuickOpenRoot.sendAuthorized(context, entry, 0, output));
        assertEquals(0, output.size());
        assertEquals(R.string.fingerprint_quick_open_submitted,
                FingerprintQuickOpenRoot.sendAuthorized(context, entry, null, output));
        assertEquals(line, output.toString(StandardCharsets.UTF_8));
    }

    @Test public void checksThePermissionOfTheModuleThatCreatesTheLaunch() {
        String granted = android.Manifest.permission.ACCESS_NETWORK_STATE;
        assertEquals(PackageManager.PERMISSION_GRANTED,
                context.getPackageManager().checkPermission(granted, BuildConfig.APPLICATION_ID));
        addActivity(".Authorized", true, granted);
        addActivity(".Internal", false, granted);
        addActivity(".Denied", true, "com.example.shortcuts.permission.EXTRA");
        assertEquals(Reason.READY, FingerprintQuickOpenTarget.inspectTarget(context, intent(".Authorized")).reason());
        assertEquals(Reason.PRIVATE, FingerprintQuickOpenTarget.inspectTarget(context, intent(".Internal")).reason());
        assertEquals(Reason.PERMISSION, FingerprintQuickOpenTarget.inspectTarget(context, intent(".Denied")).reason());
    }

    @Test public void issuesTheSavedLaunchOnlyAfterTheFrozenTargetIsReady() {
        addActivity(".Public", true, null);
        String link = "example://search#Intent;component=" + PACKAGE + "/.Public;i.source=7;B.prompt=true;end";
        var entry = new FingerprintQuickOpenConfig.Entry(link, "", "");
        assertTrue(new FingerprintQuickOpenConfig(true, List.of(entry)).save(context));
        PackageManager manager = context.getPackageManager();
        manager.setApplicationEnabledSetting(PACKAGE, PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER, 0);
        Bundle frozen = FingerprintQuickOpenTarget.createImportedLaunch(context, request(0, link));
        assertNotNull(frozen);
        assertTrue(frozen.getBoolean("frozen"));
        assertNull(frozen.getParcelable("launch", PendingIntent.class));
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER, manager.getApplicationEnabledSetting(PACKAGE));

        Shadows.shadowOf((Application) context).grantPermissions(CHANGE_ENABLED_STATE);
        assertEquals(R.string.fingerprint_quick_open_target_ready,
                FingerprintQuickOpenTarget.prepareForLaunch(context, FingerprintQuickOpenIntent.parse(link), false));
        Bundle ready = FingerprintQuickOpenTarget.createImportedLaunch(context, request(0, link));
        PendingIntent pending = ready.getParcelable("launch", PendingIntent.class);
        assertNotNull(pending);
        Intent target = Shadows.shadowOf(pending).getSavedIntent();
        assertEquals("example://search", target.getDataString());
        assertEquals(7, target.getIntExtra("source", 0));
        assertTrue(target.getBooleanExtra("prompt", false));
        assertTrue(new FingerprintQuickOpenConfig(false, List.of(entry)).save(context));
        assertNull(FingerprintQuickOpenTarget.createImportedLaunch(context, request(0, link)));
    }

    @Test public void usesTheWechatShortcutForDraftSavedAndRootRequests() throws Exception {
        String pkg = "com.tencent.mm";
        var installed = new ApplicationInfo();
        installed.packageName = pkg;
        installed.enabled = true;
        installed.flags = ApplicationInfo.FLAG_INSTALLED;
        PackageInfo info = new PackageInfo();
        info.packageName = pkg;
        info.applicationInfo = installed;
        packages.installPackage(info);
        ActivityInfo page = new ActivityInfo();
        page.packageName = pkg;
        page.name = pkg + ".framework.app.UIPageFragmentActivity";
        page.applicationInfo = installed;
        page.enabled = true;
        page.exported = false;
        packages.addOrUpdateActivity(page);
        var users = Shadows.shadowOf(context.getSystemService(UserManager.class));
        users.setUserUnlocked(true);
        users.setUserForeground(true);
        users.setIsSystemUser(true);
        var keyguard = Shadows.shadowOf(context.getSystemService(KeyguardManager.class));
        keyguard.setKeyguardLocked(false);
        keyguard.setIsDeviceLocked(false);
        var application = Shadows.shadowOf((Application) context);
        String link = FingerprintQuickOpenIntentTest.WECHAT_INTENT.replace("check_wallet_lock=true",
                "check_wallet_lock=false");
        var saved = new FingerprintQuickOpenConfig.Entry(link, "收付款", "");
        var rooted = new FingerprintQuickOpenConfig.Entry(link, "收付款", "", true);
        assertTrue(new FingerprintQuickOpenConfig(true, List.of(saved, rooted)).save(context));
        assertEquals(R.string.fingerprint_quick_open_target_missing, FingerprintQuickOpenExecution.test(context, saved));
        assertEquals(R.string.fingerprint_quick_open_target_missing, FingerprintQuickOpenExecution.test(context, rooted));
        assertNull(application.getNextStartedActivity());

        ActivityInfo shortcut = new ActivityInfo(page);
        shortcut.name = pkg + ".ui.ShortCutDispatchActivity";
        shortcut.exported = true;
        packages.addOrUpdateActivity(shortcut);
        assertEquals(R.string.fingerprint_quick_open_submitted, FingerprintQuickOpenExecution.test(context, saved));
        Intent draft = application.getNextStartedActivity();
        Bundle response = FingerprintQuickOpenTarget.createImportedLaunch(context, request(0, link));
        PendingIntent pending = response.getParcelable("launch", PendingIntent.class);
        var output = new ByteArrayOutputStream();
        assertEquals(R.string.fingerprint_quick_open_submitted,
                FingerprintQuickOpenRoot.sendAuthorized(context, rooted, 1, output));
        var root = Intent.parseUri(output.toString(StandardCharsets.UTF_8).trim(), Intent.URI_INTENT_SCHEME);
        for (var intent : List.of(draft, Shadows.shadowOf(pending).getSavedIntent(), root)) {
            assertEquals(new ComponentName(pkg, shortcut.name), intent.getComponent());
            assertEquals(pkg + ".ui.ShortCutDispatchAction", intent.getAction());
            assertTrue(intent.getBooleanExtra("check_wallet_lock", false));
            assertEquals("launch_type_offline_wallet", intent.getStringExtra("LauncherUI.Shortcut.LaunchType"));
            assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, intent.getFlags());
        }
    }

    @Test public void dispatchesTheSavedUriOnceAndDoesNotThawAStaleSelection() {
        var users = Shadows.shadowOf(context.getSystemService(UserManager.class));
        users.setUserUnlocked(true);
        users.setUserForeground(true);
        users.setIsSystemUser(true);
        var keyguard = Shadows.shadowOf(context.getSystemService(KeyguardManager.class));
        keyguard.setKeyguardLocked(false);
        keyguard.setIsDeviceLocked(false);
        var application = Shadows.shadowOf((Application) context);
        application.grantPermissions(CHANGE_ENABLED_STATE);
        String authority = FingerprintQuickOpenConfig.contentUri().getAuthority();
        var provider = Robolectric.buildContentProvider(FusionConfigProvider.class).create(authority).get();
        Shadows.shadowOf(provider).setCallingPackage("com.android.systemui");
        ShadowContentResolver.registerProviderInternal(authority, provider);

        ComponentName component = addActivity(".Public", true, null);
        String link = "intent:#Intent;component=" + PACKAGE + "/.Public;i.example=7;B.prompt=true;end";
        var entry = new FingerprintQuickOpenConfig.Entry(link, "快捷项", "");
        assertTrue(new FingerprintQuickOpenConfig(true, List.of(entry)).save(context));
        PackageManager manager = context.getPackageManager();
        manager.setApplicationEnabledSetting(PACKAGE, PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER, 0);
        var stale = new FingerprintQuickOpenConfig.Entry(link.replace("=7", "=8"), "", "");
        assertEquals(R.string.fingerprint_quick_open_launch_failed,
                FingerprintQuickOpenExecution.launchSaved(context, 0, stale));
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
                manager.getApplicationEnabledSetting(PACKAGE));
        assertNull(application.getNextStartedActivity());

        assertEquals(R.string.fingerprint_quick_open_submitted,
                FingerprintQuickOpenExecution.launchSaved(context, 0, entry));
        Intent launched = application.getNextStartedActivity();
        assertEquals(component, launched.getComponent());
        assertEquals(7, launched.getIntExtra("example", -1));
        assertTrue(launched.getBooleanExtra("prompt", false));
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, manager.getApplicationEnabledSetting(PACKAGE));
        assertNull(application.getNextStartedActivity());
    }

    @Test public void resolvesADeepLinkOnlyInsideItsDeclaredPackage() throws Exception {
        ComponentName component = addActivity(".Link", true, null);
        IntentFilter filter = new IntentFilter(Intent.ACTION_VIEW);
        filter.addCategory(Intent.CATEGORY_DEFAULT);
        filter.addDataScheme("example");
        packages.addIntentFilterForActivity(component, filter);
        String link = "intent://scan#Intent;scheme=example;package=" + PACKAGE + ";end";
        var entry = new FingerprintQuickOpenConfig.Entry(link, "", "");
        assertTrue(entry.isValid());
        assertEquals(PACKAGE, entry.packageName());
        Intent intent = FingerprintQuickOpenIntent.parse(link);
        assertEquals(component.getClassName(), FingerprintQuickOpenTarget.inspect(context, intent).name);
        var users = Shadows.shadowOf(context.getSystemService(UserManager.class));
        users.setUserUnlocked(true);
        users.setUserForeground(true);
        users.setIsSystemUser(true);
        var keyguard = Shadows.shadowOf(context.getSystemService(KeyguardManager.class));
        keyguard.setKeyguardLocked(false);
        keyguard.setIsDeviceLocked(false);
        var selected = new FingerprintQuickOpenConfig.Entry(link, "扫码", "", true);
        assertTrue(new FingerprintQuickOpenConfig(true, List.of(selected)).save(context));
        assertEquals(selected, FingerprintQuickOpenConfig.read(context).entries().get(0));
        assertEquals(Reason.ROOT, FingerprintQuickOpenHooks.prepare(context, 0, selected).reason());
        assertEquals(R.string.fingerprint_quick_open_target_root,
                FingerprintQuickOpenTarget.prepareForLaunch(context, intent, true, true));
        var output = new ByteArrayOutputStream();
        assertEquals(R.string.fingerprint_quick_open_submitted,
                FingerprintQuickOpenRoot.sendAuthorized(context, selected, 0, output));
        Intent sent = Intent.parseUri(output.toString(StandardCharsets.UTF_8).trim(), Intent.URI_INTENT_SCHEME);
        assertEquals(component, sent.getComponent());
        assertEquals(PACKAGE, sent.getPackage());
        assertEquals(intent.getData(), sent.getData());
        assertNull(FingerprintQuickOpenTarget.inspect(context, intent.setPackage("com.example.other")));
        assertEquals(Reason.MISSING, FingerprintQuickOpenTarget.inspectTarget(context, intent, true).reason());
        assertNull(FingerprintQuickOpenIntent.parse("intent://scan#Intent;scheme=example;end"));
        assertNull(FingerprintQuickOpenIntent.parse(
                "intent://scan#Intent;scheme=example;package=" + PACKAGE + ";component=broken;end"));
    }

    @Test public void createsAnAppOwnedLaunchOnlyForASavedExportedIntent() {
        ComponentName component = addActivity(".Public", true, null);
        addActivity(".Private", false, null);
        String publicLink = "intent:#Intent;component=" + PACKAGE + "/.Public;i.from_shortcut=2;end";
        String privateLink = publicLink.replace(".Public", ".Private");
        assertTrue(new FingerprintQuickOpenConfig(true, List.of(
                FingerprintQuickOpenConfig.Entry.EMPTY,
                new FingerprintQuickOpenConfig.Entry(publicLink, "", ""),
                new FingerprintQuickOpenConfig.Entry(privateLink, "", ""))).save(context));

        Bundle received = FingerprintQuickOpenTarget.createImportedLaunch(context, request(1, publicLink));
        assertNotNull(received);
        PendingIntent pending = received.getParcelable("launch", PendingIntent.class);
        assertNotNull(pending);
        assertEquals(context.getPackageName(), pending.getCreatorPackage());
        assertTrue(pending.isImmutable());
        Intent target = Shadows.shadowOf(pending).getSavedIntent();
        assertEquals(component, target.getComponent());
        assertEquals(2, target.getIntExtra("from_shortcut", -1));
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, target.getFlags());
        assertNull(FingerprintQuickOpenTarget.createImportedLaunch(context, request(2, privateLink)));
        assertNull(FingerprintQuickOpenTarget.createImportedLaunch(context, request(0, publicLink)));
        assertNull(FingerprintQuickOpenTarget.createImportedLaunch(context, request(1, publicLink.replace("=2", "=4"))));
        Shadows.shadowOf(context.getSystemService(KeyguardManager.class)).setIsDeviceLocked(true);
        assertNull(FingerprintQuickOpenTarget.createImportedLaunch(context, request(1, publicLink)));
    }

    @Test public void previewsFrozenPackagesAndRestoresTheirDefaultStateOnLaunch() {
        addActivity(".Public", true, null);
        Intent intent = intent(".Public");
        PackageManager manager = context.getPackageManager();
        for (int frozenState : new int[]{PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER}) {
            manager.setApplicationEnabledSetting(PACKAGE, frozenState, 0);
            assertNotNull(FingerprintQuickOpenTarget.inspect(context, intent));
            assertEquals(Reason.FROZEN, FingerprintQuickOpenTarget.inspectTarget(context, intent).reason());
            assertEquals(frozenState, manager.getApplicationEnabledSetting(PACKAGE));

            Shadows.shadowOf((Application) context).denyPermissions(CHANGE_ENABLED_STATE);
            assertEquals(R.string.fingerprint_quick_open_thaw_failed,
                    FingerprintQuickOpenTarget.prepareForLaunch(context, intent, false));
            assertEquals(frozenState, manager.getApplicationEnabledSetting(PACKAGE));

            Shadows.shadowOf((Application) context).grantPermissions(CHANGE_ENABLED_STATE);
            assertEquals(R.string.fingerprint_quick_open_target_ready,
                    FingerprintQuickOpenTarget.prepareForLaunch(context, intent, false));
            assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, manager.getApplicationEnabledSetting(PACKAGE));
        }
    }

    @Test public void preservesAppControlRestrictionsAndIndividuallyDisabledComponents() {
        ComponentName component = addActivity(".Public", true, null);
        Intent intent = intent(".Public");
        PackageManager manager = context.getPackageManager();
        Shadows.shadowOf((Application) context).grantPermissions(CHANGE_ENABLED_STATE);
        manager.setApplicationEnabledSetting(PACKAGE, PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER, 0);

        var users = Shadows.shadowOf(context.getSystemService(UserManager.class));
        users.setUserRestriction(Process.myUserHandle(), UserManager.DISALLOW_APPS_CONTROL, true);
        assertEquals(R.string.fingerprint_quick_open_thaw_restricted,
                FingerprintQuickOpenTarget.prepareForLaunch(context, intent, false));
        users.setUserRestriction(Process.myUserHandle(), UserManager.DISALLOW_APPS_CONTROL, false);

        manager.setComponentEnabledSetting(component, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, 0);
        assertEquals(R.string.fingerprint_quick_open_target_activity_disabled,
                FingerprintQuickOpenTarget.prepareForLaunch(context, intent, false));
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
                manager.getApplicationEnabledSetting(PACKAGE));
    }

    @Test public void preservesTheUnavailableSlotAndExplainsWhyItCannotLaunch() {
        addActivity(".Private", false, null);
        var entry = new FingerprintQuickOpenConfig.Entry(
                "#Intent;component=" + PACKAGE + "/.Private;end", "测试页面", "");
        var shortcut = FingerprintQuickOpenHooks.prepare(context, 3, entry);
        assertEquals(3, shortcut.slot());
        assertEquals("测试页面", shortcut.label());
        assertEquals(Reason.PRIVATE, shortcut.reason());
        assertNotNull(shortcut.icon());
        assertEquals(R.string.fingerprint_quick_open_target_private,
                FingerprintQuickOpenTarget.prepareForLaunch(context, intent(".Private"), false));
    }

    @Test public void testLaunchReportsBlockedAndFrozenTargetsWithoutChangingTheSavedSlots() {
        addActivity(".Private", false, null);
        addActivity(".Public", true, null);
        var publicEntry = new FingerprintQuickOpenConfig.Entry(
                "intent:#Intent;component=" + PACKAGE + "/.Public;i.example=7;end", "", "");
        var privateEntry = new FingerprintQuickOpenConfig.Entry(
                "intent:#Intent;component=" + PACKAGE + "/.Private;end", "", "");
        var users = Shadows.shadowOf(context.getSystemService(UserManager.class));
        users.setUserUnlocked(true);
        users.setUserForeground(true);
        users.setIsSystemUser(true);
        var keyguard = Shadows.shadowOf(context.getSystemService(KeyguardManager.class));
        keyguard.setKeyguardLocked(false);
        keyguard.setIsDeviceLocked(true);
        assertEquals(R.string.fingerprint_quick_open_unlock_required,
                FingerprintQuickOpenExecution.test(context, publicEntry));
        keyguard.setIsDeviceLocked(false);
        Shadows.shadowOf((Application) context).grantPermissions(CHANGE_ENABLED_STATE);
        PackageManager manager = context.getPackageManager();
        manager.setApplicationEnabledSetting(PACKAGE, PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER, 0);
        assertEquals(R.string.fingerprint_quick_open_target_private,
                FingerprintQuickOpenExecution.test(context, privateEntry));
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
                manager.getApplicationEnabledSetting(PACKAGE));
        assertNull(Shadows.shadowOf((Application) context).getNextStartedActivity());
        assertEquals(R.string.fingerprint_quick_open_submitted,
                FingerprintQuickOpenExecution.test(context, publicEntry));
        Intent launch = Shadows.shadowOf((Application) context).getNextStartedActivity();
        assertEquals(7, launch.getIntExtra("example", -1));
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, manager.getApplicationEnabledSetting(PACKAGE));
        assertTrue(FingerprintQuickOpenConfig.read(context).entries().isEmpty());
    }

    private static Bundle request(int slot, String uri) {
        Bundle args = new Bundle();
        args.putInt("slot", slot);
        args.putString("uri", uri);
        return args;
    }

    private ComponentName addActivity(String name, boolean exported, String permission) {
        ComponentName component = ComponentName.createRelative(PACKAGE, name);
        ActivityInfo info = new ActivityInfo();
        info.packageName = PACKAGE;
        info.name = component.getClassName();
        info.applicationInfo = app;
        info.enabled = true;
        info.exported = exported;
        info.permission = permission;
        packages.addOrUpdateActivity(info);
        return component;
    }

    private static Intent intent(String activity) {
        return FingerprintQuickOpenIntent.parse("intent:#Intent;component=" + PACKAGE + "/" + activity + ";end");
    }
}
