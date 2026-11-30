package com.yuhhamu.uniqueoption.forge;

import java.nio.file.Path;
import java.nio.file.Paths;

/** プロファイルを置く専用フォルダの場所。 */
public final class StorageDirs {
    public static final String PROPERTY = "uniqueoption.dir";
    private static final String FOLDER = "uniqueoption";

    private StorageDirs() {
    }

    /** システムプロパティ、環境変数、公式の.minecraftの順に決める。 */
    public static Path globalDir() {
        String override = System.getProperty(PROPERTY);
        if (override == null || override.isEmpty()) {
            override = System.getenv("UNIQUEOPTION_DIR");
        }
        if (override != null && !override.isEmpty()) {
            return Paths.get(override);
        }
        String os = System.getProperty("os.name", "").toLowerCase();
        String home = System.getProperty("user.home", ".");
        if (os.contains("win")) {
            String appData = System.getenv("APPDATA");
            Path base = appData != null ? Paths.get(appData) : Paths.get(home, "AppData", "Roaming");
            return base.resolve(".minecraft").resolve(FOLDER);
        }
        if (os.contains("mac")) {
            return Paths.get(home, "Library", "Application Support", "minecraft", FOLDER);
        }
        return Paths.get(home, ".minecraft", FOLDER);
    }
}
