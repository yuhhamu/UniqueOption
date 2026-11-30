package com.yuhhamu.uniqueoption.core;

import java.util.LinkedHashMap;
import java.util.Map;

/** プロファイル内のModごとの設定。 */
public final class ModSettings {
    public boolean enabled = true;
    public int priority = 0;
    /** キーごとの優先度。正規のキーIDで引く。無いキーは、Mod全体の優先度を使う。 */
    public Map<String, Integer> keyPriorities = new LinkedHashMap<String, Integer>();
    public boolean shareAcrossVersions = true;
    /** 別名のキーIDから正規のキーIDへの対応表。 */
    public Map<String, String> keyAliases = new LinkedHashMap<String, String>();

    public ModSettings() {
    }

    public int priorityOf(String canonicalKeyId) {
        Integer p = keyPriorities == null ? null : keyPriorities.get(canonicalKeyId);
        return p == null ? priority : p;
    }

    public String canonicalId(String keyId) {
        if (keyAliases == null) {
            return keyId;
        }
        String c = keyAliases.get(keyId);
        return c == null ? keyId : c;
    }
}
