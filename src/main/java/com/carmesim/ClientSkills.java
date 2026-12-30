package com.carmesim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Tela da árvore de habilidades. */
public final class ClientSkills extends Screen {
    private final Net.SkillState state;

    private ClientSkills(Net.SkillState state) {
        super(Component.literal("Árvore de habilidades"));
        this.state = state;
    }

    public static void open(Net.SkillState state) {
        Minecraft.getInstance().setScreen(new ClientSkills(state));
    }

    @Override
    protected void init() {
        Race race = Race.values()[state.race()];
        int passive = 0, unique = 0, agent = 0;
        for (Skill skill : Skill.values()) {
            if (skill.race != null && skill.race != race) continue;
            int level = (state.levels() >> (skill.ordinal() * 2)) & 3;
            boolean common = skill.race == null;
            if (skill.ccgTree() && state.ccg() < 0) continue;
            int row = common ? passive++ : skill.ccgTree() ? agent++ : unique++;
            int column = common ? -200 : skill.ccgTree() ? 70 : -65;
            addRenderableWidget(Button.builder(
                            Component.literal(skill.label + " " + level + "/" + skill.max + " (" + skill.cost + ")"),
                            b -> Net.CHANNEL.sendToServer(new Net.SkillBuy(skill.ordinal())))
                    .bounds(width / 2 + column, height / 2 - 30 + row * 24, 130, 20)
                    .tooltip(Tooltip.create(Component.literal(skill.description)))
                    .build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, height / 2 - 70, 0xFFD700);
        g.drawCenteredString(font, "Pontos: " + state.points(), width / 2, height / 2 - 58, 0xFFFFFF);
        g.drawCenteredString(font, "Passivas", width / 2 - 135, height / 2 - 42, 0xAAAAAA);
        g.drawCenteredString(font, "Únicas (pedem 3 passivas)", width / 2, height / 2 - 42, 0xAAAAAA);
        if (state.ccg() >= 0) g.drawCenteredString(font, "CCG: " + state.ccg() + " pts", width / 2 + 135, height / 2 - 42, 0x88CCFF);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
