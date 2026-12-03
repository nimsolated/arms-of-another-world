package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWounds;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperCombat;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import java.util.Map;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Life Steal and Otherworldly Vamp: the attacker heals a share of every hit of the matching damage type, after
 * resistance. The attacker starts at 10 health so that every heal shows; a combo's first hit is 6 Weapon Damage.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LifeStealGameTests {

    private static final String TEMPLATE = "empty";
    private static final float START_HEALTH = 10f;
    private static final double LEVEL_0_DRAIN = 1.1875;
    private static final double TOLERANCE = 1e-3;

    private LifeStealGameTests() {
    }

    private static ServerPlayer woundedAttacker(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        attacker.setHealth(START_HEALTH);
        return attacker;
    }

    private static void healed(GameTestHelper helper, ServerPlayer attacker, double expected, String what) {
        double actual = attacker.getHealth() - START_HEALTH;
        helper.assertTrue(Math.abs(actual - expected) < TOLERANCE, what + ": expected to heal " + expected + " but healed " + actual);
    }

    @GameTest(template = TEMPLATE)
    public static void lifeStealHealsItsShareOfTheWeaponDamageAfterResistance(GameTestHelper helper) {
        ServerPlayer attacker = woundedAttacker(helper);
        attacker.getAttribute(ModAttributes.LIFE_STEAL).setBaseValue(50);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        target.getAttribute(ModAttributes.WEAPON_RESISTANCE).setBaseValue(100);

        ReaperCombat.comboHit(attacker, target, 0);

        healed(helper, attacker, 1.5, "50% of the 3 dealt through 100 Weapon Resistance");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aBleedTickHealsThroughLifeStealToo(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        ReaperCombat.comboHit(attacker, target, 0);
        attacker.getAttribute(ModAttributes.LIFE_STEAL).setBaseValue(100);
        attacker.setHealth(START_HEALTH);

        DeepWounds.tick(target, 20, Map.<UUID, ServerPlayer>of(attacker.getUUID(), attacker)::get);

        healed(helper, attacker, 1.5, "all of the 1.5 bleed tick");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void vampHealsOnlyFromOtherworldlyDamageAndLifeStealOnlyFromWeaponDamage(GameTestHelper helper) {
        ServerPlayer attacker = woundedAttacker(helper);
        attacker.getAttribute(ModAttributes.OTHERWORLDLY_VAMP).setBaseValue(100);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        ReaperCombat.comboHit(attacker, target, 0);
        healed(helper, attacker, 0, "Vamp heals nothing from Weapon Damage");

        target.hurt(ModDamageTypes.source(helper.getLevel(), ModDamageTypes.OTHERWORLDLY_DAMAGE, attacker), 4f);
        healed(helper, attacker, 4, "but all of an Otherworldly hit");

        attacker.getAttribute(ModAttributes.OTHERWORLDLY_VAMP).setBaseValue(0);
        attacker.getAttribute(ModAttributes.LIFE_STEAL).setBaseValue(100);
        target.hurt(ModDamageTypes.source(helper.getLevel(), ModDamageTypes.OTHERWORLDLY_DAMAGE, attacker), 2f);
        healed(helper, attacker, 4, "and Life Steal heals nothing from Otherworldly Damage");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pureDamageAndHurtingYourselfHealNothing(GameTestHelper helper) {
        ServerPlayer attacker = woundedAttacker(helper);
        attacker.getAttribute(ModAttributes.LIFE_STEAL).setBaseValue(100);
        attacker.getAttribute(ModAttributes.OTHERWORLDLY_VAMP).setBaseValue(100);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        target.hurt(ModDamageTypes.source(helper.getLevel(), ModDamageTypes.PURE_DAMAGE, attacker), 5f);
        healed(helper, attacker, 0, "Pure Damage");

        // A mob, because the test server's PvP rule stops a player's own hit on a player before any damage event.
        Mob self = spawnAt(helper, EntityType.CREEPER, 2, 2);
        self.getAttribute(ModAttributes.LIFE_STEAL).setBaseValue(100);
        self.hurt(ModDamageTypes.source(helper.getLevel(), ModDamageTypes.WEAPON_DAMAGE, self), 4f);
        helper.assertTrue(Math.abs(self.getHealth() - (ReaperCombatGameTests.HEALTH - 4)) < TOLERANCE,
                "something hurting itself loses it all: " + self.getHealth());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void absorbedDamageAndOverkillCountTowardTheHeal(GameTestHelper helper) {
        ServerPlayer attacker = woundedAttacker(helper);
        attacker.getAttribute(ModAttributes.LIFE_STEAL).setBaseValue(100);
        Mob shielded = spawnAt(helper, EntityType.CREEPER, 0, 2);
        shielded.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(4);
        shielded.setAbsorptionAmount(4);

        ReaperCombat.comboHit(attacker, shielded, 0);
        helper.assertTrue(shielded.getAbsorptionAmount() == 0, "the absorption took part of the hit");
        healed(helper, attacker, 6, "the 4 absorbed and the 2 through");
        // Gone, so the second swing below hits only its own target.
        shielded.discard();

        ServerPlayer second = woundedAttacker(helper);
        second.getAttribute(ModAttributes.LIFE_STEAL).setBaseValue(100);
        Mob nearlyDead = spawnAt(helper, EntityType.CREEPER, 0, 2);
        nearlyDead.setHealth(1f);
        ReaperCombat.comboHit(second, nearlyDead, 0);
        helper.assertTrue(!nearlyDead.isAlive(), "the hit kills");
        healed(helper, second, 6, "and heals the whole 6, not the 1 that was left");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void bloodSiphonHealsWhatItDealtPlusTheVamp(GameTestHelper helper) {
        ServerPlayer reaper = woundedAttacker(helper);
        reaper.getAttribute(ModAttributes.OTHERWORLDLY_VAMP).setBaseValue(50);
        spawnAt(helper, EntityType.CREEPER, 0, 4);

        ReaperAbilities.cast(reaper, 1, 0);
        BloodSiphonCast.tick(reaper, 20);

        healed(helper, reaper, LEVEL_0_DRAIN * 1.5, "150% of the drain");
        helper.succeed();
    }
}
