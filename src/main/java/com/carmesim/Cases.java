package com.carmesim;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Tecla R dos agentes: abre a maleta ou guarda o que está em uso. */
public final class Cases {
    public static void toggle(ServerPlayer p) {
        if (PlayerData.ccg(p) != PlayerData.MEMBER) {
            say(p, "Só agentes da CCG sabem abrir as maletas.");
            return;
        }
        ItemStack held = p.getMainHandItem();
        if (held.is(Carmesim.CASE.get())) {
            ItemStack inside = CaseItem.content(held);
            if (inside.isEmpty()) return;
            if (inside.getItem() instanceof ArataItem) {
                if (p.getHealth() <= 2F) {
                    say(p, "Você está fraco demais para vestir a Arata.");
                    return;
                }
                ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
                held.shrink(1);
                p.setItemSlot(EquipmentSlot.CHEST, inside);
                if (!chest.isEmpty()) PlayerData.give(p, chest);
                PlayerData.tag(p).putInt("arataTime", 0);
                say(p, "Arata ativada");
            } else {
                p.setItemInHand(InteractionHand.MAIN_HAND, inside);
                say(p, "Quinque ativada");
            }
        } else if (held.getItem() instanceof QuinqueItem || Weapon.of(held) != null || held.getItem() instanceof ArataItem) {
            p.setItemInHand(InteractionHand.MAIN_HAND, CaseItem.of(held.copy()));
            say(p, "Guardada na maleta");
        } else if (ArataItem.grade(p) > 0) {
            closeArata(p);
            say(p, "Arata guardada");
        } else {
            say(p, "Segure uma maleta e aperte R");
            return;
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.PLAYERS, 1F, 1.4F);
    }

    public static void closeArata(ServerPlayer p) {
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof ArataItem)) return;
        p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        PlayerData.give(p, CaseItem.of(chest.copy()));
    }

    private static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }
}
