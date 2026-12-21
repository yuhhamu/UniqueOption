package com.yuhhamu.uniqueoption.core;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ModSettings {
    public boolean enabled = true;
    public int priority = 0;

    public Map<String, Integer> keyPriorities = new LinkedHashMap<String, Integer>();
    public boolean shareAcrossVersions = true;

    public Map<String, String> keyAliases = new LinkedHashMap<String, String>();

    public ModSettings() {
    }

    public int priorityOf(String canonicalKeyId) {
        Integer p = keyPriorities == null ? null : keyPriorities.get(canonicalKeyId);
        return p == null ? priority : p;
    }

    public void changeKeyPriority(String canonicalKeyId, int delta) {
        int value = priorityOf(canonicalKeyId) + delta;
        if (value == priority) {
            keyPriorities.remove(canonicalKeyId);
        } else {
            keyPriorities.put(canonicalKeyId, value);
        }
    }

    public String canonicalId(String keyId) {
        if (keyAliases == null) {
            return keyId;
        }
        String c = keyAliases.get(keyId);
        return c == null ? keyId : c;
    }
}
