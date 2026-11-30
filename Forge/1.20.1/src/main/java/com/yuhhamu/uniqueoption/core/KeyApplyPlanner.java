package com.yuhhamu.uniqueoption.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * プロファイルと、いま登録されているキーから、どのキーをどう割り当てるかを決める。
 * 同じ入力からは、常に同じ結果になる。Minecraftには依存しない。
 */
public final class KeyApplyPlanner {

    private KeyApplyPlanner() {
    }

    private static final class Target {
        final InstalledKey key;
        final KeyEntry entry;
        final int priority;
        final int order;

        Target(InstalledKey key, KeyEntry entry, int priority, int order) {
            this.key = key;
            this.entry = entry;
            this.priority = priority;
            this.order = order;
        }
    }

    /**
     * @param mcVersion        いまのMinecraftの版
     * @param loadedMods       導入済みModのid
     * @param ignoreUnmanaged  trueなら、プロファイルに無いModのキーを競合判定に含めない
     * @return プロファイルで決まっているキーだけの割り当て。優先順に並ぶ
     */
    public static List<Assignment> plan(Profile profile, String mcVersion, List<InstalledKey> installed,
                                        Set<String> loadedMods, ConflictPolicy policy, boolean ignoreUnmanaged) {
        List<Target> targets = new ArrayList<Target>();
        List<InstalledKey> unmanaged = new ArrayList<InstalledKey>();

        for (InstalledKey ik : installed) {
            String mod = KeyIdentity.modOf(ik.name, ik.category, loadedMods);
            ModSettings ms = profile.settingsOf(mod);
            KeyEntry entry = null;
            int order = -1;
            int priority = ms.priority;
            if (ms.enabled) {
                String canonical = ms.canonicalId(ik.name);
                int[] idx = new int[1];
                entry = select(profile, mod, canonical, mcVersion, ms, idx);
                order = idx[0];
                priority = ms.priorityOf(canonical);
            }
            if (entry == null) {
                unmanaged.add(ik);
            } else {
                targets.add(new Target(ik, entry, priority, order));
            }
        }

        Collections.sort(targets, new Comparator<Target>() {
            @Override
            public int compare(Target a, Target b) {
                if (a.priority != b.priority) {
                    return a.priority > b.priority ? -1 : 1;
                }
                return a.order < b.order ? -1 : (a.order == b.order ? 0 : 1);
            }
        });

        List<ConflictPolicy.Occupied> occupied = new ArrayList<ConflictPolicy.Occupied>();
        if (!ignoreUnmanaged) {
            for (InstalledKey ik : unmanaged) {
                if (!ik.current.isUnbound()) {
                    occupied.add(new ConflictPolicy.Occupied(ik.current, ik.context));
                }
            }
        }

        List<Assignment> result = new ArrayList<Assignment>();
        for (Target t : targets) {
            List<KeyCombo> candidates = t.entry.candidates();
            Assignment assigned = null;
            for (int i = 0; i < candidates.size(); i++) {
                KeyCombo c = candidates.get(i);
                if (c.isUnbound()) {
                    if (i == 0) {
                        // 本キーが明示的に未割り当てなら、予備キーは試さない。
                        assigned = new Assignment(t.key, KeyCombo.UNBOUND, 0);
                        break;
                    }
                    continue;
                }
                if (!policy.supports(c)) {
                    continue;
                }
                if (!policy.conflicts(c, t.key.context, occupied)) {
                    occupied.add(new ConflictPolicy.Occupied(c, t.key.context));
                    assigned = new Assignment(t.key, c, i);
                    break;
                }
            }
            result.add(assigned != null ? assigned : new Assignment(t.key, KeyCombo.UNBOUND, -1));
        }
        return result;
    }

    /** (Mod, キーID)に合うエントリを選ぶ。版指定つきの項目は、共通の項目より優先する。 */
    private static KeyEntry select(Profile profile, String mod, String canonicalId, String mcVersion,
                                   ModSettings ms, int[] orderOut) {
        KeyEntry versioned = null;
        int versionedOrder = -1;
        KeyEntry shared = null;
        int sharedOrder = -1;
        List<KeyEntry> list = profile.keybinds;
        for (int i = 0; list != null && i < list.size(); i++) {
            KeyEntry e = list.get(i);
            if (e == null || e.id == null || !e.id.equals(canonicalId) || !mod.equals(e.mod)) {
                continue;
            }
            if (e.mc != null) {
                if (e.mc.equals(mcVersion) && versioned == null) {
                    versioned = e;
                    versionedOrder = i;
                }
            } else if (ms.shareAcrossVersions && shared == null) {
                shared = e;
                sharedOrder = i;
            }
        }
        if (versioned != null) {
            orderOut[0] = versionedOrder;
            return versioned;
        }
        orderOut[0] = sharedOrder;
        return shared;
    }
}
