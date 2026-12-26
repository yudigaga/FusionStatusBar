package com.xtjm.fusionstatusbar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.UserManager;

import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class FingerprintQuickOpenShellTest {
    private Context context;
    private UserManager users;
    private KeyguardManager keyguard;

    @Before public void openSession() {
        context = RuntimeEnvironment.getApplication();
        users = context.getSystemService(UserManager.class);
        keyguard = context.getSystemService(KeyguardManager.class);
        shadowOf(users).setIsSystemUser(true);
        shadowOf(users).setUserForeground(true);
        shadowOf(users).setUserUnlocked(true);
        shadowOf(keyguard).setIsDeviceLocked(false);
        shadowOf(keyguard).setKeyguardLocked(false);
    }

    @Test public void storesEverySupportedShellActionInTheSelectedSlot() {
        for (FingerprintQuickOpenShell action : FingerprintQuickOpenShell.values()) {
            var settings = settings(action);
            assertTrue(settings.save(context));
            assertEquals(settings, FingerprintQuickOpenConfig.read(context));
            assertEquals(action, FingerprintQuickOpenShell.resolveSaved(context, 2, action.name()));
            assertNull(FingerprintQuickOpenShell.resolveSaved(context, 1, action.name()));
        }
    }

    @Test public void rejectsEditedCommandsAndStaleActions() {
        var selected = FingerprintQuickOpenShell.NOTIFICATIONS;
        assertTrue(settings(selected).save(context));
        for (String suffix : List.of(" extra", "; true", "\ntrue", " | cat", " && true")) {
            var entry = new FingerprintQuickOpenConfig.Entry(selected.input() + suffix, "", "");
            assertFalse(entry.isValid());
        }
        assertTrue(settings(FingerprintQuickOpenShell.MEDIA_NEXT).save(context));
        assertNull(FingerprintQuickOpenShell.resolveSaved(context, 2, selected.name()));
        assertTrue(new FingerprintQuickOpenConfig(false, settings(selected).entries()).save(context));
        assertNull(FingerprintQuickOpenShell.resolveSaved(context, 2, selected.name()));
    }

    @Test public void checksTheCurrentUnlockAndForegroundUserAtDispatch() {
        var action = FingerprintQuickOpenShell.MEDIA_TOGGLE;
        assertTrue(settings(action).save(context));
        assertEquals(action, FingerprintQuickOpenShell.resolveSaved(context, 2, action.name()));
        shadowOf(keyguard).setIsDeviceLocked(true);
        assertNull(FingerprintQuickOpenShell.resolveSaved(context, 2, action.name()));
        shadowOf(keyguard).setIsDeviceLocked(false);
        shadowOf(keyguard).setKeyguardLocked(true);
        assertNull(FingerprintQuickOpenShell.resolveSaved(context, 2, action.name()));
        shadowOf(keyguard).setKeyguardLocked(false);
        shadowOf(users).setUserForeground(false);
        assertNull(FingerprintQuickOpenShell.resolveSaved(context, 2, action.name()));
        shadowOf(users).setUserForeground(true);
        shadowOf(users).setUserUnlocked(false);
        assertNull(FingerprintQuickOpenShell.resolveSaved(context, 2, action.name()));
    }

    @Test public void authenticatesTheSystemUiRequestAndRejectsMismatchedSlots() {
        var provider = Robolectric.buildContentProvider(FusionConfigProvider.class)
                .create("fusion.test.config").get();
        var selected = FingerprintQuickOpenShell.SETTINGS;
        assertTrue(settings(selected).save(context));
        Bundle args = new Bundle();
        args.putInt("slot", 2);
        shadowOf(provider).setCallingPackage("unrelated.app");
        assertThrows(SecurityException.class, () ->
                provider.call(FingerprintQuickOpenShell.METHOD, selected.name(), args));
        shadowOf(provider).setCallingPackage("com.android.systemui");
        assertNull(provider.call(FingerprintQuickOpenShell.METHOD, "other", args));
    }

    @Test public void resolvesActivitySyntaxAsAnOrdinaryExplicitIntent() {
        String input = "shell am start -n com.example.shortcuts/.Public";
        assertNull(FingerprintQuickOpenShell.parse(input));
        var entry = new FingerprintQuickOpenConfig.Entry(input, "示例", "");
        assertTrue(new FingerprintQuickOpenConfig(true, List.of(entry)).save(context));
        assertEquals(entry, FingerprintQuickOpenConfig.read(context).entries().get(0));
        Intent intent = FingerprintQuickOpenIntent.parse(input);
        assertNotNull(intent);
        assertEquals("com.example.shortcuts.Public", intent.getComponent().getClassName());
        assertNull(FingerprintQuickOpenIntent.parse(input + " --extra"));
        assertNull(FingerprintQuickOpenIntent.parse(input + "; true"));
    }

    private static FingerprintQuickOpenConfig settings(FingerprintQuickOpenShell action) {
        return new FingerprintQuickOpenConfig(true, List.of(FingerprintQuickOpenConfig.Entry.EMPTY,
                FingerprintQuickOpenConfig.Entry.EMPTY,
                new FingerprintQuickOpenConfig.Entry(action.input(), "快捷操作", "")));
    }
}
