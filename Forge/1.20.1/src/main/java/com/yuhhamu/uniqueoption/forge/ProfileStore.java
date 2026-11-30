package com.yuhhamu.uniqueoption.forge;

import com.yuhhamu.uniqueoption.core.Profile;
import com.yuhhamu.uniqueoption.core.ProfileIO;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/** 専用フォルダのprofiles/にあるプロファイルの読み書き。 */
public final class ProfileStore {
    private ProfileStore() {
    }

    public static Path dir() {
        return StorageDirs.globalDir().resolve("profiles");
    }

    public static Path file(String id) {
        return dir().resolve(id + ".json");
    }

    public static List<String> ids() {
        List<String> list = new ArrayList<>();
        Path dir = dir();
        if (Files.isDirectory(dir)) {
            try (Stream<Path> s = Files.list(dir)) {
                s.map(p -> p.getFileName().toString())
                        .filter(n -> n.endsWith(".json"))
                        .map(n -> n.substring(0, n.length() - 5))
                        .forEach(list::add);
            } catch (IOException ignored) {
                // 読めないときは空のまま扱う
            }
        }
        Collections.sort(list);
        return list;
    }

    public static Profile read(String id) throws IOException {
        return ProfileIO.read(file(id));
    }

    public static void write(String id, Profile profile) throws IOException {
        ProfileIO.write(profile, file(id));
    }

    /** 画面に出す名前。名前が無いときはidのまま。 */
    public static String displayName(String id) {
        try {
            Profile p = read(id);
            if (p != null && p.name != null && !p.name.trim().isEmpty()) {
                return p.name;
            }
        } catch (IOException | RuntimeException ignored) {
            // 読めないときはidを出す
        }
        return id;
    }

    public static void delete(String id) throws IOException {
        Files.deleteIfExists(file(id));
    }
}
