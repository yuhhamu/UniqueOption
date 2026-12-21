package com.yuhhamu.uniqueoption.core;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class DiffSkip {
    public final Set<String> keys = new LinkedHashSet<String>();
    public final Set<String> options = new LinkedHashSet<String>();

    public boolean has(boolean key, String name) {
        return (key ? keys : options).contains(name);
    }

    public void toggle(boolean key, String name) {
        Set<String> set = key ? keys : options;
        if (!set.remove(name)) {
            set.add(name);
        }
    }

    public List<String> linesToSave(List<String> optionLines) {
        List<String> out = new ArrayList<String>();
        for (String line : optionLines) {
            int i = line.indexOf(':');
            if (i <= 0 || !options.contains(line.substring(0, i))) {
                out.add(line);
            }
        }
        return out;
    }

    public List<InstalledKey> keysToSave(List<InstalledKey> installed) {
        List<InstalledKey> out = new ArrayList<InstalledKey>();
        for (InstalledKey k : installed) {
            if (!keys.contains(k.name)) {
                out.add(k);
            }
        }
        return out;
    }
}
