package com.yuhhamu.uniqueoption.forge;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import com.yuhhamu.uniqueoption.core.AppliedState;
import com.yuhhamu.uniqueoption.core.Assignment;
import com.yuhhamu.uniqueoption.core.ConflictPolicy;
import com.yuhhamu.uniqueoption.core.FirstSeen;
import com.yuhhamu.uniqueoption.core.InstalledKey;
import com.yuhhamu.uniqueoption.core.KeyApplyPlanner;
import com.yuhhamu.uniqueoption.core.KeyCombo;
import com.yuhhamu.uniqueoption.core.OptionsMerger;
import com.yuhhamu.uniqueoption.core.Profile;
import com.yuhhamu.uniqueoption.core.ProfileIO;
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
import java.util.Set;

/**
 * 既定のプロファイルを適用する。
 * options.txtのキー以外の項目は、ファイルへマージしてから読み込み直す。
 * Forge 1.20.1ではModの読み込み前にOptionsが作られるため、ファイルだけを先に書き換えることはできない。
 * キーバインドは、全Modの登録が終わってから、未見のキーだけに適用する。
 */
public final class ClientApply {
    private static final Logger LOGGER = LogUtils.getLogger();

    private ClientApply() {
    }

    /** 適用の結果。 */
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

    /** 起動後の最初のtickに1回だけ呼ばれる。初回と、新しいキーが増えたときに適用する。 */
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
                // 古い形式の状態は、今あるキーをすべて見たものとして扱う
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
            apply(defaultId, seen, first);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("[UniqueOption] failed to apply the default profile", e);
        }
    }

    /** 最後に適用したプロファイルの名前。無ければnull。 */
    public static String appliedProfileId() {
        try {
            Path state = statePath();
            return Files.exists(state) ? AppliedState.read(state).appliedProfileId : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** 画面の今すぐ適用。見たかどうかにかかわらず、すべてを適用する。 */
    public static Outcome applyNow() {
        String defaultId = ProfileStore.defaultId();
        return defaultId == null ? new Outcome(false, 0, 0) : applyProfile(defaultId);
    }

    /** 指定のプロファイルを、見たかどうかにかかわらずすべて適用する。 */
    public static Outcome applyProfile(String profileId) {
        try {
            return apply(profileId, new ArrayList<String>(), true);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("[UniqueOption] failed to apply the default profile", e);
            return new Outcome(false, 0, 0);
        }
    }

    /** プロファイルの内容を、状態ファイルや記録を変えずに、ゲームへ読み込む。編集の開始に使う。 */
    static void loadIntoGame(Profile profile) throws IOException {
        Minecraft mc = Minecraft.getInstance();
        List<String> report = new ArrayList<>();
        mergeOptions(mc, profile, report);
        applyKeys(mc.options, profile, new ArrayList<String>(), report);
    }

    private static List<String> names(Options options) {
        List<String> list = new ArrayList<>();
        for (KeyMapping m : options.keyMappings) {
            list.add(m.getName());
        }
        return list;
    }

    private static Outcome apply(String profileId, java.util.Collection<String> seen, boolean mergeOptions)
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

        int optionCount = 0;
        if (mergeOptions) {
            optionCount = mergeOptions(mc, profile, report);
        }
        int keyCount = applyKeys(options, profile, seen, report);

        // 既定以外のプロファイルを適用したときは、起動時に使うプロファイルの記録を変えない
        AppliedState previous = Files.exists(statePath()) ? AppliedState.read(statePath()) : null;
        boolean isDefault = profileId.equals(ProfileStore.defaultId());
        AppliedState state = isDefault || previous == null ? new AppliedState() : previous;
        if (isDefault || previous == null) {
            state.profileId = profile.id == null ? profileId : profile.id;
        }
        state.appliedProfileId = profile.id == null ? profileId : profile.id;
        state.seenKeymappings = names(options);
        state.seenMods = new ArrayList<>(GameKeys.loadedMods());
        state.write(statePath());

        report.add("applied " + keyCount + " key(s), " + optionCount + " option(s)");
        LOGGER.info("[UniqueOption] {}", report.get(report.size() - 1));
        Path dir = StorageDirs.globalDir();
        Files.createDirectories(dir);
        Files.write(dir.resolve("last-apply.log"), report, StandardCharsets.UTF_8);
        return new Outcome(true, keyCount, optionCount);
    }

    /** options.txtを読み込み直す。言語が変わったときは、ゲーム本来の言語設定と同じ手順で読み込み直す。 */
    static void loadOptions(Minecraft mc) {
        String before = mc.options.languageCode;
        mc.options.load();
        String after = mc.options.languageCode;
        if (after != null && !after.equals(before)) {
            mc.getLanguageManager().setSelected(after);
            mc.reloadResourcePacks();
        }
    }

    private static int mergeOptions(Minecraft mc, Profile profile, List<String> report) throws IOException {
        if (profile.options == null || profile.options.values.isEmpty()) {
            return 0;
        }
        Path file = mc.gameDirectory.toPath().resolve("options.txt");
        List<String> lines = Files.exists(file) ? Files.readAllLines(file, StandardCharsets.UTF_8) : new ArrayList<>();
        OptionsMerger.Result r = OptionsMerger.merge(lines, profile.options.values, profile.options.excluded);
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

    private static int applyKeys(Options options, Profile full, java.util.Collection<String> seen, List<String> report) {
        List<InstalledKey> installed = GameKeys.installed(options);
        Set<String> loadedMods = GameKeys.loadedMods();
        Profile profile = seen.isEmpty() ? full : FirstSeen.unseenOnly(full, installed, loadedMods, seen);

        String mcVersion = GameKeys.mcVersion();
        List<Assignment> plan = KeyApplyPlanner.plan(profile, mcVersion, installed, loadedMods,
                new ConflictPolicy.Forge(), false);

        int changed = 0;
        for (Assignment a : plan) {
            LOGGER.info("[UniqueOption] {}", a);
            report.add(a.toString());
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
        return changed;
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
