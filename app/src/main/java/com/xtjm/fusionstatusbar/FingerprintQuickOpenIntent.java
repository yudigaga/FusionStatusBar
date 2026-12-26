package com.xtjm.fusionstatusbar;

import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import java.net.URISyntaxException;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

final class FingerprintQuickOpenIntent {
    private static final String MARKER = "#Intent;";
    private static final String END = ";end";
    private static final String ACTIVITY_COMMAND = "shell am start -n ";
    private static final String SEVO_SHARE = "searchevo://main/shortcutsAdd?";
    private static final int BLOCKED_FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            | Intent.FLAG_ACTIVITY_FORWARD_RESULT;
    private static final String WECHAT_PACKAGE = "com.tencent.mm";
    private static final String WECHAT_PAGE = WECHAT_PACKAGE + ".framework.app.UIPageFragmentActivity";
    private static final String WECHAT_SHORTCUT = WECHAT_PACKAGE + ".ui.ShortCutDispatchActivity";
    private static final String WECHAT_LAUNCH_TYPE = "LauncherUI.Shortcut.LaunchType";
    private static final String WECHAT_WALLET = "launch_type_offline_wallet";
    private static final String WALLET_LOCK = "check_wallet_lock";
    private static final Pattern INVALID_ESCAPE = Pattern.compile("%(?![a-fA-F0-9]{2})");
    private static final Pattern COMPONENT = Pattern.compile("[a-zA-Z0-9_.]+/[a-zA-Z0-9_$]*\\.[a-zA-Z0-9_.$]+");
    private static final Pattern QUALIFIED_CLASS = Pattern.compile("[a-zA-Z_][a-zA-Z0-9_.]*\\.[A-Z_$][a-zA-Z0-9_$]*");
    private static final int ACTIVITY_FLAGS = Intent.FLAG_ACTIVITY_NEW_TASK
            | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP
            | Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_NO_ANIMATION
            | Intent.FLAG_ACTIVITY_NO_USER_ACTION | Intent.FLAG_ACTIVITY_PREVIOUS_IS_TOP
            | Intent.FLAG_ACTIVITY_NO_HISTORY | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            | Intent.FLAG_ACTIVITY_NEW_DOCUMENT | Intent.FLAG_ACTIVITY_MULTIPLE_TASK
            | Intent.FLAG_ACTIVITY_TASK_ON_HOME | Intent.FLAG_ACTIVITY_RETAIN_IN_RECENTS
            | Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT | Intent.FLAG_ACTIVITY_REQUIRE_DEFAULT
            | Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER;

    record Input(Intent intent, int errorRes, boolean adjustedFlags) {
        static Input invalid(int resource) { return new Input(null, resource, false); }
    }

    private FingerprintQuickOpenIntent() { }

    static boolean isIntentUri(String value) {
        if (value == null || value.length() > FingerprintQuickOpenConfig.MAX_URI_LENGTH) return false;
        value = value.trim();
        return value.startsWith("intent:") || value.startsWith("android-app://")
                || value.startsWith(SEVO_SHARE) || value.contains(MARKER) || COMPONENT.matcher(value).matches();
    }

    static Intent parse(String value) {
        Intent intent = read(value).intent();
        return intent != null && intent.getPackage() != null ? intent : null;
    }

    static String bindPackage(Intent intent, String packageName) {
        if (intent.getPackage() != null || intent.getComponent() != null
                || !DesktopConfig.isValidPackageName(packageName)) return null;
        String bound = new Intent(intent).setPackage(packageName).toUri(Intent.URI_INTENT_SCHEME);
        return parse(bound) != null ? bound : null;
    }

    static Input read(String value) {
        if (value == null || value.isBlank()) return Input.invalid(R.string.fingerprint_quick_open_invalid_uri);
        if (value.length() > FingerprintQuickOpenConfig.MAX_URI_LENGTH) {
            return Input.invalid(R.string.fingerprint_quick_open_too_long);
        }
        value = value.trim();
        if (value.startsWith(ACTIVITY_COMMAND)) {
            String target = value.substring(ACTIVITY_COMMAND.length());
            if (!COMPONENT.matcher(target).matches()) {
                return Input.invalid(R.string.fingerprint_shell_invalid);
            }
            value = target;
        }
        if (INVALID_ESCAPE.matcher(value).find()) return Input.invalid(R.string.fingerprint_quick_open_invalid_fields);
        if (value.startsWith(SEVO_SHARE)) {
            Uri share = Uri.parse(value);
            if (share.getEncodedFragment() != null || share.getQueryParameters("url").size() != 1
                    || share.getQueryParameters("pkgName").size() > 1) {
                return Input.invalid(R.string.fingerprint_quick_open_invalid_share);
            }
            String url = share.getQueryParameter("url").trim();
            String pkg = share.getQueryParameter("pkgName");
            if (pkg != null && pkg.isBlank()) pkg = null;
            if (pkg != null && !DesktopConfig.isValidPackageName(pkg)) {
                return Input.invalid(R.string.fingerprint_quick_open_invalid_share);
            }
            // The shortcut catalog encodes its inner URL twice. Stop as soon as the URI is recognizable.
            if (!url.startsWith(MARKER) && Uri.parse(url).getScheme() == null) {
                url = Uri.decode(url.replace("+", "%20")).trim();
            }
            if (url.isEmpty() || url.startsWith(SEVO_SHARE) || INVALID_ESCAPE.matcher(url).find()) {
                return Input.invalid(R.string.fingerprint_quick_open_invalid_share);
            }
            return readUri(url, pkg);
        }
        return readUri(value, null);
    }

    private static Input readUri(String value, String expectedPackage) {
        if (COMPONENT.matcher(value).matches()) {
            value = MARKER + "component=" + value + END;
        } else if (expectedPackage != null && QUALIFIED_CLASS.matcher(value).matches()) {
            value = MARKER + "component=" + expectedPackage + "/" + value + END;
        }
        if (value.contains(MARKER) && (value.endsWith(END + "'") || value.endsWith(END + "\""))) {
            int start = value.charAt(0) == value.charAt(value.length() - 1) ? 1 : 0;
            value = value.substring(start, value.length() - 1);
        }
        if (value.startsWith(MARKER)) value = "intent:" + value;
        boolean androidApp = value.startsWith("android-app://");
        if (androidApp) {
            int suffix = value.lastIndexOf(MARKER);
            String base = suffix < 0 ? value : value.substring(0, suffix);
            Uri app = Uri.parse(base);
            String owner = app.getEncodedAuthority();
            if (!DesktopConfig.isValidPackageName(owner)) return Input.invalid(R.string.fingerprint_quick_open_invalid_uri);
            if (expectedPackage != null && !expectedPackage.equals(owner)) {
                return Input.invalid(R.string.fingerprint_quick_open_conflict);
            }
            expectedPackage = owner;
            String path = app.getEncodedPath();
            // Android drops the inner authority if no slash follows it (e.g. /example/open?q=1).
            if (path != null && path.matches("/[a-zA-Z][a-zA-Z0-9+.-]*/[^/]+")) {
                int split = path.indexOf('/', 1);
                String scheme = path.substring(1, split);
                String data = scheme + "://" + base.substring("android-app://".length() + owner.length() + split + 1);
                if (!FingerprintQuickOpenConfig.isValidDataUri(data)) {
                    return Input.invalid(R.string.fingerprint_quick_open_unsupported_scheme);
                }
                value = data + value.substring(base.length());
                androidApp = false;
            }
        }

        int fragment = value.lastIndexOf(MARKER);
        boolean adjusted = false;
        Intent parsed;
        try {
            if (fragment >= 0) {
                if (!value.endsWith(END) || value.lastIndexOf('#') != fragment) {
                    return Input.invalid(R.string.fingerprint_quick_open_invalid_fields);
                }
                int fieldsStart = fragment + MARKER.length();
                int fieldsEnd = value.length() - END.length();
                if (fieldsStart >= fieldsEnd) return Input.invalid(R.string.fingerprint_quick_open_invalid_fields);
                StringBuilder uri = new StringBuilder(value.substring(0, fieldsStart));
                Set<String> names = new HashSet<>();
                Set<String> extraKeys = new HashSet<>();
                for (String field : value.substring(fieldsStart, fieldsEnd).split(";", -1)) {
                    int equals = field.indexOf('=');
                    if (equals < 1) return Input.invalid(R.string.fingerprint_quick_open_invalid_fields);
                    String name = field.substring(0, equals);
                    String decoded = Uri.decode(field.substring(equals + 1));
                    if (name.length() > 2 && name.charAt(1) == '.') {
                        // Only undo Markdown escapes in keys. Encoded characters and extra values are data.
                        String normalized = name.replace("\\_", "_");
                        if (!extraKeys.add(Uri.decode(normalized.substring(2)))
                                || !isValidExtra(name.charAt(0), decoded)) {
                            return Input.invalid(R.string.fingerprint_quick_open_invalid_fields);
                        }
                        uri.append(normalized).append(field, equals, field.length()).append(';');
                        continue;
                    }
                    if (!"category".equals(name) && !names.add(name)) {
                        return Input.invalid(R.string.fingerprint_quick_open_invalid_fields);
                    }
                    if ("launchFlags".equals(name) || "extendedLaunchFlags".equals(name)) {
                        long flags;
                        try {
                            flags = Long.decode(decoded);
                        } catch (NumberFormatException invalid) {
                            return Input.invalid(R.string.fingerprint_quick_open_invalid_flags);
                        }
                        if (flags < Integer.MIN_VALUE || flags > 0xffffffffL) {
                            return Input.invalid(R.string.fingerprint_quick_open_invalid_flags);
                        }
                        if ("extendedLaunchFlags".equals(name)) {
                            adjusted |= flags != 0 && flags != 4;
                            continue;
                        }
                        if (((int) flags & BLOCKED_FLAGS) != 0) return Input.invalid(R.string.fingerprint_quick_open_invalid_flags);
                        int portable = (int) flags & ACTIVITY_FLAGS;
                        adjusted |= portable != (int) flags;
                        uri.append("launchFlags=0x").append(Integer.toHexString(portable)).append(';');
                        continue;
                    }
                    if ("package".equals(name) && expectedPackage != null && !expectedPackage.equals(decoded)) {
                        return Input.invalid(R.string.fingerprint_quick_open_conflict);
                    }
                    if ("scheme".equals(name) && !value.startsWith("intent:") || !isValidField(name, decoded)) {
                        return Input.invalid(R.string.fingerprint_quick_open_invalid_fields);
                    }
                    uri.append(field).append(';');
                }
                parsed = Intent.parseUri(uri.append("end").toString(), 0);
                if (names.contains("component") && parsed.getComponent() == null
                        || names.contains("sourceBounds") && parsed.getSourceBounds() == null) {
                    return Input.invalid(R.string.fingerprint_quick_open_invalid_fields);
                }
            } else if (androidApp) {
                parsed = Intent.parseUri(value, Intent.URI_ANDROID_APP_SCHEME);
            } else {
                if (Uri.parse(value).getScheme() == null || value.startsWith("intent:")) {
                    return Input.invalid(R.string.fingerprint_quick_open_invalid_uri);
                }
                parsed = new Intent(Intent.ACTION_VIEW, Uri.parse(value));
            }
        } catch (IllegalArgumentException | URISyntaxException invalid) {
            return Input.invalid(R.string.fingerprint_quick_open_invalid_fields);
        }
        return finish(parsed, expectedPackage, adjusted);
    }

    private static Input finish(Intent parsed, String expectedPackage, boolean adjusted) {
        ComponentName component = parsed.getComponent();
        String packageName = parsed.getPackage();
        if (component != null) {
            if (component.getClassName().length() > FingerprintQuickOpenConfig.MAX_ACTIVITY_LENGTH
                    || !component.getClassName().matches("[a-zA-Z0-9_.$]+")) {
                return Input.invalid(R.string.fingerprint_quick_open_invalid_fields);
            }
            if (packageName != null && !component.getPackageName().equals(packageName)) {
                return Input.invalid(R.string.fingerprint_quick_open_conflict);
            }
            packageName = component.getPackageName();
        }
        if (expectedPackage != null && packageName != null && !expectedPackage.equals(packageName)) {
            return Input.invalid(R.string.fingerprint_quick_open_conflict);
        }
        if (packageName == null) packageName = expectedPackage;
        if (packageName != null && !DesktopConfig.isValidPackageName(packageName)) {
            return Input.invalid(R.string.fingerprint_quick_open_invalid_uri);
        }
        Uri data = parsed.getData();
        if (data != null) {
            String raw = data.toString();
            if (!FingerprintQuickOpenConfig.isValidDataUri(raw)) {
                int query = raw.indexOf('?');
                if (query < 0 || raw.chars().anyMatch(Character::isISOControl)) {
                    return Input.invalid(R.string.fingerprint_quick_open_unsupported_scheme);
                }
                // Shared links may contain literal JSON. Keep delimiters and existing percent escapes intact.
                raw = raw.substring(0, query + 1) + Uri.encode(raw.substring(query + 1), "%&=+/:?@$,;#");
                if (!FingerprintQuickOpenConfig.isValidDataUri(raw)) {
                    return Input.invalid(R.string.fingerprint_quick_open_unsupported_scheme);
                }
                data = Uri.parse(raw);
            }
        }
        if (packageName == null && data == null && parsed.getType() == null && Intent.ACTION_VIEW.equals(parsed.getAction())) {
            return Input.invalid(R.string.fingerprint_quick_open_invalid_uri);
        }
        Bundle extras = parsed.getExtras();
        // Use the wallet shortcut and request a lock check regardless of the captured flag.
        if (component != null && WECHAT_PACKAGE.equals(packageName) && WECHAT_PAGE.equals(component.getClassName())
                && Intent.ACTION_VIEW.equals(parsed.getAction()) && data == null && parsed.getType() == null
                && parsed.getCategories() == null && parsed.getFlags() == 0 && extras != null
                && extras.size() == 2 && extras.get("kinda_enter_animation") instanceof Integer
                && extras.get(WALLET_LOCK) instanceof Boolean) {
            Intent shortcut = new Intent(WECHAT_PACKAGE + ".ui.ShortCutDispatchAction")
                    .setPackage(WECHAT_PACKAGE).setClassName(WECHAT_PACKAGE, WECHAT_SHORTCUT)
                    .putExtra(WECHAT_LAUNCH_TYPE, WECHAT_WALLET).putExtra(WALLET_LOCK, true);
            return new Input(shortcut, 0, adjusted);
        }
        if (component != null && !allowsTarget(parsed, component)) {
            return Input.invalid(R.string.fingerprint_quick_open_invalid_fields);
        }
        parsed.setPackage(packageName);
        if (data != null) parsed.setDataAndType(data.normalizeScheme(), parsed.getType());
        if (component == null && Intent.ACTION_MAIN.equals(parsed.getAction()) && data == null
                && parsed.getCategories() == null) parsed.addCategory(Intent.CATEGORY_LAUNCHER);
        return new Input(parsed, 0, adjusted);
    }

    static boolean isWechatWalletShortcut(Intent intent) {
        ComponentName component = intent.getComponent();
        return component != null && WECHAT_PACKAGE.equals(component.getPackageName())
                && WECHAT_SHORTCUT.equals(component.getClassName())
                && WECHAT_WALLET.equals(intent.getStringExtra(WECHAT_LAUNCH_TYPE));
    }

    static boolean allowsTarget(Intent intent, ComponentName target) {
        if (!WECHAT_PACKAGE.equals(target.getPackageName()) || !WECHAT_PAGE.equals(target.getClassName())) return true;
        return intent.getBooleanExtra(WALLET_LOCK, false);
    }

    private static boolean isValidField(String name, String value) {
        return switch (name) {
            case "action", "category" -> !value.isBlank() && value.chars().noneMatch(Character::isISOControl);
            case "component", "package" -> !value.isEmpty();
            case "scheme" -> value.matches("[A-Za-z][A-Za-z0-9+.-]*");
            case "type" -> value.matches("[^/\\s;]+/[^/\\s;]+");
            case "identifier" -> true;
            case "sourceBounds" -> !value.isBlank();
            default -> false;
        };
    }

    private static boolean isValidExtra(char type, String value) {
        return switch (type) {
            case 'B' -> "true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value);
            case 'c' -> value.length() == 1;
            case 'S', 'b', 'd', 'f', 'i', 'l', 's' -> true;
            default -> false;
        };
    }
}
