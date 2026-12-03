package io.github.nimsolated.armsofanotherworld.gametest;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.hud.HudAttachments;
import io.github.nimsolated.armsofanotherworld.hud.StatSheetSync;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.Stat;
import io.github.nimsolated.armsofanotherworld.stats.StatSheet;
import io.github.nimsolated.armsofanotherworld.stats.StatSheets;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The stats the panel shows, worked out on the server from what gameplay reads, and when they are sent. */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StatSheetGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;

    private StatSheetGameTests() {
    }

    private static void near(GameTestHelper helper, double actual, double expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < 1e-3, what + " is " + actual + ", expected " + expected);
    }

    @GameTest(template = TEMPLATE)
    public static void aFreshReaperShowsItsBaseValuesInTheOwnersOrder(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.activeReaper(helper);

        StatSheet sheet = StatSheets.of(reaper, REAPER);

        near(helper, sheet.weaponPower(), 10, "Weapon Power");
        near(helper, sheet.otherworldlyPower(), 10, "Otherworldly Power");
        near(helper, sheet.attacksPerSecond(), 1.25, "attacks per second from the 16 tick combo");
        near(helper, sheet.maxHealth(), 20, "health");
        near(helper, sheet.movementSpeed(), 4.317, "walking speed");
        near(helper, sheet.jumpHeight(), 1.2522, "jump height");
        near(helper, sheet.criticalDamage(), 200, "Critical Damage");
        helper.assertValueEqual(Arrays.stream(Stat.values()).map(Stat::id).toList(), List.of("weapon_power", "otherworldly_power",
                "attack_speed", "cooldown_reduction", "weapon_resistance", "otherworldly_resistance", "health", "health_regeneration",
                "movement_speed", "jump_height", "life_steal", "otherworldly_vamp", "weapon_penetration", "otherworldly_penetration",
                "critical_chance", "critical_damage"), "the cells (StatTest.IDS lists the same)");
        helper.assertValueEqual(Arrays.stream(Stat.values()).map(stat -> stat.text(sheet)).toList(), List.of("10.0", "10.0",
                "1.25/s", "0%", "0", "0", "20.0", "0.0/s", "4.3/s", "1.25", "0%", "0%", "0 | 0%", "0 | 0%", "0%", "200%"),
                "the panel's texts");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theSheetFollowsAttributesPicksAndEffects(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(GameTestSupport.activeReaper(helper), 8);
        reaper.getAttribute(ModAttributes.WEAPON_POWER).setBaseValue(5);
        reaper.getAttribute(ModAttributes.CRITICAL_CHANCE).setBaseValue(25);
        reaper.getAttribute(ModAttributes.COOLDOWN_FACTOR).setBaseValue(0.729);
        reaper.getAttribute(ModAttributes.WEAPON_PENETRATION_FLAT).setBaseValue(20);
        reaper.getAttribute(ModAttributes.WEAPON_PENETRATION_PERCENT).setBaseValue(30);
        reaper.addEffect(new MobEffectInstance(MobEffects.JUMP, 200, 1));
        helper.assertTrue(MasteryPickService.handlePick(reaper, REAPER, 8, PickOption.B.id()).isPresent(), "Agile Reaper is picked");

        StatSheet sheet = StatSheets.of(reaper, REAPER);

        near(helper, sheet.weaponPower(), 15, "the attribute adds to the base");
        near(helper, sheet.criticalChance(), 25, "Critical Chance");
        near(helper, sheet.cooldownReductionPercent(), 27.1, "Cooldown Reduction from the factor");
        near(helper, sheet.attacksPerSecond(), 2.5, "Agile Reaper's 8 tick combo");
        near(helper, sheet.jumpHeight(), 2.5168, "Jump Boost II");
        helper.assertValueEqual(Stat.WEAPON_PENETRATION.text(sheet), "20 | 30%", "penetration's text");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theSheetCrossesTheNetworkUnchanged(GameTestHelper helper) {
        StatSheet sheet = new StatSheet(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18);
        ByteBuf buffer = Unpooled.buffer();
        StatSheet.STREAM_CODEC.encode(buffer, sheet);

        helper.assertValueEqual(StatSheet.STREAM_CODEC.decode(buffer), sheet, "the decoded sheet");
        helper.assertValueEqual(buffer.readableBytes(), 0, "bytes left over");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void onlyAHeldClassWeaponSendsAndOnlyWhenSomethingChanged(GameTestHelper helper) {
        helper.assertTrue(StatSheetSync.toSend(GameTestSupport.fakePlayer(helper)) == null, "nothing without a class weapon");

        ServerPlayer reaper = GameTestSupport.activeReaper(helper);
        StatSheet first = StatSheetSync.toSend(reaper);
        helper.assertTrue(first != null, "the first sheet is sent");
        reaper.setData(HudAttachments.LAST_STAT_SHEET, first);
        helper.assertTrue(StatSheetSync.toSend(reaper) == null, "an unchanged sheet is not sent again");

        reaper.getAttribute(ModAttributes.LIFE_STEAL).setBaseValue(10);
        StatSheet changed = StatSheetSync.toSend(reaper);
        helper.assertTrue(changed != null && changed.lifeSteal() == 10, "a changed stat is sent");
        helper.succeed();
    }
}
