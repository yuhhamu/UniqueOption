package com.yuhhamu.uniqueoption.forge;

import com.yuhhamu.uniqueoption.core.ConflictPolicy;
import com.yuhhamu.uniqueoption.core.KeyCombo;
import com.yuhhamu.uniqueoption.core.ModSettings;
import com.yuhhamu.uniqueoption.core.Profile;
import com.yuhhamu.uniqueoption.core.ProfileCapture;
import com.yuhhamu.uniqueoption.core.ProfileDiff;
import com.yuhhamu.uniqueoption.core.ProfileIds;
import com.yuhhamu.uniqueoption.core.Yielded;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ProfileActions {
    private ProfileActions() {
    }

    private static List<String> optionLines(Minecraft mc) throws IOException {
        mc.options.save();
        Path file = mc.gameDirectory.toPath().resolve("options.txt");
        return Files.exists(file) ? Files.readAllLines(file, StandardCharsets.UTF_8) : new ArrayList<String>();
    }

    public static String createFromCurrent() throws IOException {
        String id = ProfileIds.nextFree(ProfileStore.ids());
        boolean first = ProfileStore.defaultId() == null;
        save(id, null);
        if (first) {
            ProfileStore.setDefault(id);
            ClientApply.markCurrentAsApplied(id);
        }
        return id;
    }

    public static void updateFromCurrent(String id) throws IOException {
        save(id, ProfileStore.read(id));
    }

    public static void updateFromCurrent(String id, Map<String, ModSettings> mods) throws IOException {
        Profile base = ProfileStore.read(id);
        base.mods = new LinkedHashMap<String, ModSettings>(mods);
        save(id, base, EditSession.subs(), null);
    }

    private static void save(String id, Profile base) throws IOException {
        save(id, base, null, ClientApply.yielded());
    }

    private static void save(String id, Profile base, Map<String, List<KeyCombo>> subs,
                             Map<String, Yielded> yielded) throws IOException {
        Minecraft mc = Minecraft.getInstance();
        ProfileCapture.Result r = ProfileCapture.capture(base, id, null, optionLines(mc),
                GameKeys.installed(mc.options), GameKeys.loadedMods(), GameKeys.mcVersion(), subs, yielded);
        ProfileStore.write(id, r.profile);
    }

    public static List<ProfileDiff.Item> diff(String id) throws IOException {
        Minecraft mc = Minecraft.getInstance();
        Profile profile = ProfileStore.read(id);
        return ProfileDiff.compute(profile, GameKeys.mcVersion(), optionLines(mc),
                GameKeys.installed(mc.options), GameKeys.loadedMods(), new ConflictPolicy.Forge());
    }
}
