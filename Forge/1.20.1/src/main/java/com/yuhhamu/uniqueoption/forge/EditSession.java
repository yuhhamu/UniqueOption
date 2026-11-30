package com.yuhhamu.uniqueoption.forge;

import com.mojang.logging.LogUtils;
import com.yuhhamu.uniqueoption.core.ModSettings;
import com.yuhhamu.uniqueoption.core.Profile;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * プロファイルの編集。プロファイルの内容をゲームに一時的に読み込み、ゲーム本来の設定画面で変更してもらい、
 * 保存でその結果をプロファイルへ書き戻す。終わると、編集前の設定へ戻す。
 * 編集前のoptions.txtはバックアップを取り、途中でゲームが終わっても、次の起動で戻す。
 */
public final class EditSession {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static String activeId;
    private static Map<String, ModSettings> mods = new LinkedHashMap<>();

    private EditSession() {
    }

    public static boolean active() {
        return activeId != null;
    }

    public static String profileId() {
        return activeId;
    }

    /** 編集中のModごとの設定。保存で、プロファイルへ書く。破棄すれば捨てる。 */
    public static Map<String, ModSettings> mods() {
        return mods;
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

    /** 編集を始める。いまの設定を控え、プロファイルをゲームへ読み込む。 */
    public static void begin(String id) throws IOException {
        Minecraft mc = Minecraft.getInstance();
        Profile profile = ProfileStore.read(id);
        mc.options.save();
        List<String> lines = Files.readAllLines(optionsFile(mc), StandardCharsets.UTF_8);
        Files.createDirectories(backupFile().getParent());
        Files.write(backupFile(), lines, StandardCharsets.UTF_8);
        activeId = id;
        mods = copyOf(profile.mods);
        try {
            ClientApply.loadIntoGame(profile);
        } catch (IOException | RuntimeException e) {
            restore();
            throw e;
        }
    }

    /** ゲームの現在の設定を、編集中のプロファイルへ書き戻し、編集前の設定へ戻す。 */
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

    /** 書き戻さずに、編集前の設定へ戻す。 */
    public static void cancel() throws IOException {
        restore();
    }

    /** 前回の編集の途中でゲームが終わっていたら、編集前の設定へ戻す。 */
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
    }
}
