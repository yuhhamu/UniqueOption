package com.yuhhamu.uniqueoption;

import com.yuhhamu.uniqueoption.forge.ClientBootstrap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(UniqueOptionMod.MOD_ID)
public class UniqueOptionMod {
    public static final String MOD_ID = "uniqueoption";

    public UniqueOptionMod() {
        // クライアント専用。サーバーに入れても、サーバーに無くても、接続を妨げない。
        ModLoadingContext.get().registerExtensionPoint(IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(() -> IExtensionPoint.DisplayTest.IGNORESERVERONLY,
                        (remote, isServer) -> true));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientBootstrap.init();
        }
    }
}
