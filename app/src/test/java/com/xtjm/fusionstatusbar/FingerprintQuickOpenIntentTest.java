package com.xtjm.fusionstatusbar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Rect;
import android.net.Uri;

import java.util.Set;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class FingerprintQuickOpenIntentTest {
    static final String ALIPAY_SCAN = "intent:#Intent;launchFlags=0x40000;extendedLaunchFlags=0x4;"
            + "component=com.eg.android.AlipayGphone/com.alipay.mobile.scan.as.main.MainCaptureActivity;"
            + "S.app_id=10000007;B.__fw_from_microapp_startactivity=true;B.__fw_start_with_activity_context=true;end";

    @Test public void importsAlipayScanWithPlainAndEscapedFrameworkKeys() {
        for (String raw : new String[]{ALIPAY_SCAN, ALIPAY_SCAN.replace("B.__", "B.\\_\\_")}) {
            Intent launch = FingerprintQuickOpenIntent.parse(raw);
            assertNotNull(launch);
            assertEquals(new ComponentName("com.eg.android.AlipayGphone",
                    "com.alipay.mobile.scan.as.main.MainCaptureActivity"), launch.getComponent());
            assertEquals(Intent.FLAG_ACTIVITY_NO_USER_ACTION, launch.getFlags());
            assertEquals("10000007", launch.getStringExtra("app_id"));
            assertTrue(launch.getBooleanExtra("__fw_from_microapp_startactivity", false));
            assertTrue(launch.getBooleanExtra("__fw_start_with_activity_context", false));
        }
        assertNull(FingerprintQuickOpenIntent.parse(ALIPAY_SCAN.replace("0x40000;", "0x40001;")));
        assertNull(FingerprintQuickOpenIntent.parse(ALIPAY_SCAN.replace(";end",
                ";B.\\_\\_fw_from_microapp_startactivity=false;end")));
    }

    @Test public void parsesTheAlipayScanLinkFromTheSystemPanel() {
        String data = "alipays://platformapi/startapp?appId=10000007&sourceId=xiaomiLeft&source=shortcut&showOthers=true&chInfo=ch_xiaomiLeft";
        Intent launch = FingerprintQuickOpenIntent.parse(data + "#Intent;package=com.eg.android.AlipayGphone;end");
        assertNotNull(launch);
        assertNull(launch.getComponent());
        assertEquals("com.eg.android.AlipayGphone", launch.getPackage());
        assertEquals(Intent.ACTION_VIEW, launch.getAction());
        assertEquals(data, launch.getDataString());
    }

    static final String WECHAT_INTENT = "intent:#Intent;extendedLaunchFlags=0x4;"
            + "component=com.tencent.mm/.framework.app.UIPageFragmentActivity;"
            + "i.kinda_enter_animation=2130772185;B.check_wallet_lock=true;end";

    @Test public void routesTheCapturedWechatWalletPageThroughItsShortcut() {
        Intent launch = FingerprintQuickOpenIntent.parse(WECHAT_INTENT);

        assertNotNull(launch);
        assertEquals(new ComponentName("com.tencent.mm", "com.tencent.mm.ui.ShortCutDispatchActivity"),
                launch.getComponent());
        assertEquals("com.tencent.mm.ui.ShortCutDispatchAction", launch.getAction());
        assertEquals("launch_type_offline_wallet", launch.getStringExtra("LauncherUI.Shortcut.LaunchType"));
        assertTrue(launch.getBooleanExtra("check_wallet_lock", false));
        assertEquals(0, launch.getFlags());
        assertNull(launch.getData());
    }

    @Test public void preservesTheOriginalTargetForAnUnrelatedPage() {
        var other = FingerprintQuickOpenIntent.parse(WECHAT_INTENT.replace("com.tencent.mm/", "com.example.app/"));
        assertEquals("com.example.app.framework.app.UIPageFragmentActivity", other.getComponent().getClassName());
        assertEquals(2130772185, other.getIntExtra("kinda_enter_animation", 0));
        var custom = FingerprintQuickOpenIntent.parse(WECHAT_INTENT.replace(";end", ";S.page=receipt;end"));
        assertEquals("com.tencent.mm.framework.app.UIPageFragmentActivity", custom.getComponent().getClassName());
        assertEquals("receipt", custom.getStringExtra("page"));
    }

    @Test public void keepsDataAndSimpleExtrasForAConsistentExplicitTarget() {
        Intent launch = FingerprintQuickOpenIntent.parse("intent://example.org/path#Intent;scheme=https;"
                + "package=com.example.target;component=com.example.target/.Main;S.label=A%20label;end");

        assertNotNull(launch);
        assertEquals("com.example.target", launch.getPackage());
        assertEquals("https://example.org/path", launch.getDataString());
        assertEquals("A label", launch.getStringExtra("label"));
    }

    @Test public void acceptsTheLegacyFragmentAndRetainsAllCategories() {
        String fragment = "#Intent;action=android.intent.action.MAIN;"
                + "category=android.intent.category.LAUNCHER;category=com.example.SHORTCUT;"
                + "launchFlags=0x10000000;component=com.example.target/.Main;end";
        assertTrue(FingerprintQuickOpenIntent.isIntentUri(fragment));
        Intent launch = FingerprintQuickOpenIntent.parse(fragment);

        assertNotNull(launch);
        assertEquals(Intent.ACTION_MAIN, launch.getAction());
        assertEquals(Set.of(Intent.CATEGORY_LAUNCHER, "com.example.SHORTCUT"), launch.getCategories());
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, launch.getFlags());
        assertEquals("com.example.target.Main", launch.getComponent().getClassName());
    }

    @Test public void roundTripsLinksThatKeepTheOriginalDataScheme() {
        Intent original = new Intent("com.example.SEARCH",
                Uri.parse("example://search?q=hello%20world"))
                .setComponent(new ComponentName("com.example.target", "com.example.target.Main"))
                .addCategory(Intent.CATEGORY_DEFAULT)
                .putExtra("source", 2)
                .putExtra("prompt", true);
        String uri = original.toUri(0);
        assertTrue(uri.startsWith("example://"));
        assertTrue(FingerprintQuickOpenIntent.isIntentUri(uri));
        Intent parsed = FingerprintQuickOpenIntent.parse(uri);
        assertNotNull(parsed);
        assertEquals(original.getComponent(), parsed.getComponent());
        assertEquals(original.getData(), parsed.getData());
        assertEquals(original.getAction(), parsed.getAction());
        assertEquals(original.getCategories(), parsed.getCategories());
        assertEquals(2, parsed.getIntExtra("source", 0));
        assertTrue(parsed.getBooleanExtra("prompt", false));

        var entry = new FingerprintQuickOpenConfig.Entry(uri, "搜索", "");
        var saved = new FingerprintQuickOpenConfig(true, java.util.List.of(entry));
        assertEquals(saved, FingerprintQuickOpenConfig.decode(saved.encode()));
        assertNull(FingerprintQuickOpenIntent.parse("file:///test#Intent;package=com.example.target;end"));
        assertNull(FingerprintQuickOpenIntent.parse("example://search#Intent;scheme=https;package=com.example.target;end"));
    }

    @Test public void roundTripsAnExplicitAndroidIntentWithTypedExtras() {
        Intent original = new Intent("com.example.OPEN_ENTRY")
                .setComponent(new ComponentName("com.example.target", "com.example.target.Main"))
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .setDataAndType(Uri.parse("https://example.org/item?x=a%20b"), "text/plain")
                .addCategory(Intent.CATEGORY_DEFAULT)
                .addCategory(Intent.CATEGORY_BROWSABLE)
                .putExtra("title;a", "A; B=值")
                .putExtra("empty", "")
                .putExtra("enabled", true)
                .putExtra("byte", (byte) -2)
                .putExtra("char", '扫')
                .putExtra("double", 8.25d)
                .putExtra("float", 1.5f)
                .putExtra("integer", -41)
                .putExtra("long", 12345678901L)
                .putExtra("short", (short) 9);

        Intent launch = FingerprintQuickOpenIntent.parse(original.toUri(Intent.URI_INTENT_SCHEME));

        assertNotNull(launch);
        assertEquals(original.getAction(), launch.getAction());
        assertEquals(original.getComponent(), launch.getComponent());
        assertEquals(original.getFlags(), launch.getFlags());
        assertEquals(original.getData(), launch.getData());
        assertEquals(original.getType(), launch.getType());
        assertEquals(original.getCategories(), launch.getCategories());
        assertEquals(original.getExtras().keySet(), launch.getExtras().keySet());
        for (String key : original.getExtras().keySet()) {
            assertEquals(key, original.getExtras().get(key), launch.getExtras().get(key));
        }
    }

    @Test public void importsFrameworkUrisWithIdentifierBoundsAndTypedExtras() {
        var original = new Intent("org.example.SHOW", Uri.parse("sample://library/item?a=b%20c"))
                .setPackage("org.example.reader").setIdentifier("卷一/5")
                .setFlags(Intent.FLAG_ACTIVITY_PREVIOUS_IS_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra("book_id", "a+b").putExtra("prompt", true);
        original.setSourceBounds(new Rect(10, 20, 52, 61));
        for (int mode : new int[]{0, Intent.URI_INTENT_SCHEME, Intent.URI_ANDROID_APP_SCHEME}) {
            String encoded = original.toUri(mode);
            Intent result = FingerprintQuickOpenIntent.parse(encoded);
            assertNotNull(encoded, result);
            assertEquals(original.getData(), result.getData());
            assertEquals(original.getAction(), result.getAction());
            assertEquals(original.getFlags(), result.getFlags());
            assertEquals(original.getIdentifier(), result.getIdentifier());
            assertEquals(original.getSourceBounds(), result.getSourceBounds());
            assertEquals("a+b", result.getStringExtra("book_id"));
            assertTrue(result.getBooleanExtra("prompt", false));
        }
    }

    @Test public void importsSevoSharesWithoutDecodingEmbeddedUrlsOrOverridingTargets() {
        String share = "searchevo://main/shortcutsAdd?name=Sample&pkgName=org.example.reader&url=";
        String url = "reader://open?q=a+b&nested=https%3A%2F%2Fsample.org%2Fitem%3Fx%3D1%26y%3D2";
        for (String payload : new String[]{Uri.encode(url), Uri.encode(Uri.encode(url))}) {
            String raw = share + payload;
            Intent intent = FingerprintQuickOpenIntent.parse(raw);
            assertNotNull(intent);
            assertEquals(url, intent.getDataString());
            assertEquals("org.example.reader", intent.getPackage());
            var stored = new FingerprintQuickOpenConfig(true, java.util.List.of(
                    new FingerprintQuickOpenConfig.Entry(raw, "书架", "")));
            assertEquals(stored, FingerprintQuickOpenConfig.decode(stored.encode()));
        }
        var action = FingerprintQuickOpenIntent.parse(share + Uri.encode(Uri.encode(
                "#Intent;action=org.example.LIBRARY;S.a\\_b=abc%2B%20d;end'")));
        assertNotNull(action);
        assertEquals("org.example.LIBRARY", action.getAction());
        assertEquals("abc+ d", action.getStringExtra("a_b"));
        assertNull(FingerprintQuickOpenIntent.parse(share + Uri.encode("#Intent;component=org.other.app/.Main;end")));
        assertNull(FingerprintQuickOpenIntent.parse(share + Uri.encode("file:///test")));
        assertNull(FingerprintQuickOpenIntent.parse(share + Uri.encode("shell cmd media_session dispatch next")));
        assertNull(FingerprintQuickOpenIntent.parse(share + Uri.encode(url) + "&url=other"));
        assertNull(FingerprintQuickOpenIntent.parse(share + "reader://open#Intent;package=org.other.app;end"));
    }

    @Test public void androidAppLinksPreserveTheAuthorityWithoutRequiringAPath() {
        for (String data : new String[]{"sample://open", "sample://open?q=a%2Bb", "sample://open#section"}) {
            Intent original = new Intent(Intent.ACTION_VIEW, Uri.parse(data)).setPackage("org.example.reader");
            Intent result = FingerprintQuickOpenIntent.parse(original.toUri(Intent.URI_ANDROID_APP_SCHEME));
            assertNotNull(data, result);
            assertEquals(data, result.getDataString());
            assertEquals(original.getPackage(), result.getPackage());
        }
        var home = FingerprintQuickOpenIntent.parse("android-app://org.example.reader");
        assertEquals(Intent.ACTION_MAIN, home.getAction());
        assertTrue(home.hasCategory(Intent.CATEGORY_LAUNCHER));
    }

    @Test public void genericFlagsNeverPassThroughUriGrantsOrForeignTaskState() {
        String base = "#Intent;component=org.example.other/.Main;";
        var input = FingerprintQuickOpenIntent.read(base + "extendedLaunchFlags=0x24;launchFlags=0x90400000;end");
        assertTrue(input.adjustedFlags());
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, input.intent().getFlags());
        assertEquals(R.string.fingerprint_quick_open_invalid_flags,
                FingerprintQuickOpenIntent.read(base + "launchFlags=0x90000001;end").errorRes());
        assertEquals(R.string.fingerprint_quick_open_invalid_fields,
                FingerprintQuickOpenIntent.read(base + "S.a\\_b=1;i.a_b=3;end").errorRes());
        assertEquals(R.string.fingerprint_quick_open_conflict,
                FingerprintQuickOpenIntent.read("android-app://org.sample.books/#Intent;package=org.other.app;end").errorRes());
        assertNull(FingerprintQuickOpenIntent.parse("android-app://com.example.reader/file/host/path"));
    }

    @Test public void bindsPlainLinksWithJsonQueriesAndResolvesExplicitComponentText() {
        String raw = "music://playlist/open?params={\"title\":\"A B\",\"id\":10}&next=a%2Bb";
        var input = FingerprintQuickOpenIntent.read(raw);
        assertNotNull(input.intent());
        assertNull(input.intent().getPackage());
        String link = FingerprintQuickOpenIntent.bindPackage(input.intent(), "org.example.player");
        var saved = FingerprintQuickOpenIntent.parse(link);
        assertEquals("{\"title\":\"A B\",\"id\":10}", saved.getData().getQueryParameter("params"));
        assertEquals("a+b", saved.getData().getQueryParameter("next"));
        assertEquals("org.example.player", saved.getPackage());
        assertEquals("tel:", FingerprintQuickOpenIntent.read("tel:").intent().getDataString());
        assertNull(FingerprintQuickOpenIntent.read("javascript:").intent());
        var direct = FingerprintQuickOpenIntent.parse("org.example.player/.Main");
        assertEquals("org.example.player.Main", direct.getComponent().getClassName());
        var embedded = FingerprintQuickOpenIntent.parse(
                "searchevo://main/shortcutsAdd?url=org.example.ui.HomeActivity&pkgName=org.example.player");
        assertEquals(new ComponentName("org.example.player", "org.example.ui.HomeActivity"), embedded.getComponent());
        assertNull(FingerprintQuickOpenIntent.parse("org.example.player/.Main --flag"));
    }

    @Test public void rejectsMalformedValuesAndAmbiguousFields() {
        for (String field : new String[]{"action=", "category=", "type=invalid", "category=a%0Ab",
                "action=a;action=b", "launchFlags=invalid", "extendedLaunchFlags=invalid", "sourceBounds=oops",
                "B.enabled=maybe", "c.value=", "c.value=xy", "i.amount=2147483648",
                "S.label=%GG", "S.label=foo;i.label=1", "S.l%61bel=foo;S.label=other"}) {
            assertNull(field, FingerprintQuickOpenIntent.parse(
                    "intent:#Intent;component=com.example.target/.Main;" + field + ";end"));
        }
    }

    @Test public void rejectsUnexpectedLaunchFieldsAndTargets() {
        assertNull(FingerprintQuickOpenIntent.parse(WECHAT_INTENT.replace("B.check_wallet_lock=true",
                "S.check_wallet_lock=false")));
        assertNull(FingerprintQuickOpenIntent.parse(WECHAT_INTENT.replace("check_wallet_lock=true",
                "check_wallet_lock=false;S.page=receipt")));
        assertNull(FingerprintQuickOpenIntent.parse(WECHAT_INTENT.replace("B.check_wallet_lock=true;", "")));
        assertNull(FingerprintQuickOpenIntent.parse("intent:#Intent;"
                + "package=com.example.other;component=com.example.target/.Main;end"));
        for (int flag : new int[]{Intent.FLAG_GRANT_READ_URI_PERMISSION, Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION, Intent.FLAG_GRANT_PREFIX_URI_PERMISSION,
                Intent.FLAG_ACTIVITY_FORWARD_RESULT}) {
            int flags = Intent.FLAG_ACTIVITY_NEW_TASK | flag;
            assertNull(FingerprintQuickOpenIntent.parse("intent:#Intent;component=com.example.target/.Main;"
                    + "launchFlags=0x" + Integer.toHexString(flags) + ";end"));
        }
        assertNull(FingerprintQuickOpenIntent.parse("intent:#Intent;component=com.example.target/.Main;SEL;end"));
        assertNull(FingerprintQuickOpenIntent.parse("intent://example.org/path#Intent;scheme=content;"
                + "component=com.example.target/.Main;end"));
    }
}
