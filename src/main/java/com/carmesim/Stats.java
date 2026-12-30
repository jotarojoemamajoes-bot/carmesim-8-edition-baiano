package com.carmesim;

import com.carmesim.entity.CarmesimMob;
import com.carmesim.entity.GhoulEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import javax.annotation.Nullable;
import java.util.UUID;

/** Vida por raça, buffs por nível e kagune, vantagens entre categorias e desgaste da Arata. */
@Mod.EventBusSubscriber(modid = Carmesim.ID)
public final class Stats {
    private static final UUID HEALTH = UUID.fromString("7b0f2a54-3c1e-4d8a-9a2b-5f6c1d0e9a41");
    private static final UUID ATTACK = UUID.fromString("7b0f2a54-3c1e-4d8a-9a2b-5f6c1d0e9a42");
    private static final UUID SPEED = UUID.fromString("7b0f2a54-3c1e-4d8a-9a2b-5f6c1d0e9a43");
    private static final UUID ARMOR = UUID.fromString("7b0f2a54-3c1e-4d8a-9a2b-5f6c1d0e9a44");

    private static final int[] GHOUL_HEALTH = {0, 14, 28, 40, 54, 68, 80};
    private static final int[] HUMAN_HEALTH = {0, 10, 20, 30, 40, 50, 60};

    private static final UUID STEP = UUID.fromString("7b0f2a54-3c1e-4d8a-9a2b-5f6c1d0e9a45");

    public static void apply(ServerPlayer p) {
        Race race = PlayerData.race(p);
        boolean ghoul = race == Race.VORAX, none = race == Race.NENHUMA;
        int rank = none ? 0 : PlayerData.rank(p).ordinal();
        // começa com 10 corações; no máximo ghoul 50 e humano 40
        double health = none ? 0 : (ghoul ? GHOUL_HEALTH : HUMAN_HEALTH)[rank];
        double attack = rank * 1.5, armor = rank * 1.5;
        // velocidade: humano +12% a +54%, ghoul +20% a +74%
        double speed = none ? 0 : ghoul ? 0.20 + rank * 0.09 : 0.12 + rank * 0.07;
        if (!none && p.isSprinting()) speed += 0.10 + rank * 0.04;
        if (ghoul) {
            boolean half = PlayerData.half(p);
            attack += half ? 4 : 3;
            speed += half ? 0.04 : 0;
            armor += half ? 3 : 2;
            if (PlayerData.active(p)) {
                switch (PlayerData.organ(p).category) {
                    case UKAKU -> speed += 0.10;
                    case KOUKAKU -> { armor += 6; speed -= 0.03; }
                    case RINKAKU -> attack += 3;
                    case BIKAKU -> { attack += 1.5; armor += 3; speed += 0.03; }
                }
            }
        }
        set(p, net.minecraftforge.common.ForgeMod.STEP_HEIGHT_ADDITION.get(), STEP, none ? 0 : 0.5,
                AttributeModifier.Operation.ADDITION);
        float before = p.getMaxHealth();
        set(p, Attributes.MAX_HEALTH, HEALTH, health, AttributeModifier.Operation.ADDITION);
        // ao subir de nível, os corações novos já vêm cheios
        if (p.getMaxHealth() > before && p.isAlive()) p.heal(p.getMaxHealth() - before);
        set(p, Attributes.ATTACK_DAMAGE, ATTACK, attack, AttributeModifier.Operation.ADDITION);
        set(p, Attributes.MOVEMENT_SPEED, SPEED, speed, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(p, Attributes.ARMOR, ARMOR, armor, AttributeModifier.Operation.ADDITION);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    private static void set(ServerPlayer p, Attribute attribute, UUID id, double amount, AttributeModifier.Operation op) {
        AttributeInstance instance = p.getAttribute(attribute);
        if (instance == null) return;
        AttributeModifier old = instance.getModifier(id);
        if (old != null && old.getAmount() == amount) return;
        instance.removeModifier(id);
        if (amount != 0) instance.addPermanentModifier(new AttributeModifier(id, "carmesim", amount, op));
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            apply(p);
            p.setHealth(p.getMaxHealth());
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || !p.isAlive()) return;
        int arata = ArataItem.grade(p);
        if (arata > 0 && !p.isCreative()) drain(p, arata);
        if (p.tickCount % 4 != 0) return;
        apply(p);
        Race race = PlayerData.race(p);
        if (p.tickCount % 20 != 0 || race == Race.NENHUMA) return;
        int rank = PlayerData.rank(p).ordinal();
        // pulo mais alto nas classes altas, sem ícone nem partículas
        if (rank >= 2) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.JUMP, 40, rank >= 5 ? 1 : 0, true, false, false));
        // regeneração cresce com a classe (a Arata impede)
        if (arata == 0 && p.getFoodData().getFoodLevel() >= 8 && p.getHealth() < p.getMaxHealth()) {
            p.heal((0.5F + 0.35F * rank) * (race == Race.VORAX ? 1.25F : 1F));
        }
    }

    /** A Arata consome quem a veste: 1 coração (I) ou meio (II) a cada 15 s. */
    private static void drain(ServerPlayer p, int grade) {
        var tag = PlayerData.tag(p);
        int time = tag.getInt("arataTime") + 1;
        if (time >= 300) {
            time = 0;
            p.setHealth(Math.max(2F, p.getHealth() - (grade == 1 ? 2F : 1F)));
            p.level().broadcastEntityEvent(p, (byte) 2);
        }
        tag.putInt("arataTime", time);
        if (p.getHealth() <= 2F) {
            Cases.closeArata(p);
            p.sendSystemMessage(Component.literal("A Arata se desativou e voltou para a maleta."));
        }
    }

    /** Vestindo a Arata, a vida não se regenera. */
    @SubscribeEvent
    public static void heal(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && ArataItem.grade(p) > 0) event.setCanceled(true);
    }

    @Nullable
    private static Organ.Category category(Object e) {
        if (e instanceof GhoulEntity g) return g.organ().category;
        if (e instanceof ServerPlayer p) {
            if (PlayerData.revealing(p)) return PlayerData.organ(p).category;
            if (p.getMainHandItem().getItem() instanceof QuinqueItem) return QuinqueItem.first(p.getMainHandItem()).category;
        }
        return null;
    }

    /** Ukaku > Bikaku > Rinkaku > Koukaku > Ukaku. */
    public static boolean beats(Organ.Category a, Organ.Category b) {
        return switch (a) {
            case UKAKU -> b == Organ.Category.BIKAKU;
            case BIKAKU -> b == Organ.Category.RINKAKU;
            case RINKAKU -> b == Organ.Category.KOUKAKU;
            case KOUKAKU -> b == Organ.Category.UKAKU;
        };
    }

    @SubscribeEvent
    public static void damage(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        Object attacker = event.getSource().getEntity();
        float amount = event.getAmount();
        Organ.Category a = category(attacker), b = category(victim);
        if (a != null && b != null) {
            if (beats(a, b)) amount *= 1.3F;
            else if (beats(b, a)) {
                amount *= 0.75F;
                // a Koukaku esgota quem atira nela
                if (a == Organ.Category.UKAKU && attacker instanceof ServerPlayer p) {
                    PlayerData.setEnergy(p, PlayerData.energy(p) - 5);
                }
            }
        }
        event.setAmount(amount);
    }
}
