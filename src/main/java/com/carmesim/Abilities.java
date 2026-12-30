package com.carmesim;

import net.minecraft.world.item.ItemStack;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

/** Teclas do jogador: valida e delega para Powers. */
public final class Abilities {
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.7F, 0.02F, 0.08F), 1.5F);

    public static void handle(ServerPlayer p, int action) {
        if (p.isSpectator() || !p.isAlive()) return;
        Race race = PlayerData.race(p);
        if (race == Race.NENHUMA) {
            say(p, "Escolha uma raça primeiro: /carmesim raca");
            return;
        }
        if (action == 6) {
            Balance.dash(p);
            return;
        }
        if (action == 5) {
            if (race == Race.VORAX) Kakuja.toggle(p);
            return;
        }
        if (action == 3) {
            Skills.burst(p);
            return;
        }
        if (action == 4) {
            Skills.open(p);
            return;
        }
        if (action == 0) {
            if (race == Race.VORAX) toggle(p);
            else Cases.toggle(p);
            return;
        }
        if (action != 1 && action != 2) return;

        ItemStack held = p.getMainHandItem();
        boolean ghoul = race == Race.VORAX;
        boolean quinque = !ghoul && held.getItem() instanceof QuinqueItem;
        Weapon weapon = ghoul ? null : Weapon.of(held);
        if (ghoul && !PlayerData.active(p)) {
            say(p, "Ative sua kagune primeiro (R)");
            return;
        }
        if (!ghoul && (PlayerData.ccg(p) != PlayerData.MEMBER || weapon == null && !quinque)) {
            say(p, PlayerData.ccg(p) != PlayerData.MEMBER ? "Só membros da CCG usam essas armas." : "Abra a maleta com R");
            return;
        }
        Organ first = ghoul ? PlayerData.organ(p) : quinque ? QuinqueItem.first(held) : Moves.style(weapon);
        Organ second = ghoul ? PlayerData.organ2(p) : quinque ? QuinqueItem.second(held) : null;
        int count = Moves.unlocked(PlayerData.rank(p));
        int sel = Math.floorMod(PlayerData.tag(p).getInt("sel"), count);
        if (action == 2) {
            sel = (sel + 1) % count;
            PlayerData.tag(p).putInt("sel", sel);
            say(p, "Ataque " + (sel + 1) + "/" + count + ": " + Moves.get(Moves.source(first, second, sel), sel).name());
            PlayerData.sync(p);
            return;
        }
        PlayerData.tag(p).putInt("sel", sel);
        if (!pay(p, sel)) return;
        float mastery = ghoul ? 1F : 1F + 0.1F * Skills.level(p, Skill.MAESTRIA);
        Organ organ = Moves.source(first, second, sel);
        if (weapon != null) Powers.ccg(p, weapon, sel, p.getLookAngle(), mastery);
        else Powers.ghoul(p, organ, sel, p.getLookAngle(), quinque ? mastery * (1F + 0.15F * QuinqueItem.tier(held)) : 1F);
        animate(p, 1 + sel % 2);
    }

    private static void toggle(ServerPlayer p) {
        if (PlayerData.race(p) != Race.VORAX) {
            say(p, "Humanos não têm kagune");
            return;
        }
        if (Kakuja.frenzy(p)) return;
        boolean on = !PlayerData.active(p);
        if (!on) PlayerData.tag(p).putInt("kakuja", 0);
        PlayerData.tag(p).putBoolean("active", on);
        if (on) {
            ((ServerLevel) p.level()).sendParticles(RED, p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 0.5, 0.5, 0);
            p.level().playSound(null, p.blockPosition(), ModSounds.KAGUNE_OPEN.get(), SoundSource.PLAYERS, 1F, 1F);
            say(p, "Kagune desperta: " + PlayerData.organ(p).label
                    + (PlayerData.organ2(p) != null ? " + " + PlayerData.organ2(p).label : ""));
        }
        PlayerData.broadcastKagune(p);
    }

    public static int cooldownLeft(net.minecraft.world.entity.player.Player p) {
        long left = PlayerData.tag(p).getLong("mcd" + PlayerData.tag(p).getInt("sel")) - p.level().getGameTime();
        return left > 0 && left <= 600 ? (int) left : 0;
    }

    private static boolean pay(ServerPlayer p, int move) {
        long now = p.level().getGameTime();
        long ready = PlayerData.tag(p).getLong("mcd" + move);
        int cooldown = Moves.COOLDOWN[move];
        if (Skills.has(p, Skill.TATICA)) cooldown = cooldown * 3 / 4;
        // o limite evita travar se o relógio do mundo for outro
        if (ready > now && ready - now <= cooldown) {
            say(p, "Recarregando: " + ((ready - now + 19) / 20) + "s");
            return false;
        }
        if (PlayerData.energy(p) < Moves.COST[move]) {
            say(p, "Energia insuficiente");
            return false;
        }
        PlayerData.setEnergy(p, PlayerData.energy(p) - Moves.COST[move]);
        PlayerData.tag(p).putLong("mcd" + move, now + cooldown);
        PlayerData.sync(p);
        return true;
    }

    private static void animate(ServerPlayer p, int slot) {
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Net.Anim(p.getId(), slot));
    }

    private static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }
}
