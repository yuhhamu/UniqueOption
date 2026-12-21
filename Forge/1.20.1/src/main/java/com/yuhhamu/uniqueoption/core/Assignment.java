package com.yuhhamu.uniqueoption.core;

public final class Assignment {
    public final InstalledKey key;
    public final KeyCombo result;
    public final int index;
    public final KeyCombo main;

    public Assignment(InstalledKey key, KeyCombo result, int index, KeyCombo main) {
        this.key = key;
        this.result = result;
        this.index = index;
        this.main = main;
    }

    public boolean changed() {
        return !key.current.equals(result);
    }

    @Override
    public String toString() {
        return key.name + ": " + key.current + " -> " + result + " (index " + index + ")";
    }
}
