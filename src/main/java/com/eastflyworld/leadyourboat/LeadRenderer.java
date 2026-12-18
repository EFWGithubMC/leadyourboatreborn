package com.eastflyworld.leadyourboat;

import java.util.UUID;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class LeadRenderer {
    private static final int SEGMENTS = 24;

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event)
    {
        if (LeadState.isEmpty())
        {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer view = mc.player;
        World world = mc.world;
        if (view == null || world == null)
        {
            return;
        }

        float pt = event.getPartialTicks();
        double camX = interp(view.lastTickPosX, view.posX, pt);
        double camY = interp(view.lastTickPosY, view.posY, pt);
        double camZ = interp(view.lastTickPosZ, view.posZ, pt);

        GlStateManager.pushMatrix();
        GlStateManager.translate(-camX, -camY, -camZ);

        for (Entity entity : world.loadedEntityList)
        {
            if (!(entity instanceof EntityBoat))
            {
                continue;
            }
            UUID holderId = LeadState.get(entity.getEntityId());
            if (holderId == null)
            {
                continue;
            }
            EntityPlayer holder = findPlayer(world, holderId);
            if (holder == null)
            {
                continue;
            }

            float yawRad = (float) (interp(entity.prevRotationYaw, entity.rotationYaw, pt) * Math.PI / 180.0D);
            double bx = interp(entity.prevPosX, entity.posX, pt) - Math.sin(yawRad) * 0.6D;
            double by = interp(entity.prevPosY, entity.posY, pt) + 0.45D;
            double bz = interp(entity.prevPosZ, entity.posZ, pt) + Math.cos(yawRad) * 0.6D;

            double holderYaw = interp(holder.prevRotationYaw, holder.rotationYaw, pt) * Math.PI / 180.0D;
            double holderPitch = interp(holder.prevRotationPitch, holder.rotationPitch, pt) * Math.PI / 180.0D;
            double cosYaw = Math.cos(holderYaw);
            double sinYaw = Math.sin(holderYaw);
            double cosPitch = Math.cos(holderPitch);

            double hx = interp(holder.prevPosX, holder.posX, pt) - cosYaw * 0.7D - sinYaw * 0.5D * cosPitch;
            double hy = interp(holder.prevPosY, holder.posY, pt) + holder.getEyeHeight() * 0.7D
                    - Math.sin(holderPitch) * 0.5D - 0.25D;
            double hz = interp(holder.prevPosZ, holder.posZ, pt) - sinYaw * 0.7D + cosYaw * 0.5D * cosPitch;

            drawRope(bx, by, bz, hx, hy, hz);
        }

        GlStateManager.popMatrix();
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event)
    {
        if (event.getWorld().isRemote)
        {
            LeadState.clear();
        }
    }

    private static void drawRope(double x0, double y0, double z0, double x1, double y1, double z1)
    {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double dz = z1 - z0;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        double sag = Math.min(1.5D, 0.06D * horizontal);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();

        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();

        for (int pass = 0; pass < 2; pass++)
        {
            buffer.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i <= SEGMENTS; i++)
            {
                float t = i / (float) SEGMENTS;
                float shade = (i % 2 == 0) ? 0.7F : 1.0F;

                double px = x0 + dx * t;
                double py = y0 + dy * t - sag * 4.0D * t * (1.0D - t);
                double pz = z0 + dz * t;

                float r = 0.5F * shade;
                float g = 0.4F * shade;
                float b = 0.3F * shade;

                if (pass == 0)
                {
                    buffer.pos(px, py, pz).color(r, g, b, 1.0F).endVertex();
                    buffer.pos(px + 0.025D, py + 0.025D, pz).color(r, g, b, 1.0F).endVertex();
                }
                else
                {
                    buffer.pos(px, py + 0.025D, pz).color(r, g, b, 1.0F).endVertex();
                    buffer.pos(px + 0.025D, py, pz + 0.025D).color(r, g, b, 1.0F).endVertex();
                }
            }
            tessellator.draw();
        }

        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
    }

    private static EntityPlayer findPlayer(World world, UUID id)
    {
        for (Entity entity : world.loadedEntityList)
        {
            if (entity instanceof EntityPlayer && id.equals(entity.getUniqueID()))
            {
                return (EntityPlayer) entity;
            }
        }
        return null;
    }

    private static double interp(double from, double to, float partialTicks)
    {
        return from + (to - from) * partialTicks;
    }
}
