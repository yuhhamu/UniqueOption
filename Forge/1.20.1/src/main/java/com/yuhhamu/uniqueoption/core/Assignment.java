package com.yuhhamu.uniqueoption.core;

/** 競合解決の結果1件。indexは、0が本キー、1以降が予備キー、-1が未割り当て。 */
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
