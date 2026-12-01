package com.yuhhamu.uniqueoption.core;

public final class InstalledKey {
    public final String name;
    public final String category;
    public final KeyCombo current;

    public final String context;

    public InstalledKey(String name, String category, KeyCombo current, String context) {
        this.name = name;
        this.category = category;
        this.current = current;
        this.context = context;
    }
}
