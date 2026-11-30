package com.yuhhamu.uniqueoption.core;

import java.util.Collection;

/** プロファイルのid(ファイル名)の決め方。 */
public final class ProfileIds {
    private ProfileIds() {
    }

    public static boolean isValid(String id) {
        return id != null && id.matches("[a-z0-9][a-z0-9_-]{0,31}");
    }

    /** profile-1, profile-2 ... のうち、まだ使われていない最初のid。 */
    public static String nextFree(Collection<String> existing) {
        int n = 1;
        while (existing.contains("profile-" + n)) {
            n++;
        }
        return "profile-" + n;
    }
}
