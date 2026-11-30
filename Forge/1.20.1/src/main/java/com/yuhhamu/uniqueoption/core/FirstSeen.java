package com.yuhhamu.uniqueoption.core;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 初回の判定をキー単位で行う。見たことがあるキーは、プロファイルの対象から外す。 */
public final class FirstSeen {
    private FirstSeen() {
    }

    /** seenに含まれるキーの項目を除いたプロファイルを返す。外したキーは、現在の割り当てのまま使用済みとして扱われる。 */
    public static Profile unseenOnly(Profile p, List<InstalledKey> installed, Set<String> loadedMods,
                                     Collection<String> seen) {
        Set<String> seenSet = new HashSet<String>(seen);
        Set<String> seenCanonical = new HashSet<String>();
        for (InstalledKey k : installed) {
            if (seenSet.contains(k.name)) {
                String mod = KeyIdentity.modOf(k.name, k.category, loadedMods);
                seenCanonical.add(p.settingsOf(mod).canonicalId(k.name));
            }
        }
        Profile q = new Profile();
        q.schema = p.schema;
        q.id = p.id;
        q.name = p.name;
        q.mods = p.mods;
        q.options = p.options;
        for (KeyEntry e : p.keybinds) {
            if (!seenCanonical.contains(e.id)) {
                q.keybinds.add(e);
            }
        }
        return q;
    }
}
