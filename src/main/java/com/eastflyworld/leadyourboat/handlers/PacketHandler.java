package com.eastflyworld.leadyourboat.handlers;

import com.eastflyworld.leadyourboat.LeadYourBoat;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public class PacketHandler {
    public static final SimpleNetworkWrapper INSTANCE =
            NetworkRegistry.INSTANCE.newSimpleChannel(LeadYourBoat.MODID);

    public static void register()
    {
        INSTANCE.registerMessage(LeadSyncHandler.class, LeadSyncPacketHandler.class, 0, Side.CLIENT);
    }
}
