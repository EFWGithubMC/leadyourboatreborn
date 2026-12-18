package com.eastflyworld.leadyourboat.handlers;

import com.eastflyworld.leadyourboat.LeadState;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class LeadSyncHandler implements IMessageHandler<LeadSyncPacketHandler, IMessage> {
    @Override
    public IMessage onMessage(final LeadSyncPacketHandler message, MessageContext ctx)
    {
        Minecraft.getMinecraft().addScheduledTask(new Runnable()
        {
            @Override
            public void run()
            {
                LeadState.set(message.getEntityId(), message.getHolder());
            }
        });
        return null;
    }
}
