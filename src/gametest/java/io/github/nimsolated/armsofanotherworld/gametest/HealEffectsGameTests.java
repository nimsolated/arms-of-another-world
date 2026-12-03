package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.stats.HealEffects;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The burst Life Steal and Otherworldly Vamp show when they heal: its kind and size, once a tick for each kind, and nothing for a heal
 * that heals nothing or for an ability's own drain. Each hit is on a fresh creeper, so no hit cooldown takes part.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HealEffectsGameTests {

    private static final String TEMPLATE = "empty";

    private HealEffectsGameTests() {
    }

    /** What {@link HealEffects} shows for {@code attacker} while {@code hits} run, as "KIND particles". */
    private static List<String> shownWhile(ServerPlayer attacker, Runnable hits) {
        List<String> shown = new ArrayList<>();
        // Other tests run on the same server at the same time, so only this attacker's bursts count.
        HealEffects.observe((healed, kind, particles) -> {
            if (healed == attacker) {
                shown.add(kind + " " + particles);
            }
        });
        try {
            hits.run();
        } finally {
            HealEffects.stopObserving();
        }
        return shown;
    }

    private static void hit(GameTestHelper helper, ServerPlayer attacker, ResourceKey<DamageType> type, float amount, int x, int z) {
        spawnAt(helper, EntityType.CREEPER, x, z).hurt(ModDamageTypes.source(helper.getLevel(), type, attacker), amount);
    }

    @GameTest(template = TEMPLATE)
    public static void lifeStealAndVampShowOneBurstATickForEachKindSizedByTheHeal(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        attacker.setHealth(5f);
        List<String> shown = shownWhile(attacker, () -> {
            // No stat, no burst.
            hit(helper, attacker, ModDamageTypes.WEAPON_DAMAGE, 3f, 0, 2);
            attacker.getAttribute(ModAttributes.LIFE_STEAL).setBaseValue(50);
            // Heals 1.5: 3 particles. The second hit of the same tick, as in a sweep, shows nothing more.
            hit(helper, attacker, ModDamageTypes.WEAPON_DAMAGE, 3f, 1, 2);
            hit(helper, attacker, ModDamageTypes.WEAPON_DAMAGE, 3f, 2, 2);
            attacker.getAttribute(ModAttributes.OTHERWORLDLY_VAMP).setBaseValue(100);
            // Another kind in the same tick shows: heals 4, so 8 particles.
            hit(helper, attacker, ModDamageTypes.OTHERWORLDLY_DAMAGE, 4f, 0, 3);
        });
        helper.assertValueEqual(shown, List.of("LIFE_STEAL 3", "OTHERWORLDLY_VAMP 8"), "the bursts of the first tick");

        helper.runAfterDelay(1, () -> {
            attacker.setHealth(5f);
            // The next tick shows again, and a big heal (10) is capped at 12 particles.
            List<String> next = shownWhile(attacker, () -> hit(helper, attacker, ModDamageTypes.OTHERWORLDLY_DAMAGE, 10f, 1, 3));
            helper.assertValueEqual(next, List.of("OTHERWORLDLY_VAMP 12"), "the burst of the next tick");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void aFullHealthAttackerAndBloodSiphonsOwnDrainShowNoBurst(GameTestHelper helper) {
        ServerPlayer full = attackerFacingSouth(helper);
        full.getAttribute(ModAttributes.LIFE_STEAL).setBaseValue(100);
        helper.assertValueEqual(shownWhile(full, () -> hit(helper, full, ModDamageTypes.WEAPON_DAMAGE, 3f, 0, 2)), List.of(),
                "a heal at full health heals nothing, so it shows nothing");

        ServerPlayer reaper = attackerFacingSouth(helper);
        reaper.setHealth(5f);
        spawnAt(helper, EntityType.CREEPER, 0, 4);
        helper.assertValueEqual(shownWhile(reaper, () -> {
            ReaperAbilities.cast(reaper, 1, 0);
            BloodSiphonCast.tick(reaper, 20);
        }), List.of(), "Blood Siphon's own heal has effects of its own, so without Vamp it shows no burst");
        helper.succeed();
    }
}
