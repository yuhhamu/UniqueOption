package com.yuhhamu.uniqueoption.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * 版に依存しないキーの正規形。キー名(1.13以降の文字列名)と修飾キーの集合。
 * Minecraftに依存しない。Gsonで読み書きするため、フィールドは非finalにしている。
 */
public final class KeyCombo {
    public static final String UNKNOWN = "key.keyboard.unknown";
    public static final KeyCombo UNBOUND = new KeyCombo(UNKNOWN, Collections.<String>emptyList());

    private String key;
    private List<String> mods;

    public KeyCombo() {
        this(UNKNOWN, Collections.<String>emptyList());
    }

    public KeyCombo(String key, Collection<String> mods) {
        this.key = key;
        this.mods = normalize(mods);
    }

    public static KeyCombo of(String key, String... mods) {
        List<String> list = new ArrayList<String>();
        for (String m : mods) {
            list.add(m);
        }
        return new KeyCombo(key, list);
    }

    private static List<String> normalize(Collection<String> in) {
        TreeSet<String> set = new TreeSet<String>();
        if (in != null) {
            for (String m : in) {
                if (m != null && !m.isEmpty() && !"NONE".equalsIgnoreCase(m)) {
                    set.add(m.toUpperCase(Locale.ROOT));
                }
            }
        }
        return Collections.unmodifiableList(new ArrayList<String>(set));
    }

    public String key() {
        return key == null ? UNKNOWN : key;
    }

    /** 大文字・名前順に正規化した修飾キー。 */
    public List<String> mods() {
        return normalize(mods);
    }

    public boolean isUnbound() {
        return UNKNOWN.equals(key());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof KeyCombo)) {
            return false;
        }
        KeyCombo other = (KeyCombo) o;
        return key().equals(other.key()) && mods().equals(other.mods());
    }

    @Override
    public int hashCode() {
        return 31 * key().hashCode() + mods().hashCode();
    }

    @Override
    public String toString() {
        if (mods().isEmpty()) {
            return key();
        }
        StringBuilder sb = new StringBuilder();
        for (String m : mods()) {
            sb.append(m).append('+');
        }
        return sb.append(key()).toString();
    }
}
