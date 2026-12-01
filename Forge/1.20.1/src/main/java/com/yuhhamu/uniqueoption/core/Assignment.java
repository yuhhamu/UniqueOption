package com.yuhhamu.uniqueoption.core;

public final class Assignment {
    public final InstalledKey key;
    public final KeyCombo result;
    public final int index;

    public Assignment(InstalledKey key, KeyCombo result, int index) {
        this.key = key;
        this.result = result;
        this.index = index;
    }

    public boolean changed() {
        return !key.current.equals(result);
    }

    @Override
    public String toString() {
        return key.name + ": " + key.current + " -> " + result + " (index " + index + ")";
    }
}
