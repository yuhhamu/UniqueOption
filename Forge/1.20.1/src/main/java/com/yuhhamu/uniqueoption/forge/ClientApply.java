package com.yuhhamu.uniqueoption.forge;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import com.yuhhamu.uniqueoption.core.AppliedState;
import com.yuhhamu.uniqueoption.core.Assignment;
import com.yuhhamu.uniqueoption.core.ConflictPolicy;
import com.yuhhamu.uniqueoption.core.DiffSkip;
import com.yuhhamu.uniqueoption.core.FirstSeen;
import com.yuhhamu.uniqueoption.core.InstalledKey;
import com.yuhhamu.uniqueoption.core.KeyApplyPlanner;
import com.yuhhamu.uniqueoption.core.KeyCombo;
import com.yuhhamu.uniqueoption.core.OptionsMerger;
import com.yuhhamu.uniqueoption.core.Profile;
import com.yuhhamu.uniqueoption.core.ProfileIO;
import com.yuhhamu.uniqueoption.core.Yielded;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ClientApply {
    private static final Logger LOGGER = LogUtils.getLogger();

    private ClientApply() {
    }

    public static final class Outcome {
        public final boolean profileFound;
        public final int keys;
        public final int options;

        Outcome(boolean profileFound, int keys, int options) {
            this.profileFound = profileFound;
            this.keys = keys;
            this.options = options;
        }
    }

    private static Path statePath() {
        return FMLPaths.GAMEDIR.get().resolve("config").resolve("uniqueoption").resolve("state.json");
    }

    static void run() {
        try {
            Path state = statePath();
            AppliedState st = Files.exists(state) ? AppliedState.read(state) : null;
            Options options = Minecraft.getInstance().options;
            java.util.Collection<String> seen;
            boolean first = st == null;
            if (st == null) {
                seen = new ArrayList<String>();
            } else if (st.seenKeymappings == null) {
                seen = names(options);
            } else {
                seen = st.seenKeymappings;
            }
            ProfileStore.migrateLegacyDefault();
            String defaultId = ProfileStore.defaultId();
            if (defaultId == null) {
                LOGGER.info("[UniqueOption] no default profile, nothing to apply");
                return;
            }
            apply(defaultId, seen, first, new ArrayList<String>());
        } catch (IOException | RuntimeException e) {
            LOGGER.error("[UniqueOption] failed to apply the default profile", e);
        }
    }

    public static String appliedProfileId() {
        try {
            Path state = statePath();
            return Files.exists(state) ? AppliedState.read(state).appliedProfileId : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    public static Outcome applyProfile(String profileId, DiffSkip skip) {
        try {
            return apply(profileId, skip.keys, true, skip.options);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("[UniqueOption] failed to apply the default profile", e);
            return new Outcome(false, 0, 0);
        }
    }

    static Map<String, Yielded> yielded() throws IOException {
        return Files.exists(statePath()) ? AppliedState.read(statePath()).yielded : null;
    }

    static void markCurrentAsApplied(String profileId) throws IOException {
        AppliedState state = new AppliedState();
        state.profileId = profileId;
        state.appliedProfileId = profileId;
        state.yielded = yielded();
        remember(state);
    }

    private static void remember(AppliedState state) throws IOException {
        state.seenKeymappings = names(Minecraft.getInstance().options);
        state.seenMods = new ArrayList<>(GameKeys.loadedMods());
        state.write(statePath());
    }

    private static void backUpOptions(Minecraft mc) throws IOException {
        Path file = mc.gameDirectory.toPath().resolve("options.txt");
        Path backup = statePath().resolveSibling("options-before-first-apply.txt");
        if (Files.exists(file) && !Files.exists(backup)) {
            Files.createDirectories(backup.getParent());
            Files.copy(file, backup);
        }
    }

    static void loadIntoGame(Profile profile) throws IOException {
        Minecraft mc = Minecraft.getInstance();
        List<String> report = new ArrayList<>();
        mergeOptions(mc, profile, report, new ArrayList<String>());
        applyKeys(mc.options, profile, new ArrayList<String>(), report, new ConflictPolicy.AsWritten());
    }

    private static List<String> names(Options options) {
        List<String> list = new ArrayList<>();
        for (KeyMapping m : options.keyMappings) {
            list.add(m.getName());
        }
        return list;
    }

    private static Outcome apply(String profileId, java.util.Collection<String> seen, boolean mergeOptions,
                                 java.util.Collection<String> skippedOptions)
            throws IOException {
        Path profileFile = ProfileStore.file(profileId);
        if (!Files.exists(profileFile)) {
            LOGGER.info("[UniqueOption] no default profile at {}, nothing to apply", profileFile);
            return new Outcome(false, 0, 0);
        }
        Profile profile = ProfileIO.read(profileFile);
        Minecraft mc = Minecraft.getInstance();
        Options options = mc.options;
        List<String> report = new ArrayList<>();

        AppliedState previous = Files.exists(statePath()) ? AppliedState.read(statePath()) : null;
        if (previous == null) {
            backUpOptions(mc);
        }
        int optionCount = 0;
        if (mergeOptions) {
            optionCount = mergeOptions(mc, profile, report, skippedOptions);
        }
        KeyResult keys = applyKeys(options, profile, seen, report, new ConflictPolicy.Forge());
        int keyCount = keys.changed;

        boolean isDefault = profileId.equals(ProfileStore.defaultId());
        AppliedState state = isDefault || previous == null ? new AppliedState() : previous;
        if (isDefault || previous == null) {
            state.profileId = profile.id == null ? profileId : profile.id;
        }
        state.appliedProfileId = profile.id == null ? profileId : profile.id;
        state.yielded = Yielded.update(previous == null ? null : previous.yielded, keys.plan);
        remember(state);

        report.add("applied " + keyCount + " key(s), " + optionCount + " option(s)");
        LOGGER.info("[UniqueOption] {}", report.get(report.size() - 1));
        Path dir = StorageDirs.globalDir();
        Files.createDirectories(dir);
        Files.write(dir.resolve("last-apply.log"), report, StandardCharsets.UTF_8);
        return new Outcome(true, keyCount, optionCount);
    }

    static void loadOptions(Minecraft mc) {
        String before = mc.options.languageCode;
        mc.options.load();
        String after = mc.options.languageCode;
        if (after != null && !after.equals(before)) {
            mc.getLanguageManager().setSelected(after);
            mc.reloadResourcePacks();
        }
    }

    private static int mergeOptions(Minecraft mc, Profile profile, List<String> report,
                                    java.util.Collection<String> skipped) throws IOException {
        if (profile.options == null || profile.options.values.isEmpty()) {
            return 0;
        }
        Path file = mc.gameDirectory.toPath().resolve("options.txt");
        List<String> lines = Files.exists(file) ? Files.readAllLines(file, StandardCharsets.UTF_8) : new ArrayList<>();
        List<String> excluded = new ArrayList<>(profile.options.excluded);
        excluded.addAll(skipped);
        OptionsMerger.Result r = OptionsMerger.merge(lines, profile.options.values, excluded);
        for (String bad : r.rejected) {
            LOGGER.warn("[UniqueOption] skipped option with a malformed value: {}", bad);
            report.add("skipped option: " + bad);
        }
        if (r.changed > 0) {
            Files.write(file, r.lines, StandardCharsets.UTF_8);
            loadOptions(mc);
            report.add("options: " + r.changed + " changed");
        }
        return r.changed;
    }

    private record KeyResult(int changed, List<Assignment> plan) {
    }

    private static KeyResult applyKeys(Options options, Profile full, java.util.Collection<String> seen,
                                       List<String> report, ConflictPolicy policy) {
        List<InstalledKey> installed = GameKeys.installed(options);
        Set<String> loadedMods = GameKeys.loadedMods();
        Profile profile = seen.isEmpty() ? full : FirstSeen.unseenOnly(full, installed, loadedMods, seen);

        String mcVersion = GameKeys.mcVersion();
        List<Assignment> plan = KeyApplyPlanner.plan(profile, mcVersion, installed, loadedMods,
                policy, false);

        int changed = 0;
        for (Assignment a : plan) {
            LOGGER.info("[UniqueOption] {} [{}]", a, a.key.context);
            report.add(a + " [" + a.key.context + "]");
            if (!a.changed()) {
                continue;
            }
            for (KeyMapping m : options.keyMappings) {
                if (m.getName().equals(a.key.name)) {
                    set(m, a.result);
                    changed++;
                    break;
                }
            }
        }
        if (changed > 0) {
            KeyMapping.resetMapping();
            options.save();
        }
        return new KeyResult(changed, plan);
    }

    private static void set(KeyMapping m, KeyCombo combo) {
        InputConstants.Key key;
        try {
            key = InputConstants.getKey(combo.key());
        } catch (IllegalArgumentException e) {
            LOGGER.warn("[UniqueOption] unknown key name {}", combo.key());
            return;
        }
        KeyModifier modifier = KeyModifier.NONE;
        for (String name : combo.mods()) {
            if ("CONTROL".equals(name)) {
                modifier = KeyModifier.CONTROL;
            } else if ("SHIFT".equals(name)) {
                modifier = KeyModifier.SHIFT;
            } else if ("ALT".equals(name)) {
                modifier = KeyModifier.ALT;
            }
        }
        m.setKeyModifierAndCode(modifier, key);
    }
}
