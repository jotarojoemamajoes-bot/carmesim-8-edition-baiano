package com.carmesim;

/** Seis ataques por kagune; o nível do usuário libera um a um. */
public final class Moves {
    public enum Pattern { CONE, THRUST, NOVA, DASH, RAIN, SLAM, PULL, VOLLEY, GUARD }
    public record Move(String name, Pattern pattern) {}

    private static Move m(String name, Pattern p) { return new Move(name, p); }
    private static final Move[][] TABLE = {
        {m("Corte Veloz", Pattern.CONE), m("Investida Cortante", Pattern.DASH), m("Redemoinho", Pattern.NOVA), m("Onda de Lâminas", Pattern.VOLLEY), m("Fenda", Pattern.SLAM), m("Mil Cortes", Pattern.RAIN)},
        {m("Açoite", Pattern.THRUST), m("Puxão", Pattern.PULL), m("Varredura", Pattern.NOVA), m("Açoite Triplo", Pattern.VOLLEY), m("Esmagar", Pattern.SLAM), m("Tempestade de Chicotes", Pattern.RAIN)},
        {m("Disparo", Pattern.THRUST), m("Leque de Espinhos", Pattern.VOLLEY), m("Chuva de Espinhos", Pattern.RAIN), m("Avanço Cristalino", Pattern.DASH), m("Explosão Cristalina", Pattern.NOVA), m("Lança de Cristal", Pattern.THRUST)},
        {m("Impacto", Pattern.CONE), m("Endurecer", Pattern.GUARD), m("Quebra-Chão", Pattern.SLAM), m("Carga", Pattern.DASH), m("Estilhaços", Pattern.VOLLEY), m("Fortaleza", Pattern.NOVA)},
        {m("Estocada", Pattern.THRUST), m("Rasteira", Pattern.CONE), m("Salto de Cauda", Pattern.DASH), m("Golpe Esmagador", Pattern.SLAM), m("Ciclone", Pattern.NOVA), m("Serra Perfurante", Pattern.THRUST)},
        {m("Rajada de Penas", Pattern.VOLLEY), m("Asa Cortante", Pattern.CONE), m("Voo Flamejante", Pattern.DASH), m("Chuva de Brasas", Pattern.RAIN), m("Anel de Fogo", Pattern.NOVA), m("Cometa", Pattern.THRUST)},
        {m("Perfurar", Pattern.THRUST), m("Teia", Pattern.PULL), m("Salto Predador", Pattern.DASH), m("Patas Giratórias", Pattern.NOVA), m("Emboscada", Pattern.RAIN), m("Ninho", Pattern.SLAM)},
        {m("Balanço", Pattern.CONE), m("Terremoto", Pattern.SLAM), m("Giro Pesado", Pattern.NOVA), m("Arremetida", Pattern.DASH), m("Onda de Choque", Pattern.VOLLEY), m("Meteoro", Pattern.RAIN)}
    };

    /** C=1, B=2, A=3, S=3, S+=4, SS=5, SSS=6. */
    private static final int[] UNLOCKED = {1, 2, 3, 3, 4, 5, 6};
    public static final int[] COOLDOWN = {60, 120, 180, 240, 360, 600};
    public static final int[] COST = {12, 18, 22, 28, 35, 50};
    public static final float[] DAMAGE = {8, 9, 11, 13, 16, 22};

    public static int unlocked(Rank rank) { return UNLOCKED[rank.ordinal()]; }
    public static Move get(Organ organ, int i) { return TABLE[organ.ordinal()][i]; }

    /** Quimeras alternam: ataques de posição ímpar vêm da segunda kagune. */
    public static Organ source(Organ first, Organ second, int i) { return second != null && i % 2 == 1 ? second : first; }

    /** Cada arma comum da CCG usa o estilo de uma kagune (com modelos brancos). */
    public static Organ style(Weapon w) {
        return switch (w) {
            case FOICE -> Organ.LAMINA;
            case LANCA -> Organ.CAUDA;
            case MARTELO -> Organ.MACA;
            case CANHAO -> Organ.ESPINHOS;
            case ESCUDO -> Organ.CARAPACA;
        };
    }
}
