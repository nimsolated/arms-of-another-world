package io.github.nimsolated.armsofanotherworld.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilityTexts;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The numbers the ability tooltips are filled with, checked against the English texts with the config loaded. */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AbilityTextGameTests {

    private static final String TEMPLATE = "empty";
    /** A placeholder of a translation: "%s" or "%2$s". "%%" is a percent sign, not one. */
    private static final Pattern PLACEHOLDER = Pattern.compile("%(?:(\\d+)\\$)?s");
    private static final List<ResourceLocation> ABILITIES = List.of(ReaperAbilities.DEEP_WOUNDS, ReaperAbilities.BLOOD_SIPHON,
            ReaperAbilities.CRIMSON_PACT, ReaperAbilities.CRIMSON_FLOWER, ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD);

    private AbilityTextGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void everyAbilityDescriptionGetsOneNumberForEachOfItsPlaceholders(GameTestHelper helper) throws IOException {
        JsonObject lang = lang();
        for (ResourceLocation ability : ABILITIES) {
            String text = lang.get("ability." + ModIdentity.MOD_ID + "." + ability.getPath() + ".description").getAsString();
            String[] args = ReaperAbilityTexts.args(ability, 10);
            helper.assertValueEqual(args.length, placeholders(text), ability.getPath() + ": the numbers given and the placeholders");
            String filled = String.format(text, (Object[]) args);
            helper.assertTrue(!PLACEHOLDER.matcher(filled).find() && !filled.contains("%%"), ability.getPath() + " is filled in: " + filled);
        }
        helper.assertValueEqual(ReaperAbilityTexts.args(ReaperAbilities.CRIMSON_FLOWER, 0)[2], "260", "the Flower's 2.6 share is written as 260 (%)");
        helper.assertValueEqual(ReaperAbilityTexts.args(ResourceLocation.withDefaultNamespace("stone"), 0).length, 0, "an id that is no ability has none");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void anAbilitysPickAndThenTheCapstoneAddTheirLinesBelowItsDescription(GameTestHelper helper) throws IOException {
        JsonObject lang = lang();
        ServerPlayer reaper = GameTestSupport.withMastery(GameTestSupport.fakePlayer(helper), 9);
        helper.assertValueEqual(texts(ReaperAbilities.BLOOD_SIPHON, reaper), List.of(), "before any pick");

        helper.assertValueEqual(MasteryPickService.pick(reaper, ModClasses.CRIMSON_REAPER, ReaperPicks.SIPHON_LEVEL, PickOption.A),
                MasteryPickService.PickOutcome.PICKED, "the pick");
        String longerSiphon = ReaperPicks.BOOK.descriptionKey(ReaperPicks.SIPHON_LEVEL, PickOption.A);
        helper.assertValueEqual(texts(ReaperAbilities.BLOOD_SIPHON, reaper), List.of(longerSiphon), "Longer Siphon's line");
        helper.assertValueEqual(texts(ReaperAbilities.CRIMSON_PACT, reaper), List.of(), "another ability's pick adds nothing to it");

        GameTestSupport.withMastery(reaper, ReaperPicks.CAPSTONE_LEVEL);
        helper.assertValueEqual(texts(ReaperAbilities.BLOOD_SIPHON, reaper),
                List.of(longerSiphon, ReaperPicks.BOOK.capstoneKey("blood_siphon")), "the pick, then the capstone");
        helper.assertValueEqual(texts(ReaperAbilities.DEEP_WOUNDS, reaper), List.of(ReaperPicks.BOOK.capstoneKey("deep_wounds")),
                "the capstone alone without a pick");
        helper.assertValueEqual(texts(ResourceLocation.withDefaultNamespace("stone"), reaper), List.of(), "an id that is no ability");

        // Every line's name and text is in the language file, so none reaches the player as a raw key.
        for (ResourceLocation ability : ABILITIES) {
            for (ReaperAbilityTexts.PickLine line : ReaperAbilityTexts.pickLines(ability, reaper)) {
                String nameKey = ((TranslatableContents) line.name().getContents()).getKey();
                helper.assertTrue(lang.has(nameKey) && lang.has(line.textKey()), "missing " + nameKey + " or " + line.textKey());
            }
        }
        helper.succeed();
    }

    private static List<String> texts(ResourceLocation ability, ServerPlayer player) {
        return ReaperAbilityTexts.pickLines(ability, player).stream().map(ReaperAbilityTexts.PickLine::textKey).toList();
    }

    private static JsonObject lang() throws IOException {
        try (InputStream stream = AbilityTextGameTests.class.getResourceAsStream("/assets/" + ModIdentity.MOD_ID + "/lang/en_us.json")) {
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    /** How many different placeholders a text has, so "%1$s" used twice counts once. */
    private static int placeholders(String text) {
        Matcher matcher = PLACEHOLDER.matcher(text);
        Set<String> seen = new HashSet<>();
        int unnumbered = 0;
        while (matcher.find()) {
            if (matcher.group(1) == null) {
                unnumbered++;
            } else {
                seen.add(matcher.group(1));
            }
        }
        return seen.size() + unnumbered;
    }
}
