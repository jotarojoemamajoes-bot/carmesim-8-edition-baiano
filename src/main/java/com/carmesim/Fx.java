package com.carmesim;

import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Efeitos 3D dos ataques: modelos temporários (item display). */
@Mod.EventBusSubscriber(modid = Carmesim.ID)
public final class Fx {
    public static final int CORTE = 1, ESPINHO = 2, ONDA = 3, RAIO = 4;
    private static final String TAG = "carmesim_fx";
    private static final Map<Entity, Integer> ACTIVE = new HashMap<>();

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float v : values) list.add(FloatTag.valueOf(v));
        return list;
    }

    /** color: 0 ukaku, 1 koukaku, 2 rinkaku, 3 bikaku, 4 CCG. */
    public static void spawn(ServerLevel level, Vec3 at, Vec3 look, int shape, int color, float sx, float sy, float sz, int ticks) {
        model(level, at, look, color * 10 + shape, sx, sy, sz, ticks);
    }

    public static void model(ServerLevel level, Vec3 at, Vec3 look, int model, float sx, float sy, float sz, int ticks) {
        Display.ItemDisplay d = EntityType.ITEM_DISPLAY.create(level);
        if (d == null) return;
        d.setPos(at.x, at.y, at.z);
        d.setYRot((float) Math.toDegrees(Math.atan2(-look.x, look.z)));
        d.setXRot((float) Math.toDegrees(-Math.asin(Math.max(-1, Math.min(1, look.y)))));
        d.addTag(TAG);
        CompoundTag tag = d.saveWithoutId(new CompoundTag());
        ItemStack stack = new ItemStack(Carmesim.FX.get());
        stack.getOrCreateTag().putInt("CustomModelData", model);
        tag.put("item", stack.save(new CompoundTag()));
        CompoundTag transform = new CompoundTag();
        transform.put("translation", floats(0, 0, 0));
        transform.put("left_rotation", floats(0, 0, 0, 1));
        transform.put("scale", floats(sx, sy, sz));
        transform.put("right_rotation", floats(0, 0, 0, 1));
        tag.put("transformation", transform);
        CompoundTag bright = new CompoundTag();
        bright.putInt("block", 15);
        bright.putInt("sky", 15);
        tag.put("brightness", bright);
        d.load(tag);
        if (level.addFreshEntity(d)) ACTIVE.put(d, ticks);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (var it = ACTIVE.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            entry.setValue(entry.getValue() - 1);
            if (entry.getValue() <= 0) {
                entry.getKey().discard();
                it.remove();
            }
        }
    }

    /** Sobras de efeitos salvas no mundo não voltam. */
    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().getTags().contains(TAG)) event.setCanceled(true);
    }
}
