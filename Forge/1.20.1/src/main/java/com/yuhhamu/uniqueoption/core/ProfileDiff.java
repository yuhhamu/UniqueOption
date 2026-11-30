package com.yuhhamu.uniqueoption.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** プロファイルを適用したときに変わる項目の一覧。実際の適用と同じ計画から作る。 */
public final class ProfileDiff {
    private ProfileDiff() {
    }

    public static final class Item {
        public final boolean key;
        public final String name;
        public final String current;
        public final String target;
        /** キーの項目のときだけ入る。画面側で表示用の名前へ直すために持つ。 */
        public final KeyCombo currentCombo;
        public final KeyCombo targetCombo;

        Item(boolean key, String name, String current, String target) {
            this(key, name, current, target, null, null);
        }

        Item(boolean key, String name, String current, String target, KeyCombo currentCombo, KeyCombo targetCombo) {
            this.key = key;
            this.name = name;
            this.current = current;
            this.target = target;
            this.currentCombo = currentCombo;
            this.targetCombo = targetCombo;
        }
    }

    public static List<Item> compute(Profile profile, String mcVersion, List<String> optionLines,
                                     List<InstalledKey> installed, Set<String> loadedMods, ConflictPolicy policy) {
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
                items.add(new Item(false, key, cur == null ? "-" : cur, e.getValue()));
            }
        }
        for (Assignment a : KeyApplyPlanner.plan(profile, mcVersion, installed, loadedMods, policy, false)) {
            if (a.changed()) {
                items.add(new Item(true, a.key.name, show(a.key.current), show(a.result), a.key.current, a.result));
            }
        }
        return items;
    }

    /** key.keyboard.g を g、修飾キー付きを CONTROL+g のように短く表す。 */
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
