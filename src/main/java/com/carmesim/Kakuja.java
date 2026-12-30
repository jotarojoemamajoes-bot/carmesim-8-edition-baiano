package com.carmesim;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Canibalismo, células RC e kakuja (1 = incompleta, 2 = completa). */
@Mod.EventBusSubscriber(modid = Carmesim.ID)
public final class Kakuja {
    public static final int BASE = 1000, INCOMPLETE = 5000, COMPLETE = 12000, MAX = 20000;

    public static int rc(net.minecraft.world.entity.player.Player p) { return Math.max(BASE, PlayerData.tag(p).getInt("rc")); }
    public static int level(net.minecraft.world.entity.player.Player p) { return PlayerData.tag(p).getInt("kakuja"); }
    public static int control(net.minecraft.world.entity.player.Player p) {
        var t = PlayerData.tag(p);
        return t.contains("control") ? (int) t.getDouble("control") : 100;
    }
    public static boolean frenzy(net.minecraft.world.entity.player.Player p) { return PlayerData.tag(p).getInt("frenzy") > 0; }

    public static int unlocked(ServerPlayer p) {
        if (rc(p) >= COMPLETE && PlayerData.rank(p).ordinal() >= Rank.SS.ordinal()) return 2;
        return rc(p) >= INCOMPLETE && PlayerData.rank(p).ordinal() >= Rank.A.ordinal() ? 1 : 0;
    }

    public static void reset(ServerPlayer p) {
        var t = PlayerData.tag(p);
        t.putInt("kakuja", 0);
        t.putInt("frenzy", 0);
        t.putDouble("control", 100);
    }

    /** Tecla H: desligada -> incompleta -> completa -> desligada. */
    public static void toggle(ServerPlayer p) {
        if (frenzy(p)) return;
        if (!PlayerData.revealing(p)) {
            say(p, "Ative sua kagune primeiro (R)");
            return;
        }
        int max = unlocked(p);
        if (max == 0) {
            say(p, "Precisa de classe A e " + INCOMPLETE + " células RC (você: " + rc(p) + ").");
            return;
        }
        int next = (level(p) + 1) % (max + 1);
        if (next > 0 && control(p) < 20) {
            say(p, "Sua mente está instável demais.");
            return;
        }
        PlayerData.tag(p).putInt("kakuja", next);
        say(p, next == 0 ? "Kakuja recolhida" : next == 1 ? "Meio-Kakuja!" : "KAKUJA COMPLETA!");
        PlayerData.broadcastKagune(p);
        PlayerData.sync(p);
    }

    /** Comer um fragmento (ghoul): mutação que multiplica as células RC. */
    @SubscribeEvent
    public static void eat(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        if (!(event.getEntity() instanceof ServerPlayer p) || !stack.is(Carmesim.FRAGMENT.get())
                || PlayerData.race(p) != Race.VORAX || p.getCooldowns().isOnCooldown(stack.getItem())) return;
        p.getCooldowns().addCooldown(stack.getItem(), 30);
        stack.shrink(1);
        int before = unlocked(p);
        int rc = (int) Math.min(MAX, rc(p) * (PlayerData.half(p) ? 1.09 : 1.07));
        var t = PlayerData.tag(p);
        t.putInt("rc", rc);
        t.putDouble("control", Math.max(0, control(p) - 4));
        p.getFoodData().eat(4, 0.4F);
        p.heal(3F);
        PlayerData.addXp(p, 8);
        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
        say(p, "Mutação: " + rc + " células RC");
        if (unlocked(p) > before) {
            p.sendSystemMessage(Component.literal(unlocked(p) == 1
                    ? "Sua carne endurece... Meio-Kakuja liberada (H)." : "A armadura se fecha. Kakuja completa liberada (H)."));
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)
                || PlayerData.race(p) != Race.VORAX || !p.isAlive()) return;
        var t = PlayerData.tag(p);
        int frenzy = t.getInt("frenzy");
        if (frenzy > 0) {
            rampage(p, frenzy);
            return;
        }
        if (level(p) > 0 && !PlayerData.active(p)) {
            t.putInt("kakuja", 0);
            PlayerData.broadcastKagune(p);
        }
        if (p.tickCount % 20 != 0) return;
        double control = t.contains("control") ? t.getDouble("control") : 100;
        if (level(p) == 0) {
            t.putDouble("control", Math.min(100, control + 2));
            return;
        }
        // experiência com a kakuja reduz o desgaste em até 30%
        int used = t.getInt("kakujaUse") + 1;
        t.putInt("kakujaUse", used);
        double drain = (level(p) == 1 ? 3.0 : 2.0)
                * (1 - 0.2 * Skills.level(p, Skill.CONTROLE)) * (1 - Math.min(0.3, used / 2000.0));
        control = Math.max(0, control - drain);
        t.putDouble("control", control);
        if (level(p) == 1 && control < 40 && p.getRandom().nextInt(6) == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
            say(p, "\"...com fome... COM FOME...\"");
        }
        if (control <= 0) {
            t.putInt("frenzy", 200);
            p.sendSystemMessage(Component.literal("Você perdeu a consciência. FRENESI!"));
        }
    }

    /** Sem controle: avança e ataca o que estiver mais perto. */
    private static void rampage(ServerPlayer p, int left) {
        var t = PlayerData.tag(p);
        t.putInt("frenzy", left - 1);
        if (left == 1) {
            t.putInt("kakuja", 0);
            t.putDouble("control", 25);
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
            PlayerData.broadcastKagune(p);
            PlayerData.sync(p);
            return;
        }
        if (left % 12 != 0) return;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20, 0));
        LivingEntity near = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6),
                        e -> e != p && e.isAlive() && e.isAttackable()).stream()
                .min(java.util.Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
        if (near == null) return;
        var dir = near.position().subtract(p.position()).normalize();
        p.setDeltaMovement(dir.x * 0.6, 0.2, dir.z * 0.6);
        p.hurtMarked = true;
        if (p.distanceTo(near) < 3.5F) {
            p.attack(near);
            p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        }
    }

    private static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }
}
