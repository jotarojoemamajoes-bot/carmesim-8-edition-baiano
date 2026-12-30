package com.carmesim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Painel do canto superior esquerdo. */
public final class Hud {
    private static final int[] COLORS = {0x9AA0A6, 0x5FD35F, 0x4FA8FF, 0xC070FF, 0xFF70C0, 0xFF9A30, 0xFF3030};

    public static void draw(GuiGraphics g, Minecraft mc, int width, int height) {
        boolean ghoul = ClientState.race == Race.VORAX;
        Rank rank = Rank.byXp(ClientState.xp);
        int color = COLORS[rank.ordinal()];
        if (ClientState.frenzy) {
            g.fill(0, 0, width, height, 0x55880000);
            g.drawCenteredString(mc.font, "FRENESI", width / 2, height / 2 - 40, 0xFF2020);
        }
        int h = 62 + (ghoul ? 24 : 0) + (ClientState.mission != 0 ? 11 : 0);
        g.fill(5, 5, 165, 5 + h, 0xB0100608);
        g.fill(5, 5, 7, 5 + h, ghoul ? 0xFFC0102A : 0xFF3E8ED0);
        // selo da classificação
        g.fill(11, 9, 37, 31, 0xFF000000 | color);
        g.fill(12, 10, 36, 30, 0xF0140A0C);
        g.drawCenteredString(mc.font, rank.label, 24, 16, color);
        String title = ClientState.half == 1 ? "Meio-Ghoul" : ClientState.race.label;
        if (ClientState.ccg == PlayerData.MEMBER) title += " · CCG";
        g.drawString(mc.font, title, 42, 9, 0xFFFFFF);
        boolean max = rank == Rank.SSS;
        Rank next = Rank.byIndex(rank.ordinal() + 1);
        g.drawString(mc.font, max ? "XP máximo" : ClientState.xp + "/" + next.xp + " XP", 42, 19, 0xAAAAAA);
        bar(g, 42, 29, 116, 2, max ? 1F : (ClientState.xp - rank.xp) / (float) (next.xp - rank.xp), color);
        int y = 36;
        y = row(g, mc, y, "Energia", ClientState.energy / 100F, String.valueOf(ClientState.energy), 0xE0203A);
        if (ghoul) {
            int goal = ClientState.rc < Kakuja.INCOMPLETE ? Kakuja.INCOMPLETE : Kakuja.COMPLETE;
            y = row(g, mc, y, "Céls. RC", ClientState.rc / (float) goal, String.valueOf(ClientState.rc), 0xB0307A);
            int c = ClientState.control;
            y = row(g, mc, y, "Controle", c / 100F, c + "%", c < 40 ? 0xFFB020 : 0x50C8B0);
        }
        if (ghoul) {
            String organ = ClientState.organ.label + (ClientState.organ2 != null ? " + " + ClientState.organ2.label : "");
            g.drawString(mc.font, mc.font.plainSubstrByWidth(organ, 150), 11, y, 0xFF8080);
            y += 11;
        }
        g.drawString(mc.font, "¥ " + ClientState.money, 11, y, 0x88FF88);
        if (ClientState.kakuja > 0) g.drawString(mc.font, ClientState.kakuja == 1 ? "MEIO-KAKUJA" : "KAKUJA", 92, y, 0xFF4040);
        y += 11;
        if (ClientState.mission != 0) {
            g.drawString(mc.font, mc.font.plainSubstrByWidth(Missions.name(ClientState.mission) + " "
                    + ClientState.done + "/" + ClientState.goal, 150), 11, y, 0xFFE080);
        }
    }

    private static int row(GuiGraphics g, Minecraft mc, int y, String name, float fill, String value, int color) {
        g.drawString(mc.font, name, 11, y, 0xBBBBBB);
        bar(g, 62, y + 1, 70, 6, fill, color);
        g.drawString(mc.font, value, 136, y, 0xFFFFFF);
        return y + 11;
    }

    private static void bar(GuiGraphics g, int x, int y, int w, int h, float fill, int color) {
        g.fill(x, y, x + w, y + h, 0xFF2A1A1E);
        g.fill(x, y, x + (int) (w * Math.max(0, Math.min(1, fill))), y + h, 0xFF000000 | color);
    }
}
