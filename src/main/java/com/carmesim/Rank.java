package com.carmesim;

/** Classificação por letras, de C (mais fraco) a SSS. */
public enum Rank {
    C("C", 0, 1.0F, 0),
    B("B", 400, 1.2F, 2),
    A("A", 1400, 1.45F, 4),
    S("S", 3500, 1.75F, 8),
    S_PLUS("S+", 7500, 2.1F, 10),
    SS("SS", 14000, 2.5F, 12),
    SSS("SSS", 24000, 3.0F, 16);

    public final String label;
    public final int xp, extraHealth;
    public final float damage;

    Rank(String label, int xp, float damage, int extraHealth) {
        this.label = label;
        this.xp = xp;
        this.damage = damage;
        this.extraHealth = extraHealth;
    }

    public static Rank byIndex(int i) {
        return values()[Math.max(0, Math.min(values().length - 1, i))];
    }

    public static Rank byXp(int xp) {
        Rank result = C;
        for (Rank r : values()) if (xp >= r.xp) result = r;
        return result;
    }
}
