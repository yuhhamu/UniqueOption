package com.yuhhamu.uniqueoption.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 取り込むプロファイルのidの決め方。既存のプロファイルは、上書きしない。 */
public final class ProfileImport {
    private ProfileImport() {
    }

    public static final class Planned {
        public final String id;
        public final Profile profile;

        Planned(String id, Profile profile) {
            this.id = id;
            this.profile = profile;
        }
    }

    /**
     * 元のidが使えて空いていればそれ、そうでなければ profile-N の空き。名前は、元の名前(無ければ元のid)を残す。
     * 起動時に適用するフラグは、取り込むときは必ず下ろす。
     */
    public static List<Planned> plan(List<Profile> incoming, Collection<String> existingIds) {
        Set<String> used = new LinkedHashSet<String>(existingIds);
        List<Planned> result = new ArrayList<Planned>();
        for (Profile p : incoming) {
            String original = p.id;
            String id;
            if (ProfileIds.isValid(original) && !used.contains(original)) {
                id = original;
            } else {
                id = ProfileIds.nextFree(used);
            }
            used.add(id);
            if (p.name == null || p.name.trim().isEmpty()) {
                p.name = original != null && !original.trim().isEmpty() ? original : id;
            }
            p.id = id;
            p.defaultProfile = false;
            result.add(new Planned(id, p));
        }
        return result;
    }
}
