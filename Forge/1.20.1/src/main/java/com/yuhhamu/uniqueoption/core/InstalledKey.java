package com.yuhhamu.uniqueoption.core;

/** 起動中のゲームに登録されているキー1つ分の情報。アダプタがMinecraftから読み取って渡す。 */
public final class InstalledKey {
    public final String name;
    public final String category;
    public final KeyCombo current;
    /** UNIVERSAL / IN_GAME / GUI など。 */
    public final String context;

    public InstalledKey(String name, String category, KeyCombo current, String context) {
        this.name = name;
        this.category = category;
        this.current = current;
        this.context = context;
    }
}
