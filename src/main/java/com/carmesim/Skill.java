package com.carmesim;

import javax.annotation.Nullable;

/** Árvore de habilidades. race == null vale para as duas raças. */
public enum Skill {
    FORCA("Força", "+8% de dano por nível", null, 3, 1),
    DEFESA("Defesa", "-7% de dano recebido por nível", null, 3, 1),
    VELOCIDADE("Velocidade", "+5% de velocidade por nível", null, 3, 1),
    FOME("Fome Voraz", "Recupera vida ao matar", Race.VORAX, 1, 3),
    REGEN("Super Regeneração", "Cura vida e partes mais rápido", Race.VORAX, 1, 3),
    FRENESI("Frenesi", "Tecla B: força e velocidade", Race.VORAX, 1, 3),
    TATICA("Treino Tático", "Recarga 25% menor", Race.HUMANO, 1, 3),
    SOCORRO("Primeiros Socorros", "Metade da chance de perder partes", Race.HUMANO, 1, 3),
    ADRENALINA("Adrenalina", "Tecla B: velocidade e resistência", Race.HUMANO, 1, 3),
    // árvore da CCG (pontos de treino e missões). Máximo de 16 habilidades no total.
    MAESTRIA("Maestria Quinque", "+10% de dano das habilidades por nível", Race.HUMANO, 3, 1),
    ARMADURA("Postura de Combate", "-5% de dano recebido por nível", Race.HUMANO, 3, 1),
    FOLEGO("Fôlego", "Energia volta mais rápido", Race.HUMANO, 2, 2),
    INVESTIGADOR("Investigador", "+25% de ienes por ghoul", Race.HUMANO, 1, 2),
    FORJADOR("Contato no Laboratório", "Quinques 20% mais baratas", Race.HUMANO, 1, 3),
    CONTROLE("Autocontrole", "A kakuja gasta 20% menos controle", Race.VORAX, 3, 2);

    public boolean ccgTree() { return ordinal() >= MAESTRIA.ordinal() && ordinal() <= FORJADOR.ordinal(); }

    public final String label, description;
    @Nullable
    public final Race race;
    public final int max, cost;

    Skill(String label, String description, @Nullable Race race, int max, int cost) {
        this.label = label;
        this.description = description;
        this.race = race;
        this.max = max;
        this.cost = cost;
    }
}
