package com.carmesim;

import com.carmesim.entity.CarmesimMob;
import com.carmesim.entity.NpcEntity;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/** Executa os ataques de jogadores e mobs: um modelo 3D por ataque e poucas partículas. */
public final class Powers {
    public static void ghoul(LivingEntity user, Organ organ, int index, Vec3 look, float mult) {
        use(user, organ, index, look, mult, 100 + organ.ordinal() * 10 + index + 1);
        finish(user, ModSounds.KAGUNE_HIT.get());
    }

    public static void ccg(LivingEntity user, Weapon weapon, int index, Vec3 look, float mult) {
        use(user, Moves.style(weapon), index, look, mult, 300 + weapon.ordinal() * 10 + index + 1);
        finish(user, ModSounds.QUINQUE_HIT.get());
    }

    private static void use(LivingEntity u, Organ organ, int i, Vec3 look, float mult, int model) {
        float damage = Moves.DAMAGE[i] * mult;
        double range = 5 + i * 0.6;
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        Vec3 feet = u.position().add(0, 0.15, 0);
        Vec3 eye = u.getEyePosition().add(0, -0.4, 0);
        switch (Moves.get(organ, i).pattern()) {
            case CONE -> {
                show(u, model, feet.add(0, 1, 0).add(flat.scale(range / 2)), flat, range / 2.4);
                for (LivingEntity e : cone(u, look, range, 0.6)) hit(u, organ, e, damage, 0.6);
            }
            case THRUST -> {
                double far = range * 2;
                show(u, model, eye.add(look.scale(far / 2)), look, far / 2.6);
                for (LivingEntity e : cone(u, look, far, 0.96)) hit(u, organ, e, damage * 1.1F, 0.5);
                trail(u, organ, eye, look, far);
            }
            case VOLLEY -> {
                double far = range * 1.6;
                show(u, model, eye.add(look.scale(far / 2)), look, far / 2.6);
                for (LivingEntity e : cone(u, look, far, 0.85)) hit(u, organ, e, damage, 0.4);
                for (int a = -1; a <= 1; a++) trail(u, organ, eye, look.yRot(a * 0.4F), far);
            }
            case NOVA -> {
                show(u, model, feet.add(0, 0.8, 0), flat, range / 2.4);
                for (LivingEntity e : around(u, u.position(), range)) hit(u, organ, e, damage, 1.0);
                circle(u, organ, range);
            }
            case SLAM -> {
                show(u, model, feet.add(0, 0.5, 0), flat, range / 2.4);
                for (LivingEntity e : around(u, u.position(), range)) {
                    hit(u, organ, e, damage, 1.2);
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.6, 0));
                    e.hurtMarked = true;
                }
                circle(u, organ, range);
            }
            case DASH -> {
                show(u, model, feet.add(0, 0.9, 0), flat, 1.6 + i * 0.2);
                for (LivingEntity e : cone(u, look, range + 1, 0.8)) hit(u, organ, e, damage, 0.8);
                u.setDeltaMovement(look.x * 1.4, 0.35, look.z * 1.4);
                u.hurtMarked = true;
                trail(u, organ, eye, look, range);
            }
            case RAIN -> {
                Vec3 point = u instanceof Mob m && m.getTarget() != null ? m.getTarget().position()
                        : u.pick(16, 1F, false).getLocation();
                show(u, model, point.add(0, 1.6, 0), flat, 2.2);
                for (LivingEntity e : around(u, point, 4.5)) hit(u, organ, e, damage, 0.3);
                particles(u, organ, point.add(0, 2, 0), 30, 2.0);
            }
            case PULL -> {
                double far = range * 1.8;
                show(u, model, eye.add(look.scale(far / 2)), look, far / 2.8);
                for (LivingEntity e : cone(u, look, far, 0.9)) {
                    hit(u, organ, e, damage * 0.7F, 0);
                    Vec3 pull = u.position().subtract(e.position()).normalize().scale(1.3);
                    e.setDeltaMovement(pull.x, 0.4, pull.z);
                    e.hurtMarked = true;
                }
                trail(u, organ, eye, look, far);
            }
            case GUARD -> {
                u.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 2));
                show(u, model, feet.add(0, 0.9, 0), flat, 1.3);
                for (LivingEntity e : around(u, u.position(), 3)) hit(u, organ, e, damage * 0.5F, 1.2);
                particles(u, organ, u.position().add(0, 1, 0), 20, 0.7);
            }
        }
    }

    private static void show(LivingEntity u, int model, Vec3 at, Vec3 look, double scale) {
        float s = (float) scale;
        Fx.model((ServerLevel) u.level(), at, look, model, s, s, s, 12);
    }

    private static ParticleOptions particle(Organ organ) {
        return switch (organ) {
            case LAMINA -> ParticleTypes.ENCHANTED_HIT;
            case CHICOTE -> ParticleTypes.DAMAGE_INDICATOR;
            case ESPINHOS -> ParticleTypes.END_ROD;
            case CARAPACA -> ParticleTypes.CRIT;
            case CAUDA -> ParticleTypes.SMOKE;
            case ASAS -> ParticleTypes.FLAME;
            case ARANHA -> ParticleTypes.SOUL;
            case MACA -> ParticleTypes.POOF;
        };
    }

    private static void particles(LivingEntity u, Organ organ, Vec3 at, int count, double spread) {
        ((ServerLevel) u.level()).sendParticles(particle(organ), at.x, at.y, at.z, count, spread, spread * 0.4, spread, 0.02);
    }

    private static void trail(LivingEntity u, Organ organ, Vec3 from, Vec3 dir, double range) {
        for (double d = 1.5; d <= range; d += 1.5) particles(u, organ, from.add(dir.scale(d)), 1, 0.05);
    }

    private static void circle(LivingEntity u, Organ organ, double radius) {
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16;
            particles(u, organ, u.position().add(Math.cos(a) * radius, 0.4, Math.sin(a) * radius), 1, 0.1);
        }
    }

    private static void finish(LivingEntity user, SoundEvent sound) {
        user.swing(InteractionHand.MAIN_HAND, true);
        user.level().playSound(null, user.blockPosition(), sound, SoundSource.PLAYERS, 1F, 1F);
    }

    private static boolean canHit(LivingEntity user, LivingEntity e) {
        if (e instanceof NpcEntity || user.isAlliedTo(e)) return false;
        // mobs só ferem inimigos; jogadores ferem qualquer um (respeitando o PvP)
        if (user instanceof CarmesimMob mob) return mob.isEnemy(e) || mob.getTarget() == e;
        if (user instanceof Player p && e instanceof Player other) return p.canHarmPlayer(other);
        return true;
    }

    private static List<LivingEntity> around(LivingEntity u, Vec3 center, double radius) {
        var box = new net.minecraft.world.phys.AABB(center, center).inflate(radius);
        return u.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != u && e.isAlive() && e.position().distanceTo(center) <= radius && canHit(u, e) && u.hasLineOfSight(e));
    }

    private static List<LivingEntity> cone(LivingEntity u, Vec3 look, double range, double minDot) {
        return around(u, u.position(), range).stream()
                .filter(e -> e.getBoundingBox().getCenter().subtract(u.getEyePosition()).normalize().dot(look) >= minDot)
                .toList();
    }

    private static void hit(LivingEntity u, Organ organ, LivingEntity target, float damage, double knockback) {
        var source = u instanceof Player p ? u.damageSources().playerAttack(p) : u.damageSources().mobAttack(u);
        if (!target.hurt(source, damage)) return;
        if (organ == Organ.MACA) knockback *= 1.5;
        if (knockback > 0) target.knockback(knockback, u.getX() - target.getX(), u.getZ() - target.getZ());
        if (organ == Organ.ASAS) target.setSecondsOnFire(3);
        if (organ == Organ.ARANHA) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
        particles(u, organ, target.getBoundingBox().getCenter(), 6, 0.3);
    }
}
