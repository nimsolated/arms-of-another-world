package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperCombat;
import io.github.nimsolated.armsofanotherworld.stats.DamageNumberKind;
import io.github.nimsolated.armsofanotherworld.network.DamageNumberPayload;
import io.github.nimsolated.armsofanotherworld.stats.DamageNumberSync;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The floating damage numbers as the server decides them, with what would be sent captured instead of sent. Every test
 * does its work inside one tick, so replacing where numbers go cannot leak into another test.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DamageNumberGameTests {

    private static final String TEMPLATE = "empty";
    private static final double TOLERANCE = 1e-3;

    private record Sent(ServerPlayer to, DamageNumberPayload number) {
    }

    private DamageNumberGameTests() {
    }

    /** Runs the action with numbers captured, and always puts the network back. */
    private static List<Sent> capture(Consumer<List<Sent>> action) {
        List<Sent> sent = new ArrayList<>();
        DamageNumberSync.useDeliverer((to, number) -> sent.add(new Sent(to, number)));
        try {
            action.accept(sent);
        } finally {
            DamageNumberSync.useNetwork();
        }
        return sent;
    }

    private static void assertOne(GameTestHelper helper, List<Sent> sent, ServerPlayer to, DamageNumberKind kind, double amount, String what) {
        helper.assertValueEqual(sent.size(), 1, what + ": how many numbers were made");
        helper.assertTrue(sent.get(0).to() == to, what + ": it goes to the attacker");
        helper.assertValueEqual(sent.get(0).number().kind(), kind.id(), what + ": its kind");
        helper.assertTrue(Math.abs(sent.get(0).number().amount() - amount) < TOLERANCE,
                what + ": expected " + amount + " but was " + sent.get(0).number().amount());
    }

    @GameTest(template = TEMPLATE)
    public static void aComboHitGivesTheAttackerAWeaponNumberAboveTheTarget(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);

        List<Sent> sent = capture(list -> ReaperCombat.comboHit(attacker, target, 0));

        assertOne(helper, sent, attacker, DamageNumberKind.WEAPON, 6, "a combo hit");
        DamageNumberPayload number = sent.get(0).number();
        helper.assertTrue(!number.critical(), "at the default 0% Critical Chance it is not a crit");
        helper.assertTrue(Math.abs(number.y() - (target.getY() + target.getBbHeight())) < TOLERANCE, "it starts just above the top of the target");
        helper.assertTrue(Math.abs(number.x() - target.getX()) < TOLERANCE && Math.abs(number.z() - target.getZ()) < TOLERANCE, "and over the target");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aCriticalHitsNumberIsMarkedCriticalAndABleedTickIsNot(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);
        attacker.getAttribute(ModAttributes.CRITICAL_CHANCE).setBaseValue(100);

        List<Sent> sent = capture(list -> ReaperCombat.comboHit(attacker, target, 0));
        assertOne(helper, sent, attacker, DamageNumberKind.WEAPON, 12, "a combo hit that crits for 200%");
        helper.assertTrue(sent.get(0).number().critical(), "its number is marked critical");

        List<Sent> bleed = capture(list -> target.hurt(ModDamageTypes.source(helper.getLevel(), ModDamageTypes.BLEED_DAMAGE, attacker), 1f));
        helper.assertTrue(bleed.size() == 1 && !bleed.get(0).number().critical(), "a bleed tick never crits: " + bleed);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theNumberIsTheDamageDealtAfterResistance(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);
        target.getAttribute(ModAttributes.WEAPON_RESISTANCE).setBaseValue(100);

        List<Sent> sent = capture(list -> ReaperCombat.comboHit(attacker, target, 0));

        assertOne(helper, sent, attacker, DamageNumberKind.WEAPON, 3, "6 Weapon Damage against 100 Weapon Resistance");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aBloodSiphonDrainGivesAnOtherworldlyNumber(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        spawnAt(helper, EntityType.CREEPER, 0, 3);
        ReaperAbilities.cast(reaper, 1, 0);

        List<Sent> sent = capture(list -> BloodSiphonCast.tick(reaper, 20));

        assertOne(helper, sent, reaper, DamageNumberKind.OTHERWORLDLY, 1.1875, "the first drain");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aHitWithPureDamageThatHasACauseGivesAPureNumber(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);

        List<Sent> sent = capture(list -> target.hurt(ModDamageTypes.source(helper.getLevel(), ModDamageTypes.PURE_DAMAGE, attacker), 5f));

        assertOne(helper, sent, attacker, DamageNumberKind.PURE, 5, "Pure Damage");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void nothingIsMadeForDamageThatIsNotTheModsOrHasNoCauseOrDealtNothingOrIsSelfInflicted(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);

        List<Sent> sent = capture(list -> {
            target.hurt(helper.getLevel().damageSources().playerAttack(attacker), 4f);
            target.hurt(ModDamageTypes.source(helper.getLevel(), ModDamageTypes.OTHERWORLDLY_DAMAGE), 4f);
            target.hurt(helper.getLevel().damageSources().generic(), 4f);
        });
        helper.assertTrue(sent.isEmpty(), "a vanilla hit by the attacker, a mod hit with no cause and a generic hit: " + sent.size() + " numbers");

        DamageNumberPayload none = DamageNumberSync.numberFor(target, ModDamageTypes.source(helper.getLevel(), ModDamageTypes.WEAPON_DAMAGE, attacker), 0f);
        helper.assertTrue(none == null, "a hit that dealt nothing");
        DamageNumberPayload self = DamageNumberSync.numberFor(attacker, ModDamageTypes.source(helper.getLevel(), ModDamageTypes.WEAPON_DAMAGE, attacker), 5f);
        helper.assertTrue(self == null, "a player hurting themselves");
        DamageNumberPayload notANumber = DamageNumberSync.numberFor(target, ModDamageTypes.source(helper.getLevel(), ModDamageTypes.WEAPON_DAMAGE, attacker), Float.NaN);
        helper.assertTrue(notANumber == null, "an amount that is not a number");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aPactThatCostsTheReaperHealthShowsNoNumberBecauseItHasNoCause(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(GameTestSupport.activeHurtableReaper(helper), 2);

        List<Sent> sent = capture(list -> ReaperAbilities.cast(reaper, 2, 0));

        helper.assertTrue(reaper.getHealth() < reaper.getMaxHealth(), "the cast did cost health");
        helper.assertTrue(sent.isEmpty(), "but made no number");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theMessageSurvivesItsCodec(GameTestHelper helper) {
        for (DamageNumberPayload payload : new DamageNumberPayload[] {
                new DamageNumberPayload(1.5, 64.25, -300.75, 6.0f, 0, false),
                new DamageNumberPayload(-1_000_000.5, -60, 12_345_678.125, 1.1875f, 1, true),
                new DamageNumberPayload(0, 0, 0, 5000f, 2, false)}) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            DamageNumberPayload.CODEC.encode(buffer, payload);
            helper.assertValueEqual(DamageNumberPayload.CODEC.decode(buffer), payload, "the decoded message");
            helper.assertTrue(buffer.readableBytes() == 0, "the whole message is read");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void onlyTheAttackerIsToldWhenAPlayerIsTheOneHurt(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        ServerPlayer victim = GameTestSupport.hurtablePlayer(helper);
        boolean pvp = helper.getLevel().getServer().isPvpAllowed();
        helper.getLevel().getServer().setPvpAllowed(true);
        List<Sent> sent;
        try {
            sent = capture(list -> victim.hurt(ModDamageTypes.source(helper.getLevel(), ModDamageTypes.WEAPON_DAMAGE, attacker), 5f));
        } finally {
            helper.getLevel().getServer().setPvpAllowed(pvp);
        }

        helper.assertTrue(victim.getHealth() < victim.getMaxHealth(), "the hit landed on the other player");
        assertOne(helper, sent, attacker, DamageNumberKind.WEAPON, 5, "a hit on a player");
        helper.succeed();
    }
}
