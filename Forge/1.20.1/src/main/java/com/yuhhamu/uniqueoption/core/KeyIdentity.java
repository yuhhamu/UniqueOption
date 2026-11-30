package com.yuhhamu.uniqueoption.core;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** キー名とカテゴリから、そのキーを登録したModを判定する。 */
public final class KeyIdentity {
    public static final String VANILLA = "minecraft";
    public static final String UNKNOWN_MOD = "unknown";

    private static final String CATEGORY_PREFIX = "key.categories.";
    private static final Set<String> VANILLA_CATEGORIES = new HashSet<String>(Arrays.asList(
            "movement", "gameplay", "inventory", "creative", "multiplayer", "ui", "misc"));

    private KeyIdentity() {
    }

    /**
     * 判定の順序。1) キー名が key.&lt;modid&gt;.… でmodidが導入済みならそのMod。
     * 2) カテゴリがバニラならminecraft。3) カテゴリ名にmodidが含まれていればそのMod。4) 不明。
     */
    public static String modOf(String keyName, String category, Set<String> loadedMods) {
        String[] parts = keyName == null ? new String[0] : keyName.split("\\.");
        if (parts.length >= 3 && "key".equals(parts[0]) && loadedMods.contains(parts[1])
                && !VANILLA.equals(parts[1])) {
            return parts[1];
        }
        if (category != null && category.startsWith(CATEGORY_PREFIX)) {
            String suffix = category.substring(CATEGORY_PREFIX.length());
            if (VANILLA_CATEGORIES.contains(suffix)) {
                return VANILLA;
            }
            if (loadedMods.contains(suffix)) {
                return suffix;
            }
        }
        if (category != null) {
            for (String part : category.split("\\.")) {
                if (loadedMods.contains(part) && !VANILLA.equals(part)) {
                    return part;
                }
            }
        }
        return UNKNOWN_MOD;
    }
}
