package io.github.nimsolated.armsofanotherworld.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.mastery.ModAttachments;
import io.github.nimsolated.armsofanotherworld.mastery.WeaponLooks;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The scythe's mastery looks: which look a player's scythe has, kept up to date with the mastery, and the model parts the looks show. */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ScytheLookGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;
    private static final List<String> LOOK_BONES = List.of("blade_thorned", "blood_veins_thorned", "blade_long", "blood_veins_long", "halo");

    private ScytheLookGameTests() {
    }

    private static void setLevel(ServerPlayer player, int level) {
        MasteryService.setXp(player, REAPER, ServerConfig.masteryCurve().totalXpForLevel(level));
    }

    private static int look(ServerPlayer player) {
        return WeaponLooks.tier(player, REAPER);
    }

    @GameTest(template = TEMPLATE)
    public static void theLookChangesAtLevelsEightAndTenAndFallsBackWhenTheLevelIsLowered(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);
        helper.assertValueEqual(look(player), 0, "no mastery: the base look");
        int[][] levelAndLook = {{7, 0}, {8, 1}, {9, 1}, {10, 2}};
        for (int[] pair : levelAndLook) {
            setLevel(player, pair[0]);
            helper.assertValueEqual(look(player), pair[1], "the look at level " + pair[0]);
        }
        setLevel(player, 7);
        helper.assertValueEqual(look(player), 0, "an operator lowering the level to 7 takes the look back to the base");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theLookIsWorkedOutAgainAfterARespawnAndAtLogin(GameTestHelper helper) {
        ServerPlayer before = GameTestSupport.fakePlayer(helper);
        setLevel(before, 10);
        ServerPlayer after = GameTestSupport.fakePlayer(helper);
        after.restoreFrom(before, false);
        WeaponLooks.onClone(new PlayerEvent.Clone(after, before, true));
        helper.assertValueEqual(look(after), 2, "the respawned player has the level 10 look");

        after.removeData(ModAttachments.WEAPON_LOOKS);
        helper.assertValueEqual(look(after), 0, "with nothing stored the base look is drawn");
        WeaponLooks.onLogin(new PlayerEvent.PlayerLoggedInEvent(after));
        helper.assertValueEqual(look(after), 2, "a login works it out again");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theReapersBookChangesTheLookAtLevelsEightAndTen(GameTestHelper helper) {
        helper.assertValueEqual(ReaperPicks.BOOK.lookLevels(), List.of(8, 10), "the look levels");
        helper.succeed();
    }

    private static JsonObject geometry(String path) throws IOException {
        try (InputStream stream = ScytheLookGameTests.class.getResourceAsStream("/assets/" + ModIdentity.MOD_ID + "/geo/" + path)) {
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject()
                    .getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        }
    }

    private static Map<String, JsonObject> bones(JsonObject geometry) {
        Map<String, JsonObject> byName = new HashMap<>();
        for (JsonElement bone : geometry.getAsJsonArray("bones")) {
            byName.put(bone.getAsJsonObject().get("name").getAsString(), bone.getAsJsonObject());
        }
        return byName;
    }

    /** How far forward (toward -z) a bone's cubes reach. */
    private static double reach(JsonObject bone) {
        double farthest = 0;
        for (JsonElement cube : bone.getAsJsonArray("cubes")) {
            JsonArray origin = cube.getAsJsonObject().getAsJsonArray("origin");
            farthest = Math.min(farthest, origin.get(2).getAsDouble());
        }
        return farthest;
    }

    @GameTest(template = TEMPLATE)
    public static void theHeldScytheHasTheLookPartsAndTheGiantVerdictScytheHasNone(GameTestHelper helper) throws IOException {
        Map<String, JsonObject> held = bones(geometry("item/crimson_reaper_scythe.geo.json"));
        for (String bone : LOOK_BONES) {
            helper.assertTrue(held.containsKey(bone), "the held scythe has " + bone);
        }
        helper.assertValueEqual(held.get("halo").get("parent").getAsString(), "collar", "the halo turns with the collar");
        double ratio = (reach(held.get("blade_long")) + 1.8) / (reach(held.get("blade")) + 1.8);
        helper.assertTrue(Math.abs(ratio - 4.0 / 3.0) < 0.02, "the long blade reaches a third farther from the collar: " + ratio);

        Map<String, JsonObject> verdict = bones(geometry("entity/verdict_scythe.geo.json"));
        for (String bone : LOOK_BONES) {
            helper.assertTrue(!verdict.containsKey(bone), "the giant Verdict scythe has no " + bone);
        }
        helper.succeed();
    }
}
