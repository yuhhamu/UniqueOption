package com.yuhhamu.uniqueoption.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** options.txtの行へ、プロファイルの項目を項目単位でマージする。キーバインドは扱わない。 */
public final class OptionsMerger {
    /** 環境に固有で、持ち回らない項目。 */
    private static final Set<String> NEVER = new HashSet<String>(Arrays.asList(
            "version", "lastServer", "fullscreen", "fullscreenResolution", "soundDevice",
            "resourcePacks", "incompatibleResourcePacks", "overrideWidth", "overrideHeight",
            "glDebugVerbose", "onboardAccessibility", "joinedFirstServer", "tutorialStep",
            "skipMultiplayerWarning", "hideBundleTutorial"));

    private OptionsMerger() {
    }

    public static final class Result {
        public final List<String> lines;
        public final int changed;
        /** 値の形式が合わず、適用しなかった項目。「項目名 理由」の形。 */
        public final List<String> rejected;

        Result(List<String> lines, int changed, List<String> rejected) {
            this.lines = lines;
            this.changed = changed;
            this.rejected = rejected;
        }
    }

    /** 持ち回りの対象にできる項目か。キーバインドと環境固有の項目は対象外。 */
    public static boolean isManaged(String key) {
        return key != null && !key.isEmpty() && !key.startsWith("key_") && !NEVER.contains(key);
    }

    public static Result merge(List<String> lines, Map<String, String> values, Collection<String> excluded) {
        Set<String> skip = excluded == null ? new HashSet<String>() : new HashSet<String>(excluded);
        List<String> out = new ArrayList<String>();
        Set<String> done = new HashSet<String>();
        List<String> rejected = new ArrayList<String>();
        if (values != null) {
            for (Map.Entry<String, String> e : values.entrySet()) {
                String reason = OptionsCatalog.check(e.getKey(), e.getValue());
                if (reason != null && isManaged(e.getKey()) && !skip.contains(e.getKey())) {
                    rejected.add(e.getKey() + " " + reason);
                }
            }
        }
        Set<String> bad = new HashSet<String>();
        for (String r : rejected) {
            bad.add(r.substring(0, r.indexOf(' ')));
        }
        int changed = 0;
        for (String line : lines) {
            int i = line.indexOf(':');
            if (i <= 0) {
                out.add(line);
                continue;
            }
            String key = line.substring(0, i);
            String old = line.substring(i + 1);
            String want = values == null ? null : values.get(key);
            if (want != null && isManaged(key) && !skip.contains(key) && !bad.contains(key)) {
                done.add(key);
                if (!want.equals(old)) {
                    changed++;
                }
                out.add(key + ":" + want);
            } else {
                out.add(line);
            }
        }
        if (values != null) {
            for (Map.Entry<String, String> e : values.entrySet()) {
                String key = e.getKey();
                if (!done.contains(key) && isManaged(key) && !skip.contains(key) && !bad.contains(key)
                        && e.getValue() != null) {
                    out.add(key + ":" + e.getValue());
                    changed++;
                }
            }
        }
        return new Result(out, changed, rejected);
    }
}
