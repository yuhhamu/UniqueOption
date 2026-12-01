package com.yuhhamu.uniqueoption.forge;

import com.yuhhamu.uniqueoption.forge.gui.ControllingCompat;
import com.yuhhamu.uniqueoption.forge.gui.OptionsButton;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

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
