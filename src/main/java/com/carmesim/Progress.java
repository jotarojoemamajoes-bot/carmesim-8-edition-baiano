package com.carmesim;

import com.carmesim.entity.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** O que o jogador ganha ao abater alguém. */
public final class Progress {
    public static void playerKill(ServerPlayer p, LivingEntity victim) {
        Race race = PlayerData.race(p);
        if (race == Race.VORAX) {
            PlayerData.setEnergy(p, PlayerData.energy(p) + 25);
            if (victim instanceof HumanEntity) {
                PlayerData.addXp(p, 5);
                PlayerData.addMoney(p, 10);
                Missions.progress(p, Missions.HUNT_HUMANS, 0);
            } else if (victim instanceof CcgEntity ccg) {
                PlayerData.addXp(p, 20 * (ccg.rank().ordinal() + 1));
                PlayerData.addMoney(p, 30 * (ccg.rank().ordinal() + 1));
                Missions.progress(p, Missions.HUNT_CCG, ccg.rank().ordinal());
            }
            if (victim instanceof GhoulEntity prey && PlayerData.organ2(p) == null) {
                // devorar um ghoul de outra categoria: 7% de virar quimera
                Organ found = prey.organ();
                if (found.category != PlayerData.organ(p).category && p.getRandom().nextInt(100) < 7) {
                    PlayerData.tag(p).putInt("chimera", found.ordinal() + 1);
                    p.sendSystemMessage(Component.literal("Seu corpo absorveu outra kagune: " + found.label + ". Você é uma quimera!"));
                    PlayerData.broadcastKagune(p);
                }
            }
            PlayerData.sync(p);
            return;
        }
        if (race != Race.HUMANO || !(victim instanceof GhoulEntity ghoul)) return;
        if (PlayerData.ccg(p) == PlayerData.TRIAL && ghoul.rank() == Rank.C) {
            PlayerData.tag(p).putInt("ccg", PlayerData.MEMBER);
            Weapon weapon = Weapon.values()[p.getRandom().nextInt(Weapon.values().length)];
            PlayerData.give(p, CaseItem.of(new net.minecraft.world.item.ItemStack(weapon.item())));
            PlayerData.give(p, new net.minecraft.world.item.ItemStack(Carmesim.COAT.get()));
            p.sendSystemMessage(Component.literal("Você foi aceito na CCG! Arma recebida: " + weapon.label
                    + ". Volte ao Treinador para pegar missões."));
            PlayerData.sync(p);
        }
        if (PlayerData.ccg(p) == PlayerData.MEMBER) {
            PlayerData.addXp(p, 15 * (ghoul.rank().ordinal() + 1));
            PlayerData.addMoney(p, 25 * (ghoul.rank().ordinal() + 1) * (Skills.has(p, Skill.INVESTIGADOR) ? 5 : 4) / 4);
            Missions.progress(p, Missions.KILL_GHOULS, ghoul.rank().ordinal());
            if (ghoul.threatenedHuman()) Missions.progress(p, Missions.SAVE_HUMANS, ghoul.rank().ordinal());
        }
    }
}
