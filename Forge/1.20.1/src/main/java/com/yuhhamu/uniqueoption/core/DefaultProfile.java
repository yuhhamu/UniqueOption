package com.yuhhamu.uniqueoption.core;

import java.util.Map;

public final class DefaultProfile {
    public static final String LEGACY_ID = "main";

    private DefaultProfile() {
    }

    public static String resolve(Map<String, Profile> profiles) {
        for (Map.Entry<String, Profile> e : profiles.entrySet()) {
            if (e.getValue() != null && e.getValue().defaultProfile) {
                return e.getKey();
            }
        }
        return profiles.containsKey(LEGACY_ID) ? LEGACY_ID : null;
    }

    public static java.util.List<String> assign(Map<String, Profile> profiles, String id) {
        java.util.List<String> changed = new java.util.ArrayList<String>();
        for (Map.Entry<String, Profile> e : profiles.entrySet()) {
            boolean want = e.getKey().equals(id);
            if (e.getValue() != null && e.getValue().defaultProfile != want) {
                e.getValue().defaultProfile = want;
                changed.add(e.getKey());
            }
        }
        return changed;
    }
}
