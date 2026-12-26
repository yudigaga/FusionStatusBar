package com.xtjm.fusionstatusbar;

import android.content.res.AssetManager;
import android.content.res.Resources;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.WeakHashMap;

/** Host APKs supply the IDs. Read dimension values from the current configuration each time. */
final class HostResourceIds {
    private static final int LIMIT = 96;
    private static final WeakHashMap<Resources, HostResourceIds> TABLES = new WeakHashMap<>();

    private final WeakReference<AssetManager> assets;
    private final HashMap<String, HashMap<String, HashMap<String, Integer>>> packages = new HashMap<>();
    private int size;

    private HostResourceIds(AssetManager assets) {
        this.assets = new WeakReference<>(assets);
    }

    static synchronized int find(Resources resources, String name, String type, String owner) {
        AssetManager assets = resources.getAssets();
        HostResourceIds table = TABLES.get(resources);
        if (table == null || table.assets.get() != assets) {
            table = new HostResourceIds(assets);
            TABLES.put(resources, table);
        }
        var types = table.packages.get(owner);
        var names = types == null ? null : types.get(type);
        Integer cached = names == null ? null : names.get(name);
        if (cached != null) return cached;

        // A plugin may attach its assets after the first layout pass.
        int id = resources.getIdentifier(name, type, owner);
        if (id != 0 && table.size < LIMIT) {
            table.packages.computeIfAbsent(owner, key -> new HashMap<>())
                    .computeIfAbsent(type, key -> new HashMap<>()).put(name, id);
            table.size++;
        }
        return id;
    }
}
