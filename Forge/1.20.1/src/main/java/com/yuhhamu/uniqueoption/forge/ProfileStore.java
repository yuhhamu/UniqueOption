package com.yuhhamu.uniqueoption.forge;

import com.yuhhamu.uniqueoption.core.DefaultProfile;
import com.yuhhamu.uniqueoption.core.Profile;
import com.yuhhamu.uniqueoption.core.ProfileIO;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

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

    public static String displayName(String id) {
        try {
            Profile p = read(id);
            if (p != null && p.name != null && !p.name.trim().isEmpty()) {
                return p.name;
            }
        } catch (IOException | RuntimeException ignored) {
        }
        return id;
    }

    public static void delete(String id) throws IOException {
        Files.deleteIfExists(file(id));
    }

    private static Map<String, Profile> readAll() {
        Map<String, Profile> all = new LinkedHashMap<>();
        for (String id : ids()) {
            try {
                all.put(id, read(id));
            } catch (IOException | RuntimeException ignored) {
            }
        }
        return all;
    }

    public static String defaultId() {
        return DefaultProfile.resolve(readAll());
    }

    public static void setDefault(String id) throws IOException {
        Map<String, Profile> all = readAll();
        for (String changed : DefaultProfile.assign(all, id)) {
            write(changed, all.get(changed));
        }
    }

    public static void migrateLegacyDefault() {
        try {
            Map<String, Profile> all = readAll();
            boolean flagged = false;
            for (Profile p : all.values()) {
                flagged |= p.defaultProfile;
            }
            if (!flagged && all.containsKey(DefaultProfile.LEGACY_ID)) {
                setDefault(DefaultProfile.LEGACY_ID);
            }
        } catch (IOException | RuntimeException ignored) {
        }
    }
}
