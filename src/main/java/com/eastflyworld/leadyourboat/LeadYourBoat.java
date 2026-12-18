package com.eastflyworld.leadyourboat;

import com.eastflyworld.leadyourboat.handlers.LeadHandler;
import com.eastflyworld.leadyourboat.handlers.PacketHandler;
import com.eastflyworld.leadyourboat.proxy.CommonProxy;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = LeadYourBoat.MODID, name = LeadYourBoat.NAME, version = LeadYourBoat.VERSION)
public class LeadYourBoat
{
    public static final String MODID = "leadyourboat";
    public static final String NAME = "Lead Your Boat";
    public static final String VERSION = "1.0.0";

    public static final String TAG_HOLDER = "BoatLeashHolder";

    @SidedProxy(clientSide = "com.eastflyworld.leadyourboat.proxy.ClientProxy", serverSide = "com.eastflyworld.leadyourboat.proxy.CommonProxy")
    public static CommonProxy proxy;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event)
    {
        PacketHandler.register();
        proxy.preInit(event);
    }

    @EventHandler
    public void init(FMLInitializationEvent event)
    {
        MinecraftForge.EVENT_BUS.register(new LeadHandler());
    }

    @EventHandler
    public void postInit(FMLInitializationEvent event)
    {

    }
}
