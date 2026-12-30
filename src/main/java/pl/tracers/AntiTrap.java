package pl.tracers;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;

public class AntiTrap {
    public static boolean hidden(Entity e) {
        Config c = TracersMod.cfg;
        if (!c.atEnabled || !e.getWorld().isClient) return false;
        return c.atStands && e instanceof ArmorStandEntity
                || c.atMinecarts && e instanceof AbstractMinecartEntity
                || c.atBoats && e instanceof AbstractBoatEntity
                || c.atFrames && e instanceof AbstractDecorationEntity
                || c.atItems && e instanceof ItemEntity;
    }
}
