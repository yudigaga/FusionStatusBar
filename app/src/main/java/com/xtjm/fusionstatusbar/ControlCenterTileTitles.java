package com.xtjm.fusionstatusbar;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Bundle;
import androidx.annotation.StringRes;

/** Localized names for host catalog entries without usable tile metadata. */
final class ControlCenterTileTitles {
    private ControlCenterTileTitles() { }

    static boolean isTitle(String key, String title) {
        if (title == null || title.isBlank() || key.equals(ControlCenterConfig.canonicalSpec(title))) return false;
        if (!key.startsWith("custom(") || !key.endsWith(")")) return true;
        // TileService discovery can return the service class or its package in place of a label.
        ComponentName service = ComponentName.unflattenFromString(key.substring(7, key.length() - 1));
        return service == null || !(service.getPackageName().equalsIgnoreCase(title)
                || service.getClassName().equalsIgnoreCase(title)
                || (service.getPackageName() + title).equalsIgnoreCase(service.getClassName()));
    }

    @StringRes static int resource(Context context, String key) {
        return switch (key) {
            case "aitranslate" -> R.string.ui_main_23141370a4;
            case "aisubtitles" -> R.string.ui_main_ac8a8db039;
            case "dnd" -> R.string.ui_main_ed0eea8f20;
            case "modes_dnd" -> R.string.ui_main_0194696b2b;
            case "vowifi1" -> R.string.cc_title_vowifi1;
            case "vowifi2" -> R.string.cc_title_vowifi2;
            case "googlehome" -> R.string.cc_title_googlehome;
            case "googlepay" -> R.string.cc_title_googlepay;
            case "dtmdtm" -> R.string.cc_title_desktop;
            case "scanner" -> R.string.cc_title_scanner;
            case "uwb_shp" -> R.string.cc_title_uwb;
            case "voicetrans" -> voiceTranslationTitle(context);
            case "freeformhang" -> R.string.cc_title_floating_window;
            case "dolbyatomssound" -> R.string.cc_title_dolby;
            case "work" -> R.string.cc_title_work;
            case "hearingassisttile" -> R.string.cc_title_hearing_assist;
            case "taskmanager" -> R.string.cc_title_active_apps;
            case "camerahandle" -> R.string.cc_title_camera_grip;
            case "carsickness" -> R.string.cc_title_motion_relief;
            case "cast" -> R.string.cc_title_cast;
            case "saver" -> R.string.cc_title_saver;
            case "cameratoggle" -> R.string.cc_title_camera_access;
            case "mictoggle" -> R.string.cc_title_mic_access;
            case "alarm" -> R.string.cc_title_alarm;
            case "dark" -> R.string.cc_title_dark_theme;
            case "qr_code_scanner" -> R.string.cc_title_qr_scanner;
            case "record_issue" -> R.string.cc_title_record_issue;
            case "notes" -> R.string.cc_title_notes;
            case "inversion" -> R.string.cc_title_inversion;
            case "reduce_brightness" -> R.string.cc_title_reduce_brightness;
            case "onehanded" -> R.string.cc_title_one_handed;
            case "color_correction" -> R.string.cc_title_color_correction;
            case "dream" -> R.string.cc_title_screen_saver;
            case "font_scaling" -> R.string.cc_title_font_size;
            case "hearing_devices" -> R.string.cc_title_hearing_devices;
            case "wirelesspower" -> R.string.cc_title_wireless_power;
            case "papermode" -> R.string.cc_title_reading;
            case "custom(com.miui.mishare.connectivity/.tile.misharetileservice)" -> R.string.cc_title_mishare;
            case "custom(com.milink.service/com.milink.ui.service.milinktileservice)" -> R.string.cc_title_milink;
            case "custom(tornaco.apps.shortx/.ui.service.tile.tile2)" -> R.string.cc_title_shortx_2;
            default -> 0;
        };
    }

    @StringRes private static int voiceTranslationTitle(Context context) {
        // HyperOS reuses the same spec for two generations of the translation app.
        try {
            Bundle metadata = context.getPackageManager().getApplicationInfo("com.xiaomi.aiasst.vision",
                    PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA)).metaData;
            if (metadata != null && metadata.getBoolean("isNewCharVoiceTrans")) return R.string.cc_title_conversation;
        } catch (PackageManager.NameNotFoundException missing) {
            return R.string.cc_title_interpret;
        }
        return R.string.cc_title_interpret;
    }
}
