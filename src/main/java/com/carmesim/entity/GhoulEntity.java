package com.carmesim.entity;

import com.carmesim.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class GhoulEntity extends CarmesimMob {
    private static final EntityDataAccessor<Integer> KAGUNE =
            SynchedEntityData.defineId(GhoulEntity.class, EntityDataSerializers.INT);
    private static final int LONE = 0, GANG = 1, FRENZIED = 2;
    private int temper;
    /** 0 = comum; senão ordinal do segundo órgão + 1. */
    private int chimera;
    private long lastThreat = -1000;

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(KAGUNE, -1);
    }

    /** Índice da kagune à mostra, ou -1. */
    public int kagune() { return entityData.get(KAGUNE); }

    public GhoulEntity(EntityType<? extends GhoulEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(4, followFriend());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, e -> isEnemy(e) && wantsToHunt(e)));
    }

    /** Humanos, CCG e jogadores que não são ghouls. */
    @Override
    public boolean isEnemy(LivingEntity e) {
        if (e instanceof HumanEntity || e instanceof CcgEntity) return true;
        return e instanceof Player p && PlayerData.race(p) != Race.VORAX;
    }

    /** Solitários esperam ficar a sós; gangues precisam de companhia; frenéticos não esperam. */
    private boolean wantsToHunt(LivingEntity prey) {
        if (bond(prey) >= 50) return false;
        if (temper == FRENZIED) return true;
        if (temper == GANG) return gang().size() >= 2;
        return level().getEntitiesOfClass(LivingEntity.class, prey.getBoundingBox().inflate(12),
                e -> e != prey && e.isAlive()
                        && (e instanceof HumanEntity || e instanceof CcgEntity || e instanceof Player)).isEmpty();
    }

    private java.util.List<GhoulEntity> gang() {
        return level().getEntitiesOfClass(GhoulEntity.class, getBoundingBox().inflate(12),
                g -> g != this && g.isAlive() && g.temper == GANG);
    }

    public Organ organ() { return Organ.values()[power()]; }

    @javax.annotation.Nullable
    public Organ organ2() { return chimera == 0 ? null : Organ.byIndex(chimera - 1); }

    public void makeFrenzied() { temper = FRENZIED; }

    /** Disfarçado de humano até mostrar a kagune. */
    private String baseSkin() { return (kagune() >= 0 ? "ghoul_" : "human_") + variant(); }

    @Override
    protected String label() {
        return kagune() >= 0 ? "Ghoul " + firstName + " [" + rank().label + "]" : firstName;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("temper", temper);
        tag.putInt("chimera", chimera);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        temper = tag.getInt("temper");
        chimera = tag.getInt("chimera");
    }

    @Override
    protected void onSpawned() {
        int roll = random.nextInt(100);
        temper = roll < 40 ? LONE : roll < 75 ? GANG : FRENZIED;
        // 7% nascem quimeras
        if (random.nextInt(100) < 7) chimera = organ().partner(random).ordinal() + 1;
        applyLevel();
    }

    @Override
    protected void cast(int slot, Vec3 look, float mult) {
        int move = random.nextInt(com.carmesim.Moves.unlocked(rank()));
        Powers.ghoul(this, com.carmesim.Moves.source(organ(), organ2(), move), move, look, mult);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (getTarget() instanceof HumanEntity) lastThreat = level().getGameTime();
        // a kagune só aparece durante o combate
        int shown = getTarget() != null ? Organ.code(power(), chimera - 1) | kakujaLevel() << 8 : -1;
        if (shown != kagune()) {
            entityData.set(KAGUNE, shown);
            refreshName();
            if (shown >= 0) playSound(ModSounds.KAGUNE_OPEN.get(), 1F, 1F);
        }
        // a gangue ataca junta
        if (temper == GANG && tickCount % 20 == 0 && getTarget() != null) {
            for (GhoulEntity mate : gang()) if (mate.getTarget() == null) mate.setTarget(getTarget());
        }
        defendFriends();
        useSkills();
    }

    /** Verdadeiro se atacou um humano nos últimos 30 segundos. */
    public void setKagune(Organ first, Organ second) {
        setPower(first.ordinal());
        chimera = second.ordinal() + 1;
    }

    @Override
    public String skin() {
        if (role() >= com.carmesim.Gang.BOSS) return "chefe_" + com.carmesim.Gang.byIndex(role() - com.carmesim.Gang.BOSS).id;
        if (role() >= com.carmesim.Gang.MEMBER) {
            return "gangue_" + com.carmesim.Gang.byIndex(role() - com.carmesim.Gang.MEMBER).id + "_" + variant() % 4;
        }
        return baseSkin();
    }

    public int kakujaLevel() {
        return rank() == com.carmesim.Rank.SSS ? 2 : rank().ordinal() >= com.carmesim.Rank.S_PLUS.ordinal() ? 1 : 0;
    }

    public boolean threatenedHuman() { return level().getGameTime() - lastThreat < 600; }

    public void feed() { heal(10F); }

    @Override
    protected boolean shouldDespawnInPeaceful() { return !hasBonds(); }
}
