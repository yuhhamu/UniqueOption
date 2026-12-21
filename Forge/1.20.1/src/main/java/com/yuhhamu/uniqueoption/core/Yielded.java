package com.yuhhamu.uniqueoption.core;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Yielded {
    public KeyCombo main;
    public KeyCombo result;

    public Yielded() {
    }

    public Yielded(KeyCombo main, KeyCombo result) {
        this.main = main;
        this.result = result;
    }

    public static Map<String, Yielded> update(Map<String, Yielded> previous, List<Assignment> plan) {
        Map<String, Yielded> map = new LinkedHashMap<String, Yielded>();
        if (previous != null) {
            map.putAll(previous);
        }
        for (Assignment a : plan) {
            if (a.index == 0) {
                map.remove(a.key.name);
            } else {
                map.put(a.key.name, new Yielded(a.main, a.result));
            }
        }
        return map;
    }

    public static KeyCombo mainOf(Map<String, Yielded> yielded, InstalledKey key) {
        Yielded y = yielded == null ? null : yielded.get(key.name);
        return y != null && y.main != null && key.current.equals(y.result) ? y.main : null;
    }
}
