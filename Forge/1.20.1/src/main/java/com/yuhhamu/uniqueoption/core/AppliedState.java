package com.yuhhamu.uniqueoption.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** インスタンスごとの適用状態。 */
public final class AppliedState {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public int schema = 1;
    public String profileId;
    /** 最後に適用したプロファイル。画面で、適用中として示す。 */
    public String appliedProfileId;
    public String firstLaunch = "applied";
    /** 見たことがあるキー。nullは、この項目が無い古い形式。 */
    public List<String> seenKeymappings;
    public List<String> seenMods;

    public AppliedState() {
    }

    public static AppliedState read(Path file) throws IOException {
        AppliedState s = GSON.fromJson(new String(Files.readAllBytes(file), StandardCharsets.UTF_8), AppliedState.class);
        return s == null ? new AppliedState() : s;
    }

    public void write(Path file) throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        Files.write(file, GSON.toJson(this).getBytes(StandardCharsets.UTF_8));
    }

    public static List<String> copyOf(java.util.Collection<String> c) {
        return new ArrayList<String>(c);
    }
}
