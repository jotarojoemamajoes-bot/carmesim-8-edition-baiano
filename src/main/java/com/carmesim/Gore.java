package com.carmesim;

import com.carmesim.entity.CarmesimMob;
import com.carmesim.entity.GhoulEntity;
import com.carmesim.entity.NpcEntity;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/** Sangramento, cortes e impactos. */
@Mod.EventBusSubscriber(modid = Carmesim.ID)
public final class Gore {
    private static final DustParticleOptions BLOOD = new DustParticleOptions(new Vector3f(0.45F, 0.0F, 0.02F), 1.3F);

    private static boolean bleeds(LivingEntity e) {
        if (e instanceof Player p) return !p.isCreative() && !p.isSpectator() && PlayerData.race(p) != Race.NENHUMA;
        return e instanceof CarmesimMob && !(e instanceof NpcEntity);
    }

    private static void blood(LivingEntity e, double height, int amount) {
        ServerLevel level = (ServerLevel) e.level();
        double y = e.getY() + e.getBbHeight() * height;
        level.sendParticles(BLOOD, e.getX(), y, e.getZ(), amount, 0.22, 0.2, 0.22, 0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
                e.getX(), y, e.getZ(), amount / 2, 0.2, 0.2, 0.2, 0.08);
    }

    private static void sound(LivingEntity e, net.minecraftforge.registries.RegistryObject<net.minecraft.sounds.SoundEvent> s, float volume) {
        e.level().playSound(null, e.blockPosition(), s.get(), SoundSource.PLAYERS, volume, 0.85F + e.getRandom().nextFloat() * 0.3F);
    }

    /** Chamado quando um membro é arrancado: jorro por 10 segundos. */
    public static void limbLost(LivingEntity e) {
        e.getPersistentData().putLong("bleedUntil", e.level().getGameTime() + 200);
        blood(e, 0.5, 40);
        sound(e, ModSounds.LIMB, 1F);
    }

    @SubscribeEvent
    public static void hit(LivingDamageEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || event.getAmount() < 1) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || !bleeds(e) && !bleeds(attacker)) return;
        var tag = e.getPersistentData();
        long now = e.level().getGameTime();
        if (now - tag.getLong("lastFx") < 6) return;
        tag.putLong("lastFx", now);

        Organ organ = attacker instanceof GhoulEntity g ? g.organ()
                : attacker instanceof Player p && PlayerData.revealing(p) ? PlayerData.organ(p)
                : attacker.getMainHandItem().getItem() instanceof QuinqueItem ? QuinqueItem.first(attacker.getMainHandItem()) : null;
        boolean blade = organ != null || attacker.getMainHandItem().getItem() instanceof SwordItem
                || Weapon.of(attacker.getMainHandItem()) != null;
        // corte para lâminas e kagunes; estouro para socos e pancadas
        boolean blunt = organ == Organ.CARAPACA || organ == Organ.MACA || !blade;
        ServerLevel level = (ServerLevel) e.level();
        Vec3 center = e.getBoundingBox().getCenter();
        Vec3 look = attacker.getLookAngle();
        Vec3 tilted = new Vec3(look.x, (e.getRandom().nextDouble() - 0.5) * 0.9, look.z).normalize();
        float size = Math.min(2F, 0.6F + event.getAmount() / 14F);
        int color = organ == null ? 4 : organ.category.ordinal();
        if (blunt) {
            Fx.spawn(level, center, look, Fx.ESPINHO, color, size * 0.7F, size * 0.7F, size * 0.7F, 5);
            level.sendParticles(ParticleTypes.CRIT, center.x, center.y, center.z, 8, 0.25, 0.25, 0.25, 0.3);
            sound(e, ModSounds.IMPACT, 0.9F);
        } else {
            Fx.spawn(level, center, tilted, Fx.CORTE, color, size, size, size, 5);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, 1, 0, 0, 0, 0);
            sound(e, ModSounds.SLASH, 0.9F);
        }
        if (event.getAmount() >= 10) {
            Fx.spawn(level, e.position().add(0, 0.1, 0), new Vec3(0, 0, 1), Fx.ONDA, color, 2.5F, 1F, 2.5F, 6);
        }
        if (bleeds(e)) {
            boolean critical = e.getHealth() - event.getAmount() < e.getMaxHealth() * 0.3F;
            blood(e, 0.6, Math.min(30, (int) event.getAmount()) + (critical ? 15 : 0));
            if (critical) sound(e, ModSounds.BLOOD, 0.8F);
        }
    }

    /** Muito ferido ou sem um membro: vai pingando. */
    @SubscribeEvent
    public static void drip(LivingEvent.LivingTickEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || e.tickCount % 8 != 0 || !bleeds(e) || !e.isAlive()) return;
        boolean spurting = e.level().getGameTime() < e.getPersistentData().getLong("bleedUntil") && Body.lost(e) != 0;
        if (spurting) blood(e, 0.55, 10);
        else if (e.getHealth() < e.getMaxHealth() * 0.3F) blood(e, 0.45, 3);
    }
}
