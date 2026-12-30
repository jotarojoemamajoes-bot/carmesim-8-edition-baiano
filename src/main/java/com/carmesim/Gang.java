package com.carmesim;

/** Gangues de ghouls. A ordem é salva no mundo: só acrescente no fim. */
public enum Gang {
    TERNOS("ternos", "Ternos Brancos", "Terno Branco", "Goro, o Carrasco", Organ.MACA, Organ.ARANHA),
    CORVOS("corvos", "Corvos Rubros", "Corvo Rubro", "Ravena, a Rainha Corvo", Organ.ASAS, Organ.ESPINHOS),
    RATOS("ratos", "Ratos do Esgoto", "Rato do Esgoto", "Moreira, o Rei Rato", Organ.ARANHA, Organ.CHICOTE),
    PUNHOS("punhos", "Punhos de Ferro", "Punho de Ferro", "Tonhão Bigorna", Organ.MACA, Organ.CARAPACA),
    SERPENTES("serpentes", "Serpentes de Jade", "Serpente de Jade", "Dona Jade", Organ.CHICOTE, Organ.CAUDA);

    /** Papéis dos mobs: membro = 10 + gangue, chefe = 20 + gangue. */
    public static final int MEMBER = 10, BOSS = 20;
    public final String id, label, member, boss;
    public final Organ first, second;

    Gang(String id, String label, String member, String boss, Organ first, Organ second) {
        this.id = id;
        this.label = label;
        this.member = member;
        this.boss = boss;
        this.first = first;
        this.second = second;
    }

    public static Gang byIndex(int i) { return values()[Math.floorMod(i, values().length)]; }
}
