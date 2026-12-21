package com.yuhhamu.uniqueoption.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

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

        List<ConflictPolicy.Occupied> managed = new ArrayList<ConflictPolicy.Occupied>();
        List<Assignment> result = new ArrayList<Assignment>();
        int start = 0;
        while (start < targets.size()) {
            int end = start;
            while (end < targets.size() && targets.get(end).priority == targets.get(start).priority) {
                end++;
            }
            List<ConflictPolicy.Occupied> added = new ArrayList<ConflictPolicy.Occupied>();
            List<ConflictPolicy.Occupied> unmoved = new ArrayList<ConflictPolicy.Occupied>();
            List<Target> unresolved = new ArrayList<Target>();
            int keptOnMain = 0;
            for (int n = start; n < end; n++) {
                Target t = targets.get(n);
                List<KeyCombo> candidates = t.entry.candidates();
                Assignment assigned = null;
                for (int i = 0; i < candidates.size(); i++) {
                    KeyCombo c = candidates.get(i);
                    if (c.isUnbound()) {
                        if (i == 0) {
                            assigned = new Assignment(t.key, KeyCombo.UNBOUND, 0, candidates.get(0));
                            break;
                        }
                        continue;
                    }
                    if (!policy.supports(c)) {
                        continue;
                    }
                    if (!policy.conflicts(c, t.key.context, occupied)) {
                        ConflictPolicy.Occupied o = new ConflictPolicy.Occupied(c, t.key.context);
                        added.add(o);
                        if (c.equals(t.key.current)) {
                            unmoved.add(o);
                        }
                        assigned = new Assignment(t.key, c, i, candidates.get(0));
                        break;
                    }
                }
                if (assigned != null) {
                    result.add(assigned);
                } else {
                    boolean onMain = t.key.current.equals(candidates.get(0));
                    unresolved.add(onMain ? keptOnMain++ : unresolved.size(), t);
                }
            }
            managed.addAll(added);
            occupied.addAll(added);
            for (Target t : unresolved) {
                Assignment a = keepCurrent(t, policy, managed, added, unmoved);
                if (!a.result.isUnbound()) {
                    ConflictPolicy.Occupied o = new ConflictPolicy.Occupied(a.result, t.key.context);
                    added.add(o);
                    unmoved.add(o);
                    managed.add(o);
                    occupied.add(o);
                }
                result.add(a);
            }
            start = end;
        }
        return result;
    }

    private static Assignment keepCurrent(Target t, ConflictPolicy policy, List<ConflictPolicy.Occupied> managed,
                                          List<ConflictPolicy.Occupied> sameTier,
                                          List<ConflictPolicy.Occupied> unmoved) {
        KeyCombo main = t.entry.candidates().get(0);
        KeyCombo current = t.key.current;
        boolean isMain = current.equals(main);
        List<ConflictPolicy.Occupied> rivals = new ArrayList<ConflictPolicy.Occupied>(managed);
        rivals.removeAll(isMain ? sameTier : unmoved);
        if (current.isUnbound() || policy.conflicts(current, t.key.context, rivals)) {
            return new Assignment(t.key, KeyCombo.UNBOUND, -1, main);
        }
        return new Assignment(t.key, current, isMain ? 0 : -1, main);
    }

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
