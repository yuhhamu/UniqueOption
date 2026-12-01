package com.yuhhamu.uniqueoption.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 現在の設定から、プロファイルを作る。既存のプロファイルがあれば、その上に重ねて更新する。 */
public final class ProfileCapture {
    private ProfileCapture() {
    }

    public static final class Result {
        public final Profile profile;
        public final int keys;
        public final int options;

        Result(Profile profile, int keys, int options) {
            this.profile = profile;
            this.keys = keys;
            this.options = options;
        }
    }

    /**
     * @param base         更新元。新規ならnull
     * @param optionLines  options.txtの行
     * @param installed    いま登録されているキー
     */
    public static Result capture(Profile base, String id, String name, List<String> optionLines,
                                 List<InstalledKey> installed, Set<String> loadedMods, String mcVersion) {
        Profile p = new Profile();
        p.id = id;
        p.name = name != null ? name : (base != null && base.name != null ? base.name : id);
        p.defaultProfile = base != null && base.defaultProfile;
        if (base != null) {
            p.schema = base.schema;
            p.mods = new LinkedHashMap<String, ModSettings>(base.mods);
            p.options.values.putAll(base.options.values);
            p.options.excluded.addAll(base.options.excluded);
        }

        int optionCount = 0;
        for (String line : optionLines) {
            int i = line.indexOf(':');
            if (i <= 0) {
                continue;
            }
            String key = line.substring(0, i);
            String value = line.substring(i + 1);
            if (!OptionsMerger.isManaged(key) || p.options.isExcluded(key) || OptionsCatalog.check(key, value) != null) {
                continue;
            }
            p.options.values.put(key, value);
            optionCount++;
        }

        List<KeyEntry> entries = new ArrayList<KeyEntry>();
        if (base != null) {
            for (KeyEntry e : base.keybinds) {
                KeyEntry c = new KeyEntry(e.id, e.mod, e.main, new ArrayList<KeyCombo>(e.subs));
                c.mc = e.mc;
                entries.add(c);
            }
        }
        int keyCount = 0;
        for (InstalledKey ik : installed) {
            String mod = KeyIdentity.modOf(ik.name, ik.category, loadedMods);
            ModSettings ms = p.settingsOf(mod);
            if (!ms.enabled) {
                continue;
            }
            String canonical = ms.canonicalId(ik.name);
            KeyEntry target = null;
            for (KeyEntry e : entries) {
                if (e.id == null || !e.id.equals(canonical) || !mod.equals(e.mod)) {
                    continue;
                }
                if (e.mc != null && e.mc.equals(mcVersion)) {
                    target = e;
                    break;
                }
                if (e.mc == null && ms.shareAcrossVersions && target == null) {
                    target = e;
                }
            }
            if (target == null) {
                target = new KeyEntry(canonical, mod, ik.current, new ArrayList<KeyCombo>());
                target.mc = ms.shareAcrossVersions ? null : mcVersion;
                entries.add(target);
            } else {
                target.main = ik.current;
            }
            keyCount++;
        }
        p.keybinds = entries;
        return new Result(p, keyCount, optionCount);
    }

    /** 画面表示用に、options.txtの行を項目名と値の対応にする。 */
    public static Map<String, String> parse(List<String> lines) {
        Map<String, String> map = new LinkedHashMap<String, String>();
        for (String line : lines) {
            int i = line.indexOf(':');
            if (i > 0) {
                map.put(line.substring(0, i), line.substring(i + 1));
            }
        }
        return map;
    }
}
