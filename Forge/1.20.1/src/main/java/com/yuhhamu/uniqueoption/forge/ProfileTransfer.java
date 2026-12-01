package com.yuhhamu.uniqueoption.forge;

import com.yuhhamu.uniqueoption.core.Profile;
import com.yuhhamu.uniqueoption.core.ProfileBundle;
import com.yuhhamu.uniqueoption.core.ProfileImport;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** プロファイルの書き出しと取り込み。やり取りはクリップボードのテキストで行う。 */
public final class ProfileTransfer {
    private ProfileTransfer() {
    }

    /** 取り込みの結果。 */
    public static final class Result {
        public int imported;
        /** 読めなかった、または形が合わなかった数。 */
        public int failed;
        /** このバージョンより新しい形式で、取り込めなかった数。 */
        public int newer;
        /** 空、またはプロファイルではないテキストだった。 */
        public boolean noData;
    }

    /** すべてのプロファイルを、1つのテキストにする。 */
    public static String exportAll() throws IOException {
        List<Profile> list = new ArrayList<>();
        for (String id : ProfileStore.ids()) {
            try {
                list.add(ProfileStore.read(id));
            } catch (IOException | RuntimeException ignored) {
                // 読めないものは書き出さない
            }
        }
        if (list.isEmpty()) {
            throw new IOException("no profiles");
        }
        return ProfileBundle.toJson(list);
    }

    /** 1つのプロファイルを、テキストにする。 */
    public static String exportOne(String id) throws IOException {
        List<Profile> list = new ArrayList<>();
        list.add(ProfileStore.read(id));
        return ProfileBundle.toJson(list);
    }

    /** テキストからプロファイルを取り込む。既存のものは上書きしない。 */
    public static Result importText(String text) {
        Result r = new Result();
        if (text == null || text.trim().isEmpty()) {
            r.noData = true;
            return r;
        }
        try {
            ProfileBundle.Parsed parsed = ProfileBundle.parse(text);
            r.newer += parsed.newer;
            r.failed += parsed.skipped;
            boolean noDefault = ProfileStore.defaultId() == null;
            List<ProfileImport.Planned> planned = ProfileImport.plan(parsed.profiles, ProfileStore.ids());
            for (ProfileImport.Planned p : planned) {
                try {
                    ProfileStore.write(p.id, p.profile);
                    r.imported++;
                    if (noDefault) {
                        // 既定が無いときの最初の1つは、起動時に適用する
                        ProfileStore.setDefault(p.id);
                        noDefault = false;
                    }
                } catch (IOException e) {
                    r.failed++;
                }
            }
            if (r.imported == 0 && r.newer == 0 && r.failed == 0) {
                r.noData = true;
            }
        } catch (RuntimeException e) {
            r.noData = true;
        }
        return r;
    }
}
