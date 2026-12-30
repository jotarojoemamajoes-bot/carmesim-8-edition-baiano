package com.carmesim;

/** Oito kagunes, duas por categoria. A ordem é salva no mundo: só acrescente no fim. */
public enum Organ {
    LAMINA("Lâmina", "Corte Veloz", "Redemoinho", 6, Category.KOUKAKU),
    CHICOTE("Chicote", "Puxão", "Varredura", 5, Category.RINKAKU),
    ESPINHOS("Espinhos", "Lança Distante", "Chuva de Espinhos", 4, Category.UKAKU),
    CARAPACA("Carapaça", "Endurecer", "Impacto", 7, Category.KOUKAKU),
    CAUDA("Cauda", "Estocada", "Golpe Esmagador", 7, Category.BIKAKU),
    ASAS("Asas de Brasa", "Rajada de Penas", "Voo Flamejante", 4, Category.UKAKU),
    ARANHA("Patas de Aranha", "Perfurar", "Salto Predador", 6, Category.RINKAKU),
    MACA("Cauda Maça", "Balanço", "Terremoto", 8, Category.BIKAKU);

    public enum Category {
        UKAKU("Ukaku"), KOUKAKU("Koukaku"), RINKAKU("Rinkaku"), BIKAKU("Bikaku");
        public final String label;
        Category(String label) { this.label = label; }
    }

    public final String label, skill1, skill2;
    public final Category category;

    /** Dano somado ao soco enquanto a kagune está ativa. */
    public final int melee;

    Organ(String label, String skill1, String skill2, int melee, Category category) {
        this.label = label;
        this.skill1 = skill1;
        this.skill2 = skill2;
        this.melee = melee;
        this.category = category;
    }

    public static Organ byIndex(int i) { return values()[Math.floorMod(i, values().length)]; }

    /** Órgão aleatório de outra categoria (para quimeras). */
    public Organ partner(net.minecraft.util.RandomSource random) {
        Organ other;
        do { other = byIndex(random.nextInt(values().length)); } while (other.category == category);
        return other;
    }

    /** Código de rede: órgão principal + secundário (quimera). -1 no secundário = nenhum. */
    public static int code(int first, int second) { return first | (second + 1) << 4; }
}
