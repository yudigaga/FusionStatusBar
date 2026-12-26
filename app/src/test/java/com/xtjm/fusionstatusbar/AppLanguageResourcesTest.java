package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.content.res.Configuration;
import android.os.LocaleList;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class AppLanguageResourcesTest {
    @Test public void simplifiedAndTraditionalChineseResolveIndependently() {
        assertEquals("应用语言", localized("zh-Hans").getString(R.string.app_language_title));
        assertNotEquals("应用语言", localized("zh-Hant").getString(R.string.app_language_title));
        assertTrue(localized("zh-Hant").getString(R.string.app_language_title).contains("語"));
    }

    @Test public void everyAdvertisedLanguageResolvesTranslatedSettingsAndFeatureDescriptions() {
        Context chinese = localized("zh-Hans");
        for (String language : new String[] {"en", "ja", "ko", "ru", "es"}) {
            Context context = localized(language);
            assertNotEquals(language, chinese.getString(R.string.app_language_title),
                    context.getString(R.string.app_language_title));
            for (SecurityCenterFeature feature : SecurityCenterFeature.values()) {
                assertFalse(language + feature, context.getString(feature.title).isBlank());
                assertFalse(language + feature, context.getString(feature.summary).isBlank());
            }
            assertTrue(context.getResources().getQuantityString(
                    R.plurals.language_control_summary, 4, 4, 100, 20, 8).contains("100%"));
        }
    }

    @Test public void pluralFormsUseTheirOwnCountAndKeepVersionAndMissingValueMarkers() {
        var en = localized("en").getResources();
        assertEquals("1 app selected", en.getQuantityString(R.plurals.desktop_hidden_apps_count, 1, 1));
        assertEquals("2 apps selected", en.getQuantityString(R.plurals.desktop_hidden_apps_count, 2, 2));
        assertTrue(en.getQuantityString(R.plurals.language_telemetry_summary, 1, 1).contains("1 reading enabled"));
        assertTrue(en.getQuantityString(R.plurals.language_canvas_summary_hidden, 1, "Grid", 1, 3, 2)
                .contains("1 column · 3 shown · 2 hidden"));
        var ru = localized("ru").getResources();
        assertTrue(ru.getQuantityString(R.plurals.language_canvas_summary, 1, "Сетка", 1, 2).contains("1 столбец"));
        assertTrue(ru.getQuantityString(R.plurals.language_canvas_summary, 3, "Сетка", 3, 1).contains("3 столбца"));
        assertTrue(ru.getQuantityString(R.plurals.language_canvas_summary, 5, "Сетка", 5, 1).contains("5 столбцов"));
        for (String language : new String[]{"zh-Hans", "zh-Hant", "en", "es", "ru", "ko", "ja"}) {
            Context context = localized(language);
            assertTrue(context.getString(R.string.ui_main_cde09a7a38, "13.8.0-261020.0.1").contains("13.8.0-261020.0.1"));
            assertTrue(context.getString(SecurityCenterFeature.BATTERY_DETAILS.summary, "--").contains("--"));
        }
    }

    private Context localized(String language) {
        Context app = RuntimeEnvironment.getApplication();
        Configuration config = new Configuration(app.getResources().getConfiguration());
        config.setLocales(LocaleList.forLanguageTags(language));
        return app.createConfigurationContext(config);
    }
}
