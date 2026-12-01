package com.yuhhamu.uniqueoption.core;

import java.util.ArrayList;
import java.util.List;

public final class KeyEntry {
    public String id;
    public String mod;
    public String mc;
    public KeyCombo main;
    public List<KeyCombo> subs = new ArrayList<KeyCombo>();

    public KeyEntry() {
    }

    public KeyEntry(String id, String mod, KeyCombo main, List<KeyCombo> subs) {
        this.id = id;
        this.mod = mod;
        this.main = main;
        if (subs != null) {
            this.subs = subs;
        }
    }

    public List<KeyCombo> candidates() {
        List<KeyCombo> list = new ArrayList<KeyCombo>();
        list.add(main == null ? KeyCombo.UNBOUND : main);
        if (subs != null) {
            for (KeyCombo s : subs) {
                if (s != null) {
                    list.add(s);
                }
            }
        }
        return list;
    }
}
