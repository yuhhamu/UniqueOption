package com.yuhhamu.uniqueoption.forge;

import com.yuhhamu.uniqueoption.core.ConflictPolicy;
import com.yuhhamu.uniqueoption.core.ModSettings;
import com.yuhhamu.uniqueoption.core.Profile;
import com.yuhhamu.uniqueoption.core.ProfileCapture;
import com.yuhhamu.uniqueoption.core.ProfileDiff;
import com.yuhhamu.uniqueoption.core.ProfileIds;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 画面から呼ぶ、プロファイルの作成・更新・差分の計算。 */
public final class ProfileActions {
    private ProfileActions() {
    }

    /** options.txtを書き出してから、行を読む。メモリ上の設定と、ファイルを一致させるため。 */
    private static List<String> optionLines(Minecraft mc) throws IOException {
        mc.options.save();
        Path file = mc.gameDirectory.toPath().resolve("options.txt");
        return Files.exists(file) ? Files.readAllLines(file, StandardCharsets.UTF_8) : new ArrayList<String>();
    }

    /** 現在の設定を新しいプロファイルとして保存し、そのidを返す。 */
    public static String createFromCurrent() throws IOException {
        String id = ProfileIds.nextFree(ProfileStore.ids());
        boolean first = ProfileStore.defaultId() == null;
        save(id, null);
        if (first) {
            // 最初のプロファイルは、起動時に適用する
            ProfileStore.setDefault(id);
        }
        return id;
    }

    /** 既存のプロファイルを、現在の設定で上書きする。除外した項目と予備キーは残す。 */
    public static void updateFromCurrent(String id) throws IOException {
        save(id, ProfileStore.read(id));
    }

    /** 編集の保存。Modごとの設定も、渡されたものに置き換えてから、現在の設定で上書きする。 */
    public static void updateFromCurrent(String id, Map<String, ModSettings> mods) throws IOException {
        Profile base = ProfileStore.read(id);
        base.mods = new LinkedHashMap<String, ModSettings>(mods);
        save(id, base);
    }

    private static void save(String id, Profile base) throws IOException {
        Minecraft mc = Minecraft.getInstance();
        ProfileCapture.Result r = ProfileCapture.capture(base, id, null, optionLines(mc),
                GameKeys.installed(mc.options), GameKeys.loadedMods(), GameKeys.mcVersion());
        ProfileStore.write(id, r.profile);
    }

    /** そのプロファイルを今適用したときに変わる項目。 */
    public static List<ProfileDiff.Item> diff(String id) throws IOException {
        Minecraft mc = Minecraft.getInstance();
        Profile profile = ProfileStore.read(id);
        return ProfileDiff.compute(profile, GameKeys.mcVersion(), optionLines(mc),
                GameKeys.installed(mc.options), GameKeys.loadedMods(), new ConflictPolicy.Forge());
    }
}
