package io.github.nimsolated.armsofanotherworld.gametest;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.stats.DamageNumberKind;
import io.github.nimsolated.armsofanotherworld.network.DamageNumberPayload;
import io.github.nimsolated.armsofanotherworld.stats.DamageNumberSync;
import io.github.nimsolated.armsofanotherworld.stats.HealthRegeneration;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Each test hurts a pig and reads how much health it lost. A pig because it neither burns in daylight nor needs a
 * target, and one with 100 health so no hit kills it. Tests that prove a defence is skipped also hurt an identical pig
 * with vanilla damage as a control, so a pass cannot come from a defence that never worked.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DamageTypeGameTests {

    private static final String TEMPLATE = "empty";
    private static final float HEALTH = 100f;
    private static final float HIT = 10f;
    private static final double TOLERANCE = 1e-3;
    /** Armor is added to an entity's attributes on its next tick, so armor tests wait this many ticks. */
    private static final long EQUIPMENT_SETTLE_TICKS = 2L;
    private static final List<ResourceKey<DamageType>> MOD_TYPES = List.of(
            ModDamageTypes.WEAPON_DAMAGE, ModDamageTypes.OTHERWORLDLY_DAMAGE, ModDamageTypes.PURE_DAMAGE, ModDamageTypes.BLEED_DAMAGE);

    private DamageTypeGameTests() {
    }

    private static Pig spawnPig(GameTestHelper helper) {
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, 1, 1, 1);
        GameTestSupport.assertInsideTheTestArea(helper, pig);
        pig.setNoGravity(true);
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        pig.setHealth(HEALTH);
        return pig;
    }

    private static Pig spawnArmoredPig(GameTestHelper helper) {
        Pig pig = spawnPig(helper);
        Holder<Enchantment> protection =
                helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.PROTECTION);
        for (var entry : List.of(
                java.util.Map.entry(EquipmentSlot.HEAD, Items.NETHERITE_HELMET),
                java.util.Map.entry(EquipmentSlot.CHEST, Items.NETHERITE_CHESTPLATE),
                java.util.Map.entry(EquipmentSlot.LEGS, Items.NETHERITE_LEGGINGS),
                java.util.Map.entry(EquipmentSlot.FEET, Items.NETHERITE_BOOTS))) {
            ItemStack piece = new ItemStack(entry.getValue());
            piece.enchant(protection, 4);
            pig.setItemSlot(entry.getKey(), piece);
        }
        return pig;
    }

    /** The attribute caps absorption and defaults to 0, so without raising it {@code setAbsorptionAmount} does nothing. */
    private static void giveAbsorption(LivingEntity entity, float amount) {
        entity.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(amount);
        entity.setAbsorptionAmount(amount);
    }

    private static void setStat(LivingEntity entity, Holder<Attribute> attribute, double value) {
        entity.getAttribute(attribute).setBaseValue(value);
    }

    private static double healthLost(LivingEntity entity) {
        return HEALTH - entity.getHealth();
    }

    private static void expectLost(GameTestHelper helper, LivingEntity entity, double expected, String what) {
        double actual = healthLost(entity);
        helper.assertTrue(Math.abs(actual - expected) < TOLERANCE, what + ": expected to lose " + expected + " but lost " + actual);
    }

    private static DamageSource modSource(GameTestHelper helper, ResourceKey<DamageType> type) {
        return ModDamageTypes.source(helper.getLevel(), type);
    }

    @GameTest(template = TEMPLATE)
    public static void everyLivingEntityHasTheStatsWithTheirDefaultsAndLimits(GameTestHelper helper) {
        Pig pig = spawnPig(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        // Each stat with its default, its lowest and its highest value, as GDD section 1 lists them.
        List<StatLimits> stats = List.of(
                new StatLimits(ModAttributes.OTHERWORLDLY_POWER, 0, 0, 10_000),
                new StatLimits(ModAttributes.WEAPON_POWER, 0, 0, 10_000),
                new StatLimits(ModAttributes.WEAPON_RESISTANCE, 0, -1_000, 10_000),
                new StatLimits(ModAttributes.OTHERWORLDLY_RESISTANCE, 0, -1_000, 10_000),
                new StatLimits(ModAttributes.ATTACK_SPEED, 0, -90, 1_000),
                new StatLimits(ModAttributes.COOLDOWN_FACTOR, 1, 0.01, 1),
                new StatLimits(ModAttributes.HEALTH_REGENERATION, 0, 0, 1_000),
                new StatLimits(ModAttributes.LIFE_STEAL, 0, 0, 1_000),
                new StatLimits(ModAttributes.OTHERWORLDLY_VAMP, 0, 0, 1_000),
                new StatLimits(ModAttributes.WEAPON_PENETRATION_FLAT, 0, 0, 10_000),
                new StatLimits(ModAttributes.WEAPON_PENETRATION_PERCENT, 0, 0, 100),
                new StatLimits(ModAttributes.OTHERWORLDLY_PENETRATION_FLAT, 0, 0, 10_000),
                new StatLimits(ModAttributes.OTHERWORLDLY_PENETRATION_PERCENT, 0, 0, 100),
                new StatLimits(ModAttributes.CRITICAL_CHANCE, 0, 0, 100),
                new StatLimits(ModAttributes.CRITICAL_DAMAGE, 200, 100, 1_000));
        for (LivingEntity entity : List.of(pig, player)) {
            for (StatLimits stat : stats) {
                String name = stat.attribute().getRegisteredName();
                helper.assertTrue(entity.getAttribute(stat.attribute()) != null, entity.getType() + " has no " + name);
                helper.assertTrue(entity.getAttributeValue(stat.attribute()) == stat.defaultValue(),
                        entity.getType() + " does not start " + name + " at " + stat.defaultValue());
            }
        }

        for (StatLimits stat : stats) {
            String name = stat.attribute().getRegisteredName();
            setStat(pig, stat.attribute(), stat.highest() * 2 + 1_000);
            helper.assertTrue(pig.getAttributeValue(stat.attribute()) == stat.highest(), name + " must stop at " + stat.highest());
            setStat(pig, stat.attribute(), -20_000);
            helper.assertTrue(pig.getAttributeValue(stat.attribute()) == stat.lowest(), name + " must stop at " + stat.lowest());
        }
        helper.succeed();
    }

    private record StatLimits(Holder<Attribute> attribute, double defaultValue, double lowest, double highest) {
    }

    @GameTest(template = TEMPLATE)
    public static void penetrationLowersAPositiveResistancePercentFirstThenFlat(GameTestHelper helper) {
        Pig attacker = spawnPig(helper);
        setStat(attacker, ModAttributes.WEAPON_PENETRATION_PERCENT, 30);
        setStat(attacker, ModAttributes.WEAPON_PENETRATION_FLAT, 20);
        setStat(attacker, ModAttributes.OTHERWORLDLY_PENETRATION_PERCENT, 50);

        // 100 Weapon Resistance becomes 100 * 0.7 - 20 = 50, so a hit of 10 deals 10 * 100 / 150.
        Pig weaponTarget = spawnPig(helper);
        setStat(weaponTarget, ModAttributes.WEAPON_RESISTANCE, 100);
        weaponTarget.hurt(ModDamageTypes.source(helper.getLevel(), ModDamageTypes.WEAPON_DAMAGE, attacker), HIT);
        expectLost(helper, weaponTarget, 10.0 * 100.0 / 150.0, "weapon damage through 30% and 20 penetration");

        // The same 50 left of 100 Otherworldly Resistance, from the other pair of stats only.
        Pig otherworldlyTarget = spawnPig(helper);
        setStat(otherworldlyTarget, ModAttributes.OTHERWORLDLY_RESISTANCE, 100);
        otherworldlyTarget.hurt(ModDamageTypes.source(helper.getLevel(), ModDamageTypes.OTHERWORLDLY_DAMAGE, attacker), HIT);
        expectLost(helper, otherworldlyTarget, 10.0 * 100.0 / 150.0, "otherworldly damage through 50% penetration");

        // A bleed is Weapon Damage too, so Weapon Penetration counts for it.
        Pig bleedTarget = spawnPig(helper);
        setStat(bleedTarget, ModAttributes.WEAPON_RESISTANCE, 100);
        bleedTarget.hurt(ModDamageTypes.source(helper.getLevel(), ModDamageTypes.BLEED_DAMAGE, attacker), HIT);
        expectLost(helper, bleedTarget, 10.0 * 100.0 / 150.0, "a bleed through weapon penetration");

        // More penetration than resistance stops at 0 resistance, never below it.
        setStat(attacker, ModAttributes.WEAPON_PENETRATION_FLAT, 500);
        Pig overpenetrated = spawnPig(helper);
        setStat(overpenetrated, ModAttributes.WEAPON_RESISTANCE, 100);
        overpenetrated.hurt(ModDamageTypes.source(helper.getLevel(), ModDamageTypes.WEAPON_DAMAGE, attacker), HIT);
        expectLost(helper, overpenetrated, HIT, "resistance can be ignored down to 0 but not below");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void penetrationNeverTouchesANegativeResistanceOrAHitWithNoAttacker(GameTestHelper helper) {
        Pig attacker = spawnPig(helper);
        setStat(attacker, ModAttributes.WEAPON_PENETRATION_PERCENT, 100);
        setStat(attacker, ModAttributes.WEAPON_PENETRATION_FLAT, 50);

        // -50 resistance takes 40/3 from a hit of 10 with or without penetration.
        Pig weak = spawnPig(helper);
        setStat(weak, ModAttributes.WEAPON_RESISTANCE, -50);
        weak.hurt(ModDamageTypes.source(helper.getLevel(), ModDamageTypes.WEAPON_DAMAGE, attacker), HIT);
        expectLost(helper, weak, 40.0 / 3.0, "penetration against negative resistance");

        // No attacker means no penetration: 100 resistance halves the hit.
        Pig unattributed = spawnPig(helper);
        setStat(unattributed, ModAttributes.WEAPON_RESISTANCE, 100);
        unattributed.hurt(modSource(helper, ModDamageTypes.WEAPON_DAMAGE), HIT);
        expectLost(helper, unattributed, HIT / 2.0, "a hit with no attacker");

        // Otherworldly Penetration does nothing for Weapon Damage: the attacker has none of it.
        Pig wrongKind = spawnPig(helper);
        setStat(wrongKind, ModAttributes.OTHERWORLDLY_RESISTANCE, 100);
        wrongKind.hurt(ModDamageTypes.source(helper.getLevel(), ModDamageTypes.OTHERWORLDLY_DAMAGE, attacker), HIT);
        expectLost(helper, wrongKind, HIT / 2.0, "weapon penetration against otherworldly damage");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void healthRegenerationHealsItsAmountEachSecondAndStopsAtFullHealth(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.hurtablePlayer(helper);
        float max = player.getMaxHealth();
        player.setHealth(10f);

        // At the default of 0 nothing heals.
        HealthRegeneration.regenerate(player);
        helper.assertTrue(player.getHealth() == 10f, "0 regeneration healed " + (player.getHealth() - 10f));

        setStat(player, ModAttributes.HEALTH_REGENERATION, 2);
        HealthRegeneration.regenerate(player);
        helper.assertTrue(player.getHealth() == 12f, "2 regeneration should heal 2 per second, health is " + player.getHealth());

        // The tick only heals on whole seconds of the player's life.
        player.tickCount = 1;
        HealthRegeneration.onEntityTick(new EntityTickEvent.Post(player));
        helper.assertTrue(player.getHealth() == 12f, "healed between seconds");
        player.tickCount = 20;
        HealthRegeneration.onEntityTick(new EntityTickEvent.Post(player));
        helper.assertTrue(player.getHealth() == 14f, "did not heal on the second, health is " + player.getHealth());

        for (int second = 0; second < 10; second++) {
            HealthRegeneration.regenerate(player);
        }
        helper.assertTrue(player.getHealth() == max, "regeneration must stop at full health, health is " + player.getHealth());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void healthRegenerationHealsAMobAsItTicksInTheWorld(GameTestHelper helper) {
        Pig pig = spawnPig(helper);
        Pig without = spawnPig(helper);
        setStat(pig, ModAttributes.HEALTH_REGENERATION, 2);
        pig.setHealth(2f);
        without.setHealth(2f);
        // A pig has no regeneration of its own, so any healing within the next second and a half is the stat's.
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(pig.getHealth() == 4f, "a pig with 2 regeneration should have healed 2 once, health is " + pig.getHealth());
            helper.assertTrue(without.getHealth() == 2f, "a pig without regeneration healed to " + without.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void weaponDamageIsReducedByWeaponResistanceAndNothingElse(GameTestHelper helper) {
        // Resistance, then the damage a hit of 10 should deal: the League table, including the negative branch.
        double[][] cases = {{0, 10}, {100, 5}, {200, 10.0 / 3.0}, {-50, 40.0 / 3.0}};
        for (double[] testCase : cases) {
            Pig pig = spawnPig(helper);
            setStat(pig, ModAttributes.WEAPON_RESISTANCE, testCase[0]);
            setStat(pig, ModAttributes.OTHERWORLDLY_RESISTANCE, 500);
            pig.hurt(modSource(helper, ModDamageTypes.WEAPON_DAMAGE), HIT);
            expectLost(helper, pig, testCase[1], "weapon damage against " + testCase[0] + " resistance");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theBleedIsWeaponDamageSoWeaponResistanceReducesItAndOtherworldlyResistanceDoesNot(GameTestHelper helper) {
        Pig weaponResistant = spawnPig(helper);
        setStat(weaponResistant, ModAttributes.WEAPON_RESISTANCE, 100);
        weaponResistant.hurt(modSource(helper, ModDamageTypes.BLEED_DAMAGE), HIT);
        expectLost(helper, weaponResistant, 5, "100 Weapon Resistance halves the bleed");

        Pig otherworldlyResistant = spawnPig(helper);
        setStat(otherworldlyResistant, ModAttributes.OTHERWORLDLY_RESISTANCE, 100);
        otherworldlyResistant.hurt(modSource(helper, ModDamageTypes.BLEED_DAMAGE), HIT);
        expectLost(helper, otherworldlyResistant, HIT, "Otherworldly Resistance does not touch the bleed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theBleedCountsAsWeaponDamageInTheTagAndTheNumberButOtherworldlyDamageDoesNot(GameTestHelper helper) {
        DamageSource bleed = modSource(helper, ModDamageTypes.BLEED_DAMAGE);
        helper.assertTrue(bleed.is(ModDamageTypes.WEAPON_DAMAGE_TYPES), "the bleed is in the Weapon Damage tag");
        helper.assertTrue(modSource(helper, ModDamageTypes.WEAPON_DAMAGE).is(ModDamageTypes.WEAPON_DAMAGE_TYPES), "and so is a hit");
        helper.assertTrue(!modSource(helper, ModDamageTypes.OTHERWORLDLY_DAMAGE).is(ModDamageTypes.WEAPON_DAMAGE_TYPES), "Otherworldly Damage is not");

        ServerPlayer attacker = GameTestSupport.fakePlayer(helper);
        Pig pig = spawnPig(helper);
        DamageNumberPayload number = DamageNumberSync.numberFor(pig, ModDamageTypes.source(helper.getLevel(), ModDamageTypes.BLEED_DAMAGE, attacker), 5f);
        helper.assertTrue(number != null && number.kind() == DamageNumberKind.WEAPON.id(), "the bleed's number is the Weapon color");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theBleedHasNoKnockbackAndAHitHas(GameTestHelper helper) {
        helper.assertTrue(modSource(helper, ModDamageTypes.BLEED_DAMAGE).is(DamageTypeTags.NO_KNOCKBACK), "the bleed does not push");
        helper.assertTrue(!modSource(helper, ModDamageTypes.WEAPON_DAMAGE).is(DamageTypeTags.NO_KNOCKBACK), "a weapon hit does");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void otherworldlyDamageIsReducedByOtherworldlyResistanceAndNothingElse(GameTestHelper helper) {
        for (double resistance : new double[] {0, 100, 200}) {
            Pig pig = spawnPig(helper);
            setStat(pig, ModAttributes.OTHERWORLDLY_RESISTANCE, resistance);
            setStat(pig, ModAttributes.WEAPON_RESISTANCE, 500);
            pig.hurt(modSource(helper, ModDamageTypes.OTHERWORLDLY_DAMAGE), HIT);
            expectLost(helper, pig, HIT * 100.0 / (100.0 + resistance), "otherworldly damage against " + resistance);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pureDamageIgnoresEveryResistance(GameTestHelper helper) {
        Pig pig = spawnPig(helper);
        setStat(pig, ModAttributes.WEAPON_RESISTANCE, 1_000);
        setStat(pig, ModAttributes.OTHERWORLDLY_RESISTANCE, 1_000);
        pig.hurt(modSource(helper, ModDamageTypes.PURE_DAMAGE), HIT);
        expectLost(helper, pig, HIT, "pure damage");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void vanillaDamageIgnoresTheNewResistances(GameTestHelper helper) {
        Pig pig = spawnPig(helper);
        setStat(pig, ModAttributes.WEAPON_RESISTANCE, 1_000);
        setStat(pig, ModAttributes.OTHERWORLDLY_RESISTANCE, 1_000);
        pig.hurt(helper.getLevel().damageSources().generic(), HIT);
        expectLost(helper, pig, HIT, "vanilla damage");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void armorAndProtectionDoNotReduceTheThreeTypesAndTakeNoDurabilityLoss(GameTestHelper helper) {
        Pig control = spawnArmoredPig(helper);
        List<Pig> armored = MOD_TYPES.stream().map(type -> spawnArmoredPig(helper)).toList();

        helper.runAfterDelay(EQUIPMENT_SETTLE_TICKS, () -> {
            control.hurt(helper.getLevel().damageSources().generic(), HIT);
            helper.assertTrue(healthLost(control) < HIT / 2, "the control pig's armor should cut vanilla damage a lot, lost " + healthLost(control));

            for (int i = 0; i < MOD_TYPES.size(); i++) {
                Pig pig = armored.get(i);
                pig.hurt(modSource(helper, MOD_TYPES.get(i)), HIT);
                expectLost(helper, pig, HIT, MOD_TYPES.get(i).location() + " through netherite armor with Protection IV");
                for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
                    helper.assertTrue(pig.getItemBySlot(slot).getDamageValue() == 0, "armor in slot " + slot + " lost durability");
                }
            }
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void theResistanceEffectDoesNotReduceTheThreeTypes(GameTestHelper helper) {
        Pig control = spawnPig(helper);
        control.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 3));
        control.hurt(helper.getLevel().damageSources().generic(), HIT);
        helper.assertTrue(healthLost(control) < HIT / 2, "Resistance IV should cut vanilla damage a lot, lost " + healthLost(control));

        for (ResourceKey<DamageType> type : MOD_TYPES) {
            Pig pig = spawnPig(helper);
            pig.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 3));
            pig.hurt(modSource(helper, type), HIT);
            expectLost(helper, pig, HIT, type.location() + " with the Resistance effect");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aSecondHitInTheSameTickIsNotLostToTheHurtCooldown(GameTestHelper helper) {
        Pig control = spawnPig(helper);
        control.hurt(helper.getLevel().damageSources().generic(), 4f);
        control.hurt(helper.getLevel().damageSources().generic(), 4f);
        expectLost(helper, control, 4, "two vanilla hits of 4 share one hurt cooldown");

        for (ResourceKey<DamageType> type : MOD_TYPES) {
            Pig pig = spawnPig(helper);
            pig.hurt(modSource(helper, type), 4f);
            pig.hurt(modSource(helper, type), 4f);
            expectLost(helper, pig, 8, "two hits of " + type.location());
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void absorptionTakesOtherworldlyAndWeaponDamageButNotPureDamage(GameTestHelper helper) {
        for (ResourceKey<DamageType> type : List.of(ModDamageTypes.WEAPON_DAMAGE, ModDamageTypes.OTHERWORLDLY_DAMAGE)) {
            Pig pig = spawnPig(helper);
            giveAbsorption(pig, 10f);
            pig.hurt(modSource(helper, type), 6f);
            expectLost(helper, pig, 0, type.location() + " into absorption");
            helper.assertValueEqual(pig.getAbsorptionAmount(), 4f, type.location() + " absorption left");
        }

        Pig pig = spawnPig(helper);
        giveAbsorption(pig, 10f);
        pig.hurt(modSource(helper, ModDamageTypes.PURE_DAMAGE), 6f);
        expectLost(helper, pig, 6, "pure damage past absorption");
        helper.assertValueEqual(pig.getAbsorptionAmount(), 10f, "absorption left after pure damage");
        helper.succeed();
    }

    /** A raised shield cannot be simulated reliably, so the vanilla tags that decide each bypass are asserted instead. */
    @GameTest(template = TEMPLATE)
    public static void everyTypeCarriesTheBypassTagsThatSkipArmorShieldsEnchantmentsTheEffectAndTheCooldown(GameTestHelper helper) {
        for (ResourceKey<DamageType> type : MOD_TYPES) {
            DamageSource source = modSource(helper, type);
            helper.assertTrue(source.is(DamageTypeTags.BYPASSES_ARMOR), type.location() + " bypasses armor");
            helper.assertTrue(source.is(DamageTypeTags.BYPASSES_SHIELD), type.location() + " bypasses shields");
            helper.assertTrue(source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS), type.location() + " bypasses enchantments");
            helper.assertTrue(source.is(DamageTypeTags.BYPASSES_RESISTANCE), type.location() + " bypasses the Resistance effect");
            helper.assertTrue(source.is(DamageTypeTags.BYPASSES_COOLDOWN), type.location() + " bypasses the hurt cooldown");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void everyTypeHasItsOwnDeathMessage(GameTestHelper helper) {
        Pig pig = spawnPig(helper);
        for (ResourceKey<DamageType> type : MOD_TYPES) {
            var contents = modSource(helper, type).getLocalizedDeathMessage(pig).getContents();
            helper.assertTrue(contents instanceof TranslatableContents, "death message of " + type.location() + " is not a translation");
            helper.assertValueEqual(((TranslatableContents) contents).getKey(), "death.attack." + ModIdentity.MOD_ID + "." + type.location().getPath(), "death message key");
        }
        helper.succeed();
    }
}
