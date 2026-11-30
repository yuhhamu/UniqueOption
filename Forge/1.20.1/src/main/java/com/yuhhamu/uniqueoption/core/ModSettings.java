package com.yuhhamu.uniqueoption.core;

import java.util.LinkedHashMap;
import java.util.Map;

/** プロファイル内のModごとの設定。 */
public final class ModSettings {
    public boolean enabled = true;
    public int priority = 0;
    public boolean shareAcrossVersions = true;
    /** 別名のキーIDから正規のキーIDへの対応表。 */
    public Map<String, String> keyAliases = new LinkedHashMap<String, String>();

    public ModSettings() {
    }

    public String canonicalId(String keyId) {
        if (keyAliases == null) {
            return keyId;
        }
        String c = keyAliases.get(keyId);
        return c == null ? keyId : c;
    }
}
