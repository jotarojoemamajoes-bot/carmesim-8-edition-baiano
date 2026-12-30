package com.carmesim;

import com.carmesim.Moves.Move;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import java.util.Locale;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public final class ClientEvents {
    static final KeyMapping[] KEYS = {
            key("organ", GLFW.GLFW_KEY_R), key("skill1", GLFW.GLFW_KEY_G), key("skill2", GLFW.GLFW_KEY_V),
            key("unique", GLFW.GLFW_KEY_B), key("tree", GLFW.GLFW_KEY_K),
            key("kakuja", GLFW.GLFW_KEY_H),
            key("dash", GLFW.GLFW_KEY_Z)
    };

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.carmesim." + name, InputConstants.Type.KEYSYM, code, "key.categories.carmesim");
    }

    /** Lista o que falta e escurece a visão de quem perdeu um olho. */
    private static void bodyStatus(GuiGraphics g, Minecraft mc, int width, int height) {
        int[] body = ClientState.bodyOf(mc.player.getId());
        if ((body[0] & BodyPart.OLHO.bit()) != 0) g.fill(0, 0, width / 4, height, 0x99000000);
        int y = 126;
        for (BodyPart part : BodyPart.values()) {
            boolean lost = (body[0] & part.bit()) != 0;
            if (!lost && (body[1] & part.bit()) == 0) continue;
            g.drawString(mc.font, (lost ? "Sem " : "Prótese: ") + part.label, 8, y, lost ? 0xFF6666 : 0xAAAAAA);
            y += 10;
        }
    }

    /** Barra com os 6 ataques; os bloqueados ficam escuros. */
    private static void skillBar(GuiGraphics g, Minecraft mc, int width, int height) {
        if (mc.player == null) return;
        Organ first, second = null;
        String set = null;
        var held = mc.player.getMainHandItem();
        if (ClientState.race == Race.VORAX) {
            if (ClientState.KAGUNE.getOrDefault(mc.player.getId(), -1) < 0) return;
            first = ClientState.organ;
            second = ClientState.organ2;
        } else {
            if (ClientState.ccg != PlayerData.MEMBER) return;
            Weapon weapon = Weapon.of(held);
            if (held.getItem() instanceof QuinqueItem) {
                first = QuinqueItem.first(held);
                second = QuinqueItem.second(held);
            } else if (weapon != null) {
                first = Moves.style(weapon);
            } else return;
        }
        int count = Moves.unlocked(Rank.byXp(ClientState.xp));
        int sel = Math.floorMod(ClientState.sel, count);
        int left = width / 2 + 95, y = height - 19;
        g.fill(left - 3, y - 26, left + 111, y + 19, 0xA0100608);
        for (int i = 0; i < 6; i++) {
            int x = left + i * 18;
            boolean open = i < count;
            g.fill(x - 1, y - 1, x + 17, y + 17, i == sel ? 0xFFFFD700 : open ? 0xFF80101E : 0xFF333033);
            g.fill(x, y, x + 16, y + 16, 0xFF1A0508);
            if (!open) {
                g.drawCenteredString(mc.font, "-", x + 8, y + 4, 0x666666);
                continue;
            }
            Organ source = Moves.source(first, second, i);
            g.blit(new ResourceLocation(Carmesim.ID, "textures/gui/skill/" + source.name().toLowerCase(Locale.ROOT)
                    + "_a" + (i + 1) + ".png"), x, y, 0, 0, 16, 16, 16, 16);
        }
        Move move = Moves.get(Moves.source(first, second, sel), sel);
        String name = move.name() + (ClientState.cd1 > 0 ? " (" + (ClientState.cd1 + 19) / 20 + "s)" : "");
        g.drawString(mc.font, mc.font.plainSubstrByWidth(name, 108), left, y - 23, ClientState.cd1 > 0 ? 0x999999 : 0xFFFFFF);
        g.drawString(mc.font, KEYS[1].getTranslatedKeyMessage().getString() + " atacar · "
                + KEYS[2].getTranslatedKeyMessage().getString() + " trocar", left, y - 12, 0xFFD700);
    }

    @Mod.EventBusSubscriber(modid = Carmesim.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            for (KeyMapping k : KEYS) event.register(k);
        }

        @SubscribeEvent
        public static void overlay(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("energia", (gui, g, partial, width, height) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.options.hideGui || ClientState.race == Race.NENHUMA) return;
                Hud.draw(g, mc, width, height);
                skillBar(g, mc, width, height);
                if (mc.player != null) bodyStatus(g, mc, width, height);
            });
        }
    }

    @Mod.EventBusSubscriber(modid = Carmesim.ID, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void limbs(net.minecraftforge.client.event.RenderPlayerEvent.Pre event) {
            LimbRender.hide(event.getRenderer().getModel(), event.getEntity().getId());
        }

        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().player == null) return;
            if (ClientState.cd1 > 0) ClientState.cd1--;
            for (int i = 0; i < KEYS.length; i++) {
                while (KEYS[i].consumeClick()) Net.CHANNEL.sendToServer(new Net.Action(i));
            }
        }
    }
}
