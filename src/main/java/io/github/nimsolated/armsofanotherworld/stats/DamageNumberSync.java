package io.github.nimsolated.armsofanotherworld.stats;

import io.github.nimsolated.armsofanotherworld.framework.hud.DamageNumberKind;
import io.github.nimsolated.armsofanotherworld.hud.Connections;
import io.github.nimsolated.armsofanotherworld.network.DamageNumberPayload;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tells a player how much damage of the mod's three types one of their hits dealt, so their client can float a number up
 * from the target. Only the player who caused the damage is told, and the amount is what was dealt after every reduction.
 */
public final class DamageNumberSync {

    /** Where a number goes once it is made. A step of its own so that a test can see what would be sent. */
    @FunctionalInterface
    public interface Deliverer {
        void deliver(ServerPlayer to, DamageNumberPayload number);
    }

    private static final Deliverer OVER_THE_NETWORK = (to, number) -> {
        if (Connections.canReceive(to, DamageNumberPayload.TYPE)) {
            PacketDistributor.sendToPlayer(to, number);
        }
    };

    private static volatile Deliverer deliverer = OVER_THE_NETWORK;

    private DamageNumberSync() {
    }

    /** For tests only: replaces where numbers go. Always put it back with {@link #useNetwork()}. */
    public static void useDeliverer(Deliverer replacement) {
        deliverer = replacement;
    }

    public static void useNetwork() {
        deliverer = OVER_THE_NETWORK;
    }

    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) {
            return;
        }
        DamageNumberPayload number = numberFor(event.getEntity(), event.getSource(), event.getNewDamage());
        if (number != null) {
            deliverer.deliver(attacker, number);
        }
    }

    /**
     * The number for a hit, or null when there is none to show: it is not one of the mod's damage types, nobody caused it,
     * the victim hurt themselves, or nothing was dealt.
     */
    @Nullable
    public static DamageNumberPayload numberFor(LivingEntity victim, DamageSource source, float dealt) {
        DamageNumberKind kind = kindOf(source);
        if (kind == null || !Float.isFinite(dealt) || dealt <= 0 || !(source.getEntity() instanceof ServerPlayer attacker) || attacker == victim) {
            return null;
        }
        // Just above the top of the target, where the eye expects it.
        return new DamageNumberPayload(victim.getX(), victim.getY() + victim.getBbHeight(), victim.getZ(), dealt, kind.id());
    }

    @Nullable
    private static DamageNumberKind kindOf(DamageSource source) {
        if (source.is(ModDamageTypes.WEAPON_DAMAGE_TYPES)) {
            return DamageNumberKind.WEAPON;
        }
        if (source.is(ModDamageTypes.OTHERWORLDLY_DAMAGE)) {
            return DamageNumberKind.OTHERWORLDLY;
        }
        if (source.is(ModDamageTypes.PURE_DAMAGE)) {
            return DamageNumberKind.PURE;
        }
        return null;
    }
}
