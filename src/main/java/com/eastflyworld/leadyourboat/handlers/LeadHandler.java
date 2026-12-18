package com.eastflyworld.leadyourboat.handlers;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.eastflyworld.leadyourboat.LeadState;
import com.eastflyworld.leadyourboat.LeadYourBoat;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class LeadHandler {

    public static double ROPE_LENGTH = 4.0D;

    public static double BREAK_DISTANCE = 10.0D;

    public static double TOW_GAIN = 0.25D;

    public static double MAX_SPEED = 0.45D;

    public static double RESPONSE = 0.25D;

    public static double MAX_ACCEL = 0.20D;

    public static double VERTICAL_DRAG = 0.8D;

    public static float TURN_RATE = 0.15F;

    private final Set<EntityBoat> leashedBoats = new HashSet<EntityBoat>();

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event)
    {
        if (!(event.getTarget() instanceof EntityBoat))
        {
            return;
        }

        EntityBoat boat = (EntityBoat) event.getTarget();
        EntityPlayer player = event.getEntityPlayer();
        boolean client = player.world.isRemote;

        boolean leashed = client ? LeadState.get(boat.getEntityId()) != null : getLeashHolder(boat) != null;
        boolean holdingLead = event.getItemStack().getItem() == Items.LEAD;

        if (!leashed && !holdingLead)
        {
            return;
        }


        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);

        if (client)
        {
            return;
        }

        if (leashed)
        {
            detach(boat, player);
        }
        else
        {
            attach(boat, player, event.getHand());
        }
    }

    private void attach(EntityBoat boat, EntityPlayer player, EnumHand hand)
    {
        setLeashHolder(boat, player.getUniqueID());

        if (!player.isCreative())
        {
            player.getHeldItem(hand).shrink(1);
        }

        boat.world.playSound(null, boat.posX, boat.posY, boat.posZ,
                SoundEvents.ENTITY_LEASHKNOT_PLACE, SoundCategory.NEUTRAL, 1.0F, 1.0F);

        PacketHandler.INSTANCE.sendToAllTracking(
                new LeadSyncPacketHandler(boat.getEntityId(), player.getUniqueID()), boat);
    }

    private void detach(EntityBoat boat, EntityPlayer player)
    {
        releaseLeash(boat.world, boat, !player.isCreative());
    }

    private static void releaseLeash(World world, EntityBoat boat, boolean dropLead)
    {
        clearLeashHolder(boat);

        world.playSound(null, boat.posX, boat.posY, boat.posZ,
                SoundEvents.ENTITY_LEASHKNOT_BREAK, SoundCategory.NEUTRAL, 1.0F, 1.0F);

        if (dropLead)
        {
            dropLead(world, boat);
        }

        PacketHandler.INSTANCE.sendToAllTracking(
                new LeadSyncPacketHandler(boat.getEntityId(), null), boat);
    }

    private static void dropLead(World world, EntityBoat boat)
    {
        EntityItem item = new EntityItem(world, boat.posX, boat.posY + boat.height * 0.5D, boat.posZ,
                new ItemStack(Items.LEAD, 1));
        item.setDefaultPickupDelay();
        world.spawnEntity(item);
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event)
    {
        if (event.getTarget() instanceof EntityBoat
                && event.getEntityPlayer() instanceof EntityPlayerMP)
        {
            UUID holder = getLeashHolder((EntityBoat) event.getTarget());
            if (holder != null)
            {
                PacketHandler.INSTANCE.sendTo(
                        new LeadSyncPacketHandler(event.getTarget().getEntityId(), holder),
                        (EntityPlayerMP) event.getEntityPlayer());
            }
        }
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event)
    {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote)
        {
            return;
        }

        World world = event.world;

        for (Iterator<EntityBoat> it = this.leashedBoats.iterator(); it.hasNext(); )
        {
            EntityBoat boat = it.next();
            if (!boat.isDead)
            {
                continue;
            }
            it.remove();

            if (getLeashHolder(boat) != null
                    && world.getChunkProvider().getLoadedChunk(boat.chunkCoordX, boat.chunkCoordZ) != null)
            {
                releaseLeash(world, boat, true);
            }
        }

        List<EntityBoat> leashed = null;
        for (Entity entity : world.loadedEntityList)
        {
            if (entity instanceof EntityBoat && getLeashHolder((EntityBoat) entity) != null)
            {
                if (leashed == null)
                {
                    leashed = new ArrayList<EntityBoat>();
                }
                leashed.add((EntityBoat) entity);
            }
        }

        this.leashedBoats.clear();
        if (leashed == null)
        {
            return;
        }
        this.leashedBoats.addAll(leashed);

        for (EntityBoat boat : leashed)
        {
            UUID holderId = getLeashHolder(boat);
            if (holderId == null)
            {
                continue;
            }

            EntityPlayer holder = findPlayer(world, holderId);
            if (holder == null)
            {
                continue;
            }

            if (boat.getControllingPassenger() instanceof EntityPlayer)
            {
                continue;
            }

            double dx = holder.posX - boat.posX;
            double dy = holder.posY - boat.posY;
            double dz = holder.posZ - boat.posZ;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

            if (dist > BREAK_DISTANCE)
            {
                releaseLeash(world, boat, true);
                continue;
            }

            boat.motionY *= VERTICAL_DRAG;

            if (dist <= ROPE_LENGTH)
            {
                continue;
            }

            double nx = dx / dist;
            double ny = dy / dist;
            double nz = dz / dist;

            double closingSpeed = -(boat.motionX * nx + boat.motionY * ny + boat.motionZ * nz);

            double tension = dist - ROPE_LENGTH;
            double desiredClosing = Math.min(TOW_GAIN * tension, MAX_SPEED);

            double accel = MathHelper.clamp((desiredClosing - closingSpeed) * RESPONSE, 0.0D, MAX_ACCEL);

            if (accel <= 1.0E-4D)
            {
                continue;
            }

            boat.motionX += nx * accel;
            boat.motionY += ny * accel;
            boat.motionZ += nz * accel;

            if (TURN_RATE > 0.0F)
            {
                float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);
                boat.rotationYaw += MathHelper.wrapDegrees(targetYaw - boat.rotationYaw) * TURN_RATE;
            }

            boat.velocityChanged = true;
        }
    }

    private static UUID getLeashHolder(EntityBoat boat)
    {
        NBTTagCompound data = boat.getEntityData();
        if (!data.hasKey(LeadYourBoat.TAG_HOLDER, 8))
        {
            return null;
        }
        try
        {
            return UUID.fromString(data.getString(LeadYourBoat.TAG_HOLDER));
        }
        catch (IllegalArgumentException e)
        {
            return null;
        }
    }

    private static void setLeashHolder(EntityBoat boat, UUID holder)
    {
        boat.getEntityData().setString(LeadYourBoat.TAG_HOLDER, holder.toString());
    }

    private static void clearLeashHolder(EntityBoat boat)
    {
        NBTTagCompound data = boat.getEntityData();
        data.removeTag(LeadYourBoat.TAG_HOLDER);
        data.removeTag("LeashHolder");
        data.removeTag("LeashHolderMost");
        data.removeTag("LeashHolderLeast");
    }

    private static EntityPlayer findPlayer(World world, UUID id)
    {
        for (EntityPlayer player : world.playerEntities)
        {
            if (id.equals(player.getUniqueID()))
            {
                return player;
            }
        }
        return null;
    }
}
