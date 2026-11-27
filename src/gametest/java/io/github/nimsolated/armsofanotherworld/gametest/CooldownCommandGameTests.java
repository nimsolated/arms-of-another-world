package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CooldownCommand;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.framework.combat.AttackHold;
import io.github.nimsolated.armsofanotherworld.framework.combat.AttackHold.Result;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The cooldown command: who may run it, and that it clears the cooldowns of the abilities and of the charged attack. */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CooldownCommandGameTests {

    private static final String TEMPLATE = "empty";
    private static final AttackHold.Timings TIMINGS = new AttackHold.Timings(5, 20, 30);
    private static final String COMMAND = "armsofanotherworld cooldowns refresh";

    private CooldownCommandGameTests() {
    }

    private static void startCooldowns(ServerPlayer reaper) {
        reaper.setData(ReaperAttachments.ABILITY_COOLDOWNS, reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS)
                .started(ReaperAbilities.CRIMSON_PACT, 0, 520).started(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, 0, 2600));
        AttackHold hold = reaper.getData(ReaperAttachments.ATTACK_HOLD);
        hold.press(0);
        hold.release(25, TIMINGS);
    }

    private static boolean cooling(ServerPlayer reaper) {
        return reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).remainingTicks(ReaperAbilities.CRIMSON_PACT, 100) > 0
                || reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).remainingTicks(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, 100) > 0;
    }

    private static boolean chargedIsBlocked(ServerPlayer reaper) {
        AttackHold hold = reaper.getData(ReaperAttachments.ATTACK_HOLD);
        hold.press(30);
        return hold.release(50, TIMINGS) == Result.NONE;
    }

    @GameTest(template = TEMPLATE)
    public static void refreshingClearsEveryAbilityCooldownAndTheChargedAttacks(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        startCooldowns(reaper);
        helper.assertTrue(cooling(reaper), "the abilities are cooling down before");
        helper.assertTrue(chargedIsBlocked(reaper), "and so is the charged attack");

        CooldownCommand.refresh(reaper);

        helper.assertTrue(!cooling(reaper), "no ability is cooling down after");
        AttackHold hold = reaper.getData(ReaperAttachments.ATTACK_HOLD);
        hold.press(30);
        helper.assertTrue(hold.release(50, TIMINGS) == Result.CHARGED, "and the charged attack is free, 25 ticks after the last one that had a cooldown of 30");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void anOperatorOfLevelTwoCanRunTheCommandOnThemselvesAndALowerLevelCannot(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        CommandSourceStack operator = reaper.createCommandSourceStack().withPermission(2);
        CommandSourceStack player = reaper.createCommandSourceStack().withPermission(1);

        startCooldowns(reaper);
        helper.getLevel().getServer().getCommands().performPrefixedCommand(player, COMMAND);
        helper.assertTrue(cooling(reaper), "a permission level of 1 changes nothing");

        helper.getLevel().getServer().getCommands().performPrefixedCommand(operator, COMMAND);
        helper.assertTrue(!cooling(reaper), "a permission level of 2 refreshes the player who ran it");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theCommandAloneRequiresPermissionLevelTwo(GameTestHelper helper) throws CommandSyntaxException {
        ServerPlayer reaper = attackerFacingSouth(helper);
        CommandDispatcher<CommandSourceStack> alone = new CommandDispatcher<>();
        CooldownCommand.registerOn(alone);
        startCooldowns(reaper);

        boolean refused = false;
        try {
            alone.execute(COMMAND, reaper.createCommandSourceStack().withPermission(1));
        } catch (CommandSyntaxException expected) {
            refused = true;
        }
        helper.assertTrue(refused, "a permission level of 1 is refused");
        helper.assertTrue(cooling(reaper), "and changes nothing");

        alone.execute(COMMAND, reaper.createCommandSourceStack().withPermission(2));
        helper.assertTrue(!cooling(reaper), "a permission level of 2 is accepted");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void refreshingOnePlayerLeavesAnotherPlayersCooldownsAlone(GameTestHelper helper) {
        ServerPlayer first = attackerFacingSouth(helper);
        ServerPlayer second = GameTestSupport.fakePlayer(helper);
        startCooldowns(first);
        startCooldowns(second);
        CooldownCommand.refresh(first);
        helper.assertTrue(!cooling(first), "the first is refreshed");
        helper.assertTrue(cooling(second), "the second keeps their cooldowns");
        helper.succeed();
    }
}
