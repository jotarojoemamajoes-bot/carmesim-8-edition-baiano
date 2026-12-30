package com.carmesim;

public final class ClientState {
    public static Race race = Race.NENHUMA;
    public static Organ organ = Organ.LAMINA;
    public static int energy = 0, xp = 0, ccg = 0, mission = 0, done = 0, goal = 0, money = 0, half = 0;

    public static int cd1 = 0, sel = 0;
    public static int rc = 1000, control = 100, kakuja = 0;
    public static boolean frenzy = false;
    @javax.annotation.Nullable
    public static Organ organ2 = null;
    /** Kagune visível de cada jogador, pelo id da entidade. */
    public static final java.util.Map<Integer, Integer> KAGUNE = new java.util.HashMap<>();

    /** {perdidas, próteses} por id de entidade. */
    public static final java.util.Map<Integer, int[]> BODY = new java.util.HashMap<>();

    public static void body(Net.BodyState m) {
        BODY.put(m.entity(), new int[]{m.lost(), m.prosthetic()});
    }

    public static int[] bodyOf(int id) {
        return BODY.getOrDefault(id, new int[]{0, 0});
    }

    public static void kagune(Net.Kagune m) {
        KAGUNE.put(m.entity(), m.organ());
    }

    public static void apply(Net.Sync m) {
        race = Race.values()[m.race()];
        organ = Organ.byIndex(m.organ() & 15);
        organ2 = (m.organ() >> 4 & 15) == 0 ? null : Organ.byIndex((m.organ() >> 4 & 15) - 1);
        energy = m.energy();
        xp = m.xp();
        ccg = m.ccg();
        mission = m.mission();
        done = m.done();
        goal = m.goal();
        money = m.money();
        half = m.half();
        cd1 = m.cd1();
        sel = m.cd2();
        rc = m.rc();
        control = m.control();
        kakuja = m.kakuja();
        frenzy = m.frenzy() == 1;
    }
}
