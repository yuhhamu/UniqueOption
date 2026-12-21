package com.yuhhamu.uniqueoption.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    public static Result capture(Profile base, String id, String name, List<String> optionLines,
                                 List<InstalledKey> installed, Set<String> loadedMods, String mcVersion) {
        return capture(base, id, name, optionLines, installed, loadedMods, mcVersion, null, null);
    }

    public static String subsKey(String mod, String canonicalId) {
        return mod + "|" + canonicalId;
    }

    public static Result capture(Profile base, String id, String name, List<String> optionLines,
                                 List<InstalledKey> installed, Set<String> loadedMods, String mcVersion,
                                 Map<String, List<KeyCombo>> subsOverride,
                                 Map<String, Yielded> yielded) {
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
            KeyCombo unresolved = Yielded.mainOf(yielded, ik);
            if (target == null) {
                target = new KeyEntry(canonical, mod, unresolved == null ? ik.current : unresolved, new ArrayList<KeyCombo>());
                target.mc = ms.shareAcrossVersions ? null : mcVersion;
                entries.add(target);
            } else if (unresolved == null) {
                target.main = ik.current;
            }
            if (subsOverride != null) {
                List<KeyCombo> subs = subsOverride.get(subsKey(mod, canonical));
                if (subs != null) {
                    target.subs = new ArrayList<KeyCombo>(subs);
                }
            }
            keyCount++;
        }
        p.keybinds = entries;
        return new Result(p, keyCount, optionCount);
    }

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
