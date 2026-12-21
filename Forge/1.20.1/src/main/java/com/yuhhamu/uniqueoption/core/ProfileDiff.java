package com.yuhhamu.uniqueoption.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ProfileDiff {
    private ProfileDiff() {
    }

    public static final class Item {
        public final boolean key;
        public final String name;
        public final String current;
        public final String target;

        public final KeyCombo currentCombo;
        public final KeyCombo targetCombo;
        public final boolean selected;

        Item(boolean key, String name, String current, String target, KeyCombo currentCombo, KeyCombo targetCombo,
             boolean selected) {
            this.key = key;
            this.name = name;
            this.current = current;
            this.target = target;
            this.currentCombo = currentCombo;
            this.targetCombo = targetCombo;
            this.selected = selected;
        }
    }

    public static List<Item> compute(Profile profile, String mcVersion, List<String> optionLines,
                                     List<InstalledKey> installed, Set<String> loadedMods, ConflictPolicy policy) {
        return compute(profile, mcVersion, optionLines, installed, loadedMods, policy, new DiffSkip());
    }

    public static List<Item> compute(Profile profile, String mcVersion, List<String> optionLines,
                                     List<InstalledKey> installed, Set<String> loadedMods, ConflictPolicy policy,
                                     DiffSkip skip) {
        List<Item> items = new ArrayList<Item>();
        Map<String, String> now = ProfileCapture.parse(optionLines);
        for (Map.Entry<String, String> e : profile.options.values.entrySet()) {
            String key = e.getKey();
            if (!OptionsMerger.isManaged(key) || profile.options.isExcluded(key)
                    || OptionsCatalog.check(key, e.getValue()) != null) {
                continue;
            }
            String cur = now.get(key);
            if (!e.getValue().equals(cur)) {
                items.add(new Item(false, key, cur == null ? "-" : cur, e.getValue(), null, null,
                        !skip.has(false, key)));
            }
        }
        for (Assignment a : KeyApplyPlanner.plan(profile, mcVersion, installed, loadedMods, policy, false)) {
            if (skip.has(true, a.key.name)) {
                addKey(items, a, false);
            }
        }
        Profile rest = FirstSeen.unseenOnly(profile, installed, loadedMods, skip.keys);
        for (Assignment a : KeyApplyPlanner.plan(rest, mcVersion, installed, loadedMods, policy, false)) {
            addKey(items, a, true);
        }
        sortLikeInstalled(items, installed);
        return items;
    }

    private static void addKey(List<Item> items, Assignment a, boolean selected) {
        if (a.changed()) {
            items.add(new Item(true, a.key.name, show(a.key.current), show(a.result), a.key.current, a.result, selected));
        }
    }

    private static void sortLikeInstalled(List<Item> items, List<InstalledKey> installed) {
        final Map<String, Integer> order = new HashMap<String, Integer>();
        for (InstalledKey k : installed) {
            order.put(k.name, order.size());
        }
        Collections.sort(items, new Comparator<Item>() {
            @Override
            public int compare(Item a, Item b) {
                int x = a.key ? order.get(a.name) : -1;
                int y = b.key ? order.get(b.name) : -1;
                return x < y ? -1 : (x == y ? 0 : 1);
            }
        });
    }

    public static String show(KeyCombo c) {
        if (c.isUnbound()) {
            return "-";
        }
        String k = c.key();
        if (k.startsWith("key.keyboard.")) {
            k = k.substring("key.keyboard.".length());
        } else if (k.startsWith("key.")) {
            k = k.substring("key.".length());
        }
        StringBuilder sb = new StringBuilder();
        for (String m : c.mods()) {
            sb.append(m).append('+');
        }
        return sb.append(k).toString();
    }
}
