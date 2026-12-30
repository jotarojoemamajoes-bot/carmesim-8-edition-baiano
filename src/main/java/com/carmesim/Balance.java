package com.carmesim;

import com.carmesim.entity.CarmesimMob;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Teto de dano dos mobs (fim do hit kill), quedas e a investida. */
@Mod.EventBusSubscriber(modid = Carmesim.ID)
public final class Balance {
    /**
     * Um golpe de mob do seu nível tira no máximo 8% da vida; cada classe acima dele soma 4%
     * e cada classe abaixo tira 1,5%. Chefes somam 5%. Vale depois de armas e armadura.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void cap(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || PlayerData.race(p) == Race.NENHUMA
                || !(event.getSource().getEntity() instanceof CarmesimMob mob)) return;
        int mine = PlayerData.rank(p).ordinal();
        int diff = mob.rank().ordinal() - mine;
        float fraction = 0.08F + (diff > 0 ? 0.04F * diff : 0.015F * diff);
        if (mob.role() == 1 || mob.role() == 2 || mob.role() >= Gang.BOSS) fraction += 0.05F;
        fraction = Math.max(0.03F, Math.min(0.30F, fraction));
        float amount = Math.min(event.getAmount(), p.getMaxHealth() * fraction);
        event.setAmount(amount * (1F - 0.03F * mine)); // defesa da classe
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && PlayerData.race(p) != Race.NENHUMA) {
            event.setDistance(Math.max(0F, event.getDistance() - 3F - PlayerData.rank(p).ordinal()));
        }
    }

    /** Tecla Z: avanço rápido na direção do olhar. Fica mais forte e frequente a cada classe. */
    public static void dash(ServerPlayer p) {
        if (PlayerData.race(p) == Race.NENHUMA || p.isSpectator() || p.isPassenger()) return;
        long now = p.level().getGameTime();
        long ready = PlayerData.tag(p).getLong("dash");
        if (ready > now && ready - now <= 40) return;
        int rank = PlayerData.rank(p).ordinal();
        PlayerData.tag(p).putLong("dash", now + 30 - rank * 3);
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize().scale(1.1 + rank * 0.15);
        p.setDeltaMovement(flat.x, p.onGround() ? 0.28 : 0.15, flat.z);
        p.hurtMarked = true;
        p.fallDistance = 0;
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 0.8, p.getZ(), 8, 0.2, 0.4, 0.2, 0.02);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7F, 1.6F);
    }
}
