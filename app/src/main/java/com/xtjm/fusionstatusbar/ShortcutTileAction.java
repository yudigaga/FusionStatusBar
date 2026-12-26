package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.content.pm.PackageManager;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** A closed set of launch targets shared by the panel and status bar. */
record ShortcutTileAction(int type, String value, boolean useRoot) {
    private static final int MAX_LENGTH = FingerprintQuickOpenConfig.MAX_URI_LENGTH;
    static final int AUTO_BRIGHTNESS = 6;
    static final int ROTATION = 7;
    static final int[] SYSTEM = {
            DesktopConfig.ACTION_NOTIFICATIONS, DesktopConfig.ACTION_QUICK_SETTINGS,
            DesktopConfig.ACTION_LOCK_DEVICE, DesktopConfig.ACTION_RECENTS,
            DesktopConfig.ACTION_SCREENSHOT, DesktopConfig.ACTION_POWER_MENU
    };

    static ShortcutTileAction none() {
        return new ShortcutTileAction(DesktopConfig.ACTION_NATIVE, "", false);
    }

    static ShortcutTileAction system(int action) {
        return new ShortcutTileAction(action, "", false);
    }

    static ShortcutTileAction app(String packageName) {
        return new ShortcutTileAction(DesktopConfig.ACTION_LAUNCH_APP, packageName, false);
    }

    static ShortcutTileAction link(String uri, boolean root) {
        return new ShortcutTileAction(DesktopConfig.ACTION_LAUNCH_ACTIVITY, uri, root);
    }

    static ShortcutTileAction shortcut(String target) {
        return new ShortcutTileAction(DesktopConfig.ACTION_LAUNCH_SHORTCUT, target, false);
    }

    static ShortcutTileAction shortcut(DesktopShortcutCatalog.Choice choice) {
        try {
            JSONObject json = new JSONObject(choice.target);
            return shortcut(json.put("label", choice.label).toString());
        } catch (JSONException invalid) {
            return none();
        }
    }

    static ShortcutTileAction toggle(int id) {
        return new ShortcutTileAction(DesktopConfig.ACTION_TOGGLE, Integer.toString(id), false);
    }

    boolean isEmpty() { return type == DesktopConfig.ACTION_NATIVE; }

    boolean valid() {
        if (value == null || value.length() > MAX_LENGTH
                || useRoot && type != DesktopConfig.ACTION_LAUNCH_ACTIVITY) return false;
        return switch (type) {
            case DesktopConfig.ACTION_NATIVE -> value.isEmpty();
            case DesktopConfig.ACTION_LAUNCH_APP -> DesktopConfig.isValidPackageName(value);
            case DesktopConfig.ACTION_LAUNCH_ACTIVITY -> FingerprintQuickOpenIntent.parse(value) != null;
            case DesktopConfig.ACTION_LAUNCH_SHORTCUT -> !shortcutPackage(value).isEmpty();
            case DesktopConfig.ACTION_TOGGLE -> value.equals("6") || value.equals("7");
            default -> value.isEmpty() && systemLabel(type) != 0;
        };
    }

    String packageName() {
        if (type == DesktopConfig.ACTION_LAUNCH_APP) return value;
        if (type == DesktopConfig.ACTION_LAUNCH_SHORTCUT) return shortcutPackage(value);
        if (type == DesktopConfig.ACTION_LAUNCH_ACTIVITY) {
            var intent = FingerprintQuickOpenIntent.parse(value);
            return intent == null ? "" : intent.getPackage();
        }
        return "";
    }

    private static String shortcutPackage(String input) {
        try {
            JSONObject json = new JSONObject(input);
            if (!(json.opt("package") instanceof String pkg) || !DesktopConfig.isValidPackageName(pkg)
                    || !(json.opt("id") instanceof String id) || id.isBlank() || id.length() > 1024) return "";
            return pkg;
        } catch (JSONException invalid) {
            return "";
        }
    }

    static int systemLabel(int action) {
        return switch (action) {
            case DesktopConfig.ACTION_NOTIFICATIONS -> R.string.desktop_action_notifications;
            case DesktopConfig.ACTION_QUICK_SETTINGS -> R.string.desktop_action_quick_settings;
            case DesktopConfig.ACTION_LOCK_DEVICE -> R.string.desktop_action_lock_device;
            case DesktopConfig.ACTION_POWER_MENU -> R.string.desktop_action_power_menu;
            case DesktopConfig.ACTION_SCREENSHOT -> R.string.desktop_action_screenshot;
            case DesktopConfig.ACTION_RECENTS -> R.string.desktop_action_recents;
            default -> 0;
        };
    }

    String label(Context context) {
        if (isEmpty()) return ModuleStrings.get(context, R.string.desktop_action_native);
        int label = systemLabel(type);
        if (label != 0) return ModuleStrings.get(context, label);
        if (type == DesktopConfig.ACTION_TOGGLE) {
            return ModuleStrings.get(context, value.equals("6")
                    ? R.string.shortcut_tile_brightness : R.string.shortcut_tile_rotation);
        }
        String pkg = packageName();
        String name = pkg;
        try {
            var pm = context.getPackageManager();
            name = pm.getApplicationLabel(pm.getApplicationInfo(pkg,
                    PackageManager.MATCH_DISABLED_COMPONENTS)).toString();
        } catch (PackageManager.NameNotFoundException missing) {
            return pkg;
        }
        if (type == DesktopConfig.ACTION_LAUNCH_SHORTCUT) {
            try {
                var target = new JSONObject(value);
                return name + " · " + target.optString("label", target.getString("id"));
            } catch (JSONException invalid) {
                return name;
            }
        }
        return name;
    }

    JSONArray toJson() {
        return new JSONArray().put(type).put(value).put(useRoot);
    }

    String encode() { return isEmpty() ? "" : toJson().toString(); }

    static ShortcutTileAction fromJson(JSONArray fields) throws JSONException {
        if (fields.length() != 3 || !(fields.opt(0) instanceof Integer type)
                || !(fields.opt(1) instanceof String value) || !(fields.opt(2) instanceof Boolean root))
            throw new JSONException("Invalid tile action");
        var action = new ShortcutTileAction(type, value, root);
        if (!action.valid()) throw new JSONException("Invalid tile target");
        return action;
    }

    static ShortcutTileAction decode(String encoded) {
        if (encoded == null || encoded.isEmpty() || encoded.length() > ShortcutTileConfig.MAX_LENGTH) return none();
        try { return fromJson(new JSONArray(encoded)); }
        catch (JSONException invalid) { return none(); }
    }
}
