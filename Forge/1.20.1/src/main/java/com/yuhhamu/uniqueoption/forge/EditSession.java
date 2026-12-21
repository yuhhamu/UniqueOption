package com.yuhhamu.uniqueoption.forge;

import com.mojang.logging.LogUtils;
import com.yuhhamu.uniqueoption.core.KeyCombo;
import com.yuhhamu.uniqueoption.core.KeyEntry;
import com.yuhhamu.uniqueoption.core.ModSettings;
import com.yuhhamu.uniqueoption.core.ProfileCapture;
import com.yuhhamu.uniqueoption.core.Profile;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class EditSession {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static String activeId;
    private static Map<String, ModSettings> mods = new LinkedHashMap<>();
    private static Map<String, List<KeyCombo>> subs = new LinkedHashMap<>();

    private EditSession() {
    }

    public static boolean active() {
        return activeId != null;
    }

    public static String profileId() {
        return activeId;
    }

    public static Map<String, ModSettings> mods() {
        return mods;
    }

    public static Map<String, List<KeyCombo>> subs() {
        return subs;
    }

    public static List<KeyCombo> subsOf(String mod, String canonicalId) {
        String key = ProfileCapture.subsKey(mod, canonicalId);
        List<KeyCombo> list = subs.get(key);
        if (list == null) {
            list = new ArrayList<>();
            subs.put(key, list);
        }
        return list;
    }

    private static Map<String, List<KeyCombo>> subsOf(Profile profile) {
        Map<String, List<KeyCombo>> map = new LinkedHashMap<>();
        String version = GameKeys.mcVersion();
        for (int pass = 0; pass < 2; pass++) {
            for (KeyEntry e : profile.keybinds) {
                if (e == null || e.id == null || e.mod == null) {
                    continue;
                }
                boolean versioned = e.mc != null;
                if (versioned != (pass == 1) || (versioned && !e.mc.equals(version))) {
                    continue;
                }
                map.put(ProfileCapture.subsKey(e.mod, e.id), new ArrayList<>(e.subs == null ? new ArrayList<KeyCombo>() : e.subs));
            }
        }
        return map;
    }

    private static Map<String, ModSettings> copyOf(Map<String, ModSettings> source) {
        Map<String, ModSettings> copy = new LinkedHashMap<>();
        if (source != null) {
            for (Map.Entry<String, ModSettings> e : source.entrySet()) {
                ModSettings from = e.getValue();
                ModSettings to = new ModSettings();
                to.enabled = from.enabled;
                to.priority = from.priority;
                to.shareAcrossVersions = from.shareAcrossVersions;
                to.keyPriorities = from.keyPriorities == null ? new LinkedHashMap<String, Integer>()
                        : new LinkedHashMap<String, Integer>(from.keyPriorities);
                if (to.priority == 0) {
                    to.keyPriorities.values().removeIf(v -> v == null || v == 0);
                }
                to.keyAliases = from.keyAliases == null ? new LinkedHashMap<String, String>()
                        : new LinkedHashMap<String, String>(from.keyAliases);
                copy.put(e.getKey(), to);
            }
        }
        return copy;
    }

    private static Path backupFile() {
        return StorageDirs.globalDir().resolve("edit-backup.txt");
    }

    private static Path optionsFile(Minecraft mc) {
        return mc.gameDirectory.toPath().resolve("options.txt");
    }

    public static void begin(String id) throws IOException {
        Minecraft mc = Minecraft.getInstance();
        Profile profile = ProfileStore.read(id);
        mc.options.save();
        List<String> lines = Files.readAllLines(optionsFile(mc), StandardCharsets.UTF_8);
        Files.createDirectories(backupFile().getParent());
        Files.write(backupFile(), lines, StandardCharsets.UTF_8);
        activeId = id;
        mods = copyOf(profile.mods);
        subs = subsOf(profile);
        try {
            ClientApply.loadIntoGame(profile);
        } catch (IOException | RuntimeException e) {
            restore();
            throw e;
        }
    }

    public static void save() throws IOException {
        String id = activeId;
        if (id == null) {
            return;
        }
        try {
            ProfileActions.updateFromCurrent(id, mods);
        } finally {
            restore();
        }
    }

    public static void cancel() throws IOException {
        restore();
    }

    public static void recoverLeftover() {
        try {
            if (activeId == null && Files.exists(backupFile())) {
                LOGGER.info("[UniqueOption] restoring the options saved before an unfinished edit");
                restore();
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.error("[UniqueOption] failed to restore the options after an unfinished edit", e);
        }
    }

    private static void restore() throws IOException {
        Minecraft mc = Minecraft.getInstance();
        Path backup = backupFile();
        if (Files.exists(backup)) {
            List<String> lines = Files.readAllLines(backup, StandardCharsets.UTF_8);
            Files.write(optionsFile(mc), lines, StandardCharsets.UTF_8);
            ClientApply.loadOptions(mc);
            KeyMapping.resetMapping();
            Files.deleteIfExists(backup);
        }
        activeId = null;
        mods = new LinkedHashMap<>();
        subs = new LinkedHashMap<>();
    }
}
