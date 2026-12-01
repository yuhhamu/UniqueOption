package com.yuhhamu.uniqueoption.core;

import java.util.Collection;

public final class ProfileIds {
    private ProfileIds() {
    }

    public static boolean isValid(String id) {
        return id != null && id.matches("[a-z0-9][a-z0-9_-]{0,31}");
    }

    public static String nextFree(Collection<String> existing) {
        int n = 1;
        while (existing.contains("profile-" + n)) {
            n++;
        }
        return "profile-" + n;
    }
}
