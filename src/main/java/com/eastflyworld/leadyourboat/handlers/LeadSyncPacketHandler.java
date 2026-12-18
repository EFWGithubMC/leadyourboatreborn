package com.eastflyworld.leadyourboat.handlers;

import java.util.UUID;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
public class LeadSyncPacketHandler implements IMessage {
    private int entityId;
    private UUID holder;

    public LeadSyncPacketHandler()
    {

    }

    public LeadSyncPacketHandler(int entityId, UUID holder)
    {
        this.entityId = entityId;
        this.holder = holder;
    }

    @Override
    public void fromBytes(ByteBuf buf)
    {
        this.entityId = buf.readInt();
        if (buf.readBoolean())
        {
            this.holder = new UUID(buf.readLong(), buf.readLong());
        }
        else
        {
            this.holder = null;
        }
    }

    @Override
    public void toBytes(ByteBuf buf)
    {
        buf.writeInt(this.entityId);
        buf.writeBoolean(this.holder != null);
        if (this.holder != null)
        {
            buf.writeLong(this.holder.getMostSignificantBits());
            buf.writeLong(this.holder.getLeastSignificantBits());
        }
    }

    public int getEntityId()
    {
        return this.entityId;
    }

    public UUID getHolder()
    {
        return this.holder;
    }
}
