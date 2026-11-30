package com.yuhhamu.uniqueoption.forge;

import com.yuhhamu.uniqueoption.forge.gui.ControllingCompat;
import com.yuhhamu.uniqueoption.forge.gui.OptionsButton;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/**
 * クライアントの起動後、最初のtickで1回だけキーを適用する。
 * このときには、すべてのModがキーを登録し終え、options.txtも読み込み済みになっている。
 */
public final class ClientBootstrap {
    private static boolean done;

    private ClientBootstrap() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(ClientBootstrap::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(OptionsButton::onScreenInit);
        MinecraftForge.EVENT_BUS.addListener(OptionsButton::onScreenRender);
        ControllingCompat.init();
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (done || event.phase != TickEvent.Phase.END) {
            return;
        }
        done = true;
        EditSession.recoverLeftover();
        ClientApply.run();
    }
}
